package com.moa.api.service.shortform;

import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import org.springframework.core.io.InputStreamSource;
import org.springframework.stereotype.Service;

import com.moa.api.dto.shortform.ShortformDto;
import com.moa.api.dto.shortform.ShortformForm;
import com.moa.api.dto.shortform.ShortformSlice;
import com.moa.api.dto.shortform.ShortformStatus;
import com.moa.api.dto.shortform.ShortformTab;
import com.moa.api.entity.shortform.Shortform;
import com.moa.api.entity.shortform.ShortformDailyUpload;
import com.moa.api.repository.reader.shortform.ShortformReader;
import com.moa.api.repository.writer.shortform.ShortformWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.helper.video.VideoProbe;
import com.moa.common.helper.video.VideoProcessingException;
import com.moa.common.helper.video.VideoProcessor;
import com.moa.common.response.ErrorResponse.FieldError;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 숏폼 올리기·고치기·지우기·목록 (specs/015-game-shortform). 압축은 커밋 뒤 따로 한다 ({@link #process}).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShortformService {

	static final int MAX_DESCRIPTION = 150;
	static final int MAX_PAGE_SIZE = 30;
	/** 받는 확장자 (FR-002). 내용은 ffprobe가 다시 본다 */
	private static final Set<String> EXTENSIONS = Set.of("mp4", "mov", "webm", "m4v");
	/** ffprobe가 알려 주는 컨테이너 이름 중 받는 것 */
	private static final List<String> FORMATS = List.of("mp4", "mov", "webm", "matroska");

	private final ShortformReader shortformReader;
	private final ShortformWriter shortformWriter;
	private final ShortformFiles shortformFiles;
	private final ShortformProperties properties;
	private final VideoProcessor videoProcessor;

	/**
	 * 영상을 받아 확인하고 처리 중 숏폼을 만든다 (US1-AC1, AC3, AC5~AC7).
	 *
	 * @param games 쓸 수 있는 게임 코드
	 * @param positions 그 게임의 포지션 코드. 포지션이 없는 게임이면 빈 집합
	 * @throws ServiceException 칸 V001, 형식 B701, 길이 B702, 크기 B703, 하루 한도 B704
	 */
	public ShortformDto upload(Long userId, String fileName, long size, InputStreamSource content, ShortformForm form,
		Set<String> games, Set<String> positions) {
		ShortformForm normalized = normalize(form, games, positions);
		if (size > properties.maxBytes()) {
			throw new ServiceException(ErrorCode.SHORTFORM_TOO_LARGE);
		}
		if (!EXTENSIONS.contains(extension(fileName))) {
			throw new ServiceException(ErrorCode.SHORTFORM_FORMAT);
		}
		LocalDate today = LocalDate.now(properties.zoneId());
		ShortformDailyUpload daily = shortformReader.findDailyUploadForUpdate(userId, today)
			.orElseGet(() -> shortformWriter.saveDailyUpload(new ShortformDailyUpload(userId, today)));
		if (daily.getUploadCount() >= properties.dailyLimit()) {
			throw new ServiceException(ErrorCode.SHORTFORM_DAILY_LIMIT);
		}
		Path incoming = shortformFiles.receive(content);
		VideoProbe probe;
		try {
			probe = check(incoming);
		} catch (RuntimeException ex) {
			shortformFiles.discard(incoming);
			throw ex;
		}
		String key = shortformFiles.place(incoming, today);
		daily.uploaded();
		Shortform saved = shortformWriter.save(new Shortform(userId, normalized.gameCode(),
			normalized.positionCode(), normalized.description(), key, (int)probe.durationMs(), probe.width(),
			probe.height(), probe.hasAudio()));
		return ShortformDto.from(saved);
	}

	/**
	 * 처리 중 숏폼을 압축해 공개하거나 실패로 바꾼다 (FR-003, FR-007). 압축은 트랜잭션 밖에서 오래 걸리므로
	 * 이 메서드는 파일만 만들고, 상태 바꾸기는 {@link #finish}가 한다.
	 *
	 * @return 만들었으면 hd 유무, 실패했으면 비어 있다. 숏폼이 지워졌으면 비어 있다
	 */
	public Optional<Boolean> transcode(Long shortformId) {
		Optional<Shortform> found = shortformReader.find(shortformId);
		if (found.isEmpty() || found.get().getStatus() != ShortformStatus.PROCESSING) {
			return Optional.empty();
		}
		Shortform shortform = found.get();
		Path source = shortformFiles.source(shortform.getStorageKey());
		try {
			VideoProbe probe = videoProcessor.probe(source);
			return Optional.of(videoProcessor.transcode(source, probe, shortformFiles.dir(shortform.getStorageKey())));
		} catch (VideoProcessingException | UncheckedIOException ex) {
			log.warn("숏폼 처리에 실패했습니다: shortformId={}", shortformId, ex);
			return Optional.empty();
		}
	}

	/**
	 * 압축 결과를 반영한다. 그 사이 지워졌으면 만든 파일을 지우고 비어 있는 값을 돌려준다 (research R2).
	 *
	 * @param hd 성공했으면 hd 유무, 실패했으면 null
	 * @return 상태를 바꾼 숏폼. 지워졌거나 이미 끝났으면 비어 있다
	 */
	public Optional<ShortformDto> finish(Long shortformId, String storageKey, Boolean hd) {
		Optional<Shortform> found = shortformReader.findForUpdate(shortformId);
		if (found.isEmpty()) {
			shortformFiles.deleteAll(storageKey);
			return Optional.empty();
		}
		Shortform shortform = found.get();
		if (shortform.getStatus() != ShortformStatus.PROCESSING) {
			return Optional.empty();
		}
		LocalDateTime now = LocalDateTime.now();
		if (hd == null) {
			shortform.fail(now);
		} else {
			shortform.ready(hd, now);
		}
		shortformFiles.deleteSource(storageKey);
		return Optional.of(ShortformDto.from(shortform));
	}

	/** 처리 중인 숏폼의 저장 키 (처리 결과를 반영할 때 지워졌어도 파일을 찾으려고) */
	public Optional<String> storageKey(Long shortformId) {
		return shortformReader.find(shortformId).map(Shortform::getStorageKey);
	}

	/**
	 * 너무 오래 처리 중인 숏폼을 실패로 바꾼다 (FR-003). 서버가 처리 중에 꺼진 경우다.
	 *
	 * @return 실패로 바꾼 숏폼
	 */
	public List<ShortformDto> failStuck() {
		LocalDateTime now = LocalDateTime.now();
		List<ShortformDto> failed = new ArrayList<>();
		for (Shortform shortform : shortformReader.findProcessingBefore(now.minus(properties.processingTimeout()))) {
			shortform.fail(now);
			shortformFiles.deleteSource(shortform.getStorageKey());
			failed.add(ShortformDto.from(shortform));
		}
		return failed;
	}

	/**
	 * 숏폼 한 개 (US3-AC7). 처리 중·실패와 탈퇴한 회원의 숏폼은 올린 사람만 본다.
	 *
	 * @param viewerId 로그인하지 않았으면 null
	 * @throws ServiceException 없거나 볼 수 없으면 R001
	 */
	public ShortformDto get(Long id, Long viewerId) {
		Shortform shortform = require(id);
		boolean owner = viewerId != null && shortform.isOwner(viewerId);
		if (!owner && (!shortform.isReady() || shortformReader.isUploaderWithdrawn(shortform.getUserId()))) {
			throw new ServiceException(ErrorCode.NOT_FOUND);
		}
		return ShortformDto.from(shortform);
	}

	/**
	 * 재생·썸네일을 내줄 수 있는 숏폼 (공개된 것만, 올린 사람은 처리 중에도 실패가 아니면).
	 *
	 * @throws ServiceException 없거나 볼 수 없으면 R001
	 */
	public ShortformDto playable(Long id, Long viewerId) {
		ShortformDto shortform = get(id, viewerId);
		if (shortform.status() != ShortformStatus.READY) {
			throw new ServiceException(ErrorCode.NOT_FOUND);
		}
		return shortform;
	}

	/**
	 * 피드 목록 (FR-011, FR-017).
	 *
	 * @param cursor 최신은 마지막 ID, 인기는 건너뛸 수. 처음이면 null
	 * @throws ServiceException 잘못된 커서 V001
	 */
	public ShortformSlice list(ShortformTab tab, String gameCode, String positionCode, String cursor, int size) {
		int limit = Math.clamp(size, 1, MAX_PAGE_SIZE);
		long position = parseCursor(cursor);
		if (tab == ShortformTab.POPULAR) {
			int offset = (int)Math.min(position, Integer.MAX_VALUE);
			LocalDateTime since = LocalDateTime.now().minusDays(properties.popularDays());
			List<Shortform> rows = shortformReader.findPopular(blankToNull(gameCode), blankToNull(positionCode), since,
				offset, limit + 1);
			return slice(rows, limit, rows.size() > limit ? String.valueOf(offset + limit) : null);
		}
		List<Shortform> rows = shortformReader.findLatest(blankToNull(gameCode), blankToNull(positionCode),
			position == 0 ? null : position, limit + 1);
		return slice(rows, limit, rows.size() > limit ? String.valueOf(rows.get(limit - 1).getId()) : null);
	}

	/** 내 숏폼 (US5-AC1). 모든 상태 */
	public ShortformSlice mine(Long userId, String cursor, int size) {
		int limit = Math.clamp(size, 1, MAX_PAGE_SIZE);
		long before = parseCursor(cursor);
		List<Shortform> rows = shortformReader.findMine(userId, before == 0 ? null : before, limit + 1);
		return slice(rows, limit, rows.size() > limit ? String.valueOf(rows.get(limit - 1).getId()) : null);
	}

	/**
	 * 설명·게임·포지션을 고친다 (US5-AC2).
	 *
	 * @throws ServiceException 없으면 R001, 내 숏폼이 아니면 A702, 칸 V001
	 */
	public ShortformDto modify(Long id, Long userId, ShortformForm form, Set<String> games, Set<String> positions) {
		Shortform shortform = requireOwned(id, userId);
		ShortformForm normalized = normalize(form, games, positions);
		shortform.modify(normalized.gameCode(), normalized.positionCode(), normalized.description());
		return ShortformDto.from(shortform);
	}

	/**
	 * 지운다 (US1-AC4, US5-AC3). 행과 좋아요·조회 기록을 지우고, 파일은 커밋 뒤 지우도록 저장 키를 돌려준다.
	 *
	 * @throws ServiceException 없으면 R001, 내 숏폼이 아니면 A702
	 */
	public String delete(Long id, Long userId) {
		Shortform shortform = requireOwned(id, userId);
		String key = shortform.getStorageKey();
		shortformWriter.delete(shortform);
		return key;
	}

	/**
	 * 파기된 회원의 숏폼을 지운다 (FR-015). 지운 숏폼의 저장 키를 돌려준다.
	 */
	public List<String> deleteOfPurgedUsers() {
		List<String> keys = new ArrayList<>();
		for (Long id : shortformReader.findIdsOfPurgedUsers()) {
			shortformReader.find(id).ifPresent(shortform -> {
				keys.add(shortform.getStorageKey());
				shortformWriter.delete(shortform);
			});
		}
		return keys;
	}

	/** 파일을 지운다. 커밋 뒤에 부른다 */
	public void deleteFiles(String key) {
		shortformFiles.deleteAll(key);
	}

	/** 지난 하루 한도 기록을 지운다 (2일 보관) */
	public int purgeDailyUploads() {
		return shortformWriter.deleteDailyUploadsBefore(LocalDate.now(properties.zoneId()).minusDays(1));
	}

	/**
	 * 재생할 파일 경로.
	 *
	 * @param name VideoProcessor.SD·HD·THUMBNAIL
	 */
	public Path file(ShortformDto shortform, String name) {
		return shortformFiles.file(shortform.storageKey(), name);
	}

	private VideoProbe check(Path incoming) {
		VideoProbe probe;
		try {
			probe = videoProcessor.probe(incoming);
		} catch (VideoProcessingException ex) {
			throw new ServiceException(ErrorCode.SHORTFORM_FORMAT);
		}
		if (FORMATS.stream().noneMatch(format -> probe.formatName().contains(format))) {
			throw new ServiceException(ErrorCode.SHORTFORM_FORMAT);
		}
		long ms = probe.durationMs();
		// 3초짜리 영상이 2.98초로 읽히는 경우를 받으려고 0.1초 여유를 둔다
		if (ms < properties.minSeconds() * 1000L - 100 || ms > properties.maxSeconds() * 1000L + 100) {
			throw new ServiceException(ErrorCode.SHORTFORM_DURATION);
		}
		return probe;
	}

	private static ShortformForm normalize(ShortformForm form, Set<String> games, Set<String> positions) {
		String gameCode = blankToNull(form.gameCode());
		if (gameCode == null || !games.contains(gameCode)) {
			throw invalid("gameCode", "고를 수 없는 게임입니다.");
		}
		String positionCode = blankToNull(form.positionCode());
		if (positionCode != null && !positions.contains(positionCode)) {
			throw invalid("positionCode", "고를 수 없는 포지션입니다.");
		}
		String description = form.description() == null ? "" : form.description().strip();
		if (description.codePointCount(0, description.length()) > MAX_DESCRIPTION) {
			throw invalid("description", "설명은 150자까지 쓸 수 있습니다.");
		}
		return new ShortformForm(gameCode, positionCode, description);
	}

	private Shortform require(Long id) {
		return shortformReader.find(id).orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
	}

	private Shortform requireOwned(Long id, Long userId) {
		Shortform shortform = require(id);
		if (!shortform.isOwner(userId)) {
			throw new ServiceException(ErrorCode.SHORTFORM_OWNER_ONLY);
		}
		return shortform;
	}

	private static ShortformSlice slice(List<Shortform> rows, int limit, String nextCursor) {
		return new ShortformSlice(rows.stream().limit(limit).map(ShortformDto::from).toList(), nextCursor);
	}

	private static long parseCursor(String cursor) {
		if (cursor == null || cursor.isBlank()) {
			return 0;
		}
		try {
			long value = Long.parseLong(cursor);
			if (value < 0) {
				throw invalid("cursor", "잘못된 커서입니다.");
			}
			return value;
		} catch (NumberFormatException ex) {
			throw invalid("cursor", "잘못된 커서입니다.");
		}
	}

	private static String extension(String fileName) {
		if (fileName == null) {
			return "";
		}
		int dot = fileName.lastIndexOf('.');
		return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}

	private static ServiceException invalid(String field, String reason) {
		return new ServiceException(ErrorCode.INVALID_INPUT, ErrorCode.INVALID_INPUT.getMessage(),
			List.of(new FieldError(field, reason)));
	}
}
