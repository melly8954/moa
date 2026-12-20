package com.moa.common.mail;

/**
 * moa 021: 정지·해제 알림 메일을 보내 달라는 요청. 정지·해제 트랜잭션이 남기고, 커밋된 뒤 따로 보낸다
 * (specs/021-member-suspension research R9). 받는 주소·사유가 들어 있으므로 toString을 막는다 (FR-018)
 */
public record SuspensionNoticeRequested(String to, AuthMail mail, SuspensionNotice notice) {

	@Override
	public String toString() {
		return "SuspensionNoticeRequested[mail=" + mail + "]";
	}
}
