UPDATE msds_dev.msds_label_element SET rule_version = 'GB15258-2009.v8' WHERE rule_version = 'GB15258-2009.v9';
SELECT rule_version, COUNT(*) c FROM msds_dev.msds_label_element GROUP BY rule_version;
