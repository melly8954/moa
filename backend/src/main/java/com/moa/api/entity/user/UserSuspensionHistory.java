package com.moa.api.entity.user;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.user.SuspensionEndType;
import com.moa.api.dto.user.SuspensionPeriod;
import com.moa.api.dto.user.SuspensionType;
import com.moa.common.entity.BaseEntity;
import com.moa.common.entity.HardDelete;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 회원 정지 이력 (specs/021-member-suspension data-model). 정지마다 한 행이고 created_by가 정지한 관리자다.
 * 회원이 있는 동안 남고 회원 파기 때 지운다 (spec D8). 사유는 개인정보라 toString에 넣지 않는다 (FR-018).
 */
@Getter
@Entity
@Table(name = "tb_user_suspension_history")
@HardDelete(reason = "회원 파기 때 그 회원의 행을 지운다. 그 전에는 지우지 않는다 (specs/021-member-suspension spec D8)")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserSuspensionHistory extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Enumerated(EnumType.STRING)
	@Column(name = "type", nullable = false, length = 20)
	private SuspensionType type;

	@Enumerated(EnumType.STRING)
	@Column(name = "period", nullable = false, length = 20)
	private SuspensionPeriod period;

	@Column(name = "started_at", nullable = false)
	private LocalDateTime startedAt;

	/** null이면 영구 */
	@Column(name = "ends_at")
	private @Nullable LocalDateTime endsAt;

	@Column(name = "reason", nullable = false, length = 200)
	private String reason;

	/** 관리자가 끝낸 방법. null이면 안 끝났거나 끝 시각이 지나 저절로 끝났다 */
	@Enumerated(EnumType.STRING)
	@Column(name = "end_type", length = 20)
	private @Nullable SuspensionEndType endType;

	@Column(name = "ended_at")
	private @Nullable LocalDateTime endedAt;

	@Column(name = "ended_by")
	private @Nullable Long endedBy;

	public UserSuspensionHistory(Long userId, SuspensionType type, SuspensionPeriod period, LocalDateTime startedAt,
		String reason) {
		this.userId = userId;
		this.type = type;
		this.period = period;
		this.startedAt = startedAt;
		this.endsAt = period.endsAt(startedAt);
		this.reason = reason;
	}

	/** 관리자가 풀거나(RELEASED) 바꿨다(REPLACED) */
	public void end(SuspensionEndType endType, LocalDateTime at, Long adminId) {
		this.endType = endType;
		this.endedAt = at;
		this.endedBy = adminId;
	}

	/** 읽을 때 정하는 끝난 방법: 관리자가 끝냈으면 그 방법, 끝 시각이 지났으면 EXPIRED, 아니면 null(지금 정지) */
	public @Nullable SuspensionEndType endTypeAt(LocalDateTime now) {
		if (endType != null) {
			return endType;
		}
		return endsAt != null && !endsAt.isAfter(now) ? SuspensionEndType.EXPIRED : null;
	}

	@Override
	public String toString() {
		return "UserSuspensionHistory[id=" + id + ", userId=" + userId + ", type=" + type + ", period=" + period
			+ ", reason=***]";
	}
}
