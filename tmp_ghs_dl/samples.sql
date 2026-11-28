SELECT 'notice 样本' t;
SELECT n.msds_id, m.product_name, n.signal_word, n.pictogram_codes, n.confidence
FROM msds_dev.msds_label_element n JOIN msds_dev.msds_main m ON m.id=n.msds_id
WHERE n.signal_word='notice' LIMIT 6;
SELECT 'danger 样本' t;
SELECT n.msds_id, m.product_name, n.signal_word, n.pictogram_codes
FROM msds_dev.msds_label_element n JOIN msds_dev.msds_main m ON m.id=n.msds_id
WHERE n.signal_word='danger' AND n.pictogram_codes LIKE '%,%' LIMIT 4;
