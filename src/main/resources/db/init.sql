CREATE DATABASE IF NOT EXISTS zyzstp_cloud
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE zyzstp_cloud;

CREATE TABLE IF NOT EXISTS user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码(加密)',
    role VARCHAR(20) NOT NULL DEFAULT 'STUDENT' COMMENT '角色:SUPER_ADMIN/ADMIN/DOCTOR/TEACHER/STUDENT',
    real_name VARCHAR(50) DEFAULT NULL COMMENT '真实姓名',
    phone VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    email VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    avatar VARCHAR(200) DEFAULT NULL COMMENT '头像URL',
    enabled TINYINT DEFAULT 1 COMMENT '是否启用(0=禁用,1=启用)',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_role (role),
    INDEX idx_enabled (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS symptom (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '症状ID',
    symptom_code VARCHAR(50) NOT NULL UNIQUE COMMENT '症状编码',
    symptom_name VARCHAR(100) NOT NULL COMMENT '症状名称',
    symptom_type VARCHAR(50) DEFAULT NULL COMMENT '症状分类',
    description VARCHAR(500) DEFAULT NULL COMMENT '症状描述',
    question_text VARCHAR(500) DEFAULT NULL COMMENT '问诊话术',
    is_common TINYINT DEFAULT 0 COMMENT '是否常用症状',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_type (symptom_type),
    INDEX idx_common (is_common)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='症状表';

CREATE TABLE IF NOT EXISTS syndrome (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '证型ID',
    syndrome_code VARCHAR(50) NOT NULL UNIQUE COMMENT '证型编码',
    syndrome_name VARCHAR(100) NOT NULL COMMENT '证型名称',
    syndrome_type VARCHAR(50) DEFAULT NULL COMMENT '证型分类',
    description TEXT COMMENT '证型定义与解释',
    treatment TEXT COMMENT '治则治法',
    prescription TEXT COMMENT '代表方剂',
    common_patterns VARCHAR(500) DEFAULT NULL COMMENT '常见证型组合',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_type (syndrome_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='证型表';

CREATE TABLE IF NOT EXISTS syndrome_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '规则ID',
    symptom_id BIGINT NOT NULL COMMENT '症状ID',
    syndrome_id BIGINT NOT NULL COMMENT '证型ID',
    weight DECIMAL(5,2) NOT NULL DEFAULT 0.00 COMMENT '关联权重',
    evidence_type VARCHAR(20) DEFAULT 'main' COMMENT '证据类型',
    is_required TINYINT DEFAULT 0 COMMENT '是否必需症状',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_symptom_syndrome (symptom_id, syndrome_id),
    INDEX idx_syndrome (syndrome_id),
    INDEX idx_weight (weight),
    CONSTRAINT syndrome_rule_ibfk_1 FOREIGN KEY (symptom_id) REFERENCES symptom(id) ON DELETE CASCADE,
    CONSTRAINT syndrome_rule_ibfk_2 FOREIGN KEY (syndrome_id) REFERENCES syndrome(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='证候规则表';

CREATE TABLE IF NOT EXISTS medical_case (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '医案ID',
    case_no VARCHAR(50) NOT NULL UNIQUE COMMENT '医案编号',
    patient_name VARCHAR(50) DEFAULT NULL COMMENT '患者姓名',
    patient_id_hash VARCHAR(64) DEFAULT NULL COMMENT '患者身份证哈希',
    patient_phone VARCHAR(50) DEFAULT NULL COMMENT '患者电话',
    patient_age INT DEFAULT NULL COMMENT '患者年龄',
    patient_gender VARCHAR(10) DEFAULT NULL COMMENT '患者性别',
    chief_complaint VARCHAR(500) DEFAULT NULL COMMENT '主诉',
    symptoms JSON DEFAULT NULL COMMENT '症状列表',
    diagnosis_result VARCHAR(100) DEFAULT NULL COMMENT '诊断结果',
    diagnosed_patterns JSON DEFAULT NULL COMMENT '所有推导出的证型列表',
    all_scores JSON DEFAULT NULL COMMENT '所有证素得分详情',
    treatment TEXT COMMENT '治则治法',
    prescription TEXT COMMENT '处方',
    doctor_id BIGINT DEFAULT NULL COMMENT '接诊医生ID',
    doctor_name VARCHAR(50) DEFAULT NULL COMMENT '接诊医生姓名',
    visit_time DATETIME DEFAULT NULL COMMENT '就诊时间',
    is_simulation TINYINT DEFAULT 0 COMMENT '是否为模拟病例',
    source_case_id BIGINT DEFAULT NULL COMMENT '来源医案ID',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_patient_hash (patient_id_hash),
    INDEX idx_doctor (doctor_id),
    INDEX idx_visit_time (visit_time),
    INDEX idx_simulation (is_simulation),
    CONSTRAINT medical_case_ibfk_1 FOREIGN KEY (doctor_id) REFERENCES user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医案表';

CREATE TABLE IF NOT EXISTS simulation_case (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '病例ID',
    case_code VARCHAR(50) NOT NULL UNIQUE COMMENT '病例编码',
    case_name VARCHAR(100) DEFAULT NULL COMMENT '病例名称',
    standard_pattern VARCHAR(100) DEFAULT NULL COMMENT '标准证型',
    standard_symptoms JSON DEFAULT NULL COMMENT '标准症状列表',
    patient_complaint VARCHAR(1000) DEFAULT NULL COMMENT '患者自述',
    difficulty INT DEFAULT 1 COMMENT '难度等级',
    category VARCHAR(50) DEFAULT NULL COMMENT '病例分类',
    tags VARCHAR(200) DEFAULT NULL COMMENT '标签',
    source_case_id BIGINT DEFAULT NULL COMMENT '来源真实医案ID',
    is_published TINYINT DEFAULT 0 COMMENT '是否发布',
    created_by BIGINT DEFAULT NULL COMMENT '创建人ID',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_pattern (standard_pattern),
    INDEX idx_difficulty (difficulty),
    INDEX idx_category (category),
    INDEX idx_published (is_published),
    CONSTRAINT simulation_case_ibfk_1 FOREIGN KEY (source_case_id) REFERENCES medical_case(id),
    CONSTRAINT simulation_case_ibfk_2 FOREIGN KEY (created_by) REFERENCES user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='虚拟病例表';

CREATE TABLE IF NOT EXISTS student_answer (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录ID',
    student_id BIGINT NOT NULL COMMENT '学生ID',
    case_id BIGINT NOT NULL COMMENT '病例ID',
    selected_symptoms JSON DEFAULT NULL COMMENT '学生选择的症状',
    selected_pattern VARCHAR(100) DEFAULT NULL COMMENT '学生选择的证型',
    score DECIMAL(5,2) DEFAULT NULL COMMENT '得分',
    is_correct TINYINT DEFAULT NULL COMMENT '是否正确',
    feedback TEXT COMMENT '系统反馈',
    diagnosis_result JSON DEFAULT NULL COMMENT '辨证结果详情',
    spend_time INT DEFAULT NULL COMMENT '答题耗时(秒)',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_student (student_id),
    INDEX idx_case (case_id),
    INDEX idx_correct (is_correct),
    CONSTRAINT student_answer_ibfk_1 FOREIGN KEY (student_id) REFERENCES user(id),
    CONSTRAINT student_answer_ibfk_2 FOREIGN KEY (case_id) REFERENCES simulation_case(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生答题记录表';

CREATE TABLE IF NOT EXISTS health_checkin (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录ID',
    patient_id VARCHAR(64) NOT NULL COMMENT '患者ID哈希',
    checkin_date DATE NOT NULL COMMENT '打卡日期',
    symptoms JSON DEFAULT NULL COMMENT '当天症状',
    primary_syndrome VARCHAR(100) DEFAULT NULL COMMENT '主要证型',
    severity_score DECIMAL(5,2) DEFAULT NULL COMMENT '严重度得分',
    all_scores JSON DEFAULT NULL COMMENT '所有证素得分',
    diagnosed_patterns JSON DEFAULT NULL COMMENT '推导出的证型',
    advice TEXT COMMENT '系统建议',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_patient_date (patient_id, checkin_date),
    INDEX idx_patient (patient_id),
    INDEX idx_date (checkin_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='健康打卡记录表';

CREATE TABLE IF NOT EXISTS dict_type (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '字典类型ID',
    code VARCHAR(50) NOT NULL UNIQUE COMMENT '字典编码',
    name VARCHAR(100) NOT NULL COMMENT '字典名称',
    description VARCHAR(500) DEFAULT NULL COMMENT '字典描述',
    status VARCHAR(20) DEFAULT 'enabled' COMMENT '状态',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典类型表';

CREATE TABLE IF NOT EXISTS dict_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '字典项ID',
    dict_code VARCHAR(50) NOT NULL COMMENT '所属字典编码',
    value VARCHAR(100) NOT NULL COMMENT '字典值',
    label VARCHAR(100) NOT NULL COMMENT '显示标签',
    sort INT DEFAULT 0 COMMENT '排序值',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_dict_code (dict_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典项表';

INSERT INTO user (username, password, role, real_name, enabled)
VALUES
('admin', 'admin123', 'SUPER_ADMIN', '系统管理员', 1),
('doctor', 'doctor123', 'DOCTOR', '张医生', 1),
('teacher', 'teacher123', 'TEACHER', '李老师', 1),
('student', 'student123', 'STUDENT', '王同学', 1)
ON DUPLICATE KEY UPDATE
    role = VALUES(role),
    real_name = VALUES(real_name),
    enabled = VALUES(enabled),
    update_time = CURRENT_TIMESTAMP;

INSERT INTO dict_type (code, name, description, status)
VALUES
('symptom_type', '症状类型', '维护望闻问切及寒热虚实等症状分类', 'enabled'),
('syndrome_type', '证型分类', '维护中医证型分类', 'enabled'),
('treatment_method', '治疗方法', '维护常用治法治则', 'enabled'),
('user_role', '用户角色', '维护系统角色选项', 'enabled')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    description = VALUES(description),
    status = VALUES(status),
    update_time = CURRENT_TIMESTAMP;

INSERT INTO dict_item (dict_code, value, label, sort)
VALUES
('symptom_type', '望诊', '望诊', 1),
('symptom_type', '问诊', '问诊', 2),
('symptom_type', '闻诊', '闻诊', 3),
('symptom_type', '切诊', '切诊', 4),
('syndrome_type', '表证', '表证', 1),
('syndrome_type', '里证', '里证', 2),
('syndrome_type', '虚证', '虚证', 3),
('syndrome_type', '实证', '实证', 4),
('treatment_method', '补法', '补法', 1),
('treatment_method', '汗法', '汗法', 2),
('treatment_method', '清法', '清法', 3),
('treatment_method', '和法', '和法', 4),
('user_role', 'SUPER_ADMIN', '超级管理员', 1),
('user_role', 'DOCTOR', '医生', 2),
('user_role', 'TEACHER', '教师', 3),
('user_role', 'STUDENT', '学生', 4);

-- ==================== 题库与考试系统（批次2新增） ====================

CREATE TABLE IF NOT EXISTS question (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '题目ID',
    question_type VARCHAR(20) NOT NULL COMMENT '题目类型:single/multiple/judge/case',
    stem TEXT NOT NULL COMMENT '题干',
    options JSON DEFAULT NULL COMMENT '选项:[{key:"A",text:"..."}]',
    correct_answer VARCHAR(50) DEFAULT NULL COMMENT '正确答案:A / A,C / true',
    analysis TEXT DEFAULT NULL COMMENT '题目解析',
    difficulty INT DEFAULT 1 COMMENT '难度:1简单/2中等/3困难',
    knowledge_points JSON DEFAULT NULL COMMENT '知识点:["脾虚痰湿","四诊合参"]',
    syndrome VARCHAR(100) DEFAULT NULL COMMENT '关联证型',
    created_by BIGINT DEFAULT NULL COMMENT '创建人ID',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_type (question_type),
    INDEX idx_syndrome (syndrome),
    INDEX idx_difficulty (difficulty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题库表';

CREATE TABLE IF NOT EXISTS exam_paper (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '试卷ID',
    paper_name VARCHAR(200) NOT NULL COMMENT '试卷名称',
    course VARCHAR(100) DEFAULT NULL COMMENT '课程名称',
    target_role VARCHAR(50) DEFAULT 'STUDENT' COMMENT '目标角色',
    total_score DECIMAL(5,2) DEFAULT 100.00 COMMENT '总分',
    duration_min INT DEFAULT 60 COMMENT '考试时长(分钟)',
    start_time DATETIME DEFAULT NULL COMMENT '开始时间',
    end_time DATETIME DEFAULT NULL COMMENT '结束时间',
    status VARCHAR(20) DEFAULT 'published' COMMENT '状态:draft/published/closed',
    created_by BIGINT DEFAULT NULL COMMENT '创建人ID',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_status (status),
    INDEX idx_created_by (created_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷表';

CREATE TABLE IF NOT EXISTS exam_paper_question (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '关联ID',
    paper_id BIGINT NOT NULL COMMENT '试卷ID',
    question_id BIGINT NOT NULL COMMENT '题目ID',
    score DECIMAL(5,2) DEFAULT 5.00 COMMENT '分值',
    sort_no INT DEFAULT 0 COMMENT '排序',
    INDEX idx_paper (paper_id),
    CONSTRAINT exam_paper_question_ibfk_1 FOREIGN KEY (paper_id) REFERENCES exam_paper(id) ON DELETE CASCADE,
    CONSTRAINT exam_paper_question_ibfk_2 FOREIGN KEY (question_id) REFERENCES question(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷题目关联表';

CREATE TABLE IF NOT EXISTS exam_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '答卷ID',
    paper_id BIGINT NOT NULL COMMENT '试卷ID',
    student_id BIGINT NOT NULL COMMENT '学生ID',
    answers JSON DEFAULT NULL COMMENT '作答:{qid:"A",qid2:["A","B"]}',
    score DECIMAL(5,2) DEFAULT NULL COMMENT '得分',
    correct_count INT DEFAULT 0 COMMENT '正确题数',
    total_count INT DEFAULT 0 COMMENT '总题数',
    weak_points JSON DEFAULT NULL COMMENT '薄弱知识点:["脾虚痰湿"]',
    spend_time INT DEFAULT NULL COMMENT '耗时(秒)',
    status VARCHAR(20) DEFAULT 'submitted' COMMENT '状态:in_progress/submitted',
    submit_time DATETIME DEFAULT NULL COMMENT '提交时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_student (student_id),
    INDEX idx_paper (paper_id),
    CONSTRAINT exam_record_ibfk_1 FOREIGN KEY (paper_id) REFERENCES exam_paper(id) ON DELETE CASCADE,
    CONSTRAINT exam_record_ibfk_2 FOREIGN KEY (student_id) REFERENCES user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试作答记录表';

-- ==================== 种子题库数据 ====================

INSERT IGNORE INTO question (id, question_type, stem, options, correct_answer, analysis, difficulty, knowledge_points, syndrome, created_by) VALUES
(1, 'single',
 '患者咳嗽日久，气短喘促，动则尤甚，痰白清稀，伴腰膝酸软，舌淡苔白，脉沉细。最可能的证型是？',
 '[{"key":"A","text":"痰湿蕴肺"},{"key":"B","text":"肺肾气虚"},{"key":"C","text":"风寒袭肺"},{"key":"D","text":"肝火犯肺"}]',
 'B', '咳嗽日久累及肾气，出现气短、动则尤甚、腰膝酸软等肾不纳气之象，可辨证为肺肾气虚证。', 1,
 '["四诊合参","脏腑辨证","肺肾气虚"]', '肺肾气虚证', 1),

(2, 'single',
 '患者午后潮热，夜间盗汗，手足心热，两颧潮红，口干咽燥，舌红少苔，脉细数。证属？',
 '[{"key":"A","text":"阴虚火旺"},{"key":"B","text":"气阴两虚"},{"key":"C","text":"心脾两虚"},{"key":"D","text":"湿热内蕴"}]',
 'A', '潮热盗汗、颧红、手足心热、舌红少苔、脉细数均为阴虚火旺的典型表现。', 1,
 '["阴虚火旺","卫气营血辨证"]', '阴虚火旺证', 1),

(3, 'single',
 '以下哪项不是"脾虚痰湿证"的常见症状？',
 '[{"key":"A","text":"食欲不振"},{"key":"B","text":"头身困重"},{"key":"C","text":"大便溏薄"},{"key":"D","text":"烦躁易怒"}]',
 'D', '烦躁易怒为肝郁气滞或肝火上炎的表现，脾虚痰湿证主要表现为脾胃运化失常及湿浊内停。', 1,
 '["脾虚痰湿","脏腑辨证","望闻问切"]', '脾虚痰湿证', 1),

(4, 'single',
 '患者眩晕耳鸣，头重脚轻，腰膝酸软，失眠多梦，舌红少津，脉弦细数。辨证为？',
 '[{"key":"A","text":"肝阳上亢"},{"key":"B","text":"气血两虚"},{"key":"C","text":"肾精不足"},{"key":"D","text":"痰浊上扰"}]',
 'A', '眩晕耳鸣、头重脚轻为肝阳上亢之象，腰膝酸软为肾虚表现，舌红少津、脉弦细数为阴虚阳亢之征。', 2,
 '["肝阳上亢","脏腑辨证","四诊合参"]', '肝阳上亢证', 1),

(5, 'single',
 '四诊合参的"四诊"指的是？',
 '[{"key":"A","text":"望、闻、问、切"},{"key":"B","text":"望、闻、扣、听"},{"key":"C","text":"视、触、扣、听"},{"key":"D","text":"望、触、叩、听"}]',
 'A', '中医四诊为望诊、闻诊、问诊、切诊，是中医收集病情资料的基本方法。', 1,
 '["四诊合参","中医基础理论"]', NULL, 1),

(6, 'multiple',
 '以下哪些表现为"气虚证"的常见症状？（多选）',
 '[{"key":"A","text":"少气懒言"},{"key":"B","text":"神疲乏力"},{"key":"C","text":"午后潮热"},{"key":"D","text":"自汗"}]',
 'A,B,D', '气虚证的典型表现包括少气懒言、神疲乏力、自汗等。午后潮热为阴虚表现。', 1,
 '["气虚证","八纲辨证"]', '气虚证', 1),

(7, 'multiple',
 '以下哪些属于"痰湿蕴肺证"的临床表现？（多选）',
 '[{"key":"A","text":"咳嗽痰多色白"},{"key":"B","text":"胸闷脘痞"},{"key":"C","text":"痰中带血"},{"key":"D","text":"舌苔白腻"}]',
 'A,B,D', '痰湿蕴肺证以咳嗽痰多、色白易咯、胸闷、舌苔白腻等为特征。痰中带血多见于燥邪伤肺或肝火犯肺。', 2,
 '["痰湿蕴肺","脏腑辨证"]', '痰湿蕴肺证', 1),

(8, 'single',
 '患者胃脘胀满，嗳气频作，恶心欲呕，大便不畅，舌苔厚腻，脉滑。证属？',
 '[{"key":"A","text":"食滞胃脘"},{"key":"B","text":"肝气犯胃"},{"key":"C","text":"脾胃虚寒"},{"key":"D","text":"胃阴不足"}]',
 'A', '胃脘胀满、嗳气、恶心、苔厚腻、脉滑均为食滞胃脘的典型表现。', 1,
 '["食滞胃脘","脏腑辨证"]', '食滞胃脘证', 1),

(9, 'single',
 '患者心悸怔忡，失眠多梦，面色萎黄，唇甲色淡，舌淡嫩，脉细弱。证属？',
 '[{"key":"A","text":"心脾两虚"},{"key":"B","text":"心肾不交"},{"key":"C","text":"心血瘀阻"},{"key":"D","text":"痰火扰心"}]',
 'A', '心悸失眠、面黄唇淡、舌淡脉细为心脾两虚、气血不足之象。', 2,
 '["心脾两虚","脏腑辨证","气血辨证"]', '心脾两虚证', 1),

(10, 'single',
 '下列哪味中药具有"补气固表、利水消肿"的功效？',
 '[{"key":"A","text":"黄芪"},{"key":"B","text":"党参"},{"key":"C","text":"白术"},{"key":"D","text":"甘草"}]',
 'A', '黄芪性甘温，归脾肺经，具有补气升阳、固表止汗、利水消肿之功效。', 1,
 '["中药学","四气五味"]', NULL, 1),

(11, 'single',
 '在中医诊断中，"切诊"不包括以下哪项？',
 '[{"key":"A","text":"脉诊"},{"key":"B","text":"按诊"},{"key":"C","text":"叩诊"},{"key":"D","text":"触诊"}]',
 'C', '切诊包括脉诊和按诊（触诊）。叩诊属于西医体格检查范畴。', 1,
 '["四诊合参","中医诊断学"]', NULL, 1),

(12, 'judge',
 '"舌红少苔、脉细数"是阴虚证的典型舌脉表现。',
 NULL, 'true', '阴虚生内热，舌红少苔、脉细数确为阴虚证的典型舌脉表现。', 1,
 '["阴虚证","舌诊","脉诊"]', '阴虚证', 1),

(13, 'judge',
 '阳虚证与气虚证的临床表现完全相同，只是描述不同。',
 NULL, 'false', '阳虚证在气虚证基础上还伴有寒象（畏寒肢冷、小便清长等），两者有明显区别。', 1,
 '["阳虚证","气虚证","八纲辨证"]', NULL, 1),

(14, 'single',
 '患者恶寒发热，无汗，头痛身痛，鼻塞流清涕，咳嗽痰白，舌苔薄白，脉浮紧。证属？',
 '[{"key":"A","text":"风寒感冒"},{"key":"B","text":"风热感冒"},{"key":"C","text":"暑湿感冒"},{"key":"D","text":"体虚感冒"}]',
 'A', '恶寒重、无汗、流清涕、苔白、脉浮紧，为风寒表实证（风寒感冒）。', 1,
 '["风寒表证","卫气营血辨证"]', '风寒表证', 1),

(15, 'single',
 '"阴阳互根"的含义是？',
 '[{"key":"A","text":"阴阳相互对立"},{"key":"B","text":"阴阳互为存在的条件"},{"key":"C","text":"阴阳可以相互转化"},{"key":"D","text":"阴阳保持动态平衡"}]',
 'B', '阴阳互根指阴阳双方以对方的存在为自己存在的前提，即孤阴不生、独阳不长。', 1,
 '["中医基础理论","阴阳学说"]', NULL, 1),

(16, 'multiple',
 '以下哪些症状提示可能为"肝阳上亢证"？（多选）',
 '[{"key":"A","text":"急躁易怒"},{"key":"B","text":"头晕目眩"},{"key":"C","text":"面色萎黄"},{"key":"D","text":"舌红脉弦"}]',
 'A,B,D', '肝阳上亢表现为急躁易怒、头晕目眩、面红目赤、舌红脉弦等。面色萎黄为脾虚血少之象。', 2,
 '["肝阳上亢","脏腑辨证"]', '肝阳上亢证', 1),

(17, 'single',
 '患者胸闷，咳喘痰多色白，喉中痰鸣，口不渴，舌淡苔白腻，脉弦滑。最可能的病机是？',
 '[{"key":"A","text":"痰浊阻肺"},{"key":"B","text":"风寒束肺"},{"key":"C","text":"痰热壅肺"},{"key":"D","text":"肺气不宣"}]',
 'A', '痰多色白、喉中痰鸣、苔白腻、脉滑均为痰浊内盛之象，病在肺，故为痰浊阻肺。', 2,
 '["痰浊阻肺","脏腑辨证"]', '痰浊阻肺证', 1),

(18, 'judge',
 '中医辨证中的"表证"和"里证"是根据病位的深浅来区分的。',
 NULL, 'true', '表证病在肌表经络，里证病在脏腑气血，以病位外内、深浅区分。', 1,
 '["八纲辨证","表里辨证"]', NULL, 1),

(19, 'single',
 '患者久泻不止，完谷不化，面色萎黄，神疲倦怠，四肢不温，舌淡胖，脉沉迟无力。证属？',
 '[{"key":"A","text":"脾阳虚证"},{"key":"B","text":"湿热下注"},{"key":"C","text":"肝脾不和"},{"key":"D","text":"食滞胃肠"}]',
 'A', '久泻完谷不化、四肢不温、舌淡胖、脉沉迟无力，皆为脾阳虚不能温运之象。', 3,
 '["脾阳虚证","脏腑辨证"]', '脾阳虚证', 1),

(20, 'multiple',
 '下列属于中医"八纲辨证"内容的有？（多选）',
 '[{"key":"A","text":"阴阳"},{"key":"B","text":"表里"},{"key":"C","text":"寒热"},{"key":"D","text":"脏腑"}]',
 'A,B,C', '八纲辨证包含阴阳、表里、寒热、虚实四个对立的方面。脏腑辨证属于另一种辨证方法。', 1,
 '["八纲辨证","中医基础理论"]', NULL, 1),

(21, 'single',
 '患者口干但欲漱水不欲咽，舌质紫暗有瘀点，脉涩。最可能的病机是？',
 '[{"key":"A","text":"血瘀证"},{"key":"B","text":"阴虚内热"},{"key":"C","text":"胃阴不足"},{"key":"D","text":"湿热内蕴"}]',
 'A', '口干欲漱水不欲咽是瘀血内停、津液输布障碍的特征性表现。舌紫暗有瘀点、脉涩均为血瘀之象。', 2,
 '["血瘀证","气血辨证"]', '血瘀证', 1),

(22, 'single',
 '中医"辨证论治"中"辨证"的核心是？',
 '[{"key":"A","text":"确定病名"},{"key":"B","text":"辨别证候"},{"key":"C","text":"寻找病因"},{"key":"D","text":"分析病位"}]',
 'B', '辨证是通过四诊所收集的资料进行分析综合，从而判断证候类型的过程，是中医诊断的核心。', 1,
 '["辨证论治","中医基础理论"]', NULL, 1),

(23, 'judge',
 '"脉细数"是指脉象细小且跳动缓慢。',
 NULL, 'false', '脉细数是指脉细而快。"数"脉为快脉（每分钟>90次），非缓慢。', 1,
 '["脉诊","中医诊断学"]', NULL, 1),

(24, 'case',
 '某患者平素易感冒，气短声低，面色白，自汗畏风，舌淡苔白，脉虚。辨证为何？并简述治法。',
 NULL, '肺气虚证', '气短、易感冒、自汗畏风为肺卫不固之象。治法应补肺益气固表，代表方如玉屏风散。', 3,
 '["肺气虚证","脏腑辨证"]', '肺气虚证', 1),

(25, 'multiple',
 '以下哪些属于"望诊"的内容？（多选）',
 '[{"key":"A","text":"观察面色"},{"key":"B","text":"察看舌象"},{"key":"C","text":"听呼吸音"},{"key":"D","text":"观察形体"}]',
 'A,B,D', '望诊包括望面色、望舌象、望形态等视觉观察的内容。听呼吸音属于闻诊范畴。', 1,
 '["四诊合参","望诊"]', NULL, 1),

(26, 'single',
 '六味地黄丸主治的证型是？',
 '[{"key":"A","text":"肾阳虚"},{"key":"B","text":"肾阴虚"},{"key":"C","text":"肾精不足"},{"key":"D","text":"肾气不固"}]',
 'B', '六味地黄丸为滋补肾阴之代表方，主治肾阴亏损证。', 1,
 '["方剂学","肾阴虚"]', '肾阴虚证', 1),

(27, 'single',
 '患者胸胁胀痛，嗳气则舒，情志抑郁，善太息，舌淡红苔薄白，脉弦。证属？',
 '[{"key":"A","text":"肝气郁结"},{"key":"B","text":"肝火上炎"},{"key":"C","text":"肝风内动"},{"key":"D","text":"寒凝肝脉"}]',
 'A', '胸胁胀痛随情绪波动、善太息、脉弦，为典型的肝气郁结证。', 1,
 '["肝气郁结","脏腑辨证"]', '肝气郁结证', 1),

(28, 'judge',
 '中医认为‘脾主运化’，即脾的运化功能包括运化水谷精微和运化水液两个方面。',
 NULL, 'true', '脾主运化确包括运化水谷精微（消化吸收）和运化水液（水液代谢）两方面。', 1,
 '["中医基础理论","藏象学说"]', NULL, 1),

(29, 'single',
 '以下哪项是诊断"湿热内蕴证"最关键的舌象特征？',
 '[{"key":"A","text":"舌红少苔"},{"key":"B","text":"舌淡胖嫩"},{"key":"C","text":"舌红苔黄腻"},{"key":"D","text":"舌紫暗有瘀点"}]',
 'C', '舌红苔黄腻是湿热内蕴证的标志性舌象，红主热，黄腻为湿热之象。', 2,
 '["湿热内蕴","舌诊"]', '湿热内蕴证', 1),

(30, 'single',
 '"治未病"思想的核心内涵是？',
 '[{"key":"A","text":"疾病早期的及时治疗"},{"key":"B","text":"预防为主，防重于治"},{"key":"C","text":"使用温补药物"},{"key":"D","text":"针对症状进行治疗"}]',
 'B', '治未病包括未病先防、既病防变、瘥后防复，核心是预防为主、防重于治。', 1,
 '["中医基础理论","治未病"]', NULL, 1);
