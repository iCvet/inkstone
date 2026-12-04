# 接口详情 · G14 站内消息、推送与待办（message）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.2 |
| 状态 | 已评审 |
| 负责角色 | 架构师 |
| 依据 | PRD V1.4（CHG-004：REQ-033 规则 2、AC5）；PRD V1.3（REQ-043（含 CHG-003：规则 1 监管类消息、异常与边界、AC4～AC7）、REQ-045；REQ-024 规则 6；REQ-042 规则 4；REQ-002 规则 5 / AC3；NFR-008、NFR-013）；交互说明 V1.1（`pages/buyer-service.md` PG-043、PG-055、PG-062、PG-063；`pages/merchant.md` PG-104、PG-131；`pages/ops.md` PG-202；ux-spec 5.7.2～5.7.4、5.7.7、6.7、6.10）；architecture.md V0.5（3.2、3.5、3.7、3.9、ADR-007、ADR-015）；api.md V0.4（1.2、1.3、1.4、1.11、第 4 节）；database.md V0.5（4.46、5.14、5.19）；技术评审记录 `reviews/design-review-v0.4.md` |
| 更新日期 | 2026-12-03 |

> 本册是 api.md 第 4 节 G14 的分册，遵守 api.md 第 1、2 节。编号段 API-370～API-389，本版使用 API-370～API-381，API-382～API-389 保留。按 architecture.md 第 12 节交接点 3、4，本册**统一定义**：WebSocket 连接、事件信封与全部推送载荷（5.1）；全部通知类事件（database.md 5.19 中消费方为 message 的 20 个事件）的载荷（5.5）与站内消息 / 桌面通知文案模板（5.6）。生产这些事件的分组（A1、A2、A3）只在「副作用」中引用事件类型，并按 5.5 提供载荷字段。

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿（P3 第二部分 · 包 A3）：本组约定；24xxx 错误码；12 个接口（买家消息 4、商家消息 4、首页待办 2、WebSocket 2）；共享结构：WebSocket 信封与事件、站内消息项、跳转目标、桌面通知、18 个通知事件载荷、站内消息与桌面通知文案模板、文案渲染规则、读端口 | 架构师 | — |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：登记用户决策 MQ-01～MQ-03（按推荐）；桌面通知合并方式已同步到 architecture.md 3.7；`DashboardContributor`、`NoticeTargetChecker` 已登记于 architecture.md 3.2；跳转目标 `CASHIER` 与 `ARCHIVE` 的 `target_ref` 口径已登记于 database.md 5.14 | 架构师 | — |
| V0.3 | 2026-11-28 | 按技术评审 design-review-v0.4 修订：(1) TL-A11（框架 api.md V0.4）WebSocket 端点改为 `/api/v1/buyer/ws`、`/api/v1/merchant/ws`（API-380 / 381、5.1.1；各端 Cookie Path 已收窄到各自接口前缀）；(2) PM-D05（用户已决策）新增事件 `product.violation_lifted`、`shop.unfrozen` 的载荷与商家站内消息模板（`PRODUCT_VIOLATION_LIFTED`、`SHOP_UNFROZEN`，database.md V0.5 已登记），通知事件由 18 个增至 20 个；(3) PM-D13 售后桌面通知内容以 PG-063 为准：「{商品名}（{售后单号}，{时刻}）」；(4) PM-D01 新增第 7 节「验收标准 → 承载」（REQ-043、REQ-045、REQ-024-AC2 末段）；(5) TL-B04 / B15：NoticeItem 改用列名 `read_at`，商家首页 `service_hours_text` → `cs_hours`、店铺对象 `ShopBrief`，类型按 api.md 1.4 写作 `object（结构名）` / `array（元素类型）`；(6) PM-D09 / TL-B20：已决策事项改为结论、依据版本更新 | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-11-28 | CHG-003 联动（已批准）：(1) D3 5.5 `product.violation_lifted` 载荷增加 `shop_frozen`（生产方 API-353 在状态事务内读取的店铺状态快照）；5.6 商家 `to_status = OFF_SHELF` 拆为店铺营业中 / 冻结中两行，冻结中正文「……当前为「已下架」，店铺解除冻结后可以重新上架」；(2) D2 第 7 节补 REQ-043-AC4～AC7 承载行，删除「随 CHG-003 补入 PRD 后再补验收标准」说明；(3) D5 5.3 `PRODUCT` 目标注明商家端按 product.md API-070 `product_id` 定位（列表只显示该商品 +「已定位：{商品名}」+「查看全部」）；(4) API-376 关联需求补 AC4、AC6；(5) 2026-11-30 按交互联动：1.2 与 API-376 中商家端目标不存在由「留在 PG-131 页内提示」改为「PG-131 显示『内容已不存在』结果态」，`target_exists` 不变 | 架构师 | CHG-003 |
| V1.2 | 2026-12-03 | CHG-004 联动（已批准，PRD V1.4）项 14：5.5 `order.auto_confirmed` 生产方由 fulfillment 改为 trade（`TradeOrderService.completeReceipt`，由自动确认扫描或截止后买家点击确认收货触发）；载荷、站内消息 `ORDER_AUTO_CONFIRMED` 与文案不变（截止后由买家点击触发的完成同样发本事件，不发 `order.confirmed`） | 架构师 | CHG-004 |

---

## 1. 本组约定

### 1.1 站内消息的生成
- 业务事务内发布通知事件（写事务外发表）→ 投递到 RabbitMQ 队列 `inkstone.notice` → message 消费者按 5.6 的模板渲染标题与正文，写入 `msg_notice`（「事件 ID + 接收方类型 + 接收方 ID」唯一，重复投递即忽略）→ 消费事务提交后推送 `notice.created`（architecture.md 3.9、ADR-015）。
- 因此站内消息相对业务操作是**异步**的（正常 1 秒内；MQ 故障时延迟、恢复后补投），业务结果不受影响。验收「未读数加 1」「出现消息」类 AC 时以接口查询为准（REQ-043-AC1、AC2）。
- 接收方：买家（`receiver_type = BUYER`，买家 ID）、商家（`MERCHANT`，**商家账号 ID**，即 `acc_merchant.id`）。运营后台没有站内消息（database.md 5.14）。入驻申请人看不到消息中心（PG-131、PM-M08）。
- 排序与展示时间：按**事件发生时间**（信封 `occurred_at`）倒序（architecture.md 3.9.2「业务逻辑不依赖消息到达顺序」）。
- 保留 90 天，由每日清理任务物理删除（REQ-043 规则 2、architecture.md 3.5）。
- 消息正文是渲染好的文字，事后修改业务数据不改已生成的消息；正文不含收货地址和完整手机号，金额只出现在本人的退款 / 结算类消息中（PG-043、NFR-008）。

### 1.2 跳转与目标不存在
点击消息调用「打开」接口：先标记已读，再返回跳转目标与 `target_exists`。目标不存在时买家端进入 PG-055「内容已不存在」，商家端 PG-131 显示「内容已不存在」结果态（整页结果态，不新增页面；交互说明 PG-131，CHG-003）（REQ-043 异常与边界）。目标是否存在由读端口判断（5.8）；订单、售后单、客服会话、结算记录、店铺、入驻申请不会被物理删除，始终存在；商品与文化档案在商品「已删除」后视为不存在。

### 1.3 首页待办
PG-104、PG-202 的待办卡片「只用已有数据计数并跳转，不做经营报表」（UQ-03）。各计数由数据所属模块通过读端口提供（5.8），message 汇总；单个计数失败只影响该卡片（`available = false`，PG-202「单卡失败只影响该卡」）。

### 1.4 迭代
| 能力 | 迭代 |
|---|---|
| 首页待办 API-378、API-379（各卡片按页面迭代说明逐步出现） | 1A |
| 站内消息 API-370～API-377、`/api/v1/buyer/ws`、`/api/v1/merchant/ws`（消息推送） | S2 |
| 客服推送、商家在线 | S3 |
| 桌面通知 `desktop.notify` | S4 |

各事件的站内消息随产生事件的功能上线（REQ-043「标注了迭代号的事件随对应功能上线」）。

---

## 2. 错误码（24xxx，本包分配）
| 错误码 | HTTP | 文案 | 触发 | 前端处理 |
|---|---|---|---|---|
| 24404 | 404 | 消息不存在 | 消息不存在、已过保留期或不属于当前账号（NFR-007） | Toast 后刷新列表 |

- 「跳转目标已不存在」不作为错误码返回：打开接口已成功标记已读，以 `target_exists = false` 表示（1.2）。
- WebSocket 握手与连接期间的错误用关闭码表示（5.1.5），不使用业务错误码。

---

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 迭代 | 关联需求 | 页面 |
|---|---|---|---|---|---|---|---|
| API-370 | GET | `/api/v1/buyer/notices` | 买家消息列表 | 买家 | S2 | REQ-043 规则 1、2 | PG-043 |
| API-371 | GET | `/api/v1/buyer/notices/unread-count` | 买家未读数 | 买家 | S2 | REQ-043 规则 2、AC3 | 页头「消息」角标、PG-051、PG-043 |
| API-372 | POST | `/api/v1/buyer/notices/{notice_id}/open` | 打开消息（标记已读并取跳转目标） | 买家 | S2 | REQ-043 规则 2、异常与边界、AC1 | PG-043 → PG-021 / PG-023 / PG-042 / PG-012 / PG-055 |
| API-373 | POST | `/api/v1/buyer/notices/read-all` | 买家全部已读 | 买家 | S2 | REQ-043 规则 2、AC3 | PG-043 |
| API-374 | GET | `/api/v1/merchant/notices` | 商家消息列表 | 商家 | S2 | REQ-043 规则 1、2 | PG-131 |
| API-375 | GET | `/api/v1/merchant/notices/unread-count` | 商家未读数 | 商家 | S2 | REQ-043 规则 2、AC3 | 顶栏「消息」角标、PG-104、PG-131 |
| API-376 | POST | `/api/v1/merchant/notices/{notice_id}/open` | 打开消息（商家） | 商家 | S2 | REQ-043 规则 1、2、异常与边界、AC2、AC4、AC6 | PG-131 → PG-121 / PG-123 / PG-130 / PG-110 / PG-114 / PG-141 / PG-104 |
| API-377 | POST | `/api/v1/merchant/notices/read-all` | 商家全部已读 | 商家 | S2 | REQ-043 规则 2、AC3 | PG-131 |
| API-378 | GET | `/api/v1/merchant/dashboard` | 商家首页（店铺概况与待办） | 商家 | 1A | REQ-002-AC1；REQ-042 规则 2（冻结说明）；UQ-03 | PG-104 |
| API-379 | GET | `/api/v1/ops/dashboard` | 运营首页待办 | 运营 | 1A | REQ-002；UQ-03 | PG-202 |
| API-380 | GET（WebSocket 升级） | `/api/v1/buyer/ws` | 买家实时推送通道 | 买家 | S2 | REQ-043、REQ-024、REQ-045 | PG-043、PG-042、PG-063 及全部买家端页面 |
| API-381 | GET（WebSocket 升级） | `/api/v1/merchant/ws` | 商家实时推送通道 | 商家 | S2 | REQ-043、REQ-024 规则 5 | PG-131、PG-130 及全部商家后台页面 |

---

## 4. 接口详情

### API-370 买家消息列表
- **方法与路径**：`GET /api/v1/buyer/notices`
- **说明**：本人消息，按事件发生时间倒序；只含 90 天内的消息。
- **关联需求**：REQ-043（规则 1、2）
- **关联页面**：PG-043
- **权限**：买家
- **请求参数**：`page`、`page_size`（query，默认 20，上限 50）
- **响应字段**：分页结构（api.md 1.5），`items` 为 NoticeItem（5.2）；另有 `unread_count`
- **响应示例**：
  ```json
  { "code": 0, "message": "ok", "data": {
      "items": [ { "notice_id": 80021, "event_type": "AFTERSALE_AGREED", "category": "AFTERSALE", "title": "商家已同意您的售后申请",
                   "content": "售后单 SH2026112609300001（端石 · 卧牛镇纸）商家已同意退货退款，请在 2026-12-03 15:12:40 前寄回商品。",
                   "target_type": "AFTERSALE", "target_ref": "SH2026112609300001", "read_at": null, "occurred_at": "2026-11-26T15:12:40+08:00" } ],
      "total": 10, "page": 1, "page_size": 20, "unread_count": 3 },
    "request_id": "…", "server_time": "2026-11-26T22:10:00+08:00" }
  ```
- **副作用**：无
- **错误码**：40101

### API-371 买家未读数
- **方法与路径**：`GET /api/v1/buyer/notices/unread-count`
- **说明**：页面加载与 WebSocket 重连后调用；实时变化由 `notice.created` / `notice.unread_count` 推送（5.1）。前端 > 99 显示「99+」。
- **关联需求**：REQ-043（规则 2、AC3）
- **关联页面**：页头角标、PG-051、PG-043
- **权限**：买家
- **响应字段**：`unread_count`（int，不截断）
- **副作用**：无
- **错误码**：40101

### API-372 打开消息（买家）
- **方法与路径**：`POST /api/v1/buyer/notices/{notice_id}/open`
- **说明**：点击消息时调用：未读则标为已读，返回跳转目标（1.2）。前端按 5.3 把目标映射到页面；`target_exists = false` 时进入 PG-055。
- **关联需求**：REQ-043（规则 2、异常与边界、AC1）
- **关联页面**：PG-043、PG-055
- **权限**：买家（本人消息）
- **请求参数**：`notice_id`（path）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `notice_id` | integer | — |
  | `read_at` | string | 已读时刻（原本已读则为原时刻） |
  | `unread_count` | integer | 操作后的未读数 |
  | `target_type`、`target_ref` | string | 5.3 |
  | `target_exists` | boolean | 目标是否仍存在 |

- **幂等**：已读的消息重复打开只返回目标，未读数不变
- **副作用**：`msg_notice.read_at`；未读数变化时推送本人其他连接 `notice.unread_count`
- **错误码**：40101、24404

### API-373 买家全部已读
- **方法与路径**：`POST /api/v1/buyer/notices/read-all`
- **说明**：不需要二次确认（PG-043）。只处理调用时刻之前的未读消息。
- **关联需求**：REQ-043（规则 2、AC3）
- **关联页面**：PG-043
- **权限**：买家
- **响应字段**：`updated_count`（本次标记的条数）、`unread_count`（0）
- **幂等**：没有未读时 `updated_count = 0`
- **副作用**：批量写已读时刻；推送本人其他连接 `notice.unread_count`
- **错误码**：40101

### API-374 商家消息列表
- **方法与路径**：`GET /api/v1/merchant/notices`
- **说明**：同 API-370，接收方为当前商家账号；页面按 `category` 显示类别标签（订单 / 售后 / 客服 / 文化档案 / 结算 / 平台监管 / 入驻）。
- **关联需求**：REQ-043（规则 1、2）
- **关联页面**：PG-131
- **权限**：商家（入驻申请人 → 40302；店铺冻结照常可用）
- **请求参数**：`category`（query，可选，5.2 分类编码）、`page`、`page_size`
- **响应字段**：同 API-370
- **副作用**：无
- **错误码**：40101、40302、40001

### API-375 商家未读数
- **方法与路径**：`GET /api/v1/merchant/notices/unread-count`
- **说明**：同 API-371。前端在非用户主动触发的场景（页面初始化后的刷新、WebSocket 重连后补拉）请求时带 `X-Background-Request: 1`，不刷新 2 小时空闲计时（REQ-002-AC3）。
- **关联需求**：REQ-043（规则 2、AC3）
- **关联页面**：顶栏角标、PG-104、PG-131
- **权限**：商家
- **响应字段**：`unread_count`
- **副作用**：无
- **错误码**：40101、40302

### API-376 打开消息（商家）
- **方法与路径**：`POST /api/v1/merchant/notices/{notice_id}/open`
- **说明**：同 API-372；`target_exists = false` 时 PG-131 显示「内容已不存在」结果态（1.2）。
- **关联需求**：REQ-043（规则 1 监管类消息跳转、规则 2、异常与边界、AC2、AC4、AC6）
- **关联页面**：PG-131
- **权限**：商家（本账号消息）
- **响应字段**：同 API-372
- **副作用**：同 API-372
- **错误码**：40101、40302、24404

### API-377 商家全部已读
- **方法与路径**：`POST /api/v1/merchant/notices/read-all`
- **关联需求**：REQ-043（规则 2、AC3：120 条未读 → 全部已读后角标消失）
- **关联页面**：PG-131
- **权限**：商家
- **响应字段**：同 API-373
- **副作用**：同 API-373
- **错误码**：40101、40302

### API-378 商家首页（店铺概况与待办）
- **方法与路径**：`GET /api/v1/merchant/dashboard`
- **说明**：PG-104 欢迎区、冻结说明与 4 张待办卡片。计数口径由数据所属模块定义（下表「口径来源」），本接口只汇总（1.3）。
- **关联需求**：REQ-002（AC1 显示店铺名）、REQ-042（规则 2，冻结原因对商家可见）、UQ-03、C-Q8
- **关联页面**：PG-104
- **权限**：商家（入驻申请人 → 40302，页面显示申请人无权限态；店铺冻结照常可用）
- **响应字段**：

  | 字段 | 类型 | 说明 | 口径来源 |
  |---|---|---|---|
  | `shop` | object（ShopBrief） | `{shop_id, shop_name, logo_url}` |
  | `shop_status` | string | `OPEN` / `FROZEN`（`shop.status`） |
  | `cs_hours` | string \| null | 客服时间说明（`shop.cs_hours`） |
  | `account_masked` | string | 脱敏商家账号（138****0101） | shop、account |
  | `freeze` | object \| null | 冻结时：`{frozen_reason, frozen_at, records}`；`records` 为冻结 / 解冻的操作记录，商家端操作人显示「平台」、不出现运营账号（ux-spec 5.7.4、6.17） | shop、system |
  | `pending_shipment` | object | `{count, with_pending_refund_count, available}`：本店「待发货」订单数（与「订单管理」角标一致）及其中有待处理退款申请的笔数（附加说明「3 笔，其中 1 笔有待处理的退款申请」） | trade / aftersale（A2） |
  | `pending_aftersale` | object | `{count, nearest_handle_deadline, is_urgent, available}`：「待商家处理」售后单数（C-Q8）、最近的处理截止时刻、是否 ≤ 12 小时（数字标红） | aftersale（A2），S2 |
  | `rejected_archive` | object | `{count, available}`：状态为「已驳回」的档案版本数 | culture（A1） |
  | `unread_notice` | object | `{count, available}`：站内消息未读数（与顶栏一致） | message，S2 |

  `available = false` 时该卡片数字位显示「—」与「加载失败，重试」；功能尚未上线的卡片由前端按迭代隐藏。
- **响应示例**：
  ```json
  { "code": 0, "message": "ok", "data": {
      "shop": { "shop_id": 1, "shop_name": "墨石斋", "logo_url": "/files/pub/2026/11/a1b2.webp" }, "shop_status": "OPEN", "cs_hours": "每日 9:00–21:00", "account_masked": "138****0101",
      "freeze": null,
      "pending_shipment": { "count": 3, "with_pending_refund_count": 1, "available": true },
      "pending_aftersale": { "count": 1, "nearest_handle_deadline": "2026-11-23T11:30:00+08:00", "is_urgent": false, "available": true },
      "rejected_archive": { "count": 1, "available": true },
      "unread_notice": { "count": 0, "available": true } },
    "request_id": "…", "server_time": "2026-11-21T14:36:00+08:00" }
  ```
- **副作用**：无
- **错误码**：40101、40302

### API-379 运营首页待办
- **方法与路径**：`GET /api/v1/ops/dashboard`
- **关联需求**：REQ-002（运营登录后进入首页）、UQ-03
- **关联页面**：PG-202
- **权限**：运营
- **响应字段**：

  | 字段 | 类型 | 说明 | 口径来源 |
  |---|---|---|---|
  | `operator_display` | string | 「运营管理员（admin）」 | account |
  | `pending_archive_review` | object | `{count, available}`：档案版本「待审核」数 | culture（A1） |
  | `pending_application` | object | `{count, available}`：入驻申请「待审核」数 | shop（A1），S3 |
  | `refund_exception` | object | `{count, aftersale_refund_failed_count, return_back_failed_count, available}`：售后「退款异常」+ 退回单「退回失败」（说明「售后退款异常 1 · 异常款项退回失败 2」） | aftersale、payment（A2） |
  | `settleable` | object | `{count, merchant_amount_total, available}`：「可结算」记录数与商家应得合计（金额字符串） | settlement（A2），S2 |

- **副作用**：无
- **错误码**：40101

### API-380 买家实时推送通道
- **方法与路径**：`GET /api/v1/buyer/ws`（HTTP Upgrade 为 WebSocket；演示 / 测试环境为 `wss://{穿透地址}/api/v1/buyer/ws`；Cookie `INK_B_SID` 的 Path 为 `/api/v1/buyer/`，端点必须在该前缀下，api.md V0.4）
- **说明**：服务端 → 客户端推送站内消息、客服消息、商家在线状态与桌面通知事件；客户端 → 服务端只有心跳。连接、信封、事件、心跳、关闭码与重连规则见 5.1。
- **关联需求**：REQ-043（实时角标）、REQ-024（规则 2、5，多端同步、在线状态）、REQ-045（规则 1～5）
- **关联页面**：全部买家端页面（登录后建立）；PG-043、PG-042、PG-063
- **权限**：买家（Cookie `INK_B_SID`）；游客不建立连接
- **副作用**：无（不刷新会话活跃时间）
- **错误码**：关闭码 4401、4403、4408（5.1.5）

### API-381 商家实时推送通道
- **方法与路径**：`GET /api/v1/merchant/ws`（Cookie `INK_M_SID` 的 Path 为 `/api/v1/merchant/`）
- **说明**：商家后台各页面登录后建立；客服工作台页面另发送 `cs.workbench.open` 登记在线（cs.md 5.5）。心跳与推送**不刷新**后台 2 小时空闲计时（REQ-002-AC3）。
- **关联需求**：REQ-043、REQ-024（规则 4、5；AC4）
- **关联页面**：全部商家后台页面；PG-130、PG-131
- **权限**：商家（Cookie `INK_M_SID`；入驻申请人 → 关闭码 4403；店铺冻结照常连接）
- **副作用**：工作台连接登记 / 移除（Redis 在线登记，cs.md 5.5）
- **错误码**：关闭码 4401、4403、4408

---

## 5. 共享结构（供全部分组引用）

### 5.1 WebSocket

#### 5.1.1 连接与鉴权
| 项 | 规则 |
|---|---|
| 端点 | `/api/v1/buyer/ws`、`/api/v1/merchant/ws`（运营后台不建连接，api.md 1.11；端点放在各端接口前缀下，使收窄 Path 后的会话 Cookie 能随握手发送，TL-A11） |
| 鉴权 | 握手请求携带的会话 Cookie（`INK_B_SID` / `INK_M_SID`）；会话无效 → 关闭 4401 |
| 来源校验 | 握手请求 `Origin` 必须属于允许来源（`INKSTONE_PUBLIC_BASE_URL` 与本机开发地址，api.md 1.3），否则关闭 4403（防跨站 WebSocket 劫持） |
| 客户端类型 | Windows 客户端由 Electron 为全部请求（含 WebSocket 握手）注入 `X-Inkstone-Client: desktop/<版本>`（ADR-010）；带此头的买家连接标记为「桌面连接」，只有桌面连接接收 `desktop.notify` |
| 会话复核 | 连接期间服务端在收到心跳时复核会话（经 60 秒会话缓存）；会话已失效（退出、过期、后台 2 小时无操作）→ 关闭 4401。心跳与推送不更新会话活跃时间 |
| 多连接 | 同一账号可有多个连接（多标签页、多浏览器、客户端）；推送投给该账号的全部连接（`desktop.notify` 只投桌面连接） |
| 跨实例 | 推送发布到 Redis Pub/Sub 频道 `ink:{env}:ws:push`，各实例投给本机连接；Redis 不可用时只投本实例（architecture.md 3.7） |
| 时机 | 由业务写入触发的推送一律在事务提交后发出（REST 写操作：`AFTER_COMMIT`；MQ 消费者：消费事务提交后） |
| 保证 | 最多一次、不补发；业务状态以接口查询为准（api.md 1.11） |

#### 5.1.2 信封
- 服务端 → 客户端：`{ "type": "<事件类型>", "id": "evt_<UUID>", "ts": "<ISO 8601 +08:00>", "data": { … } }`（api.md 1.11）。
- 客户端 → 服务端：`{ "type": "<类型>" }`，单条 ≤ 1KB；未知类型忽略（记 WARN）。

#### 5.1.3 客户端 → 服务端
| type | 发送方 | 时机 | 服务端处理 |
|---|---|---|---|
| `ping` | 买家、商家 | 每 25 秒 | 回 `pong`；续期连接与工作台登记（60 秒过期）；复核会话 |
| `cs.workbench.open` | 商家 | 进入客服工作台 PG-130、及重连成功后仍在 PG-130 时 | 把本连接登记为工作台连接；回 `cs.workbench.state`；实际在线状态变化时推送 `cs.presence.changed` |
| `cs.workbench.close` | 商家 | 离开 PG-130 | 取消登记（30 秒宽限后生效）；回 `cs.workbench.state` |

#### 5.1.4 服务端 → 客户端事件
| type | 接收方 | 触发 | data |
|---|---|---|---|
| `connected` | 买家、商家 | 握手成功 | `{connection_id, heartbeat_interval_seconds: 25, is_desktop}` |
| `pong` | 买家、商家 | 收到 `ping` | `{}` |
| `notice.created` | 买家、商家 | 消费者写入一条站内消息（REQ-043） | `{notice: NoticeItem, unread_count}` |
| `notice.unread_count` | 买家、商家 | 打开消息 / 全部已读改变了未读数（多标签页同步） | `{unread_count}` |
| `cs.message.created` | 买家、商家（会话双方的全部连接） | 新客服消息、系统提示、转人工记录（cs.md 1.7） | `{conversation_id, message: CsMessage}`（按接收方视角组装：商家端脱敏、不含 `MERCHANT_BUSY`；`client_msg_id` 供发送页去重，cs.md 5.1） |
| `cs.message.read` | 会话另一方 | 一方标记已读（API-175 / API-185） | `{conversation_id, reader_type: BUYER \| MERCHANT, read_at}` |
| `cs.conversation.updated` | 买家、商家 | 会话最后消息、未读数变化 | 买家：`{conversation: BuyerConversationItem, total_unread_count}`；商家：`{conversation: MerchantConversationItem, conversation_unread_total, leave_unreplied_count}`（cs.md 5.2） |
| `cs.presence.changed` | 与该店铺有会话、当前在线的买家 | 商家实际在线状态变化（cs.md 5.5） | `{shop_id, is_online}` |
| `cs.workbench.state` | 商家（发起的连接） | 回应 `cs.workbench.open` / `close` | `{online_pref, is_online}` |
| `desktop.notify` | 买家桌面连接 | 桌面通知事件（REQ-045 规则 1） | 5.4 |

#### 5.1.5 关闭码与重连
| 关闭码 | 含义 | 客户端行为 |
|---|---|---|
| 4401 | 未登录或会话已失效 | 不自动重连；下次用户操作时按接口 40101 / 40102 处理（后台提示「登录已过期，请重新登录」） |
| 4403 | 来源不允许，或账号不能使用推送（入驻申请人） | 不重连 |
| 4408 | 60 秒未收到心跳 | 重连 |
| 1001 / 1011 | 服务端重启 / 异常 | 重连 |

- 重连采用指数退避：1、2、4、8、16 秒，之后每 30 秒，±20% 随机抖动；页面不可见时可暂停。
- 重连成功后客户端重新拉取：未读数（API-371 / API-375）；在客服页面时的会话列表与当前会话新消息（cs.md API-170 / API-180、API-173 / API-183 的 `after_message_id`）；商家在 PG-130 时重新发送 `cs.workbench.open`。商家后台这些补拉请求带 `X-Background-Request: 1`。

### 5.2 NoticeItem（站内消息项）
| 字段 | 类型 | 说明 |
|---|---|---|
| `notice_id` | integer | — |
| `event_type` | string | database.md 5.14 的站内消息事件编码（如 `ORDER_SHIPPED`） |
| `category` | string | 由 `event_type` 推出（下表），商家端用于类别标签与筛选 |
| `title` | string | 标题（5.6） |
| `content` | string | 正文（5.6），页面最多显示 2 行 |
| `target_type`、`target_ref` | string | 跳转目标（5.3） |
| `read_at` | string \| null | 已读时刻（`msg_notice.read_at`）；null = 未读 |
| `occurred_at` | string | 事件发生时间（展示与排序） |

| `category` | 中文 | `event_type` |
|---|---|---|
| `ORDER` | 订单 | `ORDER_PAID`、`ORDER_TIMEOUT_CANCELLED`、`ORDER_SHIPPED`、`ORDER_AUTO_CONFIRMED`、`RETURN_BACK_DONE`（买家）；`NEW_PAID_ORDER`、`ORDER_CONFIRMED`（商家） |
| `AFTERSALE` | 售后 | `AFTERSALE_AGREED`、`AFTERSALE_REJECTED`、`AFTERSALE_REFUNDED`、`AFTERSALE_REFUND_FAILED`、`AFTERSALE_CLOSED`（买家）；`NEW_AFTERSALE`、`AFTERSALE_DEADLINE_REMIND`、`RETURN_SHIPPED`（商家） |
| `CS` | 客服 | `CS_REPLIED`（买家）；`NEW_LEAVE_MESSAGE`（商家） |
| `ARCHIVE` | 文化档案 | `ARCHIVE_REVIEWED` |
| `SETTLEMENT` | 结算 | `SETTLEMENT_SETTLED` |
| `SUPERVISION` | 平台监管 | `PRODUCT_VIOLATION`、`PRODUCT_VIOLATION_LIFTED`、`SHOP_FROZEN`、`SHOP_UNFROZEN` |
| `APPLICATION` | 入驻 | `APPLICATION_REVIEWED` |

### 5.3 跳转目标
| `target_type` | `target_ref` | 买家端页面 | 商家端页面 | 可能不存在 |
|---|---|---|---|---|
| `ORDER` | 订单号 | PG-021 | PG-121 | 否 |
| `AFTERSALE` | 售后单号 | PG-023 | PG-123 | 否 |
| `CS_CONVERSATION` | 客服会话 ID | PG-042 该会话 | PG-130 该会话 | 否 |
| `PRODUCT` | 商品 ID | — | PG-110（定位该商品：前端以 `target_ref` 作为 product.md API-070 的 `product_id` 查询，列表只显示该商品，顶部「已定位：{商品名}」+「查看全部」（去掉 `product_id` 重新查询），REQ-043 规则 1，CHG-003） | 是（商品已删除；`target_exists = false` 时不跳转，按 1.2 提示） |
| `ARCHIVE` | 商品 ID | — | PG-114 | 是（商品已删除） |
| `SETTLEMENT` | 结算记录号 | — | PG-141 | 否 |
| `SHOP` | 店铺 ID | — | PG-104 | 否 |
| `APPLICATION` | 入驻申请 ID | — | PG-103 | 否（本版不生成此目标，见 5.6 `application.reviewed`） |
| `CASHIER` | 订单号 | PG-012（仅桌面通知，不进站内消息） | — | 否 |

### 5.4 desktop.notify（桌面通知事件）
REQ-045：只推送给买家的桌面连接；客户端按本地设置（PG-062：总开关 + 「客服消息」「订单通知」「售后通知」三个分类开关）与系统勿扰 / 通知权限决定是否弹出；客户端未运行时不补发（REQ-045 规则 5）。

| 字段 | 类型 | 说明 |
|---|---|---|
| `category` | string | `CS_REPLY` / `ORDER_SHIPPED` / `AFTERSALE_CHANGED` / `PAY_REMINDER`（database.md 5.14） |
| `title` | string | 通知标题（5.6） |
| `body` | string | 通知内容：只含事件与商品名称，不含金额和地址（REQ-045 规则 4） |
| `target` | object | `{target_type, target_ref}`（5.3），点击后客户端窗口前置并打开对应页面（REQ-045 规则 2） |
| `merge_key` | string | 合并键：`CS_REPLY` 为 `cs:{conversation_id}`；其他为事件 ID（不合并） |
| `merged_count` | integer | 同一 `merge_key` 在 1 分钟窗口内的第几条（≥ 1） |
| `event_id` | string | 来源事件 ID |
| `occurred_at` | string | — |

| `category` | 所属本地开关（PG-062） |
|---|---|
| `CS_REPLY` | 客服消息 |
| `ORDER_SHIPPED`、`PAY_REMINDER` | 订单通知 |
| `AFTERSALE_CHANGED` | 售后通知 |

**合并**（REQ-045 异常与边界「同一会话 1 分钟内的多条回复合并为一条」，PG-063「墨石斋回复了您（3 条新消息）」）：消费者对 `CS_REPLY` 用 Redis 计数 `ink:{env}:msg:dn:{buyer_id}:{conversation_id}`（首次 `INCR` 时设 60 秒过期）得到 `merged_count`，每条回复都推送；客户端收到同一 `merge_key` 时关闭上一条通知、显示新的一条，`merged_count > 1` 时标题加「（{n} 条新消息）」。Redis 不可用时 `merged_count` 恒为 1，客户端仍按 `merge_key` 替换显示（不显示条数）。（architecture.md V0.4 3.7 已按本节改为「每条推送 + 合并键替换显示」，MQ-03 用户已确认。）

### 5.5 通知事件载荷
**信封**（architecture.md 3.9.2）：`event_id`（UUID）、`event_type`（database.md 5.19）、`occurred_at`、`aggregate_type`、`aggregate_id`、`payload`。以下只定义 `payload`。

**通用要求**：
- 字段名 snake_case；金额为字符串（`"6800.00"`）；时刻为 ISO 8601（`+08:00`）。
- 载荷只放标识与渲染所需的快照；**不得**包含完整手机号、收货地址、身份证、收款账户（architecture.md 6.1）。
- 必须带接收方标识：买家消息带 `buyer_id`；商家消息带 `merchant_id`（商家账号 ID）。
- 生产方在业务事务内发布；新增字段向后兼容（消费者忽略未知字段）。

**订单类公共字段**（标「订单公共」的事件都包含）：

| 字段 | 类型 | 说明 |
|---|---|---|
| `order_id` | integer | — |
| `order_no` | string | 16 位订单号 |
| `buyer_id` | integer | — |
| `shop_id` | integer | — |
| `shop_name` | string | — |
| `merchant_id` | integer | 店铺的商家账号 ID |
| `first_product_name` | string | 订单首个商品的名称快照（标准品不含规格） |
| `product_line_count` | integer | 订单商品行数（用于「等 N 种商品」，5.7） |

| 事件类型 | 生产方（分册） | aggregate | payload 字段（除公共字段外） |
|---|---|---|---|
| `order.paid` | payment（A2 payment.md） | `ORDER` / 订单 ID | 订单公共；`paid_at`。合并支付时**每个订单一条**事件 |
| `order.timeout_cancelled` | trade（A2 trade.md） | `ORDER` | 订单公共；`cancelled_at` |
| `order.shipped` | fulfillment（A2 fulfillment.md） | `ORDER` | 订单公共；`express_company`（编码，database.md 5.1）、`express_company_name`（展示名，`OTHER` 时为商家填写的名称）、`tracking_no`、`shipped_at`。修改物流不发布 |
| `order.confirmed` | trade（A2） | `ORDER` | 订单公共；`completed_at` |
| `order.auto_confirmed` | trade（A2 trade.md 第 6 节 `completeReceipt`；由 fulfillment 自动确认扫描或 API-202 截止后点击触发，CHG-004） | `ORDER` | 订单公共；`completed_at` |
| `order.pay_reminder` | trade（A2） | `ORDER` | 订单公共；`pay_deadline` |
| `aftersale.created` | aftersale（A2 aftersale.md） | `AFTERSALE` / 售后单 ID | `aftersale_id`、`aftersale_no`、`order_no`、`buyer_id`、`shop_id`、`merchant_id`、`product_name`（订单商品快照名称）、`aftersale_type`（`REFUND_ONLY` / `RETURN_REFUND`）、`refund_amount`、`handle_deadline` |
| `aftersale.status_changed` | aftersale（A2） | `AFTERSALE` | `aftersale_id`、`aftersale_no`、`order_no`、`buyer_id`、`shop_id`、`product_name`、`aftersale_type`、`change`（见下）、`to_status`（database.md 5.12）、`refund_amount`、`refund_channel`（`change = REFUNDED` 时必填，`MOCK` / `ALIPAY_SANDBOX`）、`return_deadline`（`change` 为 `AGREED` / `AUTO_AGREED` 且退货退款时必填）、`changed_at` |
| `aftersale.deadline_reminder` | aftersale（A2） | `AFTERSALE` | `aftersale_id`、`aftersale_no`、`merchant_id`、`aftersale_type`、`refund_amount`、`handle_deadline` |
| `aftersale.return_shipped` | aftersale（A2） | `AFTERSALE` | `aftersale_id`、`aftersale_no`、`merchant_id`、`return_express_company`、`return_express_company_name`、`return_tracking_no`、`shipped_at` |
| `return_back.returned` | payment（A2） | `RETURN_BACK` / 退回单 ID | `return_back_id`、`return_no`、`buyer_id`、`order_nos`（string[]，该支付单关联的订单，≥ 1）、`reason`（database.md 5.10：`ORDER_CANCELLED` / `PAYMENT_INVALID` / `DUPLICATE_PAYMENT` / `AMOUNT_MISMATCH`）、`amount`、`channel`、`returned_at` |
| `cs.leave_message.created` | cs（A3 cs.md） | `CS_CONVERSATION` / 会话 ID | `conversation_id`、`message_id`、`shop_id`、`merchant_id`、`buyer_nickname`、`preview`（cs.md 5.1 预览规则） |
| `cs.merchant_replied` | cs（A3） | `CS_CONVERSATION` | `conversation_id`、`message_id`、`buyer_id`、`shop_id`、`shop_name`、`preview`、`is_first_reply`（本条是买家消息之后商家的第一条）、`is_reply_to_leave`（被回复的买家消息含留言）、`current_product_name`（会话当前咨询的商品名，无则 null） |
| `archive.reviewed` | culture（A1 culture.md） | `ARCHIVE` / 档案 ID | `archive_id`、`version_id`、`version_no`、`product_id`、`product_name`、`shop_id`、`merchant_id`、`result`（`APPROVED` / `REJECTED` / `OFFLINE`）、`reason`（驳回原因 / 下线原因，`APPROVED` 时为 null）、`reviewed_at` |
| `application.reviewed` | shop（A1 shop.md） | `APPLICATION` / 申请 ID | `application_id`、`merchant_id`、`result`（`APPROVED` / `REJECTED`）、`shop_id`（通过时）、`shop_name`、`reviewed_at` |
| `product.violation_off` | supervise（A3 supervise.md） | `PRODUCT` / 商品 ID | `product_id`、`product_name`、`shop_id`、`merchant_id`、`reason`、`violation_at` |
| `shop.frozen` | supervise（A3） | `SHOP` / 店铺 ID | `shop_id`、`shop_name`、`merchant_id`、`reason`、`frozen_at` |
| `product.violation_lifted` | supervise（A3） | `PRODUCT` / 商品 ID | `product_id`、`product_name`、`shop_id`、`merchant_id`、`to_status`（解除后状态 `OFF_SHELF` / `SOLD`）、`shop_frozen`（boolean，解除时刻所属店铺是否为「已冻结」；API-353 在状态事务内经 shop 模块读取，不加锁；缺省按 false 处理，CHG-003）、`lifted_at`（PM-D05） |
| `shop.unfrozen` | supervise（A3） | `SHOP` / 店铺 ID | `shop_id`、`shop_name`、`merchant_id`、`unfrozen_at`（PM-D05） |
| `settlement.settled` | settlement（A2 settlement.md） | `SETTLEMENT` / 结算记录 ID | `record_id`、`record_no`、`batch_no`、`shop_id`、`merchant_id`、`merchant_amount`、`settled_at`。按店铺批量结算时**每条记录一条**事件 |

**`aftersale.status_changed` 的 `change` 取值**（只有这 7 种变化发布本事件；「待商家收货 → 退款中」、运营重新发起退款、买家撤销不发布）：

| `change` | 售后状态变化 | 触发 |
|---|---|---|
| `AGREED` | 待商家处理 → 待买家退货（退货退款）/ 退款中（仅退款） | 商家同意 |
| `AUTO_AGREED` | 同上 | P-04 到期系统自动同意 |
| `REJECTED` | 待商家处理 → 已拒绝 | 商家拒绝 |
| `INSPECTION_FAILED` | 待商家收货 → 已拒绝 | 商家验货不通过 |
| `REFUNDED` | 退款中 → 已退款 | 退款成功 |
| `REFUND_FAILED` | 退款中 → 退款异常 | 退款失败（含运营重新发起后再次失败） |
| `CLOSED` | 待买家退货 → 已关闭 | P-05 到期未寄回 |

### 5.6 站内消息与桌面通知文案模板
`{x}` 取 5.5 载荷字段；`{商品摘要}`、`{¥x}`、`{时刻 x}`、`{渠道名}`、`{售后类型名}` 的渲染规则见 5.7。示例对照 PG-043、PG-131、PG-063（ux-spec 6.13 数据）。

**买家**

| 事件类型 | 条件 | 站内消息 `event_type` | 标题 | 正文 | 跳转 | 桌面通知（类别｜标题｜内容） |
|---|---|---|---|---|---|---|
| `order.paid` | — | `ORDER_PAID` | 支付成功 | 订单 {order_no}（{商品摘要}）已支付成功，等待商家发货。 | ORDER | — |
| `order.timeout_cancelled` | — | `ORDER_TIMEOUT_CANCELLED` | 订单已超时取消 | 订单 {order_no}（{商品摘要}）超过支付时限未支付，已自动取消。 | ORDER | — |
| `order.shipped` | — | `ORDER_SHIPPED` | 您的订单已发货 | 订单 {order_no}（{商品摘要}）已由{express_company_name}发出，运单号 {tracking_no}。 | ORDER | `ORDER_SHIPPED`｜您的订单已发货｜{商品摘要}（{order_no}，{时刻 shipped_at}） |
| `order.auto_confirmed` | — | `ORDER_AUTO_CONFIRMED` | 订单已自动确认收货 | 订单 {order_no}（{商品摘要}）已超过确认收货时限，系统已自动确认收货。 | ORDER | — |
| `order.pay_reminder` | — | （不生成站内消息） | — | — | — | `PAY_REMINDER`｜订单即将超时，请尽快支付｜{商品摘要}（{order_no}，截止 {时刻 pay_deadline}）；跳转 CASHIER |
| `aftersale.status_changed` | `AGREED` · 退货退款 | `AFTERSALE_AGREED` | 商家已同意您的售后申请 | 售后单 {aftersale_no}（{product_name}）商家已同意退货退款，请在 {时刻 return_deadline} 前寄回商品。 | AFTERSALE | `AFTERSALE_CHANGED`｜售后进度更新：商家已同意退货退款｜{product_name}（{aftersale_no}，{时刻 changed_at}） |
| 同上 | `AGREED` · 仅退款 | `AFTERSALE_AGREED` | 商家已同意您的售后申请 | 售后单 {aftersale_no}（{product_name}）商家已同意仅退款，退款处理中。 | AFTERSALE | 同上｜售后进度更新：商家已同意仅退款｜{product_name}（{aftersale_no}，{时刻 changed_at}） |
| 同上 | `AUTO_AGREED` · 退货退款 | `AFTERSALE_AGREED` | 售后申请已自动同意 | 售后单 {aftersale_no}（{product_name}）商家逾期未处理，系统已自动同意。请在 {时刻 return_deadline} 前寄回商品。 | AFTERSALE | 同上｜售后进度更新：系统已自动同意｜{product_name}（{aftersale_no}，{时刻 changed_at}） |
| 同上 | `AUTO_AGREED` · 仅退款 | `AFTERSALE_AGREED` | 售后申请已自动同意 | 售后单 {aftersale_no}（{product_name}）商家逾期未处理，系统已自动同意。退款处理中。 | AFTERSALE | 同上｜售后进度更新：系统已自动同意｜{product_name}（{aftersale_no}，{时刻 changed_at}） |
| 同上 | `REJECTED` / `INSPECTION_FAILED` | `AFTERSALE_REJECTED` | 商家已拒绝您的售后申请 | 售后单 {aftersale_no}（{product_name}）商家已拒绝，可查看拒绝理由。您可以在售后期内修改后重新申请。 | AFTERSALE | 同上｜售后进度更新：商家已拒绝｜{product_name}（{aftersale_no}，{时刻 changed_at}） |
| 同上 | `REFUNDED` | `AFTERSALE_REFUNDED` | 退款成功 | 售后单 {aftersale_no}（{product_name}）{¥refund_amount} 已原路退回至「{渠道名}」。 | AFTERSALE | 同上｜售后进度更新：退款成功｜{product_name}（{aftersale_no}，{时刻 changed_at}） |
| 同上 | `REFUND_FAILED` | `AFTERSALE_REFUND_FAILED` | 退款异常 | 售后单 {aftersale_no} 退款暂未成功，平台正在处理，无需您操作。 | AFTERSALE | 同上｜售后进度更新：退款异常｜{product_name}（{aftersale_no}，{时刻 changed_at}） |
| 同上 | `CLOSED` | `AFTERSALE_CLOSED` | 售后已关闭 | 售后单 {aftersale_no}（{product_name}）超过寄回时限未寄回商品，售后已关闭。 | AFTERSALE | 同上｜售后进度更新：售后已关闭｜{product_name}（{aftersale_no}，{时刻 changed_at}） |
| `return_back.returned` | — | `RETURN_BACK_DONE` | 款项已原路退回 | 订单 {订单号列表} {退回说明}，原路退回至「{渠道名}」。 | ORDER（`order_nos[0]`） | — |
| `cs.merchant_replied` | `is_first_reply = true` | `CS_REPLIED` | `is_reply_to_leave` 为 true：{shop_name}回复了您的留言；否则：{shop_name}回复了您 | 「{preview}」 | CS_CONVERSATION | 每个事件都推送：`CS_REPLY`｜{shop_name}回复了您（`merged_count > 1` 时加「（{merged_count} 条新消息）」）｜{current_product_name}，为 null 时「点击查看回复」 |
| 同上 | `is_first_reply = false` | （不生成站内消息） | — | — | — | 同上（桌面通知照常） |

- `{订单号列表}`：`order_nos` 只有 1 个时为该订单号；多个时为「{第一个订单号}等 {n} 笔订单」。
- `{退回说明}`（ux-spec 5.7.3「已退回」列）：`ORDER_CANCELLED`「您的付款在订单取消后到账，已原路退回 {¥amount}」；`PAYMENT_INVALID`「您的付款在支付单失效后到账，已原路退回 {¥amount}」；`DUPLICATE_PAYMENT`「检测到重复付款，已原路退回 {¥amount}」；`AMOUNT_MISMATCH`「支付异常，款项已原路退回 {¥amount}」。示例：「订单 2026111509202301 检测到重复付款，已原路退回 ¥720.00，原路退回至「模拟支付」。」

**商家**

| 事件类型 | 条件 | 站内消息 `event_type` | 标题 | 正文 | 跳转 |
|---|---|---|---|---|---|
| `order.paid` | — | `NEW_PAID_ORDER` | 新订单已支付 | 订单 {order_no}（{商品摘要}）买家已付款，请及时发货 | ORDER |
| `order.confirmed` | — | `ORDER_CONFIRMED` | 买家已确认收货 | 订单 {order_no}（{商品摘要}）已完成，已生成结算记录 | ORDER |
| `aftersale.created` | — | `NEW_AFTERSALE` | 新的售后申请 | 售后单 {aftersale_no}（{售后类型名} {¥refund_amount}），请在 {时刻 handle_deadline} 前处理 | AFTERSALE |
| `aftersale.deadline_reminder` | — | `AFTERSALE_DEADLINE_REMIND` | 售后处理即将超时 | 售后单 {aftersale_no}（{售后类型名} {¥refund_amount}）将于 {时刻 handle_deadline} 到达处理时限，超时系统将自动同意，请尽快处理 | AFTERSALE |
| `aftersale.return_shipped` | — | `RETURN_SHIPPED` | 买家已寄回退货 | 售后单 {aftersale_no}：{return_express_company_name} {return_tracking_no}，请收到后验货处理 | AFTERSALE |
| `cs.leave_message.created` | — | `NEW_LEAVE_MESSAGE` | 新留言 | {buyer_nickname} 给您留言：「{preview}」 | CS_CONVERSATION |
| `archive.reviewed` | `APPROVED` | `ARCHIVE_REVIEWED` | 文化档案审核通过 | {product_name} V{version_no} 已审核通过并生效（{时刻 reviewed_at}） | ARCHIVE（`product_id`） |
| 同上 | `REJECTED` | `ARCHIVE_REVIEWED` | 文化档案被驳回 | {product_name} V{version_no} 未通过审核，原因：{reason} | ARCHIVE |
| 同上 | `OFFLINE` | `ARCHIVE_REVIEWED` | 文化档案已下线 | {product_name} V{version_no} 已被平台下线，原因：{reason} | ARCHIVE |
| `application.reviewed` | `APPROVED` | `APPLICATION_REVIEWED` | 入驻申请已通过 | 店铺「{shop_name}」已开通 | SHOP（`shop_id`，PG-104） |
| 同上 | `REJECTED` | （不生成站内消息：申请人没有消息入口，驳回结果在 PG-103 状态卡显示，PM-M08） | — | — | — |
| `product.violation_off` | — | `PRODUCT_VIOLATION` | 商品被违规下架 | 您的商品「{product_name}」已被平台违规下架，原因：{reason} | PRODUCT |
| `shop.frozen` | — | `SHOP_FROZEN` | 店铺已被冻结 | 您的店铺已被平台冻结，原因：{reason} | SHOP |
| `product.violation_lifted` | `to_status = OFF_SHELF` 且 `shop_frozen = false`（店铺营业中） | `PRODUCT_VIOLATION_LIFTED` | 商品已解除违规 | 您的商品「{product_name}」已解除违规下架，当前为「已下架」，可以重新上架 | PRODUCT |
| 同上 | `to_status = OFF_SHELF` 且 `shop_frozen = true`（店铺冻结中，CHG-003） | `PRODUCT_VIOLATION_LIFTED` | 商品已解除违规 | 您的商品「{product_name}」已解除违规下架，当前为「已下架」，店铺解除冻结后可以重新上架 | PRODUCT |
| 同上 | `to_status = SOLD`（不区分店铺状态） | `PRODUCT_VIOLATION_LIFTED` | 商品已解除违规 | 您的商品「{product_name}」已解除违规下架，当前为「已售出」 | PRODUCT |
| `shop.unfrozen` | — | `SHOP_UNFROZEN` | 店铺已解除冻结 | 您的店铺已解除冻结，原在售商品已恢复对买家展示 | SHOP |
| `settlement.settled` | — | `SETTLEMENT_SETTLED` | 结算记录已结算 | 结算记录 {record_no} 已结算，商家应得 {¥merchant_amount}（批次 {batch_no}，演示期未实际打款）· {时刻 settled_at} | SETTLEMENT（`record_no`） |

**消费规则**：
1. 一个事件按上表生成 0～2 条站内消息（`order.paid` 买家、商家各一条）；插入因唯一键重复而被忽略时，不再推送 `notice.created`，也不再推送该事件的 `desktop.notify`。
2. 不生成站内消息的桌面通知（`order.pay_reminder`、`cs.merchant_replied` 非首条回复）在重复投递时可能重复推送，客户端按 `merge_key` 替换显示，不会叠加。
3. 渲染失败（缺少必填字段）视为消费异常：`nack` 重投，超过投递次数进入死信并记 ERROR（architecture.md 3.9.3）。

### 5.7 文案渲染规则
| 占位 | 规则 | 示例 |
|---|---|---|
| `{商品摘要}` | `product_line_count = 1` 时为 `first_product_name`；否则「{first_product_name}等 {product_line_count} 种商品」 | 端石 · 卧牛镇纸；端石 · 素面淌池砚（习字款）等 2 种商品 |
| `{¥x}` | 「¥」+ 千分位 + 2 位小数（ux-spec 6.5） | ¥6,800.00 |
| `{时刻 x}` | `YYYY-MM-DD HH:mm:ss`（北京时间） | 2026-11-27 09:30:00 |
| `{渠道名}` | `MOCK`「模拟支付」；`ALIPAY_SANDBOX`「支付宝（沙箱）」（REQ-046 规则 5） | 模拟支付 |
| `{售后类型名}` | `REFUND_ONLY`「仅退款」；`RETURN_REFUND`「退货退款」 | 退货退款 |
| `{preview}` | cs.md 5.1 预览规则（文字前 50 字，超出加「…」） | 请问能配木盒吗 |
| 长度 | 标题 ≤ 50 字；正文 ≤ 1000 字（原因最长 500 字，正文可能超过 500 字） | — |

模板与渲染集中在 message 模块（一个枚举 + 纯函数），配表驱动单元测试覆盖上表每一行。

### 5.8 读端口（message 处于底层，需要读取上层模块的数据时使用依赖倒置）
| 端口（`message.port`） | 实现方 | 用途 |
|---|---|---|
| `DashboardContributor` | shop（店铺概况、冻结说明）、account（运营账号显示名、商家账号脱敏）、trade / aftersale（待发货、待处理售后、退款异常）、culture（已驳回档案、待审核档案）、payment（退回失败）、settlement（可结算） | 各自向 API-378 / API-379 的结果填写本模块负责的字段；message 逐个调用，单个实现抛异常时把对应卡片置为 `available = false` |
| `NoticeTargetChecker` | product | 判断 `PRODUCT` / `ARCHIVE` 目标是否仍存在（商品已删除即不存在）；其他目标类型无需实现，视为存在 |

---

## 6. 交接与依赖
| 对象 | 内容 |
|---|---|
| A2（payment / trade / fulfillment / aftersale / settlement） | 按 5.5 在事务内发布 `order.*`、`aftersale.*`、`return_back.returned`、`settlement.settled` 并提供载荷字段（含 `merchant_id`、`first_product_name`、`product_line_count`、`express_company_name`、`refund_channel`、`return_deadline`）；`aftersale.status_changed` 只在 5.5 所列 7 种变化时发布；实现 `DashboardContributor` 中本包负责的计数（口径以 A2 为准）；`refund.requested` 载荷由 A2 在 payment.md 定义 |
| A1（culture / shop / product / account） | `archive.reviewed`（含下线时 `result = OFFLINE`）、`application.reviewed` 的载荷；product 实现 `NoticeTargetChecker`；shop、account、culture 实现 `DashboardContributor` 中本模块的字段 |
| A3 · cs.md、supervise.md | `cs.leave_message.created`、`cs.merchant_replied`、`product.violation_off`、`product.violation_lifted`、`shop.frozen`、`shop.unfrozen` 的发布条件（cs.md 1.4、API-184；supervise.md 1.2） |
| 前端 desktop（Electron） | 为全部请求（含 WebSocket 握手）注入 `X-Inkstone-Client`；`desktop.notify` 按本地开关、勿扰模式过滤并按 `merge_key` 替换显示 |
| 总体设计（database.md V0.5） | `msg_notice` 字段（4.46）已按 MQ-01 落实；5.14 / 5.19 已登记 `PRODUCT_VIOLATION_LIFTED`、`SHOP_UNFROZEN` 与对应事件 |

## 7. 验收标准 → 承载（PM-D01）
| AC | 承载 | 判定要点 |
|---|---|---|
| REQ-043-AC1 | fulfillment 发货发布 `order.shipped` → 消费者写 `ORDER_SHIPPED`（5.6）→ `notice.created` 推送；API-371 未读数 +1；API-372 标记已读并返回 `ORDER` 目标 | 未读 +1、出现「您的订单已发货」、点击进入 O1 详情且变为已读 |
| REQ-043-AC2 | 扫描器「售后截止前 12 小时提醒」（architecture.md 3.5）发布 `aftersale.deadline_reminder` → `AFTERSALE_DEADLINE_REMIND`；API-374 | D − 12 小时 + 30 秒后出现提醒，之前没有 |
| REQ-043-AC3 | API-375 `unread_count`（不截断，前端 > 99 显示「99+」）；API-377 全部已读 | 120 条显示「99+」，全部已读后角标消失 |
| REQ-024-AC2（末段） | cs API-184 发布 `cs.merchant_replied`（`is_first_reply = true`、`is_reply_to_leave = true`）→ `CS_REPLIED`「{店铺名}回复了您的留言」（5.6） | 买家消息中心出现「墨石斋回复了您的留言」 |
| REQ-045-AC1 | `cs.merchant_replied` → `desktop.notify`（`CS_REPLY`，标题「{店铺名}回复了您」，5.4 / 5.6），只投桌面连接；`target = CS_CONVERSATION` | 最小化时弹出「墨石斋回复了您」，点击打开该会话 |
| REQ-045-AC2 | `order.shipped` 同时生成站内消息与 `desktop.notify`（`ORDER_SHIPPED`，归「订单通知」开关）；客户端本地开关过滤 | 关闭「订单通知」后不弹出，站内消息仍有 |
| REQ-045-AC3 | 扫描器「待支付 5 分钟提醒」发布 `order.pay_reminder` → 仅 `desktop.notify`（`PAY_REMINDER`，内容不含金额，5.6） | D − 5 分钟到 + 30 秒之间弹出「订单即将超时，请尽快支付」，无金额 |
| REQ-043-AC4（CHG-003，S4） | supervise API-352 发布 `product.violation_off` → `PRODUCT_VIOLATION`；API-353 发布 `product.violation_lifted`（`to_status = OFF_SHELF`、`shop_frozen = false`）→ `PRODUCT_VIOLATION_LIFTED` 营业中分支（5.6）；API-375 未读数；API-376 标记已读并返回 `PRODUCT` 目标 → PG-110 按 API-070 `product_id` 定位（5.3）；API-070 `actions.can_list = true` | 两次各未读 +1；下架消息含商品名与原因；解除消息含商品名与「已下架」，不含原因、不含「店铺解除冻结后」；点击后列表只显示 G3 +「已定位」+「查看全部」，消息已读，「上架」可用；「查看全部」恢复全部商品 |
| REQ-043-AC5（CHG-003，S4） | API-353 计算目标状态 `SOLD` → `PRODUCT_VIOLATION_LIFTED` 的 `SOLD` 分支（5.6） | 标题「商品已解除违规」，正文含商品名与「已售出」，不含「可以重新上架」 |
| REQ-043-AC6（CHG-003，S4） | API-356 发布 `shop.frozen` → `SHOP_FROZEN`；API-357 发布 `shop.unfrozen` → `SHOP_UNFROZEN`；`SHOP` 目标 → PG-104，API-378 `freeze` 为 null；重复提交：API-357 条件更新第二次返回 23411、不发布事件，消费端唯一键吸收 MQ 重投（1.1） | 两次各未读 +1；冻结消息含原因，解除消息不含原因；点击进入首页且已读、无冻结说明；1 秒内两次「解除冻结」只有 1 条「店铺已解除冻结」 |
| REQ-043-AC7（CHG-003，S4） | API-353 读取店铺状态 `FROZEN` → 载荷 `shop_frozen = true` → `PRODUCT_VIOLATION_LIFTED` 冻结中分支（5.6）；冻结期间 API-070 `actions` 写操作全部为 false（product.md 1 节「冻结受限」）；API-357 解冻后 `actions.can_list = true` | 正文含商品名、「已下架」与「店铺解除冻结后可以重新上架」；G10「上架」不可用；解除冻结后收到「店铺已解除冻结」且「上架」可用 |

AC4～AC7 的消息为异步生成（1.1），用例按「操作后 5 秒内出现」判定（轮询 API-375 或监听 `notice.unread_count`），并只判定标题与关键片段（CHG-003 3.5 K3）。

## 8. 待确认问题
本版无新的待确认问题。V0.1 的 MQ-01～MQ-03 已由用户于 2026-11-26 按推荐决策（architecture.md 13.5）：MQ-01 字段已落入 database.md 4.46；MQ-02 入驻只在审核通过时生成站内消息（5.6）；MQ-03 桌面通知每条推送并按 `merge_key` 合并显示条数（5.4）。`CASHIER` 跳转目标已登记于 database.md 5.14（只用于桌面通知）。
