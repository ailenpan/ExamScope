CREATE TABLE IF NOT EXISTS enrollment_plan (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  dept_id BIGINT NULL,
  major_catalog_id BIGINT NOT NULL,
  year INT DEFAULT 2026,
  plan_total INT DEFAULT 0,
  recommend_exempt_num INT DEFAULT 0,
  unified_exam_num INT DEFAULT 0,
  study_type VARCHAR(50) DEFAULT '',
  duration_years DECIMAL(4,1) DEFAULT 0,
  tuition DECIMAL(10,2) DEFAULT 0,
  remarks TEXT,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_enrollment_plan_school (school_id),
  KEY idx_enrollment_plan_dept (dept_id),
  KEY idx_enrollment_plan_major (major_catalog_id),
  UNIQUE KEY uk_enrollment_plan_major_year (major_catalog_id, year, study_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO enrollment_plan (school_id, dept_id, major_catalog_id, year, plan_total, recommend_exempt_num, unified_exam_num, study_type, duration_years, tuition, remarks)
SELECT school_id, dept_id, id, year, enrollment_num, 0, enrollment_num, study_type, 3.0, 8000.00, remarks
FROM major_catalog
WHERE enrollment_num > 0
ON DUPLICATE KEY UPDATE plan_total = VALUES(plan_total);
