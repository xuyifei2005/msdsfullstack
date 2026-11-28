USE msds_dev;
INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '标签二维码访问基址', 'msds.label.qr.base', 'http://localhost:3000/msds/detail', 'Y', 'admin', NOW(),
       '标签 4.2.7 二维码的目标地址前缀，后端会自动拼接 MSDS 主键'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'msds.label.qr.base');
UPDATE sys_config SET config_value = 'http://localhost:3000/msds/detail' WHERE config_key = 'msds.label.qr.base';
