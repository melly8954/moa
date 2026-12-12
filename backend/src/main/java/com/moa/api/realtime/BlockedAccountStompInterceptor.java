package com.moa.api.realtime;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import com.moa.common.security.access.AccountAccessChecker;
import com.moa.common.security.access.WriteAccessChecker;
import com.moa.common.websocket.StompPrincipal;

import lombok.RequiredArgsConstructor;

/**
 * 막힌 계정(탈퇴한 회원)의 STOMP CONNECT를 거절한다 (specs/018-member-withdrawal FR-006, research R3).
 * HTTP와 같이 A002로 답해 탈퇴 여부를 알리지 않는다. moa 021: 접속 차단 정지 회원의 CONNECT도 같은 확인으로 거절된다.
 * moa 021: 읽기 전용 정지 회원의 SEND 프레임을 거절한다(A406). SUBSCRIBE(받기)는 된다 (specs/021-member-suspension research R3).
 * 지금은 {@code @MessageMapping}이 없어 SEND가 쓰이지 않는다. 생기면 {@code ReadOnlyAllowListTest}가 알린다
 *
 * <p>
 * 키트 {@code StompAuthInterceptor}가 사용자를 정한 다음에 돌아야 한다. 순서는 {@link BlockedAccountInterceptorRegistrar}가 정한다.
 * </p>
 */
@Component
@RequiredArgsConstructor
public class BlockedAccountStompInterceptor implements ChannelInterceptor {

	private final AccountAccessChecker accountAccessChecker;
	private final WriteAccessChecker writeAccessChecker;

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (accessor == null) {
			return message;
		}
		if (accessor.getCommand() == StompCommand.SEND) {
			if (accessor.getUser() instanceof StompPrincipal user
				&& writeAccessChecker.isReadOnly(user.principal().userId())) {
				throw new MessageDeliveryException("읽기 전용 정지 중이라 보낼 수 없습니다 (A406)");
			}
			return message;
		}
		if (accessor.getCommand() != StompCommand.CONNECT) {
			return message;
		}
		if (accessor.getUser() instanceof StompPrincipal user
			&& accountAccessChecker.isBlocked(user.principal().userId())) {
			throw new MessageDeliveryException("토큰이 유효하지 않습니다 (A002)");
		}
		return message;
	}
}
