-- moa: 관리자 삭제 사유. 스펙 specs/018-member-withdrawal (US5, FR-023, research.md R14, data-model.md)
-- 020 V17(UI 기초) 다음이다. 관리자가 사용자 관리에서 지울 때 채우고, 관리자가 복구하거나 파기할 때 비운다(docs/privacy.md)
ALTER TABLE tb_user
    ADD COLUMN deleted_reason VARCHAR(200) NULL
        COMMENT '관리자 삭제 사유 (NULL: 관리자가 지우지 않음). 복구·파기 때 지움' AFTER deleted_by;
