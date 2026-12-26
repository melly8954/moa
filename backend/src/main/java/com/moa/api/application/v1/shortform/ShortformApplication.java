package com.moa.api.application.v1.shortform;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.InputStreamSource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.application.v1.notification.NotificationApplication;
import com.moa.api.dto.code.CodeDto;
import com.moa.api.dto.notification.NotificationType;
import com.moa.api.dto.shortform.ShortformDto;
import com.moa.api.dto.shortform.ShortformFilesDeleted;
import com.moa.api.dto.shortform.ShortformForm;
import com.moa.api.dto.shortform.ShortformLikeResult;
import com.moa.api.dto.shortform.ShortformSlice;
import com.moa.api.dto.shortform.ShortformStatus;
import com.moa.api.dto.shortform.ShortformTab;
import com.moa.api.dto.shortform.ShortformUploaded;
import com.moa.api.dto.shortform.ShortformView;
import com.moa.api.dto.user.MemberCard;
import com.moa.api.service.code.CodeService;
import com.moa.api.service.shortform.ShortformReactionService;
import com.moa.api.service.shortform.ShortformService;
import com.moa.api.service.user.MemberActivityPolicy;
import com.moa.api.service.user.ProfileService;
import com.moa.api.service.user.UserService;

import lombok.RequiredArgsConstructor;

/**
 * 숏폼 (specs/015-game-shortform). 올리기·고치기·지우기·목록·좋아요·조회를 한 트랜잭션으로 묶는다.
 * 압축은 커밋 뒤 {@link ShortformProcessingListener}가 따로 한다.
 */
@Component
@RequiredArgsConstructor
public class ShortformApplication {

	private static final String GAME_GROUP = "GAME";

	private final ShortformService shortformService;
	private final ShortformReactionService reactionService;
	private final MemberActivityPolicy memberActivityPolicy;
	private final CodeService codeService;
	private final UserService userService;
	private final ProfileService profileService;
	private final NotificationApplication notificationApplication;
	private final ApplicationEventPublisher eventPublisher;

	/**
	 * 영상을 올린다 (US1-AC1). 확인을 마치면 처리 중 숏폼을 만들고, 커밋 뒤 압축을 시작한다.
	 *
	 * @throws com.moa.common.exception.ServiceException 관리자 계정 A701, 칸 V001, 형식 B701, 길이 B702, 크기 B703,
	 *         하루 한도 B704
	 */
	@Transactional
	public ShortformView upload(Long userId, String fileName, long size, InputStreamSource content,
		ShortformForm form) {
		memberActivityPolicy.requireShortformAllowed(userId);
		ShortformDto shortform = shortformService.upload(userId, fileName, size, content, form, games(),
			positions(form.gameCode()));
		eventPublisher.publishEvent(new ShortformUploaded(shortform.id()));
		return views(List.of(shortform), userId).getFirst();
	}

	/** 피드 목록 (FR-011, FR-017) */
	@Transactional(readOnly = true)
	public ShortformView.Slice list(Long viewerId, ShortformTab tab, String gameCode, String positionCode,
		String cursor, int size) {
		ShortformSlice slice = shortformService.list(tab, gameCode, positionCode, cursor, size);
		return new ShortformView.Slice(views(slice.items(), viewerId), slice.nextCursor());
	}

	/** 내 숏폼 (US5-AC1) */
	@Transactional(readOnly = true)
	public ShortformView.Slice mine(Long userId, String cursor, int size) {
		ShortformSlice slice = shortformService.mine(userId, cursor, size);
		return new ShortformView.Slice(views(slice.items(), userId), slice.nextCursor());
	}

	/** 숏폼 한 개 (US3-AC7) */
	@Transactional(readOnly = true)
	public ShortformView get(Long id, Long viewerId) {
		return views(List.of(shortformService.get(id, viewerId)), viewerId).getFirst();
	}

	/** 고치기 (US5-AC2) */
	@Transactional
	public ShortformView modify(Long id, Long userId, ShortformForm form) {
		ShortformDto shortform = shortformService.modify(id, userId, form, games(), positions(form.gameCode()));
		return views(List.of(shortform), userId).getFirst();
	}

	/** 지우기 (US1-AC4, US5-AC3). 파일은 커밋 뒤 지운다 */
	@Transactional
	public void delete(Long id, Long userId) {
		String key = shortformService.delete(id, userId);
		eventPublisher.publishEvent(new ShortformFilesDeleted(List.of(key)));
	}

	/** 좋아요 누르기·취소 (US4-AC1) */
	@Transactional
	public ShortformLikeResult setLiked(Long id, Long userId, boolean liked) {
		memberActivityPolicy.requireShortformAllowed(userId);
		return reactionService.setLiked(id, userId, liked);
	}

	/** 조회 남기기 (US4-AC3~AC5) */
	@Transactional
	public void view(Long id, Long viewerId, String browserKey) {
		reactionService.view(id, viewerId, browserKey);
	}

	/** 재생 파일 (sd·hd·썸네일). hd가 없으면 sd를 준다 */
	@Transactional(readOnly = true)
	public Path file(Long id, Long viewerId, String name) {
		return shortformService.file(shortformService.playable(id, viewerId), name);
	}

	/** hd 파일이 있는지 (재생 파일 고르기) */
	@Transactional(readOnly = true)
	public boolean hasHd(Long id, Long viewerId) {
		return shortformService.playable(id, viewerId).hasHd();
	}

	/**
	 * 압축 결과를 반영하고 올린 사람에게 알린다 (FR-003, FR-004).
	 *
	 * @param hd 성공했으면 hd 유무, 실패했으면 null
	 */
	@Transactional
	public void finishProcessing(Long id, String storageKey, Boolean hd) {
		shortformService.finish(id, storageKey, hd).ifPresent(this::notifyProcessed);
	}

	/** 너무 오래 처리 중인 숏폼을 실패로 바꾼다 (FR-003, 정리기) */
	@Transactional
	public int failStuck() {
		List<ShortformDto> failed = shortformService.failStuck();
		failed.forEach(this::notifyProcessed);
		return failed.size();
	}

	/** 지난 조회 기록과 하루 한도 기록을 지운다 (2일 보관, FR-015) */
	@Transactional
	public int purgeRecords() {
		return reactionService.purgeViews() + shortformService.purgeDailyUploads();
	}

	/** 파기된 회원의 숏폼을 지운다 (FR-015). 파일은 커밋 뒤 지운다 */
	@Transactional
	public int deleteOfPurgedUsers() {
		List<String> keys = shortformService.deleteOfPurgedUsers();
		if (!keys.isEmpty()) {
			eventPublisher.publishEvent(new ShortformFilesDeleted(keys));
		}
		return keys.size();
	}

	/** 파일 지우기. 커밋 뒤 {@link ShortformFilesListener}가 부른다 */
	public void deleteFiles(List<String> keys) {
		keys.forEach(shortformService::deleteFiles);
	}

	private void notifyProcessed(ShortformDto shortform) {
		if (shortform.status() == ShortformStatus.READY) {
			notificationApplication.notify(shortform.userId(), NotificationType.SHORTFORM_READY, "숏폼이 올라갔습니다",
				"/shorts/" + shortform.id());
		} else {
			notificationApplication.notify(shortform.userId(), NotificationType.SHORTFORM_FAILED,
				"숏폼을 올리지 못했습니다", "/my-shorts");
		}
	}

	private List<ShortformView> views(List<ShortformDto> shortforms, Long viewerId) {
		if (shortforms.isEmpty()) {
			return List.of();
		}
		Set<Long> userIds = shortforms.stream().map(ShortformDto::userId).collect(Collectors.toSet());
		Map<Long, String> names = userService.displayNames(userIds);
		Map<Long, String> avatars = profileService.avatars(userIds);
		Set<Long> liked = reactionService.likedIds(viewerId,
			shortforms.stream().map(ShortformDto::id).toList());
		List<ShortformView> views = new ArrayList<>();
		for (ShortformDto shortform : shortforms) {
			Long uploader = shortform.userId();
			views.add(new ShortformView(shortform,
				new MemberCard(uploader, names.get(uploader), avatars.get(uploader)), liked.contains(shortform.id()),
				viewerId != null && viewerId.equals(uploader)));
		}
		return views;
	}

	/** 고를 수 있는 게임 (켜진 GAME 그룹의 켜진 코드) */
	private Set<String> games() {
		return codes(GAME_GROUP);
	}

	/** 그 게임의 포지션 (켜진 &lt;게임&gt;_POSITION 그룹의 켜진 코드). 없으면 빈 집합 */
	private Set<String> positions(String gameCode) {
		return gameCode == null || gameCode.isBlank() ? Set.of() : codes(gameCode.strip() + "_POSITION");
	}

	private Set<String> codes(String groupCode) {
		boolean enabled = codeService.getGroups().stream()
			.anyMatch(group -> group.groupCode().equals(groupCode) && group.enabled());
		return enabled
			? codeService.getCodes(groupCode, false).stream().map(CodeDto::code).collect(Collectors.toSet())
			: Set.of();
	}
}
