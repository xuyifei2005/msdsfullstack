-- ============================================================
-- MSDS 扩展 · 配伍禁忌与储存建议模块（表结构 / 配存规则 / 菜单 / 参数）
-- ------------------------------------------------------------
-- 用法（幂等，可重复执行）：
--   docker exec -i msdsmysql mysql -uroot -p<pwd> msds_dev < <本文件>
--
-- 注意：
--   1. 本文件**不写死 USE 库名**，由执行命令指定目标库。
--   2. 全部 CREATE TABLE IF NOT EXISTS / INSERT ... ON DUPLICATE KEY UPDATE /
--      INSERT ... SELECT WHERE NOT EXISTS，可重复执行不报错、不重复插。
--   3. 配存规则初始数据依据 GB 15603-2022 附录A + 现行高校实验室通行规则，
--      每条带 source/basis_text 可追溯；规则可在后台维护。
--   4. 新增菜单用独立补丁承载，不写进 msds_complete_database.sql。
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 1. 分析单主表 ----------
CREATE TABLE IF NOT EXISTS `msds_compat_analysis` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `analysis_no` varchar(64) NOT NULL COMMENT '分析单号',
  `user_id` bigint DEFAULT NULL COMMENT '提交用户ID(匿名NULL)',
  `user_name` varchar(64) DEFAULT '' COMMENT '提交用户名',
  `source_type` varchar(20) DEFAULT 'MANUAL' COMMENT '来源(UPLOAD/PASTE/PICK/MANUAL)',
  `item_count` int NOT NULL DEFAULT 0 COMMENT '清单条目数',
  `matched_count` int NOT NULL DEFAULT 0 COMMENT '匹配成功数',
  `taboo_count` int NOT NULL DEFAULT 0 COMMENT '禁忌对数',
  `rule_version` varchar(30) DEFAULT NULL COMMENT '规则引擎版本',
  `layout_json` text COMMENT '推荐分区布局JSON',
  `result_json` text COMMENT '分析结果快照JSON',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_analysis_no`(`analysis_no`) USING BTREE,
  INDEX `idx_user`(`user_id`) USING BTREE,
  INDEX `idx_create_time`(`create_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='配伍禁忌分析单主表' ROW_FORMAT=Dynamic;

-- ---------- 2. 清单项表 ----------
CREATE TABLE IF NOT EXISTS `msds_compat_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `analysis_id` bigint NOT NULL COMMENT '分析单ID',
  `line_no` int NOT NULL DEFAULT 0 COMMENT '清单行号',
  `input_name` varchar(255) NOT NULL COMMENT '用户输入品名',
  `input_cas` varchar(64) DEFAULT NULL COMMENT '用户输入CAS',
  `quantity` varchar(64) DEFAULT NULL COMMENT '数量/规格(原文)',
  `msds_id` bigint DEFAULT NULL COMMENT '匹配到的MSDS主表ID',
  `matched` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否匹配(0否1是)',
  `match_type` varchar(20) DEFAULT NULL COMMENT '匹配方式(CAS/NAME/ALIAS/FUZZY)',
  `hazard_category` varchar(255) DEFAULT NULL COMMENT '规范化危险类别串',
  `scene_tags` varchar(255) DEFAULT NULL COMMENT '场景标签(FLAMMABLE/OXIDIZER/ACID/BASE/...)',
  `warning` varchar(255) DEFAULT NULL COMMENT '数据不足提示(无资料/未匹配/污染值)',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_analysis`(`analysis_id`) USING BTREE,
  CONSTRAINT `fk_compat_item_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `msds_compat_analysis` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='配伍禁忌清单项表' ROW_FORMAT=Dynamic;

-- ---------- 3. 逐对判定表 ----------
CREATE TABLE IF NOT EXISTS `msds_compat_pair` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `analysis_id` bigint NOT NULL COMMENT '分析单ID',
  `item_a` bigint NOT NULL COMMENT '清单项AID',
  `item_b` bigint NOT NULL COMMENT '清单项BID',
  `name_a` varchar(255) DEFAULT '' COMMENT '品名A',
  `name_b` varchar(255) DEFAULT '' COMMENT '品名B',
  `level` varchar(20) NOT NULL COMMENT '等级(TABOO/SEPARATE/CUT_OFF/SEGREGATED/UNKNOWN)',
  `storage_mode` varchar(20) DEFAULT NULL COMMENT '储存方式(ISOLATED隔离/CUT_OFF隔开/DETACHED分离)',
  `basis` varchar(255) DEFAULT NULL COMMENT '依据条款(GB15603-2022 附录A × / 5.9 / 实验室通则-酸碱)',
  `confidence` varchar(10) DEFAULT 'mid' COMMENT '置信度(high/mid/low)',
  `remark` varchar(500) DEFAULT NULL COMMENT '说明',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_analysis`(`analysis_id`) USING BTREE,
  INDEX `idx_level`(`level`) USING BTREE,
  CONSTRAINT `fk_compat_pair_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `msds_compat_analysis` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='配伍禁忌逐对判定表' ROW_FORMAT=Dynamic;

-- ---------- 4. 配存规则库 ----------
CREATE TABLE IF NOT EXISTS `msds_compat_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `rule_code` varchar(50) NOT NULL COMMENT '规则编码',
  `rule_type` varchar(20) NOT NULL DEFAULT 'MATRIX' COMMENT '类型(MATRIX配存/SEPARATE强制分离/CONTROLLED管制/GENERAL通则)',
  `scene_a` varchar(40) NOT NULL COMMENT '场景标签A',
  `scene_b` varchar(40) NOT NULL COMMENT '场景标签B',
  `level` varchar(20) NOT NULL COMMENT '等级(TABOO/SEPARATE/CUT_OFF/SEGREGATED)',
  `storage_mode` varchar(20) DEFAULT NULL COMMENT '储存方式(ISOLATED/CUT_OFF/DETACHED)',
  `basis_text` varchar(255) DEFAULT NULL COMMENT '依据原文要点',
  `source` varchar(120) DEFAULT NULL COMMENT '来源标准/制度',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  `sort` int NOT NULL DEFAULT 0 COMMENT '排序',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_rule_code`(`rule_code`) USING BTREE,
  INDEX `idx_scene`(`scene_a`,`scene_b`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='配伍禁忌配存规则库' ROW_FORMAT=Dynamic;

-- ---------- 5. 初始配存规则（GB 15603-2022 附录A + 实验室通行规则） ----------
-- 说明：scene 标签为规则引擎内部归一化后的危险类别族，basis_text 为法规原文要点。
INSERT INTO `msds_compat_rule` (`rule_code`,`rule_type`,`scene_a`,`scene_b`,`level`,`storage_mode`,`basis_text`,`source`,`enabled`,`sort`) VALUES
-- 强制分离（GB 15603-2022 5.9，最严格，优先命中）
('SEP-01','SEPARATE','TOXIC','*','SEPARATE','DETACHED','剧毒化学品应分离储存','GB 15603-2022 §5.9',1,10),
('SEP-02','SEPARATE','FLAMMABLE_GAS','*','SEPARATE','DETACHED','易燃气体应分离储存','GB 15603-2022 §5.9',1,11),
('SEP-03','SEPARATE','OXIDIZING_GAS','*','SEPARATE','DETACHED','氧化性气体应分离储存','GB 15603-2022 §5.9',1,12),
('SEP-04','SEPARATE','ACUTE_TOXIC_GAS','*','SEPARATE','DETACHED','急性毒性气体应分离储存','GB 15603-2022 §5.9',1,13),
('SEP-05','SEPARATE','WATER_REACTIVE','*','SEPARATE','DETACHED','遇水放出易燃气体的物质和混合物应分离储存','GB 15603-2022 §5.9',1,14),
('SEP-06','SEPARATE','OXIDIZER','*','SEPARATE','DETACHED','氯酸盐/高锰酸盐/亚硝酸盐/过氧化钠/过氧化氢/溴素应分离储存','GB 15603-2022 §5.9',1,15),
-- 附录A 配存表：互为禁忌 × → 隔开储存
('MX-01','MATRIX','ACID','BASE','TABOO','CUT_OFF','酸与碱互为禁忌物品(×)，应隔开储存','GB 15603-2022 附录A',1,20),
('MX-02','MATRIX','OXIDIZER','FLAMMABLE','TABOO','CUT_OFF','氧化剂与易燃物互为禁忌(×)，应隔开储存','GB 15603-2022 附录A',1,21),
('MX-03','MATRIX','OXIDIZER','ORGANIC','TABOO','CUT_OFF','强氧化剂与易燃有机物接触可致燃烧爆炸','GB 15603-2022 附录A / 实验室通行规则',1,22),
('MX-04','MATRIX','EXPLOSIVE','*','TABOO','DETACHED','爆炸物按 GB 18265 执行，最严格禁配','GB 15603-2022 附录A / §5.6',1,23),
('MX-05','MATRIX','SELF_REACTIVE','*','TABOO','CUT_OFF','自反应物质和混合物与各品种互不相容(×)','GB 15603-2022 附录A',1,24),
('MX-06','MATRIX','PYROPHORIC','*','TABOO','CUT_OFF','自燃物质和混合物与各品种互不相容(×)','GB 15603-2022 附录A',1,25),
('MX-07','MATRIX','WATER_REACTIVE','*','TABOO','CUT_OFF','遇水放出易燃气体物质与各品种互不相容(×)','GB 15603-2022 附录A',1,26),
('MX-08','MATRIX','ACID','CYANIDE','TABOO','CUT_OFF','氰化物遇酸放出剧毒氰化氢，不与酸同柜','实验室通行规则(遇酸产毒气盐类)',1,27),
('MX-09','MATRIX','ACID','SULFIDE','TABOO','CUT_OFF','硫化物遇酸放出硫化氢，不与酸同柜','实验室通行规则(遇酸产毒气盐类)',1,28),
('MX-10','MATRIX','ACID','HYPOCHLORITE','TABOO','CUT_OFF','次氯酸盐遇酸放出氯气，不与酸同柜','实验室通行规则(遇酸产毒气盐类)',1,29),
-- 附录A 配存表：按危险性分类隔离 分 → 堆垛间距>=2m
('MX-11','MATRIX','ACID_ORGANIC','ACID_INORGANIC','CUT_OFF','CUT_OFF','有机酸与无机酸隔离储存','GB 15603-2022 附录A(分) / 实验室通行规则',1,30),
('MX-12','MATRIX','BASE_ORGANIC','BASE_INORGANIC','CUT_OFF','CUT_OFF','有机碱与无机碱隔离储存','实验室通行规则',1,31),
-- 附录A 配存表：灭火方法不同 消 → 隔开储存
('MX-13','MATRIX','METAL_FIRE','WATER_BASE','TABOO','CUT_OFF','活泼金属火灾用D类干粉/干砂，水基灭火剂扩大灾情(消)','GB 15603-2022 附录A(消) / 消防通行规则',1,40),
('MX-14','MATRIX','CYANIDE','ACID_FIRE_EXT','TABOO','CUT_OFF','氰化物火灾禁用酸碱灭火器，否则生成氰化氢','消防通行规则',1,41)
ON DUPLICATE KEY UPDATE
  level=VALUES(level), storage_mode=VALUES(storage_mode), basis_text=VALUES(basis_text),
  source=VALUES(source), enabled=VALUES(enabled), sort=VALUES(sort), update_time=NOW();

-- ---------- 6. 参数配置 ----------
INSERT INTO `sys_config` (`config_name`,`config_key`,`config_value`,`config_type`,`create_by`,`create_time`,`remark`)
SELECT '配伍分析免费条数','msds.compat.free.quota','10','N','admin',NOW(),'未续费用户单次分析最多条目数'
WHERE NOT EXISTS (SELECT 1 FROM `sys_config` WHERE config_key='msds.compat.free.quota');

INSERT INTO `sys_config` (`config_name`,`config_key`,`config_value`,`config_type`,`create_by`,`create_time`,`remark`)
SELECT '配伍规则引擎版本','msds.compat.rule.version','GB15603-2022.v1','N','admin',NOW(),'当前配伍判定规则版本'
WHERE NOT EXISTS (SELECT 1 FROM `sys_config` WHERE config_key='msds.compat.rule.version');

-- ---------- 7. 菜单（一级目录 2500） ----------
-- 目录：配伍禁忌
INSERT INTO `sys_menu` (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`menu_type`,`visible`,`status`,`perms`,`icon`,`is_frame`,`create_by`,`create_time`,`remark`)
SELECT 2500,'配伍禁忌',0,4,'compatibility',NULL,'M','0','0',NULL,'experiment','1','admin',NOW(),'配伍禁忌与储存建议一级目录'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE menu_id=2500);

-- 工作台
INSERT INTO `sys_menu` (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`menu_type`,`visible`,`status`,`perms`,`icon`,`is_frame`,`create_by`,`create_time`,`remark`)
SELECT 2501,'分析工作台',2500,1,'workbench','Msds/Compatibility','C','0','0','system:msds:compat:list','experiment','1','admin',NOW(),'配伍分析工作台'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE menu_id=2501);

-- 历史记录
INSERT INTO `sys_menu` (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`menu_type`,`visible`,`status`,`perms`,`icon`,`is_frame`,`create_by`,`create_time`,`remark`)
SELECT 2502,'分析记录',2500,2,'history','Msds/CompatibilityHistory','C','0','0','system:msds:compat:list','history','1','admin',NOW(),'分析记录'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE menu_id=2502);

-- 规则库
INSERT INTO `sys_menu` (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`menu_type`,`visible`,`status`,`perms`,`icon`,`is_frame`,`create_by`,`create_time`,`remark`)
SELECT 2503,'配存规则库',2500,3,'rule','Msds/CompatibilityRule','C','0','0','system:msds:compat:rule:list','table','1','admin',NOW(),'配存规则库维护'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE menu_id=2503);

-- 按钮权限
INSERT INTO `sys_menu` (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`remark`)
SELECT 2504,'配伍分析',2501,1,'','F','0','0','system:msds:compat:analyze','#','admin',NOW(),'提交分析'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE menu_id=2504);
INSERT INTO `sys_menu` (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`remark`)
SELECT 2505,'导出分析单',2501,2,'','F','0','0','system:msds:compat:export','#','admin',NOW(),'导出PDF'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE menu_id=2505);
INSERT INTO `sys_menu` (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`remark`)
SELECT 2506,'规则新增',2503,1,'','F','0','0','system:msds:compat:rule:add','#','admin',NOW(),'规则新增'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE menu_id=2506);
INSERT INTO `sys_menu` (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`remark`)
SELECT 2507,'规则修改',2503,2,'','F','0','0','system:msds:compat:rule:edit','#','admin',NOW(),'规则修改'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE menu_id=2507);
INSERT INTO `sys_menu` (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`,`remark`)
SELECT 2508,'规则删除',2503,3,'','F','0','0','system:msds:compat:rule:remove','#','admin',NOW(),'规则删除'
WHERE NOT EXISTS (SELECT 1 FROM `sys_menu` WHERE menu_id=2508);

-- 角色授权：超级管理员(role_id=1)持有全部新菜单
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT 1, m.menu_id FROM `sys_menu` m
WHERE m.menu_id BETWEEN 2500 AND 2508
  AND NOT EXISTS (SELECT 1 FROM `sys_role_menu` rm WHERE rm.role_id=1 AND rm.menu_id=m.menu_id);

SET FOREIGN_KEY_CHECKS = 1;
