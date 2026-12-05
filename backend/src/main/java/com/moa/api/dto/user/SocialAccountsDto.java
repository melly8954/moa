package com.moa.api.dto.user;

import java.util.List;

/**
 * moa 010 US5: 내 소셜 연결 목록과 비밀번호 유무 ("유일한 로그인 수단" 안내, specs/010-social-login US5-AC6)
 */
public record SocialAccountsDto(List<SocialAccountDto> accounts, boolean hasPassword) {
}
