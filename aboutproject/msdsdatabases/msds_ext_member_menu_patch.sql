-- =============================================================================
-- MSDS 会员与套餐管理 · 一级菜单重组补丁（幂等，可重复执行）
-- 日期：2026-12-08
-- 目标：把「会员管理 / 套餐管理 / 支付订单」从「MSDS管理」目录下抽出，
--       单独归入一级目录「会员与套餐管理」（parent_id = 0，menu_type = M）
--
-- 变更矩阵：
--   2400 会员与套餐管理   新增：M / parent=0 / path=member（一级目录，图标 crown）
--   2200 会员管理        parent 2000 → 2400，order 5 → 1，path=subscription
--   2210 套餐管理        parent 2000 → 2400，order 6 → 2，path=plan
--   2220 支付订单        parent 2000 → 2400，order 7 → 3，path=payment
--   按钮权限（2201~2205 / 2211~2213 / 2221~2222）仍挂在各自 C 菜单下，无需改动
--
-- 配套改动（必须同时生效，否则子页面点击 404）：
--   前端 react-ui/config/routes.ts 需注册 /member 一级组，
--   以及 /member/subscription、/member/plan、/member/payment 三条静态路由
--
-- 幂等：可重复执行；不含 DROP / TRUNCATE；不动用户与角色已有配置
-- =============================================================================

SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 1) 新增一级目录「会员与套餐管理」 ----------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2400, '会员与套餐管理', 0, '3', 'member', NULL, NULL, 'Member', 1, 0, 'M', '0', '0', NULL, 'crown', 'admin', NOW(), '', NULL, '会员订阅、套餐与支付订单统一入口（一级目录）')
ON DUPLICATE KEY UPDATE
  menu_name=VALUES(menu_name), parent_id=VALUES(parent_id), order_num=VALUES(order_num),
  path=VALUES(path), component=VALUES(component), route_name=VALUES(route_name),
  is_frame=VALUES(is_frame), is_cache=VALUES(is_cache), menu_type=VALUES(menu_type),
  visible=VALUES(visible), status=VALUES(status), perms=VALUES(perms), icon=VALUES(icon),
  remark=VALUES(remark), update_by='admin', update_time=NOW();

-- ---------- 2) 三个业务菜单改挂到新目录下（path 改为相对值） ----------
UPDATE sys_menu SET parent_id=2400, order_num='1', path='subscription', route_name='MemberSubscription', is_frame=1, update_by='admin', update_time=NOW() WHERE menu_id=2200;
UPDATE sys_menu SET parent_id=2400, order_num='2', path='plan',        route_name='MemberPlan',        is_frame=1, update_by='admin', update_time=NOW() WHERE menu_id=2210;
UPDATE sys_menu SET parent_id=2400, order_num='3', path='payment',     route_name='MemberPayment',     is_frame=1, update_by='admin', update_time=NOW() WHERE menu_id=2220;

-- ---------- 3) 角色授权：凡持有这三个菜单的角色，自动补上父级目录，避免菜单树断裂 ----------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT rm.role_id, 2400
FROM sys_role_menu rm
WHERE rm.menu_id IN (2200, 2210, 2220)
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu rm2 WHERE rm2.role_id = rm.role_id AND rm2.menu_id = 2400);

-- 超级管理员显式持有（与 2200~2222 的既有授权口径一致）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 2400);

SET FOREIGN_KEY_CHECKS = 1;
