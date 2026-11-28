SELECT '=== 有象形图但无警示词（不变量违例）===' t;
SELECT COUNT(*) violating FROM msds_dev.msds_label_element WHERE pictogram_codes<>'' AND (signal_word IS NULL OR signal_word='none' OR signal_word='');
SELECT '=== 按象形图组合分布 ===' t;
SELECT pictogram_codes, COUNT(*) c FROM msds_dev.msds_label_element
WHERE pictogram_codes<>'' AND (signal_word IS NULL OR signal_word='none' OR signal_word='') GROUP BY pictogram_codes ORDER BY c DESC LIMIT 10;
SELECT '=== v8 同口径对比 ===' t;
SELECT COUNT(*) violating FROM msds_v8_bak.msds_label_element WHERE pictogram_codes<>'' AND (signal_word IS NULL OR signal_word='none' OR signal_word='');
SELECT '=== 仅 GHS09 环境危害且无信号词（合法）===' t;
SELECT COUNT(*) c FROM msds_dev.msds_label_element WHERE pictogram_codes='GHS09' AND signal_word='none';
