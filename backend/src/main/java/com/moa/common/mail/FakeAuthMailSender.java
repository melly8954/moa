package com.moa.common.mail;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import org.jspecify.annotations.Nullable;

/**
 * 보내지 않고 메모리 우편함에 쌓는다 (specs/019-basic-signup research R5, FR-019). local·test 기본.
 * 테스트가 읽고, local은 GET /api/local/mail-outbox로 본다. 로그에는 쓰지 않는다 (FR-020).
 */
public class FakeAuthMailSender implements AuthMailSender {

	private static final int MAX = 50;

	/**
	 * @param code 코드가 없는 메일은 null
	 */
	public record OutboxMail(String to, AuthMail mail, @Nullable String code, String subject, String body,
		LocalDateTime sentAt) {

		/** 받는 주소·코드가 로그에 찍히지 않게 한다 */
		@Override
		public String toString() {
			return "OutboxMail[mail=" + mail + ", sentAt=" + sentAt + "]";
		}
	}

	private final Deque<OutboxMail> outbox = new ArrayDeque<>();

	@Override
	public boolean enabled() {
		return true;
	}

	@Override
	public synchronized void send(String to, AuthMail mail, @Nullable String code) {
		store(to, mail, code, AuthMailTemplates.of(mail, code));
	}

	@Override
	public synchronized void sendNotice(String to, AuthMail mail, AccountNotice notice) {
		store(to, mail, null, AuthMailTemplates.notice(mail, notice));
	}

	@Override
	public synchronized void sendSuspension(String to, AuthMail mail, SuspensionNotice notice) {
		store(to, mail, null, AuthMailTemplates.suspension(mail, notice));
	}

	private void store(String to, AuthMail mail, @Nullable String code, AuthMailTemplates.Message message) {
		outbox.addFirst(new OutboxMail(to, mail, code, message.subject(), message.body(), LocalDateTime.now()));
		while (outbox.size() > MAX) {
			outbox.removeLast();
		}
	}

	/** 최근 것부터 */
	public synchronized List<OutboxMail> mails() {
		return List.copyOf(outbox);
	}

	public synchronized void clear() {
		outbox.clear();
	}
}
