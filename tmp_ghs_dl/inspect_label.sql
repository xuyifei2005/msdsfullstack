USE msds_dev;
SHOW TABLES LIKE 'msds_label%';
SELECT menu_id,menu_name,parent_id,path,component,perms,menu_type FROM sys_menu WHERE menu_id>=2300 ORDER BY menu_id;
