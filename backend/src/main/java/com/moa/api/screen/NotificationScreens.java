package com.moa.api.screen;

import java.util.List;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 알림의 연결 화면 (specs/020-ui-foundation FR-006, research R7). 사용자 셸 고정 메뉴 "알림"이 건다. 회원만 연다
 */
@Component
@Order(85)
public class NotificationScreens implements ScreenSource {

	@Override
	public List<ScreenDefinition> screens() {
		return List.of(ScreenDefinition.user("NOTIFICATIONS", "알림", "/notifications", true));
	}
}
