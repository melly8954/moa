package com.moa.api.controller.v1.admin.user.response;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.role.GrantBlock;
import com.moa.api.dto.user.NoticeChannel;
import com.moa.api.dto.user.PurgePendingStatus;
import com.moa.api.dto.user.SuspensionType;
import com.moa.api.dto.user.UserAdminDto;
import com.moa.api.dto.user.UserAdminRowDto;
import com.moa.common.response.ApiTimes;
import com.moa.common.security.Role;
import com.moa.common.security.oauth.SocialProvider;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "사용자 (관리)")
public record UserAdminResponse(
	@Schema(description = "사용자 ID") Long id,
	@Schema(description = "로그인 아이디", example = "hong") String loginId,
	@Schema(description = "이름", example = "홍길동") String name,
	@Schema(description = "계정 종류 (moa: USER 회원, ADMIN 관리자 계정)", example = "USER") Role role,
	@Schema(description = "잠김 여부") boolean locked,
	@Schema(description = "잠근 시각 (시간대 포함). 잠기지 않았으면 없다") @Nullable OffsetDateTime lockedAt,
	@Schema(description = "임시 비밀번호를 받아 아직 바꾸지 않았다") boolean passwordChangeRequired,
	@Schema(description = "비밀번호로 로그인하는 계정인지. false(소셜)면 비밀번호 초기화를 할 수 없다") boolean hasPassword,
	@Schema(description = "만든 시각 (시간대 포함)") OffsetDateTime createdAt,
	@Schema(description = "moa: 받은 역할 (specs/002-admin-users FR-006). 목록·하나 조회에서만 채우고 "
		+ "바꾸기 응답에서는 비어 있다. 회원은 비어 있다") List<AccessRoleRef> accessRoles,
	@Schema(description = "moa: 최고 관리자 역할을 가졌나. 목록·하나 조회에서만 채운다") boolean superAdmin,
	@Schema(description = "moa: 요청한 사람이 이 계정을 다룰 수 없는 이유 (research R10). 다룰 수 있으면 null. "
		+ "목록·하나 조회에서만 채운다") @Nullable GrantBlock protection,
	@Schema(description = "moa: 연결된 소셜 제공자 (specs/002-admin-users FR-004). 없으면 빈 목록. "
		+ "목록·하나 조회에서만 채우고 바꾸기 응답에서는 비어 있다") List<SocialProvider> socialProviders,
	@Schema(description = "moa 018: 관리자가 지운 시각. 지우지 않았으면 없다") @Nullable OffsetDateTime deletedAt,
	@Schema(description = "moa 018: 관리자 삭제 사유. 지우지 않았으면 없다") @Nullable String deletedReason,
	@Schema(description = "moa 018: 완전 삭제 예정 시각 (지운 때 + 30일, US6: 탈퇴 예정은 탈퇴한 때 + 30일). "
		+ "지우지 않았거나 지운 관리자 계정이면 없다") @Nullable OffsetDateTime purgeAt,
	@Schema(description = "moa 018: 관리자가 복구할 수 있는지 (회원, 지운 지 30일 안. US6: 탈퇴 예정은 탈퇴한 지 30일 안)") boolean restorable,
	@Schema(description = "moa 018: 알림 메일을 보낼 곳 (MEMBER_EMAIL·SOCIAL_EMAIL·NONE). 하나 조회에서만 채운다. 주소 원문은 없다",
		nullable = true) @Nullable NoticeChannel noticeChannel,
	@Schema(description = "moa 021: 지금 걸린 정지 (종류·끝 시각). 정지 중이 아니면 null. 목록·하나 조회에서만 채운다",
		nullable = true) @Nullable SuspensionRef suspension,
	@Schema(description = "moa 018 US6: 파기 예정 계정의 상태 (WITHDRAWAL 탈퇴 예정, DELETION 삭제 예정, "
		+ "DELETED_NOT_PURGED 지운 관리자 계정·파기 안 함). 탈퇴도 삭제도 아니면 null",
		nullable = true) @Nullable PurgePendingStatus pendingStatus,
	@Schema(description = "moa 018 US6: 요청 시각 (탈퇴한 때, 없으면 지운 때). 둘 다 없으면 없다") @Nullable OffsetDateTime requestedAt,
	@Schema(description = "moa 018 US6: 스스로 탈퇴한 시각. 탈퇴하지 않았으면 없다") @Nullable OffsetDateTime withdrawnAt) {

	public static UserAdminResponse from(UserAdminDto user) {
		return of(user, List.of(), false, null, List.of(), null, false, null, null);
	}

	public static UserAdminResponse from(UserAdminRowDto row) {
		return of(row.user(),
			row.accessRoles().stream().map(role -> new AccessRoleRef(role.id(), role.name())).toList(),
			row.superAdmin(), row.protection(), row.socialProviders(), row.purgeAt(), row.restorable(),
			row.noticeChannel(), row.suspension() == null ? null
				: new SuspensionRef(row.suspension().type(), ApiTimes.of(row.suspension().endsAt())));
	}

	private static UserAdminResponse of(UserAdminDto user, List<AccessRoleRef> accessRoles, boolean superAdmin,
		@Nullable GrantBlock protection, List<SocialProvider> socialProviders, @Nullable LocalDateTime purgeAt,
		boolean restorable, @Nullable NoticeChannel noticeChannel, @Nullable SuspensionRef suspension) {
		return new UserAdminResponse(user.id(), user.loginId(), user.name(), user.role(), user.locked(),
			ApiTimes.of(user.lockedAt()), user.passwordChangeRequired(), user.hasPassword(),
			ApiTimes.of(user.createdAt()), accessRoles, superAdmin, protection, socialProviders,
			ApiTimes.of(user.deletedAt()), user.deletedReason(), ApiTimes.of(purgeAt), restorable, noticeChannel,
			suspension, user.pendingStatus(), ApiTimes.of(user.requestedAt()), ApiTimes.of(user.withdrawnAt()));
	}

	@Schema(description = "moa 021: 지금 걸린 정지")
	public record SuspensionRef(
		@Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "정지 종류") SuspensionType type,
		@Schema(description = "끝 시각. 영구면 null") @Nullable OffsetDateTime endsAt) {
	}

	@Schema(description = "역할")
	public record AccessRoleRef(
		@Schema(description = "역할 ID") Long id,
		@Schema(description = "이름", example = "보안 담당") String name) {
	}
}
