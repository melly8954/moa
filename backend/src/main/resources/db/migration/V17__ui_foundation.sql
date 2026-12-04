-- moa: 사용자 셸 고정 메뉴 "알림". 스펙 specs/020-ui-foundation (FR-006, research R7, data-model.md 1)
-- 모집(30)과 내 파티(40) 사이. 회원만 본다. 메뉴는 관리자가 화면에서 고치는 데이터라 없을 때만 넣고 기존 행은 고치지 않는다 (docs/db.md "마이그레이션")
INSERT INTO tb_menu (parent_id, name, screen_key, icon, sort_order, enabled, audience, visibility,
                     created_at, updated_at, created_by, updated_by)
SELECT NULL, '알림', 'NOTIFICATIONS', 'bell', 35, TRUE, 'USER', 'MEMBER', NOW(6), NOW(6), 1, 1
WHERE NOT EXISTS (SELECT 1 FROM tb_menu t WHERE t.screen_key = 'NOTIFICATIONS' AND t.deleted_at IS NULL);
