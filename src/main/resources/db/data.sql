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
  (1, 'zhangsan', '$2a$10$AR.pXxEaW7H4M5grJJYpG.1rswNwb4Avji16MyaopNMxhyMNzt3/e', '张三', 1, 1),
  (2, 'lisi',     '$2a$10$0lezzrYX7M.lBmnepOLaDu0WXc6an6sLYzmmNDUbztBJgUL06Aboy', '李四', 1, 1),
  (3, 'wangwu',   '$2a$10$JW8kbtb8A/jiClM6S5W/cuUsjr7vSJCh6bnUaGv9NKwi2aEEwyIdS', '王五', 1, 1);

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

-- 商品表的演示数据
INSERT INTO `pf_product` (`code`, `name`, `category`, `spec`, `enabled`) VALUES
  ('P202601001', '人体工学办公椅',       '办公家具', '黑色 网布 带脚托 可升降',        1),
  ('P202601002', '升降办公桌',           '办公家具', '1.4m 电动双电机 白色桌面',      1),
  ('P202601003', '文件柜',               '办公家具', '三层 带锁 钢制 灰白色',          1),
  ('P202601004', '联想ThinkPad笔记本',   '电子设备', 'i7-13700H 32G 1TB 14英寸',      1),
  ('P202601005', '戴尔27寸显示器',       '电子设备', '2K IPS 旋转升降支架',            1),
  ('P202601006', '罗技无线键鼠套装',     '电子设备', 'MK295 黑色 2.4G接收器',          1),
  ('P202601007', '惠普激光打印机',       '电子设备', 'M403d 黑白 双面 无线',           0),
  ('P202601008', 'A4复印纸',             '办公耗材', '70g 500张/包 白色',              1),
  ('P202601009', '得力中性笔',           '办公耗材', '0.5mm 黑色 12支/盒',             1),
  ('P202601010', '公牛插线板',           '电子设备', '6位 3米 带过载保护',             1),
  ('P202601011', '会议室投影仪',         '电子设备', '1080P 3600流明 吊装',           0),
  ('P202601012', '桶装饮用水',           '后勤物资', '18.9L 农夫山泉',                 1);
