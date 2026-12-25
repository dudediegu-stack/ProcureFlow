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

-- 商品表
CREATE TABLE `pf_product` (
  `id`         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `code`       VARCHAR(32)     NOT NULL                COMMENT '商品编码（业务标识）',
  `name`       VARCHAR(100)    NOT NULL                COMMENT '商品名称',
  `category`   VARCHAR(50)              DEFAULT NULL   COMMENT '商品分类（展示标签）',
  `spec`       VARCHAR(200)             DEFAULT NULL   COMMENT '规格描述',
  `enabled`    TINYINT UNSIGNED NOT NULL DEFAULT 1     COMMENT '是否可采购：1-可采购，0-停购',
  `created_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP                       COMMENT '创建时间',
  `updated_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_code` (`code`),
  KEY `idx_product_category` (`category`),
  KEY `idx_product_enabled` (`enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商品信息表';


-- 采购申请主表
CREATE TABLE pf_purchase_request (
 id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
 request_no    VARCHAR(32)  DEFAULT NULL COMMENT '单号，PR+6位id，插入后回填',
 applicant_id  BIGINT UNSIGNED NOT NULL COMMENT '申请人，来自token不信前端',
 department_id BIGINT UNSIGNED NOT NULL COMMENT '创建时申请人所属部门的快照',
 reason        VARCHAR(500) NOT NULL COMMENT '申请原因',
 expected_date DATE         NOT NULL COMMENT '期望到货日期',
 status        VARCHAR(32)  NOT NULL DEFAULT 'DRAFT' COMMENT '状态枚举名',
 created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_request_no (request_no),
 KEY idx_applicant (applicant_id),
 KEY idx_dept_status (department_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购申请主表';

-- 采购申请明细表
CREATE TABLE pf_purchase_request_item (
  id                   BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  request_id           BIGINT UNSIGNED NOT NULL COMMENT '所属申请单',
  product_id           BIGINT UNSIGNED NOT NULL COMMENT '商品档案引用',
  product_code         VARCHAR(32)  NOT NULL COMMENT '创建时商品编码快照',
  product_name         VARCHAR(100) NOT NULL COMMENT '创建时商品名称快照',
  quantity             INT          NOT NULL COMMENT '申请数量，>0',
  estimated_unit_price DECIMAL(12,2) NOT NULL COMMENT '预估单价',
  ordered_quantity     INT          NOT NULL DEFAULT 0 COMMENT '已下单累计，禁止超过quantity',
  remark               VARCHAR(200) DEFAULT NULL,
  created_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_request (request_id),
  KEY idx_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购申请明细';

-- 历史订单表，只增不减
CREATE TABLE pf_approval_history (
  id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  request_id  BIGINT UNSIGNED NOT NULL,
  action      VARCHAR(32)  NOT NULL COMMENT 'SUBMIT/APPROVE/REJECT/CANCEL',
  from_status VARCHAR(32)  NOT NULL COMMENT '迁移前状态',
  to_status   VARCHAR(32)  NOT NULL COMMENT '迁移后状态',
  operator_id BIGINT UNSIGNED NOT NULL COMMENT '操作人，来自token',
  comment     VARCHAR(500) DEFAULT NULL COMMENT '审批意见/驳回原因/撤销原因',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_request (request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审批操作历史，只增不改';

-- 供应商档案表
CREATE TABLE `pf_supplier` (
                               `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                               `code`         VARCHAR(32)     NOT NULL                COMMENT '供应商编码（业务标识，永不复用）',
                               `name`         VARCHAR(100)    NOT NULL                COMMENT '供应商名称',
                               `contact_name` VARCHAR(50)              DEFAULT NULL   COMMENT '联系人姓名',
                               `phone`        VARCHAR(20)              DEFAULT NULL   COMMENT '联系电话（字符串！见下文）',
                               `address`      VARCHAR(200)             DEFAULT NULL   COMMENT '地址',
                               `enabled`      TINYINT UNSIGNED NOT NULL DEFAULT 1     COMMENT '是否可用：1-可下单，0-停用',
                               `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                               `updated_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                               PRIMARY KEY (`id`),
                               UNIQUE KEY `uk_supplier_code` (`code`),
                               KEY `idx_supplier_enabled` (`enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='供应商档案表';

-- 创建订单主表
CREATE TABLE pf_purchase_order (
                                   id                     BIGINT UNSIGNED  AUTO_INCREMENT PRIMARY KEY,
                                   order_no               VARCHAR(32)      DEFAULT NULL COMMENT '订单号，PO+6位id，插入后回填',
                                   purchase_request_id    BIGINT UNSIGNED  NOT NULL COMMENT '来源申请单，取消订单时据此退回数量',
                                   supplier_id            BIGINT UNSIGNED  NOT NULL COMMENT '供应商，一单一供应商=拆单根因',
                                   status                 VARCHAR(32)      NOT NULL DEFAULT 'CREATED'
                                       COMMENT 'CREATED/PARTIALLY_SHIPPED/SHIPPED/PARTIALLY_RECEIVED/RECEIVED/CANCELLED',
                                   expected_date          DATE             DEFAULT NULL COMMENT '供应商承诺交期',
                                   total_amount           DECIMAL(14,2)    NOT NULL DEFAULT 0.00 COMMENT '订单总额=Σ(明细quantity*unit_price)',
                                   creator_id             BIGINT UNSIGNED  NOT NULL COMMENT '下单人',
                                   remark                 VARCHAR(500)     DEFAULT NULL,
                                   created_at             DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                   updated_at             DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                   UNIQUE KEY uk_order_no (order_no),
                                   KEY idx_request (purchase_request_id),
                                   KEY idx_supplier (supplier_id),
                                   KEY idx_status_created (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购订单主表';

-- 订单明细表
CREATE TABLE pf_purchase_order_item (
                                        id                        BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
                                        order_id                  BIGINT UNSIGNED NOT NULL COMMENT '所属订单',
                                        purchase_request_item_id  BIGINT UNSIGNED NOT NULL COMMENT '来源申请明细，数量占用与退回的唯一支点',
                                        product_id                BIGINT UNSIGNED NOT NULL COMMENT '商品档案引用',
                                        product_code              VARCHAR(32)     NOT NULL COMMENT '下单时商品编码快照',
                                        product_name              VARCHAR(100)    NOT NULL COMMENT '下单时商品名称快照',
                                        quantity                  INT             NOT NULL COMMENT '本订单该商品成交数量，>0',
                                        unit_price                DECIMAL(12,2)   NOT NULL COMMENT '成交单价快照，不随商品档案变动',
                                        shipped_quantity          INT             NOT NULL DEFAULT 0 COMMENT '累计已发货数量',
                                        received_quantity         INT             NOT NULL DEFAULT 0 COMMENT '累计已收货数量',
                                        remark                    VARCHAR(200)    DEFAULT NULL,
                                        created_at                DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                        updated_at                DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                        KEY idx_order (order_id),
                                        KEY idx_request_item (purchase_request_item_id),
                                        KEY idx_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购订单明细';

