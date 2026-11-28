-- ============================================================
-- 危化品标签打印模块 · 企业档案补丁（P1+-b）
--
-- 背景：msds_main 的 company_name/company_address/zip_code/
--       contact_phone/emergency_phone 共 2801 条是「无资料」占位值，
--       导致 GB 15258-2009 4.2.8 / 4.2.9 要素缺失、标签无法打印。
-- 方案：集中维护「单位 → 企业五字段」的企业档案，再批量回填 / 单条补录。
--       不在标签上编造任何未登记的企业信息。
--
-- 幂等：可重复执行；不含 DROP / TRUNCATE；不动用户与角色配置（仅追加授权）
-- 配套：前端新增 /label/supplier 静态路由与 Msds/LabelSupplier 页面
-- ============================================================

USE msds_dev;
SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 1) 企业档案表 ----------
CREATE TABLE IF NOT EXISTS msds_label_supplier (
  id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  supplier_name   VARCHAR(200) NOT NULL                COMMENT '单位名称（对应 msds_main.company_name）',
  short_name      VARCHAR(100) DEFAULT NULL            COMMENT '单位简称（用于名称包含匹配）',
  address         VARCHAR(255) DEFAULT NULL            COMMENT '地址（GB 15258-2009 4.2.8）',
  zip_code        VARCHAR(20)  DEFAULT NULL            COMMENT '邮政编码（GB 15258-2009 4.2.8）',
  phone           VARCHAR(50)  DEFAULT NULL            COMMENT '联系电话（GB 15258-2009 4.2.8）',
  emergency_phone VARCHAR(50)  DEFAULT NULL            COMMENT '应急咨询电话（GB 15258-2009 4.2.9）',
  is_default      TINYINT(1)   NOT NULL DEFAULT '0'    COMMENT '是否默认档案（未匹配时兜底）',
  is_active       TINYINT(1)   NOT NULL DEFAULT '1'    COMMENT '是否有效',
  create_by       VARCHAR(64)  DEFAULT ''              COMMENT '创建者',
  create_time     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by       VARCHAR(64)  DEFAULT ''              COMMENT '更新者',
  update_time     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark          VARCHAR(500) DEFAULT NULL            COMMENT '备注',
  PRIMARY KEY (id) USING BTREE,
  UNIQUE KEY uk_msds_label_supplier_name (supplier_name) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='标签企业档案表';

-- ---------- 2) 菜单：2310 企业档案（挂在 2300 危化品标签 下） ----------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2310, '企业档案', 2300, '3', 'supplier', 'Msds/LabelSupplier', NULL, 'LabelSupplier', 1, 0, 'C', '0', '0', 'system:msds:label:supplier:list', 'build', 'admin', NOW(), '', NULL, '标签生产企业档案与批量回填')
ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name), parent_id=VALUES(parent_id), order_num=VALUES(order_num),
  path=VALUES(path), component=VALUES(component), route_name=VALUES(route_name), perms=VALUES(perms),
  icon=VALUES(icon), visible=VALUES(visible), status=VALUES(status), remark=VALUES(remark), update_time=NOW();

-- ---------- 3) 按钮权限 2311~2314 ----------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2311, '企业档案查询', 2310, '1', '', NULL, NULL, '', 0, 0, 'F', '0', '0', 'system:msds:label:supplier:list', '#', 'admin', NOW(), '', NULL, '')
ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name), perms=VALUES(perms), update_time=NOW();

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2312, '企业档案新增', 2310, '2', '', NULL, NULL, '', 0, 0, 'F', '0', '0', 'system:msds:label:supplier:add', '#', 'admin', NOW(), '', NULL, '')
ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name), perms=VALUES(perms), update_time=NOW();

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2313, '企业档案修改', 2310, '3', '', NULL, NULL, '', 0, 0, 'F', '0', '0', 'system:msds:label:supplier:edit', '#', 'admin', NOW(), '', NULL, '')
ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name), perms=VALUES(perms), update_time=NOW();

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2314, '企业档案删除', 2310, '4', '', NULL, NULL, '', 0, 0, 'F', '0', '0', 'system:msds:label:supplier:remove', '#', 'admin', NOW(), '', NULL, '')
ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name), perms=VALUES(perms), update_time=NOW();

-- ---------- 4) 角色授权（沿用标签模块口径：超管 + 管理员） ----------
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id FROM sys_role r
JOIN sys_menu m ON m.menu_id IN (2310, 2311, 2312, 2313, 2314)
WHERE r.role_key IN ('admin', 'common');

SET FOREIGN_KEY_CHECKS = 1;
