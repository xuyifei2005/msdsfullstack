SELECT DATE_FORMAT(update_time,'%Y-%m-%d %H:%i:%s') ut, COUNT(*) c, COUNT(DISTINCT company_address) da
FROM msds_main WHERE company_name='高纯化工有限公司' GROUP BY ut;
SELECT id, company_name, company_address, IFNULL(zip_code,'<NULL>'), contact_phone, emergency_phone, update_time
FROM msds_main WHERE id=3057;
SELECT COUNT(*) total_37 FROM msds_main WHERE company_name='高纯化工有限公司';
