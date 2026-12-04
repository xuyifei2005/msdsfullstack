SELECT 'SUPPLIER_ALL' AS src, id, supplier_name, supplier_address, postal_code, contact_phone, emergency_phone, create_time, update_time
FROM msds_label_supplier ORDER BY id;
SELECT 'MAIN_3057' AS src, id, product_name, manufacturer, manufacturer_address, postal_code, contact_phone, emergency_phone, emergency_contact
FROM msds_main WHERE id IN (3057,4777,3021);
