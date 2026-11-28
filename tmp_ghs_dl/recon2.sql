SELECT '=== warning→none 的危险性类别分布 ===' t;
SELECT IFNULL(h.hazard_category,'(无)') cat, COUNT(*) c
FROM msds_dev.msds_label_element n JOIN msds_v8_bak.msds_label_element o ON n.msds_id=o.msds_id
LEFT JOIN msds_dev.msds_hazard h ON h.msds_id=n.msds_id
WHERE o.signal_word='warning' AND n.signal_word='none'
GROUP BY cat ORDER BY c DESC LIMIT 12;
SELECT '=== danger→warning 的危险性类别分布 ===' t;
SELECT IFNULL(h.hazard_category,'(无)') cat, COUNT(*) c
FROM msds_dev.msds_label_element n JOIN msds_v8_bak.msds_label_element o ON n.msds_id=o.msds_id
LEFT JOIN msds_dev.msds_hazard h ON h.msds_id=n.msds_id
WHERE o.signal_word='danger' AND n.signal_word='warning'
GROUP BY cat ORDER BY c DESC LIMIT 12;
SELECT '=== danger→none 的危险性类别分布 ===' t;
SELECT IFNULL(h.hazard_category,'(无)') cat, COUNT(*) c
FROM msds_dev.msds_label_element n JOIN msds_v8_bak.msds_label_element o ON n.msds_id=o.msds_id
LEFT JOIN msds_dev.msds_hazard h ON h.msds_id=n.msds_id
WHERE o.signal_word='danger' AND n.signal_word='none'
GROUP BY cat ORDER BY c DESC LIMIT 12;
SELECT '=== warning→danger 的类别分布 ===' t;
SELECT IFNULL(h.hazard_category,'(无)') cat, COUNT(*) c
FROM msds_dev.msds_label_element n JOIN msds_v8_bak.msds_label_element o ON n.msds_id=o.msds_id
LEFT JOIN msds_dev.msds_hazard h ON h.msds_id=n.msds_id
WHERE o.signal_word='warning' AND n.signal_word='danger'
GROUP BY cat ORDER BY c DESC LIMIT 12;
SELECT '=== 抽样：warning→none 的 5 条 ===' t;
SELECT n.msds_id, m.product_name, IFNULL(h.hazard_category,'(无)') cat, n.pictogram_codes, n.confidence, n.signal_word
FROM msds_dev.msds_label_element n JOIN msds_v8_bak.msds_label_element o ON n.msds_id=o.msds_id
LEFT JOIN msds_dev.msds_hazard h ON h.msds_id=n.msds_id
LEFT JOIN msds_dev.msds_main m ON m.id=n.msds_id
WHERE o.signal_word='warning' AND n.signal_word='none' LIMIT 5;
