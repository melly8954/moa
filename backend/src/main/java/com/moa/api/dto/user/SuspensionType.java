package com.moa.api.dto.user;

/**
 * 회원 정지 종류 (specs/021-member-suspension FR-002, spec 용어 "읽기 전용 정지"·"접속 차단 정지").
 */
public enum SuspensionType {
	/** 로그인은 되고 허용 목록 밖의 쓰기가 막힌다 (FR-006~FR-008) */
	READ_ONLY,
	/** 로그인하면 정지 안내만 보이고 기존 세션도 끊긴다 (FR-011) */
	ACCESS_BLOCKED
}
