-- ============================================================
-- MSDS 扩展 · 危化品标签打印模块（表结构 / 模板 / 短语库 / 菜单）
-- ------------------------------------------------------------
-- 用法（幂等，可重复执行）：
--   docker exec -i msdsmysql mysql -uroot -p<pwd> msds_dev < <本文件>
--
-- 注意：
--   1. 本文件**不写死 USE 库名**，由执行命令指定目标库；
--      若要改写到其它库，先确认表名前缀。
--   2. 文件头尾包裹 SET FOREIGN_KEY_CHECKS，
--      因为 msds_main 上有指向本模块子表的外键，删除/重建顺序不受控。
--   3. 短语库内容取自 GB 15258-2009《化学品安全标签编写规定》
--      附录A（A01–A246 危险性概述常用短语）与附录B（B01–B95 安全措施常用短语）。
--   4. 新增菜单用独立补丁承载，不写进 msds_complete_database.sql
--      （全量重建脚本会 DROP sys_menu 并按旧 id 体系重插）。
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 表结构 ----------

-- 标签法规要素（权威值：规则推导 + 人工确认后落库）
CREATE TABLE IF NOT EXISTS `msds_label_element` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `msds_id` bigint NOT NULL COMMENT '关联MSDS主表ID',
  `signal_word` varchar(20) DEFAULT NULL COMMENT '警示词(danger:危险,warning:警告,none:无)',
  `pictogram_codes` varchar(100) DEFAULT NULL COMMENT '象形图代码,逗号分隔(GHS02,GHS05)',
  `hazard_statements` text COMMENT '危险性说明(H语句)',
  `precautionary_statements` text COMMENT '防范措施(P语句,四段以换行分隔)',
  `fire_fighting_note` varchar(500) DEFAULT NULL COMMENT '灭火剂说明',
  `element_source` varchar(20) DEFAULT NULL COMMENT '来源(AUTO_RULE/MANUAL/IMPORT)',
  `rule_version` varchar(20) DEFAULT NULL COMMENT '规则引擎版本',
  `confidence` varchar(10) DEFAULT NULL COMMENT '置信度(high/mid/low)',
  `confirmed` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否人工确认(1:已确认,规则不再覆盖)',
  `confirmed_by` varchar(64) DEFAULT NULL COMMENT '确认人',
  `confirmed_time` datetime DEFAULT NULL COMMENT '确认时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_msds_id`(`msds_id`) USING BTREE,
  INDEX `idx_confirmed`(`confirmed`) USING BTREE,
  CONSTRAINT `fk_label_element_msds` FOREIGN KEY (`msds_id`) REFERENCES `msds_main` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='MSDS标签法规要素表' ROW_FORMAT=Dynamic;

-- 标签模板
CREATE TABLE IF NOT EXISTS `msds_label_template` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `template_code` varchar(50) NOT NULL COMMENT '模板编码',
  `template_name` varchar(100) NOT NULL COMMENT '模板名称',
  `standard_ref` varchar(100) DEFAULT NULL COMMENT '法规依据',
  `label_width_mm` decimal(6,2) NOT NULL DEFAULT 100.00 COMMENT '标签宽(mm)',
  `label_height_mm` decimal(6,2) NOT NULL DEFAULT 100.00 COMMENT '标签高(mm)',
  `simplified` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否简化标签(GB15258-2009 4.3,容积<=100mL)',
  `layout_json` text COMMENT '版式配置JSON',
  `is_system` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否系统预置',
  `is_active` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否有效',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_template_code`(`template_code`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标签模板表' ROW_FORMAT=Dynamic;

-- GB15258 附录A/B 标准短语库
CREATE TABLE IF NOT EXISTS `msds_label_phrase` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `phrase_type` char(1) NOT NULL COMMENT 'A:危险性概述短语 B:安全措施短语',
  `phrase_code` varchar(10) NOT NULL COMMENT '短语编号(A01/B01)',
  `content` varchar(500) NOT NULL COMMENT '短语内容',
  `scene_tags` varchar(255) DEFAULT NULL COMMENT '场景标签,逗号分隔(FLAMMABLE/CORROSIVE/TOXIC/AQUATIC/PREVENTION/STORAGE/RESPONSE)',
  `standard_ref` varchar(100) DEFAULT NULL COMMENT '来源(GB15258-2009 附录A/B)',
  `is_active` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否有效',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_phrase`(`phrase_type`,`phrase_code`) USING BTREE,
  INDEX `idx_type`(`phrase_type`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='GB15258标签标准短语库' ROW_FORMAT=Dynamic;

-- 用户标签方案（只存可编辑区内容）
CREATE TABLE IF NOT EXISTS `msds_label_design` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` bigint NOT NULL COMMENT '所属用户ID',
  `design_name` varchar(100) NOT NULL COMMENT '方案名称',
  `msds_id` bigint NOT NULL COMMENT '关联MSDS主表ID',
  `template_id` bigint NOT NULL COMMENT '关联模板ID',
  `editable_json` text COMMENT '可编辑区内容JSON(批号/生产日期/班次/容器编号/附加说明)',
  `is_default` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否默认方案',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user`(`user_id`) USING BTREE,
  INDEX `idx_msds`(`msds_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户标签方案表' ROW_FORMAT=Dynamic;

-- 打印记录（审计留痕 + 用量统计）
CREATE TABLE IF NOT EXISTS `msds_label_print_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `msds_id` bigint NOT NULL COMMENT '关联MSDS主表ID',
  `template_id` bigint DEFAULT NULL COMMENT '关联模板ID',
  `batch_no` varchar(50) DEFAULT NULL COMMENT '批量批次号',
  `print_count` int NOT NULL DEFAULT 1 COMMENT '打印张数',
  `label_size` varchar(50) DEFAULT NULL COMMENT '标签尺寸(宽x高mm)',
  `element_snapshot` text COMMENT '打印时刻的法规要素快照JSON',
  `warn_confirmed` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否带合规警示强行打印',
  `user_id` bigint DEFAULT NULL COMMENT '操作用户ID',
  `operator` varchar(64) DEFAULT NULL COMMENT '操作人',
  `client` varchar(100) DEFAULT NULL COMMENT '客户端',
  `print_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '打印时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_msds`(`msds_id`) USING BTREE,
  INDEX `idx_print_time`(`print_time`) USING BTREE,
  INDEX `idx_user`(`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标签打印记录表' ROW_FORMAT=Dynamic;


-- 幂等补列：早期版本的 msds_label_element 缺少 create_by / update_by
SET @c1 := (SELECT COUNT(*) FROM information_schema.columns
            WHERE table_schema = DATABASE() AND table_name = 'msds_label_element' AND column_name = 'create_by');
SET @s1 := IF(@c1 = 0, 'ALTER TABLE `msds_label_element` ADD COLUMN `create_by` varchar(64) DEFAULT '''' COMMENT ''创建者'' AFTER `confirmed_time`', 'DO 0');
PREPARE stmt1 FROM @s1; EXECUTE stmt1; DEALLOCATE PREPARE stmt1;

SET @c2 := (SELECT COUNT(*) FROM information_schema.columns
            WHERE table_schema = DATABASE() AND table_name = 'msds_label_element' AND column_name = 'update_by');
SET @s2 := IF(@c2 = 0, 'ALTER TABLE `msds_label_element` ADD COLUMN `update_by` varchar(64) DEFAULT '''' COMMENT ''更新者'' AFTER `create_time`', 'DO 0');
PREPARE stmt2 FROM @s2; EXECUTE stmt2; DEALLOCATE PREPARE stmt2;

-- ---------- 系统预置模板 ----------
INSERT INTO `msds_label_template` (`template_code`, `template_name`, `standard_ref`, `label_width_mm`, `label_height_mm`, `simplified`, `layout_json`, `is_system`, `is_active`, `create_by`, `create_time`, `remark`)
VALUES
('GB15258_STD_100', 'GB15258 标准式样 · 小标签 100×100mm', 'GB 15258-2009', 100.00, 100.00, 0, NULL, 1, 1, 'admin', NOW(), '瓶/桶/试剂瓶通用'),
('GB15258_STD_150', 'GB15258 标准式样 · 中标签 150×150mm', 'GB 15258-2009', 150.00, 150.00, 0, NULL, 1, 1, 'admin', NOW(), '中型容器'),
('GB15258_STD_200', 'GB15258 标准式样 · 大标签 200×200mm', 'GB 15258-2009', 200.00, 200.00, 0, NULL, 1, 1, 'admin', NOW(), '大桶/集装箱'),
('GB15258_A4', 'GB15258 附录A 样例 · A4 横', 'GB 15258-2009 附录A', 297.00, 210.00, 0, NULL, 1, 1, 'admin', NOW(), '单页归档/张贴样例'),
('GB15258_SIMPLE_100', 'GB15258 简化标签 · 100×100mm', 'GB 15258-2009 4.3', 100.00, 100.00, 1, NULL, 1, 1, 'admin', NOW(), '容积<=100mL 小包装')
ON DUPLICATE KEY UPDATE `template_name` = VALUES(`template_name`), `standard_ref` = VALUES(`standard_ref`), `label_width_mm` = VALUES(`label_width_mm`), `label_height_mm` = VALUES(`label_height_mm`), `simplified` = VALUES(`simplified`), `remark` = VALUES(`remark`);

-- ---------- 标准短语库 ----------
INSERT INTO `msds_label_phrase` (`phrase_type`, `phrase_code`, `content`, `scene_tags`, `standard_ref`, `is_active`)
VALUES
('A', 'A01', '遇热、明火、震动易爆炸', 'EXPLOSIVE', 'GB15258-2009 附录A', 1),
('A', 'A02', '易爆、高毒、强刺激性', 'EXPLOSIVE,TOXIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A03', '易爆、高毒、对环境有害', 'EXPLOSIVE,TOXIC,AQUATIC', 'GB15258-2009 附录A', 1),
('A', 'A04', '易爆、有毒、刺激皮肤', 'EXPLOSIVE,TOXIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A05', '易爆、有毒有害', 'EXPLOSIVE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A10', '易燃易爆、有毒有害', 'FLAMMABLE,EXPLOSIVE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A11', '易燃易爆、强刺激性', 'FLAMMABLE,EXPLOSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A12', '易燃易爆、具刺激性', 'FLAMMABLE,EXPLOSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A13', '易燃易爆、具腐蚀性', 'FLAMMABLE,EXPLOSIVE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A14', '易燃易爆、强腐蚀性', 'FLAMMABLE,EXPLOSIVE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A15', '易燃易爆、对人体有害', 'FLAMMABLE,EXPLOSIVE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A16', '易燃易爆、具刺激和麻醉作用', 'FLAMMABLE,EXPLOSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A17', '易燃易爆、具刺激和致敏作用', 'FLAMMABLE,EXPLOSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A18', '易燃易爆、有毒、具刺激性', 'FLAMMABLE,EXPLOSIVE,TOXIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A30', '极易燃、有毒有害', 'FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A31', '极易燃、强刺激性', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A32', '极易燃、具刺激性', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A33', '极易燃、强腐蚀性', 'FLAMMABLE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A34', '极易燃、对人体有害', 'FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A35', '极易燃、具腐蚀性', 'FLAMMABLE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A36', '极易燃、具刺激和麻醉作用', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A37', '极易燃、具刺激和致敏作用', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A38', '极易燃、有毒、具腐蚀性', 'FLAMMABLE,TOXIC,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A39', '极易燃、具刺激和麻醉作用', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A50', '高度易燃、有毒有害', 'FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A51', '高度易燃、强刺激性', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A52', '高度易燃、具刺激性', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A53', '高度易燃、具腐蚀性', 'FLAMMABLE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A54', '高度易燃、对人体有害', 'FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A55', '高度易燃、具腐蚀和刺激性', 'FLAMMABLE,CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A56', '高度易燃、高毒、具刺激性', 'FLAMMABLE,TOXIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A57', '高度易燃、高毒、具腐蚀性', 'FLAMMABLE,TOXIC,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A58', '高度易燃、高毒、具刺激性', 'FLAMMABLE,TOXIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A59', '高度易燃、高毒、具腐蚀性', 'FLAMMABLE,TOXIC,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A60', '高度易燃、具刺激和麻醉作用', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A61', '高度易燃、具刺激和致敏作用', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A70', '易燃、有毒有害', 'FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A71', '易燃、强刺激性', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A72', '易燃、具刺激性', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A73', '易燃、具腐蚀性', 'FLAMMABLE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A74', '易燃、对人体有害', 'FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A75', '易燃、高毒、具刺激性', 'FLAMMABLE,TOXIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A76', '易燃、高毒、具腐蚀性', 'FLAMMABLE,TOXIC,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A77', '易燃、高毒、具刺激性', 'FLAMMABLE,TOXIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A78', '易燃、高毒、具腐蚀性', 'FLAMMABLE,TOXIC,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A79', '易燃、具刺激和麻醉作用', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A80', '易燃、具刺激和致敏作用', 'FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A81', '易燃、具自燃性、有毒', 'FLAMMABLE,PYROPHORIC,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A82', '易燃、具自燃性和刺激性', 'FLAMMABLE,PYROPHORIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A83', '可燃、低毒', 'FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A90', '自燃、具刺激性', 'PYROPHORIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A91', '自燃、高毒、具刺激性', 'PYROPHORIC,TOXIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A92', '自燃、有毒、具刺激性', 'PYROPHORIC,TOXIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A93', '自燃、遇湿易燃、高毒', 'PYROPHORIC,WATER_REACTIVE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A94', '自燃、遇湿易燃、有毒', 'PYROPHORIC,WATER_REACTIVE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A95', '自燃、遇湿易燃、强腐蚀性', 'PYROPHORIC,WATER_REACTIVE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A96', '自燃、遇湿易燃、具刺激性', 'PYROPHORIC,WATER_REACTIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A97', '自燃、高毒、对环境有害', 'PYROPHORIC,TOXIC,AQUATIC', 'GB15258-2009 附录A', 1),
('A', 'A101', '遇湿易燃、强腐蚀和刺激性', 'WATER_REACTIVE,CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A102', '遇湿易燃、具腐蚀和刺激性', 'WATER_REACTIVE,CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A103', '遇湿易燃、自燃、有毒', 'WATER_REACTIVE,PYROPHORIC,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A104', '遇湿易燃、自燃、强腐蚀性', 'WATER_REACTIVE,PYROPHORIC,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A105', '遇湿易燃、具刺激性', 'WATER_REACTIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A106', '遇湿易燃、具腐蚀性', 'WATER_REACTIVE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A107', '遇湿分解放出毒性自燃气体', 'WATER_REACTIVE,PYROPHORIC,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A110', '强氧化性、易燃、有毒', 'OXIDIZER,FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A111', '强氧化性、易燃、具腐蚀性', 'OXIDIZER,FLAMMABLE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A112', '强氧化性、有毒、具刺激性', 'OXIDIZER,TOXIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A113', '强氧化性、有毒、具腐蚀性', 'OXIDIZER,TOXIC,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A114', '强氧化性、强腐蚀和刺激性', 'OXIDIZER,CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A115', '强氧化性、强腐蚀性、有毒', 'OXIDIZER,CORROSIVE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A116', '强氧化性、强腐蚀性、具刺激性', 'OXIDIZER,CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A117', '强氧化性、具刺激性', 'OXIDIZER,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A118', '强氧化性、易燃易爆', 'OXIDIZER,FLAMMABLE,EXPLOSIVE', 'GB15258-2009 附录A', 1),
('A', 'A119', '强氧化性、易燃易爆、有毒', 'OXIDIZER,FLAMMABLE,EXPLOSIVE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A120', '强氧化性、易燃易爆、具腐蚀性', 'OXIDIZER,FLAMMABLE,EXPLOSIVE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A121', '强氧化性、易燃易爆、具刺激性', 'OXIDIZER,FLAMMABLE,EXPLOSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A130', '具氧化性、易燃、有毒', 'OXIDIZER,FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A131', '具氧化性和腐蚀性、易燃', 'OXIDIZER,CORROSIVE,FLAMMABLE', 'GB15258-2009 附录A', 1),
('A', 'A132', '具氧化性、有毒', 'OXIDIZER,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A133', '具氧化性、有毒、具腐蚀性', 'OXIDIZER,TOXIC,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A134', '具氧化性、有毒、具刺激性', 'OXIDIZER,TOXIC,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A135', '具氧化性、有毒、强腐蚀性', 'OXIDIZER,TOXIC,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A136', '具氧化性、腐蚀和刺激性', 'OXIDIZER,CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A137', '具氧化性和刺激性', 'OXIDIZER,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A138', '具氧化性、易燃易爆', 'OXIDIZER,FLAMMABLE,EXPLOSIVE', 'GB15258-2009 附录A', 1),
('A', 'A139', '具氧化性、易燃易爆、有毒', 'OXIDIZER,FLAMMABLE,EXPLOSIVE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A140', '具氧化性、易燃易爆、具腐蚀性', 'OXIDIZER,FLAMMABLE,EXPLOSIVE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A150', '强氧化性、容器受热有爆炸危险', 'OXIDIZER,EXPLOSIVE', 'GB15258-2009 附录A', 1),
('A', 'A152', '具氧化性、容器受热有爆炸危险', 'OXIDIZER,EXPLOSIVE', 'GB15258-2009 附录A', 1),
('A', 'A153', '具窒息性、容器受热有爆炸危险', 'GAS,EXPLOSIVE', 'GB15258-2009 附录A', 1),
('A', 'A154', '低毒、具窒息性', 'GAS,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A155', '强刺激性和腐蚀性', 'CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A156', '具窒息性、对环境有害', 'GAS,AQUATIC', 'GB15258-2009 附录A', 1),
('A', 'A170', '剧毒、易燃、强腐蚀性', 'TOXIC_HIGH,FLAMMABLE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A171', '剧毒、易燃、具刺激性', 'TOXIC_HIGH,FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A172', '剧毒、易燃、对环境有害', 'TOXIC_HIGH,FLAMMABLE,AQUATIC', 'GB15258-2009 附录A', 1),
('A', 'A173', '剧毒、可燃、具腐蚀和刺激性', 'TOXIC_HIGH,FLAMMABLE,CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A174', '剧毒、强腐蚀性', 'TOXIC_HIGH,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A175', '剧毒、具腐蚀刺激性', 'TOXIC_HIGH,CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A176', '剧毒、强氧化性', 'TOXIC_HIGH,OXIDIZER', 'GB15258-2009 附录A', 1),
('A', 'A177', '剧毒、具氧化性、强刺激性', 'TOXIC_HIGH,OXIDIZER,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A178', '剧毒、对环境有害', 'TOXIC_HIGH,AQUATIC', 'GB15258-2009 附录A', 1),
('A', 'A181', '高毒、易燃、强腐蚀性', 'TOXIC,FLAMMABLE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A182', '高毒、易燃、具刺激性', 'TOXIC,FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A183', '高毒、易燃、对环境有害', 'TOXIC,FLAMMABLE,AQUATIC', 'GB15258-2009 附录A', 1),
('A', 'A184', '高毒、可燃、具腐蚀性', 'TOXIC,FLAMMABLE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A185', '高毒、强腐蚀性', 'TOXIC,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A186', '高毒、具腐蚀性和刺激性', 'TOXIC,CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A187', '高毒、强氧化性、强刺激性', 'TOXIC,OXIDIZER,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A188', '高毒、具氧化性、强刺激性', 'TOXIC,OXIDIZER,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A189', '高毒、极易挥发、助燃', 'TOXIC,FLAMMABLE', 'GB15258-2009 附录A', 1),
('A', 'A190', '高毒、对环境有害', 'TOXIC,AQUATIC', 'GB15258-2009 附录A', 1),
('A', 'A195', '有毒、易燃、强腐蚀性', 'TOXIC,FLAMMABLE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A196', '有毒、易燃、具刺激性', 'TOXIC,FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A197', '有毒、易燃', 'TOXIC,FLAMMABLE', 'GB15258-2009 附录A', 1),
('A', 'A198', '有毒、可燃', 'TOXIC,FLAMMABLE', 'GB15258-2009 附录A', 1),
('A', 'A199', '有毒、易燃、对环境有害', 'TOXIC,FLAMMABLE,AQUATIC', 'GB15258-2009 附录A', 1),
('A', 'A200', '有毒、可燃、具腐蚀性', 'TOXIC,FLAMMABLE,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A201', '有毒、可燃、具刺激性', 'TOXIC,FLAMMABLE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A202', '有毒、可燃、具腐蚀和刺激性', 'TOXIC,FLAMMABLE,CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A203', '有毒、具腐蚀性', 'TOXIC,CORROSIVE', 'GB15258-2009 附录A', 1),
('A', 'A204', '有毒、强氧化性', 'TOXIC,OXIDIZER', 'GB15258-2009 附录A', 1),
('A', 'A205', '有毒、强氧化性、强刺激性', 'TOXIC,OXIDIZER,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A206', '有毒、极易挥发、助燃', 'TOXIC,FLAMMABLE', 'GB15258-2009 附录A', 1),
('A', 'A207', '有毒、对环境有害', 'TOXIC,AQUATIC', 'GB15258-2009 附录A', 1),
('A', 'A211', '强腐蚀性、易燃高毒', 'CORROSIVE,FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A212', '强腐蚀性、可燃高毒', 'CORROSIVE,FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A213', '强腐蚀性、高毒', 'CORROSIVE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A214', '强腐蚀性、有毒有害', 'CORROSIVE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A215', '强腐蚀性、有毒易燃', 'CORROSIVE,TOXIC,FLAMMABLE', 'GB15258-2009 附录A', 1),
('A', 'A216', '强腐蚀性、有毒可燃', 'CORROSIVE,TOXIC,FLAMMABLE', 'GB15258-2009 附录A', 1),
('A', 'A217', '强腐蚀性、有毒、遇湿反应', 'CORROSIVE,TOXIC,WATER_REACTIVE', 'GB15258-2009 附录A', 1),
('A', 'A218', '强腐蚀性、有毒、强氧化性', 'CORROSIVE,TOXIC,OXIDIZER', 'GB15258-2009 附录A', 1),
('A', 'A219', '强腐蚀性、有毒、具氧化性', 'CORROSIVE,TOXIC,OXIDIZER', 'GB15258-2009 附录A', 1),
('A', 'A220', '强腐蚀性、高毒、具氧化性', 'CORROSIVE,TOXIC,OXIDIZER', 'GB15258-2009 附录A', 1),
('A', 'A221', '强腐蚀性、强氧化性', 'CORROSIVE,OXIDIZER', 'GB15258-2009 附录A', 1),
('A', 'A222', '强腐蚀性、强氧化性、具刺激性', 'CORROSIVE,OXIDIZER,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A223', '强腐蚀性、易燃', 'CORROSIVE,FLAMMABLE', 'GB15258-2009 附录A', 1),
('A', 'A224', '强腐蚀性、可燃', 'CORROSIVE,FLAMMABLE', 'GB15258-2009 附录A', 1),
('A', 'A225', '强腐蚀性和刺激性', 'CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A226', '强腐蚀性、对环境有害', 'CORROSIVE,AQUATIC', 'GB15258-2009 附录A', 1),
('A', 'A231', '具腐蚀性、易燃有毒', 'CORROSIVE,FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A232', '具腐蚀性、高毒', 'CORROSIVE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A233', '具腐蚀性、有毒有害', 'CORROSIVE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A234', '具腐蚀性、有毒易燃', 'CORROSIVE,TOXIC,FLAMMABLE', 'GB15258-2009 附录A', 1),
('A', 'A235', '具腐蚀性、有毒可燃', 'CORROSIVE,TOXIC,FLAMMABLE', 'GB15258-2009 附录A', 1),
('A', 'A236', '具腐蚀性、有毒、遇湿反应', 'CORROSIVE,TOXIC,WATER_REACTIVE', 'GB15258-2009 附录A', 1),
('A', 'A237', '具腐蚀性、有毒、强氧化性', 'CORROSIVE,TOXIC,OXIDIZER', 'GB15258-2009 附录A', 1),
('A', 'A238', '具腐蚀性、有毒、具氧化性', 'CORROSIVE,TOXIC,OXIDIZER', 'GB15258-2009 附录A', 1),
('A', 'A239', '具腐蚀性、高毒、具氧化性', 'CORROSIVE,TOXIC,OXIDIZER', 'GB15258-2009 附录A', 1),
('A', 'A240', '具腐蚀性、剧毒、具氧化性', 'CORROSIVE,TOXIC_HIGH,OXIDIZER', 'GB15258-2009 附录A', 1),
('A', 'A241', '具腐蚀性、强氧化性', 'CORROSIVE,OXIDIZER', 'GB15258-2009 附录A', 1),
('A', 'A242', '具腐蚀性、强氧化性、易燃低毒', 'CORROSIVE,OXIDIZER,FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A243', '具腐蚀性、可燃低毒', 'CORROSIVE,FLAMMABLE,TOXIC', 'GB15258-2009 附录A', 1),
('A', 'A244', '具腐蚀性和刺激性', 'CORROSIVE,IRRITANT', 'GB15258-2009 附录A', 1),
('A', 'A245', '具腐蚀性、对环境有害', 'CORROSIVE,AQUATIC', 'GB15258-2009 附录A', 1),
('A', 'A246', '具腐蚀性、对环境有害', 'CORROSIVE,AQUATIC', 'GB15258-2009 附录A', 1),
('B', 'B01', '远离热源、火种，避免撞击、摩擦', 'PREVENTION', 'GB15258-2009 附录B', 1),
('B', 'B02', '远离热源、火种，严禁撞击、摩擦', 'PREVENTION', 'GB15258-2009 附录B', 1),
('B', 'B03', '远离火种、热源，防止阳光直射', 'PREVENTION,STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B04', '远离热源、火种，贮于阴凉通风处', 'PREVENTION,STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B05', '避免接触火种、热源、氧化剂', 'PREVENTION', 'GB15258-2009 附录B', 1),
('B', 'B06', '避免接触火种、高热，防止阳光直射', 'PREVENTION', 'GB15258-2009 附录B', 1),
('B', 'B07', '贮于低温通风处，远离火种、热源', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B08', '贮于低温干燥处，远离火种、热源', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B09', '贮于阴凉、通风、干燥处', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B10', '贮于通风干燥处，切忌受潮', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B20', '密闭包装，并贮于干燥通风处', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B21', '密闭包装，并贮于阴凉通风处', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B22', '容器密封，避免震动、撞击', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B23', '密封包装，不易大量贮存或久贮', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B24', '密闭包装，切勿受潮，防止破损', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B25', '密闭包装，避光保存，切勿受潮', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B26', '密闭包装，不可与空气接触', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B27', '避光保存，切勿受潮，防止破损', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B31', '注意增加湿润剂', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B32', '搬运时戴好钢瓶安全帽、防震橡皮圈', 'PREVENTION,RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B33', '在氮中操作处置，切忌受潮', 'PREVENTION', 'GB15258-2009 附录B', 1),
('B', 'B34', '禁止使用易产生火花的工具', 'PREVENTION', 'GB15258-2009 附录B', 1),
('B', 'B40', '按危险货物配装表分类划区储运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B41', '切忌与氧化剂等共储混运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B42', '应与氧气、压缩空气、氧化剂等分储', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B43', '应与氧气、卤素、氧化剂等分储分运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B44', '切忌与易(可)燃物等共储混运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B45', '应与氧化剂、酸碱类等分储分运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B46', '切忌与氧化剂、酸类等分储分运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B47', '应与氧化剂、碱类等分储分运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B48', '应与还原剂、易(可)燃物等分', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B49', '应与氧化剂、食用化学品等分储', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B50', '应与氧化剂、食用化学品分储分运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B51', '应与氧化剂、碱类等分储分运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B52', '应与氧化剂、爆炸品等分储分运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B53', '应与H发泡剂、易(可)燃物等分储', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B54', '切忌与卤素、酸类等分储分运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B55', '应与氧化剂、卤素等分储分运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B56', '应与还原剂、金属粉末等分储分运', 'STORAGE', 'GB15258-2009 附录B', 1),
('B', 'B70', '注意个体防护，严禁身体直接接触', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B71', '吸(食)入者迅速就医', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B72', '用水彻底冲洗身体接触部位', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B73', '用肥皂水和清水冲洗身体接触部位', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B74', '身体直接接触者迅速就医', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B75', '若皮肤或眼睛接触，用清水冲洗', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B76', '若被冻伤，就医治疗', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B77', '眼睛接触，用流动清水彻底冲洗', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B78', '吸入，给输氧或作人工呼吸，就医', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B79', '吸入中毒者，给吸亚硝酸异戊酯，就医', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B80', '误食，饮温水，催吐，就医', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B81', '误食，饮温水，催吐，洗胃，就医', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B82', '误食，饮水，催吐，洗胃，导泻，就医', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B83', '误食，给饮植物油，催吐，就医', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B84', '误食，漱口，饮牛奶或蛋清，就医', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B85', '误食，用5%硫代硫酸钠洗胃', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B86', '误食，用1%硫代硫酸钠洗胃', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B87', '误食，催吐，用碳酸氢钠溶液洗胃', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B88', '误食，催吐，用植物油洗胃和灌肠', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B89', '误食，立即用2%硫酸铜洗胃', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B90', '误食，用硫酸钠溶液洗胃，导泻，就医', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B91', '误食，催吐，用高锰酸钾溶液洗胃', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B92', '误食者，洗胃，饮牛奶或蛋清，就医', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B93', '误食，用水漱口，无腐蚀症状者洗胃', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B94', '误食，用碘化钾60ml灌胃', 'RESPONSE', 'GB15258-2009 附录B', 1),
('B', 'B95', '若皮肤接触，立刻涂抹2%的硝酸银', 'RESPONSE', 'GB15258-2009 附录B', 1)
ON DUPLICATE KEY UPDATE `content` = VALUES(`content`), `scene_tags` = VALUES(`scene_tags`), `standard_ref` = VALUES(`standard_ref`), `is_active` = VALUES(`is_active`);

-- ---------- 菜单 ----------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2300, '标签打印', 2000, '5', 'label', 'Msds/Label', NULL, '', 1, 0, 'C', '0', '0', 'system:msds:label', 'printer', 'admin', NOW(), '', NULL, '危化品标签预览/编辑/打印工作台')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), component = VALUES(component), perms = VALUES(perms), remark = VALUES(remark);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2301, '标签模板', 2300, '1', 'template', 'Msds/LabelTemplate', NULL, '', 1, 0, 'C', '0', '0', 'system:msds:label:template', 'table', 'admin', NOW(), '', NULL, '标签模板管理')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), component = VALUES(component), perms = VALUES(perms), remark = VALUES(remark);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2302, '法规要素补录', 2300, '2', 'element', 'Msds/LabelElement', NULL, '', 1, 0, 'C', '0', '0', 'system:msds:label:element', 'edit', 'admin', NOW(), '', NULL, 'GHS要素人工确认与批量推导')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), component = VALUES(component), perms = VALUES(perms), remark = VALUES(remark);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2303, '打印记录', 2300, '3', 'log', 'Msds/LabelLog', NULL, '', 1, 0, 'C', '0', '0', 'system:msds:label:log', 'history', 'admin', NOW(), '', NULL, '标签打印审计与用量统计')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), component = VALUES(component), perms = VALUES(perms), remark = VALUES(remark);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2304, '标签预览', 2300, '4', '#', NULL, NULL, '', 1, 0, 'F', '0', '0', 'system:msds:label:query', '#', 'admin', NOW(), '', NULL, '')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), perms = VALUES(perms);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2305, '方案保存', 2300, '5', '#', NULL, NULL, '', 1, 0, 'F', '0', '0', 'system:msds:label:add', '#', 'admin', NOW(), '', NULL, '')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), perms = VALUES(perms);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2306, '方案修改', 2300, '6', '#', NULL, NULL, '', 1, 0, 'F', '0', '0', 'system:msds:label:edit', '#', 'admin', NOW(), '', NULL, '')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), perms = VALUES(perms);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2307, '方案删除', 2300, '7', '#', NULL, NULL, '', 1, 0, 'F', '0', '0', 'system:msds:label:remove', '#', 'admin', NOW(), '', NULL, '')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), perms = VALUES(perms);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2308, '标签导出', 2300, '8', '#', NULL, NULL, '', 1, 0, 'F', '0', '0', 'system:msds:label:export', '#', 'admin', NOW(), '', NULL, '')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), perms = VALUES(perms);

-- ---------- 角色授权 ----------
-- role_id=1 超级管理员：全部菜单
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 2300), (1, 2301), (1, 2302), (1, 2303), (1, 2304), (1, 2305), (1, 2306), (1, 2307), (1, 2308);
-- role_id=2 普通角色：标签工作台 + 预览/方案读写（模板/补录/记录属运营职能，不下放）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 2300), (2, 2304), (2, 2305), (2, 2306), (2, 2307);

-- ---------- 参数配置 ----------
INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
VALUES ('标签打印每日免费额度', 'msds.label.free.quota', '0', 'Y', 'admin', NOW(), '游客/未续费用户每日免费打印张数，0 表示不提供免费打印')
ON DUPLICATE KEY UPDATE config_name = VALUES(config_name), remark = VALUES(remark);

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
VALUES ('标签打印每月上限', 'msds.label.print.limit', '-1', 'Y', 'admin', NOW(), '订阅有效用户每月可打印张数，-1 表示不限量')
ON DUPLICATE KEY UPDATE config_name = VALUES(config_name), remark = VALUES(remark);

SET FOREIGN_KEY_CHECKS = 1;
