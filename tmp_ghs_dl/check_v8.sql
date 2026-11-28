USE msds_v8_bak;
SELECT COUNT(*) AS v8_rows FROM msds_label_element;
SELECT signal_word, COUNT(*) c FROM msds_label_element GROUP BY signal_word;
