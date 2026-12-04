-- moa: 회원 이메일, 이메일 점유(소셜 이메일 백필), 이메일 인증 코드, 로그인 실패 잠금. 스펙 specs/019-basic-signup (FR-005~FR-008, FR-015, FR-021, research.md R1·R2·R3·R6)
-- 018 V13(탈퇴 칸)·017 V14(파기 대상 INQUIRY) 다음이다. 키트 tb_user는 고치지 않는다 (research R1)

-- 1. 회원 이메일 (UserEmail, 1:1). 가입 인증·비밀번호 재설정에만 쓴다 (FR-002)
-- email은 utf8mb4_bin: 유일성 기준은 점유 표의 해시(바이트)이고, utf8mb4_unicode_ci는 악센트도 무시해 다른 이메일을 같게 본다 (research R2)
CREATE TABLE tb_user_email (
    user_id      BIGINT        NOT NULL COMMENT '회원 ID',
    email        VARCHAR(255)  NOT NULL COLLATE utf8mb4_bin COMMENT '인증한 회원 이메일 (공백 제거·소문자; utf8mb4_bin: 점유 해시와 같은 바이트 기준)',
    verified_at  DATETIME(6)   NOT NULL COMMENT '이메일 인증 시각',
    created_at   DATETIME(6)   NOT NULL,
    updated_at   DATETIME(6)   NOT NULL,
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_user_email_email (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '회원 이메일 (PK: 1:1 테이블; 가입 인증·비밀번호 재설정에만 씀)';

-- 2. 이메일 점유 (EmailClaim). 회원 이메일과 소셜 연결 이메일을 통틀어 한 이메일은 한 회원만 쓴다 (FR-005, research R2)
CREATE TABLE tb_email_claim (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    email_hash  CHAR(64)     NOT NULL COMMENT '이메일 해시 (SHA-256 소문자 16진; 공백 제거·소문자 이메일)',
    user_id     BIGINT       NOT NULL COMMENT '점유한 회원 ID',
    created_at  DATETIME(6)  NOT NULL COMMENT '점유한 시각',
    PRIMARY KEY (id),
    UNIQUE KEY uk_email_claim_email_hash (email_hash),
    KEY idx_email_claim_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '이메일 점유 (감사 열 없음: 가입·연결 때 넣고 파기·연결 해제 때 삭제)';

-- 백필: 소셜 연결 이메일. 저장 값은 010 normalizeEmail(strip·소문자)을 거친 값이라 그대로 해시하면 앱 해시와 같다.
-- LOWER(TRIM())으로 감싸지 않는다. 묶음은 바이트로 가른다. 한 이메일을 여러 회원이 쓰면 가장 작은 회원 ID가 점유한다 (research R2)
INSERT INTO tb_email_claim (email_hash, user_id, created_at)
SELECT SHA2(email, 256), MIN(user_id), MIN(created_at)
FROM tb_user_social_account
GROUP BY email COLLATE utf8mb4_bin;

-- 3. 이메일 인증 코드 (EmailVerification). 요청마다 한 행. 이메일 원문은 두지 않는다 (research R3, data-model "상태")
CREATE TABLE tb_email_verification (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    email_hash       CHAR(64)     NOT NULL COMMENT '이메일 해시 (HMAC-SHA256; 원문 저장 안 함)',
    purpose          VARCHAR(20)  NOT NULL COMMENT '쓰임 (SIGNUP, PASSWORD_RESET)',
    mail_kind        VARCHAR(20)  NOT NULL COMMENT '보낸 메일 (CODE, ALREADY_REGISTERED, NONE)',
    user_id          BIGINT       NULL     COMMENT '재설정 대상 회원 ID (NULL: 가입이거나 대상 없음)',
    code_hash        CHAR(64)     NOT NULL COMMENT '인증 코드 해시 (HMAC-SHA256)',
    status           VARCHAR(20)  NOT NULL COMMENT '상태 (PENDING, VERIFIED, CONSUMED, REVOKED, LOCKED, SEND_FAILED)',
    failed_attempts  TINYINT      NOT NULL COMMENT '틀린 횟수',
    expires_at       DATETIME(6)  NOT NULL COMMENT '코드 만료 시각',
    verified_at      DATETIME(6)  NULL     COMMENT '코드를 맞힌 시각 (NULL: 안 맞힘)',
    consumed_at      DATETIME(6)  NULL     COMMENT '가입·재설정에 쓴 시각 (NULL: 안 씀)',
    created_at       DATETIME(6)  NOT NULL COMMENT '요청 시각',
    PRIMARY KEY (id),
    KEY idx_email_verification_email_hash_created_at (email_hash, created_at),
    KEY idx_email_verification_user_id (user_id),
    KEY idx_email_verification_expires_at (expires_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '이메일 인증 코드 (감사 열 없음: 요청마다 한 행, 1일 뒤 삭제)';

-- 4. 로그인 실패 기록 (LoginFailure). 회원과 잇지 않아 없는 아이디도 센다 (FR-015, research R6)
CREATE TABLE tb_login_failure (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    login_key       VARCHAR(50)  NOT NULL COMMENT '입력한 로그인 아이디 (공백 제거·소문자)',
    failed_count    TINYINT      NOT NULL COMMENT '연속 로그인 시도 횟수',
    last_failed_at  DATETIME(6)  NOT NULL COMMENT '마지막 시도 시각',
    locked_until    DATETIME(6)  NULL     COMMENT '임시 잠금 풀리는 시각 (NULL: 안 잠김)',
    PRIMARY KEY (id),
    UNIQUE KEY uk_login_failure_login_key (login_key),
    KEY idx_login_failure_last_failed_at (last_failed_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '로그인 실패 기록 (감사 열 없음: 성공하면 삭제, 1일 뒤 삭제)';

-- 5. 파기 이력 대상 종류에 인증 코드·로그인 실패 기록을 더한다. 타입은 그대로다 (docs/db.md "COMMENT", specs/013-purge-log FR-002)
ALTER TABLE tb_purge_log
    MODIFY COLUMN target VARCHAR(30) NOT NULL COMMENT '파기 대상 종류 (LOGIN_HISTORY, NOTIFICATION, REFRESH_TOKEN, RICH_TEXT_IMAGE, MEMBER, INQUIRY, EMAIL_VERIFICATION, LOGIN_FAILURE)';
