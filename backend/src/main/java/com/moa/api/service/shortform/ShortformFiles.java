package com.moa.api.service.shortform;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.UUID;
import java.util.stream.Stream;

import org.springframework.core.io.InputStreamSource;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 숏폼 파일 폴더 (specs/015-game-shortform research R1). 숏폼 하나가 폴더 하나(`yyyy/MM/dd/<uuid>`)이고,
 * 그 안에 원본(처리가 끝나면 지운다), sd·hd MP4, 썸네일을 둔다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ShortformFiles {

	static final String SOURCE = "source";
	private static final String INCOMING = ".incoming";

	private final ShortformProperties properties;

	/** 받은 파일을 임시 파일로 옮긴다. 확인을 마치면 {@link #place}로 숏폼 폴더에 둔다 */
	public Path receive(InputStreamSource source) {
		try {
			Path dir = root().resolve(INCOMING);
			Files.createDirectories(dir);
			Path file = dir.resolve(UUID.randomUUID().toString());
			try (InputStream in = source.getInputStream()) {
				Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
			}
			return file;
		} catch (IOException ex) {
			throw new UncheckedIOException("올린 영상을 저장하지 못했습니다.", ex);
		}
	}

	/** 새 저장 키를 만들고 임시 파일을 그 폴더의 원본으로 옮긴다 */
	public String place(Path incoming, LocalDate today) {
		String key = "%d/%02d/%02d/%s".formatted(today.getYear(), today.getMonthValue(), today.getDayOfMonth(),
			UUID.randomUUID());
		try {
			Path dir = dir(key);
			Files.createDirectories(dir);
			Files.move(incoming, dir.resolve(SOURCE), StandardCopyOption.REPLACE_EXISTING);
			return key;
		} catch (IOException ex) {
			throw new UncheckedIOException("올린 영상을 옮기지 못했습니다.", ex);
		}
	}

	public Path dir(String key) {
		Path dir = root().resolve(key).normalize();
		if (!dir.startsWith(root())) {
			throw new IllegalArgumentException("잘못된 저장 키입니다: " + key);
		}
		return dir;
	}

	public Path source(String key) {
		return dir(key).resolve(SOURCE);
	}

	public Path file(String key, String name) {
		return dir(key).resolve(name);
	}

	/** 원본만 지운다 (처리가 끝난 뒤, FR-007) */
	public void deleteSource(String key) {
		deleteQuietly(source(key));
	}

	/** 숏폼 폴더를 통째로 지운다 (FR-015). 실패하면 기록만 남긴다: 행은 이미 지웠고 다음 정리에서 다시 볼 수 없다 */
	public void deleteAll(String key) {
		Path dir = dir(key);
		if (!Files.exists(dir)) {
			return;
		}
		try (Stream<Path> paths = Files.walk(dir)) {
			paths.sorted(Comparator.reverseOrder()).forEach(ShortformFiles::deleteQuietly);
		} catch (IOException ex) {
			log.error("숏폼 파일을 지우지 못했습니다: key={}", key, ex);
		}
	}

	/** 확인에 실패한 임시 파일을 지운다 */
	public void discard(Path incoming) {
		deleteQuietly(incoming);
	}

	private Path root() {
		return Path.of(properties.dir()).toAbsolutePath().normalize();
	}

	private static void deleteQuietly(Path file) {
		try {
			Files.deleteIfExists(file);
		} catch (IOException ex) {
			log.error("숏폼 파일을 지우지 못했습니다: {}", file, ex);
		}
	}
}
