package com.moa.api.entity.shortform;

import com.moa.common.entity.BaseEntity;
import com.moa.common.entity.HardDelete;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 숏폼 좋아요 (specs/015-game-shortform FR-013). 회원마다 숏폼 하나에 하나다.
 */
@Getter
@Entity
@Table(name = "tb_shortform_like")
@HardDelete(reason = "좋아요를 취소하거나 숏폼이 지워지면 지운다 (FR-013, FR-015)")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShortformLike extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "shortform_id", nullable = false)
	private Long shortformId;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	public ShortformLike(Long shortformId, Long userId) {
		this.shortformId = shortformId;
		this.userId = userId;
	}
}
