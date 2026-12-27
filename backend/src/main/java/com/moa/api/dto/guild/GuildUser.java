package com.moa.api.dto.guild;

/** 화면에 보일 회원. 로그인 아이디는 싣지 않는다 (specs/024-guild FR-024) */
public record GuildUser(Long userId, String displayName) {
}
