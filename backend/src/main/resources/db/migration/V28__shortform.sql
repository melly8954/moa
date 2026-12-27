-- moa 015 게임 플레이 숏폼 (specs/015-game-shortform data-model.md)

-- 1. 숏폼. 영상에 얼굴·목소리가 담길 수 있어 지우면 행과 파일을 바로 지운다 (spec.md FR-015)
CREATE TABLE tb_shortform (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    user_id        BIGINT        NOT NULL COMMENT '올린 회원 ID',
    game_code      VARCHAR(50)   NOT NULL COMMENT '게임 코드 (GAME 그룹)',
    position_code  VARCHAR(50)   NULL     COMMENT '포지션 코드 (<게임>_POSITION 그룹; NULL: 없음)',
    description    VARCHAR(150)  NOT NULL COMMENT '설명 (0~150자)',
    status         VARCHAR(20)   NOT NULL COMMENT '상태 (PROCESSING, READY, FAILED)',
    storage_key    VARCHAR(100)  NOT NULL COMMENT '영상 폴더 안 경로 (yyyy/MM/dd/uuid)',
    duration_ms    INT           NOT NULL COMMENT '길이 (ms, ffprobe)',
    width          INT           NOT NULL COMMENT '원본 너비 (회전 반영)',
    height         INT           NOT NULL COMMENT '원본 높이 (회전 반영)',
    has_audio      BOOLEAN       NOT NULL COMMENT '소리 트랙이 있는지',
    has_hd         BOOLEAN       NOT NULL COMMENT 'hd(짧은 쪽 1080) 파일이 있는지',
    like_count     INT           NOT NULL COMMENT '좋아요 수',
    view_count     INT           NOT NULL COMMENT '조회수',
    processed_at   DATETIME(6)   NULL     COMMENT '공개되거나 실패한 시각 (NULL: 처리 중)',
    created_at     DATETIME(6)   NOT NULL,
    updated_at     DATETIME(6)   NOT NULL,
    created_by     BIGINT        NOT NULL,
    updated_by     BIGINT        NOT NULL,
    PRIMARY KEY (id),
    KEY idx_shortform_status_id (status, id),
    KEY idx_shortform_user_id_id (user_id, id),
    KEY idx_shortform_user_id_created_at (user_id, created_at),
    KEY idx_shortform_game_code_position_code (game_code, position_code, status, id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '숏폼 (하드 삭제: 지우면 영상 파일과 함께 바로 지운다)';

-- 2. 좋아요. 회원마다 숏폼 하나에 하나 (FR-013)
CREATE TABLE tb_shortform_like (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    shortform_id  BIGINT       NOT NULL COMMENT '숏폼 ID',
    user_id       BIGINT       NOT NULL COMMENT '누른 회원 ID',
    created_at    DATETIME(6)  NOT NULL COMMENT '누른 시각 (인기 점수: 지난 7일)',
    updated_at    DATETIME(6)  NOT NULL,
    created_by    BIGINT       NOT NULL,
    updated_by    BIGINT       NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_shortform_like_shortform_id_user_id (shortform_id, user_id),
    KEY idx_shortform_like_shortform_id_created_at (shortform_id, created_at),
    KEY idx_shortform_like_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '숏폼 좋아요 (하드 삭제: 취소하면 지운다)';

-- 3. 조회 기록. 하루 1회 세기에만 쓰고 2일 뒤 지운다 (FR-012, FR-015)
CREATE TABLE tb_shortform_view (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    shortform_id  BIGINT       NOT NULL COMMENT '숏폼 ID',
    viewer_key    VARCHAR(50)  NOT NULL COMMENT '보는 사람 (u:회원 ID 또는 b:브라우저 값)',
    view_date     DATE         NOT NULL COMMENT '본 날짜 (한국 시간)',
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    created_by    BIGINT       NOT NULL,
    updated_by    BIGINT       NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_shortform_view_shortform_id_viewer_key_view_date (shortform_id, viewer_key, view_date),
    KEY idx_shortform_view_view_date (view_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '숏폼 조회 기록 (하드 삭제: 2일 뒤 지운다)';

-- 4. 하루 올린 수. 지운 숏폼도 하루 한도에 센다 (FR-006). 숏폼 행은 지우면 사라지므로 따로 센다. 2일 뒤 지운다
CREATE TABLE tb_shortform_daily_upload (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    user_id       BIGINT       NOT NULL COMMENT '올린 회원 ID',
    upload_date   DATE         NOT NULL COMMENT '올린 날짜 (한국 시간)',
    upload_count  INT          NOT NULL COMMENT '그날 올린 수',
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    created_by    BIGINT       NOT NULL,
    updated_by    BIGINT       NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_shortform_daily_upload_user_id_upload_date (user_id, upload_date),
    KEY idx_shortform_daily_upload_upload_date (upload_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '숏폼 하루 올린 수 (하드 삭제: 2일 뒤 지운다)';

-- 5. 사용자 메뉴 "탐색"(누구나) (spec.md FR-014, 001 FR-007). 공지(20) 다음, 모집(30) 앞에 둔다
INSERT INTO tb_menu (parent_id, name, screen_key, icon, sort_order, enabled, audience, visibility,
                     created_at, updated_at, created_by, updated_by)
SELECT NULL, '탐색', 'EXPLORE', 'compass', 25, TRUE, 'USER', 'PUBLIC', NOW(6), NOW(6), 1, 1
WHERE NOT EXISTS (SELECT 1 FROM tb_menu t WHERE t.screen_key = 'EXPLORE' AND t.deleted_at IS NULL);

-- 6. 알림 종류 COMMENT에 숏폼 알림 2개 (spec.md FR-004). 타입은 그대로 옮겨 적는다
ALTER TABLE tb_notification
    MODIFY COLUMN type VARCHAR(30) NOT NULL COMMENT '알림 종류 (SYSTEM, INQUIRY_ANSWERED, PARTY_APPLIED, PARTY_APPROVED, PARTY_REJECTED, PARTY_HOST_CHANGED, PARTY_KICKED, PARTY_DISSOLVED, PARTY_INVITED, GUILD_INVITED, GUILD_APPLIED, GUILD_APPROVED, GUILD_REJECTED, GUILD_KICKED, GUILD_ROLE_CHANGED, GUILD_OWNER_CHANGED, GUILD_DISBANDED, SHORTFORM_READY, SHORTFORM_FAILED)';
