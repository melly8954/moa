package com.moa.common.helper.video;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * 서버에 깔린 ffprobe·ffmpeg로 영상을 읽고 압축한다 (specs/015-game-shortform research R3).
 * H.264 High + AAC MP4, 짧은 쪽 sd 720·hd 1080, 60fps 이하, faststart. 썸네일은 1초 지점 JPEG(짧은 쪽 480).
 */
@Slf4j
@Component
public class FfmpegVideoProcessor implements VideoProcessor {

	private static final int SD_SIDE = 720;
	private static final int HD_SIDE = 1080;
	private static final int THUMBNAIL_SIDE = 480;
	private static final Duration PROBE_TIMEOUT = Duration.ofSeconds(30);
	private static final Duration TRANSCODE_TIMEOUT = Duration.ofMinutes(9);

	private final String ffmpeg;
	private final String ffprobe;
	private final ObjectMapper objectMapper;

	public FfmpegVideoProcessor(@Value("${app.shortform.ffmpeg:ffmpeg}") String ffmpeg,
		@Value("${app.shortform.ffprobe:ffprobe}") String ffprobe, ObjectMapper objectMapper) {
		this.ffmpeg = ffmpeg;
		this.ffprobe = ffprobe;
		this.objectMapper = objectMapper;
	}

	@Override
	public VideoProbe probe(Path file) {
		String json = run(List.of(ffprobe, "-v", "error", "-print_format", "json", "-show_format", "-show_streams",
			file.toString()), PROBE_TIMEOUT, file.getParent());
		JsonNode root = objectMapper.readTree(json);
		JsonNode video = null;
		boolean hasAudio = false;
		for (JsonNode stream : root.path("streams")) {
			String type = stream.path("codec_type").asString("");
			if ("video".equals(type) && video == null && !isAttachedPicture(stream)) {
				video = stream;
			} else if ("audio".equals(type)) {
				hasAudio = true;
			}
		}
		if (video == null) {
			throw new VideoProcessingException("영상 트랙이 없습니다.");
		}
		double seconds = root.path("format").path("duration").asDouble(video.path("duration").asDouble(0));
		int width = video.path("width").asInt(0);
		int height = video.path("height").asInt(0);
		if (seconds <= 0 || width <= 0 || height <= 0) {
			throw new VideoProcessingException("영상 길이나 크기를 읽지 못했습니다.");
		}
		if (isQuarterTurn(rotation(video))) {
			int swap = width;
			width = height;
			height = swap;
		}
		return new VideoProbe(root.path("format").path("format_name").asString(""), Math.round(seconds * 1000),
			width, height, fps(video.path("avg_frame_rate").asString("0/0")), hasAudio);
	}

	@Override
	public boolean transcode(Path source, VideoProbe probe, Path targetDir) {
		boolean hd = probe.shortSide() > SD_SIDE;
		encode(source, probe, targetDir.resolve(SD), Math.min(SD_SIDE, even(probe.shortSide())), "5M");
		if (hd) {
			encode(source, probe, targetDir.resolve(HD), Math.min(HD_SIDE, even(probe.shortSide())), "9M");
		}
		String at = probe.durationMs() > 1000 ? "1" : "0";
		run(List.of(ffmpeg, "-y", "-v", "error", "-ss", at, "-i", source.toString(), "-frames:v", "1", "-vf",
			scale(Math.min(THUMBNAIL_SIDE, even(probe.shortSide()))), "-q:v", "3",
			targetDir.resolve(THUMBNAIL).toString()), PROBE_TIMEOUT, targetDir);
		return hd;
	}

	private void encode(Path source, VideoProbe probe, Path target, int side, String maxRate) {
		List<String> command = new ArrayList<>(List.of(ffmpeg, "-y", "-v", "error", "-i", source.toString(),
			"-map", "0:v:0", "-map", "0:a:0?", "-vf", scale(side), "-c:v", "libx264", "-profile:v", "high",
			"-preset", "veryfast", "-crf", "21", "-maxrate", maxRate, "-bufsize", maxRate.replace("M", "") + "M",
			"-pix_fmt", "yuv420p"));
		if (probe.fps() > 60) {
			command.addAll(List.of("-r", "60"));
		}
		command.addAll(List.of("-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart", target.toString()));
		run(command, TRANSCODE_TIMEOUT, target.getParent());
	}

	/** 짧은 쪽을 side로 맞추고 긴 쪽은 비율대로(짝수) */
	private static String scale(int side) {
		return "scale='if(gt(iw,ih),-2," + side + ")':'if(gt(iw,ih)," + side + ",-2)'";
	}

	private static int even(int value) {
		return value - value % 2;
	}

	private String run(List<String> command, Duration timeout, Path workDir) {
		Path log = null;
		try {
			log = Files.createTempFile(workDir, "ffmpeg-", ".log");
			Path out = Files.createTempFile(workDir, "ffmpeg-", ".out");
			Process process = new ProcessBuilder(command).redirectOutput(out.toFile()).redirectError(log.toFile())
				.start();
			if (!process.waitFor(timeout.toSeconds(), TimeUnit.SECONDS)) {
				process.destroyForcibly();
				throw new VideoProcessingException("영상 처리가 제한 시간을 넘었습니다.");
			}
			String output = Files.readString(out, StandardCharsets.UTF_8);
			Files.deleteIfExists(out);
			if (process.exitValue() != 0) {
				String error = Files.readString(log, StandardCharsets.UTF_8);
				throw new VideoProcessingException("영상을 처리하지 못했습니다: " + tail(error));
			}
			return output;
		} catch (IOException ex) {
			throw new VideoProcessingException("ffmpeg를 실행하지 못했습니다: " + command.get(0), ex);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new VideoProcessingException("영상 처리가 중단됐습니다.", ex);
		} finally {
			deleteQuietly(log);
		}
	}

	private static void deleteQuietly(Path file) {
		if (file == null) {
			return;
		}
		try {
			Files.deleteIfExists(file);
		} catch (IOException ex) {
			log.warn("ffmpeg 기록 파일을 지우지 못했습니다: {}", file, ex);
		}
	}

	private static String tail(String text) {
		String trimmed = text.strip();
		return trimmed.length() <= 500 ? trimmed : trimmed.substring(trimmed.length() - 500);
	}

	private static boolean isAttachedPicture(JsonNode stream) {
		return stream.path("disposition").path("attached_pic").asInt(0) == 1;
	}

	/** 회전 정보: 옛 ffmpeg는 tags.rotate, 새 ffmpeg는 side_data_list[].rotation */
	private static int rotation(JsonNode video) {
		int rotate = video.path("tags").path("rotate").asInt(0);
		for (JsonNode side : video.path("side_data_list")) {
			if (side.has("rotation")) {
				rotate = side.path("rotation").asInt(0);
			}
		}
		return rotate;
	}

	private static boolean isQuarterTurn(int rotation) {
		return Math.abs(rotation) % 180 == 90;
	}

	private static double fps(String rate) {
		String[] parts = rate.split("/");
		try {
			double num = Double.parseDouble(parts[0]);
			double den = parts.length > 1 ? Double.parseDouble(parts[1]) : 1;
			return den == 0 ? 0 : num / den;
		} catch (NumberFormatException ex) {
			return 0;
		}
	}
}
