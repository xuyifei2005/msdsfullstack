
SELECT '=== signal_word 分布 ===' AS t;
SELECT signal_word, COUNT(*) c FROM msds_label_element GROUP BY signal_word ORDER BY c DESC;
SELECT '=== 象形图数量分布 ===' AS t;
SELECT CASE WHEN pictogram_codes IS NULL OR pictogram_codes='' THEN '0个' WHEN pictogram_codes LIKE '%,%' THEN '2个' ELSE '1个' END n, COUNT(*) c FROM msds_label_element GROUP BY n;
SELECT '=== 缺象形图 / 缺H语句 ===' AS t;
SELECT SUM(CASE WHEN pictogram_codes IS NULL OR pictogram_codes='' THEN 1 ELSE 0 END) no_picto, COUNT(*) total FROM msds_label_element;
SELECT '=== 置信度分布 ===' AS t;
SELECT confidence, COUNT(*) c FROM msds_label_element GROUP BY confidence;
SELECT '=== 规则版本 ===' AS t;
SELECT rule_version, COUNT(*) c FROM msds_label_element GROUP BY rule_version;
