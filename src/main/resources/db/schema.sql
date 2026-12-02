-- =====================================================================
-- ProcureFlow 权限模块建表脚本（RBAC 四表）
-- 说明：
--   1. 本文件仅纳入版本管理用于重建环境，Spring 不会自动执行；
--      请在 procureflow 库（utf8mb4）中通过 DataGrip 手动执行。
--   2. 演示与初始化数据见同目录 data.sql。
--   3. 授权规则：主管 = 持有 MANAGER 角色 且 申请属于该主管所在部门；
--      一人可担任多个角色（user_role 多对多）。
-- =====================================================================

-- 部门表：只回答"组织长什么样"，不存成员（成员归属看 pf_user.department_id）
CREATE TABLE pf_department (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  name VARCHAR(50) NOT NULL COMMENT '部门名称',
  PRIMARY KEY (id),
  UNIQUE KEY uk_department_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT '部门表';

-- 用户表：只回答"这个人是谁、登录用什么、归哪个部门"，不含任何角色字段
CREATE TABLE pf_user (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  username VARCHAR(32) NOT NULL COMMENT '登录账号',
  password VARCHAR(64) NOT NULL COMMENT 'bcrypt 哈希密文，禁止存明文',
  real_name VARCHAR(32) NOT NULL COMMENT '真实姓名',
  department_id BIGINT UNSIGNED NOT NULL COMMENT '部门id，主管审批范围的判定依据',
  status TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态 1在职 0离职',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_pf_user_username (username),
  KEY idx_pf_user_department_id (department_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT '员工表';

-- 角色表：角色是数据不是代码结构，新增角色只需 INSERT，不改表
CREATE TABLE pf_role (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  code VARCHAR(32) NOT NULL COMMENT '角色标识，如 MANAGER',
  name VARCHAR(50) NOT NULL COMMENT '角色名称',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT '角色表';

-- 用户角色关系表：身份是关系不是字段
-- uk(user_id, role_id) 拦"同一人重复授同一角色"，不拦一人多角色
CREATE TABLE pf_user_role (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id BIGINT UNSIGNED NOT NULL COMMENT '用户id',
  role_id BIGINT UNSIGNED NOT NULL COMMENT '角色id',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (user_id, role_id),
  KEY idx_user_role_role_id (role_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT '用户角色关联表';
