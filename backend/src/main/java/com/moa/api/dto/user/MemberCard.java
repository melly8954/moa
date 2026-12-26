package com.moa.api.dto.user;

/**
 * 다른 회원에게 보이는 회원 표시 (표시 이름과 기본 아바타 키). 탈퇴한 회원은 "탈퇴한 회원"과 기본 아바타다.
 */
public record MemberCard(Long userId, String displayName, String avatarKey) {
}
