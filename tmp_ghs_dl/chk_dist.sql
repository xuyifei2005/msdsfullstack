SELECT company_name, COUNT(*) c FROM msds_main GROUP BY company_name ORDER BY c DESC LIMIT 15;
SELECT company_address, COUNT(*) c FROM msds_main GROUP BY company_address ORDER BY c DESC LIMIT 15;
SELECT contact_phone, COUNT(*) c FROM msds_main GROUP BY contact_phone ORDER BY c DESC LIMIT 10;
SELECT emergency_phone, COUNT(*) c FROM msds_main GROUP BY emergency_phone ORDER BY c DESC LIMIT 10;
SELECT MIN(update_time) mn, MAX(update_time) mx, COUNT(DISTINCT DATE(update_time)) d FROM msds_main;
SELECT DATE(update_time) d, COUNT(*) c FROM msds_main GROUP BY d ORDER BY d DESC LIMIT 10;
