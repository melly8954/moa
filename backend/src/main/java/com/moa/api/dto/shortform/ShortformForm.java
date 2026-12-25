package com.moa.api.dto.shortform;

/**
 * 숏폼 설명·게임·포지션 (specs/015-game-shortform FR-001).
 *
 * @param positionCode 없으면 null
 * @param description 0~150자. null이면 빈 글
 */
public record ShortformForm(String gameCode, String positionCode, String description) {
}
