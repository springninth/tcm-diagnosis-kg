CREATE DATABASE IF NOT EXISTS zyzstp_cloud
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE zyzstp_cloud;

CREATE TABLE IF NOT EXISTS dict_type (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '字典类型ID',
    code        VARCHAR(50) NOT NULL UNIQUE COMMENT '字典编码',
    name        VARCHAR(100) NOT NULL COMMENT '字典名称',
    description VARCHAR(500) DEFAULT NULL COMMENT '字典描述',
    status      VARCHAR(20) DEFAULT 'enabled' COMMENT '状态',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典类型表';

CREATE TABLE IF NOT EXISTS dict_item (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '字典项ID',
    dict_code   VARCHAR(50) NOT NULL COMMENT '所属字典编码',
    value       VARCHAR(100) NOT NULL COMMENT '字典值',
    label       VARCHAR(100) NOT NULL COMMENT '显示标签',
    sort        INT DEFAULT 0 COMMENT '排序值',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_dict_code (dict_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典项表';

INSERT INTO dict_type (code, name, description, status)
VALUES
('symptom_type', '症状类型', '维护望闻问切及寒热虚实等症状分类', 'enabled'),
('syndrome_type', '证型分类', '维护中医证型分类', 'enabled'),
('treatment_method', '治疗方法', '维护常用治法治则', 'enabled'),
('user_role', '用户角色', '维护系统角色选项', 'enabled')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    description = VALUES(description),
    status = VALUES(status);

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
('user_role', 'ADMIN', '管理员', 1),
('user_role', 'DOCTOR', '医生', 2),
('user_role', 'TEACHER', '教师', 3),
('user_role', 'STUDENT', '学生', 4);
