-- moa 022: 네이버 로그인. 연결 행의 이메일 확인 여부, 이메일 없는 연결, 네이버 이메일 확인 코드 쓰임
-- 스펙 specs/022-naver-login (FR-004·FR-005·FR-010, plan P3·P5, data-model.md)

ALTER TABLE tb_user_social_account
    MODIFY COLUMN provider VARCHAR(20) NOT NULL COMMENT '소셜 제공자 (GOOGLE, NAVER, DISCORD)',
    MODIFY COLUMN subject VARCHAR(255) NOT NULL COMMENT '제공자 계정 식별자 (구글 sub, 네이버 id; 네이버는 앱마다 다름)',
    MODIFY COLUMN email VARCHAR(255) NULL COMMENT '연결 때 제공자 이메일 (공백 제거·소문자; 바꾸지 않음; NULL: 제공자가 주지 않음)',
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE
        COMMENT '이메일이 확인된 것인지 (구글: 제공자 인증, 네이버: moa 코드 확인 또는 이 회원의 점유 이메일과 같음; 거짓이면 점유·주인 판단·알림 주소에 안 씀)'
        AFTER email;

ALTER TABLE tb_email_verification
    MODIFY COLUMN purpose VARCHAR(20) NOT NULL COMMENT '쓰임 (SIGNUP, PASSWORD_RESET, SOCIAL_EMAIL)';
