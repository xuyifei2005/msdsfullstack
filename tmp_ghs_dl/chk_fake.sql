SELECT id, product_name, company_name, company_address, zip_code, contact_phone, emergency_phone
FROM msds_main
WHERE company_name LIKE '%高纯%' OR company_address LIKE '%高纯%' OR contact_phone LIKE '%123-456789%' OR emergency_phone LIKE '%123-456789%' OR zip_code LIKE '%高纯%';
SELECT COUNT(*) AS total_with_company FROM msds_main WHERE company_name IS NOT NULL AND company_name<>'';
SELECT COUNT(*) AS total_with_addr FROM msds_main WHERE company_address IS NOT NULL AND company_address<>'';
SELECT COUNT(*) AS total_with_phone FROM msds_main WHERE contact_phone IS NOT NULL AND contact_phone<>'';
SELECT COUNT(*) AS total_with_emerg FROM msds_main WHERE emergency_phone IS NOT NULL AND emergency_phone<>'';
