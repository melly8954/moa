package com.moa.common.helper.video;

/** 영상을 읽거나 압축하지 못했다. 깨진 파일, 영상이 아닌 파일, ffmpeg 실패 */
public class VideoProcessingException extends RuntimeException {

	public VideoProcessingException(String message) {
		super(message);
	}

	public VideoProcessingException(String message, Throwable cause) {
		super(message, cause);
	}
}
