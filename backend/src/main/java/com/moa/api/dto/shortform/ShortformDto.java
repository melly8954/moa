package com.moa.api.dto.shortform;

import java.time.LocalDateTime;

import com.moa.api.entity.shortform.Shortform;

/** 숏폼 한 개 (Service → Application) */
public record ShortformDto(Long id, Long userId, String gameCode, String positionCode, String description,
	ShortformStatus status, String storageKey, int durationMs, int width, int height, boolean hasAudio, boolean hasHd,
	int likeCount, int viewCount, LocalDateTime createdAt) {

	public static ShortformDto from(Shortform shortform) {
		return new ShortformDto(shortform.getId(), shortform.getUserId(), shortform.getGameCode(),
			shortform.getPositionCode(), shortform.getDescription(), shortform.getStatus(), shortform.getStorageKey(),
			shortform.getDurationMs(), shortform.getWidth(), shortform.getHeight(), shortform.isHasAudio(),
			shortform.isHasHd(), shortform.getLikeCount(), shortform.getViewCount(), shortform.getCreatedAt());
	}
}
