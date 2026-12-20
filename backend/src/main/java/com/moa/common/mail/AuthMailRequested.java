package com.moa.common.mail;

import org.jspecify.annotations.Nullable;

/**
 * 커밋 뒤 보낼 인증 메일 (specs/019-basic-signup research R5). 받는 주소와 코드는 이 이벤트의 메모리에만 있고 저장하지 않는다.
 *
 * @param verificationId 보내지 못하면 SEND_FAILED로 바꿀 인증 코드 행
 * @param code 코드가 없는 메일은 null
 * @param notice moa 018: 관리자 삭제 안내(SIGNUP_BLOCKED_DELETED_BY_ADMIN)에 넣을 값. 그 밖은 null
 */
public record AuthMailRequested(Long verificationId, String to, AuthMail mail, @Nullable String code,
	@Nullable AccountNotice notice) {

	public AuthMailRequested(Long verificationId, String to, AuthMail mail, @Nullable String code) {
		this(verificationId, to, mail, code, null);
	}

	/** 받는 주소·코드가 로그에 찍히지 않게 한다 (FR-020) */
	@Override
	public String toString() {
		return "AuthMailRequested[verificationId=" + verificationId + ", mail=" + mail + "]";
	}
}
