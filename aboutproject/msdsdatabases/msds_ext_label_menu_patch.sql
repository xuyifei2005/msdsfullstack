-- ============================================================
-- 危化品标签打印模块 · 菜单重组补丁（一级目录化）
-- 目标：把「标签打印」由 MSDS管理 下的叶子菜单，升级为一级目录
--       「危化品标签」，下挂 4 个子模块
--
-- 变更矩阵：
--   2300 标签打印       C / parent=2000 / path=label
--        → M / parent=0   / path=label          （一级目录「危化品标签」）
--   2309 标签打印工作台  新增：2300 的第一个子菜单（C / path=workbench）
--   2301 标签模板       parent 2000 → 2300，path labelTemplate → template
--   2302 法规要素补录   parent 2000 → 2300，path labelElement → element
--   2303 打印记录       parent 2000 → 2300，path labelLog → log
--   2304~2308 操作按钮  parent 2300 → 2309（归位到工作台）
--
-- 幂等：可重复执行；不含 DROP / TRUNCATE；不动用户与角色配置
--
-- ⚠ 配套改动（必须同时生效，否则子页面 404）：
--   前端 react-ui/config/routes.ts 需注册 /label 一级组，以及
--   /label/workbench、/label/template、/label/element、/label/log 四条静态路由
--
-- 路由路径推导（本项目实测口径）：
--   is_frame=1 + menu_type=M + parent_id=0 → 后端下发 path="/label"（带前导斜杠）
--   子菜单 path 为相对值 → 前端拼成 "/label/<子路径>"
--   侧边栏链接由 @umijs/route-utils 的 mergePath 拼成同一路径
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 1) 2300 升级为一级目录 ----------
UPDATE sys_menu SET
  menu_name  = '危化品标签',
  parent_id  = 0,
  order_num  = 2,
  path       = 'label',
  component  = NULL,
  query      = NULL,
  route_name = 'Label',
  is_frame   = 1,
  is_cache   = 0,
  menu_type  = 'M',
  visible    = '0',
  status     = '0',
  perms      = NULL,
  icon       = 'printer',
  update_by  = 'admin',
  update_time= NOW(),
  remark     = '危化品标签打印（GB 15258-2009）一级目录'
WHERE menu_id = 2300;

-- ---------- 2) 新增子菜单 2309 标签打印工作台 ----------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2309, '标签打印工作台', 2300, '1', 'workbench', 'Msds/Label', NULL, 'LabelWorkbench', 1, 0, 'C', '0', '0', 'system:msds:label', 'printer', 'admin', NOW(), '', NULL, '标签装配与打印工作台')
ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name), parent_id=VALUES(parent_id), order_num=VALUES(order_num), path=VALUES(path), component=VALUES(component), route_name=VALUES(route_name), perms=VALUES(perms), icon=VALUES(icon), remark=VALUES(remark);

-- ---------- 3) 2301 / 2302 / 2303 挂到 2300 下 ----------
UPDATE sys_menu SET parent_id=2300, order_num='2', path='template', route_name='LabelTemplate', update_by='admin', update_time=NOW() WHERE menu_id=2301;
UPDATE sys_menu SET parent_id=2300, order_num='3', path='element',  route_name='LabelElement',  update_by='admin', update_time=NOW() WHERE menu_id=2302;
UPDATE sys_menu SET parent_id=2300, order_num='4', path='log',      route_name='LabelLog',     update_by='admin', update_time=NOW() WHERE menu_id=2303;

-- ---------- 4) 操作按钮归位到工作台 2309 ----------
UPDATE sys_menu SET parent_id=2309, update_by='admin', update_time=NOW() WHERE menu_id IN (2304,2305,2306,2307,2308);

-- ---------- 5) 角色授权 ----------
-- role_id=1 超级管理员：全部子菜单
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 2309);
-- role_id=2：原 2300 即工作台，现由 2309 承接，保持打印能力；
--            补录 / 模板 / 打印记录 属运营职能，仍不下放
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 2309);

SET FOREIGN_KEY_CHECKS = 1;
