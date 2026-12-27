package com.moa.api.permission;

import java.util.List;

import org.springframework.stereotype.Component;

import com.moa.common.security.permission.PermissionDefinition;
import com.moa.common.security.permission.PermissionSource;

/** 금칙어 관리의 권한 (moa, specs/025-forbidden-words FR-008). 목록·추가·수정·삭제·일괄 등록·내려받기를 모두 한다 */
@Component
public class ForbiddenWordPermissions implements PermissionSource {

	public static final String MANAGE = "FORBIDDEN_WORD_MANAGE";

	@Override
	public List<PermissionDefinition> permissions() {
		return List.of(new PermissionDefinition(MANAGE, "금칙어 관리", "금칙어"));
	}
}
