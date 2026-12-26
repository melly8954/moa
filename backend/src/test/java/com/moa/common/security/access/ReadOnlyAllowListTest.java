package com.moa.common.security.access;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;
import org.springframework.util.ClassUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.util.pattern.PathPatternParser;

/**
 * 읽기 전용 정지의 허용 목록이 빠지지 않게 하는 장치 (specs/021-member-suspension FR-007·FR-008, research R2, tasks T042).
 *
 * <p>
 * 모든 사용자용 쓰기 API(관리 API 밖, GET·HEAD·OPTIONS 밖)를 "메서드 경로"로 모아 아래 분류표(허용·막음)와 같은지 본다.
 * 새 쓰기 API가 생기거나 경로가 바뀌면 실패한다. 그때 spec 021 FR-008에서 허용인지 정하고, 허용이면 {@link ReadOnlyAllowList}에, 막음이면
 * 아래 {@link #BLOCKED}에 넣는다.
 * </p>
 */
class ReadOnlyAllowListTest {

	private static final String BASE_PACKAGE = "com.moa";
	private static final Set<RequestMethod> READ_METHODS = Set.of(RequestMethod.GET, RequestMethod.HEAD,
		RequestMethod.OPTIONS);
	private static final String HINT = " → spec 021 FR-008에서 읽기 전용 정지 회원에게 허용인지 정하고 "
		+ "ReadOnlyAllowList(허용) 또는 ReadOnlyAllowListTest.BLOCKED(막음)에 넣으세요";

	/** 읽기 전용 정지 회원에게 막는 쓰기 API (spec D2 "막음"과, 그 밖의 모든 쓰기) */
	static final Set<String> BLOCKED = Set.of(
		// 로그인 전 흐름: 막음에 둔다. 로그인하지 않은 요청은 인터셉터가 보지 않고, 019 연동(P6)은 SocialLinkApplication이 서비스에서 막는다
		"POST /api/v1/auth/login",
		"POST /api/v1/auth/recovery",
		"POST /api/v1/auth/sign-up/email-codes",
		"POST /api/v1/auth/sign-up/email-codes/verify",
		"POST /api/v1/auth/sign-up",
		"POST /api/v1/auth/sign-up/credentials",
		"DELETE /api/v1/auth/sign-up/ticket",
		"POST /api/v1/auth/oauth/sign-up",
		"POST /api/v1/auth/oauth/link",
		"DELETE /api/v1/auth/oauth/link",
		// moa 022: 네이버 이메일 확인·코드 연동 (로그인 전 흐름. 코드 연동의 정지는 SocialLinkApplication이 서비스에서 막는다)
		"POST /api/v1/auth/oauth/email-code",
		"POST /api/v1/auth/oauth/email-code/verify",
		"POST /api/v1/auth/oauth/link/verified",
		"POST /api/v1/auth/password-reset/email-codes",
		"POST /api/v1/auth/password-reset/email-codes/verify",
		"POST /api/v1/auth/password-reset",
		// 프로필·닉네임 (009)
		"PUT /api/v1/users/me/profile",
		"PUT /api/v1/users/me/nickname",
		// 소셜 연결 (010 US5, spec D3. 해제는 허용)
		"POST /api/v1/users/me/social-accounts/{provider}/link",
		"POST /api/v1/users/me/social-accounts/{provider}/complete",
		// 파티 만들기·고치기·마감·다시 열기·초대 코드·지우기 (008)
		"POST /api/v1/parties",
		"PUT /api/v1/parties/{id}",
		"PUT /api/v1/parties/{id}/join-policy",
		"POST /api/v1/parties/{id}/close",
		"POST /api/v1/parties/{id}/reopen",
		"POST /api/v1/parties/{id}/invite-code",
		"DELETE /api/v1/parties/{id}",
		// 참가 신청·승인·거절, 들어가기·내보내기 (008)
		"POST /api/v1/parties/{id}/join-requests",
		"POST /api/v1/parties/{id}/join-requests/{joinRequestId}/approve",
		"POST /api/v1/parties/{id}/join-requests/{joinRequestId}/reject",
		"POST /api/v1/parties/{id}/members",
		"POST /api/v1/parties/invites/{code}/members",
		"DELETE /api/v1/parties/{id}/members/{userId}",
		// 파티 메시지 (008)
		"POST /api/v1/parties/{id}/messages",
		// 008 US11 회원 초대·받은 초대 수락·거절. 거절도 막는다: 초대는 24시간 뒤 저절로 끝난다
		"POST /api/v1/parties/{id}/invitations",
		"POST /api/v1/parties/invitations/{invitationId}/accept",
		"POST /api/v1/parties/invitations/{invitationId}/decline",
		// 024 길드: 만들기·고치기·해산, 가입·신청 처리, 내보내기·역할·길드장, 초대·수락·거절, 채널, 메시지 (FR-025)
		"POST /api/v1/guilds",
		"PUT /api/v1/guilds/{id}",
		"DELETE /api/v1/guilds/{id}",
		"POST /api/v1/guilds/{id}/members",
		"DELETE /api/v1/guilds/{id}/members/{userId}",
		"PUT /api/v1/guilds/{id}/members/{userId}/role",
		"POST /api/v1/guilds/{id}/owner",
		"POST /api/v1/guilds/{id}/join-requests",
		"POST /api/v1/guilds/{id}/join-requests/{requestId}/approve",
		"POST /api/v1/guilds/{id}/join-requests/{requestId}/reject",
		"POST /api/v1/guilds/{id}/invitations",
		"POST /api/v1/guilds/invitations/{invitationId}/accept",
		"POST /api/v1/guilds/invitations/{invitationId}/decline",
		"POST /api/v1/guilds/{id}/channels",
		"PUT /api/v1/guilds/{id}/channels/{channelId}",
		"DELETE /api/v1/guilds/{id}/channels/{channelId}",
		"POST /api/v1/guilds/{id}/channels/{channelId}/messages",
		// 015 숏폼: 올리기·고치기, 좋아요 누르기·취소
		"POST /api/v1/shortforms",
		"PUT /api/v1/shortforms/{id}",
		"PUT /api/v1/shortforms/{id}/like",
		"DELETE /api/v1/shortforms/{id}/like",
		// 본문 이미지 올리기
		"POST /api/v1/rich-text/images");

	private static Set<String> writeApis;

	@BeforeAll
	static void collect() throws ClassNotFoundException {
		ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
		scanner.addIncludeFilter(new AnnotationTypeFilter(Controller.class));
		Set<String> found = new TreeSet<>();
		for (BeanDefinition definition : scanner.findCandidateComponents(BASE_PACKAGE)) {
			Class<?> type = ClassUtils.forName(definition.getBeanClassName(),
				ReadOnlyAllowListTest.class.getClassLoader());
			RequestMapping classMapping = AnnotatedElementUtils.findMergedAnnotation(type, RequestMapping.class);
			String[] prefixes = classMapping == null || classMapping.path().length == 0 ? new String[] {""}
				: classMapping.path();
			for (Method method : type.getDeclaredMethods()) {
				RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
				if (mapping == null) {
					continue;
				}
				String[] paths = mapping.path().length == 0 ? new String[] {""} : mapping.path();
				Set<RequestMethod> methods = mapping.method().length == 0 ? Set.of(RequestMethod.values())
					: Set.of(mapping.method());
				for (String prefix : prefixes) {
					for (String path : paths) {
						String pattern = combine(prefix, path);
						if (!pattern.startsWith("/api/")
							|| pattern.startsWith(ReadOnlyWriteInterceptor.ADMIN_API_PREFIX)) {
							continue;
						}
						methods.stream()
							.filter(requestMethod -> !READ_METHODS.contains(requestMethod))
							.forEach(requestMethod -> found.add(requestMethod.name() + " " + pattern));
					}
				}
			}
		}
		writeApis = found;
	}

	@Test
	@DisplayName("FR-007·FR-008: 사용자용 쓰기 API는 모두 허용 또는 막음으로 분류되어 있다")
	void everyWriteApiIsClassified() {
		Set<String> classified = new TreeSet<>(BLOCKED);
		classified.addAll(allowed());
		Set<String> unclassified = new TreeSet<>(writeApis);
		unclassified.removeAll(classified);
		assertThat(unclassified).as("분류되지 않은 쓰기 API" + HINT).isEmpty();
	}

	@Test
	@DisplayName("FR-008: 허용 목록과 막음 표의 줄은 모두 실제 쓰기 API다 (남은 줄, 오타, 바뀐 경로)")
	void everyClassifiedLineExists() {
		Set<String> stale = new TreeSet<>(BLOCKED);
		stale.addAll(allowed());
		stale.removeAll(writeApis);
		assertThat(stale).as("실제 API와 맞지 않는 분류 줄 (경로가 바뀌었거나 API가 없어졌다)").isEmpty();
	}

	@Test
	@DisplayName("FR-008: 한 API가 허용과 막음에 함께 있지 않다")
	void allowedAndBlockedDoNotOverlap() {
		Set<String> overlap = new TreeSet<>(allowed());
		overlap.retainAll(BLOCKED);
		assertThat(overlap).isEmpty();
	}

	@Test
	@DisplayName("research R3: STOMP 보내기(@MessageMapping)가 생기면 읽기 전용 정지의 실시간 쓰기를 다시 본다")
	void noMessageMappingYet() throws ClassNotFoundException {
		ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
		scanner.addIncludeFilter((reader, factory) -> reader.getAnnotationMetadata()
			.hasAnnotatedMethods(MessageMapping.class.getName())
			|| reader.getAnnotationMetadata().hasAnnotation(MessageMapping.class.getName()));
		Set<String> found = new TreeSet<>();
		for (BeanDefinition definition : scanner.findCandidateComponents(BASE_PACKAGE)) {
			found.add(definition.getBeanClassName());
		}
		assertThat(found).as("@MessageMapping이 생겼다 → BlockedAccountStompInterceptor의 SEND 막기와 "
			+ "spec 021 FR-008의 실시간 쓰기 허용을 다시 보세요 (research R3)").isEmpty();
	}

	private static Set<String> allowed() {
		return ReadOnlyAllowList.ENTRIES.stream()
			.map(entry -> entry.method().name() + " " + entry.pattern())
			.collect(Collectors.toCollection(TreeSet::new));
	}

	private static String combine(String prefix, String path) {
		if (prefix.isEmpty()) {
			return path;
		}
		if (path.isEmpty()) {
			return prefix;
		}
		return PathPatternParser.defaultInstance.parse(prefix)
			.combine(PathPatternParser.defaultInstance.parse(path))
			.getPatternString();
	}

}
