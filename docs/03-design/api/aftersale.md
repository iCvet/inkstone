# 接口分册 G10 — 售后（aftersale）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.1 |
| 状态 | 已评审 |
| 负责角色 | 架构师（接口包 A2） |
| 依据 | PRD V1.2（REQ-034、REQ-035、REQ-033 规则 3、REQ-037 规则 2～3；4.2.3）、CHG-002 第 4.1 节（要点 1-1～1-5、附带决策 2）、交互说明 V1.1（buyer-trade.md PG-020 售后页签、PG-021 售后入口、PG-022、PG-023、4.4；merchant.md PG-122、PG-123；ux-spec 5.7.2、5.7.8）、api.md（1.9、2.4 预留码）、architecture.md（3.5、3.8、5.4）、database.md（5.12 原因矩阵、5.19）、message.md 5.5 |
| 更新日期 | 2026-12-05 |

> 本册是 api.md 第 4 节 G10 的分册，遵守 api.md 第 1、2 节及 trade.md 1.2「A2 共用约定」。编号段 API-270～API-299，本版使用 API-270～API-282，API-283～API-299 保留。

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿：原因矩阵（纯函数）与错误码映射；21xxx 错误码（含预留 21001、21002）；13 个接口（买家 6、商家 7）；共享结构（售后摘要、售后详情、售后入口）；提交校验固定顺序；定时处理与退款结果联动；事件载荷按 message.md 5.5 | 架构师 | CHG-002（要点 1-1～1-5、附带决策 2） |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：操作日志动作编码与 database.md 5.17 对齐（`AFTERSALE_INSPECTION_FAIL` → `AFTERSALE_INSPECTION_REJECT`，`AFTERSALE_AUTO_CLOSE` → `AFTERSALE_CLOSE`；`AFTERSALE_DEADLINE_REMIND` 已补入 5.17）；A2-Q2（截止时刻后的人工操作按已到期返回 21013 / 21014）用户已确认；退款异常列表 / 详情 / 重新发起（payment.md API-235～237）由 aftersale 模块实现，见 architecture.md 3.3 | 架构师 | — |
| V0.3 | 2026-11-27 | 处理技术评审意见：(1) 1.1 写明加锁顺序（订单 → 售后单 → 结算记录 → 商品 / SKU，TL-B01）；(2) API-271 改为先无锁校验归属、再锁订单并在锁内读取状态，幂等键前移到参数之后（TL-B09）；API-282 凭证校验移到归属之后（TL-B09）；(3) `apply_seq` 不落库，按 `order_item_id` 计数派生，删除「插入 apply_seq」（TL-B04）；`reason_text` → `reject_reason`（请求与 `rejection`，TL-B04）；(4) API-279 `return_address_id` 改为可选，缺省用店铺默认退货地址，无默认返回 21015（TL-B10）；(5) API-274 售后为 `CLOSED` 时返回 21409（TL-B08）；(6) `return_address_options[].id` → `return_address_id`、`ShopBrief`、JSON 类型名（TL-B15）；依据版本号去除（TL-B20） | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-12-05 | 设计澄清（RISK-07 ①，tasks.md R-16；接口契约不变）：1.1 新增「自动确认暂停 / 恢复」约定——本册所有暂停 / 恢复均调用 trade 的 `TradeOrderService.pauseAutoConfirm / resumeAutoConfirm`（与 architecture.md V1.4 3.2、trade.md V1.2 第 6 节一致） | 架构师 | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07） |

---

## 1. 本组约定

### 1.1 实现与通用规则
- **实现模块**：aftersale。所有改变售后状态的操作先无锁读出订单 ID 并完成归属校验，再按 trade.md 1.2.7 的全局顺序加锁：**订单（`FOR UPDATE`，聚合锁）→ 售后单 → 结算记录 → 商品 / SKU**，在锁内复核状态后用条件更新 `WHERE status = 原状态`；与系统自动处理并发时「先完成者为准」，后到者返回 21409 / 21410 / 21411。
- **截止时刻**（NFR-018）：截止时刻起（含）相关用户操作按已到期处理：售后申请（`aftersale_deadline`）→ 21008；商家处理（`handle_deadline`）、商家确认收货（`receive_deadline`）→ 21014；买家寄回（`return_deadline`）→ 21013。到期后的自动处理由第 6 节扫描在 30 秒内完成。
- **进行中售后集合**：`PENDING_MERCHANT`、`PENDING_RETURN`、`PENDING_RECEIPT`、`REFUNDING`、`REFUND_FAILED`（database.md 5.12）。
- **自动确认暂停 / 恢复**（REQ-033 规则 3；V1.1 设计澄清 RISK-07 ①）：本册各处「暂停自动确认」「恢复自动确认计时（顺延）」一律指在本操作的事务内（订单已锁）调用 trade 的 `TradeOrderService.pauseAutoConfirm(orderId)`（售后单插入后，订单为 `SHIPPED` 时）与 `resumeAutoConfirm(orderId)`（本操作使该订单不再有任何进行中售后时）（trade.md 第 6 节、architecture.md 3.2）；「是否首个 / 最后一个进行中售后」由本模块在锁内按 `idx_as_aftersale_order_id_status` 判定。不经 fulfillment，也不经 `AftersaleLifecycleListener`（后者只由 settlement 实现）。
- **视图**：买家 `BUYER`；商家一律 `MERCHANT_MASKED`（售后页脱敏，ux-spec 6.7）；退货地址是商家自己的地址，商家端与买家端（待买家退货起）完整显示，运营端只到区县（ux-spec 5.7.8）。
- **冻结店铺**：商家售后接口照常可用（REQ-042 规则 2d）。
- **凭证**：买家凭证 `AFTERSALE_EVIDENCE`、商家凭证 `REJECT_EVIDENCE`，经 system.md API-393 上传后只传 `file_id`；服务端校验文件属于当前账号且用途匹配（不符返回 system.md 的 26xxx 码）。返回凭证时用 `FileRef`（system.md 4.1），私有文件 URL 带短期签名（业务接口已完成归属校验）。

### 1.2 售后可选原因矩阵（CHG-002 要点 1-1；代码中的集中常量 + 纯函数，不入库、不可配置）
`AftersaleReasonPolicy.allowedReasons(orderStatusAtAcceptance, productType)`，输入为**受理时刻**的订单状态与订单商品快照中的商品类型（与七天无理由属性一一对应），无副作用：

| 受理时订单状态 | 孤品 `UNIQUE` | 标准品 `STANDARD` | 可选类型 |
|---|---|---|---|
| `PENDING_SHIPMENT`（发货前退款） | `OTHER` | `SEVEN_DAYS`、`OTHER` | `REFUND_ONLY` |
| `SHIPPED`；`COMPLETED` 且受理时刻 < 售后截止时刻 | `NOT_AS_DESCRIBED`、`DAMAGED`、`MISSING_OR_WRONG`、`NOT_RECEIVED` | 全部 6 项 | `REFUND_ONLY`、`RETURN_REFUND` |
| 其他（含已完成但已过售后截止、待支付、已取消、已关闭） | 不能申请 | 不能申请 | — |

原因展示顺序固定为：`SEVEN_DAYS`、`NOT_AS_DESCRIBED`、`DAMAGED`、`MISSING_OR_WRONG`、`NOT_RECEIVED`、`OTHER`（取交集后保持此顺序）。需凭证的原因：`NOT_AS_DESCRIBED`、`DAMAGED`、`MISSING_OR_WRONG`（REQ-034 规则 4）。

**原因不在可选范围时的错误码**（先按订单状态分支，CHG-002 要点 1-3、风险 T1）：

| 订单状态 | 商品类型 | 结果 |
|---|---|---|
| `PENDING_SHIPMENT` | 孤品 / 标准品 | **21002**「该原因不适用于发货前退款」（孤品选「七天无理由」也走此码，REQ-034-AC15） |
| `SHIPPED` / `COMPLETED` | 孤品 | **21001**「该商品不支持七天无理由退货，请选择商品质量相关原因」（REQ-034-AC8） |
| `SHIPPED` / `COMPLETED` | 标准品 | 不会出现（6 项全部可选） |

页面与服务端用同一个函数：申请售后页的选项由 API-270 返回，前端不再写一份矩阵（CHG-002 要点 1-2）。单元测试按 3 种可申请状态 × 2 种商品类型 × 6 个原因共 36 种组合表驱动，拒绝时断言售后单数量与 P-17 计数不变（要点 1-5）。

---

## 2. 本组错误码（21xxx）
| 错误码 | HTTP | 文案 | 触发 |
|---|---|---|---|
| 21001 | 422 | 该商品不支持七天无理由退货，请选择商品质量相关原因 | **预留码**：孤品订单已发货 / 已完成时原因不在 4 项内（REQ-034-AC8） |
| 21002 | 422 | 该原因不适用于发货前退款 | **预留码**：订单待发货时原因不在可选范围（REQ-034-AC15） |
| 21003 | 422 | 发货前退款只能全额退款 | 发货前退款金额 ≠ 系统计算的全额（REQ-034 规则 5、AC10） |
| 21004 | 422 | 退款金额不能超过 ¥{max_amount} | 发货后退款金额 > 实付 − 已退款（REQ-034-AC5）；`data.max_amount` |
| 21005 | 422 | 退款件数需为 1–{max_qty} 件 | 标准品发货前退款件数越界（REQ-034 规则 5）；`data.max_qty` |
| 21006 | 422 | 请上传至少 1 张凭证 | 三类质量原因无凭证（REQ-034-AC4）；验货不通过无凭证（REQ-035 规则 4） |
| 21007 | 422 | 该商品售后申请次数已达上限 | 该订单商品售后单数 ≥ P-17（REQ-034-AC6） |
| 21008 | 422 | 已超过售后期 | 订单已完成且受理时刻 ≥ 售后截止时刻（REQ-034-AC13、REQ-037-AC8） |
| 21009 | 422 | 售后处理中 | 该订单商品已有进行中售后（REQ-034 规则 6）；`data.active_aftersale_no` |
| 21010 | 422 | 当前订单状态不能申请售后 | 订单为待支付 / 已取消 / 已关闭（REQ-034 规则 2） |
| 21011 | 422 | 当前订单状态不能选择该售后类型 | 待发货时选「退货退款」（REQ-034 规则 2） |
| 21012 | 422 | 该商品已全部退款 | 实付 − 已退款 = 0（或可退件数为 0） |
| 21013 | 422 | 已超过寄回期限 | 待买家退货且 now ≥ `return_deadline` 时填写物流或撤销 |
| 21014 | 422 | 已超过处理时限，系统正在自动处理 | now ≥ `handle_deadline` 时商家同意 / 拒绝、买家撤销；now ≥ `receive_deadline` 时商家确认收货 / 验货不通过 |
| 21015 | 422 | 退货地址不存在，请重新选择 | 同意退货退款时所传退货地址不属于本店或已删除；或未传且店铺没有默认退货地址 |
| 21016 | 422 | 原售后单不能用于重新申请 | `original_aftersale_no` 不是同一订单商品的「已拒绝」售后单 |
| 21404 | 404 | 售后单不存在 | 售后单不存在或不属于当前账号（NFR-007） |
| 21409 | 409 | 售后单状态已变化，请刷新后重试 | 条件更新影响 0 行（含与系统自动处理并发） |
| 21410 | 409 | 买家已撤销该申请 | 商家处理时售后已为 `CANCELLED`（REQ-035 异常与边界） |
| 21411 | 409 | 商家已处理该申请 | 买家撤销时商家已同意 / 拒绝（PG-023 并发） |

参数错误用 40001：原因不是 6 项枚举之一（含缺失、任意字符串）→ `field=reason`、`code=REQUIRED`、「请选择售后原因」（**api.md 2.4 预留写法**）；类型非法 → `field=aftersale_type`「请选择售后类型」；金额格式 / 低于 0.01 →`field=refund_amount`「请填写退款金额」/「退款金额不能低于 ¥0.01」；说明超 500 字；凭证超 6 张 →「最多上传 6 张凭证」；拒绝 / 验货理由不足 5 字或超 500 字 → `field=reject_reason`「请填写拒绝理由（5–500 字）」/「请填写验货不通过理由（5–500 字）」（REQ-035-AC5）；退货物流字段同 fulfillment.md 第 2 节。引用：18404（订单不存在）。

---

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 关联需求 | 页面 | 迭代 |
|---|---|---|---|---|---|---|---|
| API-270 | GET | `/api/v1/buyer/order-items/{order_item_id}/aftersale-options` | 售后可申请信息（可选类型与原因由服务端计算） | 买家（本人） | REQ-034 规则 2～6、11；CHG-002 要点 1-2、附带决策 2 | PG-022 | S2 |
| API-271 | POST | `/api/v1/buyer/aftersales` | 提交售后申请（含修改后重新申请） | 买家（本人） | REQ-034 | PG-022 | S2 |
| API-272 | GET | `/api/v1/buyer/aftersales` | 买家售后列表 | 买家（本人） | REQ-034 规则 10 | PG-020「售后」页签 | S2 |
| API-273 | GET | `/api/v1/buyer/aftersales/{aftersale_no}` | 买家售后详情 | 买家（本人） | REQ-034、REQ-035 规则 6～7；REQ-046 规则 5 | PG-023 | S2 |
| API-274 | POST | `/api/v1/buyer/aftersales/{aftersale_no}/cancel` | 撤销申请 | 买家（本人） | REQ-034 规则 8 | PG-023-L2 | S2 |
| API-275 | POST | `/api/v1/buyer/aftersales/{aftersale_no}/return-shipment` | 填写退货物流 | 买家（本人） | REQ-034 规则 7 | PG-023-L1 | S2 |
| API-276 | GET | `/api/v1/merchant/aftersales` | 商家售后列表 | 商家（本店） | REQ-035 规则 1 | PG-122 | S2 |
| API-277 | GET | `/api/v1/merchant/aftersales/counts` | 商家售后各状态计数 | 商家（本店） | REQ-035 规则 1 | PG-122 页签 | S2 |
| API-278 | GET | `/api/v1/merchant/aftersales/{aftersale_no}` | 商家售后详情 | 商家（本店） | REQ-035；REQ-034（原因 / 凭证展示）；REQ-046 规则 5 | PG-123 | S2 |
| API-279 | POST | `/api/v1/merchant/aftersales/{aftersale_no}/agree` | 同意（仅退款 / 退货退款确认退货地址） | 商家（本店） | REQ-035 规则 2、6 | PG-123、PG-123-L1 | S2 |
| API-280 | POST | `/api/v1/merchant/aftersales/{aftersale_no}/reject` | 拒绝 | 商家（本店） | REQ-035 规则 2 | PG-123-L2 | S2 |
| API-281 | POST | `/api/v1/merchant/aftersales/{aftersale_no}/confirm-receipt` | 确认收到退货 | 商家（本店） | REQ-035 规则 4、6 | PG-123 | S2 |
| API-282 | POST | `/api/v1/merchant/aftersales/{aftersale_no}/inspection-fail` | 验货不通过 | 商家（本店） | REQ-035 规则 4 | PG-123-L2 | S2 |

运营端的售后只读（监管）由 A3 supervise.md 复用 4.2；退款异常的重新发起见 payment.md API-237。

---

## 4. 共享结构

### 4.1 售后摘要 `AftersaleSummary`（订单详情 `aftersales[]`、售后列表、导购售后卡片、监管列表）
| 字段 | 类型 | 说明 |
|---|---|---|
| `aftersale_no` | string | `SH…` |
| `order_no` | string | — |
| `order_item_id` | integer | — |
| `shop` | object | `ShopBrief`（`{shop_id, shop_name}`） |
| `product` | object | 订单商品快照子集 `{product_id, product_type, product_name, main_image_url, spec_text}` |
| `aftersale_type` | string | `REFUND_ONLY` / `RETURN_REFUND` |
| `reason` | string | 6 项编码 |
| `is_before_shipment` | boolean | 发货前退款（列表显示「仅退款（发货前退款）」） |
| `refund_qty` | integer \| null | 标准品发货前退款件数 |
| `refund_amount` | string | 申请退款金额（= 退款金额，REQ-035 规则 8） |
| `status` | string | database.md 5.12 |
| `current_deadline_type` | string \| null | `HANDLE`（商家处理截止）/ `RETURN`（寄回截止）/ `RECEIVE`（商家收货截止）；其他状态为 null |
| `current_deadline` | string \| null | 当前阶段截止时刻（REQ-034 规则 10） |
| `applied_at` | string | 申请时间 |
| `finished_at` | string \| null | 终态时刻（已退款 / 已撤销 / 已关闭 / 已拒绝） |
| `apply_seq` | integer | 该订单商品第 n 次申请（「第 n / 3 次」）。**派生字段，不落库**：同一 `order_item_id` 下按申请时间（`created_at`、`id`）排序的序号 |

### 4.2 售后详情 `AftersaleDetail`
`AftersaleSummary` 全部字段另加：

| 字段 | 类型 | 视图 | 说明 |
|---|---|---|---|
| `description` | string \| null | 全部 | 问题说明（≤ 500 字） |
| `evidence_files` | array（FileRef） | 全部 | 买家凭证（system.md 4.1） |
| `apply_limit` | integer | 全部 | P-17 |
| `original_aftersale_no` | string \| null | 全部 | 重新申请时的原售后单 |
| `deadlines` | object | 全部 | `{handle_deadline, return_deadline, receive_deadline}`（未到该阶段为 null） |
| `order` | object | 全部 | `{order_no, status, paid_amount_of_item（该商品实付）, refunded_before（本单前已退款）}`；商家另含 `buyer: {nickname, phone_masked}` 与孤品确认记录 |
| `return_address` | object \| null | 全部 | 同意退货时确认的退货地址快照 `{receiver_name, receiver_phone, province_name, city_name, district_name, detail}`；买家端 `PENDING_RETURN` 起返回；运营视图脱敏（只到区县） |
| `return_shipment` | object \| null | 全部 | `{express_company, express_company_name, tracking_no, shipped_at}` |
| `rejection` | object \| null | 全部 | `{reject_type: MERCHANT_REJECT / INSPECTION_FAILED, reject_reason, evidence_files, rejected_at}` |
| `refund_records` | array（RefundRecord） | 全部 | payment.md 4.3（按视图取舍） |
| `process_records` | array（OperationRecord） | 全部 | 处理记录（trade.md 1.2.4）：申请、截止提醒（商家）、同意 / 系统自动同意（含退货地址）、拒绝 / 验货不通过（理由、凭证张数）、寄回、确认收到退货 / 系统自动确认、退款成功 / 失败、运营重新发起、撤销、自动关闭；买家视图中运营显示为「平台」 |
| `annotations` | array（string） | 商家、运营 | `AUTO_AGREED`（系统自动同意）、`REAPPLY`（修改后重新申请）、`SETTLEMENT_ADJUSTED`（已冲减结算记录） |
| `actions` | object | 买家、商家 | 见各详情接口 |

### 4.3 售后入口 `AftersaleEntry`（订单详情 `items[].aftersale_entry`、订单列表单商品订单）
| 字段 | 类型 | 说明 |
|---|---|---|
| `state` | string | `APPLY`（可申请）/ `IN_PROGRESS`（「申请售后」置灰 +「售后处理中」+「查看售后」）/ `EXPIRED`（不显示按钮，显示「已超过售后期」，REQ-034-AC3）/ `LIMIT_REACHED`（次数已达上限）/ `FULLY_REFUNDED`（显示「已退款 ¥X · N 件」）/ `NONE`（待支付、已取消等不显示入口） |
| `active_aftersale_no` | string \| null | `IN_PROGRESS` 时 |
| `apply_count` / `apply_limit` | integer | 已申请次数 / P-17 |

---

## 5. 接口详情

### API-270 售后可申请信息
- **方法与路径**：`GET /api/v1/buyer/order-items/{order_item_id}/aftersale-options`
- **说明**：申请售后页初始化。可选类型与原因由 1.2 的同一纯函数按**当前**订单状态计算（CHG-002 要点 1-2）。不能申请时不报错，返回 `can_apply=false` 与原因，页面切换为对应状态（「已超过售后期」+ 截止时刻、「次数已达上限」、「售后处理中」+「查看售后」）。「修改后重新申请」时传原售后单号，返回带入内容；带入的原因不在当前可选范围时 `prefill.is_reason_applicable=false`，页面不预选并提示「原申请的原因「{原因}」不适用于当前订单状态，请重新选择。」（CHG-002 附带决策 2）。
- **关联需求**：REQ-034 规则 2～6、11（AC1、AC3、AC7、AC9、AC11～AC14 页面部分）；CHG-002 要点 1-2、附带决策 2
- **关联页面**：PG-022（入口：PG-021 商品旁、PG-020 单商品订单、PG-023「修改后重新申请」/「重新申请售后」、导购「去申请售后」）
- **权限**：买家（本人）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `order_item_id` | path | integer | 是 | > 0 | 订单商品 |
  | `original_aftersale_no` | query | string | 否 | `SH` + 16 位数字 | 修改后重新申请 |

- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `order` | object | `{order_no, status, completed_at, aftersale_deadline}` |
  | `item` | object（OrderItemSnapshot） | trade.md 4.1（含实付、已退款金额与件数） |
  | `can_apply` | boolean | — |
  | `unavailable_reason` | string \| null | `ORDER_STATUS` / `EXPIRED` / `IN_PROGRESS` / `LIMIT_REACHED` / `FULLY_REFUNDED` |
  | `active_aftersale_no` | string \| null | `IN_PROGRESS` 时 |
  | `is_before_shipment` | boolean | 当前订单为待发货 |
  | `show_unique_notice` | boolean | 孤品顶部提示「该商品为孤品，不支持七天无理由退货；商品存在质量问题时可以申请售后」（REQ-034 规则 3、AC7） |
  | `allowed_types` | array（string） | 只有一项时页面默认选中 |
  | `allowed_reasons` | array（string） | 按 1.2 固定顺序 |
  | `evidence_required_reasons` | array（string） | 选中这些原因时凭证必填 |
  | `evidence_limit` | integer | 6 |
  | `refund_rule` | object | `{mode, fixed_amount, unit_price, min_qty, max_qty, max_amount, min_amount}`：`FIXED_FULL`（孤品发货前：只读全额）/ `PER_QTY_FULL`（标准品发货前：金额 = 成交单价 × 件数，件数 1～`max_qty`）/ `ADJUSTABLE`（发货后：0.01～`max_amount`，默认 `max_amount`） |
  | `apply_count` / `apply_limit` | integer | 「该商品已申请 n / 3 次」 |
  | `prefill` | object \| null | `{original_aftersale_no, aftersale_type, is_type_applicable, reason, is_reason_applicable, description, evidence_files}` |

- **响应示例**（REQ-034-AC14：标准品 O6 待发货，购买 3 件、单价 ¥360.00）：
  ```json
  {"code":0,"message":"ok","data":{"order":{"order_no":"2026112516402719","status":"PENDING_SHIPMENT","completed_at":null,"aftersale_deadline":null},"item":{"order_item_id":9105,"product_type":"STANDARD","product_name":"歙石 · 金星罗纹门字砚","spec_text":"6 寸（200×133×25 毫米）/ 端石","unit_price":"360.00","quantity":3,"item_amount":"1080.00","refunded_amount":"0.00","refunded_qty":0},"can_apply":true,"unavailable_reason":null,"active_aftersale_no":null,"is_before_shipment":true,"show_unique_notice":false,"allowed_types":["REFUND_ONLY"],"allowed_reasons":["SEVEN_DAYS","OTHER"],"evidence_required_reasons":["NOT_AS_DESCRIBED","DAMAGED","MISSING_OR_WRONG"],"evidence_limit":6,"refund_rule":{"mode":"PER_QTY_FULL","fixed_amount":null,"unit_price":"360.00","min_qty":1,"max_qty":3,"max_amount":"1080.00","min_amount":"360.00"},"apply_count":0,"apply_limit":3,"prefill":null},"request_id":"…","server_time":"2026-11-26T22:10:00+08:00"}
  ```
- **副作用**：无
- **错误码**：18404（订单商品不存在或非本人）、21404（原售后单不存在或非本人）、21016

### API-271 提交售后申请
- **方法与路径**：`POST /api/v1/buyer/aftersales`
- **关联需求**：REQ-034 规则 2～6、9、11（AC1、AC2、AC4～AC15）；REQ-033 规则 3；REQ-037 规则 2；CHG-002 要点 1-3、1-4
- **关联页面**：PG-022 → PG-023
- **权限**：买家（本人）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `Idempotency-Key` | header | string | 是 | UUID | api.md 1.8 |
  | `order_item_id` | body | integer | 是 | > 0 | — |
  | `aftersale_type` | body | string | 是 | `REFUND_ONLY` / `RETURN_REFUND` | — |
  | `reason` | body | string | 是 | **6 项枚举白名单**，否则 40001（`field=reason`、`code=REQUIRED`、「请选择售后原因」） | — |
  | `refund_qty` | body | integer | 标准品发货前必填 | 整数 ≥ 1 | 其他情形忽略 |
  | `refund_amount` | body | string | 是 | 金额格式、≥ 0.01 | 发货前为系统计算的全额（页面只读回传） |
  | `description` | body | string | 否 | 去首尾空白后 ≤ 500 字（码点） | — |
  | `evidence_file_ids` | body | array（integer） | 否 | 0–6 个，去重 | `AFTERSALE_EVIDENCE` |
  | `original_aftersale_no` | body | string | 否 | `SH` + 16 位数字 | 修改后重新申请时关联原售后单 |

- **请求示例**（REQ-034-AC9：孤品 O3 待发货）：`{"order_item_id":9003,"aftersale_type":"REFUND_ONLY","reason":"OTHER","refund_amount":"12800.00","description":null,"evidence_file_ids":[]}`
- **响应字段**：`AftersaleDetail`（4.2，`BUYER` 视图）；前端进入 PG-023。
- **校验顺序**（api.md 1.9 已定例，CHG-002 要点 1-3；**订单状态在提交事务内读取一次，后续各项都用这个值**）：
  1. 参数格式；`reason` 不在 6 项枚举 → 40001「请选择售后原因」。
  2. 幂等键（trade.md 1.2.1，只查键与占位，不产生业务数据）。
  3. 归属（**无锁**）：订单商品不属于当前买家 → 18404；`original_aftersale_no` 有值时须为本人售后单（否则 21404）。
  4. 进入事务，锁订单（`FOR UPDATE`），**在锁内读取**订单状态、订单商品与该订单商品的售后单；`original_aftersale_no` 须为同一订单商品且 `REJECTED`（否则 21016）。
  5. 订单状态与售后截止：不在 {`PENDING_SHIPMENT`, `SHIPPED`, `COMPLETED`} → 21010；`COMPLETED` 且 now ≥ `aftersale_deadline` → 21008（REQ-034-AC13、REQ-037-AC8）；类型不在可选类型 → 21011。
  6. **原因是否在可选范围**（1.2 纯函数）：`PENDING_SHIPMENT` → 21002；`SHIPPED` / `COMPLETED` 且孤品 → 21001。
  7. 凭证：原因属于需凭证的 3 项且 `evidence_file_ids` 为空 → 21006；文件归属与用途 → 26xxx（system.md）。
  8. 金额与件数：可退金额（实付 − 已退款）为 0 → 21012；**发货前**：孤品 `refund_amount` ≠ 可退金额 → 21003；标准品 `refund_qty` 不在 1～（购买件数 − 已退款件数）→ 21005，`refund_amount` ≠ 成交单价 × 件数 → 21003；**发货后**：`refund_amount` > 可退金额 → 21004。
  9. 进行中售后与次数：该订单商品已有进行中售后 → 21009；该订单商品售后单行数（含已撤销、已拒绝）≥ P-17 → 21007。
  10. 写入（见副作用）。

  **任一项不通过**：事务回滚，不插入售后单、不计入 P-17（P-17 取售后单行数，未插入即不计）、不暂停自动确认、不阻止结算记录转可结算、不通知商家（CHG-002 要点 1-3、1-4）。「修改后重新申请」与首次申请适用同一顺序，原因始终按**当前**订单状态校验。
- **幂等**：`Idempotency-Key` + 第 9 步「同一订单商品同一时刻最多 1 个进行中售后」（订单锁内判定）兜底，重复提交只生成 1 个售后单（REQ-034 异常与边界）。
- **副作用**（同一事务）：插入售后单（`SH…`，`PENDING_MERCHANT`，`is_before_shipment` = 受理时订单为待发货，`handle_deadline = now + 当前 P-04`，原售后单 ID；`apply_seq` 不落库，读取时派生）；订单为 `SHIPPED` 且自动确认未暂停时记 `auto_confirm_paused_at = now`（REQ-033 规则 3）；结算记录不在此处变更（转可结算扫描按「无进行中售后」判断，REQ-037 规则 2）；操作日志 `AFTERSALE_APPLY`；事件 `aftersale.created`（载荷按 message.md 5.5；商家 `NEW_AFTERSALE`）。
- **错误码**：40001、40902、18404、21001～21012、21016、21404、26xxx

### API-272 买家售后列表
- **方法与路径**：`GET /api/v1/buyer/aftersales`
- **关联需求**：REQ-034 规则 10　**关联页面**：PG-020「售后」页签　**权限**：买家（本人）
- **请求参数**：`page`（默认 1）、`page_size`（默认 10，上限 50）
- **响应字段**：分页结构，按申请时间倒序；`items[]` 为 `AftersaleSummary`（4.1）；`REFUND_FAILED` 由前端显示「退款暂未成功，平台正在处理，无需您操作」（ux-spec 5.7.2）。
- **错误码**：40001

### API-273 买家售后详情
- **方法与路径**：`GET /api/v1/buyer/aftersales/{aftersale_no}`
- **关联需求**：REQ-034 规则 7、8、11（AC12、AC13）；REQ-035 规则 3～7（AC1～AC4、AC6、AC8 买家端）；REQ-046 规则 5（AC2、AC5 展示）
- **关联页面**：PG-023（入口含消息中心售后消息）
- **权限**：买家（本人）
- **响应字段**：`AftersaleDetail`（4.2，`BUYER` 视图），`actions`：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `can_cancel` | boolean | `PENDING_MERCHANT` 且未到 `handle_deadline`，或 `PENDING_RETURN` 且未到 `return_deadline` |
  | `can_fill_return_shipment` | boolean | `PENDING_RETURN` 且未到 `return_deadline` |
  | `can_reapply` | boolean | `REJECTED` 且订单仍满足申请条件（状态、售后期、次数、可退金额）（REQ-034 规则 11） |
  | `reapply_unavailable_reason` | string \| null | `EXPIRED` / `LIMIT_REACHED` |
  | `can_apply_again` | boolean | `CANCELLED` / `CLOSED` 后满足条件时「重新申请售后」 |

- **错误码**：21404

### API-274 撤销申请
- **方法与路径**：`POST /api/v1/buyer/aftersales/{aftersale_no}/cancel`
- **关联需求**：REQ-034 规则 6、8；REQ-033 规则 3（AC3）；REQ-037 规则 2（AC3）　**关联页面**：PG-023-L2　**权限**：买家（本人）
- **响应字段**：`aftersale_no`、`status`（`CANCELLED`）、`finished_at`
- **校验顺序**：归属（21404）→ 状态：`CANCELLED` → 21409；`CLOSED` → 21409（TL-B08）；已被商家处理（`REJECTED` / `REFUNDING` / `PENDING_RECEIPT` 等）→ 21411；`PENDING_MERCHANT` 且 now ≥ `handle_deadline` → 21014；`PENDING_RETURN` 且 now ≥ `return_deadline` → 21013 → 事务：锁订单，条件更新（影响 0 行 → 21411）。
- **副作用**：售后 → `CANCELLED`（计入 P-17）；若该订单已无进行中售后：恢复自动确认计时（顺延暂停时长）并立即重新判断结算记录可否转可结算（`AftersaleLifecycleListener`，REQ-037-AC3）；操作日志 `AFTERSALE_CANCEL`；**不发布事件**（message.md 5.5：买家撤销不发布）。
- **错误码**：21013、21014、21404、21409、21411

### API-275 填写退货物流
- **方法与路径**：`POST /api/v1/buyer/aftersales/{aftersale_no}/return-shipment`
- **关联需求**：REQ-034 规则 7；REQ-035 规则 4、5　**关联页面**：PG-023-L1　**权限**：买家（本人）
- **请求参数**：`express_company`、`express_company_name`、`tracking_no`（规则与文案同 fulfillment.md API-253）
- **响应字段**：`aftersale_no`、`status`（`PENDING_RECEIPT`）、`return_shipment`、`receive_deadline`
- **校验顺序**：参数（40001）→ 归属（21404）→ 状态 `PENDING_RETURN`（否则 21409）→ now ≥ `return_deadline` → 21013 → 事务：锁订单，条件更新。
- **副作用**：记录退货物流，`receive_deadline = now + 当前 P-06`；操作日志 `AFTERSALE_RETURN_SHIP`；事件 `aftersale.return_shipped`（载荷按 message.md 5.5；商家 `RETURN_SHIPPED`）。
- **错误码**：40001、21013、21404、21409

### API-276 商家售后列表
- **方法与路径**：`GET /api/v1/merchant/aftersales`
- **关联需求**：REQ-035 规则 1（AC2、AC8 列表可见）　**关联页面**：PG-122　**权限**：商家（本店）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `status` | query | string | 否 | `ALL`（默认）或 9 个售后状态之一 | 页签 |
  | `aftersale_type` | query | string | 否 | `REFUND_ONLY` / `RETURN_REFUND` | — |
  | `from` / `to` | query | string | 否 | `YYYY-MM-DD`，`from ≤ to` | 申请日期 |
  | `page` / `page_size` | query | integer | 否 | 默认 20 | — |

- **响应字段**：分页结构，按申请时间倒序；`items[]` 为 `AftersaleSummary` 另加 `buyer`（`{nickname, phone_masked}`）、`is_deadline_urgent`（处理截止剩余 ≤ 12 小时，标红，REQ-035 规则 1）、`annotations`（4.2）。
- **错误码**：40001、40302

### API-277 商家售后各状态计数
- **方法与路径**：`GET /api/v1/merchant/aftersales/counts`
- **关联页面**：PG-122 页签数量　**权限**：商家（本店）
- **响应字段**：9 个状态各自的数量（键为状态编码）与 `all`
- **错误码**：40302

### API-278 商家售后详情
- **方法与路径**：`GET /api/v1/merchant/aftersales/{aftersale_no}`
- **关联需求**：REQ-035（AC1～AC10 商家端）；REQ-034 规则 3（发货前退款可选原因说明）；REQ-046 规则 5
- **关联页面**：PG-123、PG-123-L1、PG-123-L2
- **权限**：商家（本店）
- **响应字段**：`AftersaleDetail`（4.2，`MERCHANT_MASKED` 视图）另加 `actions`：`can_agree`、`can_reject`（`PENDING_MERCHANT` 且未到处理截止）、`can_confirm_receipt`、`can_inspection_fail`（`PENDING_RECEIPT` 且未到收货截止）；`return_address_options`（`aftersale_type=RETURN_REFUND` 且 `PENDING_MERCHANT` 时：本店退货地址列表 `[{return_address_id, receiver_name, receiver_phone, province_name, city_name, district_name, detail, is_default}]`，默认地址在前，PG-123-L1 预选默认）；`stock_adjust_hint`（标准品发货后退款完成时为 true：「发货后退款不自动回补库存…」+「去调整库存」）。
- **错误码**：21404（他店售后单整页「售后单不存在」）、40302

### API-279 同意
- **方法与路径**：`POST /api/v1/merchant/aftersales/{aftersale_no}/agree`
- **关联需求**：REQ-035 规则 2、6、9（AC1、AC3、AC7、AC9）　**关联页面**：PG-123（仅退款用通用确认弹窗）、PG-123-L1（退货退款确认退货地址）
- **权限**：商家（本店；冻结期间可用）
- **请求参数**：`return_address_id`（body，integer，**可选**；仅 `RETURN_REFUND` 使用：缺省时取店铺默认退货地址，店铺没有默认退货地址 → 21015；`REFUND_ONLY` 忽略，TL-B10）
- **响应字段**：`aftersale_no`、`status`（`REFUNDING` 或 `PENDING_RETURN`）、`return_deadline`（退货退款时）
- **校验顺序**：参数 → 归属（21404）→ 状态：`CANCELLED` → 21410；非 `PENDING_MERCHANT` → 21409 → now ≥ `handle_deadline` → 21014 → 退货地址（传入的或默认的）属于本店且未删除（否则 21015）→ 事务：锁订单，条件更新。
- **副作用**：
  - 仅退款：→ `REFUNDING`；插入 `pay_refund`（`PROCESSING`、`SYSTEM`、原支付渠道）；事件 `refund.requested`（payment.md 4.4）与 `aftersale.status_changed`（`change=AGREED`、`to_status=REFUNDING`，载荷按 message.md 5.5）。退款结果异步联动见第 6.2 节（模拟退款默认立即成功，页面随后显示「已退款」）。
  - 退货退款：→ `PENDING_RETURN`；写退货地址快照、`return_deadline = now + 当前 P-05`；事件 `aftersale.status_changed`（`change=AGREED`、`to_status=PENDING_RETURN`、`return_deadline`）。
  - 操作日志 `AFTERSALE_AGREE`。
- **错误码**：40001、21014、21015、21404、21409、21410

### API-280 拒绝
- **方法与路径**：`POST /api/v1/merchant/aftersales/{aftersale_no}/reject`
- **关联需求**：REQ-035 规则 2（AC5）；4.2.3（已拒绝为终态）　**关联页面**：PG-123-L2（拒绝售后）　**权限**：商家（本店）
- **请求参数**：`reject_reason`（body，必填，去首尾空白后 5–500 字，码点）；`evidence_file_ids`（body，0–6 个，`REJECT_EVIDENCE`）
- **响应字段**：`aftersale_no`、`status`（`REJECTED`）、`rejection`
- **校验顺序**：参数（40001「请填写拒绝理由（5–500 字）」）→ 归属 → 状态（21410 / 21409）→ 处理截止（21014）→ 事务：锁订单，条件更新。
- **副作用**：→ `REJECTED`（`reject_type=MERCHANT_REJECT`）；无其他进行中售后时恢复自动确认计时并重新判断结算；操作日志 `AFTERSALE_REJECT`；事件 `aftersale.status_changed`（`change=REJECTED`）。
- **错误码**：40001、21014、21404、21409、21410、26xxx

### API-281 确认收到退货
- **方法与路径**：`POST /api/v1/merchant/aftersales/{aftersale_no}/confirm-receipt`
- **关联需求**：REQ-035 规则 4、6、9（AC3、AC9）　**关联页面**：PG-123　**权限**：商家（本店）
- **响应字段**：`aftersale_no`、`status`（`REFUNDING`）
- **校验顺序**：归属 → 状态 `PENDING_RECEIPT`（否则 21409）→ now ≥ `receive_deadline` → 21014 → 事务：锁订单，条件更新。
- **副作用**：→ `REFUNDING`；插入 `pay_refund`；事件 `refund.requested`；**不发布** `aftersale.status_changed`（message.md 5.5：待商家收货 → 退款中不发布）；操作日志 `AFTERSALE_RECEIVE`。
- **错误码**：21014、21404、21409

### API-282 验货不通过
- **方法与路径**：`POST /api/v1/merchant/aftersales/{aftersale_no}/inspection-fail`
- **关联需求**：REQ-035 规则 4　**关联页面**：PG-123-L2（验货不通过）　**权限**：商家（本店）
- **请求参数**：`reject_reason`（5–500 字，40001「请填写验货不通过理由（5–500 字）」）；`evidence_file_ids`（1–6 个，缺失 → 21006）
- **校验顺序**：参数 → 归属（21404）→ 凭证 ≥ 1（21006，TL-B09：归属先于凭证，他店单据不泄露校验结果）→ 状态 `PENDING_RECEIPT`（21409）→ 收货截止（21014）→ 事务：锁订单 → 锁售后单，条件更新。
- **副作用**：→ `REJECTED`（`reject_type=INSPECTION_FAILED`）；恢复自动确认 / 重新判断结算（同 API-280）；操作日志 `AFTERSALE_INSPECTION_REJECT`；事件 `aftersale.status_changed`（`change=INSPECTION_FAILED`）。
- **错误码**：40001、21006、21014、21404、21409、26xxx

---

## 6. 定时处理与退款结果联动（无 HTTP 接口）

### 6.1 定时处理（architecture.md 3.5）
| 处理 | 判定 | 处理逻辑 | 事件 / 日志 |
|---|---|---|---|
| 售后自动同意 | `PENDING_MERCHANT` 且 `handle_deadline ≤ now` | 仅退款（含孤品与标准品的发货前退款，按 `is_before_shipment` 执行，不从原因推断）→ `REFUNDING` + `pay_refund`；退货退款 → `PENDING_RETURN`，使用店铺**默认**退货地址，`return_deadline = now + P-05`（REQ-035 规则 3、AC2、AC8） | `aftersale.status_changed`（`change=AUTO_AGREED`）；仅退款另发 `refund.requested`；日志 `AFTERSALE_AUTO_AGREE`（系统） |
| 截止前 12 小时提醒 | `PENDING_MERCHANT` 且 `handle_deadline − 12 小时 ≤ now` 且未提醒 | 置提醒标记 | `aftersale.deadline_reminder`（商家 `AFTERSALE_DEADLINE_REMIND`，REQ-043-AC2） |
| 寄回超时关闭 | `PENDING_RETURN` 且 `return_deadline ≤ now` | → `CLOSED`；无进行中售后时恢复自动确认并重新判断结算（REQ-035 规则 5、AC6） | `aftersale.status_changed`（`change=CLOSED`）；日志 `AFTERSALE_CLOSE` |
| 商家收货超时确认 | `PENDING_RECEIPT` 且 `receive_deadline ≤ now` | → `REFUNDING` + `pay_refund`（REQ-035 规则 4） | `refund.requested`；日志 `AFTERSALE_AUTO_RECEIVE` |

每条记录独立事务：锁订单 → 条件更新（与商家 / 买家操作并发时先完成者为准，REQ-035 异常与边界）。

### 6.2 退款结果联动（`payment.RefundResultListener` 的 aftersale 实现，architecture.md 5.4）
在退款结果落库的同一事务内，先锁订单：

**成功**：
1. 售后 `REFUNDING → REFUNDED`（退款时间）；订单商品 `refunded_amount += 退款金额`；发货前退款 `refunded_qty += 件数`（孤品记 1）。
2. 库存（REQ-035 规则 9）：发货前退款 → 孤品 `SOLD → ON_SALE`、标准品 SKU 库存 + 件数（AC1、AC7、AC8）；发货后且孤品，退货退款完成或该孤品累计退款 = 实付 → `SOLD → OFF_SHELF`（AC3、AC9）；发货后部分退款不变（AC10）；商品为违规下架时一律不变（条件更新影响 0 行即可）。标准品发货后退款不回补（商家手动调整）。
3. 订单：全部商品累计已退款 = 实付 → `CLOSED`（`closed_at`），结算记录如有转「已取消」由下一步完成；否则订单状态不变（AC7、AC10）。
4. 结算（`AftersaleLifecycleListener`，settlement.md 第 6 节）：结算记录为待结算时冲减并写调整明细，基数为 0 → 已取消；订单无进行中售后时重新判断可结算。订单未完成的，之后生成结算记录时按「实付 − 已退款」计算（REQ-036 规则 2）。
5. 无进行中售后时恢复自动确认计时（顺延）。
6. 事件 `aftersale.status_changed`（`change=REFUNDED`、`refund_channel`）；日志 `REFUND_SUCCEEDED`。

**失败**：售后 `REFUNDING → REFUND_FAILED`（仍属进行中售后：已发货订单不能确认收货、自动确认保持暂停，已完成订单的结算记录保持待结算，4.2.3）；事件 `aftersale.status_changed`（`change=REFUND_FAILED`）；日志 `REFUND_FAILED`。之后由运营在 PG-233 重新发起（payment.md API-237）。

---

## 7. 覆盖检查
| 需求 / 验收标准 | 承载 |
|---|---|
| REQ-034-AC1、AC9、AC11、AC14 | API-270（选项与金额规则）、API-271 |
| REQ-034-AC2、AC7、AC12 | API-270、API-271（`original_aftersale_no`） |
| REQ-034-AC3、AC13、REQ-037-AC8 | API-270 `EXPIRED`；trade.md 订单详情 `aftersale_entry`；API-271 第 5 步 21008 |
| REQ-034-AC4、AC5、AC6、AC10 | API-271 第 7～9 步（21006、21004、21007、21003） |
| REQ-034-AC8 | API-271 第 6 步 21001 |
| REQ-034-AC15 | API-271 第 6 步 21002（先按订单状态分支） |
| REQ-035-AC1、AC3、AC7～AC10 | API-279、API-281 + 6.2 联动 |
| REQ-035-AC2、AC6、AC8 | 6.1 自动同意 / 自动关闭 |
| REQ-035-AC4 | 6.2 失败 → `REFUND_FAILED`；payment.md API-235～API-237 |
| REQ-035-AC5 | API-280（40001 理由 5–500 字） |
| REQ-033-AC3、AC4 | API-271 暂停、API-274 / 6.1 / 6.2 恢复顺延 |
| REQ-037-AC3、AC7 | API-274 重新判断；6.2 冲减 |
| REQ-046-AC2、AC5 | 6.2 + payment.md 6.3（按原渠道退款）；API-273 / API-278 `refund_records` |

页面：PG-020 售后页签（API-272）、PG-021 售后入口与售后记录（trade.md API-200 中的 4.1、4.3）、PG-022（API-270、API-271）、PG-023 / L1 / L2（API-273～API-275）、PG-122（API-276、API-277）、PG-123 / L1 / L2（API-278～API-282）。

## 8. 交接
| 对象 | 内容 |
|---|---|
| 数据库包（D） | (1) `as_aftersale` 需（`apply_seq` 不落库，按 `order_item_id` 计数派生）：`handle_deadline` / `return_deadline` / `receive_deadline`、截止提醒标记、退货地址快照、退货物流、拒绝类型 / 理由 / 凭证 JSON、原售后单 ID、`is_before_shipment`、`refund_qty`；(2) 索引：`(status, handle_deadline)`、`(status, return_deadline)`、`(status, receive_deadline)`、`(order_item_id, status)`、`(shop_id, status, created_at)`、`(buyer_id, created_at)`；(3) 操作日志动作：`AFTERSALE_APPLY`、`AFTERSALE_AGREE`、`AFTERSALE_AUTO_AGREE`、`AFTERSALE_REJECT`、`AFTERSALE_INSPECTION_REJECT`、`AFTERSALE_RETURN_SHIP`、`AFTERSALE_RECEIVE`、`AFTERSALE_AUTO_RECEIVE`、`AFTERSALE_CANCEL`、`AFTERSALE_CLOSE`、`AFTERSALE_DEADLINE_REMIND`、`REFUND_SUCCEEDED`、`REFUND_FAILED` |
| A1 · shop.md | 本店退货地址列表与默认地址的读取（service 层，API-278 `return_address_options`、自动同意取默认地址） |
| A1 · system.md | 凭证用途 `AFTERSALE_EVIDENCE`、`REJECT_EVIDENCE` 的上传与签名下载 |
| A3 · guide.md / supervise.md | `AftersaleSummary`（4.1）、`AftersaleDetail`（4.2，运营视图）、`AftersaleEntry`（4.3） |
| A3 · message.md | `aftersale.created`、`aftersale.status_changed`（7 种 `change`）、`aftersale.deadline_reminder`、`aftersale.return_shipped` 载荷按 message.md 5.5 |
