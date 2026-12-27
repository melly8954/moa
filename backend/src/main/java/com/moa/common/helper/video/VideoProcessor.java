package com.moa.common.helper.video;

import java.nio.file.Path;

/**
 * 영상 읽기와 재생용 압축 (specs/015-game-shortform research R1·R3). 실제 구현은 서버의 ffmpeg를 부른다
 * (FfmpegVideoProcessor). 외부 영상 서비스로 옮길 때는 이 뒤를 바꾼다.
 */
public interface VideoProcessor {

	/** sd 파일 이름 (짧은 쪽 720 또는 원본 크기) */
	String SD = "sd.mp4";
	/** hd 파일 이름 (짧은 쪽 1080). 원본의 짧은 쪽이 720보다 클 때만 만든다 */
	String HD = "hd.mp4";
	/** 썸네일 파일 이름 (1초 지점 JPEG) */
	String THUMBNAIL = "thumbnail.jpg";

	/**
	 * 영상 파일을 읽는다.
	 *
	 * @throws VideoProcessingException 영상이 아니거나 깨진 파일
	 */
	VideoProbe probe(Path file);

	/**
	 * 재생용 MP4(sd, 필요하면 hd)와 썸네일을 targetDir에 만든다.
	 *
	 * @return hd를 만들었는지
	 * @throws VideoProcessingException 압축 실패
	 */
	boolean transcode(Path source, VideoProbe probe, Path targetDir);
}
