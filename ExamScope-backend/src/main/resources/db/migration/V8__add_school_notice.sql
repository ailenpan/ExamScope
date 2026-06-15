CREATE TABLE IF NOT EXISTS school_notice (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  title VARCHAR(150) NOT NULL,
  summary VARCHAR(255) DEFAULT '',
  content TEXT,
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_school_notice_school (school_id),
  KEY idx_school_notice_sort (school_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
