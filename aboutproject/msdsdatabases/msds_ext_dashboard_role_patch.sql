-- 控制台(Dashboard)权限点补丁 + 普通角色授权 + 注册待审核账号审批修复
-- 日期：2026-12-23
-- 背景：
--   1) /system/dashboard/* 接口要求 system:dashboard:* 权限，但原 sys_menu 中无对应权限点，
--      导致非超级管理员（如普通角色）登录后首页接口 403「没有权限，请联系管理员授权」。
--   2) 生产环境两条注册待审核账号（闫雪、17518660953）启用后未写入 sys_user_role/sys_user_post，
--      且部门停留在根部门；此处按管理员最终意图补齐。
-- 说明：脚本可重复执行（幂等）。

-- ============ 1. 补齐控制台接口权限点（F 按钮，挂在菜单5「控制台」下） ============
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT '控制台概览', 5, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'system:dashboard:overview', '#', 'admin', NOW(), '控制台接口权限'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:dashboard:overview');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT '访问趋势', 5, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'system:dashboard:trend', '#', 'admin', NOW(), '控制台接口权限'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:dashboard:trend');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT '用户活跃', 5, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'system:dashboard:activity', '#', 'admin', NOW(), '控制台接口权限'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:dashboard:activity');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT '下载分析', 5, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'system:dashboard:download', '#', 'admin', NOW(), '控制台接口权限'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:dashboard:download');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT '热门文档', 5, 5, '', NULL, '', '', 1, 0, 'F', '0', '0', 'system:dashboard:hot', '#', 'admin', NOW(), '控制台接口权限'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:dashboard:hot');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT '实时统计', 5, 6, '', NULL, '', '', 1, 0, 'F', '0', '0', 'system:dashboard:realtime', '#', 'admin', NOW(), '控制台接口权限'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:dashboard:realtime');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT '文档统计', 5, 7, '', NULL, '', '', 1, 0, 'F', '0', '0', 'system:dashboard:document', '#', 'admin', NOW(), '控制台接口权限'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:dashboard:document');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT '系统健康', 5, 8, '', NULL, '', '', 1, 0, 'F', '0', '0', 'system:dashboard:health', '#', 'admin', NOW(), '控制台接口权限'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:dashboard:health');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT '化学品统计', 5, 9, '', NULL, '', '', 1, 0, 'F', '0', '0', 'system:dashboard:chemical', '#', 'admin', NOW(), '控制台接口权限'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:dashboard:chemical');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT '报表导出', 5, 10, '', NULL, '', '', 1, 0, 'F', '0', '0', 'system:dashboard:export', '#', 'admin', NOW(), '控制台接口权限'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:dashboard:export');

-- ============ 2. 普通角色(role_id=2) 授予控制台菜单与全部控制台接口权限 ============
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 2, m.menu_id FROM sys_menu m
WHERE (m.menu_id = 5 OR m.perms LIKE 'system:dashboard:%')
  AND m.status = '0'
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = 2 AND rm.menu_id = m.menu_id);

-- ============ 3. 注册待审核账号审批补齐（按管理员最终编辑意图：长沙分公司/普通员工/普通角色） ============
UPDATE sys_user SET dept_id = 102, status = '0', remark = '管理员审核通过'
WHERE user_name IN ('闫雪', '17518660953') AND status = '0';

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.user_id, 2 FROM sys_user u
WHERE u.user_name IN ('闫雪', '17518660953')
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.user_id AND ur.role_id = 2);

INSERT INTO sys_user_post (user_id, post_id)
SELECT u.user_id, 4 FROM sys_user u
WHERE u.user_name IN ('闫雪', '17518660953')
  AND NOT EXISTS (SELECT 1 FROM sys_user_post up WHERE up.user_id = u.user_id AND up.post_id = 4);
