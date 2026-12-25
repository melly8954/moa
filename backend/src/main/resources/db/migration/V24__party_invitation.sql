-- moa: 파티 회원 직접 초대. 스펙 specs/008-party US11 (data-model.md "tb_party_invitation", FR-032)

-- 1. 파티 초대 (하드 삭제: 끝난 초대는 상태로 남김. 해산하면 대기 초대를 CANCELLED로)
CREATE TABLE tb_party_invitation (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    party_id         BIGINT       NOT NULL COMMENT '파티 ID',
    inviter_user_id  BIGINT       NOT NULL COMMENT '초대한 멤버 회원 ID',
    invitee_user_id  BIGINT       NOT NULL COMMENT '초대받은 회원 ID',
    status           VARCHAR(20)  NOT NULL COMMENT '초대 상태 (PENDING, ACCEPTED, DECLINED, CANCELLED)',
    expires_at       DATETIME(6)  NOT NULL COMMENT '만료 시각 (보낸 시각 + 24시간)',
    decided_at       DATETIME(6)  NULL     COMMENT '수락·거절·취소한 시각 (NULL: 대기 중)',
    created_at       DATETIME(6)  NOT NULL,
    updated_at       DATETIME(6)  NOT NULL,
    created_by       BIGINT       NOT NULL,
    updated_by       BIGINT       NOT NULL,
    pending_key      TINYINT AS (IF(status = 'PENDING', 1, NULL)) VIRTUAL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_party_invitation_party_id_invitee_user_id_pending_key (party_id, invitee_user_id, pending_key),
    KEY idx_party_invitation_invitee_user_id (invitee_user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
    COMMENT = '파티 초대 (하드 삭제: 끝난 초대는 상태로 남김)';

-- 2. 알림 종류 COMMENT에 PARTY_INVITED (spec.md FR-029). 타입은 그대로 옮겨 적는다
ALTER TABLE tb_notification
    MODIFY COLUMN type VARCHAR(30) NOT NULL COMMENT '알림 종류 (SYSTEM, INQUIRY_ANSWERED, PARTY_APPLIED, PARTY_APPROVED, PARTY_REJECTED, PARTY_HOST_CHANGED, PARTY_KICKED, PARTY_DISSOLVED, PARTY_INVITED)';
