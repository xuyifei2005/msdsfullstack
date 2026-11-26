-- =============================================================================
-- MSDS 会员自助续费 · 支付模块增量补丁（幂等，可重复执行）
-- 日期：2026-11-23
-- 内容：
--   1) 套餐表（支付前置：套餐必须有价格与时长）
--   2) 支付订单表 / 退款表
--   3) 支付相关参数（非敏感项；密钥类信息走环境变量，禁止入库）
--   4) 后台菜单：套餐管理、支付订单
-- 注意：本文件为增量补丁，不含 DROP，不会清空既有数据。
-- =============================================================================

-- ---------- 1. 套餐表 ----------
CREATE TABLE IF NOT EXISTS msds_subscription_plan (
  plan_id       BIGINT        NOT NULL AUTO_INCREMENT COMMENT '套餐主键',
  plan_code     VARCHAR(32)   NOT NULL COMMENT '套餐代码 PRO_MONTH/PRO_QUARTER/PRO_YEAR',
  plan_name     VARCHAR(64)   NOT NULL COMMENT '套餐名称',
  price         DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '售价（元），下单以服务端此值为准',
  days          INT           NOT NULL DEFAULT 30 COMMENT '订阅天数',
  quota_limit   INT           NOT NULL DEFAULT 0 COMMENT '单次检索可见条数，0 表示不限',
  status        CHAR(1)       NOT NULL DEFAULT '0' COMMENT '状态 0上架 1下架',
  sort_order    INT           NOT NULL DEFAULT 0 COMMENT '排序',
  agreement_url VARCHAR(255)  DEFAULT NULL COMMENT '服务协议/退款政策链接（合规要求）',
  remark        VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  create_by     VARCHAR(64)   DEFAULT '' COMMENT '创建者',
  create_time   DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by     VARCHAR(64)   DEFAULT '' COMMENT '更新者',
  update_time   DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (plan_id),
  UNIQUE KEY uk_msds_plan_code (plan_code),
  KEY idx_msds_plan_status (status, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MSDS 会员套餐表';

-- ---------- 2. 支付订单表 ----------
CREATE TABLE IF NOT EXISTS msds_payment_order (
  order_id        BIGINT        NOT NULL AUTO_INCREMENT COMMENT '订单主键',
  out_trade_no    VARCHAR(32)   NOT NULL COMMENT '商户订单号（幂等锚点）',
  transaction_id  VARCHAR(64)   DEFAULT NULL COMMENT '微信支付订单号',
  user_id         BIGINT        NOT NULL COMMENT '下单用户',
  user_name       VARCHAR(64)   DEFAULT NULL COMMENT '用户名',
  plan_code       VARCHAR(32)   DEFAULT NULL COMMENT '套餐代码快照',
  plan_name       VARCHAR(64)   DEFAULT NULL COMMENT '套餐名称快照',
  amount          DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '订单金额快照（元）',
  days            INT           NOT NULL DEFAULT 0 COMMENT '购买天数快照',
  channel         VARCHAR(16)   NOT NULL DEFAULT 'WECHAT' COMMENT '支付渠道 WECHAT/MOCK/ADMIN',
  status          VARCHAR(16)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/SUCCESS/CLOSED/REFUNDED/FAILED',
  prepay_id       VARCHAR(64)   DEFAULT NULL COMMENT 'JSAPI 预支付会话标识',
  openid          VARCHAR(64)   DEFAULT NULL COMMENT '下单用户 openid',
  expire_time     DATETIME      DEFAULT NULL COMMENT '订单过期时间',
  paid_time       DATETIME      DEFAULT NULL COMMENT '支付完成时间',
  close_time      DATETIME      DEFAULT NULL COMMENT '订单关闭时间',
  notify_body     TEXT          COMMENT '支付回调原始报文（对账/纠纷举证）',
  remark          VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  create_by       VARCHAR(64)   DEFAULT '' COMMENT '创建者',
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by       VARCHAR(64)   DEFAULT '' COMMENT '更新者',
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (order_id),
  UNIQUE KEY uk_msds_pay_trade_no (out_trade_no),
  KEY idx_msds_pay_user (user_id, status),
  KEY idx_msds_pay_status (status),
  KEY idx_msds_pay_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MSDS 支付订单表';

-- ---------- 3. 支付退款表 ----------
CREATE TABLE IF NOT EXISTS msds_payment_refund (
  refund_id       BIGINT        NOT NULL AUTO_INCREMENT COMMENT '退款主键',
  refund_no       VARCHAR(32)   NOT NULL COMMENT '商户退款单号',
  out_trade_no    VARCHAR(32)   NOT NULL COMMENT '原商户订单号',
  transaction_id  VARCHAR(64)   DEFAULT NULL COMMENT '微信支付订单号',
  user_id         BIGINT        DEFAULT NULL COMMENT '用户ID',
  user_name       VARCHAR(64)   DEFAULT NULL COMMENT '用户名',
  refund_amount   DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '退款金额',
  refund_reason   VARCHAR(255)  DEFAULT NULL COMMENT '退款原因',
  status          VARCHAR(16)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAILED',
  channel_refund_no VARCHAR(64) DEFAULT NULL COMMENT '微信退款单号',
  notify_body     TEXT          COMMENT '退款回调原始报文',
  operator        VARCHAR(64)   DEFAULT NULL COMMENT '操作人',
  refund_time     DATETIME      DEFAULT NULL COMMENT '退款完成时间',
  remark          VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  create_by       VARCHAR(64)   DEFAULT '' COMMENT '创建者',
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by       VARCHAR(64)   DEFAULT '' COMMENT '更新者',
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (refund_id),
  UNIQUE KEY uk_msds_refund_no (refund_no),
  KEY idx_msds_refund_trade_no (out_trade_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MSDS 支付退款表';

-- ---------- 4. 支付参数（仅非敏感项；APIv3 密钥/私钥禁止入库，走环境变量） ----------
INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'MSDS支付功能开关', 'msds.pay.enabled', 'true', 'Y', 'admin', sysdate(), '关闭后小程序不展示支付入口'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'msds.pay.enabled');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'MSDS支付模拟模式', 'msds.pay.mock', 'false', 'Y', 'admin', sysdate(), '开发联调用：无商户号时走本地模拟支付，生产务必 false'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'msds.pay.mock');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'MSDS支付回调地址', 'msds.pay.notifyUrl', 'https://flymsds.cn/prod-api/system/msds/pay/notify', 'Y', 'admin', sysdate(), '微信支付异步通知地址'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'msds.pay.notifyUrl');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'MSDS iOS支付提示文案', 'msds.pay.iosTip', 'iOS 端暂不支持小程序内支付，请联系管理员在电脑端开通或续费。', 'Y', 'admin', sysdate(), 'iOS 小程序不支持虚拟支付时的提示文案'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'msds.pay.iosTip');

-- ---------- 5. 初始套餐（价格可在后台「套餐管理」调整） ----------
INSERT INTO msds_subscription_plan (plan_code, plan_name, price, days, quota_limit, status, sort_order, remark, create_by, create_time)
SELECT 'PRO_MONTH', '标准版 · 月卡', 29.90, 30, 0, '0', 1, '单次检索不限量', 'admin', sysdate()
WHERE NOT EXISTS (SELECT 1 FROM msds_subscription_plan WHERE plan_code = 'PRO_MONTH');

INSERT INTO msds_subscription_plan (plan_code, plan_name, price, days, quota_limit, status, sort_order, remark, create_by, create_time)
SELECT 'PRO_QUARTER', '标准版 · 季卡', 79.00, 90, 0, '0', 2, '单次检索不限量', 'admin', sysdate()
WHERE NOT EXISTS (SELECT 1 FROM msds_subscription_plan WHERE plan_code = 'PRO_QUARTER');

INSERT INTO msds_subscription_plan (plan_code, plan_name, price, days, quota_limit, status, sort_order, remark, create_by, create_time)
SELECT 'PRO_YEAR', '标准版 · 年卡', 299.00, 365, 0, '0', 3, '单次检索不限量', 'admin', sysdate()
WHERE NOT EXISTS (SELECT 1 FROM msds_subscription_plan WHERE plan_code = 'PRO_YEAR');

-- ---------- 6. 后台菜单：套餐管理 ----------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2210, '套餐管理', 2000, 6, 'plan', 'Msds/Plan', '', 0, 0, 'C', '0', '0', 'system:msds:plan:list', 'tags', 'admin', sysdate(), '会员套餐与价格维护'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2210);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2211, '套餐新增', 2210, 1, '#', '', 0, 0, 'F', '0', '0', 'system:msds:plan:add', '#', 'admin', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2211);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2212, '套餐修改', 2210, 2, '#', '', 0, 0, 'F', '0', '0', 'system:msds:plan:edit', '#', 'admin', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2212);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2213, '套餐删除', 2210, 3, '#', '', 0, 0, 'F', '0', '0', 'system:msds:plan:remove', '#', 'admin', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2213);

-- ---------- 7. 后台菜单：支付订单 ----------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2220, '支付订单', 2000, 7, 'payment', 'Msds/Payment', '', 0, 0, 'C', '0', '0', 'system:msds:pay:list', 'shopping-cart', 'admin', sysdate(), '会员支付订单与退款'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2220);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2221, '订单退款', 2220, 1, '#', '', 0, 0, 'F', '0', '0', 'system:msds:pay:refund', '#', 'admin', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2221);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2222, '订单关闭', 2220, 2, '#', '', 0, 0, 'F', '0', '0', 'system:msds:pay:close', '#', 'admin', sysdate(), ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2222);

-- 仅授予超级管理员
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 1, m.menu_id FROM sys_menu m
WHERE m.menu_id BETWEEN 2210 AND 2222
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = 1 AND rm.menu_id = m.menu_id);
