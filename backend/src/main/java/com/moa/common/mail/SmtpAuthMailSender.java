package com.moa.common.mail;

import java.nio.charset.StandardCharsets;

import org.jspecify.annotations.Nullable;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

/**
 * Gmail SMTP로 보낸다 (specs/019-basic-signup research R5). 계정은 spring.mail.username·password(앱 비밀번호)다.
 */
public class SmtpAuthMailSender implements AuthMailSender {

	private final JavaMailSender mailSender;
	private final String from;
	private final String fromName;

	public SmtpAuthMailSender(JavaMailSender mailSender, String from, String fromName) {
		this.mailSender = mailSender;
		this.from = from;
		this.fromName = fromName;
	}

	@Override
	public boolean enabled() {
		return true;
	}

	@Override
	public void send(String to, AuthMail mail, @Nullable String code) {
		deliver(to, AuthMailTemplates.of(mail, code));
	}

	@Override
	public void sendNotice(String to, AuthMail mail, AccountNotice notice) {
		deliver(to, AuthMailTemplates.notice(mail, notice));
	}

	@Override
	public void sendSuspension(String to, AuthMail mail, SuspensionNotice notice) {
		deliver(to, AuthMailTemplates.suspension(mail, notice));
	}

	private void deliver(String to, AuthMailTemplates.Message message) {
		try {
			MimeMessage mime = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(mime, false, StandardCharsets.UTF_8.name());
			helper.setFrom(from, fromName);
			helper.setTo(to);
			helper.setSubject(message.subject());
			helper.setText(message.body(), false);
			mailSender.send(mime);
		} catch (MessagingException | java.io.UnsupportedEncodingException ex) {
			throw new IllegalStateException("인증 메일을 만들지 못했습니다.", ex);
		}
	}
}
