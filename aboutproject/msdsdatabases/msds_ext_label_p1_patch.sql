-- ============================================================
-- 危化品标签打印模块 · P1 增量补丁
-- 适用版本：GB15258-2009.v3 规则引擎
-- 内容：法规要素补录工作台 / 打印记录 / 标签模板 三个管理页面菜单
-- 幂等：可重复执行
-- 注意：
--   1) 2300「标签打印」必须是叶子菜单（有子菜单时 RuoYi 会渲染成目录 → 路由 404）
--      因此 2301/2302/2303 一律挂在 2000「MSDS管理」下，与 2300 平级
--   2) 不导 sys_* 之外的表，不覆盖现有用户/角色配置
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 菜单 ----------
-- 2301 标签模板（管理端只读展示系统模板与尺寸）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2301, '标签模板', 2000, '8', 'labelTemplate', 'Msds/LabelTemplate', NULL, '', 1, 0, 'C', '0', '0', 'system:msds:label:template', 'table', 'admin', NOW(), '', NULL, '标签模板与尺寸对照')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), order_num = VALUES(order_num), path = VALUES(path), component = VALUES(component), perms = VALUES(perms), remark = VALUES(remark);

-- 2302 法规要素补录（GHS 要素人工确认 + 批量推导）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2302, '法规要素补录', 2000, '9', 'labelElement', 'Msds/LabelElement', NULL, '', 1, 0, 'C', '0', '0', 'system:msds:label:element', 'edit', 'admin', NOW(), '', NULL, 'GB15258 法规要素批量推导与人工确认')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), order_num = VALUES(order_num), path = VALUES(path), component = VALUES(component), perms = VALUES(perms), remark = VALUES(remark);

-- 2303 打印记录（标签打印审计）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2303, '打印记录', 2000, '10', 'labelLog', 'Msds/LabelLog', NULL, '', 1, 0, 'C', '0', '0', 'system:msds:label:log', 'history', 'admin', NOW(), '', NULL, '标签打印审计与用量统计')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), order_num = VALUES(order_num), path = VALUES(path), component = VALUES(component), perms = VALUES(perms), remark = VALUES(remark);

-- ---------- 角色授权 ----------
-- role_id=1 超级管理员：全部菜单
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 2301), (1, 2302), (1, 2303);
-- role_id=2 普通角色：不下放补录/记录/模板（属运营职能），仅保留打印工作台与方案读写
-- （2300/2304-2308 在 msds_ext_label_patch.sql 中已授权，此处不重复）

SET FOREIGN_KEY_CHECKS = 1;
