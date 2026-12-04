UPDATE msds_main SET
  company_name='高纯化工有限公司',
  company_address='高纯省高纯市高纯区高纯路123号',
  zip_code=NULL,
  contact_phone='+86-123-45678910',
  emergency_phone='+86-123-45678911',
  update_time='2026-11-28 03:56:17'
WHERE id=3057;
SELECT id, company_name, company_address, IFNULL(zip_code,'<NULL>') zip, contact_phone, emergency_phone, update_time FROM msds_main WHERE id=3057;
SELECT COUNT(*) supplier_rows FROM msds_label_supplier;
SELECT COUNT(*) print_log_rows FROM msds_label_print_log;
SELECT COUNT(*) pdf_archive_rows FROM msds_label_pdf_archive;
