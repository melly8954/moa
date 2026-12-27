package com.moa.api.screen;

import java.util.List;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.moa.api.permission.ForbiddenWordPermissions;

/** 금칙어 관리의 연결 화면 (moa, specs/025-forbidden-words FR-008). 작업 이력 다음 */
@Component
@Order(47)
public class ForbiddenWordScreens implements ScreenSource {

	@Override
	public List<ScreenDefinition> screens() {
		return List.of(ScreenDefinition.admin("ADMIN_FORBIDDEN_WORDS", "금칙어 관리", "/admin/forbidden-words",
			ForbiddenWordPermissions.MANAGE));
	}
}
