CREATE DATABASE IF NOT EXISTS zyzstp_cloud
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE zyzstp_cloud;

CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码(BCrypt加密)',
    real_name VARCHAR(50) DEFAULT NULL COMMENT '真实姓名',
    phone VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    email VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    avatar VARCHAR(200) DEFAULT NULL COMMENT '头像URL',
    dept_id BIGINT DEFAULT NULL COMMENT '所属科室ID',
    status TINYINT DEFAULT 1 COMMENT '状态(0=禁用,1=启用)',
    last_login_time DATETIME DEFAULT NULL COMMENT '最后登录时间',
    last_login_ip VARCHAR(50) DEFAULT NULL COMMENT '最后登录IP',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_username (username),
    INDEX idx_status (status),
    INDEX idx_dept (dept_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '角色ID',
    role_code VARCHAR(50) NOT NULL UNIQUE COMMENT '角色编码',
    role_name VARCHAR(50) NOT NULL COMMENT '角色名称',
    role_type VARCHAR(20) DEFAULT 'custom' COMMENT '角色类型',
    data_scope TINYINT DEFAULT 1 COMMENT '数据范围',
    description VARCHAR(200) DEFAULT NULL COMMENT '描述',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_code (role_code),
    INDEX idx_type (role_type),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统角色表';

CREATE TABLE IF NOT EXISTS sys_menu (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '菜单ID',
    parent_id BIGINT DEFAULT 0 COMMENT '父菜单ID',
    menu_name VARCHAR(50) NOT NULL COMMENT '菜单名称',
    menu_type TINYINT NOT NULL COMMENT '类型(1=目录,2=菜单,3=按钮/API)',
    icon VARCHAR(100) DEFAULT NULL COMMENT '图标',
    path VARCHAR(200) DEFAULT NULL COMMENT '路由路径',
    component VARCHAR(200) DEFAULT NULL COMMENT '组件路径',
    permission VARCHAR(100) DEFAULT NULL COMMENT '权限标识',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态',
    is_external TINYINT DEFAULT 0 COMMENT '是否外链',
    is_cache TINYINT DEFAULT 0 COMMENT '是否缓存',
    is_visible TINYINT DEFAULT 1 COMMENT '是否可见',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_parent (parent_id),
    INDEX idx_type (menu_type),
    INDEX idx_status (status),
    INDEX idx_permission (permission)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统菜单表';

CREATE TABLE IF NOT EXISTS sys_user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_user_role (user_id, role_id),
    CONSTRAINT sys_user_role_ibfk_1 FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    CONSTRAINT sys_user_role_ibfk_2 FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

CREATE TABLE IF NOT EXISTS sys_role_menu (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    menu_id BIGINT NOT NULL COMMENT '菜单ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_role_menu (role_id, menu_id),
    CONSTRAINT sys_role_menu_ibfk_1 FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE,
    CONSTRAINT sys_role_menu_ibfk_2 FOREIGN KEY (menu_id) REFERENCES sys_menu(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色菜单关联表';

INSERT INTO sys_role (role_code, role_name, role_type, description, sort_order, status)
VALUES
('ADMIN', '超级管理员', 'system', '系统超级管理员，拥有所有权限', 1, 1),
('DOCTOR', '临床医师', 'system', '临床医生，可访问接诊和患者监测模块', 2, 1),
('TEACHER', '带教教师', 'system', '教学老师，可访问教学模块和系统管理', 3, 1),
('STUDENT', '医学生', 'system', '实习医学生，可访问学习模块', 4, 1)
ON DUPLICATE KEY UPDATE
    role_name = VALUES(role_name),
    role_type = VALUES(role_type),
    description = VALUES(description),
    sort_order = VALUES(sort_order),
    status = VALUES(status),
    update_time = CURRENT_TIMESTAMP;

DELETE FROM sys_role_menu;
DELETE FROM sys_menu;
ALTER TABLE sys_menu AUTO_INCREMENT = 1;

INSERT INTO sys_menu (parent_id, menu_name, menu_type, icon, path, component, permission, sort_order, status, is_visible)
VALUES
(0, '工作台', 1, 'Dashboard', '/workplace', NULL, NULL, 1, 1, 1),
(0, '数据大盘', 2, 'TrendCharts', '/workplace/dashboard', 'workplace/DashboardView.vue', 'workplace:dashboard:view', 2, 1, 1),
(0, '运营大屏', 2, 'DataAnalysis', '/workplace/admin-screen', 'workplace/AdminAnalyticsView.vue', 'workplace:admin:view', 3, 1, 1),
(0, '临床诊疗', 1, 'FirstAidKit', '/clinical', NULL, NULL, 4, 1, 1),
(0, '智能接诊', 2, 'Stethoscope', '/clinical/diagnosis', 'clinical/WorkstationView.vue', 'clinical:diagnosis:view', 5, 1, 1),
(0, '患者监测', 2, 'Activity', '/clinical/monitor', 'clinical/PatientListView.vue', 'clinical:monitor:view', 6, 1, 1),
(0, '历史医案', 2, 'FolderOpen', '/clinical/cases', 'clinical/CaseHistoryView.vue', 'clinical:case:view', 7, 1, 1),
(0, '教学实训', 1, 'GraduationCap', '/education', NULL, NULL, 8, 1, 1),
(0, '虚拟诊室', 2, 'Microscope', '/education/simulation', 'education/VirtualClinicView.vue', 'education:simulation:view', 9, 1, 1),
(0, '考试复盘', 2, 'ClipboardList', '/education/exam-review', 'education/ExamReviewView.vue', 'education:exam:view', 10, 1, 1),
(0, '我的学习', 2, 'BookOpen', '/education/my-learning', 'education/MyLearningView.vue', 'education:learning:view', 11, 1, 1),
(0, '教学统计', 2, 'DataAnalysis', '/education/analytics', 'education/TeachingAnalyticsView.vue', 'education:analytics:view', 12, 1, 1),
(0, '系统管理', 1, 'Settings', '/system', NULL, NULL, 13, 1, 1),
(0, '用户管理', 2, 'Users', '/system/users', 'system/UserManagementView.vue', 'system:user:view', 14, 1, 1),
(0, '角色管理', 2, 'Shield', '/system/roles', 'system/RoleManagementView.vue', 'system:role:view', 15, 1, 1),
(0, '题库管理', 2, 'Library', '/system/questions', 'system/QuestionBankView.vue', 'system:question:view', 16, 1, 1),
(0, '字典管理', 2, 'BookMarked', '/system/dict', 'system/DictManagementView.vue', 'system:dict:view', 17, 1, 1)
ON DUPLICATE KEY UPDATE
    menu_name = VALUES(menu_name),
    menu_type = VALUES(menu_type),
    icon = VALUES(icon),
    path = VALUES(path),
    component = VALUES(component),
    permission = VALUES(permission),
    sort_order = VALUES(sort_order),
    status = VALUES(status),
    is_visible = VALUES(is_visible),
    update_time = CURRENT_TIMESTAMP;

INSERT INTO sys_user (username, password, real_name, status)
VALUES
('admin', '$2a$10$rX9qYlLjK3lF7VXxVYvKluG4U4Ymp8FhTQBXoJvGgWz1GxE3LIi1a', '系统管理员', 1),
('doctor', '$2a$10$rX9qYlLjK3lF7VXxVYvKluG4U4Ymp8FhTQBXoJvGgWz1GxE3LIi1a', '张医生', 1),
('teacher', '$2a$10$rX9qYlLjK3lF7VXxVYvKluG4U4Ymp8FhTQBXoJvGgWz1GxE3LIi1a', '李老师', 1),
('student', '$2a$10$rX9qYlLjK3lF7VXxVYvKluG4U4Ymp8FhTQBXoJvGgWz1GxE3LIi1a', '王同学', 1)
ON DUPLICATE KEY UPDATE
    real_name = VALUES(real_name),
    status = VALUES(status),
    update_time = CURRENT_TIMESTAMP;

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u, sys_role r
WHERE (u.username = 'admin' AND r.role_code = 'ADMIN')
   OR (u.username = 'doctor' AND r.role_code = 'DOCTOR')
   OR (u.username = 'teacher' AND r.role_code = 'TEACHER')
   OR (u.username = 'student' AND r.role_code = 'STUDENT')
ON DUPLICATE KEY UPDATE
    create_time = CURRENT_TIMESTAMP;

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m
WHERE r.role_code = 'ADMIN'
ON DUPLICATE KEY UPDATE
    create_time = CURRENT_TIMESTAMP;

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m
WHERE r.role_code = 'DOCTOR'
  AND (m.path LIKE '/workplace%' OR m.path LIKE '/clinical%' OR m.path = '/workplace' OR m.path = '/clinical')
ON DUPLICATE KEY UPDATE
    create_time = CURRENT_TIMESTAMP;

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m
WHERE r.role_code = 'TEACHER'
  AND (m.path LIKE '/workplace%' OR m.path LIKE '/education%' OR m.path LIKE '/system%' OR m.path IN ('/workplace', '/education', '/system'))
ON DUPLICATE KEY UPDATE
    create_time = CURRENT_TIMESTAMP;

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
JOIN sys_menu m
WHERE r.role_code = 'STUDENT'
  AND (m.path LIKE '/workplace%' OR m.path LIKE '/education%' OR m.path IN ('/workplace', '/education'))
ON DUPLICATE KEY UPDATE
    create_time = CURRENT_TIMESTAMP;
