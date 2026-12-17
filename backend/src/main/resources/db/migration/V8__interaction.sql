-- ============================================================
-- V8：互动能力（评论 / 点赞 / 内容标签）
-- 目标：时间轴事件与博物馆藏品支持评论、点赞；两表增加 tags 标签列。
-- 表名使用 content_comment / content_like，避免与 MySQL 关键字 COMMENT 混淆。
-- ============================================================

-- 1) 评论表
CREATE TABLE content_comment (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '评论ID（应用层 19 位雪花 ID）',
    family_id   BIGINT       NOT NULL COMMENT '家族ID（冗余，便于按家族清理与校验）',
    target_type VARCHAR(32)  NOT NULL COMMENT '目标类型：timeline_event / museum_item',
    target_id   BIGINT       NOT NULL COMMENT '目标ID',
    user_id     BIGINT       NOT NULL COMMENT '评论人用户ID',
    content     VARCHAR(500) NOT NULL COMMENT '评论内容',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_target (target_type, target_id),
    KEY idx_family (family_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '内容评论表（时间轴/博物馆）';

-- 2) 点赞表（一人对同一目标仅一条，重复点赞 = 取消）
CREATE TABLE content_like (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '点赞ID（应用层 19 位雪花 ID）',
    family_id   BIGINT      NOT NULL COMMENT '家族ID',
    target_type VARCHAR(32) NOT NULL COMMENT '目标类型：timeline_event / museum_item',
    target_id   BIGINT      NOT NULL COMMENT '目标ID',
    user_id     BIGINT      NOT NULL COMMENT '点赞人用户ID',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_target_user (target_type, target_id, user_id),
    KEY idx_family (family_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '内容点赞表（时间轴/博物馆）';

-- 3) 内容标签（逗号分隔，如「迁徙,抗战」）
ALTER TABLE timeline_event
    ADD COLUMN tags VARCHAR(200) NULL COMMENT '标签（逗号分隔）' AFTER category;

ALTER TABLE museum_item
    ADD COLUMN tags VARCHAR(200) NULL COMMENT '标签（逗号分隔）' AFTER sort_year;
