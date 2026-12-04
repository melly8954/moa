package com.moa.common.mail;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.moa.common.mail.AuthMailTemplates.Message;

/**
 * 인증 코드 메일의 내용 (specs/019-basic-signup US2-AC7, tasks T030).
 */
class AuthMailTemplatesTest {

	private static final String CODE = "042195";

	@Test
	@DisplayName("US2-AC7 코드 메일에는 6자리 코드, 만료 시간(10분), 쓰임(가입·재설정), 요청하지 않았다면 무시하라는 안내가 있다")
	void codeMailHasCodeExpiryPurposeAndIgnoreNotice() {
		Message signup = AuthMailTemplates.of(AuthMail.SIGNUP_CODE, CODE);
		Message reset = AuthMailTemplates.of(AuthMail.PASSWORD_RESET_CODE, CODE);

		for (Message message : new Message[] {signup, reset}) {
			assertThat(message.body()).contains(CODE)
				.contains("10분 안에 입력해 주세요")
				.contains("요청하지 않았다면 이 메일을 무시해 주세요");
		}
		assertThat(signup.subject()).contains("회원가입");
		assertThat(signup.body()).contains("회원가입 인증 코드");
		assertThat(reset.subject()).contains("비밀번호 재설정");
		assertThat(reset.body()).contains("비밀번호 재설정 인증 코드");
	}
}
