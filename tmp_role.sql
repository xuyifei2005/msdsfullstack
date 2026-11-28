USE msds_dev;
SELECT role_id, role_key, role_name FROM sys_role;
SELECT r.role_id, r.role_key, COUNT(m.menu_id) c FROM sys_role r LEFT JOIN sys_role_menu m ON m.role_id=r.role_id AND m.menu_id IN (2300,2309,2310) GROUP BY r.role_id, r.role_key;
