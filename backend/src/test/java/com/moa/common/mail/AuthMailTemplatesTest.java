package com.moa.common.mail;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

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

	// moa 2026-12-13: 계정 알림의 문의 줄 (specs/018-member-withdrawal US5-AC16, tasks T088)
	@Test
	@DisplayName("018 US5-AC16 운영 이메일이 없으면 모든 계정 알림에 빈 문의 줄이 없고, 있으면 끝에 \"문의: {주소}\" 한 줄로 같다")
	void accountNoticeContactLine() {
		String address = "help@moa.example";
		AccountNotice deleted = new AccountNotice("사유", "2026-12-13 10:00", "2027-01-12 10:00", null);
		AccountNotice restored = new AccountNotice(null, "2026-12-13 10:00", null, null);
		SuspensionNotice suspended = new SuspensionNotice("읽기 전용", "뜻", "2026-12-13 10:00", null, "사유", null);
		SuspensionNotice released = new SuspensionNotice(null, null, "2026-12-13 10:00", null, null, null);
		List<Message> withoutAddress = List.of(AuthMailTemplates.notice(AuthMail.ACCOUNT_DELETED_BY_ADMIN, deleted),
			AuthMailTemplates.notice(AuthMail.SIGNUP_BLOCKED_DELETED_BY_ADMIN, deleted),
			AuthMailTemplates.notice(AuthMail.ACCOUNT_RESTORED_BY_ADMIN, restored),
			AuthMailTemplates.notice(AuthMail.ACCOUNT_RESTORED_STILL_LOCKED, restored),
			AuthMailTemplates.suspension(AuthMail.ACCOUNT_SUSPENDED, suspended),
			AuthMailTemplates.suspension(AuthMail.ACCOUNT_SUSPENSION_RELEASED, released));
		List<Message> withAddress = List.of(
			AuthMailTemplates.notice(AuthMail.ACCOUNT_DELETED_BY_ADMIN,
				new AccountNotice("사유", "2026-12-13 10:00", "2027-01-12 10:00", address)),
			AuthMailTemplates.notice(AuthMail.SIGNUP_BLOCKED_DELETED_BY_ADMIN,
				new AccountNotice(null, "2026-12-13 10:00", "2027-01-12 10:00", address)),
			AuthMailTemplates.notice(AuthMail.ACCOUNT_RESTORED_BY_ADMIN,
				new AccountNotice(null, "2026-12-13 10:00", null, address)),
			AuthMailTemplates.notice(AuthMail.ACCOUNT_RESTORED_STILL_LOCKED,
				new AccountNotice(null, "2026-12-13 10:00", null, address)),
			AuthMailTemplates.suspension(AuthMail.ACCOUNT_SUSPENDED,
				new SuspensionNotice("읽기 전용", "뜻", "2026-12-13 10:00", null, "사유", address)),
			AuthMailTemplates.suspension(AuthMail.ACCOUNT_SUSPENSION_RELEASED,
				new SuspensionNotice(null, null, "2026-12-13 10:00", null, null, address)));

		assertThat(withoutAddress).allSatisfy(message -> assertThat(message.body()).doesNotContain("문의")
			.doesNotContain("운영팀")
			.doesNotContain("null")
			.doesNotEndWith("\n"));
		assertThat(withAddress).allSatisfy(message -> assertThat(message.body()).endsWith("\n\n문의: " + address)
			.doesNotContain("답장해"));
	}

	// moa 2026-12-27: 관리자 탈퇴 취소 메일 (specs/018-member-withdrawal US6-AC4·AC5, FR-032, tasks T094)
	@Test
	@DisplayName("018 US6-AC4·AC5 탈퇴 취소 메일은 제목·처리 시각·로그인 안내가 있고, 운영 이메일이 있으면 "
		+ "\"직접 요청하지 않았다면 {주소}로 알려 주세요\", 없으면 그 줄이 없다")
	void withdrawalCanceledNotice() {
		String address = "help@moa.example";
		AccountNotice withAddress = new AccountNotice(null, "2026-12-27 10:00", null, address);
		AccountNotice withoutAddress = new AccountNotice(null, "2026-12-27 10:00", null, null);

		Message canceled = AuthMailTemplates.notice(AuthMail.ACCOUNT_WITHDRAWAL_CANCELED_BY_ADMIN, withAddress);
		Message stillLocked = AuthMailTemplates.notice(AuthMail.ACCOUNT_WITHDRAWAL_CANCELED_STILL_LOCKED, withAddress);
		Message noContact = AuthMailTemplates.notice(AuthMail.ACCOUNT_WITHDRAWAL_CANCELED_BY_ADMIN, withoutAddress);

		assertThat(List.of(canceled, stillLocked, noContact)).allSatisfy(message -> {
			assertThat(message.subject()).isEqualTo("[moa] 탈퇴 신청이 취소됐어요");
			assertThat(message.body()).startsWith("moa 관리자가 회원님의 탈퇴 신청을 취소해 계정을 되돌렸습니다.")
				.contains("처리 시각: 2026-12-27 10:00 (한국 시각)");
		});
		assertThat(canceled.body()).contains("이제 전처럼 로그인할 수 있습니다.")
			.endsWith("직접 요청하지 않았다면 help@moa.example로 알려 주세요.");
		assertThat(stillLocked.body()).contains("계정은 되돌렸지만 아직 로그인이 제한돼 있습니다.")
			.doesNotContain("로그인할 수 있습니다").endsWith("직접 요청하지 않았다면 help@moa.example로 알려 주세요.");
		assertThat(noContact.body()).endsWith("이제 전처럼 로그인할 수 있습니다.").doesNotContain("직접 요청하지 않았다면");
	}
}
