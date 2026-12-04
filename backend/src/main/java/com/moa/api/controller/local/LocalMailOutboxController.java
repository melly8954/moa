package com.moa.api.controller.local;

import java.time.OffsetDateTime;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.moa.common.mail.AuthMail;
import com.moa.common.mail.AuthMailSender;
import com.moa.common.mail.FakeAuthMailSender;
import com.moa.common.response.ApiTimes;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.annotation.security.PermitAll;
import lombok.RequiredArgsConstructor;

/**
 * 로컬 개발용 메일 우편함 (specs/019-basic-signup research R5, FR-019). 가짜 발송기가 쌓은 메일을 보인다.
 * local 프로필에서만 등록한다. dev·prod·test에서는 이 경로가 없다. local이라도 가짜 발송기가 아니면(smtp·off) 404다.
 * 보안 설정에 /api/local/**를 따로 열지 않는다. 로그에는 쓰지 않는다 (FR-020).
 */
@Hidden
@Profile("local")
@RestController
@RequestMapping("/api/local/mail-outbox")
@PermitAll
@RequiredArgsConstructor
public class LocalMailOutboxController {

	private final AuthMailSender authMailSender;

	public record OutboxMailResponse(String to, AuthMail kind, @Nullable String code, String subject, String body,
		OffsetDateTime sentAt) {
	}

	@GetMapping
	public ResponseEntity<List<OutboxMailResponse>> mails() {
		if (!(authMailSender instanceof FakeAuthMailSender fake)) {
			return ResponseEntity.notFound().build();
		}
		return ResponseEntity.ok(fake.mails().stream()
			.map(mail -> new OutboxMailResponse(mail.to(), mail.mail(), mail.code(), mail.subject(), mail.body(),
				ApiTimes.of(mail.sentAt())))
			.toList());
	}
}
