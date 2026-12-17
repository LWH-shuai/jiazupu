-- ============================================================
-- V2：婚姻重复数据清理（应用层已加防重校验，本脚本清理存量脏数据）
-- 规则：同家族内 husband+wife 视为无序对，(a,b) 与 (b,a) 语义相同，保留 id 最小的一条
-- ============================================================

-- 1) 同向重复（(a,b) 出现多次）
DELETE m1 FROM marriage m1
JOIN marriage m2
  ON m1.family_id = m2.family_id
 AND m1.husband_id = m2.husband_id
 AND m1.wife_id = m2.wife_id
 AND m1.id > m2.id;

-- 2) 反向重复（(a,b) 与 (b,a)）
DELETE m1 FROM marriage m1
JOIN marriage m2
  ON m1.family_id = m2.family_id
 AND m1.husband_id = m2.wife_id
 AND m1.wife_id = m2.husband_id
 AND m1.id > m2.id;
