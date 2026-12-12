package com.moa.common.security.access;

import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import com.moa.common.security.AuthPrincipal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * 읽기 전용 정지 회원의 쓰기 요청을 기본으로 막는다 (moa 021, specs/021-member-suspension FR-006~FR-008, research R2).
 *
 * <p>
 * 보는 요청: 로그인한 요청이고, 메서드가 GET·HEAD·OPTIONS가 아니며, 컨트롤러로 가는 요청이고, 관리 API({@code /api/v1/admin/**})가 아닌 것.
 * 관리자 계정은 정지되지 않는다. {@link ReadOnlyAllowList}에 맞으면 통과시키고, 아니면 {@link WriteAccessChecker#requireWritable}이
 * 읽기 전용 정지 중일 때 A406을 던진다. 확인은 쓰기 요청에만, PK 조회 하나다.
 * </p>
 */
@RequiredArgsConstructor
public class ReadOnlyWriteInterceptor implements HandlerInterceptor {

	static final String ADMIN_API_PREFIX = "/api/v1/admin/";
	private static final Set<String> READ_METHODS = Set.of("GET", "HEAD", "OPTIONS");

	private final WriteAccessChecker writeAccessChecker;

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		if (READ_METHODS.contains(request.getMethod()) || !(handler instanceof HandlerMethod)) {
			return true;
		}
		if (!(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE) instanceof String pattern)
			|| pattern.startsWith(ADMIN_API_PREFIX)) {
			return true;
		}
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof AuthPrincipal principal)) {
			return true;
		}
		if (!ReadOnlyAllowList.allows(request.getMethod(), pattern)) {
			writeAccessChecker.requireWritable(principal.userId());
		}
		return true;
	}
}
