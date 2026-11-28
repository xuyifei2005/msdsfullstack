USE msds_dev;
SELECT id, product_name FROM msds_main
WHERE is_active = 1
  AND company_name IS NOT NULL AND company_name <> ''
  AND company_address IS NOT NULL AND company_address <> ''
  AND zip_code IS NOT NULL AND zip_code <> ''
  AND contact_phone IS NOT NULL AND contact_phone <> ''
  AND emergency_phone IS NOT NULL AND emergency_phone <> ''
LIMIT 10;
