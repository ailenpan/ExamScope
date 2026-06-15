CREATE TABLE IF NOT EXISTS major_score_line (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  dept_id BIGINT NULL,
  major_catalog_id BIGINT NOT NULL,
  research_direction_id BIGINT NULL,
  year INT NOT NULL,
  total_score DECIMAL(6,2) DEFAULT 0,
  politics_score DECIMAL(6,2) DEFAULT 0,
  foreign_lang_score DECIMAL(6,2) DEFAULT 0,
  major_subject1_score DECIMAL(6,2) DEFAULT 0,
  major_subject2_score DECIMAL(6,2) DEFAULT 0,
  score_type VARCHAR(50) DEFAULT '复试线',
  remarks TEXT NULL,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_major_score_line_school (school_id),
  KEY idx_major_score_line_major (major_catalog_id),
  KEY idx_major_score_line_direction (research_direction_id),
  KEY idx_major_score_line_lookup (school_id, dept_id, major_catalog_id, research_direction_id, year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO major_score_line (
  school_id,
  dept_id,
  major_catalog_id,
  research_direction_id,
  year,
  total_score,
  score_type,
  remarks
)
SELECT
  mc.school_id,
  mc.dept_id,
  fs.major_catalog_id,
  fs.research_direction_id,
  COALESCE(mc.year, YEAR(CURRENT_DATE)),
  fs.min_score,
  '录取最低分',
  fs.remarks
FROM first_choice_stats fs
JOIN major_catalog mc ON mc.id = fs.major_catalog_id
WHERE fs.min_score IS NOT NULL AND fs.min_score > 0
  AND NOT EXISTS (
    SELECT 1
    FROM major_score_line msl
    WHERE msl.major_catalog_id = fs.major_catalog_id
      AND (
        (msl.research_direction_id IS NULL AND fs.research_direction_id IS NULL)
        OR msl.research_direction_id = fs.research_direction_id
      )
      AND msl.year = COALESCE(mc.year, YEAR(CURRENT_DATE))
  );
