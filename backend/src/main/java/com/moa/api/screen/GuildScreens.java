package com.moa.api.screen;

import java.util.List;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 길드의 연결 화면 (specs/024-guild FR-022). 길드 찾기는 로그인 없이 부르고, 내 길드는 회원만 부른다
 */
@Component
@Order(82)
public class GuildScreens implements ScreenSource {

	@Override
	public List<ScreenDefinition> screens() {
		return List.of(
			ScreenDefinition.user("GUILDS", "길드", "/guilds", false),
			ScreenDefinition.user("MY_GUILDS", "내 길드", "/my-guilds", true));
	}
}
