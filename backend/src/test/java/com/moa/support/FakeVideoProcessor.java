package com.moa.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import com.moa.common.helper.video.VideoProbe;
import com.moa.common.helper.video.VideoProcessingException;
import com.moa.common.helper.video.VideoProcessor;

/**
 * 테스트용 영상 처리기 (specs/015-game-shortform tasks T050). CI에 ffmpeg가 없어도 돌도록 실제 처리기 대신 쓴다.
 * 올리는 "영상"은 {@link #video} 글이다. 그 글을 읽어 길이·크기를 알려 주고, broken이면 압축에 실패한다.
 * 글이 아니면 영상이 아닌 파일로 본다.
 */
@Primary
@Component
public class FakeVideoProcessor implements VideoProcessor {

	private static final String HEADER = "fake-video";

	/** 이 내용의 파일을 올리면 그 길이·크기의 영상으로 읽힌다 */
	public static byte[] video(String format, long durationMs, int width, int height, boolean broken) {
		return (HEADER + " format=" + format + " duration=" + durationMs + " width=" + width + " height=" + height
			+ " broken=" + broken).getBytes(StandardCharsets.UTF_8);
	}

	/** 세로 9:16, 8초, 1080x1920 MP4 */
	public static byte[] portrait() {
		return video("mov,mp4,m4a,3gp,3g2,mj2", 8000, 1080, 1920, false);
	}

	@Override
	public VideoProbe probe(Path file) {
		Map<String, String> fields = read(file);
		return new VideoProbe(fields.get("format"), Long.parseLong(fields.get("duration")),
			Integer.parseInt(fields.get("width")), Integer.parseInt(fields.get("height")), 30, true);
	}

	@Override
	public boolean transcode(Path source, VideoProbe probe, Path targetDir) {
		if (Boolean.parseBoolean(read(source).get("broken"))) {
			throw new VideoProcessingException("깨진 영상입니다.");
		}
		boolean hd = probe.shortSide() > 720;
		try {
			Files.write(targetDir.resolve(SD), new byte[] {0, 0, 0, 24});
			if (hd) {
				Files.write(targetDir.resolve(HD), new byte[] {0, 0, 0, 32});
			}
			Files.write(targetDir.resolve(THUMBNAIL), new byte[] {(byte)0xFF, (byte)0xD8, (byte)0xFF});
		} catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
		return hd;
	}

	private static Map<String, String> read(Path file) {
		String text;
		try {
			text = Files.readString(file, StandardCharsets.UTF_8);
		} catch (IOException ex) {
			throw new VideoProcessingException("영상을 읽지 못했습니다.", ex);
		}
		if (!text.startsWith(HEADER)) {
			throw new VideoProcessingException("영상이 아닙니다.");
		}
		Map<String, String> fields = new HashMap<>();
		for (String part : text.substring(HEADER.length()).trim().split(" ")) {
			int eq = part.indexOf('=');
			fields.put(part.substring(0, eq), part.substring(eq + 1));
		}
		return fields;
	}
}
