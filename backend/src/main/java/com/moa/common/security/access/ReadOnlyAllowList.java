package com.moa.common.security.access;

import java.util.List;

import org.springframework.http.HttpMethod;

/**
 * 읽기 전용 정지 회원에게도 열어 두는 쓰기 API (moa 021, specs/021-member-suspension FR-008, spec D2, research R2).
 *
 * <p>
 * 읽기 전용 정지는 쓰기 요청(GET·HEAD·OPTIONS 밖)을 기본으로 막고 이 목록만 통과시킨다. 그래서 새 쓰기 API는 이 목록에 넣지 않으면 막힌다.
 * 무엇을 열지는 spec FR-008이 정한다. 남에게 보이지 않는 자기 계정·알림 정리와 문의, 남은 관계에서 빠지기만 연다.
 * </p>
 * <p>
 * 경로는 컨트롤러 매핑 그대로의 패턴이다(요청이 맞은 패턴 {@code HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE}와 문자열로 비교한다).
 * 컨트롤러 경로가 바뀌면 이 목록도 고친다. {@code ReadOnlyAllowListTest}가 모든 사용자용 쓰기 API를 허용·막음 분류표와 맞춰, 새 API·바뀐 경로·
 * 남은 줄을 실패로 알린다.
 * </p>
 */
public final class ReadOnlyAllowList {

	/**
	 * 허용 줄 하나
	 *
	 * @param feature 무엇인지 (spec FR-008의 이름)
	 */
	public record Entry(HttpMethod method, String pattern, String feature) {

		public boolean matches(String method, String pattern) {
			return this.method.matches(method) && this.pattern.equals(pattern);
		}
	}

	public static final List<Entry> ENTRIES = List.of(
		// 로그아웃·토큰 재발급 (재발급은 보통 로그인 정보 없이 온다)
		new Entry(HttpMethod.POST, "/api/v1/auth/logout", "로그아웃"),
		new Entry(HttpMethod.POST, "/api/v1/auth/token/refresh", "토큰 재발급"),
		// 비밀번호 바꾸기
		new Entry(HttpMethod.PUT, "/api/v1/users/me/password", "비밀번호 바꾸기"),
		// 알림 읽음·모두 읽음 (007)
		new Entry(HttpMethod.PUT, "/api/v1/notifications/{id}/read", "알림 읽음"),
		new Entry(HttpMethod.PUT, "/api/v1/notifications/read-all", "알림 모두 읽음"),
		// 푸시 구독 등록·해제 (007)
		new Entry(HttpMethod.POST, "/api/v1/notifications/push-subscriptions", "푸시 구독 등록"),
		new Entry(HttpMethod.DELETE, "/api/v1/notifications/push-subscriptions", "푸시 구독 해제"),
		// 공지 확인 (006)
		new Entry(HttpMethod.PUT, "/api/v1/notices/seen", "공지 확인"),
		// 고객센터 문의 쓰기·지우기 (017)
		new Entry(HttpMethod.POST, "/api/v1/inquiries", "문의 쓰기"),
		new Entry(HttpMethod.DELETE, "/api/v1/inquiries/{id}", "내 문의 지우기"),
		// 기간 정지의 탈퇴 (018. 영구 정지는 탈퇴 서비스가 A407로 막는다, FR-013)
		new Entry(HttpMethod.POST, "/api/v1/users/me/withdrawal", "탈퇴"),
		// 소셜 연결 해제 (010 US5. 연결은 막는다, spec D3)
		new Entry(HttpMethod.DELETE, "/api/v1/users/me/social-accounts/{provider}", "소셜 연결 해제"),
		// 파티 나가기·내 참가 신청 취소 (008)
		new Entry(HttpMethod.DELETE, "/api/v1/parties/{id}/members/me", "파티 나가기"),
		new Entry(HttpMethod.DELETE, "/api/v1/parties/{id}/join-requests/me", "내 참가 신청 취소"),
		// 길드 나가기·내 가입 신청 취소 (specs/024-guild FR-025)
		new Entry(HttpMethod.DELETE, "/api/v1/guilds/{id}/members/me", "길드 나가기"),
		new Entry(HttpMethod.DELETE, "/api/v1/guilds/{id}/join-requests/me", "내 길드 가입 신청 취소"),
		// 내 숏폼 지우기·조회 남기기 (specs/015-game-shortform contracts "읽기 전용 정지")
		new Entry(HttpMethod.DELETE, "/api/v1/shortforms/{id}", "내 숏폼 지우기"),
		new Entry(HttpMethod.POST, "/api/v1/shortforms/{id}/views", "숏폼 조회 남기기"));

	private ReadOnlyAllowList() {
	}

	/**
	 * @param method 요청 메서드
	 * @param pattern 요청이 맞은 컨트롤러 매핑 패턴
	 */
	public static boolean allows(String method, String pattern) {
		return ENTRIES.stream().anyMatch(entry -> entry.matches(method, pattern));
	}
}
