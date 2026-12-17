-- 博物馆音频藏品转写文字（AI 口述史转写）
ALTER TABLE museum_item
    ADD COLUMN transcript TEXT NULL COMMENT '音频转写文字（AI）' AFTER cover_key;
