# 接口分册 G11 — 结算台账（settlement）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.0 |
| 状态 | 已评审 |
| 负责角色 | 架构师（接口包 A2） |
| 依据 | PRD V1.2（REQ-036、REQ-037、REQ-042 规则 2f；4.2.4）、交互说明 V1.1（ops.md PG-230、PG-230-L1、PG-231、PG-232、PG-232-L1、0.4.1；merchant.md PG-140、PG-141；ux-spec 5.7.9、6.13.6）、api.md、architecture.md（3.2 监听端口、3.5 转可结算、3.8）、database.md（4.43～4.45、5.13、5.19、第 6 节）、message.md 5.5 |
| 更新日期 | 2026-11-28 |

> 本册是 api.md 第 4 节 G11 的分册，遵守 api.md 第 1、2 节及 trade.md 1.2「A2 共用约定」。编号段 API-300～API-319，本版使用 API-300～API-310，API-311～API-319 保留。

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿：22xxx 错误码；11 个接口（运营台账列表 / 汇总 / 详情 / 执行结算 / 可结算选择 / 店铺选项、批次列表 / 明细，商家台账列表 / 汇总 / 详情）；共享结构（结算记录摘要、列表项、汇总）；汇总口径与 REQ-037-AC5 的保证方式；记录生成、冲减、转可结算；事件载荷按 message.md 5.5 | 架构师 | — |
| V0.2 | 2026-11-27 | 处理技术评审意见：(1) 字段与列名同名：`base_amount` → `settle_base_amount`（汇总 `settle_base_total`）、`refunded_at_completion` → `completion_refunded_amount`、`became_settleable_at` → `made_settleable_at`（TL-B04）；(2) 「冻结期满 · 保持待结算」定为**派生、不写操作日志**（TL-B16）；(3) API-303 加锁顺序：结算记录（ID 升序）→ 店铺行共享锁，说明与冻结操作无环（TL-B01）；(4) `ShopBrief` + `shop_status`、JSON 类型名（TL-B15）；依据版本号去除（TL-B20） | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |

---

## 1. 本组约定
- **实现模块**：settlement。台账列表与汇总是只读查询，允许在本模块 mapper 中 JOIN 下层表（`trd_order`、`trd_order_item`、`as_aftersale`、`pay_refund`、`shop`，architecture.md 3.2）。
- **只记账**：演示期不打款；页面提示「结算台账仅记账，不发生真实打款」、批次标注「演示期未实际打款」由前端固定输出（REQ-036 规则 5、REQ-037 规则 4）。**本组没有新增、删除、修改金额的接口**（REQ-036 规则 6、AC5）。
- **金额口径**（ops.md 0.4.1）：`refunded_amount` = 确认收货时已退款 + 冲减合计；`settle_base_amount` = 实付 − `refunded_amount`；`commission_amount` = 基数 × 佣金比例（支付成功时快照）÷ 100，`HALF_UP` 到分；`merchant_amount` = 基数 − 佣金（REQ-036 规则 2、3，AC2）。
- **汇总口径**（NFR-015、REQ-037-AC5）：运营端与商家端的汇总**由同一个查询方法计算**（`SettlementSummaryQuery.summarize(shopId, status, from, to)`），商家端固定传入本店 `shop_id`；因此「商家端状态卡」与「运营端按该店铺筛选后的按状态汇总」在相同时间筛选下逐项相等（ux-spec 5.7.9，S-A、S-B 两个快照可核对）。任何筛选下汇总都用 `SUM` 在同一 SQL 条件上计算，等于明细之和。
- **冻结店铺**：记录照常流转（生成、冲减、待结算 → 可结算），但不能执行结算（REQ-042 规则 2f、AC5）。商家端台账在冻结期间照常可用。
- **时间筛选**：`from` / `to` 为生成日期（= 订单完成日期，ux-spec 5.7.9），含首尾两天。

---

## 2. 本组错误码（22xxx）
| 错误码 | HTTP | 文案 | 触发 |
|---|---|---|---|
| 22001 | 422 | 仅「可结算」的记录可以结算 | 所选记录中有待结算 / 已取消的记录（REQ-037 异常与边界；页面勾选框本已不可用）；`data.record_nos` |
| 22002 | 422 | 店铺已冻结，暂停结算 | 所选记录所属店铺已冻结（REQ-042 规则 2f、AC5）；`data.shop_ids` |
| 22404 | 404 | 记录不存在 | 结算记录 / 批次不存在，或商家访问他店记录（REQ-037 异常与边界、NFR-007） |
| 22409 | 409 | 部分记录已被结算 | 所选记录中有已结算的（两名运营同时结算，REQ-037 异常与边界）；整批不执行；`data.record_nos` |

引用：40001、40902（api.md 2.2）。

---

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 关联需求 | 页面 | 迭代 |
|---|---|---|---|---|---|---|---|
| API-300 | GET | `/api/v1/ops/settlements` | 运营结算台账列表 | 运营 | REQ-036 规则 4、REQ-037 规则 1、REQ-042 规则 2f | PG-230 | 1A（可结算等流转 S2） |
| API-301 | GET | `/api/v1/ops/settlements/summary` | 运营台账汇总（台账汇总、按状态、平台代收） | 运营 | REQ-036 规则 4、REQ-037 规则 7 | PG-230 | 1A（按状态、平台代收 S2） |
| API-302 | GET | `/api/v1/ops/settlements/{record_no}` | 运营结算记录详情 | 运营 | REQ-036 规则 2、REQ-037 规则 2～5 | PG-231 | 1A（调整明细、批次 S2） |
| API-303 | POST | `/api/v1/ops/settlements/execute` | 执行结算（单条 / 按店铺批量） | 运营 | REQ-037 规则 4、5 | PG-230-L1、PG-231 | S2 |
| API-304 | GET | `/api/v1/ops/settlements/settleable-selection` | 某店铺全部可结算记录（批量选择用） | 运营 | REQ-037 规则 4 | PG-230「选中该店铺全部可结算记录」 | S2 |
| API-305 | GET | `/api/v1/ops/settlements/shop-options` | 店铺筛选选项 | 运营 | REQ-036 规则 4 | PG-230、PG-232、PG-233 店铺筛选 | 1A |
| API-306 | GET | `/api/v1/ops/settlement-batches` | 结算批次列表 | 运营 | REQ-037 规则 4 | PG-232 | S2 |
| API-307 | GET | `/api/v1/ops/settlement-batches/{batch_no}` | 结算批次明细 | 运营 | REQ-037 规则 4、5 | PG-232-L1 | S2 |
| API-308 | GET | `/api/v1/merchant/settlements` | 商家结算台账列表（本店） | 商家（本店） | REQ-037 规则 6 | PG-140 | S2 |
| API-309 | GET | `/api/v1/merchant/settlements/summary` | 商家台账汇总（本店） | 商家（本店） | REQ-037 规则 6、AC5 | PG-140 | S2 |
| API-310 | GET | `/api/v1/merchant/settlements/{record_no}` | 商家结算记录详情（本店） | 商家（本店） | REQ-036、REQ-037 规则 3、4、6 | PG-141 | S2 |

---

## 4. 共享结构

### 4.1 结算记录摘要 `SettlementBrief`（订单详情 `settlement` 字段，商家 / 运营视图）
| 字段 | 类型 | 说明 |
|---|---|---|
| `record_no` | string | `JS…`（链接 PG-141 / PG-231） |
| `status` | string | database.md 5.13 |
| `merchant_amount` | string | 商家应得 |

### 4.2 结算记录列表项 `SettlementRecordItem`
| 字段 | 类型 | 说明 |
|---|---|---|
| `record_no` | string | — |
| `generated_at` | string | 生成时间 = 订单完成时间（ux-spec 5.7.9） |
| `order_no` | string | — |
| `shop` | object | `ShopBrief` + `shop_status`（运营端店铺冻结时显示提示） |
| `product_summary` | string | 订单快照商品名（标准品附「（规格）× 件数」，多件时「等 N 种」） |
| `paid_amount` | string | 订单实付 |
| `refunded_amount` | string | 已退款（正数展示） |
| `settle_base_amount` / `commission_rate` / `commission_amount` / `merchant_amount` | string | 见第 1 节口径；`commission_rate` 如 `"5.00"` |
| `status` | string | `PENDING` / `SETTLEABLE` / `SETTLED` / `CANCELLED` |
| `status_note` | string | 状态说明编码：`FREEZING`（冻结中）/ `FREEZING_WITH_AFTERSALE`（冻结中 · 有进行中的售后）/ `HELD_BY_AFTERSALE`（冻结期已满，有进行中的售后）/ `SETTLEABLE`（冻结期已满，可执行结算）/ `SHOP_FROZEN`（店铺已冻结，暂停结算）/ `SETTLED`（{结算时间} · 批次 {批次号}）/ `ALL_REFUNDED`（订单已全部退款） |
| `settleable_at` | string | 预计可结算时间 = 售后截止时刻（完成时间 + 订单完成时的 P-03） |
| `settled_at` / `batch_no` | string \| null | 已结算时 |
| `can_select` | boolean | 运营端：`SETTLEABLE` 且店铺营业中；商家端恒为 false |
| `select_disabled_reason` | string \| null | `NOT_SETTLEABLE`（「仅「可结算」的记录可以结算」）/ `SHOP_FROZEN` |

### 4.3 汇总 `SettlementSummary`
| 字段 | 类型 | 说明 |
|---|---|---|
| `ledger` | object | 台账汇总（按全部筛选条件）：`{count, paid_total, refunded_total, settle_base_total, commission_total, merchant_total}` |
| `by_status` | object | 各状态：`{PENDING: {count, merchant_total}, SETTLEABLE: {…}, SETTLED: {…}, CANCELLED: {count, merchant_total: "0.00"}}` |
| `settled_commission_total` | string | 已结算部分的佣金合计（REQ-037 规则 7） |

---

## 5. 接口详情

### API-300 运营结算台账列表
- **方法与路径**：`GET /api/v1/ops/settlements`
- **关联需求**：REQ-036 规则 4、5（AC1、AC3～AC5）；REQ-037 规则 1、2（AC1、AC3、AC6）；REQ-042 规则 2f（AC5）；G-1 第 16 步（首行可见）
- **关联页面**：PG-230（入口含 PG-202「可结算记录」预置 `status=SETTLEABLE`）
- **权限**：运营
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `shop_id` | query | integer | 否 | > 0 | 店铺 |
  | `status` | query | string | 否 | `PENDING` / `SETTLEABLE` / `SETTLED` / `CANCELLED` | 不传为全部 |
  | `from` / `to` | query | string | 否 | `YYYY-MM-DD`，`from ≤ to`（否则 40001「开始日期不能晚于结束日期」） | 生成日期 |
  | `page` / `page_size` | query | integer | 否 | 默认 20，上限 50 | — |

- **响应字段**：分页结构，**按生成时间倒序**；`items[]` 为 `SettlementRecordItem`（4.2）。
- **响应示例**（G-1 第 16 步，S-A 首行）：
  ```json
  {"code":0,"message":"ok","data":{"items":[{"record_no":"JS2026112114523001","generated_at":"2026-11-21T14:52:30+08:00","order_no":"2026112114351201","shop":{"shop_id":1,"shop_name":"墨石斋","shop_status":"OPEN"},"product_summary":"端溪麻子坑 蝠寿双全随形砚","paid_amount":"6800.00","refunded_amount":"0.00","settle_base_amount":"6800.00","commission_rate":"5.00","commission_amount":"340.00","merchant_amount":"6460.00","status":"PENDING","status_note":"FREEZING","settleable_at":"2026-11-28T14:52:30+08:00","settled_at":null,"batch_no":null,"can_select":false,"select_disabled_reason":"NOT_SETTLEABLE"}],"total":12,"page":1,"page_size":20},"request_id":"…","server_time":"2026-11-21T15:10:00+08:00"}
  ```
- **副作用**：无
- **错误码**：40001

### API-301 运营台账汇总
- **方法与路径**：`GET /api/v1/ops/settlements/summary`
- **说明**：与 API-300 使用相同筛选参数。`ledger`、`by_status`、`settled_commission_total` 随全部筛选变化；`platform_collection` **只随店铺筛选**（不随状态与时间变化，含尚未完成、尚未生成结算记录的已支付订单）。
- **关联需求**：REQ-036 规则 4（AC4、无记录时 ¥0.00）；REQ-037 规则 7；REQ-037-AC5（运营端一侧）；NFR-015
- **关联页面**：PG-230 三个汇总区
- **权限**：运营
- **请求参数**：`shop_id`、`status`、`from`、`to`（同 API-300）
- **响应字段**：`SettlementSummary`（4.3）另加 `platform_collection`：`{collected_total, aftersale_refunded_total}`——`collected_total` = 已支付订单（`PENDING_SHIPMENT` / `SHIPPED` / `COMPLETED` / `CLOSED`）实付合计，**不含**异常款项退回金额（REQ-028 规则 14）；`aftersale_refunded_total` = 这些订单的售后退款成功金额合计（含发货前退款）。
- **响应示例**（S-B，按墨石斋筛选，与 PG-140「11-26 快照」逐项相等）：
  ```json
  {"code":0,"message":"ok","data":{"ledger":{"count":5,"paid_total":"23100.00","refunded_total":"600.00","settle_base_total":"22500.00","commission_total":"1125.00","merchant_total":"21375.00"},"by_status":{"PENDING":{"count":1,"merchant_total":"6460.00"},"SETTLEABLE":{"count":3,"merchant_total":"11305.00"},"SETTLED":{"count":1,"merchant_total":"3610.00"},"CANCELLED":{"count":0,"merchant_total":"0.00"}},"settled_commission_total":"190.00","platform_collection":{"collected_total":"47144.00","aftersale_refunded_total":"22628.00"}},"request_id":"…","server_time":"2026-11-26T22:10:00+08:00"}
  ```
- **错误码**：40001

### API-302 运营结算记录详情
- **方法与路径**：`GET /api/v1/ops/settlements/{record_no}`
- **关联需求**：REQ-036 规则 2、3、6（AC1、AC2、AC5）；REQ-037 规则 2～5（AC2、AC3、AC6～AC8）；REQ-038-AC1（比例为支付时快照）
- **关联页面**：PG-231（入口含 PG-232 明细、PG-243 订单「结算记录」）
- **权限**：运营
- **响应字段**：`SettlementRecordItem`（4.2）全部字段另加：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `buyer` | object | `{nickname, phone_masked}` |
  | `completed_at` / `complete_method` | — | 订单完成时间与方式 |
  | `paid_at` | string | 支付时间（佣金比例快照时刻，「5% · 支付成功时快照，支付时间 …」） |
  | `completion_refunded_amount` | string | 确认收货时已退款 |
  | `adjustment_total` | string | 待结算期间冲减合计 |
  | `made_settleable_at` / `cancelled_at` | string \| null | 转可结算 / 转已取消时间 |
  | `adjustments` | array | 调整明细 `[{adjusted_at, aftersale_no, channel_refund_no, refund_amount, before: {settle_base_amount, commission_amount, merchant_amount}, after: {…}}]`（REQ-037 规则 3、AC2；示例古琴式砚 `-¥600.00`） |
  | `aftersales` | array（AftersaleSummary） | 该订单全部售后单（aftersale.md 4.1）；`has_active_aftersale` 为 true 时页面提示「有进行中的售后，记录不能转为可结算」，退款异常显示「去处理」→ PG-233 |
  | `has_active_aftersale` | boolean | — |
  | `batch` | object \| null | `{batch_no, executed_at, operator_name, record_count, amount}` |
  | `operation_records` | array（OperationRecord） | 生成、冲减（关联售后单、前后金额）、冻结期满 · 保持待结算（**派生，不写操作日志**，TL-B16：当 now ≥ `settleable_at` 且记录仍为 `PENDING`，或 `made_settleable_at` / `cancelled_at` 晚于 `settleable_at` 时，以 `settleable_at` 为时刻、操作人「系统」显示一条；与 database.md 5.17 的 `SETTLEMENT_HOLD` 对齐方式见第 8 节）、转可结算、转已取消、执行结算（批次号、运营管理员（{账号}）） |
  | `can_execute` | boolean | `SETTLEABLE` 且店铺营业中（单条「执行结算」） |

- **错误码**：22404

### API-303 执行结算
- **方法与路径**：`POST /api/v1/ops/settlements/execute`
- **说明**：单条（PG-231）或批量（PG-230 勾选 / 按店铺全选）。确认框中的笔数与合计由前端按所选记录的 `merchant_amount` 计算；执行时以记录当前状态为准，**整批全部成功或全部不执行**。按店铺生成批次：同一次执行涉及多个店铺时每店一个批次，批次号同一时刻序号递增（database.md 第 6 节）。
- **关联需求**：REQ-037 规则 4、5（AC4）；REQ-037 异常与边界（并发）；REQ-042 规则 2f（AC5）；NFR-014
- **关联页面**：PG-230-L1、PG-231
- **权限**：运营
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `Idempotency-Key` | header | string | 是 | UUID | api.md 1.8 |
  | `record_nos` | body | array（string） | 是 | 1–200 个，去重，`JS` + 16 位数字；空数组 → 40001「请先勾选可结算的记录」 | — |

- **响应字段**：`settled_count`、`merchant_total`、`batches`（`[{batch_no, shop: ShopBrief, record_count, amount}]`，Toast 与结果提示条列出全部批次号）
- **响应示例**（REQ-037-AC4 同类场景，S-C）：
  ```json
  {"code":0,"message":"ok","data":{"settled_count":3,"merchant_total":"11305.00","batches":[{"batch_no":"PC2026113010000001","shop":{"shop_id":1,"shop_name":"墨石斋"},"record_count":3,"amount":"11305.00"}]},"request_id":"…","server_time":"2026-11-30T10:00:01+08:00"}
  ```
- **校验顺序**：参数 → 幂等键 → 全部存在（否则 22404）→ 状态（按顺序）：任一 `SETTLED` → 22409；任一 `PENDING` / `CANCELLED` → 22001 → 所属店铺任一已冻结 → 22002 → 事务：按 ID 升序 `SELECT … FOR UPDATE` 锁结算记录（全局顺序中结算记录之前的订单、售后单本接口不涉及），再对所属店铺行加共享锁（`FOR SHARE`）后复核店铺状态（冻结 → 22002）。店铺行不在 trade.md 1.2.7 的序列内：冻结操作（supervise）锁店铺后只锁订单、支付单、商品，不锁结算记录，因此与本接口不会形成环；条件更新 `UPDATE … SET status='SETTLED' … WHERE id IN (…) AND status='SETTLEABLE'`，影响行数 ≠ 记录数 → 回滚并返回 22409。
- **幂等**：`Idempotency-Key` + 条件更新；两名运营同时结算同一批，只有先到者成功，后到者 22409「部分记录已被结算」，列表刷新后其余记录保持勾选（PG-230）。
- **副作用**（同一事务）：记录 → `SETTLED`（`settled_at`、`batch_id`）；按店铺插入 `stl_batch`（笔数、商家应得合计、操作人、执行时间）；操作日志 `SETTLEMENT_EXECUTE`（每条记录，说明含批次号）；事件 `settlement.settled`（**每条记录一条**，载荷按 message.md 5.5；商家 `SETTLEMENT_SETTLED`）。已结算记录不能撤销或修改（REQ-037 规则 5），本组不提供相关接口。
- **错误码**：40001、40902、22001、22002、22404、22409

### API-304 某店铺全部可结算记录
- **方法与路径**：`GET /api/v1/ops/settlements/settleable-selection`
- **说明**：「选中该店铺全部可结算记录（N 笔）」：返回记录号列表与合计，前端据此勾选并在确认框显示笔数与应得；执行仍走 API-303（按记录号）。
- **关联需求**：REQ-037 规则 4（AC4）　**关联页面**：PG-230　**权限**：运营
- **请求参数**：`shop_id`（query，必填，> 0）
- **响应字段**：`shop`（`ShopBrief` + `shop_status`）、`record_nos`（string[]）、`count`、`merchant_total`、`is_shop_frozen`（为 true 时 `record_nos` 为空，页面提示「店铺已冻结，暂停结算」）
- **错误码**：40001、11404（店铺不存在，shop.md）

### API-305 店铺筛选选项
- **方法与路径**：`GET /api/v1/ops/settlements/shop-options`
- **说明**：运营端店铺下拉（冻结店铺标「（已冻结）」）；PG-230、PG-232、PG-233 共用。
- **关联需求**：REQ-036 规则 4　**关联页面**：PG-230、PG-232、PG-233　**权限**：运营
- **响应字段**：`items`：`[{shop_id, shop_name, shop_status}]`，按店铺名排序（不分页，演示级 ≤ 30 家）
- **错误码**：无

### API-306 结算批次列表
- **方法与路径**：`GET /api/v1/ops/settlement-batches`
- **关联需求**：REQ-037 规则 4、5　**关联页面**：PG-232　**权限**：运营
- **请求参数**：`shop_id`（可选）、`from` / `to`（执行日期，`from ≤ to`）、`batch_no`（可选，`PC` + 16 位数字，精确）、`page` / `page_size`（默认 20）
- **响应字段**：分页结构，按执行时间倒序；`items[]`：`{batch_no, shop: ShopBrief, record_count, amount, operator_name, executed_at}`。另附 `summary`：`{batch_count, record_count, amount_total}`（按当前筛选，等于明细之和；分页结构的附加字段）。
- **错误码**：40001

### API-307 结算批次明细
- **方法与路径**：`GET /api/v1/ops/settlement-batches/{batch_no}`
- **关联需求**：REQ-037 规则 4（AC4）　**关联页面**：PG-232-L1　**权限**：运营
- **响应字段**：`batch_no`、`shop`、`executed_at`、`operator_name`、`record_count`、`amount`、`records`（`[{record_no, order_no, settle_base_amount, commission_amount, merchant_amount}]`，合计行 = `amount`）
- **错误码**：22404

### API-308 商家结算台账列表
- **方法与路径**：`GET /api/v1/merchant/settlements`
- **关联需求**：REQ-037 规则 6（AC5）；REQ-036（AC1 本店记录、AC5 无增删改入口）；REQ-042 规则 2f
- **关联页面**：PG-140
- **权限**：商家（本店；冻结期间可用）
- **请求参数**：`status`、`from`、`to`、`page`、`page_size`（同 API-300，无 `shop_id`，服务端固定为本店）
- **响应字段**：分页结构，按生成时间倒序；`items[]` 为 `SettlementRecordItem`（4.2；`can_select` 恒为 false）
- **错误码**：40001、40302

### API-309 商家台账汇总
- **方法与路径**：`GET /api/v1/merchant/settlements/summary`
- **说明**：`status_cards` 只随时间筛选（不随状态筛选，PG-140「状态卡数字按时间筛选重算」）；`ledger` 随全部筛选。两者与运营端 API-301 调用同一个汇总方法（第 1 节），保证 REQ-037-AC5。
- **关联需求**：REQ-037 规则 6、AC5；NFR-015　**关联页面**：PG-140 状态汇总卡、汇总条　**权限**：商家（本店）
- **请求参数**：`status`、`from`、`to`
- **响应字段**：`status_cards`（= 4.3 的 `by_status`，按 `from` / `to` 计算）、`ledger`（4.3，按全部筛选）
- **错误码**：40001、40302

### API-310 商家结算记录详情
- **方法与路径**：`GET /api/v1/merchant/settlements/{record_no}`
- **关联需求**：REQ-036（AC1）；REQ-037 规则 3、4、6（AC2、AC3、AC4、AC6、AC7）　**关联页面**：PG-141　**权限**：商家（本店）
- **响应字段**：同 API-302（`buyer` 为脱敏，`can_execute` 恒为 false）；`aftersales` 链接 PG-123。
- **错误码**：22404（他店记录整页「记录不存在」）、40302

---

## 6. 记录生成、冲减与转可结算（无 HTTP 接口）

| 处理 | 触发 | 逻辑 | 事件 / 日志 |
|---|---|---|---|
| 生成结算记录 | `trade.OrderLifecycleListener.onCompleted`（买家确认收货 API-202、自动确认收货）**同一事务内同步调用** | 插入一条（`order_id` 唯一，重复确认只生成一条，REQ-036-AC3）：`JS…`（时刻 = 完成时刻），实付、确认收货时已退款（订单累计已退款）、基数、佣金比例（订单支付时快照）、佣金、应得、`PENDING`、`settleable_at` = 订单 `aftersale_deadline`；基数为 0 时直接 `CANCELLED` | 日志 `SETTLEMENT_CREATE`（系统） |
| 冲减 | `aftersale.AftersaleLifecycleListener.onRefunded`（退款成功联动同一事务，aftersale.md 6.2） | 记录为 `PENDING` 时：基数 − 退款金额、重算佣金与应得、插入调整明细（关联售后单与渠道退款单号、前后金额）；基数为 0 → `CANCELLED`（REQ-037 规则 3、AC2、AC6、AC7）。`SETTLEABLE` / `SETTLED` 不会发生（售后截止后不再受理售后，4.2.4） | 日志 `SETTLEMENT_ADJUST`、`SETTLEMENT_CANCEL` |
| 订单关闭 | `OrderLifecycleListener.onClosed` | 记录如存在且非终态 → `CANCELLED`（与冲减同一事务时由冲减完成） | 同上 |
| 转可结算（扫描） | `PENDING` 且 `settleable_at ≤ now` 且订单无进行中售后（architecture.md 3.5） | 逐条事务：锁订单，条件更新 `PENDING → SETTLEABLE`，记 `made_settleable_at`（REQ-037 规则 2、AC1）；店铺冻结不影响此流转（REQ-042-AC5） | 日志 `SETTLEMENT_SETTLEABLE`（系统） |
| 售后结束后立即重新判断 | `AftersaleLifecycleListener.onLeftActive`（撤销、拒绝、关闭、退款成功后订单已无进行中售后） | 若 `settleable_at ≤ now` → 同上转可结算（REQ-037-AC3「售后撤销后立即变为可结算」） | 同上 |

---

## 7. 覆盖检查
| 需求 / 验收标准 | 承载 |
|---|---|
| REQ-036-AC1、AC2 | 第 6 节生成；API-300 / API-302 / API-310 展示 |
| REQ-036-AC3 | `order_id` 唯一 + 订单条件更新 |
| REQ-036-AC4 | API-300、API-301 按店铺筛选 |
| REQ-036-AC5 | 本组无增删改金额接口；提示由前端固定输出 |
| REQ-037-AC1、AC3 | 第 6 节转可结算与重新判断 |
| REQ-037-AC2、AC6、AC7 | 第 6 节冲减；API-302 `adjustments` |
| REQ-037-AC4 | API-304 + API-303（按店铺生成 1 个批次）+ API-306 / API-307 |
| REQ-037-AC5 | API-309 与 API-301 同一汇总方法 |
| REQ-037-AC8 | aftersale.md API-271 第 5 步（售后截止后 21008） |
| REQ-042-AC5 | API-300 `can_select=false` + `SHOP_FROZEN`；API-303 22002 |
| REQ-038-AC1 | payment.md 6.1 入账时写比例快照；第 6 节生成时取快照 |

页面：PG-230（API-300、API-301、API-304、API-305）、PG-230-L1（API-303）、PG-231（API-302、API-303）、PG-232（API-306、API-305）、PG-232-L1（API-307）、PG-140（API-308、API-309）、PG-141（API-310）。

## 8. 交接
| 对象 | 内容 |
|---|---|
| 数据库包（D） | (0) TL-B16：「冻结期满 · 保持待结算」由字段派生，**不写** `sys_operation_log`；请总体设计架构师在 database.md 5.17 删除 `SETTLEMENT_HOLD` 或注明「派生显示，不落库」；(1) `stl_record` 需 `completion_refunded_amount`、`made_settleable_at`、`cancelled_at`、`settled_at`、`batch_id`；`order_id` 唯一；(2) 索引：`(status, settleable_at)`（扫描）、`(shop_id, status, created_at)`（台账筛选与汇总）；`stl_adjustment(record_id)`；`stl_batch(shop_id, executed_at)`；(3) 操作日志动作：`SETTLEMENT_CREATE`、`SETTLEMENT_ADJUST`、`SETTLEMENT_SETTLEABLE`、`SETTLEMENT_CANCEL`、`SETTLEMENT_EXECUTE` |
| A3 · message.md | `settlement.settled` 载荷按 message.md 5.5（每条记录一条） |
| A3 · supervise.md | `SettlementBrief`（4.1）；运营首页「可结算记录」数（message.md API-379）可调用本模块计数服务 |
| A3 · supervise.md（冻结） | 冻结 / 解冻改店铺行时与 API-303 通过店铺行锁串行 |
