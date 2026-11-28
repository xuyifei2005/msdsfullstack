USE msds_dev;
-- 1) 撤销测试回填写入的假邮编（原始值为 NULL）
UPDATE msds_main SET zip_code = NULL WHERE zip_code = '250100' AND company_name = '高纯化工有限公司';
SELECT ROW_COUNT() AS zip_restored;
-- 2) 删除带测试地址/电话的档案，改为只保留真实单位名的空档案
DELETE FROM msds_label_supplier WHERE supplier_name = '高纯化工有限公司';
INSERT INTO msds_label_supplier (supplier_name, short_name, address, zip_code, phone, emergency_phone,
                                  is_default, is_active, create_by, create_time, remark)
VALUES ('高纯化工有限公司', '高纯化工', NULL, NULL, NULL, NULL, 0, 1, 'admin', NOW(),
        '按库内真实单位名预置；地址/邮编/电话/应急咨询电话待人工补录（不编造）');
SELECT id, supplier_name, short_name, is_active, remark FROM msds_label_supplier;
-- 3) 清除测试归档记录
DELETE FROM msds_label_pdf_archive;
SELECT COUNT(*) AS archive_rows FROM msds_label_pdf_archive;
SELECT COUNT(*) AS still_fake_zip FROM msds_main WHERE zip_code = '250100';
