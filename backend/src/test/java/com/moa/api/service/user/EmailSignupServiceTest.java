package com.moa.api.service.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.moa.api.dto.user.TermsAgreementDto;
import com.moa.api.entity.user.User;
import com.moa.api.repository.reader.user.UserProfileReader;
import com.moa.api.repository.reader.user.UserReader;
import com.moa.api.repository.reader.user.UserSocialAccountReader;
import com.moa.api.repository.writer.user.UserEmailWriter;
import com.moa.api.repository.writer.user.UserWriter;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.mail.AuthMailProperties;

/**
 * 가입 때 회원 이메일 저장 규칙 (specs/019-basic-signup T022, docs/privacy.md "파기 방법" 로그 파일).
 * 회원 이메일은 이메일 점유가 성공한 뒤에만 저장하고, 회원 이메일 유일 제약 위반은 이메일 원문이 든 원인을 떼고 B506으로 바꾼다.
 */
class EmailSignupServiceTest {

	private static final Long USER_ID = 10L;
	private static final String EMAIL = "kim@example.com";
	private static final DataIntegrityViolationException USER_EMAIL_CONFLICT = new DataIntegrityViolationException(
		"Duplicate entry '" + EMAIL + "' for key 'uk_user_email_email'");

	private final UserReader userReader = mock(UserReader.class);
	private final UserWriter userWriter = mock(UserWriter.class);
	private final UserEmailWriter userEmailWriter = mock(UserEmailWriter.class);
	private final EmailClaims emailClaims = mock(EmailClaims.class);
	private final MemberSignupSupport memberSignupSupport = mock(MemberSignupSupport.class);
	private EmailSignupService service;

	@BeforeEach
	void setUp() {
		PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
		when(passwordEncoder.encode(anyString())).thenReturn("{bcrypt}hash");
		User user = mock(User.class);
		when(user.getId()).thenReturn(USER_ID);
		when(userReader.findByLoginId(any())).thenReturn(Optional.empty());
		when(userWriter.save(any())).thenReturn(user);
		// moa 2026-12-04: 더하기(FR-025) 대상 조회용 reader 두 개가 생성자에 더해졌다. 이 테스트는 쓰지 않는다
		// moa 2026-12-13: 관리자 삭제 안내(018 US5-AC14)용 설정 두 개가 더해졌다. 이 테스트는 쓰지 않는다
		service = new EmailSignupService(userReader, userWriter, userEmailWriter, emailClaims, memberSignupSupport,
			passwordEncoder, mock(UserProfileReader.class), mock(UserSocialAccountReader.class),
			new WithdrawalProperties(30), mock(AuthMailProperties.class));
	}

	@Test
	@DisplayName("Edge 이메일 점유에 실패하면 회원 이메일을 저장하지 않고 B506이다")
	void userEmailIsSavedOnlyAfterClaim() {
		when(emailClaims.claim(USER_ID, EMAIL)).thenReturn(false);

		assertThatThrownBy(this::signUp).isInstanceOfSatisfying(ServiceException.class,
			ex -> assertThat(ex.getErrorCode())
				.isEqualTo(ErrorCode.EMAIL_ALREADY_REGISTERED));
		verify(userEmailWriter, never()).save(any());
	}

	@Test
	@DisplayName("Edge 회원 이메일 유일 제약 위반은 원인(이메일 원문이 든 드라이버 문구)을 붙이지 않은 B506이다")
	void userEmailConflictHasNoCause() {
		when(emailClaims.claim(USER_ID, EMAIL)).thenReturn(true);
		when(userEmailWriter.save(any())).thenThrow(USER_EMAIL_CONFLICT);

		assertThatThrownBy(this::signUp).isInstanceOfSatisfying(ServiceException.class, ex -> {
			assertThat(ex.getErrorCode())
				.isEqualTo(ErrorCode.EMAIL_ALREADY_REGISTERED);
			assertThat(ex.getCause()).isNull();
			assertThat(ex.getMessage()).doesNotContain(EMAIL);
		});
	}

	private void signUp() {
		service.signUp(EMAIL, LocalDateTime.now(), "kim_user", "moa12345", "모아킴",
			List.of(new TermsAgreementDto("SERVICE", "draft"), new TermsAgreementDto("PRIVACY", "draft")), false);
	}
}
