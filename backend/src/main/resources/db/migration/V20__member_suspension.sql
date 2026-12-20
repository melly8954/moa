-- moa: 회원 정지. 스펙 specs/021-member-suspension (FR-001~FR-005·FR-017, research R1, data-model.md)
-- 020 V19(랜딩) 다음이다. 지금 걸린 정지(회원당 한 행)와 정지 이력 두 테이블이다. 외래 키는 두지 않는다 (docs/db.md)
-- 정지 사유는 개인정보라 회원 파기 때 두 테이블의 그 회원 행을 함께 지운다 (018 MemberPurge, docs/privacy.md)
CREATE TABLE tb_user_suspension
(
    user_id    BIGINT      NOT NULL COMMENT '정지된 회원 ID (PK: 1:1 테이블)',
    history_id BIGINT      NOT NULL COMMENT '이 정지의 이력 ID',
    type       VARCHAR(20) NOT NULL COMMENT '정지 종류 (READ_ONLY, ACCESS_BLOCKED)',
    ends_at    DATETIME(6) NULL COMMENT '정지 끝 시각 (NULL: 영구)',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_user_suspension_history_id (history_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '지금 걸린 회원 정지 (PK: 1:1 테이블; 감사 열 없음: 누가·사유는 이력에)';

CREATE TABLE tb_user_suspension_history
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL COMMENT '정지된 회원 ID',
    type       VARCHAR(20)  NOT NULL COMMENT '정지 종류 (READ_ONLY, ACCESS_BLOCKED)',
    period     VARCHAR(20)  NOT NULL COMMENT '정지 기간 (DAYS_1, DAYS_3, DAYS_7, DAYS_30, PERMANENT)',
    started_at DATETIME(6)  NOT NULL COMMENT '정지 시작 시각',
    ends_at    DATETIME(6)  NULL COMMENT '정지 끝 시각 (NULL: 영구)',
    reason     VARCHAR(200) NOT NULL COMMENT '정지 사유 (개인정보; 회원 파기 때 지움)',
    end_type   VARCHAR(20)  NULL COMMENT '끝난 방법 (RELEASED, REPLACED; NULL: 안 끝남 또는 끝 시각 지남)',
    ended_at   DATETIME(6)  NULL COMMENT '관리자가 풀거나 바꾼 시각',
    ended_by   BIGINT       NULL COMMENT '풀거나 바꾼 관리자 ID',
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    created_by BIGINT       NOT NULL,
    updated_by BIGINT       NOT NULL,
    PRIMARY KEY (id),
    KEY idx_user_suspension_history_user_id_started_at (user_id, started_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '회원 정지 이력 (created_by: 정지한 관리자)';
