package com.moa.common.mail;

import org.jspecify.annotations.Nullable;

/**
 * 인증 메일 제목·본문 (specs/019-basic-signup US2-AC7, US5-AC6). 한국어 하나, 일반 글.
 */
public final class AuthMailTemplates {

	private AuthMailTemplates() {
	}

	public record Message(String subject, String body) {
	}

	public static Message of(AuthMail mail, @Nullable String code) {
		return switch (mail) {
			case SIGNUP_CODE -> new Message("[moa] 회원가입 인증 코드",
				"moa 회원가입 인증 코드입니다.\n\n" + code + "\n\n10분 안에 입력해 주세요.\n"
					+ "요청하지 않았다면 이 메일을 무시해 주세요.");
			case PASSWORD_RESET_CODE -> new Message("[moa] 비밀번호 재설정 인증 코드",
				"moa 비밀번호 재설정 인증 코드입니다.\n\n" + code + "\n\n10분 안에 입력해 주세요.\n"
					+ "요청하지 않았다면 이 메일을 무시해 주세요. 비밀번호는 바뀌지 않습니다.");
			case ALREADY_REGISTERED -> new Message("[moa] 이미 가입된 이메일입니다",
				"이 이메일은 이미 moa에 가입돼 있습니다.\n\n"
					+ "아이디·비밀번호를 잊었다면 로그인 화면의 \"아이디·비밀번호 찾기\"를 이용해 주세요.\n"
					+ "소셜 계정(구글, 디스코드)으로 로그인해 왔다면 그 계정으로 로그인해 주세요.\n\n"
					+ "요청하지 않았다면 이 메일을 무시해 주세요.");
		};
	}
}
