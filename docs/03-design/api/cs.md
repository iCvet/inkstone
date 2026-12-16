# 接口详情 · G06 在线客服（cs）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.1 |
| 状态 | 已评审 |
| 负责角色 | 架构师 |
| 依据 | PRD V1.2（REQ-024；REQ-022 规则 4～8；REQ-042 规则 2e；REQ-043、REQ-045 中的客服回复；NFR-007、NFR-008、NFR-014；P-15、P-16）；交互说明 V1.1（`pages/buyer-service.md` PG-042、PG-042-L1 / L2；`pages/merchant.md` PG-130、PG-130-L1；ux-spec 5.7.7、6.7、6.10）；architecture.md V0.5（3.3、3.5、3.7、3.9）；api.md V0.4（总纲）；database.md V0.5（4.9、4.29、4.30、5.7、5.18、5.19）；技术评审记录 `reviews/design-review-v0.4.md`、设计澄清（T-010 开发） |
| 更新日期 | 2026-12-16 |

> 本册是 api.md 第 4 节 G06 的分册，遵守 api.md 第 1、2 节。编号段 API-170～API-189，本版使用 API-170～API-187，API-188～API-189 保留。WebSocket 事件的载荷见 message.md 第 5 节；第 5 节的结构（客服消息、AI 对话记录、商家在线判定）供 G02 catalog、G05 guide、G14 message 引用。字段名与 database.md 第 4 节列名同义时同名；类型只用 JSON 类型名；店铺对象统一为 `ShopBrief {shop_id, shop_name, logo_url?}`。

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿（P3 第二部分 · 包 A3）：本组约定；16xxx 错误码；18 个接口（买家 8、商家 10）；共享结构（CsMessage、会话列表项、AI 对话记录、系统提示、商家在线判定） | 架构师 | — |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：登记用户决策 CQ-01、CQ-02（按推荐）；`tip_code` 已登记于 database.md 5.7 | 架构师 | — |
| V0.3 | 2026-11-28 | 按技术评审 design-review-v0.4 修订：(1) PM-D01 新增第 7 节「验收标准 → 承载」（REQ-022 商家侧、REQ-024）；(2) TL-B12 API-174 / API-184 幂等判断移到归属校验之后、业务校验之前；(3) TL-B04 / B15 字段与列名同名：`text` → `content`、`service_hours_text` → `cs_hours`、`online_pref` → `cs_online_pref`、`unread_count` → `buyer_unread_count` / `merchant_unread_count`；店铺对象改 `ShopBrief`；类型改 JSON 类型名；(4) TL-B14 消息流按 api.md 1.5 游标参数 `before_message_id` / `after_message_id` / `limit`（响应 `has_more_before` / `has_more_after`）；类型按 api.md 1.4 写作 `object（结构名）` / `array（元素类型）`；(5) TL-B20：已决策事项改为结论 | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-12-16 | 设计澄清（T-010 开发）（接口契约不变）：API-177 写明缩略图的 `Content-Type` 为 `image/jpeg`（API-187 同；用户 2026-12-16 确认，api/system.md V1.8 4.4） | 架构师 | 设计澄清（T-010 开发） |

---

## 1. 本组约定

### 1.1 会话
- 一个买家与一个店铺只有一个持续会话（REQ-024 规则 2，`uk_cs_conversation_buyer_id_shop_id`），联系商家、转人工都进入这一个会话。
- **进行中**为派生状态（database.md 5.18）：`last_message_at` > 当前 − P-16（30 分钟）。系统提示（`TIP`）不更新 `last_message_at`。接口返回 `is_active` 与 `idle_timeout_minutes`；页面中的「会话已结束（30 分钟内无新消息）…」「已重新开始会话」由前端按相邻消息的时间间隔 ≥ P-16 推算插入，服务端不另存（REQ-024 规则 8）。
- 商家会话列表只列出至少有一条消息（`last_message_at` 不为空）的会话；买家只「打开」会话而未发消息时，商家看不到。

### 1.2 归属与越权（NFR-007）
- 买家只能访问 `buyer_id` 为本人的会话；商家只能访问 `shop_id` 为本店的会话。其他一律 16404「会话不存在」，不返回任何消息，写操作不产生任何变化（REQ-024-AC5）。
- 商家只能看到买家的昵称与脱敏手机号（REQ-024 规则 9）；商家端的订单卡片、侧栏订单按 `MERCHANT_MASKED` 视图（trade.md 1.2.2）。

### 1.3 商家在线
判定规则见 5.5（供 catalog 等模块共用）。商家后台连接 `/api/v1/merchant/ws` 后，在客服工作台页面发送 `cs.workbench.open` 登记为工作台连接（message.md 5.1）。

### 1.4 留言与系统提示
- 买家发消息时商家不在线 → 该消息为**留言**（`is_leave_message = true`）。若这是一段留言的第一条（该会话最近一条买家 / 商家消息不是留言），其后插入系统提示 `MERCHANT_OFFLINE`，并发布 `cs.leave_message.created`（商家站内消息「新留言」）。
- 买家发消息时商家在线且 `first_unreplied_at` 为空 → 写入首条未回复时刻；商家回复后清空并把 `is_busy_tipped` 置 0。扫描器在「`first_unreplied_at` + 3 分钟 ≤ 当前」且商家仍在线、`is_busy_tipped = 0` 时插入系统提示 `MERCHANT_BUSY` 并推送（REQ-024 规则 7、AC3；architecture.md 3.5）。
- 留言的「已回复」：同一会话中存在晚于该留言的商家消息。
- 商家「离线」偏好时不能发消息（16410），须切换为在线后回复（PG-130）。

### 1.5 店铺冻结（REQ-042 规则 2e、REQ-024 规则 10）
- 已有会话照常收发（买家、商家都可以）。
- 新会话只能以「该店铺的订单」为入口发起（订单详情「联系商家」、以订单为上下文转人工）；从商品页、店铺页发起 → 16001。
- 冻结期间买家不能发送该店铺的商品卡片（PG-042「店铺冻结时不提供」）。
- 客服接口对商家**不受**「冻结受限」限制（ux-spec 6.10）。

### 1.6 消息类型与限制（REQ-024 规则 3）
| `msg_type` | 发送方 | 限制 |
|---|---|---|
| `TEXT` | 买家、商家 | `content` 去首尾空白后 1–500 字（码点，NFR-017） |
| `IMAGE` | 买家、商家 | `file_ids` 每条 1–3 张；文件须为发送者本人上传、用途 `CS_IMAGE`（jpg / png、单张 ≤ 5MB，由上传接口校验，system.md / api.md 1.10） |
| `PRODUCT_CARD` | 买家、商家 | 只能是本会话店铺的商品，且不是草稿 / 已删除；买家端在店铺冻结时不能发送 |
| `ORDER_CARD` | 买家、商家 | 只能是**该买家在本店**的订单（REQ-024 规则 3、C-Q6）；请求传 `order_no`，库中存 `order_id` |
| `AI_TRANSCRIPT` | 系统（转人工时） | 只由 API-148 写入，见 5.3 |
| `TIP` | 系统 | `MERCHANT_OFFLINE`、`MERCHANT_BUSY`，见 5.4 |

### 1.7 推送
写入消息并提交事务后，经 Redis Pub/Sub 推送（message.md 5.1）：对方全部连接与发送者的其他连接收到 `cs.message.created`（含 `client_msg_id`，发送页据此去重）与 `cs.conversation.updated`；已读时推送 `cs.message.read`。推送不保证送达，客户端重连后用 `after_message_id` 补拉当前会话的新消息并重新拉取会话列表（api.md 1.11）。商家后台由前端自动发起的重新拉取请求带 `X-Background-Request: 1`，不刷新 2 小时空闲计时（REQ-002-AC3）。

### 1.8 消息流游标分页（api.md 1.5 游标形式）
会话消息（API-173、API-183）按 api.md 1.5 游标形式：请求 `before_message_id`（取更早的消息，向上翻历史）或 `after_message_id`（重连后补拉更新的消息），二者互斥（同时传 → 40001），都不传取最新；`limit` 1–100，默认 50。响应 `items`（按 `message_id` 正序）+ `has_more_before`（补拉时为 `has_more_after`），不返回 `total`。按索引 `idx_cs_message_conversation_id_id` 读取。

---

## 2. 错误码（16xxx，本包分配）
| 错误码 | HTTP | 文案 | 触发 | 前端处理 |
|---|---|---|---|---|
| 16001 | 422 | 该店铺暂时无法接待 | 店铺不存在；店铺已冻结且不是以该店铺订单发起、也没有已有会话；转人工指定的店铺不在候选范围（REQ-022 异常与边界） | 买家端 Toast / 导购面板插入该提示 |
| 16002 | 422 | 订单卡片只能选择本店的订单 | 发送的订单不属于该买家在本店的订单（篡改，REQ-024 异常与边界） | Toast，不发送 |
| 16003 | 422 | 商品卡片只能选择本店的商品 | 商品不属于本店、为草稿 / 已删除，或买家在店铺冻结时发送商品卡片 | Toast，不发送 |
| 16404 | 404 | 会话不存在 | 会话不存在或不属于当前买家 / 店铺；图片不属于该会话（REQ-024-AC5） | 整页 / 中栏「会话不存在」 |
| 16410 | 409 | 当前为离线状态，请切换为在线后回复 | 商家在线偏好为「离线」时发送消息 | 输入区置为不可用并提示（PG-130） |

- 判定口径（api.md 2.1，TL-B19）：16001～16003 是请求内容不满足业务规则（422）；16410 是商家当前状态不允许（409）。
- 文字为空 / 超长、图片超过 3 张、消息类型非法、游标参数互斥：40001 + 字段级错误（`file_ids` 超过 3 张的字段文案为「每次最多发送 3 张图片」，ux-spec 5.7.7）。
- 图片格式 / 大小：上传接口返回的 26xxx（system.md），前端按 ux-spec 5.7.7 显示「仅支持 jpg、png 格式的图片」「图片超过 5MB，请重新选择」。
- 引用的文件不属于本人或用途不符：26007（文件引用校验，api.md 1.10、system.md）。

---

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 迭代 | 关联需求 | 页面 |
|---|---|---|---|---|---|---|---|
| API-170 | GET | `/api/v1/buyer/cs/conversations` | 买家会话列表 | 买家 | S3 | REQ-024 规则 2；UQ-02 | PG-042（左栏）、PG-051 角标 |
| API-171 | POST | `/api/v1/buyer/cs/conversations` | 打开与店铺的会话（联系商家） | 买家 | S3 | REQ-024 规则 1、2；REQ-042 规则 2e | PG-004、PG-005、PG-021 → PG-042 |
| API-172 | GET | `/api/v1/buyer/cs/conversations/{conversation_id}` | 会话详情（买家） | 买家 | S3 | REQ-024 规则 5、8；AC4、AC5 | PG-042 |
| API-173 | GET | `/api/v1/buyer/cs/conversations/{conversation_id}/messages` | 会话消息（买家） | 买家 | S3 | REQ-024 规则 2；REQ-022 规则 4、8 | PG-042 |
| API-174 | POST | `/api/v1/buyer/cs/conversations/{conversation_id}/messages` | 发送消息（买家） | 买家 | S3 | REQ-024 规则 3、6、7；AC1～AC3；REQ-022-AC2 | PG-042、PG-042-L1 / L2 |
| API-175 | POST | `/api/v1/buyer/cs/conversations/{conversation_id}/read` | 标记已读（买家） | 买家 | S3 | REQ-024 规则 4 | PG-042 |
| API-176 | GET | `/api/v1/buyer/cs/conversations/{conversation_id}/orders` | 可选订单 | 买家 | S3 | REQ-024 规则 3 | PG-042-L1 |
| API-177 | GET | `/api/v1/buyer/cs/conversations/{conversation_id}/files/{file_id}` | 客服图片下载（买家） | 买家 | S3 | REQ-024 规则 3；NFR-007 | PG-042 |
| API-178 | GET | `/api/v1/merchant/cs/workbench` | 工作台概况 | 商家 | S3 | REQ-024 规则 4、5 | PG-130 |
| API-179 | PUT | `/api/v1/merchant/cs/online-status` | 在线 / 离线切换 | 商家 | S3 | REQ-024 规则 5；AC4 | PG-130 |
| API-180 | GET | `/api/v1/merchant/cs/conversations` | 会话列表（商家） | 商家 | S3 | REQ-024 规则 4；AC1；REQ-022-AC1 | PG-130 |
| API-181 | GET | `/api/v1/merchant/cs/leave-messages` | 留言列表 | 商家 | S3 | REQ-024 规则 6；AC2；REQ-022-AC2 | PG-130 |
| API-182 | GET | `/api/v1/merchant/cs/conversations/{conversation_id}` | 会话详情与侧栏 | 商家 | S3 | REQ-024 规则 4、9；AC1；REQ-022 规则 4、5；AC1、AC3、AC5 | PG-130 |
| API-183 | GET | `/api/v1/merchant/cs/conversations/{conversation_id}/messages` | 会话消息（商家） | 商家 | S3 | REQ-024 规则 2、4；REQ-022-AC1、AC3 | PG-130 |
| API-184 | POST | `/api/v1/merchant/cs/conversations/{conversation_id}/messages` | 发送消息 / 回复留言（商家） | 商家 | S3 | REQ-024 规则 3、6、10；AC2；REQ-043、REQ-045 | PG-130、PG-130-L1 |
| API-185 | POST | `/api/v1/merchant/cs/conversations/{conversation_id}/read` | 标记已读（商家） | 商家 | S3 | REQ-024 规则 4；AC1 | PG-130 |
| API-186 | GET | `/api/v1/merchant/cs/conversations/{conversation_id}/card-candidates` | 可选卡片（本店商品 / 该买家本店订单） | 商家 | S3 | REQ-024 规则 3；C-Q6 | PG-130-L1 |
| API-187 | GET | `/api/v1/merchant/cs/conversations/{conversation_id}/files/{file_id}` | 客服图片下载（商家） | 商家 | S3 | REQ-024 规则 3；NFR-007 | PG-130 |

---

## 4. 接口详情

### API-170 买家会话列表
- **方法与路径**：`GET /api/v1/buyer/cs/conversations`
- **说明**：本人与各店铺的会话，按 `last_message_at` 倒序（UQ-02）；只列出有消息的会话。
- **关联需求**：REQ-024（规则 2）
- **关联页面**：PG-042 左栏；PG-051「客服会话」角标取 `total_unread_count`
- **权限**：买家
- **请求参数**：`page`、`page_size`（默认 20，上限 50）
- **响应字段**：分页结构（api.md 1.5），`items` 为 BuyerConversationItem（5.2）；另有 `total_unread_count`（全部会话 `buyer_unread_count` 合计）
- **响应示例**：
  ```json
  { "code": 0, "message": "ok", "data": {
      "items": [ { "conversation_id": 3001, "shop": { "shop_id": 1, "shop_name": "墨石斋", "logo_url": "/files/pub/2026/11/a1b2.webp" }, "is_frozen": false,
                   "buyer_unread_count": 1, "last_message_preview": "您好，这方砚配酸枝木砚盒，随砚一起发货。", "last_message_at": "2026-11-20T20:19:02+08:00", "is_active": false } ],
      "total": 1, "page": 1, "page_size": 20, "total_unread_count": 1 },
    "request_id": "…", "server_time": "2026-11-26T22:10:00+08:00" }
  ```
- **副作用**：无
- **错误码**：40101

### API-171 打开与店铺的会话（联系商家）
- **方法与路径**：`POST /api/v1/buyer/cs/conversations`
- **说明**：「联系商家」入口调用：已有会话则返回，没有则创建（不产生消息）。带商品时把该商品写入会话的 `current_product_id`（商家侧栏与买家工具栏「商品」使用，REQ-024-AC1）。
- **关联需求**：REQ-024（规则 1、2；AC1）、REQ-042（规则 2e）
- **关联页面**：PG-004 / PG-005 / PG-021「联系商家」→ PG-042
- **权限**：买家
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `shop_id` | body | integer | 是 | 正整数 | — |
  | `product_id` | body | integer | 否 | 须属于该店铺且不是草稿 / 已删除；不符合时忽略（不报错） | 从商品详情页进入时传 |
  | `order_no` | body | string | 否 | 16 位数字；须为本人在该店铺的订单，否则 16002 | 从订单详情页进入时传（冻结店铺的发起条件） |

- **响应字段**：BuyerConversationDetail（同 API-172）
- **校验顺序**：参数 → 店铺存在（16001）→ 店铺冻结时：已有会话 → 允许；否则须有本人在该店铺的 `order_no`（16001 / 16002）→ 写入
- **幂等**：买家 + 店铺唯一，重复调用返回同一会话
- **副作用**：可能新增 `cs_conversation`；有效 `product_id` 时更新 `current_product_id`；不推送
- **错误码**：40101、40001、16001、16002

### API-172 会话详情（买家）
- **方法与路径**：`GET /api/v1/buyer/cs/conversations/{conversation_id}`
- **关联需求**：REQ-024（规则 5、8、10；AC4、AC5）
- **关联页面**：PG-042 会话头、工具栏
- **权限**：买家（本人会话）
- **响应字段**（BuyerConversationDetail）：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `conversation_id` | integer | — |
  | `shop` | object（ShopBrief） | `{shop_id, shop_name, logo_url}` |
  | `cs_hours` | string \| null | 客服时间说明（`shop.cs_hours`） |
  | `is_frozen` | boolean | 店铺已冻结：页面显示「店铺暂停营业」警示条、隐藏「进店逛逛」 |
  | `merchant_online` | boolean | 5.5；页面「客服在线 / 客服离线」 |
  | `is_active` | boolean | 1.1 |
  | `idle_timeout_minutes` | integer | P-16 |
  | `buyer_unread_count` | integer | 买家未读 |
  | `current_product` | object（ProductCard） \| null | `current_product_id` 对应商品（实时，catalog.md 3.4）；商品不可见或店铺冻结时为 null |
  | `can_send_product_card` | boolean | 店铺冻结或没有当前商品时为 false |

- **副作用**：无
- **错误码**：40101、16404

### API-173 会话消息（买家）
- **方法与路径**：`GET /api/v1/buyer/cs/conversations/{conversation_id}/messages`
- **说明**：历史消息连续显示（REQ-024 规则 2），游标分页（1.8）。买家视角返回全部消息与两类系统提示（5.4）；`AI_TRANSCRIPT` 在 PG-042 显示为「已转接 {店铺名} 客服 · 时间」+ 折叠的 AI 对话记录。
- **关联需求**：REQ-024（规则 2）、REQ-022（规则 4、8）
- **关联页面**：PG-042
- **权限**：买家（本人会话）
- **请求参数**：`before_message_id`、`after_message_id`、`limit`（query，1.8）
- **响应字段**：`items`（array（CsMessage），5.1，买家视角）、`has_more_before` / `has_more_after`（1.8）
- **副作用**：无（已读需显式调用 API-175）
- **错误码**：40101、40001、16404

### API-174 发送消息（买家）
- **方法与路径**：`POST /api/v1/buyer/cs/conversations/{conversation_id}/messages`
- **说明**：商家在线时实时送达；不在线时作为留言保存（REQ-024 规则 6、REQ-022 规则 6）。
- **关联需求**：REQ-024（规则 3、6、7；AC1、AC2、AC3）、REQ-022（AC2）
- **关联页面**：PG-042、PG-042-L1（订单卡片）、PG-042-L2（图片）
- **权限**：买家（本人会话；店铺冻结不影响已有会话）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `client_msg_id` | body | string | 是 | UUID | 会话 + 发送方类型内唯一，重发沿用原值 |
  | `msg_type` | body | string | 是 | `TEXT` / `IMAGE` / `PRODUCT_CARD` / `ORDER_CARD` | 1.6 |
  | `content` | body | string | `TEXT` 时 | 1–500 字 | — |
  | `file_ids` | body | array（integer） | `IMAGE` 时 | 1–3 个 | 由 `POST /api/v1/buyer/files`（purpose = `CS_IMAGE`）上传取得 |
  | `product_id` | body | integer | `PRODUCT_CARD` 时 | 1.6 | — |
  | `order_no` | body | string | `ORDER_CARD` 时 | 1.6 | — |

- **请求示例**：`{ "client_msg_id": "0d6b3c52-8a7e-4a51-9f1c-3e3b0f2d7c11", "msg_type": "TEXT", "content": "这方砚能刻字吗" }`
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `message` | object（CsMessage） | 已保存的消息（`is_leave_message` 表示是否为留言） |
  | `inserted` | array（CsMessage） | 本次插入的系统提示（`MERCHANT_OFFLINE`），无则 `[]` |
  | `merchant_online` | boolean | 发送时商家是否在线 |

- **校验顺序**（TL-B12）：参数（类型与对应字段、字数、张数）→ 归属（16404）→ **幂等**（`client_msg_id` 已存在则直接返回原消息，不再做后续校验）→ 卡片 / 文件校验（16002 / 16003 / 26007）→ 写入。任何一步不通过：不新增消息、不改未读数、不发布事件。
- **幂等**：`client_msg_id`（`uk_cs_message_conversation_id_sender_type_client_msg_id`，api.md 1.8）
- **副作用**（一个事务）：
  - 新增 `cs_message`（商家不在线时 `is_leave_message = 1`）；必要时新增 `TIP MERCHANT_OFFLINE`（1.4）；
  - `last_message_at`、`merchant_unread_count + 1`；商家在线且 `first_unreplied_at` 为空时写入；
  - 本条为一段留言的第一条时发布事件 `cs.leave_message.created`（message.md 5.5，商家站内消息「新留言」）；
  - 提交后推送：商家全部连接 `cs.message.created`、`cs.conversation.updated`；买家其他连接同上（多标签页同步）。
- **错误码**：40101、40001、16404、16002、16003、26007

### API-175 标记已读（买家）
- **方法与路径**：`POST /api/v1/buyer/cs/conversations/{conversation_id}/read`
- **说明**：打开或停留在会话时调用，把该会话中商家发来的消息全部标为已读。
- **关联需求**：REQ-024（规则 4）
- **关联页面**：PG-042
- **权限**：买家（本人会话）
- **请求参数**：无
- **响应字段**：`buyer_unread_count`（0）、`total_unread_count`
- **幂等**：重复调用无变化
- **副作用**：`buyer_unread_count = 0`、商家消息写 `read_at`；推送商家端 `cs.message.read`、买家其他连接 `cs.conversation.updated`
- **错误码**：40101、16404

### API-176 可选订单
- **方法与路径**：`GET /api/v1/buyer/cs/conversations/{conversation_id}/orders`
- **说明**：PG-042-L1 只列出本人在该店铺的订单（REQ-024 异常与边界「订单选择列表中只出现本店订单」），按下单时间倒序。
- **关联需求**：REQ-024（规则 3）
- **关联页面**：PG-042-L1
- **权限**：买家（本人会话）
- **请求参数**：`page`、`page_size`（默认 20）
- **响应字段**：分页结构，`items` 为 OrderSummary（trade.md 4.2，`BUYER` 视图）
- **副作用**：无
- **错误码**：40101、16404

### API-177 客服图片下载（买家）
- **方法与路径**：`GET /api/v1/buyer/cs/conversations/{conversation_id}/files/{file_id}`
- **说明**：客服图片是私有文件（database.md 5.15，可见范围「会话双方」）。对方上传的图片由本接口按**会话归属**鉴权下载（通用私有文件接口只认上传者，api.md 1.10 客服图片例外）。CsMessage 中图片的 `url` / `thumb_url` 即指向本接口。
- **关联需求**：REQ-024（规则 3）、NFR-007
- **关联页面**：PG-042
- **权限**：买家（本人会话，且该文件被该会话的某条消息引用）
- **请求参数**：`thumb`（query，`1` 取缩略图，可选）
- **响应**：二进制图片流（`Content-Type`：原图为文件 MIME，缩略图为 `image/jpeg`；`Cache-Control: private, max-age=3600`）；失败时为统一 JSON 错误
- **副作用**：无
- **错误码**：40101、16404（会话非本人或文件不属于该会话）

### API-178 工作台概况
- **方法与路径**：`GET /api/v1/merchant/cs/workbench`
- **关联需求**：REQ-024（规则 4、5）
- **关联页面**：PG-130 左栏
- **权限**：商家（冻结时照常可用）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `cs_online_pref` | string | `ONLINE` / `OFFLINE`（`shop.cs_online_pref`，database.md 5.2） |
  | `is_online` | boolean | 实际在线（5.5） |
  | `is_frozen` | boolean | 冻结时页面顶部说明「买家无法从商品页、店铺页发起新的咨询」 |
  | `conversation_unread_total` | integer | 会话页签未读合计（本店会话 `merchant_unread_count` 之和） |
  | `leave_unreplied_count` | integer | 留言页签未回复数 |
  | `idle_timeout_minutes` | integer | P-16 |

- **副作用**：无
- **错误码**：40101、40302

### API-179 在线 / 离线切换
- **方法与路径**：`PUT /api/v1/merchant/cs/online-status`
- **关联需求**：REQ-024（规则 5、AC4）
- **关联页面**：PG-130
- **权限**：商家（冻结时照常可用）
- **请求参数**：`cs_online_pref`（body，`ONLINE` / `OFFLINE`，必填）
- **响应字段**：`cs_online_pref`、`is_online`
- **幂等**：设为当前值无变化
- **副作用**：更新 `shop.cs_online_pref`（经 shop 模块 service）；实际在线状态发生变化时，向与该店铺有会话、且当前在线的买家推送 `cs.presence.changed`（message.md 5.1）
- **错误码**：40101、40302、40001

### API-180 会话列表（商家）
- **方法与路径**：`GET /api/v1/merchant/cs/conversations`
- **说明**：本店会话，按 `last_message_at` 倒序（REQ-024 规则 4），一个买家一条。
- **关联需求**：REQ-024（规则 4、AC1）、REQ-022（AC1）
- **关联页面**：PG-130 左栏「会话」页签
- **权限**：商家
- **请求参数**：`page`、`page_size`（默认 20）
- **响应字段**：分页结构，`items` 为 MerchantConversationItem（5.2）
- **副作用**：无
- **错误码**：40101、40302

### API-181 留言列表
- **方法与路径**：`GET /api/v1/merchant/cs/leave-messages`
- **说明**：本店全部留言（`is_leave_message = 1` 的买家消息），按时间倒序。
- **关联需求**：REQ-024（规则 6、AC2）、REQ-022（AC2）
- **关联页面**：PG-130 左栏「留言」页签
- **权限**：商家
- **请求参数**：`replied`（query，可选，`true` / `false`；不传为全部）、`page`、`page_size`（默认 20）
- **响应字段**：分页结构；`items[]`：`message_id`、`conversation_id`、`buyer`（`{nickname, phone_masked}`）、`preview`（最多 50 字，5.1 预览规则）、`created_at`、`is_replied`；另有 `unreplied_count`
- **副作用**：无
- **错误码**：40101、40302、40001

### API-182 会话详情与侧栏
- **方法与路径**：`GET /api/v1/merchant/cs/conversations/{conversation_id}`
- **关联需求**：REQ-024（规则 4、9；AC1）、REQ-022（规则 4、5；AC1、AC3、AC5）
- **关联页面**：PG-130 中栏头部、右侧栏
- **权限**：商家（本店会话）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `conversation_id` | integer | — |
  | `buyer` | object | `{nickname, phone_masked}`（只这两项，REQ-024 规则 9） |
  | `is_active`、`idle_timeout_minutes` | boolean / integer | 1.1 |
  | `merchant_unread_count` | integer | 商家未读 |
  | `current_product` | object（ProductCard） \| null | `current_product_id` 对应商品（实时） |
  | `latest_ai_transcript` | object（AiTranscript） \| null | 最近一次转人工附带的 AI 对话记录（5.3），侧栏默认折叠 |
  | `recent_orders` | array（OrderSummary） | 该买家在**本店**最近 10 笔订单（trade.md 4.2，`MERCHANT_MASKED` 视图），链接 PG-121 |

- **副作用**：无
- **错误码**：40101、40302、16404

### API-183 会话消息（商家）
- **方法与路径**：`GET /api/v1/merchant/cs/conversations/{conversation_id}/messages`
- **说明**：同 API-173，商家视角：不返回 `MERCHANT_BUSY` 提示；`MERCHANT_OFFLINE` 提示作为「留言来源」系统行显示；`AI_TRANSCRIPT` 显示为系统行「{时间} · 买家由 AI 导购转人工 · 已附带 AI 对话记录（最近 N 轮）与商品卡片，见右侧」。
- **关联需求**：REQ-024（规则 2、4）、REQ-022（AC1、AC3）
- **关联页面**：PG-130 中栏
- **权限**：商家（本店会话）
- **请求参数**：`before_message_id`、`after_message_id`、`limit`（1.8）
- **响应字段**：`items`（array（CsMessage），商家视角）、`has_more_before` / `has_more_after`（1.8）
- **副作用**：无
- **错误码**：40101、40302、40001、16404

### API-184 发送消息 / 回复留言（商家）
- **方法与路径**：`POST /api/v1/merchant/cs/conversations/{conversation_id}/messages`
- **说明**：两个浏览器同时打开工作台时，任一处发送，另一处同步显示（REQ-024 异常与边界）。已结束的会话发送后重新变为进行中。
- **关联需求**：REQ-024（规则 3、6、10；AC2）、REQ-043（商家回复）、REQ-045（规则 1）
- **关联页面**：PG-130、PG-130-L1
- **权限**：商家（本店会话；冻结时照常可用）
- **请求参数**：同 API-174（`client_msg_id`、`msg_type`、`content` / `file_ids`（purpose = `CS_IMAGE`，由 `POST /api/v1/merchant/files` 上传）/ `product_id` / `order_no`）
- **响应字段**：`message`（CsMessage）
- **校验顺序**（TL-B12）：参数 → 归属（16404）→ **幂等**（`client_msg_id` 已存在则直接返回原消息）→ 在线偏好为 `ONLINE`（否则 16410）→ 卡片 / 文件校验（16002 / 16003 / 26007）→ 写入
- **幂等**：`client_msg_id`
- **副作用**（一个事务）：
  - 新增 `cs_message`；`last_message_at`、`buyer_unread_count + 1`；清空 `first_unreplied_at`、`is_busy_tipped = 0`；
  - 发布事件 `cs.merchant_replied`（每条商家消息一次），载荷带 `is_first_reply`（本条是买家消息之后商家的第一条回复）与 `is_reply_to_leave`（被回复的买家消息中含留言）：message 消费者据此生成买家站内消息（只在 `is_first_reply` 时，已决策 CQ-02）与桌面通知（每条，同一会话 1 分钟内合并显示，message.md 5.4、5.6）；
  - 提交后推送：买家全部连接 `cs.message.created`、`cs.conversation.updated`；商家其他连接同上。
- **错误码**：40101、40302、40001、16404、16410、16002、16003、26007

### API-185 标记已读（商家）
- **方法与路径**：`POST /api/v1/merchant/cs/conversations/{conversation_id}/read`
- **说明**：点开会话或留言时调用（PG-130「该会话未读清零」）。
- **关联需求**：REQ-024（规则 4、AC1）
- **关联页面**：PG-130
- **权限**：商家（本店会话）
- **响应字段**：`merchant_unread_count`（0）、`conversation_unread_total`
- **幂等**：重复调用无变化
- **副作用**：`merchant_unread_count = 0`、买家消息写 `read_at`；推送买家端 `cs.message.read`、商家其他连接 `cs.conversation.updated`
- **错误码**：40101、40302、16404

### API-186 可选卡片
- **方法与路径**：`GET /api/v1/merchant/cs/conversations/{conversation_id}/card-candidates`
- **说明**：PG-130-L1「发送商品卡片（本店商品）」/「发送订单卡片（该买家在本店的订单）」。
- **关联需求**：REQ-024（规则 3）；C-Q6
- **关联页面**：PG-130-L1
- **权限**：商家（本店会话）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `card_type` | query | string | 是 | `PRODUCT` / `ORDER` | — |
  | `keyword` | query | string | 否 | 0–60 字 | 仅 `PRODUCT`：按商品名称包含匹配（支持扩展区汉字） |
  | `page`、`page_size` | query | integer | 否 | 默认 20 | — |

- **响应字段**：分页结构；`PRODUCT`：`items` 为 ProductCard（本店非草稿、非删除商品，实时价格与状态）；`ORDER`：`items` 为 OrderSummary（该买家在本店的订单，`MERCHANT_MASKED` 视图，含金额）
- **副作用**：无
- **错误码**：40101、40302、40001、16404

### API-187 客服图片下载（商家）
- **方法与路径**：`GET /api/v1/merchant/cs/conversations/{conversation_id}/files/{file_id}`
- **说明**：同 API-177，按本店会话鉴权。
- **关联需求**：REQ-024（规则 3）、NFR-007
- **关联页面**：PG-130
- **权限**：商家（本店会话，且文件被该会话消息引用）
- **请求参数**：`thumb`（query，可选）
- **响应**：二进制图片流
- **副作用**：无
- **错误码**：40101、40302、16404

---

## 5. 共享结构

### 5.1 CsMessage（客服消息）
| 字段 | 类型 | 说明 |
|---|---|---|
| `message_id` | integer | — |
| `conversation_id` | integer | — |
| `sender_type` | string | `BUYER` / `MERCHANT` / `SYSTEM`（database.md 5.7） |
| `msg_type` | string | `TEXT` / `IMAGE` / `PRODUCT_CARD` / `ORDER_CARD` / `AI_TRANSCRIPT` / `TIP` |
| `content` | string \| null | `TEXT` 的文字（`cs_message.content`） |
| `images` | array | `IMAGE`：由 `file_ids` 组装 `[{file_id, url, thumb_url, width, height}]`，`url` 指向本端的 API-177 / API-187 |
| `product_card` | object（ProductCard） \| null | `PRODUCT_CARD`：按 `product_id` 读时取实时数据（catalog.md 3.4）；商品已删除时为 null，前端显示「商品已不存在」 |
| `order_card` | object（OrderSummary） \| null | `ORDER_CARD`：按 `order_id` 读时取实时状态（trade.md 4.2）；商家视角 `MERCHANT_MASKED` |
| `ai_transcript` | object（AiTranscript） \| null | `AI_TRANSCRIPT`（5.3） |
| `tip_code` | string \| null | `TIP`：5.4 |
| `tip_text` | string \| null | `TIP`：由编码映射的固定文案 |
| `is_leave_message` | boolean | 买家消息是否为留言（页面在时间后标「· 留言」） |
| `is_replied` | boolean \| null | 仅留言：是否已回复 |
| `read_at` | string \| null | 接收方已读时刻（系统消息为 null） |
| `client_msg_id` | string \| null | 发送方生成的 ID（系统消息为 null） |
| `created_at` | string | — |

**预览文字规则**（会话列表、留言列表、站内消息「新留言」「回复了您」、推送）：`TEXT` 取前 50 字（码点），超出加「…」；`IMAGE`「[图片]」；`PRODUCT_CARD`「[商品] {商品名称}」；`ORDER_CARD`「[订单] {订单号}」；`AI_TRANSCRIPT`「[AI 对话记录]」；`TIP` 取提示文案。

### 5.2 会话列表项
**BuyerConversationItem**：`conversation_id`、`shop`（ShopBrief）、`is_frozen`（冻结时列表显示「店铺暂停营业」标签）、`buyer_unread_count`、`last_message_preview`、`last_message_at`、`is_active`。

**MerchantConversationItem**：`conversation_id`、`buyer`（`{nickname, phone_masked}`）、`merchant_unread_count`、`last_message_preview`、`last_message_at`、`is_active`、`has_ai_transcript`（「转人工」标记）。

### 5.3 AiTranscript（转人工附带的 AI 对话记录）
由 guide 在 API-148 中组装、作为 `AI_TRANSCRIPT` 消息的 JSON 快照写入 `cs_message.ai_transcript`；买家端 PG-042 与商家端 PG-130 都**默认折叠、展开后逐条完整显示**（ux-spec 5.7.7）。

| 字段 | 类型 | 说明 |
|---|---|---|
| `transferred_at` | string | 转接时刻 |
| `shop_name` | string | 转接目标店铺（买家端分隔提示「已转接 {店铺名} 客服」） |
| `round_count` | integer | 本次附带的轮数（≤ P-15 = 20，REQ-022-AC5） |
| `rounds` | array | 按时间正序，每项一轮：`asked_at`、`question`（买家提问原文，始终保留）、`answer` |
| `rounds[].answer.is_hidden` | boolean | 该回答的 `order_shop_ids`（guide 留痕）含目标店铺以外的店铺时为 true（REQ-022 规则 5、AC3） |
| `rounds[].answer.content` | string | 回答全文；`is_hidden` 时固定为「[其他店铺订单信息已隐藏]」；回答失败时为「（回答失败）」；已停止时为已生成部分 +「……（已停止生成）」 |
| `rounds[].answer.cards` | array（GuideCard） | 回答时的卡片快照（guide.md 6.3）；`is_hidden` 时为 `[]` |
| `rounds[].answer.sources` | array | `[{display_title}]`；`is_hidden` 时为 `[]` |
| `rounds[].answer.action_labels` | array（string） | 回答中的按钮文字；`is_hidden` 时为 `[]` |
| `context_card` | object（GuideCard） \| null | 转接时上下文的商品 / 订单卡片快照（「当前咨询的商品」） |

**组装规则**：一轮 = 一条买家提问 + 它的最新一次回答；不含分隔提示；取会话最近 P-15 轮。是否「其他店铺」按回答留痕 `gd_message.order_shop_ids` 判断：数组中存在目标店铺以外的店铺即整条隐藏（含正文转述与卡片），对应提问保留原样。商家端看到的订单卡片已按导购脱敏规则处理（手机号脱敏、地址到区县）。

### 5.4 系统提示（`tip_code`）
| `tip_code` | 文案 | 写入时机 | 买家端 | 商家端 |
|---|---|---|---|---|
| `MERCHANT_OFFLINE` | 商家暂不在线，您的消息将作为留言，商家上线后回复 | 一段留言的第一条之后（1.4） | 显示 | 显示为「以下为离线留言」系统行 |
| `MERCHANT_BUSY` | 商家可能正忙，您可以继续留言，商家会尽快回复 | 扫描器：首条未回复 ≥ 3 分钟且商家在线、本轮未提示（REQ-024-AC3） | 显示 | 不返回 |

「已转接 {店铺名} 客服」由 `AI_TRANSCRIPT` 消息呈现；「会话已结束」「已重新开始会话」由前端按 P-16 推算（1.1），都不是 `TIP`。

### 5.5 商家在线判定（供 catalog PG-004 / PG-005、cs、guide 共用）
- **在线** = 店铺 `cs_online_pref = ONLINE` **且** 至少有一个登记中的工作台连接（REQ-024 规则 5；database.md 5.18）。
- 工作台连接登记：商家后台在 PG-130 建立 `/api/v1/merchant/ws` 连接后发送 `cs.workbench.open`；连接登记在 Redis `ink:{env}:cs:presence:{shop_id}`（每个连接一项，60 秒过期，客户端每 25 秒 `ping` 续期）；`cs.workbench.close` 或正常断开后 30 秒宽限再移除；异常断开靠 60 秒过期。因此关闭工作台或退出登录后 ≤ 2 分钟变为离线（REQ-024-AC4）。Redis 不可用时退化为本实例内存登记（architecture.md 3.7）。
- 实现位置：shop 模块提供 `ShopCsPresenceService.isOnline(shopId)`（读 `cs_online_pref` + common/redis 在线登记），catalog（PG-004 / PG-005 的客服状态）与 cs 都调用它，避免 catalog 反向依赖 cs（architecture.md 3.2）。
- 实际在线状态因偏好切换、首个工作台连接登记、最后一个连接宽限结束而变化时，推送 `cs.presence.changed`（message.md 5.1）；因心跳过期导致的离线不主动推送，买家端在下次加载或发消息时得到最新状态。

---

## 6. 交接与依赖
| 对象 | 内容 |
|---|---|
| A1 · catalog.md | PG-004 / PG-005 的商家客服在线状态按 5.5 计算；店铺冻结时商品页、店铺页不出现「联系商家」入口（REQ-042 规则 2e）；ProductCard 结构（3.4） |
| A1 · system.md | 上传接口对 `CS_IMAGE` 的格式 / 大小错误码文案按 ux-spec 5.7.7 呈现；通用私有文件下载只认上传者，客服图片对方下载走 API-177 / API-187（api.md 1.10 客服图片例外） |
| A1 · shop.md | `shop.cs_online_pref` 的读写由 shop 模块 service 提供；`cs_hours`（客服时间说明，REQ-041） |
| A2 · trade.md | OrderSummary（4.2，`BUYER` / `MERCHANT_MASKED` 视图）；`OrderQueryService` 按「买家 + 店铺」分页查询订单、取最近 10 笔 |
| guide.md | API-148 调用 cs 服务写入 `AI_TRANSCRIPT`（5.3），并设置 `current_product_id` |
| message.md | 事件 `cs.leave_message.created`、`cs.merchant_replied` 的载荷与文案（message.md 5.5、5.6）；WebSocket 事件载荷（message.md 5.1） |

---

## 7. 验收标准 → 承载（PM-D01）
| AC | 承载 | 判定要点 |
|---|---|---|
| REQ-022-AC1 | guide API-148 写入 `AI_TRANSCRIPT`（5.3）；API-180（会话出现）、API-182 `latest_ai_transcript`、API-183 | 工作台出现会话；展开记录完整显示 5 轮与 G1 卡片 |
| REQ-022-AC2 | API-174（商家离线 → `is_leave_message = true` + `MERCHANT_OFFLINE`）；API-181 | 买家看到留言提示；留言列表有「请问能配木盒吗」 |
| REQ-022-AC3 | 5.3 按 `order_shop_ids` 整条隐藏 | 记录中看不到 O7 任何信息，提问仍显示 |
| REQ-022-AC5 | 5.3 取最近 P-15 轮 | `round_count = 20` |
| REQ-024-AC1 | API-171（`current_product_id`）→ API-174 → API-180（`merchant_unread_count = 1`）→ API-182（`current_product`、`phone_masked`） | 列表出现买家、未读 1、侧栏 G1 卡片与脱敏手机号 |
| REQ-024-AC2 | API-174（留言 + 提示）→ API-181 → API-184 发布 `cs.merchant_replied`（`is_reply_to_leave = true`）→ message 生成 `CS_REPLIED`「墨石斋回复了您的留言」 | 留言可见；回复后买家消息中心出现该消息（message.md 第 7 节） |
| REQ-024-AC3 | 1.4 扫描器写 `MERCHANT_BUSY`（`is_busy_tipped`、`first_unreplied_at`） | T + 3 分钟 30 秒后有提示，T + 3 分钟前没有 |
| REQ-024-AC4 | 5.5 在线判定（60 秒过期 + 30 秒宽限）；catalog PG-004 读同一判定 | T + 2 分 30 秒后显示离线 |
| REQ-024-AC5 | 1.2 归属校验 → 16404（API-172 / 173 / 174） | 「会话不存在」，看不到消息 |

---

## 8. 待确认问题
本版无新的待确认问题。V0.1 的 CQ-01（字段需求，已落入 database.md 4.29 / 4.30）、CQ-02（商家回复只在第一条回复时生成站内消息）已由用户于 2026-11-26 按推荐决策，结论已写入正文（1.4、API-184）。
