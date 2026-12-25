package com.moa.api.application.v1.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.moa.api.dto.user.MemberSearchItem;
import com.moa.api.service.user.MemberActivityPolicy;
import com.moa.api.service.user.MemberSearchService;

import lombok.RequiredArgsConstructor;

/**
 * 회원 찾기 (specs/008-party FR-033). 파티·길드의 초대 창이 쓴다. 관리자 계정은 회원 활동을 하지 않으므로 막는다.
 */
@Component
@RequiredArgsConstructor
public class MemberSearchApplication {

	private final MemberSearchService memberSearchService;
	private final MemberActivityPolicy memberActivityPolicy;

	@Transactional(readOnly = true)
	public Page<MemberSearchItem> search(Long userId, String nickname, Pageable pageable) {
		memberActivityPolicy.requireMember(userId);
		return memberSearchService.search(userId, nickname, pageable);
	}
}
