package com.moa.api.dto.shortform;

/** 탐색 탭 (specs/015-game-shortform FR-011). 팔로잉은 014 구현 때 더한다 */
public enum ShortformTab {
	/** 올린 최근 순. 홈 세로 피드도 이 순서다 (FR-017) */
	LATEST,
	/** 지난 7일 받은 좋아요 많은 순, 같으면 최근 순 */
	POPULAR
}
