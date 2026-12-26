package com.moa.common.helper.video;

/**
 * 영상 파일을 읽은 결과 (ffprobe).
 *
 * @param formatName 컨테이너 이름 (예: "mov,mp4,m4a,3gp,3g2,mj2", "matroska,webm")
 * @param durationMs 길이 (ms)
 * @param width 너비. 회전 정보(세로로 찍은 휴대폰 영상)를 반영한 값
 * @param height 높이. 회전 정보를 반영한 값
 * @param fps 초당 프레임. 모르면 0
 * @param hasAudio 소리 트랙이 있는지
 */
public record VideoProbe(String formatName, long durationMs, int width, int height, double fps, boolean hasAudio) {

	/** 짧은 쪽 길이 (화질 기준, specs/015-game-shortform research R3) */
	public int shortSide() {
		return Math.min(width, height);
	}
}
