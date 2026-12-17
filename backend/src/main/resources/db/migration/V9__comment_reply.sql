-- ============================================================
-- V9：评论楼中楼（B 站模式：回复统一挂根评论）
-- 注意：Flyway 已禁用（dev 手工 SQL 模式），本脚本需手工执行；
-- 若以后重新启用 Flyway，此脚本会按版本号自动补执行。
-- ============================================================

ALTER TABLE content_comment
    ADD COLUMN parent_id BIGINT NULL COMMENT '父评论ID（根评论为 NULL）' AFTER user_id,
    ADD COLUMN root_id BIGINT NULL COMMENT '根评论ID（根评论为 NULL，回复的回复统一挂根评论）' AFTER parent_id,
    ADD INDEX idx_root (root_id);
