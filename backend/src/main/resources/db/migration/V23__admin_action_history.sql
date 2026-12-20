-- moa: 관리자 작업 이력 테이블과 관리 메뉴. 스펙 specs/023-admin-action-history (FR-001·FR-005·FR-009)
-- 관리자가 계정에 한 제재 작업(정지·정지 변경·정지 해제, 관리자 삭제·복구, 잠금·잠금 해제)을 대상 계정마다 한 행 남긴다.
-- 1년 뒤 정리기가 지운다. 계정이 파기되면 그 사람의 아이디·닉네임#태그·사유만 지운다 (FR-012·FR-013)
CREATE TABLE tb_admin_action_history
(
    id                         BIGINT       NOT NULL AUTO_INCREMENT,
    action_type                VARCHAR(30)  NOT NULL COMMENT '작업 종류 (SUSPEND, SUSPENSION_CHANGE, SUSPENSION_RELEASE, ADMIN_DELETE, RESTORE, LOCK, UNLOCK)',
    actor_user_id              BIGINT       NOT NULL COMMENT '작업자 계정 ID',
    actor_login_id             VARCHAR(50)  NULL COMMENT '작업 때 작업자 아이디 (NULL: 계정 파기로 지움)',
    target_user_id             BIGINT       NOT NULL COMMENT '대상 계정 ID',
    target_login_id            VARCHAR(50)  NULL COMMENT '작업 때 대상 아이디 (NULL: 계정 파기로 지움)',
    target_nickname            VARCHAR(50)  NULL COMMENT '작업 때 대상 닉네임 (NULL: 프로필 없음 또는 계정 파기로 지움)',
    target_nickname_tag        CHAR(4)      NULL COMMENT '작업 때 대상 닉네임 태그 (NULL: 프로필 없음 또는 계정 파기로 지움)',
    reason                     VARCHAR(200) NULL COMMENT '관리자가 적은 사유 (개인정보; NULL: 사유 없는 작업 또는 계정 파기로 지움)',
    suspension_type            VARCHAR(20)  NULL COMMENT '정지 종류 (READ_ONLY, ACCESS_BLOCKED; NULL: 정지 작업 아님)',
    suspension_period          VARCHAR(20)  NULL COMMENT '정지 기간 (DAYS_1, DAYS_3, DAYS_7, DAYS_30, PERMANENT; NULL: 정지 작업 아님)',
    suspension_ends_at         DATETIME(6)  NULL COMMENT '정지 끝 시각 (NULL: 영구 또는 정지·정지 변경 아님)',
    previous_suspension_type   VARCHAR(20)  NULL COMMENT '바뀌기 전 정지 종류 (READ_ONLY, ACCESS_BLOCKED; NULL: 정지 변경 아님)',
    previous_suspension_period VARCHAR(20)  NULL COMMENT '바뀌기 전 정지 기간 (DAYS_1, ... PERMANENT; NULL: 정지 변경 아님)',
    restore_lock               VARCHAR(20)  NULL COMMENT '복구 때 잠금 처리 (NONE, UNLOCKED, KEPT; NULL: 복구 아님)',
    created_at                 DATETIME(6)  NOT NULL,
    updated_at                 DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_admin_action_history_created_at (created_at),
    KEY idx_admin_action_history_action_type_created_at (action_type, created_at),
    KEY idx_admin_action_history_actor_login_id_created_at (actor_login_id, created_at),
    KEY idx_admin_action_history_target_login_id_created_at (target_login_id, created_at),
    KEY idx_admin_action_history_target_user_id_created_at (target_user_id, created_at),
    KEY idx_admin_action_history_actor_user_id (actor_user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '관리자 작업 이력 (작업 시각: created_at)';

-- 관리 메뉴: 운영 아래 파기 이력 다음 (specs/001-admin-menus FR-001)
INSERT INTO tb_menu (parent_id, name, screen_key, icon, sort_order, enabled, audience, visibility,
                     created_at, updated_at, created_by, updated_by)
VALUES (10, '작업 이력', 'ADMIN_ACTION_HISTORIES', 'history', 50, TRUE, 'ADMIN', NULL, NOW(6), NOW(6), 1, 1);
