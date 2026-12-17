-- ============================================================
-- V7：通知增加家族维度
-- 背景：用户可加入多个家族，通知无 family_id 时混杂且无法按家族过滤。
-- family_id 可空：系统级通知（如账号相关）无归属家族。
-- ============================================================

ALTER TABLE notification
    ADD COLUMN family_id BIGINT NULL COMMENT '关联家族ID（系统级通知为 NULL）' AFTER user_id,
    ADD INDEX idx_user_family (user_id, family_id);
