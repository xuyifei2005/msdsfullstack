USE msds_dev;
SELECT id, product_name, company_address, zip_code, contact_phone, emergency_phone
FROM msds_main WHERE company_name = '高纯化工有限公司' LIMIT 6;
SELECT COUNT(*) AS cnt_addr FROM msds_main WHERE company_address = '山东省济南市高新区化工园区科技路 18 号';
SELECT COUNT(*) AS cnt_zip FROM msds_main WHERE zip_code = '250100';
SELECT COUNT(*) AS cnt_phone FROM msds_main WHERE contact_phone = '0531-88880000';
SELECT COUNT(*) AS cnt_emg FROM msds_main WHERE emergency_phone = '0531-88880001';
