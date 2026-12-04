SELECT id, product_name, company_name, company_address, zip_code, contact_phone, emergency_phone
FROM msds_main
WHERE company_name IS NOT NULL AND company_name <> '' AND company_name <> '无资料' AND company_name <> '高纯化工有限公司'
ORDER BY id;