# ProcureFlow API 接口文档（首版契约）

> 本文档依据当前项目需求整理。当前代码仓库仍是 Spring Boot 初始骨架，尚未实现业务 Controller；以下接口是供后端实现与前端联调使用的首版契约。若实现过程中调整字段或状态，应同步更新本文档。

## 1. 通用约定

- Base URL：`/api/v1`
- 数据格式：`application/json; charset=UTF-8`
- 时间格式：ISO-8601，例如 `2026-12-02T10:30:00+08:00`
- 金额使用十进制字符串或 JSON 数值，数据库建议 `DECIMAL(12,2)`；数量使用十进制，按商品计量单位精度校验。
- 除登录、健康检查外，接口须携带 `Authorization: Bearer <JWT>`。
- 列表接口统一分页参数：`page`（从 1 开始，默认 1）、`size`（默认 20，最大 100）；排序字段仅允许服务端白名单字段。
- 成功响应统一包装为 `code`、`message`、`data`、`timestamp`。分页 `data` 包含 `records`、`page`、`size`、`total`。
- 错误响应包含 `code`、`message`、`details`、`timestamp`。常见 HTTP 状态：400 参数错误、401 未认证、403 无权限、404 资源不存在、409 状态冲突、500 服务异常。
- 写操作按当前登录用户记录审计信息；跨部门数据由服务端执行数据权限过滤，不能信任客户端传入的部门 ID。
- 角色建议：`EMPLOYEE`、`MANAGER`、`PURCHASER`、`WAREHOUSE`、`ADMIN`。具体权限由 RBAC 配置和部门数据范围共同决定。

### 统一响应示例

```json
{
  "code": "OK",
  "message": "success",
  "data": {},
  "timestamp": "2026-12-02T10:30:00+08:00"
}
```

## 2. 认证、用户与权限

### POST `/auth/login`

**主要作用：**验证用户凭证并签发 JWT，向前端返回当前用户及其角色、部门信息，用于后续请求认证和页面权限展示。

请求：`{ "username": "zhangsan", "password": "..." }`

成功数据：`{ "accessToken": "...", "tokenType": "Bearer", "expiresIn": 7200, "user": { "id": 1, "username": "zhangsan", "displayName": "张三", "department": { "id": 2, "name": "研发部" }, "roles": ["EMPLOYEE"], "permissions": ["purchase-request:create"] } }`

### POST `/auth/logout`

**主要作用：**注销当前登录会话；若使用无状态 JWT，应将令牌加入 Redis 黑名单直至过期。

请求头：Bearer JWT。成功数据：`null`。

### GET `/auth/me`

**主要作用：**获取当前登录用户的基本资料、所属部门、角色和权限，供前端初始化用户上下文。

成功数据：同登录响应中的 `user` 对象。

### GET `/users`

**主要作用：**按关键字、部门、角色和启用状态分页查询用户；普通用户只能查询授权范围内的数据，管理员可按配置范围管理用户。

查询参数：`keyword`、`departmentId`、`roleCode`、`enabled`、`page`、`size`。

### POST `/users`

**主要作用：**创建系统用户并分配部门与初始角色，供管理员维护采购流程参与人员。

请求：`{ "username": "lisi", "displayName": "李四", "password": "...", "departmentId": 2, "roleCodes": ["EMPLOYEE"], "enabled": true }`

### GET `/users/{userId}`

**主要作用：**读取指定用户资料及角色，供用户管理详情页使用；越权访问返回 403。

### PUT `/users/{userId}`

**主要作用：**更新用户姓名、部门、启用状态等资料；用户名建议创建后不可修改，角色变更需具备用户管理权限。

请求字段同创建接口，密码通过独立重置操作处理。

### PUT `/users/{userId}/roles`

**主要作用：**为用户替换角色集合，使用户具备或失去对应业务操作权限。

请求：`{ "roleCodes": ["MANAGER"] }`

### GET `/departments`

**主要作用：**查询部门列表或树形结构，用于用户归属、申请筛选和部门数据权限配置。

### POST `/departments`

**主要作用：**创建部门及其上级关系，供管理员维护组织架构。

请求：`{ "name": "研发部", "parentId": null, "managerUserId": 3, "enabled": true }`

### PUT `/departments/{departmentId}`

**主要作用：**修改部门名称、上级部门、负责人或启用状态；禁止形成循环层级。

### GET `/roles`

**主要作用：**读取角色和权限配置，供管理员管理 RBAC 配置及前端展示。

### GET `/permissions`

**主要作用：**列出系统可分配的权限编码与描述，供角色授权界面使用。

### PUT `/roles/{roleId}/permissions`

**主要作用：**替换角色拥有的权限集合；操作需管理员授权并写入审计日志。

请求：`{ "permissionCodes": ["purchase-request:approve", "purchase-order:create"] }`

## 3. 供应商与商品

### GET `/suppliers`

**主要作用：**分页查询供应商，支持名称、编码、联系人和启用状态筛选，供采购人员选择供应来源。

查询参数：`keyword`、`enabled`、`page`、`size`。

### POST `/suppliers`

**主要作用：**建立供应商档案，保存后可关联采购订单。

请求：`{ "code": "SUP-001", "name": "示例供应商", "contactName": "王先生", "phone": "13800000000", "address": "...", "enabled": true }`

### GET `/suppliers/{supplierId}`

**主要作用：**读取供应商详情及启用状态，供编辑和采购下单时确认。

### PUT `/suppliers/{supplierId}`

**主要作用：**更新供应商档案；已有订单引用的供应商不做物理删除。

### GET `/products`

**主要作用：**分页查询商品目录，支持名称、SKU、分类和启用状态筛选，供申请、采购和入库选择商品。

查询参数：`keyword`、`sku`、`categoryId`、`enabled`、`page`、`size`。

### POST `/products`

**主要作用：**创建商品主数据，定义 SKU、单位、规格和状态，作为库存与采购明细的统一商品标识。

请求：`{ "sku": "SKU-001", "name": "办公椅", "categoryId": 1, "unit": "把", "specification": "黑色", "enabled": true }`

### GET `/products/{productId}`

**主要作用：**获取商品详情及基本属性，供业务表单回显。

### PUT `/products/{productId}`

**主要作用：**更新商品描述、分类和启用状态；已被单据引用的商品不物理删除。

## 4. 采购申请与审批

建议状态：`DRAFT`（草稿）、`PENDING_APPROVAL`（待审批）、`APPROVED`（已通过）、`REJECTED`（已驳回）、`CANCELLED`（已撤销）、`PARTIALLY_ORDERED`（部分生成订单）、`ORDERED`（已生成订单）。审批动作只允许在 `PENDING_APPROVAL` 状态执行。

### POST `/purchase-requests`

**主要作用：**由员工提交包含多种商品的采购申请，记录申请原因、期望日期和明细，并进入待审批流程。

请求：`{ "reason": "项目办公需要", "expectedDate": "2026-12-20", "items": [{ "productId": 1, "quantity": 5, "estimatedUnitPrice": 199.00, "remark": "黑色" }] }`

### GET `/purchase-requests`

**主要作用：**分页查询采购申请，按角色收敛数据视野：员工只看本人申请（含草稿）；主管看本人+本部门（不含他人草稿）；采购看已批准及其后续状态（APPROVED/PARTIALLY_ORDERED/ORDERED）；管理员看全部。一人多角色取视野并集。

查询参数：`keyword`（单号/申请原因模糊匹配）、`status`、`departmentId`、`applicantId`、`createdFrom`、`createdTo`、`page`、`size`。筛选条件只能缩小视野，不能突破角色范围；`departmentId`/`applicantId` 仅采购/管理员可用，员工/主管传入返回 403。列表只返回主单+申请人/部门名称+商品行数+预估总额（SQL 聚合），不含明细，防止逐单查明细的 N+1。默认按创建时间倒序（id DESC）。

### GET `/purchase-requests/{requestId}`

**主要作用：**查看申请主单、商品明细、申请人/部门名称和当前状态，供申请详情、审批和订单生成页面使用。可见性与列表同一套视野规则：不可见时返回 404（防单据 id 探测）。明细按明细 id 升序。

### PUT `/purchase-requests/{requestId}`

**主要作用：**修改本人的申请单内容；`DRAFT` 和 `REJECTED` 状态允许编辑，编辑成功后状态一律回到 `DRAFT`，可重新提交。仅申请人本人可编辑，其他状态返回 409。明细按 productId 做增/删/改差量更新，保留原明细 id。编辑不写审批历史。

### POST `/purchase-requests/{requestId}/submit`

**主要作用：**提交草稿并启动主管审批；服务端校验明细有效性、申请人部门和提交权限。

请求：`{}`。

### POST `/purchase-requests/{requestId}/approve`

**主要作用：**由申请人所属部门的有权主管批准申请，使其进入采购人员可处理状态。

请求：`{ "comment": "预算符合要求" }`。

### POST `/purchase-requests/{requestId}/reject`

**主要作用：**驳回待审批申请并记录必填原因，申请人可据此修改后重新提交。

请求：`{ "comment": "请补充用途和预算说明" }`。

### POST `/purchase-requests/{requestId}/cancel`

**主要作用：**申请人撤销尚未生成采购订单的申请；已进入不可撤销状态时返回 409。

请求：`{ "reason": "需求取消" }`。

### GET `/purchase-requests/{requestId}/approval-history`

**主要作用：**读取申请的提交、审批、驳回和撤销操作历史，形成可追踪的审批记录。

## 5. 采购订单与分批发货

建议订单状态：`CREATED`、`PARTIALLY_SHIPPED`、`SHIPPED`、`PARTIALLY_RECEIVED`、`RECEIVED`、`CANCELLED`。采购订单保存供应商、来源申请及商品价格快照；同一申请可按供应商拆分多个订单。

### POST `/purchase-orders`

**主要作用：**采购人员将已批准申请中的商品按供应商生成采购订单，记录价格、数量、交期和来源申请明细。

请求：`{ "supplierId": 1, "warehouseId": 1, "expectedDate": "2026-12-25", "items": [{ "purchaseRequestItemId": 10, "productId": 1, "quantity": 5, "unitPrice": 185.00 }] }`

### GET `/purchase-orders`

**主要作用：**分页查询采购订单，支持订单号、供应商、状态、日期及来源申请筛选。

查询参数：`keyword`、`supplierId`、`status`、`purchaseRequestId`、`createdFrom`、`createdTo`、`page`、`size`。

### GET `/purchase-orders/{orderId}`

**主要作用：**读取订单及其明细、供应商、仓库、发货批次和收货汇总，供订单跟踪使用。

### PUT `/purchase-orders/{orderId}`

**主要作用：**修改尚未发货订单的供应商交期或明细；已发生发货/收货后禁止修改影响履约的数据。

### POST `/purchase-orders/{orderId}/cancel`

**主要作用：**取消尚未履约或符合取消规则的采购订单，并同步更新来源申请的已下单数量。

请求：`{ "reason": "订单信息错误" }`。

### POST `/purchase-orders/{orderId}/shipments`

**主要作用：**登记供应商的一次分批发货，记录物流信息及本批次各商品数量，供仓库后续收货。

请求：`{ "shippedAt": "2026-12-10T09:00:00+08:00", "carrier": "示例物流", "trackingNumber": "TRACK-001", "items": [{ "purchaseOrderItemId": 20, "quantity": 2 }] }`

### GET `/purchase-orders/{orderId}/shipments`

**主要作用：**列出某采购订单的全部发货批次及明细数量，便于核对累计发货和待收货数。

### GET `/shipments/{shipmentId}`

**主要作用：**读取指定发货批次详情及其收货进度。

## 6. 仓库、收货与入库

收货时应校验本次数量不超过该发货批次未收数量，并在同一数据库事务内创建入库单、增加库存、写入库存流水和更新单据状态。重复请求需使用幂等键或业务唯一约束防止重复入账。

### GET `/warehouses`

**主要作用：**查询可用仓库列表，供采购订单指定收货地点及仓库人员筛选任务。

查询参数：`keyword`、`enabled`、`page`、`size`。

### POST `/warehouses`

**主要作用：**创建仓库档案并配置编码、名称、地址和状态。

请求：`{ "code": "WH-001", "name": "主仓库", "address": "...", "enabled": true }`

### GET `/warehouses/{warehouseId}`

**主要作用：**读取仓库资料及启用状态，供编辑和单据回显。

### PUT `/warehouses/{warehouseId}`

**主要作用：**更新仓库名称、地址或启用状态；有库存或单据引用时不物理删除仓库。

### POST `/shipments/{shipmentId}/receipts`

**主要作用：**仓库人员对某发货批次执行部分或全部收货，生成收货/入库单并更新库存与库存流水。

请求：`{ "receivedAt": "2026-12-12T14:00:00+08:00", "remark": "外包装完好", "items": [{ "shipmentItemId": 30, "receivedQuantity": 2, "remark": "验收合格" }] }`

响应数据包含：`{ "receiptId": 100, "receiptNo": "IN-20261212-001", "status": "POSTED" }`。若需要质检状态，后续扩展 `ACCEPTED`、`REJECTED` 数量拆分。

### GET `/receipts`

**主要作用：**分页查询入库单，支持入库单号、仓库、采购订单、收货人和日期筛选。

查询参数：`keyword`、`warehouseId`、`purchaseOrderId`、`receivedFrom`、`receivedTo`、`page`、`size`。

### GET `/receipts/{receiptId}`

**主要作用：**查看入库单明细、来源发货批次、收货人和入库结果，用于仓库复核与审计。

## 7. 库存与库存流水

库存按 `warehouseId + productId` 唯一；所有库存变动通过业务事务写入流水，不提供直接修改库存数量的普通接口。

### GET `/inventory`

**主要作用：**分页查询各仓库的商品现存量，支持仓库、SKU 和商品名称筛选。

查询参数：`warehouseId`、`productId`、`sku`、`keyword`、`page`、`size`。

### GET `/inventory/{warehouseId}/{productId}`

**主要作用：**查询指定仓库与商品的库存数量和最近更新时间，供商品库存详情展示。

### GET `/inventory/transactions`

**主要作用：**按商品、仓库、业务单据和时间范围查询库存增减流水，支持追溯库存来源。

查询参数：`warehouseId`、`productId`、`businessType`、`businessId`、`createdFrom`、`createdTo`、`page`、`size`。

流水记录建议包含：`id`、`warehouseId`、`productId`、`changeType`、`quantityBefore`、`quantityChange`、`quantityAfter`、`businessType`、`businessId`、`operatorId`、`createdAt`。

## 8. 通知

通知可由业务事务提交后的事件异步投递到 RabbitMQ，再由消费者写入通知记录；接口读取通知记录，RabbitMQ 不直接暴露给前端。

### GET `/notifications`

**主要作用：**分页读取当前用户的通知消息，支持按已读状态筛选。

查询参数：`read`、`page`、`size`。

### GET `/notifications/unread-count`

**主要作用：**获取当前用户未读通知数量，供页面角标展示。

### POST `/notifications/{notificationId}/read`

**主要作用：**将当前用户的一条通知标记为已读；用户不能操作其他人的通知。

请求：`{}`。

### POST `/notifications/read-all`

**主要作用：**将当前用户所有未读通知批量标记为已读。

请求：`{}`。

## 9. 建议的通用数据结构

### 采购申请明细

`{ "id": 10, "productId": 1, "sku": "SKU-001", "productName": "办公椅", "unit": "把", "quantity": 5, "estimatedUnitPrice": 199.00, "orderedQuantity": 0, "remark": "黑色" }`

### 单据状态更新原则

- 审批、驳回、撤销、取消、发货、收货均使用明确的动作接口，不通过通用 `PUT` 任意修改状态字段。
- 每次状态迁移须校验当前状态、操作者权限和数据范围，并记录操作者、时间及备注。
- 订单与申请明细需维护已下单、已发货、已收货累计量，禁止累计数量超过申请/订单数量。
- 收货入库、库存更新和流水写入必须原子提交；事务失败时不得留下部分成功的数据。

## 10. 待首轮实现时确认的契约点

1. 主管审批规则：仅直属主管审批，还是部门内具备 `MANAGER` 角色的用户均可审批。
2. 已驳回申请的编辑与重新提交规则，以及审批历史是否保留多轮记录。
3. 一个申请拆分多个供应商订单时的剩余数量、部分下单和申请关闭规则。
4. 供应商是否登录系统登记发货；首版暂按采购/仓库内部人员登记供应商发货信息处理。
5. 收货是否需要质检、拒收和退货；首版接口按验收合格后直接入库设计。
6. JWT 续期、刷新令牌和退出黑名单策略。

