package com.moa.common.mail;

/**
 * moa 018 US5: 계정 알림 메일을 보내 달라는 요청. 지우기·복구 트랜잭션이 남기고, 커밋된 뒤 따로 보낸다
 * (specs/018-member-withdrawal research R15). 받는 주소·사유가 들어 있으므로 toString을 막는다 (FR-028)
 */
public record AccountNoticeRequested(String to, AuthMail mail, AccountNotice notice) {

	@Override
	public String toString() {
		return "AccountNoticeRequested[mail=" + mail + "]";
	}
}
