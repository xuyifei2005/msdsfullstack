SELECT '=== warning→none 明细：象形图与置信度 ===' t;
SELECT IFNULL(n.pictogram_codes,'(无)') pic, n.confidence, COUNT(*) c
FROM msds_dev.msds_label_element n JOIN msds_v8_bak.msds_label_element o ON n.msds_id=o.msds_id
WHERE o.signal_word='warning' AND n.signal_word='none' GROUP BY pic, n.confidence ORDER BY c DESC;
SELECT '=== 这批的类别分布 ===' t;
SELECT IFNULL(h.hazard_category,'(无)') cat, COUNT(*) c
FROM msds_dev.msds_label_element n JOIN msds_v8_bak.msds_label_element o ON n.msds_id=o.msds_id
LEFT JOIN msds_dev.msds_hazard h ON h.msds_id=n.msds_id
WHERE o.signal_word='warning' AND n.signal_word='none' GROUP BY cat ORDER BY c DESC LIMIT 8;
SELECT '=== 抽样 8 条：毒理原文 ===' t;
SELECT n.msds_id, m.product_name, IFNULL(h.hazard_category,'(无)') cat, IFNULL(t.ld50_oral,'(空)') ld50, IFNULL(t.lc50_inhalation,'(空)') lc50, n.pictogram_codes, n.signal_word, n.confidence
FROM msds_dev.msds_label_element n JOIN msds_v8_bak.msds_label_element o ON n.msds_id=o.msds_id
LEFT JOIN msds_dev.msds_hazard h ON h.msds_id=n.msds_id
LEFT JOIN msds_dev.msds_toxicological t ON t.msds_id=n.msds_id
LEFT JOIN msds_dev.msds_main m ON m.id=n.msds_id
WHERE o.signal_word='warning' AND n.signal_word='none' LIMIT 8;
