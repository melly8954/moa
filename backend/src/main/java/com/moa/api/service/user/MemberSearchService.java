package com.moa.api.service.user;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.moa.api.dto.user.MemberSearchItem;
import com.moa.api.repository.reader.user.MemberSearchReader;
import com.moa.common.audit.AuditProperties;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.response.ErrorResponse.FieldError;

import lombok.RequiredArgsConstructor;

/**
 * 회원 찾기 (specs/008-party FR-033). 파티·길드 초대가 함께 쓴다. 나, 관리자·운영자 계정, 시스템 계정, 탈퇴한 회원은 빠진다.
 */
@Service
@RequiredArgsConstructor
public class MemberSearchService {

	static final int MAX_LENGTH = 20;

	private final MemberSearchReader memberSearchReader;
	private final AuditProperties auditProperties;

	/**
	 * @throws ServiceException 닉네임이 비었거나 20자를 넘으면 V001
	 */
	public Page<MemberSearchItem> search(Long viewerUserId, String nickname, Pageable pageable) {
		String key = NicknamePolicy.key(nickname);
		if (key.isEmpty() || key.length() > MAX_LENGTH) {
			throw new ServiceException(ErrorCode.INVALID_INPUT, ErrorCode.INVALID_INPUT.getMessage(),
				List.of(new FieldError("nickname", "닉네임을 1~" + MAX_LENGTH + "자로 적어 주세요.")));
		}
		return memberSearchReader.search(key, List.of(viewerUserId, auditProperties.systemActorId()), pageable);
	}
}
