-- ============================================================
-- MSDS 扩展 · 化学标识字段补全（分子式 / 分子量 / UN号 / 危险货物编号）
-- ------------------------------------------------------------
-- 背景：
--   msds_main 主表从来没有存过化学标识字段，Java 实体 MsdsMain 上的
--   molecularFormula / molecularWeight / unNumber / dangerousGoodsNumber
--   是无源字段——前端搜索详情页读取后永远拿到 null，页面显示 N/A。
--   真实数据在子表里：
--     分子式/分子量  ← msds_physical_chemical（2918/3138 有值）
--                     兜底 msds_component（成分CAS与主表CAS一致时最准）
--     UN号          ← msds_transportation.un_number（3071 行有值）
--     危险货物编号  ← msds_transportation.dangerous_goods_number（3022 行有值）
--
-- 用法（幂等，可重复执行）：
--   docker exec -i msdsmysql mysql -uroot -p<pwd> msds_dev < <本文件>
--
-- 注意：
--   1. 本文件不写死 USE 库名，由执行命令指定目标库。
--   2. 只做加列 + 回填，不 DROP 任何表、不动 sys_* 数据。
--   3. 回填全部带空值条件，重复执行不会覆盖已有人工维护的值。
--   4. 多表 UPDATE 一律用派生表（子查询只在子表上取数），
--      避免 MySQL 1093（不能在子查询里引用被更新的目标表）。
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 1. 主表加列（MySQL 无 ADD COLUMN IF NOT EXISTS，用 information_schema 判重） ----------

SET @ddl := (
  SELECT IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'msds_main'
        AND COLUMN_NAME = 'molecular_formula') > 0,
    'DO 0',
    'ALTER TABLE `msds_main` ADD COLUMN `molecular_formula` varchar(100) DEFAULT NULL COMMENT ''分子式'' AFTER `product_english_name`'
  )
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl := (
  SELECT IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'msds_main'
        AND COLUMN_NAME = 'molecular_weight') > 0,
    'DO 0',
    'ALTER TABLE `msds_main` ADD COLUMN `molecular_weight` varchar(50) DEFAULT NULL COMMENT ''分子量'' AFTER `molecular_formula`'
  )
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl := (
  SELECT IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'msds_main'
        AND COLUMN_NAME = 'un_number') > 0,
    'DO 0',
    'ALTER TABLE `msds_main` ADD COLUMN `un_number` varchar(50) DEFAULT NULL COMMENT ''UN编号'' AFTER `molecular_weight`'
  )
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl := (
  SELECT IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'msds_main'
        AND COLUMN_NAME = 'dangerous_goods_number') > 0,
    'DO 0',
    'ALTER TABLE `msds_main` ADD COLUMN `dangerous_goods_number` varchar(50) DEFAULT NULL COMMENT ''危险货物编号'' AFTER `un_number`'
  )
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- 2. 回填：分子式（优先级 成分CAS一致 > 理化特性表 > 成分表任一） ----------

-- 2.1 成分表 CAS 与主表 CAS 一致（单品化学品，最准）
UPDATE `msds_main` m
  JOIN (
    SELECT msds_id, TRIM(cas_number) AS cas_key, MIN(id) AS cid
      FROM `msds_component`
     WHERE molecular_formula IS NOT NULL AND TRIM(molecular_formula) <> ''
       AND cas_number IS NOT NULL AND TRIM(cas_number) <> ''
     GROUP BY msds_id, TRIM(cas_number)
  ) x ON x.msds_id = m.id AND x.cas_key = TRIM(m.cas_number)
  JOIN `msds_component` c ON c.id = x.cid
 SET m.molecular_formula = c.molecular_formula
 WHERE m.molecular_formula IS NULL;

-- 2.2 理化特性表（文档声明的分子式，覆盖率最高）
UPDATE `msds_main` m
  JOIN (
    SELECT msds_id, MIN(id) AS pid
      FROM `msds_physical_chemical`
     WHERE molecular_formula IS NOT NULL AND TRIM(molecular_formula) <> ''
     GROUP BY msds_id
  ) x ON x.msds_id = m.id
  JOIN `msds_physical_chemical` p ON p.id = x.pid
 SET m.molecular_formula = p.molecular_formula
 WHERE m.molecular_formula IS NULL;

-- 2.3 成分表任一（最后兜底）
UPDATE `msds_main` m
  JOIN (
    SELECT msds_id, MIN(id) AS cid
      FROM `msds_component`
     WHERE molecular_formula IS NOT NULL AND TRIM(molecular_formula) <> ''
     GROUP BY msds_id
  ) x ON x.msds_id = m.id
  JOIN `msds_component` c ON c.id = x.cid
 SET m.molecular_formula = c.molecular_formula
 WHERE m.molecular_formula IS NULL;

-- ---------- 3. 回填：分子量（理化特性表 > 成分表） ----------

UPDATE `msds_main` m
  JOIN (
    SELECT msds_id, MIN(id) AS pid
      FROM `msds_physical_chemical`
     WHERE molecular_weight IS NOT NULL AND TRIM(molecular_weight) <> ''
     GROUP BY msds_id
  ) x ON x.msds_id = m.id
  JOIN `msds_physical_chemical` p ON p.id = x.pid
 SET m.molecular_weight = p.molecular_weight
 WHERE m.molecular_weight IS NULL;

UPDATE `msds_main` m
  JOIN (
    SELECT msds_id, MIN(id) AS cid
      FROM `msds_component`
     WHERE molecular_weight IS NOT NULL
     GROUP BY msds_id
  ) x ON x.msds_id = m.id
  JOIN `msds_component` c ON c.id = x.cid
 SET m.molecular_weight = CAST(c.molecular_weight AS CHAR)
 WHERE m.molecular_weight IS NULL;

-- ---------- 4. 回填：UN号 / 危险货物编号 ----------

UPDATE `msds_main` m
  JOIN (
    SELECT msds_id, MIN(id) AS tid
      FROM `msds_transportation`
     WHERE un_number IS NOT NULL AND TRIM(un_number) <> ''
     GROUP BY msds_id
  ) x ON x.msds_id = m.id
  JOIN `msds_transportation` t ON t.id = x.tid
 SET m.un_number = t.un_number
 WHERE m.un_number IS NULL;

UPDATE `msds_main` m
  JOIN (
    SELECT msds_id, MIN(id) AS tid
      FROM `msds_transportation`
     WHERE dangerous_goods_number IS NOT NULL AND TRIM(dangerous_goods_number) <> ''
     GROUP BY msds_id
  ) x ON x.msds_id = m.id
  JOIN `msds_transportation` t ON t.id = x.tid
 SET m.dangerous_goods_number = t.dangerous_goods_number
 WHERE m.dangerous_goods_number IS NULL;

SET FOREIGN_KEY_CHECKS = 1;
