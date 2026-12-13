package com.moa.api.permission;

import java.util.List;

import org.springframework.stereotype.Component;

import com.moa.common.security.permission.PermissionDefinition;
import com.moa.common.security.permission.PermissionSource;

/** 관리자 작업 이력의 권한 (moa, specs/023-admin-action-history FR-010) */
@Component
public class AdminActionHistoryPermissions implements PermissionSource {

	public static final String READ = "ADMIN_ACTION_HISTORY_READ";

	@Override
	public List<PermissionDefinition> permissions() {
		return List.of(new PermissionDefinition(READ, "작업 이력 조회", "작업 이력"));
	}
}
