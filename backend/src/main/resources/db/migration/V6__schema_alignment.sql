-- ============================================================
-- V6：表结构校准（Schema 对齐）
-- 背景：V1 建表脚本与实际库存在漂移，本脚本将任意环境统一升级到当前标准结构。
-- 注意：
--   1. MODIFY COLUMN 对已为目标类型的列重跑无副作用；
--      ADD INDEX 若索引已存在会报 Duplicate key name（Flyway 每库只执行一次，无影响）。
--   2. birth_date_desc / death_date_desc 由 VARCHAR 改 DATETIME 前，
--      若历史环境存在非日期格式文本，需先清洗，否则 MODIFY 失败。前置检查：
--      SELECT id, name, birth_date_desc FROM person
--       WHERE birth_date_desc IS NOT NULL
--         AND birth_date_desc NOT REGEXP '^[0-9]{4}-[0-9]{2}-[0-9]{2}';
-- ============================================================

-- 1) person：出生/去世时间列由文本改为 datetime（历史列名 desc 后缀保留，避免牵连代码映射）
ALTER TABLE person
    MODIFY COLUMN birth_date_desc DATETIME NULL COMMENT '出生时间（历史列名带 desc 后缀，现为 datetime 类型）',
    MODIFY COLUMN death_date_desc DATETIME NULL COMMENT '去世时间（历史列名带 desc 后缀，现为 datetime 类型）';

-- 2) person：photo_url 扩容至 500（现存存储键，展示时后端转签名 URL）
ALTER TABLE person
    MODIFY COLUMN photo_url VARCHAR(500) NULL COMMENT '人像照片存储键（历史列名带 url，现存存储 key，展示时转签名 URL）';

-- 3) family：cover_url 标注弃用（展示走 cover_key，仅注释变更）
ALTER TABLE family
    MODIFY COLUMN cover_url VARCHAR(255) NULL COMMENT '封面图（已弃用，展示走 cover_key）';

-- 4) person：按姓名搜索复合索引（通讯录/找人高频查询）
ALTER TABLE person
    ADD INDEX idx_family_name (family_id, name);

-- 5) museum_item：家族+类型+年代复合索引（博物馆浏览页筛选）
ALTER TABLE museum_item
    ADD INDEX idx_family_type_year (family_id, type, sort_year);
