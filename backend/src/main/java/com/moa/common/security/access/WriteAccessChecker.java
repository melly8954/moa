package com.moa.common.security.access;

/**
 * 로그인한 회원이 쓰기 요청을 할 수 있는지 (moa 021 읽기 전용 정지, specs/021-member-suspension FR-006~FR-008, research R2).
 * 구현은 회원 도메인이 한다. 018 {@link AccountAccessChecker}와 같은 모양이다.
 */
public interface WriteAccessChecker {

	/** 지금 읽기 전용 정지 중인가 */
	boolean isReadOnly(Long userId);

	/**
	 * 읽기 전용 정지 중이면 업무 오류(A406, details.until)를 던진다. 응답은 기존 예외 처리기가 만든다
	 */
	void requireWritable(Long userId);
}
