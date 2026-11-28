
SELECT '--- hazard_category TOP60 ---' AS s;
SELECT hazard_category, COUNT(*) c FROM msds_hazard GROUP BY hazard_category ORDER BY c DESC LIMIT 60;
