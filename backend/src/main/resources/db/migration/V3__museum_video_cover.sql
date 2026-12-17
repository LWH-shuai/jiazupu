-- 博物馆视频封面：视频藏品可选上传封面图，展示时优先使用封面
ALTER TABLE museum_item ADD COLUMN cover_key VARCHAR(255) NULL COMMENT '视频封面存储键（仅视频藏品可选）' AFTER ext;
