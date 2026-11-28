SELECT '=== v9 signal_word 分布 ===' t;
SELECT signal_word, COUNT(*) c FROM msds_dev.msds_label_element GROUP BY signal_word;
SELECT '=== v9 象形图数量 ===' t;
SELECT CASE WHEN pictogram_codes IS NULL OR pictogram_codes='' THEN '0个' WHEN pictogram_codes LIKE '%,%' THEN '2个' ELSE '1个' END n, COUNT(*) c FROM msds_dev.msds_label_element GROUP BY n;
SELECT '=== 配套性：有象形图却无信号词（仅 GHS09 合法）===' t;
SELECT SUM(CASE WHEN pictogram_codes<>'' AND (signal_word IS NULL OR signal_word='none' OR signal_word='') AND pictogram_codes<>'GHS09' THEN 1 ELSE 0 END) violating,
       SUM(CASE WHEN pictogram_codes='GHS09' AND signal_word='none' THEN 1 ELSE 0 END) legal_env
FROM msds_dev.msds_label_element;
SELECT '=== 象形图：丢失 / 新增 / 变化 ===' t;
SELECT SUM(CASE WHEN o.pictogram_codes<>'' AND n.pictogram_codes='' THEN 1 ELSE 0 END) lost,
       SUM(CASE WHEN o.pictogram_codes='' AND n.pictogram_codes<>'' THEN 1 ELSE 0 END) gained,
       SUM(CASE WHEN o.pictogram_codes<>n.pictogram_codes THEN 1 ELSE 0 END) changed
FROM msds_dev.msds_label_element n JOIN msds_v8_bak.msds_label_element o ON n.msds_id=o.msds_id;
SELECT '=== 象形图变化明细 ===' t;
SELECT IFNULL(o.pictogram_codes,'(无)') v8, IFNULL(n.pictogram_codes,'(无)') v9, COUNT(*) c
FROM msds_dev.msds_label_element n JOIN msds_v8_bak.msds_label_element o ON n.msds_id=o.msds_id
WHERE IFNULL(o.pictogram_codes,'')<>IFNULL(n.pictogram_codes,'') GROUP BY v8,v9 ORDER BY c DESC LIMIT 20;
SELECT '=== 警示词变化明细 ===' t;
SELECT IFNULL(o.signal_word,'(空)') v8, IFNULL(n.signal_word,'(空)') v9, COUNT(*) c
FROM msds_dev.msds_label_element n JOIN msds_v8_bak.msds_label_element o ON n.msds_id=o.msds_id
WHERE IFNULL(o.signal_word,'')<>IFNULL(n.signal_word,'') GROUP BY v8,v9 ORDER BY c DESC;
SELECT '=== v9 置信度 ===' t;
SELECT confidence, COUNT(*) c FROM msds_dev.msds_label_element GROUP BY confidence;
SELECT '=== 缺象形图 / 缺 H 语句 ===' t;
SELECT SUM(CASE WHEN pictogram_codes IS NULL OR pictogram_codes='' THEN 1 ELSE 0 END) no_picto,
       SUM(CASE WHEN hazard_statements IS NULL OR hazard_statements='' THEN 1 ELSE 0 END) no_h, COUNT(*) total
FROM msds_dev.msds_label_element;
