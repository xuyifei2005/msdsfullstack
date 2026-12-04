SELECT id, company_name, company_address, IFNULL(zip_code,''), contact_phone, emergency_phone
FROM msds_main WHERE company_name='高纯化工有限公司' OR company_address LIKE '江苏省南京市化工园区创新路168号'
ORDER BY id;