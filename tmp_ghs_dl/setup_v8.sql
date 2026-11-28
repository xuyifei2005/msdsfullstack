CREATE DATABASE IF NOT EXISTS msds_v8_bak;
USE msds_v8_bak;
DROP TABLE IF EXISTS msds_label_element;
CREATE TABLE msds_label_element LIKE msds_dev.msds_label_element;
