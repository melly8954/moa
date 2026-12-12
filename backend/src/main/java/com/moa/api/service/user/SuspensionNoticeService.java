package com.moa.api.service.user;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.moa.api.dto.user.NoticeChannel;
import com.moa.api.dto.user.SuspensionDto;
import com.moa.api.dto.user.SuspensionType;
import com.moa.api.entity.user.UserEmail;
import com.moa.api.repository.reader.user.UserEmailReader;
import com.moa.api.repository.reader.user.UserSocialAccountReader;
import com.moa.common.mail.AuthMail;
import com.moa.common.mail.AuthMailProperties;
import com.moa.common.mail.SuspensionNotice;
import com.moa.common.mail.SuspensionNoticeRequested;

import lombok.RequiredArgsConstructor;

/**
 * 정지·해제 알림 메일 요청 (specs/021-member-suspension FR-012, research R9). 받는 주소를 고르고 메일 요청 이벤트를 남긴다.
 * 메일은 트랜잭션이 커밋된 뒤 따로 보낸다(AccountNoticeMailListener). 받는 주소 순서는 018 {@code AdminDeletionNoticeService}와 같다:
 * 회원 이메일 → 먼저 연결한 소셜 계정의 이메일 → 보내지 않음. Service가 Service를 부르지 않아 같은 순서를 여기서 다시 쓴다.
 * 주소·사유를 로그에 남기지 않는다 (FR-018)
 */
@Service
@RequiredArgsConstructor
public class SuspensionNoticeService {

	private static final ZoneId NOTICE_ZONE = ZoneId.of("Asia/Seoul");
	private static final DateTimeFormatter NOTICE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

	private final UserEmailReader userEmailReader;
	private final UserSocialAccountReader userSocialAccountReader;
	private final AuthMailProperties authMailProperties;
	private final ApplicationEventPublisher eventPublisher;

	/** 보낼 주소가 어디인지 (정지 창 미리 보기, 주소 원문은 주지 않는다) */
	public NoticeChannel channelOf(Long userId) {
		if (userEmailReader.findByUserId(userId).isPresent()) {
			return NoticeChannel.MEMBER_EMAIL;
		}
		return userSocialAccountReader.findEarliestEmail(userId).isPresent() ? NoticeChannel.SOCIAL_EMAIL
			: NoticeChannel.NONE;
	}

	/** 정지 메일(바꾸기도 새 정지 메일 한 통, spec D6). 보낼 주소가 없으면 아무것도 하지 않는다 */
	public void requestSuspended(Long userId, SuspensionDto suspension) {
		addressOf(userId).ifPresent(to -> eventPublisher.publishEvent(new SuspensionNoticeRequested(to,
			AuthMail.ACCOUNT_SUSPENDED,
			new SuspensionNotice(typeName(suspension.type()), typeMeaning(suspension.type()),
				format(suspension.startedAt()), suspension.endsAt() == null ? null : format(suspension.endsAt()),
				suspension.reason(), authMailProperties.supportContact()))));
	}

	/** 관리자 해제 메일. 저절로 끝날 때는 부르지 않는다 (spec D7). 보낼 주소가 없으면 아무것도 하지 않는다 */
	public void requestReleased(Long userId, LocalDateTime releasedAt) {
		addressOf(userId).ifPresent(to -> eventPublisher.publishEvent(new SuspensionNoticeRequested(to,
			AuthMail.ACCOUNT_SUSPENSION_RELEASED,
			new SuspensionNotice(null, null, format(releasedAt), null, null, authMailProperties.supportContact()))));
	}

	private Optional<String> addressOf(Long userId) {
		Optional<String> memberEmail = userEmailReader.findByUserId(userId).map(UserEmail::getEmail);
		return memberEmail.isPresent() ? memberEmail : userSocialAccountReader.findEarliestEmail(userId);
	}

	private static String typeName(SuspensionType type) {
		return switch (type) {
			case READ_ONLY -> "읽기 전용";
			case ACCESS_BLOCKED -> "접속 차단";
		};
	}

	private static String typeMeaning(SuspensionType type) {
		return switch (type) {
			case READ_ONLY -> "로그인해 볼 수는 있지만 글·파티·메시지 같은 쓰기는 할 수 없습니다. 고객센터 문의는 할 수 있습니다.";
			case ACCESS_BLOCKED -> "정지가 끝날 때까지 로그인할 수 없습니다. 로그인해 있던 기기도 모두 로그아웃됩니다.";
		};
	}

	private static String format(LocalDateTime time) {
		return time.atZone(ZoneId.systemDefault()).withZoneSameInstant(NOTICE_ZONE).format(NOTICE_TIME);
	}
}
