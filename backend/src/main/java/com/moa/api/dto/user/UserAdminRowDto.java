package com.moa.api.dto.user;

import java.time.LocalDateTime;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.role.GrantBlock;
import com.moa.api.dto.role.RoleUserDto;
import com.moa.common.security.oauth.SocialProvider;

/**
 * 사용자 관리 목록·하나 조회의 한 줄 (moa, specs/002-admin-users FR-006). 업무 역할은 보기만 한다.
 *
 * @param accessRoles 받은 역할 (만든 순서). 회원은 비어 있다
 * @param superAdmin moa: 최고 관리자 역할을 가졌나 (2026-11-21)
 * @param protection moa: 요청한 사람이 이 계정을 다룰 수 없는 이유. 다룰 수 있으면 null (research R10)
 * @param purgeAt moa 018 US5: 지운 계정의 완전 삭제 예정일. 지우지 않았으면 null
 * @param restorable moa 018 US5: 관리자가 복구할 수 있는지 (회원, 지운 지 30일 안)
 * @param noticeChannel moa 018 US5: 알림 메일을 보낼 곳. 하나 조회에서만 채운다
 * @param socialProviders moa: 연결된 소셜 제공자 ({@link SocialProvider} 순서). 없으면 비어 있다 (FR-004, research R17)
 * @param suspension moa 021: 지금 걸린 정지. 정지 중이 아니면 null (specs/021-member-suspension research R8)
 */
public record UserAdminRowDto(UserAdminDto user, List<RoleUserDto.RoleRef> accessRoles, boolean superAdmin,
	GrantBlock protection, List<SocialProvider> socialProviders, @Nullable LocalDateTime purgeAt, boolean restorable,
	@Nullable NoticeChannel noticeChannel, @Nullable SuspensionDto suspension) {
}
