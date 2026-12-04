package com.moa.api.entity.auth;

/**
 * 이메일 인증 코드 상태 (specs/019-basic-signup data-model "상태").
 */
public enum VerificationStatus {
	/** 코드를 기다린다 */
	PENDING,
	/** 코드를 맞혔다. 맞힌 뒤 30분 안에 가입·재설정에 한 번 쓴다 */
	VERIFIED,
	/** 가입·재설정에 썼다 */
	CONSUMED,
	/** 같은 이메일·쓰임의 새 요청이 와서 버렸다 */
	REVOKED,
	/** 정한 횟수만큼 틀려 버렸다 */
	LOCKED,
	/** 메일을 보내지 못했다. 발송 제한에 세지 않는다 */
	SEND_FAILED
}
