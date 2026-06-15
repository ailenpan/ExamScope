CREATE TABLE IF NOT EXISTS major_research_direction (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  dept_id BIGINT NULL,
  major_catalog_id BIGINT NOT NULL,
  year INT NULL,
  research_dir VARCHAR(200) DEFAULT '',
  enrollment_num INT NULL,
  exam_type VARCHAR(50) DEFAULT '',
  politics VARCHAR(100) DEFAULT '',
  foreign_lang VARCHAR(100) DEFAULT '',
  major_subject1 VARCHAR(100) DEFAULT '',
  major_subject2 VARCHAR(100) DEFAULT '',
  reference_books TEXT NULL,
  remarks TEXT NULL,
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_major_direction_school (school_id),
  KEY idx_major_direction_major (major_catalog_id),
  KEY idx_major_direction_lookup (school_id, dept_id, year, major_catalog_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO major_research_direction (
  school_id,
  dept_id,
  major_catalog_id,
  year,
  research_dir,
  enrollment_num,
  exam_type,
  politics,
  foreign_lang,
  major_subject1,
  major_subject2,
  reference_books,
  remarks,
  sort_order,
  enabled
)
SELECT
  school_id,
  dept_id,
  id,
  year,
  CASE WHEN research_dir IS NULL OR research_dir = '' THEN '不区分研究方向' ELSE research_dir END,
  enrollment_num,
  exam_type,
  politics,
  foreign_lang,
  major_subject1,
  major_subject2,
  reference_books,
  remarks,
  0,
  enabled
FROM major_catalog
WHERE deleted = 0;

ALTER TABLE enrollment_plan
  ADD COLUMN research_direction_id BIGINT NULL AFTER major_catalog_id,
  ADD KEY idx_enrollment_plan_direction (research_direction_id),
  DROP INDEX uk_enrollment_plan_major_year,
  ADD UNIQUE KEY uk_enrollment_plan_direction_year (major_catalog_id, research_direction_id, year, study_type);

ALTER TABLE first_choice_stats
  ADD COLUMN research_direction_id BIGINT NULL AFTER major_catalog_id,
  ADD KEY idx_first_choice_direction (research_direction_id),
  DROP INDEX uk_first_choice_major,
  ADD UNIQUE KEY uk_first_choice_direction (major_catalog_id, research_direction_id);

ALTER TABLE adjustment_stats
  ADD COLUMN research_direction_id BIGINT NULL AFTER major_catalog_id,
  ADD KEY idx_adjustment_direction (research_direction_id),
  DROP INDEX uk_adjustment_major,
  ADD UNIQUE KEY uk_adjustment_direction (major_catalog_id, research_direction_id);

ALTER TABLE retest_score_stats
  ADD COLUMN research_direction_id BIGINT NULL AFTER major_catalog_id,
  ADD KEY idx_retest_stats_direction (research_direction_id),
  DROP INDEX uk_retest_major,
  ADD UNIQUE KEY uk_retest_direction (major_catalog_id, research_direction_id);

ALTER TABLE retest_list
  ADD COLUMN research_direction_id BIGINT NULL AFTER major_catalog_id,
  ADD KEY idx_retest_list_direction (research_direction_id);

ALTER TABLE admission_list
  ADD COLUMN research_direction_id BIGINT NULL AFTER major_catalog_id,
  ADD KEY idx_admission_list_direction (research_direction_id);

ALTER TABLE adjustment_notice
  ADD COLUMN research_direction_id BIGINT NULL AFTER major_catalog_id,
  ADD KEY idx_adjustment_notice_direction (research_direction_id);

UPDATE enrollment_plan ep
JOIN major_research_direction mrd ON mrd.major_catalog_id = ep.major_catalog_id AND mrd.sort_order = 0 AND mrd.deleted = 0
SET ep.research_direction_id = mrd.id
WHERE ep.research_direction_id IS NULL;

UPDATE first_choice_stats fs
JOIN major_research_direction mrd ON mrd.major_catalog_id = fs.major_catalog_id AND mrd.sort_order = 0 AND mrd.deleted = 0
SET fs.research_direction_id = mrd.id
WHERE fs.research_direction_id IS NULL;

UPDATE adjustment_stats ast
JOIN major_research_direction mrd ON mrd.major_catalog_id = ast.major_catalog_id AND mrd.sort_order = 0 AND mrd.deleted = 0
SET ast.research_direction_id = mrd.id
WHERE ast.research_direction_id IS NULL;

UPDATE retest_score_stats rs
JOIN major_research_direction mrd ON mrd.major_catalog_id = rs.major_catalog_id AND mrd.sort_order = 0 AND mrd.deleted = 0
SET rs.research_direction_id = mrd.id
WHERE rs.research_direction_id IS NULL;

UPDATE retest_list rl
JOIN major_research_direction mrd ON mrd.major_catalog_id = rl.major_catalog_id AND mrd.sort_order = 0 AND mrd.deleted = 0
SET rl.research_direction_id = mrd.id
WHERE rl.research_direction_id IS NULL;

UPDATE admission_list al
JOIN major_research_direction mrd ON mrd.major_catalog_id = al.major_catalog_id AND mrd.sort_order = 0 AND mrd.deleted = 0
SET al.research_direction_id = mrd.id
WHERE al.research_direction_id IS NULL;

UPDATE adjustment_notice an
JOIN major_research_direction mrd ON mrd.major_catalog_id = an.major_catalog_id AND mrd.sort_order = 0 AND mrd.deleted = 0
SET an.research_direction_id = mrd.id
WHERE an.research_direction_id IS NULL AND an.major_catalog_id IS NOT NULL;
