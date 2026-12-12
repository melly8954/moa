package com.moa.common.mail;

import org.jspecify.annotations.Nullable;

/**
 * 보내지 않는다 (specs/019-basic-signup FR-018). 이메일 가입·재설정이 꺼진다 (A504).
 */
public class OffAuthMailSender implements AuthMailSender {

	@Override
	public boolean enabled() {
		return false;
	}

	@Override
	public void send(String to, AuthMail mail, @Nullable String code) {
		throw new IllegalStateException("메일이 꺼진 환경입니다.");
	}

	@Override
	public void sendNotice(String to, AuthMail mail, AccountNotice notice) {
		throw new IllegalStateException("메일이 꺼진 환경입니다.");
	}

	@Override
	public void sendSuspension(String to, AuthMail mail, SuspensionNotice notice) {
		throw new IllegalStateException("메일이 꺼진 환경입니다.");
	}
}
