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
			// moa 022: 네이버로 처음 로그인할 때 이메일 확인 (specs/022-naver-login FR-005, contracts "메일")
			case SOCIAL_EMAIL_CODE -> new Message("[moa] 네이버 로그인 이메일 확인 코드",
				"네이버로 moa에 처음 로그인해 이 이메일이 내 것인지 확인하는 코드입니다.\n\n" + code
					+ "\n\n10분 안에 입력해 주세요.\n" + "요청하지 않았다면 이 메일을 무시해 주세요.");
			case ALREADY_REGISTERED -> new Message("[moa] 이미 가입된 이메일입니다",
				"이 이메일은 이미 moa에 가입돼 있습니다.\n\n"
					+ "아이디·비밀번호를 잊었다면 로그인 화면의 \"아이디·비밀번호 찾기\"를 이용해 주세요.\n"
				// moa 022: 제공자 이름을 지금 켤 수 있는 것으로 (2026-12-13, 디스코드는 아직 없다)
					+ "소셜 계정(구글, 네이버)으로 로그인해 왔다면 그 계정으로 로그인해 주세요.\n\n"
					+ "요청하지 않았다면 이 메일을 무시해 주세요.");
			case SIGNUP_BLOCKED_DELETED_BY_ADMIN, ACCOUNT_DELETED_BY_ADMIN, ACCOUNT_RESTORED_BY_ADMIN,
				ACCOUNT_RESTORED_STILL_LOCKED, ACCOUNT_WITHDRAWAL_CANCELED_BY_ADMIN,
				ACCOUNT_WITHDRAWAL_CANCELED_STILL_LOCKED,
				ACCOUNT_SUSPENDED, ACCOUNT_SUSPENSION_RELEASED ->
				throw new IllegalArgumentException("계정 알림은 notice()·suspension()으로 만든다: " + mail);
		};
	}

	/**
	 * moa 018 US5: 관리자 삭제·복구 알림과, 가입 코드 대신 보내는 관리자 삭제 안내 (specs/018-member-withdrawal contracts "메일",
	 * FR-024·FR-026, US5-AC14·AC15). 운영 이메일이 없으면 문의 줄과 "문의하면 복구" 문장을 통째로 뺀다 (US5-AC16, 2026-12-13)
	 */
	public static Message notice(AuthMail mail, AccountNotice notice) {
		String address = notice.supportAddress();
		return switch (mail) {
			case ACCOUNT_DELETED_BY_ADMIN -> new Message("[moa] 관리자가 계정을 탈퇴 처리했어요",
				"moa 관리자가 회원님의 계정을 탈퇴 처리했습니다.\n\n"
					+ "사유: " + notice.reason() + "\n"
					+ "처리 시각: " + notice.processedAt() + " (한국 시각)\n"
					+ "완전 삭제 예정일: " + notice.purgeAt() + " (한국 시각)\n\n"
					+ "완전 삭제 전까지는 로그인할 수 없고, 그 뒤에는 계정과 개인정보를 되돌릴 수 없습니다."
					+ (address == null ? "" : "\n완전 삭제 전까지는 운영 이메일로 문의하면 복구할 수 있습니다.")
					+ contact(address));
			// 사유는 넣지 않는다 (삭제 알림 메일에 이미 있다). 이 메일은 이메일 주인이 아닌 사람이 요청했을 수도 있다
			case SIGNUP_BLOCKED_DELETED_BY_ADMIN -> new Message("[moa] 관리자가 삭제한 계정의 이메일이에요",
				"이 이메일을 쓰는 moa 계정은 관리자에 의해 삭제됐습니다. 그래서 이 이메일로 새로 가입할 수 없습니다.\n\n"
					+ "완전 삭제 예정일: " + notice.purgeAt() + " (한국 시각)\n"
					+ (address == null ? "" : "이 날짜 전까지는 운영 이메일로 문의하면 계정을 복구할 수 있습니다.\n")
					+ "\n요청하지 않았다면 이 메일을 무시해 주세요."
					+ contact(address));
			case ACCOUNT_RESTORED_BY_ADMIN -> new Message("[moa] 계정이 복구됐어요",
				"moa 관리자가 회원님의 계정을 복구했습니다.\n\n"
					+ "처리 시각: " + notice.processedAt() + " (한국 시각)\n\n"
					+ "이제 전처럼 로그인할 수 있습니다."
					+ contact(address));
			case ACCOUNT_RESTORED_STILL_LOCKED -> new Message("[moa] 계정이 복구됐어요",
				"moa 관리자가 회원님의 계정을 복구했습니다.\n\n"
					+ "처리 시각: " + notice.processedAt() + " (한국 시각)\n\n"
					+ "계정은 복구됐지만 아직 로그인이 제한돼 있습니다."
					+ contact(address));
			// moa 018 US6 (2026-12-27): 관리자 탈퇴 취소. 운영 이메일이 있으면 "직접 요청하지 않았다면" 줄이 문의 줄을 대신한다
			case ACCOUNT_WITHDRAWAL_CANCELED_BY_ADMIN -> new Message("[moa] 탈퇴 신청이 취소됐어요",
				"moa 관리자가 회원님의 탈퇴 신청을 취소해 계정을 되돌렸습니다.\n\n"
					+ "처리 시각: " + notice.processedAt() + " (한국 시각)\n\n"
					+ "이제 전처럼 로그인할 수 있습니다."
					+ notRequested(address));
			case ACCOUNT_WITHDRAWAL_CANCELED_STILL_LOCKED -> new Message("[moa] 탈퇴 신청이 취소됐어요",
				"moa 관리자가 회원님의 탈퇴 신청을 취소해 계정을 되돌렸습니다.\n\n"
					+ "처리 시각: " + notice.processedAt() + " (한국 시각)\n\n"
					+ "계정은 되돌렸지만 아직 로그인이 제한돼 있습니다."
					+ notRequested(address));
			default -> throw new IllegalArgumentException("계정 알림이 아니다: " + mail);
		};
	}

	/** moa 018 US6: 운영 이메일이 있으면 "직접 요청하지 않았다면 {운영 이메일}로 알려 주세요." 줄, 없으면 빈 글 (US5-AC16과 같은 규칙) */
	private static String notRequested(@Nullable String address) {
		return address == null ? "" : "\n\n직접 요청하지 않았다면 " + address + "로 알려 주세요.";
	}

	/**
	 * moa 021: 정지·해제 알림 (specs/021-member-suspension contracts "메일", FR-012).
	 * moa 2026-12-13: 운영 이메일이 없으면 문의 줄을 뺀다 (018 US5-AC16과 같은 모양)
	 */
	public static Message suspension(AuthMail mail, SuspensionNotice notice) {
		String contact = contact(notice.supportAddress());
		return switch (mail) {
			case ACCOUNT_SUSPENDED -> new Message("[moa] 계정 이용이 정지됐어요",
				"moa 관리자가 회원님의 계정 이용을 정지했습니다.\n\n"
					+ "정지 종류: " + notice.type() + "\n"
					+ notice.typeMeaning() + "\n"
					+ "시작: " + notice.processedAt() + " (한국 시각)\n"
					+ "끝: " + (notice.endsAt() == null ? "해제될 때까지" : notice.endsAt() + " (한국 시각)") + "\n"
					+ "사유: " + notice.reason()
					+ contact);
			case ACCOUNT_SUSPENSION_RELEASED -> new Message("[moa] 계정 정지가 풀렸어요",
				"moa 관리자가 회원님의 계정 정지를 풀었습니다.\n\n"
					+ "푼 시각: " + notice.processedAt() + " (한국 시각)\n\n"
					+ "이제 전처럼 이용할 수 있습니다."
					+ contact);
			default -> throw new IllegalArgumentException("정지 알림이 아니다: " + mail);
		};
	}

	/**
	 * moa 2026-12-13: 계정 알림 끝의 문의 줄. 운영 이메일이 있으면 빈 줄 하나 뒤에 "문의: {주소}", 없으면 빈 글
	 * (018 US5-AC16. 예전에는 주소가 없으면 "운영팀에 문의해 주세요."만 남았다)
	 */
	static String contact(@Nullable String address) {
		return address == null ? "" : "\n\n문의: " + address;
	}
}
