USE msds_dev;
SELECT COUNT(*) AS archive_rows FROM msds_label_pdf_archive;
SELECT menu_id, menu_name, parent_id, path, component, perms, menu_type FROM sys_menu WHERE menu_id >= 2310 ORDER BY menu_id;
SELECT role_id, COUNT(*) AS cnt FROM sys_role_menu WHERE menu_id IN (2315,2316,2317) GROUP BY role_id;
