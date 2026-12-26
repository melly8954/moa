package com.moa.api.service.user;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.moa.api.dto.user.UserDto;
import com.moa.api.entity.user.User;
import com.moa.api.entity.user.UserSuspension;
import com.moa.api.repository.reader.user.UserReader;
import com.moa.api.repository.reader.user.UserSuspensionReader;
import com.moa.common.exception.ErrorCode;
import com.moa.common.exception.ServiceException;
import com.moa.common.response.ErrorResponse.FieldError;
import com.moa.common.security.recovery.RecoveryTicket;

import lombok.RequiredArgsConstructor;

/**
 * 회원 탈퇴와 복구 (specs/018-member-withdrawal research R4·R5). 트랜잭션은 Application이 연다.
 */
@Service
@RequiredArgsConstructor
public class MemberWithdrawalService {

	private final UserReader userReader;
	private final WithdrawalProperties withdrawalProperties;
	private final PasswordEncoder passwordEncoder;
	// moa 021: 영구 정지 회원은 탈퇴할 수 없다 (specs/021-member-suspension FR-013, research R13)
	private final UserSuspensionReader userSuspensionReader;

	/** 탈퇴 확인 문구 (moa 020, 2026-12-06 사용자 결정). 화면 문구 accountManagement.withdraw.phrase와 같아야 한다 */
	public static final String CONFIRMATION = "탈퇴하겠습니다";
	static final String CONFIRMATION_FIELD = "confirmation";
	static final String PASSWORD_FIELD = "password";

	/**
	 * 탈퇴 전에 회원 행을 잠근다. 트랜잭션 안에서 다른 조회보다 먼저 부른다.
	 * 다른 조회(관리자 확인 등)가 먼저 엔터티를 올리면, 잠근 뒤에도 Hibernate가 그 옛 엔터티를 돌려줘 동시에 들어온 탈퇴의 시각을 덮는다.
	 *
	 * @throws ServiceException 없는 회원이면 R001
	 */
	public void lock(Long userId) {
		userReader.findForUpdateIncludingWithdrawn(userId)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
	}

	/**
	 * 확인 문구와 비밀번호를 확인하고 탈퇴시킨다. 회원 행을 잠가 읽으므로 트랜잭션 안에서 부른다.
	 * moa 020(2026-12-06): 닉네임 확인 대신 현재 비밀번호와 확인 문구를 받는다. 비밀번호가 없는 계정(소셜로만 가입)은 확인 문구만 본다
	 *
	 * @param password 회원이 입력한 지금 비밀번호. 비밀번호가 없는 계정은 보지 않는다
	 * @param confirmation 회원이 입력한 확인 문구. 앞뒤 공백을 무시하고 {@link #CONFIRMATION}과 같아야 한다
	 * @return 탈퇴한 시각. 이미 탈퇴했으면(동시에 두 번) 그때의 시각을 그대로 돌려준다
	 * @throws ServiceException 없는 회원이면 R001, 확인 문구가 다르거나 비밀번호가 틀리면 V001(칸 {@code confirmation}·{@code password}).
	 *         moa 021: 영구 정지 중이면 A407. 확인 문구·비밀번호를 비교하기 전에 본다 (specs/021-member-suspension plan P11)
	 */
	public LocalDateTime withdraw(Long userId, String password, String confirmation, LocalDateTime now) {
		User user = userReader.findForUpdateIncludingWithdrawn(userId)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (user.isWithdrawn()) {
			return user.getWithdrawnAt();
		}
		// moa 021: 영구 정지는 입력과 상관없이 안 되는 요청이라 비밀번호를 비교하지 않는다. 기간 정지는 그대로 탈퇴된다(정지는 남는다)
		if (userSuspensionReader.find(userId).filter(UserSuspension::isPermanent).isPresent()) {
			throw new ServiceException(ErrorCode.SUSPENSION_PERMANENT);
		}
		List<FieldError> errors = new ArrayList<>();
		if (confirmation == null || !CONFIRMATION.equals(confirmation.strip())) {
			errors.add(new FieldError(CONFIRMATION_FIELD, "확인 문구가 일치하지 않습니다."));
		}
		if (user.hasPassword() && (password == null || !passwordEncoder.matches(password, user.getPassword()))) {
			errors.add(new FieldError(PASSWORD_FIELD, "비밀번호가 맞지 않습니다."));
		}
		if (!errors.isEmpty()) {
			throw new ServiceException(ErrorCode.INVALID_INPUT, ErrorCode.INVALID_INPUT.getMessage(), errors);
		}
		user.withdraw(now);
		return user.getWithdrawnAt();
	}

	/**
	 * @throws ServiceException 복구 쿠키가 없거나 서명·만료·용도가 맞지 않으면 A403
	 */
	public RecoveryTicket requireTicket(Optional<RecoveryTicket> ticket) {
		return ticket.orElseThrow(() -> new ServiceException(ErrorCode.RECOVERY_NOT_AVAILABLE));
	}

	/**
	 * 복구 안내 (GET). 쿠키의 회원이 지금도 그 탈퇴 상태인지 본다.
	 *
	 * @return 완전 삭제 예정 시각
	 * @throws ServiceException 이미 복구했거나 다시 탈퇴했거나 지워졌으면 A403, 유예가 지났으면 A402
	 */
	public LocalDateTime requireRecoverable(RecoveryTicket ticket, LocalDateTime now) {
		User user = userReader.findIncludingWithdrawn(ticket.userId())
			.filter(found -> sameWithdrawal(found, ticket))
			.orElseThrow(() -> new ServiceException(ErrorCode.RECOVERY_NOT_AVAILABLE));
		if (!withdrawalProperties.recoverable(user.getWithdrawnAt(), now)) {
			throw new ServiceException(ErrorCode.ACCOUNT_PURGE_PENDING);
		}
		return withdrawalProperties.purgeAt(user.getWithdrawnAt());
	}

	/**
	 * 복구한다 (POST). 회원 행을 잠가 읽으므로 트랜잭션 안에서 부른다. 탈퇴 전 그대로 돌아온다(탈퇴 시각만 비운다).
	 *
	 * @throws ServiceException 이미 복구했거나 다시 탈퇴했거나 지워졌으면 A403, 잠겼으면 A007, 유예가 지났으면 A402
	 */
	public UserDto restore(RecoveryTicket ticket, LocalDateTime now) {
		User user = userReader.findForUpdateIncludingWithdrawn(ticket.userId())
			.filter(found -> sameWithdrawal(found, ticket))
			.orElseThrow(() -> new ServiceException(ErrorCode.RECOVERY_NOT_AVAILABLE));
		if (user.isLocked()) {
			throw new ServiceException(ErrorCode.ACCOUNT_LOCKED);
		}
		if (!withdrawalProperties.recoverable(user.getWithdrawnAt(), now)) {
			throw new ServiceException(ErrorCode.ACCOUNT_PURGE_PENDING);
		}
		user.restore();
		return UserDto.from(user);
	}

	/**
	 * moa 018 US6: 관리자 복구 전에 회원 행을 잠그고, 탈퇴 예정(관리자가 지우지 않음, 파기 전)인지 본다 (FR-032, 2026-12-27).
	 * 트랜잭션 안에서 다른 조회보다 먼저 부른다({@link #lock}과 같은 이유)
	 *
	 * @return 탈퇴 예정이면 true. 아니면(활동 중, 관리자가 지움, 없음) false라 관리자 삭제 복구로 넘긴다
	 */
	public boolean lockIfWithdrawn(Long userId) {
		return userReader.findForUpdateIncludingWithdrawn(userId).filter(User::isWithdrawn).isPresent();
	}

	/**
	 * moa 018 US6: 관리자가 탈퇴를 취소한다 (FR-032, 2026-12-27). 회원이 스스로 복구할 때처럼 탈퇴 시각만 비운다.
	 * 관리자 잠금은 막지 않는다(잠금을 풀지는 부르는 쪽이 고른다). {@link #lockIfWithdrawn} 뒤 같은 트랜잭션에서 부른다
	 *
	 * @throws ServiceException 탈퇴 예정이 아니면 R001, 탈퇴한 지 유예 기간이 지났으면 B401
	 */
	public void cancelByAdmin(Long userId, LocalDateTime now) {
		User user = userReader.findForUpdateIncludingWithdrawn(userId)
			.filter(User::isWithdrawn)
			.orElseThrow(() -> new ServiceException(ErrorCode.NOT_FOUND));
		if (!withdrawalProperties.recoverable(user.getWithdrawnAt(), now)) {
			throw new ServiceException(ErrorCode.ADMIN_RESTORE_NOT_AVAILABLE);
		}
		user.restore();
	}

	/** 본인 확인 때와 같은 탈퇴인지. 다시 탈퇴했으면 시각이 달라 옛 쿠키를 쓸 수 없다 (DB는 마이크로초까지 둔다) */
	private static boolean sameWithdrawal(User user, RecoveryTicket ticket) {
		return user.isWithdrawn() && user.getWithdrawnAt()
			.truncatedTo(ChronoUnit.MICROS)
			.equals(ticket.withdrawnAt().truncatedTo(ChronoUnit.MICROS));
	}
}
