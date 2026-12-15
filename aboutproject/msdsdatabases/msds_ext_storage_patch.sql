-- ============================================================
-- MSDS 扩展 · 危化品仓储台账与真实落位模块（房间-柜-层-位）
-- ------------------------------------------------------------
-- 用法（幂等，可重复执行）：
--   docker exec -i msdsmysql mysql -uroot -p<pwd> msds_dev < <本文件>
--
-- 设计要点：
--   1. 四级物理模型：房间(room) → 柜(cabinet) → 层(layer) → 位(slot)，
--      位是最小存放单元，一个位存放一个品种（可带数量/批次/有效期）。
--   2. 落位合规校验把配伍禁忌等级映射到物理层级（见 MsdsStoragePlacementEngine）：
--      需 ISOLATED  → 同房间不同柜即可
--      需 CUT_OFF   → 不得同柜（不同柜视为已隔开）
--      需 DETACHED  → 不得同房间（必须分离储存）
--   3. 全部 CREATE IF NOT EXISTS / INSERT ... ON DUPLICATE，可重复执行不报错、不重复插。
--   4. 不写死库名，不含 DROP；不预置任何假台账数据（遵循真实数据红线）。
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 1. 房间 / 库区 ----------
CREATE TABLE IF NOT EXISTS `msds_storage_room` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `room_code` varchar(50) NOT NULL COMMENT '房间编码',
  `room_name` varchar(100) NOT NULL COMMENT '房间名称',
  `building` varchar(100) DEFAULT NULL COMMENT '楼栋/建筑物',
  `floor` varchar(30) DEFAULT NULL COMMENT '楼层/方位',
  `room_type` varchar(30) DEFAULT '危化品仓库' COMMENT '类型(危化品仓库/试剂间/防爆库/气瓶间)',
  `area_m2` decimal(10,2) DEFAULT NULL COMMENT '面积(平方米)',
  `keeper` varchar(64) DEFAULT NULL COMMENT '管理员',
  `double_lock` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否双人双锁(剧毒/管制)',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态(1启用0停用)',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_room_code`(`room_code`) USING BTREE,
  INDEX `idx_room_status`(`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='危化品仓储-房间/库区' ROW_FORMAT=Dynamic;

-- ---------- 2. 柜 / 货架 ----------
CREATE TABLE IF NOT EXISTS `msds_storage_cabinet` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `cabinet_code` varchar(50) NOT NULL COMMENT '柜编码',
  `cabinet_name` varchar(100) NOT NULL COMMENT '柜名称',
  `room_id` bigint NOT NULL COMMENT '所属房间ID',
  `cabinet_type` varchar(40) DEFAULT '一般试剂柜' COMMENT '柜类型(酸类柜/碱类柜/氧化剂柜/易燃有机柜/剧毒品柜/腐蚀品柜/爆炸品专库/遇水反应品柜/通风柜/防爆柜/一般试剂柜)',
  `material` varchar(50) DEFAULT NULL COMMENT '材质(钢制/PP/防腐/防爆)',
  `capacity_l` varchar(50) DEFAULT NULL COMMENT '容量规格',
  `fire_rated` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否防火',
  `ventilated` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否通风',
  `double_lock` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否双人双锁',
  `position_desc` varchar(255) DEFAULT NULL COMMENT '房间内方位描述(如北侧第2列)',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态(1启用0停用)',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_cabinet_code`(`cabinet_code`) USING BTREE,
  INDEX `idx_cab_room`(`room_id`) USING BTREE,
  INDEX `idx_cab_type`(`cabinet_type`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='危化品仓储-柜/货架' ROW_FORMAT=Dynamic;

-- ---------- 3. 层 ----------
CREATE TABLE IF NOT EXISTS `msds_storage_layer` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `layer_code` varchar(50) NOT NULL COMMENT '层编码',
  `layer_name` varchar(100) DEFAULT NULL COMMENT '层名称',
  `cabinet_id` bigint NOT NULL COMMENT '所属柜ID',
  `layer_no` int NOT NULL DEFAULT 1 COMMENT '层序号(从1自下而上)',
  `capacity_slots` int NOT NULL DEFAULT 0 COMMENT '设计库位数(0表示不限)',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态(1启用0停用)',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_layer_code`(`layer_code`) USING BTREE,
  INDEX `idx_layer_cab`(`cabinet_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='危化品仓储-柜内层' ROW_FORMAT=Dynamic;

-- ---------- 4. 位（最小存放单元） ----------
CREATE TABLE IF NOT EXISTS `msds_storage_slot` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `slot_code` varchar(50) NOT NULL COMMENT '库位编码(可打印二维码)',
  `slot_name` varchar(100) DEFAULT NULL COMMENT '库位名称',
  `room_id` bigint NOT NULL COMMENT '所属房间ID(冗余便于查询)',
  `cabinet_id` bigint NOT NULL COMMENT '所属柜ID(冗余便于查询)',
  `layer_id` bigint NOT NULL COMMENT '所属层ID',
  `slot_no` int NOT NULL DEFAULT 1 COMMENT '位序号',
  -- 存放物（落位后填充；空位时均为 NULL）
  `msds_id` bigint DEFAULT NULL COMMENT '存放化学品MSDS主表ID',
  `product_name` varchar(255) DEFAULT NULL COMMENT '存放品名',
  `cas_number` varchar(64) DEFAULT NULL COMMENT 'CAS号',
  `hazard_category` varchar(255) DEFAULT NULL COMMENT '危险类别(落位时快照)',
  `scene_tags` varchar(255) DEFAULT NULL COMMENT '场景标签(落位时快照)',
  `quantity` varchar(64) DEFAULT NULL COMMENT '数量',
  `unit` varchar(20) DEFAULT NULL COMMENT '单位',
  `batch_no` varchar(64) DEFAULT NULL COMMENT '批次/批号',
  `expire_date` date DEFAULT NULL COMMENT '有效期至',
  `in_time` datetime DEFAULT NULL COMMENT '入库落位时间',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '状态(0空位1已占用2禁用)',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_slot_code`(`slot_code`) USING BTREE,
  INDEX `idx_slot_room`(`room_id`) USING BTREE,
  INDEX `idx_slot_cab`(`cabinet_id`) USING BTREE,
  INDEX `idx_slot_layer`(`layer_id`) USING BTREE,
  INDEX `idx_slot_msds`(`msds_id`) USING BTREE,
  INDEX `idx_slot_status`(`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='危化品仓储-最小库位单元' ROW_FORMAT=Dynamic;

-- ---------- 5. 出入库/移库日志 ----------
CREATE TABLE IF NOT EXISTS `msds_storage_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `log_no` varchar(64) NOT NULL COMMENT '日志单号',
  `slot_id` bigint DEFAULT NULL COMMENT '库位ID',
  `slot_code` varchar(50) DEFAULT NULL COMMENT '库位编码',
  `msds_id` bigint DEFAULT NULL COMMENT '化学品ID',
  `product_name` varchar(255) DEFAULT NULL COMMENT '品名',
  `op_type` varchar(20) NOT NULL COMMENT '操作(IN落位/MOVE移库/OUT出库/AUDIT巡检)',
  `from_location` varchar(255) DEFAULT NULL COMMENT '原位置描述',
  `to_location` varchar(255) DEFAULT NULL COMMENT '目标位置描述',
  `quantity` varchar(64) DEFAULT NULL COMMENT '数量',
  `check_result` varchar(20) DEFAULT NULL COMMENT '合规校验(PASS/VIOLATION/WARN/SKIP)',
  `check_detail` text COMMENT '校验详情JSON(逐条冲突与依据)',
  `operator` varchar(64) DEFAULT '' COMMENT '操作人',
  `op_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_log_no`(`log_no`) USING BTREE,
  INDEX `idx_log_slot`(`slot_id`) USING BTREE,
  INDEX `idx_log_msds`(`msds_id`) USING BTREE,
  INDEX `idx_log_time`(`op_time`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='危化品仓储-出入库与移库日志' ROW_FORMAT=Dynamic;

-- ---------- 6. 菜单（挂在配伍禁忌一级目录 2500 下） ----------
INSERT INTO `sys_menu` (`menu_id`,`menu_name`,`parent_id`,`order_num`,`path`,`component`,`menu_type`,`perms`,`icon`,`visible`,`status`,`create_time`,`remark`)
VALUES
 (2510,'库位台账',2500,4,'ledger','Msds/StorageLedger','C','system:msds:storage:list','database',1,1,NOW(),'危化品仓储四级台账与落位登记'),
 (2511,'库位图示',2500,5,'map','Msds/StorageMap','C','system:msds:storage:list','apps',1,1,NOW(),'房间-柜-层-位可视化'),
 (2512,'合规巡检',2500,6,'audit','Msds/StorageAudit','C','system:msds:storage:audit','search',1,1,NOW(),'全库落位合规扫描')
ON DUPLICATE KEY UPDATE `menu_name`=VALUES(`menu_name`),`component`=VALUES(`component`),`perms`=VALUES(`perms`),`update_time`=NOW();

INSERT INTO `sys_menu` (`menu_id`,`menu_name`,`parent_id`,`order_num`,`menu_type`,`perms`,`visible`,`status`,`create_time`,`remark`)
VALUES
 (2520,'落位登记',2510,1,'F','system:msds:storage:place',1,1,NOW(),NULL),
 (2521,'移库',2510,2,'F','system:msds:storage:move',1,1,NOW(),NULL),
 (2522,'出库',2510,3,'F','system:msds:storage:out',1,1,NOW(),NULL),
 (2523,'房间维护',2510,4,'F','system:msds:storage:room:edit',1,1,NOW(),NULL),
 (2524,'柜维护',2510,5,'F','system:msds:storage:cabinet:edit',1,1,NOW(),NULL),
 (2525,'库位维护',2510,6,'F','system:msds:storage:slot:edit',1,1,NOW(),NULL),
 (2526,'执行巡检',2512,1,'F','system:msds:storage:audit:run',1,1,NOW(),NULL),
 (2527,'台账导入',2510,7,'F','system:msds:storage:import',1,1,NOW(),NULL)
ON DUPLICATE KEY UPDATE `menu_name`=VALUES(`menu_name`),`perms`=VALUES(`perms`),`update_time`=NOW();

-- 角色1(admin)授权：幂等
INSERT INTO `sys_role_menu` (`role_id`,`menu_id`)
SELECT 1, m.menu_id FROM `sys_menu` m
WHERE m.menu_id BETWEEN 2510 AND 2527
  AND NOT EXISTS (SELECT 1 FROM `sys_role_menu` rm WHERE rm.role_id=1 AND rm.menu_id=m.menu_id);

-- ---------- 7. 参数配置 ----------
-- 注意：sys_config 仅有 config_id 主键、config_key 无唯一索引，
-- 故不能用 ON DUPLICATE KEY UPDATE（重复执行会插入重复行），统一用 WHERE NOT EXISTS。
INSERT INTO `sys_config` (`config_name`,`config_key`,`config_value`,`config_type`,`create_by`,`create_time`,`remark`)
SELECT '落位自动合规校验','msds.storage.check.enabled','1','N','admin',NOW(),'1=落位时用配伍规则引擎自动校验,0=不校验(仅登记)'
WHERE NOT EXISTS (SELECT 1 FROM `sys_config` WHERE config_key='msds.storage.check.enabled');

INSERT INTO `sys_config` (`config_name`,`config_key`,`config_value`,`config_type`,`create_by`,`create_time`,`remark`)
SELECT '落位严格模式','msds.storage.check.strict','1','N','admin',NOW(),'1=发现禁忌违规即拒绝落位,0=仅告警允许强制落位'
WHERE NOT EXISTS (SELECT 1 FROM `sys_config` WHERE config_key='msds.storage.check.strict');

INSERT INTO `sys_config` (`config_name`,`config_key`,`config_value`,`config_type`,`create_by`,`create_time`,`remark`)
SELECT '库位二维码前缀','msds.storage.qr.prefix','MSDS-SLOT-','N','admin',NOW(),'库位二维码内容前缀'
WHERE NOT EXISTS (SELECT 1 FROM `sys_config` WHERE config_key='msds.storage.qr.prefix');

SET FOREIGN_KEY_CHECKS = 1;

-- ---------- 验证 ----------
SELECT '仓储表数量' AS metric, COUNT(*) AS cnt FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name LIKE 'msds_storage_%'
UNION ALL SELECT '菜单行数', COUNT(*) FROM sys_menu WHERE menu_id BETWEEN 2510 AND 2527
UNION ALL SELECT '角色授权', COUNT(*) FROM sys_role_menu WHERE role_id=1 AND menu_id BETWEEN 2510 AND 2527
UNION ALL SELECT '配置参数', COUNT(*) FROM sys_config WHERE config_key LIKE 'msds.storage.%';
