-- =====================================================================
-- ProcureFlow 初始化与演示数据（在 schema.sql 之后执行）
-- 仅用于本地演示环境：用户密码为公开的 bcrypt 演示哈希（明文为常见弱口令
-- password），严禁用于任何真实环境，上线前必须全部重置。
-- 演示目标：张三=员工；李四=采购员；王五=主管+采购员（验证一人多角色）。
-- =====================================================================

-- 部门
INSERT INTO pf_department (id, name) VALUES
  (1, '采购部'),
  (2, '财务部'),
  (3, '行政部');

-- 角色字典（与权限模型决定的 5 个角色一致）
INSERT INTO pf_role (id, code, name) VALUES
  (1, 'EMPLOYEE',  '普通员工'),
  (2, 'MANAGER',   '主管'),
  (3, 'PURCHASER', '采购员'),
  (4, 'WAREHOUSE', '仓库管理员'),
  (5, 'ADMIN',     '系统管理员');

-- 演示用户（均挂部门 1 采购部，status=1 在职）
INSERT INTO pf_user (id, username, password, real_name, department_id, status) VALUES
  (1, 'zhangsan', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '张三', 1, 1),
  (2, 'lisi',     '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '李四', 1, 1),
  (3, 'wangwu',   '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '王五', 1, 1);

-- 授权关系：王五身兼主管与采购员双角色
INSERT INTO pf_user_role (user_id, role_id) VALUES
  (1, 1), -- 张三 -> EMPLOYEE
  (2, 3), -- 李四 -> PURCHASER
  (3, 2), -- 王五 -> MANAGER
  (3, 3); -- 王五 -> PURCHASER

-- 验收查询：某人的全部角色（预期王五返回 MANAGER、PURCHASER 两行）
-- SELECT u.real_name, r.code
-- FROM pf_user_role ur
--          JOIN pf_user u ON u.id = ur.user_id
--          JOIN pf_role r ON r.id = ur.role_id
-- WHERE ur.user_id = 3;
