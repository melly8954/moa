package com.moa.api.dto.user;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.entity.user.User;
import com.moa.common.security.Role;

/**
 * 관리 화면의 사용자 (선택 헬퍼 user-admin).
 *
 * @param hasPassword 비밀번호로 로그인하는 계정인지 (소셜 계정은 false, 비밀번호 초기화를 할 수 없다)
 * @param deletedAt moa 018 US5: 관리자가 지운 시각. 지우지 않았으면 null
 * @param deletedReason moa 018 US5: 관리자 삭제 사유. 지우지 않았으면 null
 * @param withdrawnAt moa 018 US6: 스스로 탈퇴한 시각. 탈퇴하지 않았으면 null (기본 목록은 늘 null)
 */
public record UserAdminDto(Long id, String loginId, String name, Role role, boolean locked, LocalDateTime lockedAt,
	boolean passwordChangeRequired, boolean hasPassword, LocalDateTime createdAt, @Nullable LocalDateTime deletedAt,
	@Nullable String deletedReason, @Nullable LocalDateTime withdrawnAt) {

	public static UserAdminDto from(User user) {
		return new UserAdminDto(user.getId(), user.getLoginId(), user.getName(), user.getRole(), user.isLocked(),
			user.getLockedAt(), user.isPasswordChangeRequired(), user.hasPassword(), user.getCreatedAt(),
			user.getDeletedAt(), user.getDeletedReason(), user.getWithdrawnAt());
	}

	/** moa 018 US6: "파기 예정 계정"의 상태. 탈퇴도 삭제도 아니면 null (FR-031) */
	public @Nullable PurgePendingStatus pendingStatus() {
		if (withdrawnAt != null) {
			return PurgePendingStatus.WITHDRAWAL;
		}
		if (deletedAt == null) {
			return null;
		}
		return role == Role.USER ? PurgePendingStatus.DELETION : PurgePendingStatus.DELETED_NOT_PURGED;
	}

	/** moa 018 US6: 요청 시각 (탈퇴한 때, 없으면 지운 때). 둘 다 없으면 null */
	public @Nullable LocalDateTime requestedAt() {
		return withdrawnAt != null ? withdrawnAt : deletedAt;
	}
}
