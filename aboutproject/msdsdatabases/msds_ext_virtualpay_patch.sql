-- =============================================================================
-- MSDS 会员自助续费 · 小程序虚拟支付增量补丁（个人主体 · 道具直购）
-- 日期：2026-11-23
-- 内容：
--   1) 套餐表补「微信道具 ID」列（虚拟支付的商品必须在 MP 道具管理创建并发布）
--   2) 支付订单表补「微信平台单号 / 支付场景 / 道具 ID / 透传 attach」列
--   3) 支付通道开关与虚拟支付商户参数（OfferID / 环境）
-- 注意：
--   - 本文件为增量补丁，不含 DROP，可重复执行；
--   - MySQL 8.0 不支持 ALTER TABLE ADD COLUMN IF NOT EXISTS，
--     故用 information_schema 判断后再执行，保证幂等；
--   - 密钥类（AppKey / 消息推送 Token / EncodingAESKey）禁止入库，走环境变量。
-- =============================================================================

SET @db = DATABASE();

-- ---------- 1. 套餐表：微信虚拟支付道具 ID ----------
SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'msds_subscription_plan' AND COLUMN_NAME = 'product_id') > 0,
  'SELECT 1',
  'ALTER TABLE msds_subscription_plan ADD COLUMN product_id VARCHAR(64) DEFAULT NULL COMMENT ''微信虚拟支付道具ID（道具管理创建并发布后回填）'''
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- 2. 支付订单表：虚拟支付相关字段 ----------
SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'msds_payment_order' AND COLUMN_NAME = 'wx_order_id') > 0,
  'SELECT 1',
  'ALTER TABLE msds_payment_order ADD COLUMN wx_order_id VARCHAR(64) DEFAULT NULL COMMENT ''微信虚拟支付平台单号（发货幂等去重锚点）'''
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'msds_payment_order' AND COLUMN_NAME = 'pay_scene') > 0,
  'SELECT 1',
  'ALTER TABLE msds_payment_order ADD COLUMN pay_scene VARCHAR(16) DEFAULT NULL COMMENT ''支付场景 WECHAT_PAY/APPLE_IAP'''
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'msds_payment_order' AND COLUMN_NAME = 'product_id') > 0,
  'SELECT 1',
  'ALTER TABLE msds_payment_order ADD COLUMN product_id VARCHAR(64) DEFAULT NULL COMMENT ''道具ID快照'''
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'msds_payment_order' AND COLUMN_NAME = 'attach') > 0,
  'SELECT 1',
  'ALTER TABLE msds_payment_order ADD COLUMN attach VARCHAR(255) DEFAULT NULL COMMENT ''透传数据（发货推送原样返回）'''
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 平台单号唯一索引：同一笔微信订单不可能重复发货
SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'msds_payment_order' AND INDEX_NAME = 'uk_msds_pay_wx_order') > 0,
  'SELECT 1',
  'ALTER TABLE msds_payment_order ADD UNIQUE INDEX uk_msds_pay_wx_order (wx_order_id)'
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- 3. 支付通道与虚拟支付参数 ----------
-- channel：VIRTUAL = 小程序虚拟支付（个人主体，虚拟商品必走）；JSAPI = 标准微信支付（企业主体）
INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'MSDS支付通道', 'msds.pay.channel', 'VIRTUAL', 'Y', 'admin', sysdate(), 'VIRTUAL=小程序虚拟支付(个人主体/虚拟商品)；JSAPI=标准微信支付(企业主体)'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'msds.pay.channel');

-- OfferID：虚拟支付商户号（非密钥，可后台维护）
INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'MSDS虚拟支付商户号', 'msds.pay.offerId', '', 'Y', 'admin', sysdate(), '虚拟支付 → 基本配置 → OfferID'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'msds.pay.offerId');

-- 环境：0 现网 / 1 沙箱（沙箱真机预览会被 PAYMENT_ILLEGAL_IN_SANDBOX 拦截）
INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'MSDS虚拟支付环境', 'msds.pay.env', '0', 'Y', 'admin', sysdate(), '0=现网(正式AppKey) 1=沙箱(沙箱AppKey)'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'msds.pay.env');

-- 道具ID回填提示（记录在套餐 remark 里，便于后台维护）
UPDATE msds_subscription_plan SET remark = '单次检索不限量' WHERE remark IS NULL OR remark = '';
