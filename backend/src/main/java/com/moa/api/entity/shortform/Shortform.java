package com.moa.api.entity.shortform;

import java.time.LocalDateTime;

import com.moa.api.dto.shortform.ShortformStatus;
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
 * 게임 플레이 숏폼 (specs/015-game-shortform). 올리면 PROCESSING으로 생기고, 압축이 끝나면 READY, 실패하면 FAILED다.
 * 좋아요 수와 조회수는 합계를 행에 둔다 (목록 정렬·표시용).
 */
@Getter
@Entity
@Table(name = "tb_shortform")
@HardDelete(reason = "영상에 얼굴·목소리가 담길 수 있어 올린 사람이 지우면 파일과 함께 바로 지운다 (FR-015)")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Shortform extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(name = "game_code", nullable = false, length = 50)
	private String gameCode;

	@Column(name = "position_code", length = 50)
	private String positionCode;

	@Column(nullable = false, length = 150)
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ShortformStatus status;

	@Column(name = "storage_key", nullable = false, length = 100)
	private String storageKey;

	@Column(name = "duration_ms", nullable = false)
	private int durationMs;

	@Column(nullable = false)
	private int width;

	@Column(nullable = false)
	private int height;

	@Column(name = "has_audio", nullable = false)
	private boolean hasAudio;

	@Column(name = "has_hd", nullable = false)
	private boolean hasHd;

	@Column(name = "like_count", nullable = false)
	private int likeCount;

	@Column(name = "view_count", nullable = false)
	private int viewCount;

	@Column(name = "processed_at")
	private LocalDateTime processedAt;

	public Shortform(Long userId, String gameCode, String positionCode, String description, String storageKey,
		int durationMs, int width, int height, boolean hasAudio) {
		this.userId = userId;
		modify(gameCode, positionCode, description);
		this.status = ShortformStatus.PROCESSING;
		this.storageKey = storageKey;
		this.durationMs = durationMs;
		this.width = width;
		this.height = height;
		this.hasAudio = hasAudio;
	}

	/** 설명·게임·포지션을 고친다. 영상은 바꿀 수 없다 (US5-AC2) */
	public void modify(String gameCode, String positionCode, String description) {
		this.gameCode = gameCode;
		this.positionCode = positionCode;
		this.description = description;
	}

	public void ready(boolean hasHd, LocalDateTime now) {
		this.status = ShortformStatus.READY;
		this.hasHd = hasHd;
		this.processedAt = now;
	}

	public void fail(LocalDateTime now) {
		this.status = ShortformStatus.FAILED;
		this.processedAt = now;
	}

	public boolean isOwner(Long userId) {
		return this.userId.equals(userId);
	}

	public boolean isReady() {
		return status == ShortformStatus.READY;
	}

	public void liked() {
		this.likeCount++;
	}

	public void unliked() {
		this.likeCount = Math.max(0, likeCount - 1);
	}

	public void viewed() {
		this.viewCount++;
	}
}
