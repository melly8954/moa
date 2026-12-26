package com.moa.api.screen;

import java.util.List;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 숏폼의 연결 화면 (specs/015-game-shortform FR-014, 001 FR-008). 탐색은 로그인 없이 부른다
 */
@Component
@Order(78)
public class ShortformScreens implements ScreenSource {

	@Override
	public List<ScreenDefinition> screens() {
		return List.of(ScreenDefinition.user("EXPLORE", "탐색", "/explore", false));
	}
}
