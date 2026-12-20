package com.moa.api.entity.user;

import java.time.LocalDateTime;

import org.jspecify.annotations.Nullable;

import com.moa.api.dto.user.SuspensionType;
import com.moa.common.entity.BaseTimeEntity;
import com.moa.common.entity.HardDelete;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 지금 걸린 회원 정지 (specs/021-member-suspension data-model, research R1). 회원당 많아야 한 행(PK user_id).
 * 걸면 넣거나 덮고(바꾸기, spec D6), 관리자가 풀면 지운다. 끝 시각이 지난 행은 남아도 정지가 아니다(FR-004).
 * 누가·사유는 이력({@link UserSuspensionHistory})에 둔다.
 */
@Getter
@Entity
@Table(name = "tb_user_suspension")
@HardDelete(reason = "지금 걸린 정지 한 행. 해제하면 지우고 이력은 따로 남는다 (specs/021-member-suspension data-model)")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserSuspension extends BaseTimeEntity {

	@Id
	@Column(name = "user_id")
	private Long userId;

	@Column(name = "history_id", nullable = false)
	private Long historyId;

	@Enumerated(EnumType.STRING)
	@Column(name = "type", nullable = false, length = 20)
	private SuspensionType type;

	/** null이면 영구 */
	@Column(name = "ends_at")
	private @Nullable LocalDateTime endsAt;

	public UserSuspension(Long userId, Long historyId, SuspensionType type, @Nullable LocalDateTime endsAt) {
		this.userId = userId;
		this.historyId = historyId;
		this.type = type;
		this.endsAt = endsAt;
	}

	/** 바꾸기 (spec D6): 새 이력의 정지로 덮는다 */
	public void replace(Long historyId, SuspensionType type, @Nullable LocalDateTime endsAt) {
		this.historyId = historyId;
		this.type = type;
		this.endsAt = endsAt;
	}

	/** 지금 정지인가: 영구이거나 끝 시각이 지금보다 뒤 (끝 시각과 같으면 정지가 아니다, spec Edge) */
	public boolean isActive(LocalDateTime now) {
		return endsAt == null || endsAt.isAfter(now);
	}

	public boolean isPermanent() {
		return endsAt == null;
	}
}
