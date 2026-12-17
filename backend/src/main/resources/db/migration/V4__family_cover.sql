-- 家族封面：封面存储键，展示时转签名 URL（Family/{familyId}/family_cover/image/...）
ALTER TABLE family ADD COLUMN cover_key VARCHAR(255) NULL COMMENT '家族封面存储键' AFTER cover_url;
