package com.moa.api.dto.user;

/**
 * 정지가 끝난 방법 (specs/021-member-suspension data-model). 기간이 지나 저절로 끝난 것은 저장하지 않고 읽을 때 {@link #EXPIRED}로 정한다.
 */
public enum SuspensionEndType {
	/** 관리자가 풀었다 */
	RELEASED,
	/** 관리자가 새 정지로 바꿨다 (spec D6) */
	REPLACED,
	/** 끝 시각이 지났다 (저장하지 않음) */
	EXPIRED
}
