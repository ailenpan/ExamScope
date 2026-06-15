CREATE TABLE IF NOT EXISTS school (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_code VARCHAR(20) NOT NULL,
  school_name VARCHAR(100) NOT NULL,
  region VARCHAR(50) DEFAULT '',
  school_category VARCHAR(50) DEFAULT '',
  level_tags VARCHAR(100) DEFAULT '',
  school_type_text VARCHAR(120) DEFAULT '',
  major_count INT DEFAULT 0,
  enroll_count INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_school_code (school_code),
  KEY idx_school_region (region),
  KEY idx_school_enabled (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS school_profile (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  short_name VARCHAR(50) DEFAULT '',
  english_name VARCHAR(100) DEFAULT '',
  logo_url VARCHAR(255) DEFAULT '',
  cover_url VARCHAR(255) DEFAULT '',
  intro TEXT,
  contact_phone VARCHAR(50) DEFAULT '',
  official_website VARCHAR(255) DEFAULT '',
  graduate_admission_url VARCHAR(255) DEFAULT '',
  source_url VARCHAR(255) DEFAULT '',
  source_updated_at DATETIME NULL,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_profile_school (school_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS school_ranking (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  ranking_name VARCHAR(100) NOT NULL,
  ranking_value VARCHAR(50) NOT NULL,
  ranking_year INT NULL,
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_ranking_school (school_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS school_media (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  media_type VARCHAR(20) DEFAULT 'image',
  media_url VARCHAR(255) DEFAULT '',
  cover_url VARCHAR(255) DEFAULT '',
  title VARCHAR(100) DEFAULT '',
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_media_school (school_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS school_profile_fact (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  fact_key VARCHAR(50) DEFAULT '',
  fact_label VARCHAR(50) NOT NULL,
  fact_value VARCHAR(100) NOT NULL,
  unit VARCHAR(20) DEFAULT '',
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_fact_school (school_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS school_campus_address (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  campus_name VARCHAR(100) NOT NULL,
  address VARCHAR(255) NOT NULL,
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_address_school (school_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS school_subject (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  degree_type VARCHAR(30) DEFAULT '学术型硕士',
  subject_code VARCHAR(20) DEFAULT '',
  subject_name VARCHAR(100) NOT NULL,
  evaluation VARCHAR(20) DEFAULT '',
  doctoral_flag VARCHAR(20) DEFAULT '',
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_subject_school (school_id, degree_type, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS department (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  dept_code VARCHAR(20) DEFAULT '',
  dept_name VARCHAR(100) NOT NULL,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_department_school (school_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS major_category (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(20) NOT NULL,
  name VARCHAR(100) NOT NULL,
  degree_type VARCHAR(30) DEFAULT '',
  parent_code VARCHAR(20) DEFAULT '',
  level_num INT DEFAULT 1,
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_major_category_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS major_catalog (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  year INT DEFAULT 2026,
  school_id BIGINT NOT NULL,
  dept_id BIGINT NULL,
  major_code VARCHAR(20) NOT NULL,
  major_name VARCHAR(100) NOT NULL,
  major_direction VARCHAR(150) DEFAULT '',
  study_type VARCHAR(50) DEFAULT '全日制',
  research_dir VARCHAR(255) DEFAULT '',
  enrollment_num INT DEFAULT 0,
  exam_type VARCHAR(50) DEFAULT '统考',
  politics VARCHAR(100) DEFAULT '',
  foreign_lang VARCHAR(100) DEFAULT '',
  major_subject1 VARCHAR(100) DEFAULT '',
  major_subject2 VARCHAR(100) DEFAULT '',
  military_plan TINYINT DEFAULT 0,
  minority_plan TINYINT DEFAULT 0,
  reference_books TEXT,
  remarks TEXT,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_major_school (school_id, dept_id),
  KEY idx_major_code (major_code),
  KEY idx_major_year_school (year, school_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS first_choice_stats (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  major_catalog_id BIGINT NOT NULL,
  apply_count INT DEFAULT 0,
  first_choice_num INT DEFAULT 0,
  adjustment_num INT DEFAULT 0,
  max_score DECIMAL(6,2) DEFAULT 0,
  min_score DECIMAL(6,2) DEFAULT 0,
  avg_score DECIMAL(6,2) DEFAULT 0,
  remarks TEXT,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_first_choice_major (major_catalog_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS adjustment_stats (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  major_catalog_id BIGINT NOT NULL,
  adj_admission_num INT DEFAULT 0,
  adj_max_score DECIMAL(6,2) DEFAULT 0,
  adj_min_score DECIMAL(6,2) DEFAULT 0,
  adj_avg_score DECIMAL(6,2) DEFAULT 0,
  remarks TEXT,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_adjustment_major (major_catalog_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS retest_score_stats (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  major_catalog_id BIGINT NOT NULL,
  retest_people_count INT DEFAULT 0,
  avg_politics_mgt DECIMAL(6,2) DEFAULT 0,
  avg_foreign_lang DECIMAL(6,2) DEFAULT 0,
  avg_major_subject1 DECIMAL(6,2) DEFAULT 0,
  avg_major_subject2 DECIMAL(6,2) DEFAULT 0,
  max_score DECIMAL(6,2) DEFAULT 0,
  min_score DECIMAL(6,2) DEFAULT 0,
  remarks TEXT,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_retest_major (major_catalog_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS retest_list (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  major_catalog_id BIGINT NOT NULL,
  candidate_no VARCHAR(30) DEFAULT '',
  candidate_name VARCHAR(50) DEFAULT '',
  politics_mgt DECIMAL(6,2) DEFAULT 0,
  foreign_lang DECIMAL(6,2) DEFAULT 0,
  major_subject1 DECIMAL(6,2) DEFAULT 0,
  major_subject2 DECIMAL(6,2) DEFAULT 0,
  preliminary_score DECIMAL(6,2) DEFAULT 0,
  special_plan VARCHAR(50) DEFAULT '',
  remarks TEXT,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_retest_school (school_id),
  KEY idx_retest_major (major_catalog_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS admission_list (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  major_catalog_id BIGINT NOT NULL,
  candidate_no VARCHAR(30) DEFAULT '',
  candidate_name VARCHAR(50) DEFAULT '',
  preliminary_score DECIMAL(6,2) DEFAULT 0,
  special_plan VARCHAR(50) DEFAULT '',
  remarks TEXT,
  candidate_type VARCHAR(50) DEFAULT '一志愿',
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_admission_school (school_id),
  KEY idx_admission_major (major_catalog_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS adjustment_notice (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  school_id BIGINT NOT NULL,
  major_catalog_id BIGINT NULL,
  title VARCHAR(150) NOT NULL,
  content TEXT,
  quota INT DEFAULT 0,
  min_score DECIMAL(6,2) DEFAULT 0,
  study_type VARCHAR(50) DEFAULT '',
  published TINYINT DEFAULT 1,
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_adjustment_notice_school (school_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS home_banner (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(100) NOT NULL,
  subtitle VARCHAR(255) DEFAULT '',
  image_url VARCHAR(255) DEFAULT '',
  link_target VARCHAR(255) DEFAULT '',
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS home_action_card (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(100) NOT NULL,
  subtitle VARCHAR(255) DEFAULT '',
  theme_color VARCHAR(20) DEFAULT '#E8FBEF',
  link_target VARCHAR(255) DEFAULT '',
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS home_ranking_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  ranking_type VARCHAR(30) NOT NULL,
  title VARCHAR(100) NOT NULL,
  subtitle VARCHAR(255) DEFAULT '',
  metric_label VARCHAR(50) DEFAULT '',
  metric_value VARCHAR(50) DEFAULT '',
  target_id BIGINT NULL,
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_home_ranking_type (ranking_type, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notice (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(150) NOT NULL,
  summary VARCHAR(255) DEFAULT '',
  content TEXT,
  sort_order INT DEFAULT 0,
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS admin_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  real_name VARCHAR(50) DEFAULT '',
  role VARCHAR(20) DEFAULT 'ADMIN',
  status VARCHAR(20) DEFAULT 'ACTIVE',
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_admin_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS app_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  openid VARCHAR(64) DEFAULT '',
  nickname VARCHAR(50) DEFAULT '',
  avatar_url VARCHAR(255) DEFAULT '',
  prelim_politics DECIMAL(6,2) DEFAULT 0,
  prelim_english DECIMAL(6,2) DEFAULT 0,
  prelim_math DECIMAL(6,2) DEFAULT 0,
  prelim_major DECIMAL(6,2) DEFAULT 0,
  status VARCHAR(20) DEFAULT 'ACTIVE',
  enabled TINYINT DEFAULT 1,
  deleted TINYINT DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_app_user_openid (openid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO school (id, school_code, school_name, region, school_category, level_tags, school_type_text, major_count, enroll_count)
VALUES
  (1, '10459', '郑州大学', '河南', '综合类', '211 双一流', '211 双一流 综合类', 12, 420),
  (2, '12044', '上海第二工业大学', '上海', '理工类', '普通院校', '普通院校 理工类', 4, 96)
ON DUPLICATE KEY UPDATE school_name = VALUES(school_name);

INSERT INTO school_profile (school_id, short_name, english_name, logo_url, cover_url, intro, contact_phone, official_website, graduate_admission_url)
VALUES
  (1, '郑大', 'ZZU', '/static/logo.png', '', '郑州大学是河南省重点建设高校，研究生招生专业覆盖多个学科门类。后台可继续维护简介、官网、联系方式和媒体资料。', '0371-67781111', 'https://www.zzu.edu.cn', 'https://gs.zzu.edu.cn'),
  (2, '二工大', 'SSPU', '/static/logo.png', '', '上海第二工业大学以工科应用型人才培养见长，适合在后台补充专业目录、考情统计和调剂信息。', '', 'https://www.sspu.edu.cn', '')
ON DUPLICATE KEY UPDATE intro = VALUES(intro);

INSERT INTO school_ranking (school_id, ranking_name, ranking_value, ranking_year, sort_order)
VALUES (1, '软科综合', '50', 2026, 1), (1, '校友会综合', '57', 2026, 2)
ON DUPLICATE KEY UPDATE ranking_value = VALUES(ranking_value);

INSERT INTO school_profile_fact (school_id, fact_key, fact_label, fact_value, unit, sort_order)
VALUES
  (1, 'founded_year', '建校时间', '1956', '年', 1),
  (1, 'master_points', '硕士点', '60', '个', 2),
  (1, 'doctor_points', '博士点', '36', '个', 3)
ON DUPLICATE KEY UPDATE fact_value = VALUES(fact_value);

INSERT INTO school_campus_address (school_id, campus_name, address, sort_order)
VALUES (1, '主校区', '郑州市科学大道100号', 1)
ON DUPLICATE KEY UPDATE address = VALUES(address);

INSERT INTO school_subject (school_id, degree_type, subject_code, subject_name, evaluation, doctoral_flag, sort_order)
VALUES
  (1, '学术型硕士', '0812', '计算机科学与技术', 'B', '有', 1),
  (1, '专业型硕士', '0854', '电子信息', '-', '有', 2)
ON DUPLICATE KEY UPDATE evaluation = VALUES(evaluation);

INSERT INTO department (id, school_id, dept_code, dept_name)
VALUES (1, 1, '001', '计算机与人工智能学院'), (2, 1, '002', '信息工程学院')
ON DUPLICATE KEY UPDATE dept_name = VALUES(dept_name);

INSERT INTO major_category (code, name, degree_type, parent_code, level_num, sort_order)
VALUES
  ('08', '工学', '', '', 1, 1),
  ('0812', '计算机科学与技术', '学术型硕士', '08', 2, 2),
  ('0854', '电子信息', '专业型硕士', '08', 2, 3)
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO major_catalog (id, year, school_id, dept_id, major_code, major_name, study_type, research_dir, enrollment_num, politics, foreign_lang, major_subject1, major_subject2, reference_books, remarks)
VALUES
  (101, 2026, 1, 1, '081200', '计算机科学与技术', '全日制', '不区分研究方向', 48, '101思想政治理论', '201英语一', '301数学一', '408计算机学科专业基础', '以院校最新考试大纲为准。', '后台可维护招生计划备注。'),
  (102, 2026, 1, 2, '085400', '电子信息', '全日制', '不区分研究方向', 86, '101思想政治理论', '204英语二', '302数学二', '408计算机学科专业基础', '以院校最新考试大纲为准。', '')
ON DUPLICATE KEY UPDATE enrollment_num = VALUES(enrollment_num);

INSERT INTO first_choice_stats (major_catalog_id, apply_count, first_choice_num, adjustment_num, max_score, min_score, avg_score, remarks)
VALUES (101, 420, 48, 0, 410, 335, 362, '示例考情，可在后台维护真实统计。')
ON DUPLICATE KEY UPDATE min_score = VALUES(min_score);

INSERT INTO retest_score_stats (major_catalog_id, retest_people_count, max_score, min_score, remarks)
VALUES (101, 72, 410, 335, '复试统计由后台维护。')
ON DUPLICATE KEY UPDATE retest_people_count = VALUES(retest_people_count);

INSERT INTO admission_list (school_id, major_catalog_id, candidate_no, candidate_name, preliminary_score, candidate_type)
VALUES (1, 101, '10459****001', '考生A', 410, '一志愿'), (1, 101, '10459****002', '考生B', 398, '一志愿');

INSERT INTO retest_list (school_id, major_catalog_id, candidate_no, candidate_name, preliminary_score)
VALUES (1, 101, '10459****006', '考生F', 350);

INSERT INTO adjustment_notice (school_id, major_catalog_id, title, content, quota, min_score, study_type, sort_order)
VALUES (1, 102, '电子信息调剂信息维护样例', '调剂信息由管理端维护，用户端实时读取。', 12, 315, '全日制/非全日制', 1);

INSERT INTO home_banner (title, subtitle, image_url, link_target, sort_order)
VALUES ('考研视界', '从院校概况到专业考情，一站式辅助择校', '', '/pages/schools/list', 1);

INSERT INTO home_action_card (title, subtitle, theme_color, link_target, sort_order)
VALUES
  ('查专业', '按学科门类筛专业', '#DFF7FF', '/pages/majors/list', 1),
  ('查院校', '院校资料与考情', '#E8F1FF', '/pages/schools/list', 2),
  ('AI择校', '输入分数生成建议', '#E8FBEF', '/pages/ai/index', 3),
  ('择校报告', '胜率和风险分析', '#FFE9EA', '/pages/report/index', 4);

INSERT INTO home_ranking_item (ranking_type, title, subtitle, metric_label, metric_value, target_id, sort_order)
VALUES
  ('school', '郑州大学', '河南 · 211 双一流', '热度', '98', 1, 1),
  ('major', '计算机科学与技术', '081200 · 学术型硕士', '招生人数', '48', 101, 1);

INSERT INTO notice (title, summary, content, sort_order)
VALUES ('后台管理已接入', '管理端维护后，用户端首页和详情会同步展示。', '第一阶段以手动维护数据为主。', 1);

INSERT INTO admin_user (username, password_hash, real_name, role, status)
VALUES ('admin', 'sha256$examscope$aff11fccc213d2a3e7fad57c1e5c8b7e97c6aef36bb03c724f3801ebd92d8f15', '系统管理员', 'ADMIN', 'ACTIVE')
ON DUPLICATE KEY UPDATE real_name = VALUES(real_name);
