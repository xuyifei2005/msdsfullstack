USE msds_dev;
SELECT COUNT(*) supplier_rows FROM msds_label_supplier;
SELECT menu_id,menu_name,parent_id,path,component,perms FROM sys_menu WHERE menu_id BETWEEN 2310 AND 2314;
SELECT role_id, COUNT(*) c FROM sys_role_menu WHERE menu_id BETWEEN 2310 AND 2314 GROUP BY role_id;
