package com.moa.common.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 에러 코드 목록.
 * 에러 코드 목록의 정본이다. 코드 형식은 영문 대문자 한 글자(V 검증, A 인증·인가, R 리소스, B 업무, S 시스템) + 세 자리 숫자.
 * 기본 코드는 psw-dev-kit CONTRACT.md 4절의 표와 같다. 프론트 템플릿이 이 코드로 화면 문구를 고른다.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

	// V: 입력 검증
	INVALID_INPUT("V001", HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다."),
	METHOD_NOT_ALLOWED("V002", HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다."),
	UNSUPPORTED_MEDIA_TYPE("V003", HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 요청 형식입니다."),

	// A: 인증·인가
	UNAUTHORIZED("A001", HttpStatus.UNAUTHORIZED, "인증이 필요합니다."),
	ACCESS_TOKEN_EXPIRED("A002", HttpStatus.UNAUTHORIZED, "액세스 토큰이 만료되었습니다."),
	INVALID_REFRESH_TOKEN("A003", HttpStatus.UNAUTHORIZED, "리프레시 토큰이 유효하지 않습니다."),
	REFRESH_TOKEN_REUSED("A004", HttpStatus.UNAUTHORIZED, "이미 사용된 리프레시 토큰입니다. 다시 로그인해 주세요."),
	FORBIDDEN("A005", HttpStatus.FORBIDDEN, "권한이 없습니다."),
	INVALID_CREDENTIALS("A006", HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 올바르지 않습니다."),
	ACCOUNT_LOCKED("A007", HttpStatus.UNAUTHORIZED, "잠긴 계정입니다. 관리자에게 문의해 주세요."),
	// moa 010 소셜 로그인 (specs/010-social-login contracts/auth-oauth.md). A016(재가입 제한)은 쓰지 않는다 (021 D5)
	OAUTH_PROVIDER_DISABLED("A008", HttpStatus.NOT_FOUND, "사용할 수 없는 로그인 방식입니다."),
	OAUTH_FAILED("A009", HttpStatus.BAD_REQUEST, "소셜 로그인에 실패했습니다. 다시 시도해 주세요."),
	// moa 010 US5: 관리자·운영자는 소셜 계정을 연결하지 않는다 (specs/010-social-login FR-007, 결정 D12)
	SOCIAL_LINK_NOT_ALLOWED("A010", HttpStatus.FORBIDDEN, "관리자·운영자 계정에는 소셜 계정을 연결할 수 없습니다."),
	SOCIAL_MEMBER_ROLE_NOT_ALLOWED("A011", HttpStatus.CONFLICT, "소셜 계정 회원에게는 관리 역할을 줄 수 없습니다."),
	SOCIAL_ACCOUNT_IN_USE("A012", HttpStatus.CONFLICT, "이미 다른 회원에 연결된 소셜 계정입니다."),
	// moa 010 US5: 비밀번호가 없는 회원의 마지막 소셜 연결 (FR-006, US5-AC6)
	SOCIAL_UNLINK_LAST_METHOD("A013", HttpStatus.CONFLICT, "유일한 로그인 수단이라 연결을 해제할 수 없습니다."),
	SOCIAL_EMAIL_UNVERIFIED("A014", HttpStatus.BAD_REQUEST, "제공자에서 이메일 인증을 마친 뒤 다시 시도해 주세요."),
	SOCIAL_EMAIL_IN_USE("A015", HttpStatus.CONFLICT, "다른 방식으로 가입된 이메일입니다."),
	TERMS_NOT_AGREED("A017", HttpStatus.BAD_REQUEST, "필수 약관에 동의해 주세요."),
	// moa 008 파티 (specs/008-party contracts/party-api.md "오류 코드")
	PARTY_HOST_ONLY("A101", HttpStatus.FORBIDDEN, "방장만 할 수 있습니다."),
	PARTY_MEMBER_ONLY("A102", HttpStatus.FORBIDDEN, "파티 멤버만 할 수 있습니다."),
	PARTY_NOT_ALLOWED("A103", HttpStatus.FORBIDDEN, "관리자 계정은 파티를 쓸 수 없습니다."),
	// moa 024 길드 (specs/024-guild contracts/guild-api.md "오류 코드")
	GUILD_OWNER_ONLY("A601", HttpStatus.FORBIDDEN, "길드장만 할 수 있습니다."),
	GUILD_MANAGER_ONLY("A602", HttpStatus.FORBIDDEN, "길드장과 운영진만 할 수 있습니다."),
	GUILD_MEMBER_ONLY("A603", HttpStatus.FORBIDDEN, "길드원만 할 수 있습니다."),
	GUILD_NOT_ALLOWED("A604", HttpStatus.FORBIDDEN, "관리자 계정은 길드를 쓸 수 없습니다."),
	GUILD_TARGET_NOT_ALLOWED("A605", HttpStatus.FORBIDDEN, "그 길드원에게는 할 수 없습니다."),
	// moa 015 숏폼 (specs/015-game-shortform contracts/shortform-api.md "오류 코드")
	SHORTFORM_NOT_ALLOWED("A701", HttpStatus.FORBIDDEN, "관리자 계정은 숏폼을 올리거나 좋아요를 누를 수 없습니다."),
	SHORTFORM_OWNER_ONLY("A702", HttpStatus.FORBIDDEN, "내 숏폼만 고치거나 지울 수 있습니다."),
	// moa 009 마이페이지 (specs/009-mypage contracts/profile-api.md)
	MYPAGE_NOT_ALLOWED("A201", HttpStatus.FORBIDDEN, "관리자 계정은 마이페이지를 쓸 수 없습니다."),
	// moa 018 회원 탈퇴 (specs/018-member-withdrawal contracts/withdrawal-api.md). 본인 확인에 성공한 다음에만 쓴다
	ACCOUNT_WITHDRAWN("A401", HttpStatus.UNAUTHORIZED, "탈퇴한 계정입니다. 유예 기간 안에 복구할 수 있습니다."),
	ACCOUNT_PURGE_PENDING("A402", HttpStatus.UNAUTHORIZED, "복구할 수 있는 기간이 지난 계정입니다."),
	RECOVERY_NOT_AVAILABLE("A403", HttpStatus.BAD_REQUEST, "복구할 수 없습니다. 다시 로그인해 주세요."),
	// moa 018 US5: 관리자가 지운 지 30일 안의 계정으로 본인 확인에 성공함. details.supportEmail (specs/018-member-withdrawal R19)
	ACCOUNT_DELETED_BY_ADMIN("A404", HttpStatus.UNAUTHORIZED, "관리자가 삭제한 계정입니다. 운영팀에 문의해 주세요."),
	// moa 021 회원 정지 (specs/021-member-suspension contracts/suspension-api.md). A405는 본인 확인에 성공한 다음에만 쓴다.
	// A405 details.until(영구면 없음)·supportEmail, A406 details.until, 한꺼번에 삭제의 A407 details.ids
	ACCOUNT_SUSPENDED("A405", HttpStatus.UNAUTHORIZED, "이용이 정지된 계정입니다."),
	ACCOUNT_READ_ONLY("A406", HttpStatus.FORBIDDEN, "읽기 전용 정지 중이라 할 수 없습니다."),
	SUSPENSION_PERMANENT("A407", HttpStatus.CONFLICT, "영구 정지 중인 계정은 탈퇴하거나 삭제할 수 없습니다."),
	// moa 019 기본 회원가입·로그인 (specs/019-basic-signup contracts/auth-api.md). A501은 details.lockedUntil을 싣는다
	LOGIN_TEMPORARILY_LOCKED("A501", HttpStatus.UNAUTHORIZED, "로그인을 여러 번 실패해 잠시 로그인할 수 없습니다."),
	EMAIL_SIGNUP_EXPIRED("A502", HttpStatus.UNAUTHORIZED, "이메일 인증 시간이 지났습니다. 처음부터 다시 해 주세요."),
	PASSWORD_RESET_EXPIRED("A503", HttpStatus.UNAUTHORIZED, "비밀번호 재설정 시간이 지났습니다. 처음부터 다시 해 주세요."),
	EMAIL_DISABLED("A504", HttpStatus.NOT_FOUND, "지금은 이메일 가입과 비밀번호 재설정을 쓸 수 없습니다."),

	// R: 리소스
	NOT_FOUND("R001", HttpStatus.NOT_FOUND, "대상을 찾을 수 없습니다."),
	DUPLICATE_RESOURCE("R002", HttpStatus.CONFLICT, "이미 존재합니다."),

	// B: 업무 규칙
	INVALID_STATE("B001", HttpStatus.CONFLICT, "현재 상태에서 할 수 없는 요청입니다."),
	// moa 008 파티 (specs/008-party contracts/party-api.md "오류 코드")
	PARTY_FULL("B101", HttpStatus.CONFLICT, "정원이 찼습니다."),
	PARTY_CLOSED("B102", HttpStatus.CONFLICT, "모집이 마감되었습니다."),
	PARTY_ALREADY_JOINED("B103", HttpStatus.CONFLICT, "이미 파티에 속해 있습니다."),
	PARTY_BANNED("B104", HttpStatus.CONFLICT, "이 파티에는 들어올 수 없습니다."),
	PARTY_POSITION_FULL("B105", HttpStatus.CONFLICT, "그 포지션은 자리가 찼습니다."),
	PARTY_POSITION_REQUIRED("B106", HttpStatus.BAD_REQUEST, "포지션을 골라 주세요."),
	PARTY_INVITE_INVALID("B107", HttpStatus.NOT_FOUND, "유효하지 않은 초대입니다."),
	PARTY_JOIN_REQUEST_PENDING("B108", HttpStatus.CONFLICT, "이미 대기 중인 신청이 있습니다."),
	PARTY_CAPACITY_BELOW_MEMBERS("B109", HttpStatus.CONFLICT, "모집 인원을 지금 인원보다 작게 할 수 없습니다."),
	PARTY_POSITION_OCCUPIED("B110", HttpStatus.CONFLICT, "멤버가 있는 포지션은 빼거나 줄일 수 없습니다."),
	PARTY_GAME_LOCKED("B111", HttpStatus.CONFLICT, "멤버가 있는 포지션 파티는 게임을 바꿀 수 없습니다."),
	PARTY_JOIN_POLICY_MISMATCH("B112", HttpStatus.CONFLICT, "이 참가 방식으로는 들어올 수 없습니다."),
	PARTY_KICK_SELF("B113", HttpStatus.CONFLICT, "자기 자신을 내보낼 수 없습니다."),
	PARTY_ALREADY_INVITED("B114", HttpStatus.CONFLICT, "이미 이 파티의 멤버이거나 초대를 받은 회원입니다."),
	PARTY_REINVITE_TOO_SOON("B115", HttpStatus.CONFLICT, "지금은 이 회원을 초대할 수 없습니다."),
	PARTY_CHAT_TOO_FAST("B116", HttpStatus.TOO_MANY_REQUESTS, "메시지를 너무 빨리 보내고 있습니다. 잠시 뒤에 보내 주세요."),
	// 길드 (specs/024-guild contracts/guild-api.md "오류 코드")
	GUILD_NAME_IN_USE("B601", HttpStatus.CONFLICT, "이미 쓰는 길드 이름입니다."),
	GUILD_FULL("B602", HttpStatus.CONFLICT, "길드 정원이 찼습니다."),
	GUILD_LIMIT_EXCEEDED("B603", HttpStatus.CONFLICT, "길드는 5개까지 들 수 있습니다."),
	GUILD_ALREADY_JOINED("B604", HttpStatus.CONFLICT, "이미 이 길드의 길드원입니다."),
	GUILD_BANNED("B605", HttpStatus.CONFLICT, "이 길드에는 들어올 수 없습니다."),
	GUILD_JOIN_POLICY_MISMATCH("B606", HttpStatus.CONFLICT, "이 참가 방식으로는 들어올 수 없습니다."),
	GUILD_JOIN_REQUEST_PENDING("B607", HttpStatus.CONFLICT, "이미 대기 중인 신청이 있습니다."),
	GUILD_REAPPLY_TOO_SOON("B608", HttpStatus.CONFLICT, "거절된 날에는 다시 신청할 수 없습니다."),
	GUILD_INVITATION_INVALID("B609", HttpStatus.NOT_FOUND, "유효하지 않은 초대입니다."),
	GUILD_ALREADY_INVITED("B610", HttpStatus.CONFLICT, "이미 길드원이거나 초대를 받은 회원입니다."),
	GUILD_OWNER_CANNOT_LEAVE("B611", HttpStatus.CONFLICT, "길드장을 넘긴 뒤 나갈 수 있습니다."),
	GUILD_CHANNEL_LIMIT("B612", HttpStatus.CONFLICT, "채널은 20개까지 만들 수 있습니다."),
	GUILD_CHANNEL_NAME_IN_USE("B613", HttpStatus.CONFLICT, "이미 있는 채널 이름입니다."),
	GUILD_LAST_CHANNEL("B614", HttpStatus.CONFLICT, "마지막 채널은 지울 수 없습니다."),
	GUILD_SELF_TARGET("B616", HttpStatus.CONFLICT, "자기 자신에게는 할 수 없습니다."),
	GUILD_CHAT_TOO_FAST("B617", HttpStatus.TOO_MANY_REQUESTS, "메시지를 너무 빨리 보내고 있습니다. 잠시 뒤에 보내 주세요."),
	GUILD_REINVITE_TOO_SOON("B618", HttpStatus.CONFLICT, "지금은 이 회원을 초대할 수 없습니다."),
	// moa 015 숏폼 (specs/015-game-shortform FR-002, FR-006)
	SHORTFORM_FORMAT("B701", HttpStatus.BAD_REQUEST, "MP4·MOV·WebM 영상만 올릴 수 있습니다."),
	SHORTFORM_DURATION("B702", HttpStatus.BAD_REQUEST, "영상 길이는 3~60초여야 합니다."),
	SHORTFORM_TOO_LARGE("B703", HttpStatus.BAD_REQUEST, "영상은 200MB까지 올릴 수 있습니다."),
	SHORTFORM_DAILY_LIMIT("B704", HttpStatus.CONFLICT, "하루에 10개까지 올릴 수 있습니다."),
	// 닉네임 (specs/009-mypage research R4). 010 가입·009 변경·관리자 이름 바꾸기가 함께 쓴다
	NICKNAME_TAGS_EXHAUSTED("B201", HttpStatus.CONFLICT, "이 닉네임은 더 쓸 수 없습니다. 다른 닉네임을 골라 주세요."),
	// 다시 바꿀 수 있는 시각은 오류에 싣지 않고 프로필 조회의 nicknameChangeableAt으로 준다 (specs/009-mypage research R5)
	NICKNAME_CHANGE_TOO_SOON("B202", HttpStatus.CONFLICT, "아직 닉네임을 바꿀 수 없습니다."),
	// 고객센터 (specs/017-customer-center research R9)
	FAQ_LIMIT_EXCEEDED("B301", HttpStatus.CONFLICT, "FAQ는 200개까지 둘 수 있습니다."),
	// moa 018 US5: 관리자 복구를 할 수 없음 (지운 지 30일 지남, 관리자 계정. specs/018-member-withdrawal R19)
	ADMIN_RESTORE_NOT_AVAILABLE("B401", HttpStatus.CONFLICT, "복구할 수 없는 계정입니다."),
	// 기본 회원가입·로그인 (specs/019-basic-signup contracts/auth-api.md). B501은 details.remainingAttempts,
	// B504는 details.retryAfterSeconds를 싣는다. B506·B507은 코드를 맞힌 사람에게만 준다
	VERIFICATION_CODE_MISMATCH("B501", HttpStatus.BAD_REQUEST, "인증 코드가 맞지 않습니다."),
	VERIFICATION_CODE_EXPIRED("B502", HttpStatus.BAD_REQUEST, "인증 코드가 만료되었습니다. 새 코드를 받아 주세요."),
	VERIFICATION_CODE_LOCKED("B503", HttpStatus.BAD_REQUEST, "인증 코드를 여러 번 틀렸습니다. 새 코드를 받아 주세요."),
	VERIFICATION_RESEND_TOO_SOON("B504", HttpStatus.TOO_MANY_REQUESTS, "잠시 뒤에 다시 받을 수 있습니다."),
	VERIFICATION_SEND_LIMIT("B505", HttpStatus.TOO_MANY_REQUESTS, "인증 코드를 너무 여러 번 받았습니다. 잠시 뒤 다시 해 주세요."),
	EMAIL_ALREADY_REGISTERED("B506", HttpStatus.CONFLICT, "이미 가입된 이메일입니다."),
	EMAIL_USED_BY_SOCIAL("B507", HttpStatus.CONFLICT, "다른 방식으로 가입된 이메일입니다."),
	LOGIN_ID_TAKEN("B508", HttpStatus.CONFLICT, "이미 쓰는 아이디입니다."),
	// moa 019 FR-026: 관리자 로그인 실패 잠금 풀기 (2026-12-27)
	LOGIN_FAILURE_NOT_LOCKED("B509", HttpStatus.CONFLICT, "로그인 실패로 잠긴 계정이 아닙니다."),
	// moa 025: 금칙어 관리 (specs/025-forbidden-words contracts). 맞춘 비교 값이 같은 키워드가 이미 있다.
	// 2026-12-27 B601에서 옮김: 길드(024) B601과 겹쳤다. 기능마다 백 단위 대역을 쓴다
	FORBIDDEN_WORD_DUPLICATE("B901", HttpStatus.CONFLICT, "이미 있는 키워드입니다."),

	// moa 026: 이력 내보내기 (specs/026-history-export contracts). 엑셀 10,000줄·PDF 2,000줄을 넘으면 막는다
	HISTORY_EXPORT_TOO_MANY_ROWS("B801", HttpStatus.BAD_REQUEST, "한 번에 받을 수 있는 줄 수를 넘었습니다."),

	// S: 시스템
	INTERNAL_ERROR("S001", HttpStatus.INTERNAL_SERVER_ERROR, "처리 중 문제가 발생했습니다.");

	private final String code;
	private final HttpStatus httpStatus;
	private final String message;
}
