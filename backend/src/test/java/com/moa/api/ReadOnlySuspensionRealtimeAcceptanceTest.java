package com.moa.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Type;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import com.moa.common.security.Role;
import com.moa.support.RealtimeAcceptanceTest;
import com.moa.support.TestUsers;

/**
 * 읽기 전용 정지 회원의 STOMP 보내기 (specs/021-member-suspension Edge "실시간 보내기", research R3).
 * 지금 STOMP로 받는 쓰기(@MessageMapping)는 없지만, 생기더라도 읽기 전용 회원의 SEND는 들어오는 채널에서 거절된다.
 * 거절은 서버가 보내는 ERROR 프레임으로 본다
 */
class ReadOnlySuspensionRealtimeAcceptanceTest extends RealtimeAcceptanceTest {

	private static final long MEMBER = 10L;
	private static final long OTHER = 11L;

	@LocalServerPort
	private int port;

	@Autowired
	private TestUsers testUsers;

	@Test
	@DisplayName("Edge 읽기 전용 정지 회원은 연결·구독은 되지만 SEND 프레임은 거절(ERROR)된다. 정지하지 않은 회원의 SEND는 거절되지 않는다")
	void readOnlySendIsRejected() throws Exception {
		testUsers.create(1L, "system", null, Role.USER);
		testUsers.create(MEMBER, "kim_user", "moa12345", Role.USER);
		testUsers.create(OTHER, "park_user", "moa12345", Role.USER);
		String admin = superAdmin();
		assertThat(mvc.post().uri("/api/v1/admin/users/" + MEMBER + "/suspension")
			.header(HttpHeaders.AUTHORIZATION, admin).contentType(MediaType.APPLICATION_JSON)
			.content("{\"type\":\"READ_ONLY\",\"period\":\"DAYS_7\",\"reason\":\"욕설 반복\"}").exchange()).hasStatus(200);

		BlockingQueue<StompHeaders> suspendedErrors = new LinkedBlockingQueue<>();
		BlockingQueue<StompHeaders> otherErrors = new LinkedBlockingQueue<>();
		StompSession suspended = connectCollectingErrors(MEMBER, suspendedErrors);
		StompSession other = connectCollectingErrors(OTHER, otherErrors);
		subscribe(suspended, "/user/queue/notifications");

		suspended.send("/app/ping", Map.of("text", "hi"));
		other.send("/app/ping", Map.of("text", "hi"));

		assertThat(suspendedErrors.poll(5, TimeUnit.SECONDS)).as("읽기 전용 회원의 SEND가 거절되지 않았다").isNotNull();
		assertThat(otherErrors.poll(QUIET_MILLIS, TimeUnit.MILLISECONDS)).isNull();
		assertThat(other.isConnected()).isTrue();
	}

	private StompSession connectCollectingErrors(long userId, BlockingQueue<StompHeaders> errors) throws Exception {
		WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
		client.setMessageConverter(new JacksonJsonMessageConverter());
		StompHeaders connectHeaders = new StompHeaders();
		connectHeaders.add(HttpHeaders.AUTHORIZATION, bearer(userId, Role.USER.name()));
		return client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), connectHeaders,
			new StompSessionHandlerAdapter() {
				@Override
				public Type getPayloadType(StompHeaders headers) {
					return byte[].class;
				}

				@Override
				public void handleFrame(StompHeaders headers, Object payload) {
					// 세션 처리기로 오는 프레임은 ERROR다 (구독 메시지는 구독 처리기로 간다)
					errors.add(headers);
				}

				@Override
				public void handleTransportError(StompSession session, Throwable exception) {
					errors.add(new StompHeaders());
				}

				@Override
				public void handleException(StompSession session, StompCommand command, StompHeaders headers,
					byte[] payload, Throwable exception) {
					errors.add(headers);
				}
			}).get(5, TimeUnit.SECONDS);
	}
}
