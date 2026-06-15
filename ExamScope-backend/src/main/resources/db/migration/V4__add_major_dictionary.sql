CREATE TABLE IF NOT EXISTS major_dictionary (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  major_code VARCHAR(20) NOT NULL,
  major_name VARCHAR(100) NOT NULL,
  degree_type VARCHAR(30) DEFAULT '',
  category_code VARCHAR(20) DEFAULT '',
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_major_dictionary_code (major_code),
  KEY idx_major_dictionary_category (category_code, degree_type, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO major_dictionary (major_code, major_name, degree_type, category_code, sort_order, enabled)
SELECT
  major_code,
  MIN(major_name),
  CASE
    WHEN LEFT(major_code, 4) IN ('0151','0251','0252','0253','0254','0255','0256','0351','0352','0353','0354','0451','0452','0453','0454','0551','0552','0553','0651','0851','0853','0854','0855','0856','0857','0858','0859','0860','0861','0951','0952','0953','0954','1051','1052','1053','1054','1055','1056','1057','1151','1251','1252','1253','1254','1255','1256','1352','1353','1354','1355','1356','1357','1451','1452')
      THEN '专业型硕士'
    ELSE '学术型硕士'
  END,
  CASE
    WHEN LENGTH(major_code) >= 4 THEN LEFT(major_code, 4)
    WHEN LENGTH(major_code) >= 2 THEN LEFT(major_code, 2)
    ELSE major_code
  END,
  MIN(id),
  MAX(enabled)
FROM major_catalog
WHERE major_code IS NOT NULL AND major_code <> ''
GROUP BY major_code
ON DUPLICATE KEY UPDATE
  major_name = VALUES(major_name),
  degree_type = VALUES(degree_type),
  category_code = VALUES(category_code),
  enabled = VALUES(enabled);

ALTER TABLE major_catalog
  ADD COLUMN major_dictionary_id BIGINT NULL AFTER dept_id,
  ADD KEY idx_major_catalog_dictionary (major_dictionary_id),
  ADD KEY idx_major_catalog_lookup (school_id, dept_id, year, major_dictionary_id),
  ADD CONSTRAINT fk_major_catalog_dictionary FOREIGN KEY (major_dictionary_id) REFERENCES major_dictionary(id);

UPDATE major_catalog mc
JOIN major_dictionary md ON md.major_code = mc.major_code
SET mc.major_dictionary_id = md.id
WHERE mc.major_dictionary_id IS NULL;

ALTER TABLE major_catalog
  ADD UNIQUE KEY uk_major_catalog_offering (school_id, dept_id, year, major_dictionary_id, study_type);
