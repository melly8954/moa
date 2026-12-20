package com.moa.api.screen;

import java.util.List;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.moa.api.permission.AdminActionHistoryPermissions;

/** 관리자 작업 이력의 연결 화면 (moa, specs/023-admin-action-history FR-009). 파기 이력 다음 */
@Component
@Order(46)
public class AdminActionHistoryScreens implements ScreenSource {

	@Override
	public List<ScreenDefinition> screens() {
		return List.of(ScreenDefinition.admin("ADMIN_ACTION_HISTORIES", "작업 이력", "/admin/action-histories",
			AdminActionHistoryPermissions.READ));
	}
}
