# 接口分册 G09 — 商家订单与履约（fulfillment）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.2 |
| 状态 | 已评审 |
| 负责角色 | 架构师（接口包 A2） |
| 依据 | PRD V1.4（CHG-004：REQ-033 规则 2、异常与边界、AC5）；PRD V1.2（REQ-031、REQ-032、REQ-033 规则 2～4、REQ-035 规则 9；4.2.1）、交互说明 V1.1（merchant.md PG-120、PG-120-L1、PG-121、PG-121-L1；buyer-trade.md PG-021 物流区块、4.3）、api.md、architecture.md（3.4 物流端口、3.5 自动确认收货、3.8）、database.md（5.1 快递公司、5.11、5.19）、message.md 5.5（事件载荷） |
| 更新日期 | 2026-12-05 |

> 本册是 api.md 第 4 节 G09 的分册，遵守 api.md 第 1、2 节及 trade.md 1.2「A2 共用约定」。编号段 API-250～API-269，本版使用 API-250～API-256，API-257～API-269 保留。

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿：20xxx 错误码；7 个接口（商家订单列表、计数、详情、发货、修改物流、商家 / 买家物流轨迹）；共享结构（发货信息、物流轨迹）；自动确认收货与发货守卫；事件载荷按 message.md 5.5 | 架构师 | — |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：操作日志动作与 database.md 5.17 对齐（`ORDER_SHIP` → `SHIPMENT_CREATE`；自动确认用 `ORDER_CONFIRM` + 操作人系统）；第 7 节测试辅助需求已分配为 system.md API-403 | 架构师 | — |
| V0.3 | 2026-11-27 | 处理技术评审意见：(1) 自动确认收货的条件更新加 `auto_confirm_paused_at IS NULL`，0 行时锁内复核（TL-B02）；(2) API-254 订单为 `CLOSED` 时改返回 18409（20412 只用于已完成，TL-B08）；(3) 加锁顺序引用 trade.md 1.2.7（TL-B01）；(4) `ShopBrief`、JSON 类型名（TL-B15）；依据版本号去除（TL-B20） | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-12-03 | CHG-004 联动（已批准，PRD V1.4；接口契约不变）项 14：第 6 节「自动确认收货」改为本模块扫描器只无锁取到期订单 ID，逐条调用 trade 的 `TradeOrderService.completeReceipt(orderId, AUTO_CONFIRMED)` 完成（与 API-202 截止后点击共用同一条件更新，trade.md 第 6 节）；`order.auto_confirmed` 事件与 `ORDER_CONFIRM` 日志改由该方法产生；第 8 节覆盖检查补 REQ-033-AC5，第 9 节交接同步 | 架构师 | CHG-004 |
| V1.2 | 2026-12-05 | 设计澄清（RISK-07 ①，tasks.md R-16；接口契约不变）：第 6 节「自动确认暂停 / 顺延」写明由 trade 的 `TradeOrderService.pauseAutoConfirm / resumeAutoConfirm` 承担、aftersale 直接调用，本模块只负责到期扫描（与 architecture.md V1.4 3.2 统一） | 架构师 | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07） |

---

## 1. 本组约定
- **实现模块**：fulfillment。商家订单详情中的售后记录、结算记录摘要经 trade 的只读端口 `OrderViewContributor` 由 aftersale、settlement 提供（trade.md 1.2.3）；发货时「有无进行中的仅退款售后」经本模块定义的只读端口 `ShipmentGuard` 由 aftersale 实现，在发货事务锁订单之后调用。多类行加锁一律按 trade.md 1.2.7 的全局顺序。
- **视图**：商家列表一律 `MERCHANT_MASKED`；商家详情按读取时订单状态取 `MERCHANT_FULL`（待发货、已发货）或 `MERCHANT_MASKED`（其他状态）（REQ-031 规则 2、AC5；trade.md 1.2.2）。
- **冻结店铺**：本组接口在店铺冻结期间照常可用（REQ-042 规则 2d），不标「冻结受限」。入驻申请人访问返回 40302。
- **快递公司**：`SF` / `JD` / `EMS` / `ZTO` / `YTO` / `YUNDA` / `STO` / `JT` / `OTHER`（database.md 5.1），选 `OTHER` 时另填名称 1–20 字；运单号 `^[A-Za-z0-9]{6,30}$`。买家退货物流（aftersale.md API-275）复用同一规则与文案。
- **物流轨迹**：经 `LogisticsTrackingPort`（architecture.md 3.4）；演示期模拟实现在发货 / 改单号后按节点间隔预生成 5 个节点（计划时刻），查询只返回计划时刻 ≤ 当前时刻的节点；「已签收」不改变订单状态（REQ-032 规则 3）。

---

## 2. 本组错误码（20xxx）
| 错误码 | HTTP | 文案 | 触发 |
|---|---|---|---|
| 20002 | 422 | 该订单有待处理的退款申请，请先处理售后 | 订单有进行中的仅退款售后时发货（REQ-031 规则 4、AC3） |
| 20003 | 422 | 物流信息未修改 | 修改物流时快递公司、名称、运单号都与当前相同 |
| 20410 | 409 | 订单已发货 | 重复发货（REQ-031 异常与边界「只发货一次」） |
| 20411 | 409 | 订单已关闭，不能发货 | 订单内全部商品已退款（REQ-031 规则 8） |
| 20412 | 409 | 订单已确认收货，不能修改物流信息 | 已完成后修改物流（REQ-031 规则 6） |
| 20501 | 503 | 物流信息暂时无法获取 | 物流轨迹查询失败（REQ-032 异常与边界、AC3） |

表单字段错误统一用 40001 + `errors`（ux-spec 6.14）：`express_company` →「请选择快递公司」；`express_company_name` →「请填写快递公司名称」；`tracking_no` → `REQUIRED`「请填写运单号」/ `PATTERN`「运单号需为 6–30 位字母或数字」（REQ-031-AC2 按 `code=40001`、`field=tracking_no` 判定）。引用：18404、18409（trade.md）、40302（api.md 2.2）。

---

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 关联需求 | 页面 | 迭代 |
|---|---|---|---|---|---|---|---|
| API-250 | GET | `/api/v1/merchant/orders` | 商家订单列表 | 商家（本店） | REQ-031 规则 1、2；REQ-029 规则 6（取消原因） | PG-120 | 1A |
| API-251 | GET | `/api/v1/merchant/orders/counts` | 商家订单各状态计数（含待发货角标） | 商家（本店） | REQ-031 规则 1 | PG-120 页签、菜单角标 | 1A |
| API-252 | GET | `/api/v1/merchant/orders/{order_no}` | 商家订单详情 | 商家（本店） | REQ-031 规则 2、7、8；REQ-030-AC4；REQ-046 规则 4 | PG-121、PG-120-L1 | 1A |
| API-253 | POST | `/api/v1/merchant/orders/{order_no}/ship` | 发货 | 商家（本店） | REQ-031 规则 3～5、8；REQ-033 规则 2 | PG-120-L1（PG-121 共用） | 1A |
| API-254 | PUT | `/api/v1/merchant/orders/{order_no}/shipment` | 修改物流信息 | 商家（本店） | REQ-031 规则 6；REQ-032 规则 4 | PG-121-L1 | 1A |
| API-255 | GET | `/api/v1/merchant/orders/{order_no}/logistics` | 物流轨迹（商家） | 商家（本店） | REQ-032 | PG-121 物流区块 | 1B |
| API-256 | GET | `/api/v1/buyer/orders/{order_no}/logistics` | 物流轨迹（买家） | 买家（本人） | REQ-032；REQ-030-AC2 | PG-021 物流区块 | 1B |

运营只读物流由 A3 supervise.md 调用同一查询服务并复用 4.2 结构。

---

## 4. 共享结构

### 4.1 发货信息 `ShipmentInfo`（订单详情 `shipment` 字段）
| 字段 | 类型 | 视图 | 说明 |
|---|---|---|---|
| `express_company` | string | 全部 | 快递公司编码 |
| `express_company_name` | string \| null | 全部 | `OTHER` 时商家填写的名称 |
| `tracking_no` | string | 全部 | 运单号（当前最新） |
| `shipped_at` | string | 全部 | 发货时间 |
| `updated_at` | string \| null | 全部 | 最近修改物流时间 |
| `modifications` | array | 商家、运营 | 物流修改记录 `[{modified_at, before: {express_company, express_company_name, tracking_no}, after: {…}}]`，时间倒序（REQ-031-AC4「修改记录中有原运单号和修改时间」） |

### 4.2 物流轨迹 `LogisticsTrace`（API-255、API-256、运营只读、导购订单卡片）
| 字段 | 类型 | 说明 |
|---|---|---|
| `express_company` / `express_company_name` / `tracking_no` / `shipped_at` | — | 同 4.1 |
| `trace_state` | string | `HAS_NODES` / `NO_NODES`（刚发货：「商家已发货，等待揽收」） |
| `traces` | array | `[{node, description, occurred_at}]`，**按时间倒序**（最上方为最新，REQ-032-AC1）；`node` 为 database.md 5.11 编码 |
| `latest_node` / `latest_node_at` | string \| null | 最新节点（导购订单卡片用，guide.md 6.3） |

查询失败时接口返回 20501；订单详情中的 `shipment` 不受影响，快递公司与运单号照常显示（REQ-032-AC3）。导购在 service 层调用 `LogisticsQueryService.latestNode`，失败时置 `is_logistics_unavailable=true`，不抛错。

### 4.3 商家订单列表项 `MerchantOrderListItem`
`OrderSummary`（trade.md 4.2）另加：

| 字段 | 类型 | 说明 |
|---|---|---|
| `buyer` | object | `{nickname, phone_masked}` |
| `receiver_region` | string | 「省 市 区县」（只到区县，NFR-008） |
| `active_aftersale` | object \| null | `{aftersale_no, aftersale_type, status}`：状态下方「售后：待商家处理（仅退款）」链接 |
| `shipment_brief` | object \| null | `{express_company, express_company_name, tracking_no}` |
| `can_ship` | boolean | 待发货且无进行中仅退款售后 |
| `ship_disabled_reason` | string \| null | `HAS_PENDING_REFUND`（「该订单有待处理的退款申请，请先处理售后」） |

---

## 5. 接口详情

### API-250 商家订单列表
- **方法与路径**：`GET /api/v1/merchant/orders`
- **关联需求**：REQ-031 规则 1、2（AC5 列表脱敏）；REQ-029 规则 6；REQ-035（列表中的售后链接与已退款）
- **关联页面**：PG-120
- **权限**：商家（本店）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `status` | query | string | 否 | `ALL`（默认）/ `PENDING_PAYMENT` / `PENDING_SHIPMENT` / `SHIPPED` / `COMPLETED` / `CANCELLED` / `CLOSED` | 页签 |
  | `order_no` | query | string | 否 | 16 位数字，否则 40001 | 精确匹配 |
  | `product_name` | query | string | 否 | 1–60 字（码点） | 商品名称快照包含匹配（支持扩展区汉字，NFR-017） |
  | `from` / `to` | query | string | 否 | `YYYY-MM-DD`，`from ≤ to` | 下单日期 |
  | `page` / `page_size` | query | integer | 否 | 默认 20，上限 50 | — |

- **响应字段**：分页结构，按下单时间倒序；`items[]` 为 `MerchantOrderListItem`（4.3）。
- **副作用**：无
- **错误码**：40001、40302

### API-251 商家订单各状态计数
- **方法与路径**：`GET /api/v1/merchant/orders/counts`
- **说明**：PG-120 页签数量与菜单「订单管理」角标（= 待发货数，发货后实时减 1）。前端定时刷新时带 `X-Background-Request: 1`（不刷新后台空闲计时）。
- **关联需求**：REQ-031 规则 1　**关联页面**：PG-120、商家后台菜单　**权限**：商家（本店）
- **响应字段**：`pending_payment`、`pending_shipment`、`shipped`、`completed`、`cancelled`、`closed`（integer）
- **错误码**：40302

### API-252 商家订单详情
- **方法与路径**：`GET /api/v1/merchant/orders/{order_no}`
- **说明**：也用于 PG-120-L1 发货弹层的数据（收货人与完整地址、应发件数）。
- **关联需求**：REQ-031 规则 2、7、8（AC1、AC4～AC6）；REQ-030-AC4（商家端确认记录）；REQ-029 规则 6；REQ-046 规则 4
- **关联页面**：PG-121、PG-120-L1
- **权限**：商家（本店）
- **请求参数**：`order_no`（path）
- **响应字段**：`OrderDetail`（trade.md 4.4，`MERCHANT_FULL` / `MERCHANT_MASKED` 视图；含 `buyer`、`payment.pay_no`、`shipment.modifications`、`aftersales`、`settlement`、`operation_records`）另加：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `items[].ship_qty` | integer | 应发件数 = 购买件数 − 已退款件数（REQ-031 规则 8、AC6） |
  | `items[].is_fully_refunded` | boolean | 「已退款，无需发货」 |
  | `can_ship` / `ship_disabled_reason` | — | 同 4.3 |
  | `can_update_shipment` | boolean | 已发货（未确认收货）时为 true |

  `operation_records` 包含：提交订单、支付成功、发货、修改物流信息（原 → 新）、售后申请 / 同意 / 拒绝 / 寄回 / 确认收到退货 / 退款成功、确认收货或系统自动确认、取消（原因）、订单关闭（trade.md 1.2.4）。
- **响应示例**（G1 待发货，T1 2026-11-21 14:36:00，节选）：
  ```json
  {"code":0,"message":"ok","data":{"order_no":"2026112114351201","status":"PENDING_SHIPMENT","buyer":{"nickname":"砚友0001","phone_masked":"138****0001"},"receiver":{"receiver_name":"林小砚","receiver_phone":"13800000001","receiver_phone_masked":"138****0001","province_name":"广东省","city_name":"肇庆市","district_name":"端州区","detail":"端州三路 88 号 2 栋 301","is_masked":false},"items":[{"order_item_id":9001,"product_type":"UNIQUE","product_name":"端溪麻子坑 蝠寿双全随形砚","quantity":1,"unit_price":"6800.00","item_amount":"6800.00","seven_day_return":"NOT_SUPPORTED","unique_confirmation":{"text":"我已知晓并确认：该商品不支持七天无理由退货","confirmed_at":"2026-11-21T14:35:12+08:00"},"refunded_amount":"0.00","refunded_qty":0,"ship_qty":1,"is_fully_refunded":false}],"payment":{"channel":"MOCK","paid_at":"2026-11-21T14:35:40+08:00","pay_no":"ZF2026112114353901"},"shipment":null,"can_ship":true,"ship_disabled_reason":null,"can_update_shipment":false},"request_id":"…","server_time":"2026-11-21T14:36:00+08:00"}
  ```
- **副作用**：无
- **错误码**：18404（他店订单，整页「订单不存在」）、40302

### API-253 发货
- **方法与路径**：`POST /api/v1/merchant/orders/{order_no}/ship`
- **关联需求**：REQ-031 规则 3～5、8（AC1～AC3、AC6）、异常与边界；REQ-033 规则 2（开始 P-02 计时）；REQ-032 规则 2（启动模拟轨迹）；G-1 第 9～12 步
- **关联页面**：PG-120-L1（PG-121 共用）
- **权限**：商家（本店；店铺冻结期间可用）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `order_no` | path | string | 是 | 16 位数字 | — |
  | `express_company` | body | string | 是 | 第 1 节 9 个编码之一 | 快递公司 |
  | `express_company_name` | body | string | `OTHER` 必填 | 去首尾空白后 1–20 字（码点）；非 `OTHER` 时忽略 | — |
  | `tracking_no` | body | string | 是 | `^[A-Za-z0-9]{6,30}$` | 运单号 |

- **请求示例**：`{"express_company":"SF","tracking_no":"SF1234567890"}`
- **响应字段**：`order_no`、`status`（`SHIPPED`）、`shipped_at`、`auto_confirm_at`、`shipment`（4.1）
- **校验顺序**：参数（40001）→ 归属（18404）→ 订单状态：`SHIPPED` 及之后 → 20410；`CLOSED` → 20411；其他非 `PENDING_SHIPMENT` → 18409 → 事务：锁订单（`FOR UPDATE`）复核状态 → `ShipmentGuard.hasActiveRefundOnly(orderId)` 为真 → 20002（REQ-031 异常与边界「发货时买家刚提交了仅退款申请」：售后提交同样先锁订单，二者串行，先完成者为准）。
- **幂等**：条件更新 `WHERE status='PENDING_SHIPMENT'` + `ful_shipment.order_id` 唯一；重复点击第二次返回 20410。
- **副作用**（同一事务）：订单 `PENDING_SHIPMENT → SHIPPED`，`shipped_at`，`auto_confirm_at = 发货时刻 + 当前 P-02`；插入 `ful_shipment`；操作日志 `SHIPMENT_CREATE`；事件 `order.shipped`（载荷按 message.md 5.5：订单公共字段 + `express_company`、`express_company_name`、`tracking_no`、`shipped_at`；买家 `ORDER_SHIPPED` 站内消息与桌面通知）。事务提交后调用 `LogisticsTrackingPort.register`（模拟实现预生成 5 个节点；失败只记日志，查询时重新登记）。已全部退款的商品不发货、应发件数按 4.3 显示，订单整体只有一个运单号（REQ-031 规则 5）。
- **错误码**：40001、18404、18409、20002、20410、20411、40302

### API-254 修改物流信息
- **方法与路径**：`PUT /api/v1/merchant/orders/{order_no}/shipment`
- **说明**：订单已发货、买家尚未确认收货时可修改；每次修改留痕，**不重置 P-02 计时**，轨迹重新生成（REQ-031 规则 6、REQ-032 规则 4）。二次确认由前端完成。
- **关联需求**：REQ-031 规则 6（AC4）；REQ-032 规则 4　**关联页面**：PG-121-L1　**权限**：商家（本店）
- **请求参数**：同 API-253 的 body 三个字段
- **响应字段**：`order_no`、`shipment`（4.1，含新增的修改记录）、`auto_confirm_at`（不变）
- **校验顺序**：参数 → 归属（18404）→ 状态：`COMPLETED` → 20412；`CLOSED` 及其他非 `SHIPPED` 状态 → 18409（TL-B08） → 与当前值完全相同 → 20003 → 事务：锁订单复核 `SHIPPED`。
- **幂等**：条件更新；重复提交同样内容第二次返回 20003。
- **副作用**：更新 `ful_shipment`（`updated_at`）；轨迹批次 + 1 并在提交后重新登记；操作日志 `SHIPMENT_UPDATE`（修改前后值）；**不发布事件**（message.md 5.5：修改物流不发布）。
- **错误码**：40001、18404、18409、20003、20412、40302

### API-255 物流轨迹（商家）
- **方法与路径**：`GET /api/v1/merchant/orders/{order_no}/logistics`
- **关联需求**：REQ-032 规则 1～3（AC1～AC3）　**关联页面**：PG-121 物流区块　**权限**：商家（本店）
- **响应字段**：`LogisticsTrace`（4.2）；订单未发货 → 18409
- **错误码**：18404、18409、20501、40302

### API-256 物流轨迹（买家）
- **方法与路径**：`GET /api/v1/buyer/orders/{order_no}/logistics`
- **关联需求**：REQ-032 规则 1～4（AC1～AC3）；REQ-030-AC2；REQ-031-AC1、AC4（买家端显示最新物流）
- **关联页面**：PG-021 物流区块（`#anchor=logistics`；失败时区块内「重试」再次调用本接口）
- **权限**：买家（本人）
- **响应示例**（G1 发货后 10 分 30 秒，节点间隔 2 分钟）：
  ```json
  {"code":0,"message":"ok","data":{"express_company":"SF","express_company_name":null,"tracking_no":"SF1234567890","shipped_at":"2026-11-21T14:38:05+08:00","trace_state":"HAS_NODES","traces":[{"node":"SIGNED","description":"已签收，签收人：本人","occurred_at":"2026-11-21T14:48:05+08:00"},{"node":"DELIVERING","description":"快递员正在派送","occurred_at":"2026-11-21T14:46:05+08:00"},{"node":"ARRIVED_CITY","description":"已到达肇庆市","occurred_at":"2026-11-21T14:44:05+08:00"},{"node":"IN_TRANSIT","description":"运输中","occurred_at":"2026-11-21T14:42:05+08:00"},{"node":"COLLECTED","description":"已揽收","occurred_at":"2026-11-21T14:40:05+08:00"}],"latest_node":"SIGNED","latest_node_at":"2026-11-21T14:48:05+08:00"},"request_id":"…","server_time":"2026-11-21T14:48:35+08:00"}
  ```
- **错误码**：18404、18409（未发货）、20501

---

## 6. 定时处理与内部端口

| 处理 | 判定 | 处理逻辑 | 事件 / 日志 |
|---|---|---|---|
| 自动确认收货 | 扫描：`SHIPPED` 且 `auto_confirm_at ≤ now` 且 `auto_confirm_paused_at` 为空（architecture.md 3.5，无锁取 ID） | **CHG-004 起**：本模块只负责取到期 ID，逐条在独立事务中调用 trade 的 `TradeOrderService.completeReceipt(orderId, AUTO_CONFIRMED)`（trade.md 第 6 节；扫描调用时以 `FOR UPDATE SKIP LOCKED` 加锁）。该方法的条件更新为 `… WHERE id=? AND status='SHIPPED' AND auto_confirm_paused_at IS NULL AND auto_confirm_at <= now`，影响 0 行（并发提交了售后、已被手动确认或已被 API-202 截止后点击完成、计时已顺延）即跳过本条（TL-B02）；否则 `SHIPPED → COMPLETED`，`complete_method=AUTO_CONFIRMED`，`aftersale_deadline = completed_at + 当前 P-03`，同步生成结算记录（`OrderLifecycleListener`，settlement.md 第 6 节）。与买家手动确认（API-202）共用同一方法与条件更新，只完成一次（REQ-033 异常与边界、AC5，REQ-036-AC3） | 由 `completeReceipt` 产生：`order.auto_confirmed`（载荷按 message.md 5.5：订单公共字段 + `completed_at`）；日志 `ORDER_CONFIRM`（操作人「系统」，前后值含完成方式） |
| 自动确认暂停 / 顺延（**不属于本模块**，此行只为说明扫描条件的来源） | 由 aftersale 在售后进入 / 离开进行中时直接调用 trade 的 `TradeOrderService.pauseAutoConfirm / resumeAutoConfirm`（trade.md 第 6 节，REQ-033 规则 3、AC3 / AC4）；fulfillment 不提供暂停 / 恢复方法，不存在 `FulfillmentAutoConfirmService`（V1.2 设计澄清 RISK-07 ①，architecture.md V1.4 3.2） | 首个进行中售后出现：记 `auto_confirm_paused_at = now`；最后一个进行中售后结束：`auto_confirm_at += now − auto_confirm_paused_at` 并清空。本模块的自动确认扫描只读取这两个字段 | — |
| `ShipmentGuard`（本模块定义、aftersale 实现） | 发货事务中锁订单后调用 | 返回该订单是否存在 `REFUND_ONLY` 且属于进行中售后集合的售后单（database.md 5.12） | — |
| `LogisticsQueryService.latestNode`（供 guide） | 导购订单查询 | 返回 4.2 的 `latest_node` / `latest_node_at`；失败返回不可用标记 | — |

---

## 7. 测试辅助需求（已分配为 system.md API-403，仅 `test` profile）
| 需求 | 参数 | 用于 |
|---|---|---|
| 模拟物流行为开关 | `query_mode`：`NORMAL` / `UNAVAILABLE`；节点间隔已可经配置 `inkstone.logistics.mock.node-interval` 设为秒级 | REQ-032-AC1、AC3 |

---

## 8. 覆盖检查
| 需求 / 验收标准 | 承载 |
|---|---|
| REQ-031-AC1～AC3、AC6 | API-253（20002、40001 `tracking_no`）、API-252（应发件数）、API-256（买家端显示） |
| REQ-031-AC4 | API-254（修改记录、`auto_confirm_at` 不变）+ API-200 / API-256 买家端最新物流 |
| REQ-031-AC5 | API-252 `MERCHANT_MASKED` 视图 |
| REQ-032-AC1～AC3 | API-255、API-256（倒序、已签收不改状态、20501） |
| REQ-033-AC2、AC3 | 第 6 节自动确认与暂停顺延 |
| REQ-033-AC5（CHG-004） | 第 6 节扫描与 trade.md API-202 截止判断共用 `TradeOrderService.completeReceipt` |
| REQ-030-AC2、AC4（商家端） | API-256、API-252 |

页面：PG-120（API-250、API-251）、PG-120-L1（API-252、API-253）、PG-121（API-252～API-255）、PG-121-L1（API-254）、PG-021 物流区块（API-256）。

## 9. 交接
| 对象 | 内容 |
|---|---|
| 数据库包（D） | (1) 物流修改记录：用 `sys_operation_log`（动作 `SHIPMENT_UPDATE`，前后值 JSON）承载，不另建表；(2) `ful_trace` 轨迹批次号随改单号递增，查询只取最新批次；(3) 扫描索引 `trd_order(status, auto_confirm_at)`；(4) 操作日志动作：`SHIPMENT_CREATE`、`SHIPMENT_UPDATE`、`ORDER_CONFIRM`（操作人「系统」，前后值含完成方式） |
| A3 · supervise.md / guide.md | `ShipmentInfo`（4.1，运营视图含修改记录）、`LogisticsTrace`（4.2）、`latestNode` 服务 |
| A3 · message.md | `order.shipped` 载荷按 message.md 5.5；`order.auto_confirmed` CHG-004 起由 trade 的 `completeReceipt` 发布（载荷不变） |
| A2 · trade.md | 完成订单方法 `TradeOrderService.completeReceipt`（trade.md 第 6 节，CHG-004） |
