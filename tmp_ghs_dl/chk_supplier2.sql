SELECT 'SUPPLIER' AS src, id, supplier_name, address, zip_code, phone, emergency_phone, is_default, is_active, create_time, update_time FROM msds_label_supplier ORDER BY id;
SELECT 'MAIN' AS src, id, product_name, manufacturer, manufacturer_address, zip_code, contact_phone, emergency_phone FROM msds_main WHERE id IN (3057,4777,3021);
