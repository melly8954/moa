package com.moa.api.service.user;

import java.time.LocalDateTime;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.moa.api.dto.user.NoticeChannel;
import com.moa.api.entity.user.UserEmail;
import com.moa.api.repository.reader.user.UserEmailReader;
import com.moa.api.repository.reader.user.UserSocialAccountReader;
import com.moa.common.mail.AccountNotice;
import com.moa.common.mail.AccountNoticeRequested;
import com.moa.common.mail.AuthMail;
import com.moa.common.mail.AuthMailProperties;

import lombok.RequiredArgsConstructor;

/**
 * moa 018 US5: 관리자가 지우거나 복구한 회원에게 보낼 알림 (specs/018-member-withdrawal FR-024~FR-026, research R15·R16).
 * 받는 주소를 고르고 메일 요청 이벤트를 남긴다. 메일은 트랜잭션이 커밋된 뒤 따로 보낸다(AccountNoticeMailListener).
 * 부르는 쪽의 트랜잭션에서 부른다. 주소·사유를 로그에 남기지 않는다 (FR-028)
 */
@Service
@RequiredArgsConstructor
public class AdminDeletionNoticeService {

	private final UserEmailReader userEmailReader;
	private final UserSocialAccountReader userSocialAccountReader;
	private final AuthMailProperties authMailProperties;
	private final WithdrawalProperties withdrawalProperties;
	private final ApplicationEventPublisher eventPublisher;

	/** 보낼 주소가 어디인지 (관리자 화면 미리 보기, 주소 원문은 주지 않는다) */
	public NoticeChannel channelOf(Long userId) {
		if (userEmailReader.findByUserId(userId).isPresent()) {
			return NoticeChannel.MEMBER_EMAIL;
		}
		return userSocialAccountReader.findEarliestEmail(userId).isPresent() ? NoticeChannel.SOCIAL_EMAIL
			: NoticeChannel.NONE;
	}

	/**
	 * 관리자가 지웠다는 메일을 요청한다. 보낼 주소가 없으면 아무것도 하지 않는다
	 *
	 * @param deletedAt 지운 시각. 완전 삭제 예정일은 여기에 유예 기간을 더한다 (파기 기준과 같다)
	 */
	public void requestDeleted(Long userId, String reason, LocalDateTime deletedAt) {
		addressOf(userId).ifPresent(to -> eventPublisher.publishEvent(new AccountNoticeRequested(to,
			AuthMail.ACCOUNT_DELETED_BY_ADMIN, new AccountNotice(reason, format(deletedAt),
				format(withdrawalProperties.purgeAt(deletedAt)), supportContact()))));
	}

	/**
	 * 관리자가 복구했다는 메일을 요청한다. 보낼 주소가 없으면 아무것도 하지 않는다
	 *
	 * @param stillLocked moa 2026-12-13: 관리자 잠금이 남아 아직 로그인할 수 없으면 true (018 US5-AC15)
	 */
	public void requestRestored(Long userId, LocalDateTime restoredAt, boolean stillLocked) {
		AuthMail mail = stillLocked ? AuthMail.ACCOUNT_RESTORED_STILL_LOCKED : AuthMail.ACCOUNT_RESTORED_BY_ADMIN;
		addressOf(userId).ifPresent(to -> eventPublisher.publishEvent(new AccountNoticeRequested(to, mail,
			new AccountNotice(null, format(restoredAt), null, supportContact()))));
	}

	/**
	 * moa 018 US6: 관리자가 탈퇴 신청을 취소했다는 메일을 요청한다 (FR-032, 2026-12-27). 보낼 주소가 없으면 아무것도 하지 않는다
	 *
	 * @param stillLocked 관리자 잠금이 남아 아직 로그인할 수 없으면 true (US6-AC5)
	 */
	public void requestWithdrawalCanceled(Long userId, LocalDateTime canceledAt, boolean stillLocked) {
		AuthMail mail = stillLocked ? AuthMail.ACCOUNT_WITHDRAWAL_CANCELED_STILL_LOCKED
			: AuthMail.ACCOUNT_WITHDRAWAL_CANCELED_BY_ADMIN;
		addressOf(userId).ifPresent(to -> eventPublisher.publishEvent(new AccountNoticeRequested(to, mail,
			new AccountNotice(null, format(canceledAt), null, supportContact()))));
	}

	/** 안내에 보일 운영 이메일. 없으면 null (FR-025) */
	public @Nullable String supportContact() {
		return authMailProperties.supportContact();
	}

	/** 회원 이메일 → 먼저 연결한 소셜 계정의 이메일 → 없음 */
	private Optional<String> addressOf(Long userId) {
		Optional<String> memberEmail = userEmailReader.findByUserId(userId).map(UserEmail::getEmail);
		return memberEmail.isPresent() ? memberEmail : userSocialAccountReader.findEarliestEmail(userId);
	}

	private static String format(LocalDateTime time) {
		return NoticeTimes.format(time);
	}
}
