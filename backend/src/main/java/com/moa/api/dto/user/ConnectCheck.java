package com.moa.api.dto.user;

/**
 * moa 010 US5: 콜백(LINK)에서 미리 보는 연결 확인 결과 (specs/010-social-login contracts "콜백 mode=link").
 * 통과(OK)해도 연결은 계정 관리 탭의 로그인한 complete가 한다
 *
 * @param email 정규화한 제공자 이메일. 미인증이면 null
 */
public record ConnectCheck(Result result, String email) {

	public enum Result {
		/** 연결해도 된다 (연결 대기 쿠키로) */
		OK,
		/** 제공자가 이메일을 주지 않았거나 인증하지 않았다 (A014) */
		EMAIL_UNVERIFIED,
		/** 그 소셜 계정이 다른 회원에 연결돼 있다 (A012) */
		IN_USE,
		/** 그 이메일의 점유 주인이 다른 회원이다 (A015) */
		EMAIL_IN_USE
	}
}
