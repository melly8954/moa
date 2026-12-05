package com.moa.api.application.v1.auth;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import com.moa.api.service.user.AdminDeletionNoticeService;

import lombok.RequiredArgsConstructor;

/**
 * moa 018 US5: 운영 이메일 (specs/018-member-withdrawal FR-025, research R16). 로그인 화면이 관리자 삭제 안내에 보인다
 */
@Component
@RequiredArgsConstructor
public class SupportContactApplication {

	private final AdminDeletionNoticeService adminDeletionNoticeService;

	public @Nullable String supportEmail() {
		return adminDeletionNoticeService.supportContact();
	}
}
