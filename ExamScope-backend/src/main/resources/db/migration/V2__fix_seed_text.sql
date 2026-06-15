ALTER TABLE school_subject
  MODIFY degree_type VARCHAR(30) DEFAULT '学术型硕士';

ALTER TABLE major_catalog
  MODIFY study_type VARCHAR(50) DEFAULT '全日制',
  MODIFY exam_type VARCHAR(50) DEFAULT '统考';

ALTER TABLE admission_list
  MODIFY candidate_type VARCHAR(50) DEFAULT '一志愿';

UPDATE school
SET school_name = '郑州大学',
    region = '河南',
    school_category = '综合类',
    level_tags = '211 双一流',
    school_type_text = '211 双一流 综合类'
WHERE id = 1;

UPDATE school
SET school_name = '上海第二工业大学',
    region = '上海',
    school_category = '理工类',
    level_tags = '普通院校',
    school_type_text = '普通院校 理工类'
WHERE id = 2;

UPDATE school_profile
SET short_name = '郑大',
    intro = '郑州大学是河南省重点建设高校，研究生招生专业覆盖多个学科门类。后台可继续维护简介、官网、联系方式和媒体资料。'
WHERE school_id = 1;

UPDATE school_profile
SET short_name = '二工大',
    intro = '上海第二工业大学以工科应用型人才培养见长，适合在后台补充专业目录、考情统计和调剂信息。'
WHERE school_id = 2;

UPDATE school_ranking
SET ranking_name = '软科综合'
WHERE school_id = 1 AND sort_order = 1;

UPDATE school_ranking
SET ranking_name = '校友会综合'
WHERE school_id = 1 AND sort_order = 2;

UPDATE school_profile_fact
SET fact_label = '建校时间',
    unit = '年'
WHERE school_id = 1 AND fact_key = 'founded_year';

UPDATE school_profile_fact
SET fact_label = '硕士点',
    unit = '个'
WHERE school_id = 1 AND fact_key = 'master_points';

UPDATE school_profile_fact
SET fact_label = '博士点',
    unit = '个'
WHERE school_id = 1 AND fact_key = 'doctor_points';

UPDATE school_campus_address
SET campus_name = '主校区',
    address = '郑州市科学大道100号'
WHERE school_id = 1;

UPDATE school_subject
SET degree_type = '学术型硕士',
    subject_name = '计算机科学与技术',
    doctoral_flag = '有'
WHERE school_id = 1 AND subject_code = '0812';

UPDATE school_subject
SET degree_type = '专业型硕士',
    subject_name = '电子信息',
    doctoral_flag = '有'
WHERE school_id = 1 AND subject_code = '0854';

UPDATE department
SET dept_name = '计算机与人工智能学院'
WHERE id = 1;

UPDATE department
SET dept_name = '信息工程学院'
WHERE id = 2;

UPDATE major_category
SET name = '工学'
WHERE code = '08';

UPDATE major_category
SET name = '计算机科学与技术',
    degree_type = '学术型硕士'
WHERE code = '0812';

UPDATE major_category
SET name = '电子信息',
    degree_type = '专业型硕士'
WHERE code = '0854';

UPDATE major_catalog
SET major_name = '计算机科学与技术',
    study_type = '全日制',
    research_dir = '不区分研究方向',
    politics = '101思想政治理论',
    foreign_lang = '201英语一',
    major_subject1 = '301数学一',
    major_subject2 = '408计算机学科专业基础',
    exam_type = '统考',
    reference_books = '以院校最新考试大纲为准。',
    remarks = '后台可维护招生计划备注。'
WHERE id = 101;

UPDATE major_catalog
SET major_name = '电子信息',
    study_type = '全日制',
    research_dir = '不区分研究方向',
    politics = '101思想政治理论',
    foreign_lang = '204英语二',
    major_subject1 = '302数学二',
    major_subject2 = '408计算机学科专业基础',
    exam_type = '统考',
    reference_books = '以院校最新考试大纲为准。'
WHERE id = 102;

UPDATE first_choice_stats
SET remarks = '示例考情，可在后台维护真实统计。'
WHERE major_catalog_id = 101;

UPDATE retest_score_stats
SET remarks = '复试统计由后台维护。'
WHERE major_catalog_id = 101;

UPDATE retest_list
SET candidate_name = '考生F'
WHERE candidate_name IS NOT NULL;

UPDATE admission_list
SET candidate_name = CASE id WHEN 1 THEN '考生A' WHEN 2 THEN '考生B' ELSE candidate_name END,
    candidate_type = '一志愿'
WHERE school_id = 1;

UPDATE adjustment_notice
SET title = '电子信息调剂信息维护样例',
    content = '调剂信息由管理端维护，用户端实时读取。',
    study_type = '全日制/非全日制'
WHERE id = 1;

UPDATE home_banner
SET title = '考研视界',
    subtitle = '从院校概况到专业考情，一站式辅助择校'
WHERE id = 1;

UPDATE home_action_card
SET title = CASE id
      WHEN 1 THEN '查专业'
      WHEN 2 THEN '查院校'
      WHEN 3 THEN 'AI择校'
      WHEN 4 THEN '择校报告'
      ELSE title
    END,
    subtitle = CASE id
      WHEN 1 THEN '按学科门类筛专业'
      WHEN 2 THEN '院校资料与考情'
      WHEN 3 THEN '输入分数生成建议'
      WHEN 4 THEN '胜率和风险分析'
      ELSE subtitle
    END
WHERE id IN (1, 2, 3, 4);

UPDATE home_ranking_item
SET title = '郑州大学',
    subtitle = '河南 · 211 双一流',
    metric_label = '热度'
WHERE ranking_type = 'school';

UPDATE home_ranking_item
SET title = '计算机科学与技术',
    subtitle = '081200 · 学术型硕士',
    metric_label = '招生人数'
WHERE ranking_type = 'major';

UPDATE notice
SET title = '后台管理已接入',
    summary = '管理端维护后，用户端首页和详情会同步展示。',
    content = '第一阶段以手动维护数据为主。'
WHERE id = 1;

UPDATE admin_user
SET real_name = '系统管理员'
WHERE username = 'admin';
