USE msds_dev;
SELECT company_name, COUNT(*) AS cnt FROM msds_main WHERE is_active = 1 AND company_name IS NOT NULL AND company_name NOT IN ('无资料','未登记','不详','暂无','未知','待补充','') GROUP BY company_name ORDER BY cnt DESC LIMIT 10;
SELECT COUNT(*) AS total, SUM(CASE WHEN company_address IS NULL OR company_address IN ('无资料','未登记','不详','暂无','未知','待补充','') THEN 1 ELSE 0 END) AS missing_addr FROM msds_main;
