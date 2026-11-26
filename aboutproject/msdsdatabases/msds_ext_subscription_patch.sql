-- =============================================================================
-- MSDS 会员订阅体系 · 增量补丁（幂等，可重复执行）
-- 日期：2026-11-22
-- 说明：
--   1) 新建会员订阅表与续费流水表（配套「非续费用户单次只返回 3 条」配额）
--   2) 新增 sys_config 参数 msds.member.free.quota（免费用户单次可见条数）
--   3) 开启注册（游客要下载必须先有账号，注册是唯一入口）
--   4) 新增「会员管理」菜单及按钮权限，仅授予超级管理员
-- 注意：本文件为增量补丁，不含 DROP，不会清空 sys_* 或 msds_* 既有数据。
-- =============================================================================

-- ---------- 1. 会员订阅表 ----------
CREATE TABLE IF NOT EXISTS msds_user_subscription (
  subscription_id   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '订阅主键',
  user_id           BIGINT       NOT NULL COMMENT '关联 sys_user.user_id',
  user_name         VARCHAR(64)  DEFAULT NULL COMMENT '用户名（冗余，便于后台检索）',
  plan_code         VARCHAR(32)  NOT NULL DEFAULT 'FREE' COMMENT '套餐代码 FREE/PRO/ENTERPRISE',
  plan_name         VARCHAR(64)  DEFAULT '免费版' COMMENT '套餐名称',
  status            VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE' COMMENT '状态 ACTIVE/EXPIRED/CANCELLED',
  start_time        DATETIME     DEFAULT NULL COMMENT '生效时间',
  expire_time       DATETIME     DEFAULT NULL COMMENT '到期时间（空表示长期有效）',
  quota_limit       INT          NOT NULL DEFAULT 0 COMMENT '单次检索可见条数，0 表示不限',
  renew_count       INT          NOT NULL DEFAULT 0 COMMENT '累计续费次数',
  last_renew_time   DATETIME     DEFAULT NULL COMMENT '最近续费时间',
  source            VARCHAR(32)  DEFAULT 'ADMIN' COMMENT '来源 ADMIN/ORDER',
  remark            VARCHAR(255) DEFAULT NULL COMMENT '备注',
  create_by         VARCHAR(64)  DEFAULT '' COMMENT '创建者',
  create_time       DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by         VARCHAR(64)  DEFAULT '' COMMENT '更新者',
  update_time       DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (subscription_id),
  UNIQUE KEY uk_msds_subscription_user (user_id),
  KEY idx_msds_subscription_expire (expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MSDS 会员订阅表';

-- ---------- 2. 订阅/续费流水表 ----------
CREATE TABLE IF NOT EXISTS msds_subscription_record (
  record_id    BIGINT        NOT NULL AUTO_INCREMENT COMMENT '流水主键',
  user_id      BIGINT        NOT NULL COMMENT '关联 sys_user.user_id',
  user_name    VARCHAR(64)   DEFAULT NULL COMMENT '用户名',
  plan_code    VARCHAR(32)   DEFAULT NULL COMMENT '套餐代码',
  plan_name    VARCHAR(64)   DEFAULT NULL COMMENT '套餐名称',
  action_type  VARCHAR(16)   DEFAULT 'NEW' COMMENT '动作 NEW/RENEW/UPGRADE/CANCEL',
  days         INT           DEFAULT 0 COMMENT '本次增加天数',
  amount       DECIMAL(10,2) DEFAULT 0.00 COMMENT '金额',
  operator     VARCHAR(64)   DEFAULT NULL COMMENT '操作人',
  remark       VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  create_time  DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
  PRIMARY KEY (record_id),
  KEY idx_msds_record_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MSDS 会员订阅/续费流水';

-- ---------- 3. 参数：免费用户单次可见条数 ----------
INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'MSDS免费用户单次检索可见条数', 'msds.member.free.quota', '3', 'Y', 'admin', sysdate(),
       '游客与未续费用户单次检索最多返回的记录条数，续费后解锁全部'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'msds.member.free.quota');

-- ---------- 4. 开启注册（游客下载需账号） ----------
UPDATE sys_config SET config_value = 'true', update_by = 'admin', update_time = sysdate()
WHERE config_key = 'sys.account.registerUser';

-- ---------- 5. 会员管理菜单 ----------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2200, '会员管理', 2000, 5, 'subscription', 'Msds/Subscription', '', 0, 0, 'C', '0', '0', 'system:msds:subscription:list', 'money', 'admin', sysdate(), 'MSDS会员订阅与续费管理'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2200);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2201, '订阅查询', 2200, 1, '#', '', 0, 0, 'F', '0', '0', 'system:msds:subscription:query', '#', 'admin', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2201);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2202, '会员开通', 2200, 2, '#', '', 0, 0, 'F', '0', '0', 'system:msds:subscription:add', '#', 'admin', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2202);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2203, '订阅修改', 2200, 3, '#', '', 0, 0, 'F', '0', '0', 'system:msds:subscription:edit', '#', 'admin', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2203);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2204, '订阅删除', 2200, 4, '#', '', 0, 0, 'F', '0', '0', 'system:msds:subscription:remove', '#', 'admin', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2204);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2205, '会员续费', 2200, 5, '#', '', 0, 0, 'F', '0', '0', 'system:msds:subscription:renew', '#', 'admin', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2205);

-- 仅授予超级管理员（role_id = 1）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 1, m.menu_id FROM sys_menu m
WHERE m.menu_id BETWEEN 2200 AND 2205
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = 1 AND rm.menu_id = m.menu_id);
