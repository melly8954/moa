package com.moa.common.mail;

import org.jspecify.annotations.Nullable;

/**
 * 인증 메일을 보낸다 (specs/019-basic-signup research R5). 구현은 Gmail SMTP, 가짜(우편함), 끔 셋이다.
 * 키트에 메일 헬퍼가 생기면 이 구현만 바꾼다 (spec 가정).
 * 구현은 받는 주소와 코드를 로그에 남기지 않는다 (FR-020).
 */
public interface AuthMailSender {

	/** 메일을 보낼 수 있는 환경인지. 아니면 이메일 가입·재설정을 끈다 (FR-018) */
	boolean enabled();

	/**
	 * @param code 코드가 없는 메일(ALREADY_REGISTERED)은 null
	 * @throws RuntimeException 보내지 못함
	 */
	void send(String to, AuthMail mail, @Nullable String code);

	/**
	 * moa 018 US5: 계정 알림 메일 (관리자 삭제·복구, FR-024·FR-026). 구현은 받는 주소와 사유를 로그에 남기지 않는다 (FR-028)
	 *
	 * @throws RuntimeException 보내지 못함
	 */
	void sendNotice(String to, AuthMail mail, AccountNotice notice);

	/**
	 * moa 021: 정지·해제 알림 메일 (specs/021-member-suspension FR-012). 구현은 받는 주소와 사유를 로그에 남기지 않는다 (FR-018)
	 *
	 * @throws RuntimeException 보내지 못함
	 */
	void sendSuspension(String to, AuthMail mail, SuspensionNotice notice);
}
