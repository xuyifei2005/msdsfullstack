USE msds_dev;
SELECT zip_code, COUNT(*) AS cnt FROM msds_main GROUP BY zip_code ORDER BY cnt DESC LIMIT 5;
