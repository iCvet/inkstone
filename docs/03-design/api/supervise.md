# 接口详情 · G13 平台监管（supervise）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.1 |
| 状态 | 已评审 |
| 负责角色 | 架构师 |
| 依据 | PRD V1.3（REQ-042 全部；REQ-043 规则 1、异常与边界、AC4～AC7（CHG-003）；4.2.2 商品、4.2.6 店铺状态图；REQ-028 规则 13；REQ-032（运营只读物流）；NFR-007、NFR-008、NFR-014）；交互说明 V1.1（`pages/ops.md` PG-240、PG-240-L1、PG-241、PG-241-L1、PG-242、PG-243、0.4.3；ux-spec 5.7.1、5.7.4、6.7、6.17）；architecture.md V0.5（3.2 模块依赖与只读查询例外、3.3、3.5「监管连带取消补偿」、3.8 全局加锁顺序、5.3）；api.md V0.4（总纲）；database.md V0.5（4.9、4.11、5.3、5.9、5.17、5.19）；trade.md 4.2 / 4.4、fulfillment.md 4.2、aftersale.md 4.1 / 4.2；技术评审记录 `reviews/design-review-v0.4.md` |
| 更新日期 | 2026-11-28 |

> 本册是 api.md 第 4 节 G13 的分册，遵守 api.md 第 1、2 节。编号段 API-350～API-369，本版使用 API-350～API-361，API-362～API-369 保留。全部接口为运营端，计划迭代 Sprint 4。订单 / 售后 / 支付 / 物流 / 结算的展示结构**直接复用 A2 分册**（TL-B05），本册只定义监管特有的字段与操作。字段名与 database.md 第 4 节列名同义时同名；类型只用 JSON 类型名；店铺对象为 `ShopBrief`。

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿（P3 第二部分 · 包 A3）：本组约定（连带处理顺序、脱敏、操作日志）；23xxx 错误码；12 个接口（商品 4、店铺 4、订单与售后 4） | 架构师 | — |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：登记用户决策 SQ-01（采纳，architecture.md 3.5 新增「监管连带取消补偿」扫描）；操作记录结构引用 system.md 4.3 | 架构师 | — |
| V0.3 | 2026-11-28 | 按技术评审 design-review-v0.4 修订：(1) TL-B05 API-359 直接返回 `OrderDetail`（`OPS` 视图，trade.md 4.4），另加 `aftersale_details: array（AftersaleDetail）`；API-358 `items[]` 为 `OrderSummary` + 附加字段；API-360 为 `LogisticsTrace`；API-361 为 `AftersaleSummary` + `is_refund_exception`；(2) PM-D05（用户已决策）API-353 / API-357 发布 `product.violation_lifted` / `shop.unfrozen`，商家收到站内消息；(3) PM-D01 新增第 7 节「验收标准 → 承载」（REQ-042 AC1～AC8）；(4) PM-D09 SQ-01 已决策，1.2 改为结论；(5) TL-B04 / B15 字段与列名同名（`story`、`cs_hours`、店铺 `created_at`、退货地址 `receiver_name` / `receiver_phone_masked` / 省市区），类型改 JSON 类型名，店铺对象改 `ShopBrief`；连带取消按全局加锁顺序（项目经理口径 3）；TL-B20 整洁问题 | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-11-28 | CHG-003 联动（已批准）：(1) D1 API-352 / 353 / 356 / 357「关联需求」回指 REQ-043（规则 1、异常与边界；AC4～AC7），去掉「CHG-003 待补」（接口清单与 api.md 总纲同步）；(2) D4 API-353 状态事务内经 shop 模块读取所属店铺状态（不加锁），写入 `product.violation_lifted` 载荷 `shop_frozen`；(3) D6 API-351 增加 `shop_status`，供 PG-240「解除违规」确认弹窗区分店铺冻结时的文案；(4) 第 7 节补 REQ-043-AC4～AC7 承载；1.1 注明 NFR-014 已含解除违规、解除冻结 | 架构师 | CHG-003 |

---

## 1. 本组约定

### 1.1 模块与数据
- supervise 没有自有表（database.md 第 3 节）。状态变更调用下层模块 service 完成：商品违规下架 / 解除由 product 模块执行状态转换，冻结 / 解冻由 shop 模块执行，连带的待支付订单取消由 trade 模块的系统取消执行（`SYSTEM_PRODUCT_VIOLATION` / `SYSTEM_SHOP_FROZEN`，database.md 5.9，CHG-002 要点 2-2「系统原因只由内部调用传入」）。
- 列表与只读详情按 architecture.md 3.2「只读查询例外」在 supervise 的 mapper XML 中 JOIN 下层表完成筛选与分页。
- 操作日志（NFR-014、REQ-042 规则 4）与业务状态在同一事务写入 `sys_operation_log`，动作编码 `PRODUCT_VIOLATION_OFF`、`PRODUCT_VIOLATION_LIFT`、`SHOP_FREEZE`、`SHOP_UNFREEZE`（database.md 5.17），记录原因与前后状态；操作人「运营管理员（{账号}）」（ux-spec 6.17）。PRD V1.3 NFR-014「关键操作」已列入违规下架、解除违规、冻结、解除冻结（CHG-003），与上述 4 个动作编码一一对应，无新增编码。

### 1.2 连带处理顺序（违规下架、冻结）
外部调用不放在持有行锁的事务内（architecture.md 3.8），因此分两段：
1. **状态事务**：条件更新商品 / 店铺状态（`WHERE status = 原状态`）+ 原因与时间（`prd_product.violation_reason` / `violation_at`、`shop.frozen_reason` / `frozen_at`）+ 操作日志 + 事件（`product.violation_off` / `shop.frozen`）；提交后经监听端口（`ProductLifecycleListener` / `ShopLifecycleListener`）通知 knowledge 刷新可见来源快照（P-14 内退出知识库，REQ-042 规则 1、2b）。
2. **连带取消**：提交后，按订单 ID 升序逐笔调用 trade 的系统取消（与 architecture.md 5.3 支付超时取消同一路径：先向支付通道确认 → 已付款按支付成功处理并继续履约；未付款或确认失败照常取消、释放库存、合并支付单整体失效，REQ-028 规则 13、REQ-042 规则 2c、AC7）。每笔独立事务，按全局加锁顺序（订单 → 支付单 → 商品 / SKU，architecture.md 3.8）加锁；一笔失败不影响其他订单与已提交的状态变更。
- 商品先于订单变为「违规下架」：订单取消时孤品的库存释放是「已锁定 → 在售」的条件更新，此时影响 0 行，商品保持「违规下架」（4.2.2「已锁定 → 违规下架」）。
- 连带取消不发布站内消息事件（REQ-043 买家事件只含「订单超时取消」）；买家端取消原因显示「商品已下架」（ux-spec 5.7.1）。
- **补偿（已决策 SQ-01）**：请求内连带取消失败的订单记 ERROR 日志并在响应中列出；状态事务提交后进程中断、或并发下单晚于查询而遗漏的待支付订单，由扫描任务「监管连带取消补偿」（architecture.md 3.5，每 5 秒）按对应原因取消。

### 1.3 脱敏（NFR-008、ux-spec 6.7）
运营端全部页面：买家、商家联系人、申请人手机号前 3 位 +「****」+ 后 4 位；收货地址、退货地址只到区县，后缀「（详细地址已隐藏）」由前端添加；收款账户只显示后 4 位。所有响应字段在服务端已脱敏，不返回完整值；A2 结构一律取 `OPS` 视图（trade.md 1.2.2）。

### 1.4 只读
订单与售后监管的响应不含任何 `can_xxx` 操作标识或 `actions`，页面没有修改订单或售后状态的入口（REQ-042 规则 3、AC4）。

---

## 2. 错误码（23xxx，本包分配）
| 错误码 | HTTP | 文案 | 触发 | 前端处理 |
|---|---|---|---|---|
| 23410 | 409 | 店铺已冻结 | 对已冻结店铺再次冻结（REQ-042 异常与边界「按钮不可用」，绕过页面时返回） | Toast 后刷新，「冻结」置灰并注明「店铺已冻结」 |
| 23411 | 409 | 店铺未冻结 | 对营业中店铺解除冻结 | Toast 后刷新 |
| 23412 | 409 | 该商品当前状态不能违规下架 | 商品为草稿或已删除 | Toast 后刷新 |
| 23413 | 409 | 该商品已违规下架 | 重复违规下架（并发或重复提交） | Toast 后刷新 |
| 23414 | 409 | 该商品未处于违规下架状态 | 对非违规下架商品解除违规 | Toast 后刷新 |

- 判定口径（api.md 2.1，TL-B19）：以上都是「对象当前状态不允许该操作」，统一 409。
- 原因缺失或不在 5–500 字：40001（`field = reason`，文案「请填写下架原因（5–500 字）」/「请填写冻结原因（5–500 字）」）。
- 订单号格式不符（PG-242 订单页签）：40001（`field = order_no`，「请输入正确的订单号」，订单号为 16 位数字，database.md 第 6 节）；日期起晚于止：40001「开始日期不能晚于结束日期」。
- 资源不存在复用所属模块的 `MM404`：商品 12404、店铺 11404、订单 18404（运营端不涉及越权，资源确实不存在时返回）。

---

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 迭代 | 关联需求 | 页面 |
|---|---|---|---|---|---|---|---|
| API-350 | GET | `/api/v1/ops/supervision/products` | 商品监管列表 | 运营 | S4 | REQ-042 规则 1 | PG-240 |
| API-351 | GET | `/api/v1/ops/supervision/products/{product_id}` | 商品监管详情 | 运营 | S4 | REQ-042 规则 1、4；REQ-043 异常与边界（确认弹窗区分店铺冻结） | PG-240-L1、PG-240 确认弹窗 |
| API-352 | POST | `/api/v1/ops/supervision/products/{product_id}/violation-off` | 违规下架 | 运营 | S4 | REQ-042 规则 1、4；AC1、AC8；REQ-043 规则 1、AC4 | PG-240 |
| API-353 | POST | `/api/v1/ops/supervision/products/{product_id}/violation-lift` | 解除违规 | 运营 | S4 | REQ-042 规则 1、4；AC8；REQ-043 规则 1、异常与边界、AC4、AC5、AC7 | PG-240 |
| API-354 | GET | `/api/v1/ops/supervision/shops` | 店铺监管列表 | 运营 | S4 | REQ-042 规则 2 | PG-241 |
| API-355 | GET | `/api/v1/ops/supervision/shops/{shop_id}` | 店铺监管详情 | 运营 | S4 | REQ-042 规则 2、4 | PG-241-L1 |
| API-356 | POST | `/api/v1/ops/supervision/shops/{shop_id}/freeze` | 冻结店铺 | 运营 | S4 | REQ-042 规则 2、4；AC2、AC6、AC7；REQ-043 规则 1、AC6 | PG-241 |
| API-357 | POST | `/api/v1/ops/supervision/shops/{shop_id}/unfreeze` | 解除冻结 | 运营 | S4 | REQ-042 规则 2、4；AC3、AC5；REQ-043 规则 1、异常与边界、AC6、AC7 | PG-241 |
| API-358 | GET | `/api/v1/ops/supervision/orders` | 订单监管列表 | 运营 | S4 | REQ-042 规则 3 | PG-242（订单页签） |
| API-359 | GET | `/api/v1/ops/supervision/orders/{order_no}` | 订单监管详情（只读） | 运营 | S4 | REQ-042 规则 3、AC4；REQ-030-AC4；REQ-046-AC2、AC5 | PG-243 |
| API-360 | GET | `/api/v1/ops/supervision/orders/{order_no}/logistics` | 订单物流（只读） | 运营 | S4 | REQ-032（运营只读）、AC1、AC3 | PG-243（物流区块） |
| API-361 | GET | `/api/v1/ops/supervision/aftersales` | 售后监管列表 | 运营 | S4 | REQ-042 规则 3；REQ-035（只读） | PG-242（售后单页签） |

---

## 4. 接口详情

### API-350 商品监管列表
- **方法与路径**：`GET /api/v1/ops/supervision/products`
- **说明**：全平台商品，按 `listed_at` 倒序（从未上架的草稿排在最后，按 `created_at` 倒序）；不含已删除商品。
- **关联需求**：REQ-042（规则 1）
- **关联页面**：PG-240
- **权限**：运营
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `shop_id` | query | integer | 否 | — | 店铺 |
  | `category` | query | string | 否 | `INKSTONE` / `TEA_TRAY` / `ORNAMENT` | database.md 5.3 |
  | `status` | query | string | 否 | `ON_SALE` / `LOCKED` / `SOLD` / `OFF_SHELF` / `VIOLATION_OFF` / `DRAFT` | 不传 = 全部（不含 `DELETED`） |
  | `product_type` | query | string | 否 | `UNIQUE` / `STANDARD` | — |
  | `keyword` | query | string | 否 | 0–60 字 | 商品名称包含匹配，支持扩展区汉字（NFR-017） |
  | `page`、`page_size` | query | integer | 否 | 默认 20 | — |

- **响应字段**（`items[]`）：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `product_id` | integer | — |
  | `name` | string | 商品名称（`prd_product.name`） |
  | `main_image_url` | string \| null | 主图缩略图 |
  | `product_type` | string | `UNIQUE` / `STANDARD` |
  | `shop` | object（ShopBrief） | — |
  | `category` | string | — |
  | `price` | string | 孤品价格；标准品为最低 SKU 价格 |
  | `is_price_from` | boolean | 标准品多价格时为 true（展示「起」） |
  | `stock_total` | integer | 可售库存合计（孤品在售为 1） |
  | `status` | string | database.md 5.3 |
  | `violation_reason` | string \| null | 违规下架时的原因（列表在状态下方显示） |
  | `violation_at` | string \| null | 违规下架时间 |
  | `listed_at` | string \| null | 上架时间 |
  | `can_violation_off` | boolean | 孤品：在售 / 已下架 / 已锁定 / 已售出；标准品：在售 / 已下架（REQ-042 规则 1） |
  | `can_lift` | boolean | 状态为违规下架 |

- **副作用**：无
- **错误码**：40001

### API-351 商品监管详情
- **方法与路径**：`GET /api/v1/ops/supervision/products/{product_id}`
- **说明**：PG-240-L1 抽屉；同时提供违规下架、解除违规确认弹窗需要的影响说明数据（PG-240 交互说明）。
- **关联需求**：REQ-042（规则 1、2a、4）；REQ-043（异常与边界「店铺已冻结期间解除违规」，CHG-003）
- **关联页面**：PG-240-L1、PG-240 确认弹窗
- **权限**：运营
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | （API-350 列表项全部字段） | — | — |
  | `images` | array | `[{url, thumb_url}]` |
  | `attributes` | object | 类目属性（字段同 catalog.md 商品详情的类目属性结构，如 `stone_type`、`length_mm` / `width_mm` / `height_mm`） |
  | `description_summary` | string | 商品描述文字块拼接的前 200 字（不含图片） |
  | `effective_archive` | object \| null | 生效档案版本 `{archive_id, archive_version_id, version_no, approved_at}`，链接 PG-211 |
  | `pending_payment_order_nos` | array（string） | 含该商品的待支付订单号（违规下架时将被取消，最多列 10 个） |
  | `paid_order_count` | integer | 含该商品的已支付订单数（待发货、已发货、已完成） |
  | `active_paid_order_nos` | array（string） | 未全额退款的已支付订单号（最多 10 个；确认弹窗「已支付订单 … 继续履约和售后」） |
  | `lift_target_status` | string \| null | 解除违规后将回到的状态：孤品有未全额退款的已支付订单 → `SOLD`，否则 `OFF_SHELF`；标准品 `OFF_SHELF`（4.2.2）；非违规下架为 null |
  | `shop_status` | string | 所属店铺当前状态 `OPEN` / `FROZEN`（database.md 5.2；CHG-003 D6）。PG-240「解除违规」确认弹窗：`lift_target_status = OFF_SHELF` 且 `shop_status = FROZEN` 时不写无条件的「商家可以重新上架」，改为店铺解除冻结后才能上架的写法（文案由交互说明 PG-240 定，口径同 message.md 5.6 `shop_frozen = true` 分支）；弹窗以提交时 API-353 的实际结果为准，打开弹窗后店铺状态变化不另行校验 |
  | `operation_records` | array（OperationRecord） | 违规下架、解除违规的操作记录（api.md 1.15、system.md 4.3；说明含原因与「状态：在售 → 违规下架」） |

- **副作用**：无
- **错误码**：12404

### API-352 违规下架
- **方法与路径**：`POST /api/v1/ops/supervision/products/{product_id}/violation-off`
- **说明**：商品变为「违规下架」，商家不能自行重新上架，商家后台显示原因；该商品的待支付订单在向支付通道确认未付款后自动取消；已支付订单继续履约和售后（REQ-042 规则 1）。
- **关联需求**：REQ-042（规则 1、4；AC1、AC8）、REQ-028（规则 13）、REQ-043（规则 1 商家「商品被违规下架」消息；AC4）、REQ-014（规则 1，P-14 内退出知识库）
- **关联页面**：PG-240（买家端 PG-004「该商品已下架」、导购上下文解除；商家端 PG-110 / PG-111 / PG-131）
- **权限**：运营
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `reason` | body | string | 是 | 去首尾空白后 5–500 字（码点） | 下架原因（写入 `violation_reason`） |

- **请求示例**：`{ "reason": "商品描述含「宋代古砚」字样，暗示文物属性（平台只售现代工艺品）" }`
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `product_id` | integer | — |
  | `status` | string | `VIOLATION_OFF` |
  | `violation_reason`、`violation_at` | string | — |
  | `cancelled_order_nos` | array（string） | 本次连带取消成功的订单 |
  | `paid_on_confirm_order_nos` | array（string） | 取消前确认已付款、按支付成功处理的订单（继续履约） |
  | `cancel_failed_order_nos` | array（string） | 连带取消失败的订单（由补偿扫描处理，1.2） |

- **校验顺序**：参数（原因）→ 商品存在（12404）→ 状态：已是违规下架 → 23413；草稿 / 已删除 → 23412；标准品已锁定 / 已售出不适用 → 状态事务（条件更新，并发冲突时按最新状态返回 23413 / 23412）→ 连带取消（1.2）。原因无效时不改状态、不取消订单、不写日志。
- **幂等**：条件更新；重复提交返回 23413
- **副作用**：
  - 状态事务：`prd_product.status = VIOLATION_OFF`（写 `violation_reason`、`violation_at`）；操作日志 `PRODUCT_VIOLATION_OFF`；事件 `product.violation_off`（message.md 5.5，商家站内消息「商品被违规下架」）；提交后 knowledge 刷新可见来源快照；
  - 连带：含该商品的待支付订单逐笔系统取消（`SYSTEM_PRODUCT_VIOLATION`）；
  - 不影响已支付订单、结算记录与已有客服会话。
- **错误码**：40001、12404、23412、23413

### API-353 解除违规
- **方法与路径**：`POST /api/v1/ops/supervision/products/{product_id}/violation-lift`
- **说明**：孤品没有未全额退款的已支付订单 → 回到「已下架」（商家可重新上架）；有 → 回到「已售出」；标准品 → 「已下架」（4.2.2、REQ-042-AC8）。不填原因（PG-240）。商家收到站内消息「商品已解除违规」（用户已决策 PM-D05，PRD V1.3 REQ-043 规则 1，CHG-003）；正文写明解除后的状态，回到「已下架」且所属店铺已冻结时写「店铺解除冻结后可以重新上架」（REQ-042 规则 2a，message.md 5.6）。
- **关联需求**：REQ-042（规则 1、2a、4；AC8）、REQ-043（规则 1、异常与边界；AC4、AC5、AC7）
- **关联页面**：PG-240（商家端 PG-110、PG-131）
- **权限**：运营
- **请求参数**：无
- **响应字段**：`product_id`、`status`（`OFF_SHELF` / `SOLD`）
- **校验顺序**：商品存在（12404）→ 状态为违规下架（否则 23414）→ 计算目标状态（「未全额退款的已支付订单」= 含该商品、状态为待发货 / 已发货 / 已完成且该商品 `refunded_amount` < `item_amount` 的订单）→ 条件更新 → 读取所属店铺状态（经 shop 模块查询接口，普通一致性读、不加锁；supervise 已依赖 shop，不新增依赖）
- **幂等**：条件更新；重复提交返回 23414
- **副作用**：商品状态变更、清空 `violation_reason` / `violation_at`（原因保留在操作日志）；操作日志 `PRODUCT_VIOLATION_LIFT`；事件 `product.violation_lifted`（message.md 5.5，载荷含 `to_status` 与 `shop_frozen` = 上一步读到的店铺状态是否为 `FROZEN`，CHG-003 D4；商家站内消息按 5.6 分支渲染）；以上与状态更新同一事务；提交后 knowledge 刷新（「已售出」时生效档案重新纳入知识库）。`shop_frozen` 是操作时刻的快照：与「解除冻结」几乎同时发生时可能为旧值，商家随后会收到「店铺已解除冻结」消息，接受此偏差（CHG-003 4.2 R1）
- **错误码**：12404、23414

### API-354 店铺监管列表
- **方法与路径**：`GET /api/v1/ops/supervision/shops`
- **关联需求**：REQ-042（规则 2）
- **关联页面**：PG-241
- **权限**：运营
- **请求参数**：`keyword`（query，店铺名称或主体名称包含匹配，0–60 字）、`status`（`OPEN` / `FROZEN`，不传 = 全部）、`page`、`page_size`
- **响应字段**（`items[]`）：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `shop` | object（ShopBrief） | `{shop_id, shop_name, logo_url}` |
  | `entity_type`、`entity_name` | string \| null | 主体类型（database.md 5.2）与名称（取生成本店的 `shop_application`；预置店铺取种子数据） |
  | `contact_name` | string \| null | 联系人（同上） |
  | `contact_phone_masked` | string \| null | 联系手机（脱敏） |
  | `on_sale_count` | integer | 在售商品数 |
  | `pending_payment_order_count` | integer | 待支付订单数（冻结确认弹窗「待支付订单 {N} 笔」） |
  | `created_at` | string | 开店时间（`shop.created_at`） |
  | `is_preset` | boolean | 预置店铺（`application_id` 为空，页面注明「预置」） |
  | `status` | string | `OPEN` / `FROZEN` |
  | `frozen_reason`、`frozen_at` | string \| null | — |
  | `can_freeze`、`can_unfreeze` | boolean | 已冻结时 `can_freeze = false`（按钮置灰，旁注「店铺已冻结」） |

- **副作用**：无
- **错误码**：40001

### API-355 店铺监管详情
- **方法与路径**：`GET /api/v1/ops/supervision/shops/{shop_id}`
- **关联需求**：REQ-042（规则 2、4）
- **关联页面**：PG-241-L1
- **权限**：运营
- **响应字段**：API-354 列表项全部字段，另加 `intro`（店铺简介）、`story`（匠人 / 工作室故事）、`cs_hours`（客服时间说明）、`return_addresses`（`[{receiver_name, receiver_phone_masked, province_name, city_name, district_name, is_default}]`，只到区县）、`operation_records`（array（OperationRecord）：冻结、解除冻结，说明含原因）
- **副作用**：无
- **错误码**：11404

### API-356 冻结店铺
- **方法与路径**：`POST /api/v1/ops/supervision/shops/{shop_id}/freeze`
- **说明**：冻结影响见 REQ-042 规则 2 a～g。本接口负责：店铺状态、操作日志、商家消息、知识库刷新、待支付订单连带取消；其余影响由各模块按「店铺已冻结」状态在读写时判定（商品不可见与购物车失效 A1 / A2；商家后台受限 api.md 1.2「冻结受限」；暂停结算 A2；客服 cs.md 1.5；导购上下文 guide.md 1.2）。
- **关联需求**：REQ-042（规则 2、4；AC2、AC6、AC7）、REQ-028（规则 6、13）、REQ-043（规则 1 商家「店铺已被冻结」消息；AC6）、REQ-014（规则 1）
- **关联页面**：PG-241（并影响 PG-104、PG-131、PG-004、PG-005、PG-010、PG-040、PG-042、PG-230）
- **权限**：运营
- **请求参数**：`reason`（body，string，必填，5–500 字）
- **请求示例**：`{ "reason": "店铺介绍冒用「博物馆」名义，待提供证明" }`
- **响应字段**：`shop_id`、`status`（`FROZEN`）、`frozen_reason`、`frozen_at`、`cancelled_order_nos`、`paid_on_confirm_order_nos`、`cancel_failed_order_nos`（同 API-352）
- **校验顺序**：参数（原因）→ 店铺存在（11404）→ 状态为营业中（否则 23410）→ 状态事务 → 连带取消（1.2，该店铺全部待支付订单，原因 `SYSTEM_SHOP_FROZEN`）
- **幂等**：条件更新；重复提交返回 23410
- **副作用**：
  - 状态事务：`shop.status = FROZEN`（写 `frozen_reason`、`frozen_at`）；操作日志 `SHOP_FREEZE`；事件 `shop.frozen`（商家站内消息「店铺已被冻结」）；提交后 knowledge 刷新（店铺档案 P-14 内退出知识库）；
  - 连带：待支付订单逐笔系统取消；合并支付单含该店铺订单时整单失效、其他店铺订单保持待支付（由 trade / payment 的取消路径处理，REQ-042-AC7）；
  - 已支付订单、售后时限、自动确认、结算记录流转不受影响（REQ-042 规则 2d、2f）。
- **错误码**：40001、11404、23410

### API-357 解除冻结
- **方法与路径**：`POST /api/v1/ops/supervision/shops/{shop_id}/unfreeze`
- **说明**：原在售商品恢复可见、可购买；生效档案 P-14 内重新纳入知识库；可以照常执行结算（REQ-042 规则 2 解冻后、AC3、AC5）。不填原因。商家收到站内消息「店铺已解除冻结」（用户已决策 PM-D05，PRD V1.3 REQ-043 规则 1，CHG-003）。
- **关联需求**：REQ-042（规则 2、4；AC3、AC5）、REQ-043（规则 1、异常与边界「重复提交只收到 1 条」；AC6、AC7）
- **关联页面**：PG-241（商家端 PG-104、PG-131）
- **权限**：运营
- **请求参数**：无
- **响应字段**：`shop_id`、`status`（`OPEN`）
- **校验顺序**：店铺存在（11404）→ 状态为已冻结（否则 23411）→ 条件更新
- **幂等**：条件更新；重复提交返回 23411
- **副作用**：`shop.status = OPEN`、清空 `frozen_reason` / `frozen_at`（保留在操作日志）；操作日志 `SHOP_UNFREEZE`；事件 `shop.unfrozen`（message.md 5.5，商家站内消息）；提交后 knowledge 刷新
- **错误码**：11404、23411

### API-358 订单监管列表
- **方法与路径**：`GET /api/v1/ops/supervision/orders`
- **说明**：全平台订单只读列表，按下单时间倒序（PG-242）。
- **关联需求**：REQ-042（规则 3）
- **关联页面**：PG-242（订单页签）
- **权限**：运营
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `shop_id` | query | integer | 否 | — | — |
  | `status` | query | string | 否 | database.md 5.9 订单 6 个状态 | — |
  | `from`、`to` | query | string（`YYYY-MM-DD`） | 否 | from ≤ to | 下单日期，含首尾 |
  | `order_no` | query | string | 否 | 16 位数字（40001「请输入正确的订单号」） | 精确匹配 |
  | `page`、`page_size` | query | integer | 否 | 默认 20 | — |

- **响应字段**：分页结构；`items[]` 为 **`OrderSummary`**（trade.md 4.2，`OPS` 视图：订单号、状态、下单时间、店铺、商品、件数、应付 / 已退款、各节点时刻、完成方式、取消原因编码、自动确认、售后截止、`has_active_aftersale` / `active_aftersale_no`）另加：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `buyer` | object | `{nickname, phone_masked}` |
  | `shipment_brief` | object \| null | 状态说明行需要的发货摘要 `{express_company_name, tracking_no}`（ShipmentInfo 子集，fulfillment.md 4.1） |
  | `active_aftersale_status` | string \| null | `active_aftersale_no` 对应的售后状态（「售后中 · SH… 待商家处理」） |
  | `return_back` | object \| null | 异常款项退回标记 `{return_no, status}`（ReturnBackBrief 子集，payment.md 4.2） |

  取消原因三端写法由前端按 ux-spec 5.7.1 映射 `cancel_reason`。
- **副作用**：无
- **错误码**：40001

### API-359 订单监管详情（只读）
- **方法与路径**：`GET /api/v1/ops/supervision/orders/{order_no}`
- **说明**：**直接返回 `OrderDetail` 的 `OPS` 视图**（trade.md 4.4，不另起结构，TL-B05），与 PG-021（买家）、PG-121（商家）口径一致；不含 `actions`。PG-243「售后记录」区块需要问题说明、凭证、处理记录与退款记录，`OrderDetail.aftersales` 只有摘要，因此另加 `aftersale_details`。物流轨迹单独由 API-360 加载（查询失败只影响物流区块）。
- **关联需求**：REQ-042（规则 3、AC4）、REQ-030（AC4，七天无理由确认记录）、REQ-035（只读）、REQ-046（AC2、AC5，沙箱渠道与渠道退款单号）
- **关联页面**：PG-243（结算记录 → PG-231；异常款项「去处理」→ PG-233）
- **权限**：运营
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `OrderDetail` 全部字段（`OPS` 视图） | — | trade.md 4.4：`OrderSummary` 字段、`items`（OrderItemSnapshot，含 `unique_confirmation`、`refunded_amount`）、`receiver`（ReceiverInfo 脱敏）、`buyer`、`buyer_remark`、`amounts`、`payment`（PaymentBrief，含 `pay_no`、`channel_trade_no`）、`return_backs`（ReturnBackBrief）、`shipment`（ShipmentInfo，含 `modifications`）、`aftersales`（array（AftersaleSummary））、`settlement`（SettlementBrief）、`operation_records` |
  | `aftersale_details` | array（AftersaleDetail） | aftersale.md 4.2 **运营视图**：与 `aftersales` 一一对应（同一组售后单、同一顺序，按申请时间倒序），补充 `description`、`evidence_files`、`deadlines`、`return_address`（只到区县）、`return_shipment`、`rejection`、`refund_records`（含渠道「…（原路退回）」与 `TK…`）、`process_records`；无售后时为 `[]` |

- **副作用**：无
- **错误码**：18404

### API-360 订单物流（只读）
- **方法与路径**：`GET /api/v1/ops/supervision/orders/{order_no}/logistics`
- **说明**：运营只读物流轨迹（PRD 第 3 章权限矩阵 REQ-032「平台运营 ✅ 只读」）。
- **关联需求**：REQ-032（AC1、AC3）、REQ-042（规则 3）
- **关联页面**：PG-243 物流区块
- **权限**：运营
- **响应字段**：**`LogisticsTrace`**（fulfillment.md 4.2：快递公司、运单号、发货时间、`trace_state`、`traces` 按时间倒序、`latest_node`）
- **副作用**：无
- **错误码**：18404；订单未发货 18409（同 fulfillment.md API-255）；20501（物流信息暂时无法获取，区块内显示，REQ-032-AC3）

### API-361 售后监管列表
- **方法与路径**：`GET /api/v1/ops/supervision/aftersales`
- **说明**：全平台售后单只读列表，按申请时间倒序；「查看」进入 PG-243 售后记录区块（`#anchor=aftersale`），退款异常另有「去处理」→ PG-233。
- **关联需求**：REQ-042（规则 3）、REQ-035（只读）
- **关联页面**：PG-242（售后单页签）
- **权限**：运营
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `shop_id` | query | integer | 否 | — | — |
  | `status` | query | string | 否 | database.md 5.12 售后 9 个状态 | — |
  | `from`、`to` | query | string（`YYYY-MM-DD`） | 否 | from ≤ to | 申请日期 |
  | `keyword` | query | string | 否 | 1–20 位字母或数字 | 售后单号或订单号包含匹配（PG-242） |
  | `page`、`page_size` | query | integer | 否 | 默认 20 | — |

- **响应字段**：分页结构；`items[]` 为 **`AftersaleSummary`**（aftersale.md 4.1）另加 `is_refund_exception`（boolean，状态为 `REFUND_FAILED`，显示「去处理」）
- **副作用**：无
- **错误码**：40001

---

## 5. 共享结构
本组没有新定义的跨组结构。操作记录结构引用 api.md 1.15 / system.md 4.3；订单、售后、支付、物流、退回、结算结构引用 A2 分册（trade.md 4.2 / 4.4、aftersale.md 4.1 / 4.2、fulfillment.md 4.1 / 4.2、payment.md 4.1 / 4.2、settlement.md 4.1）。监管结果在三端的统一写法以 ux-spec 5.7.4 为准；商家站内消息文案见 message.md 5.6。

## 6. 交接与依赖
| 对象 | 内容 |
|---|---|
| A1 · product.md | product 模块提供「违规下架 / 解除违规」的 service（条件更新与目标状态计算按 4.2.2）；商家端商品接口返回 `violation_reason`、`violation_at`，违规下架期间商家上架、提交档案被拒（REQ-011、REQ-042-AC1） |
| A1 · shop.md | shop 模块提供「冻结 / 解冻」的 service；冻结期间商家后台受限范围按 ux-spec 6.10（api.md 1.2「冻结受限」标注） |
| A1 · catalog.md | 买家端按商品 / 店铺状态展示「该商品已下架」「店铺暂停营业」 |
| A2 · trade.md | 系统取消的内部调用（原因 `SYSTEM_PRODUCT_VIOLATION`、`SYSTEM_SHOP_FROZEN`；取消前向通道确认；孤品释放用「已锁定 → 在售」条件更新，商品已违规下架时影响 0 行）；`OrderSummary` / `OrderDetail`（`OPS` 视图） |
| A2 · fulfillment.md / aftersale.md / payment.md / settlement.md | `LogisticsTrace`、`AftersaleSummary` / `AftersaleDetail`（运营视图）、`ReturnBackBrief`、`SettlementBrief`；冻结店铺暂停结算（REQ-042 规则 2f） |
| 总体设计（database.md 5.14 / 5.19，已登记） | 事件 `product.violation_lifted`、`shop.unfrozen` 与站内消息编码 `PRODUCT_VIOLATION_LIFTED`、`SHOP_UNFROZEN`（PM-D05；CHG-003 已批准，PRD V1.3） |
| A1 · shop.md（CHG-003） | API-353 在状态事务内调用 shop 模块的店铺状态查询（按店铺 ID 读 `shop.status`，不加锁），用于载荷 `shop_frozen`；API-351 `shop_status` 同源 |
| message.md | `product.violation_off`、`product.violation_lifted`、`shop.frozen`、`shop.unfrozen` 的载荷与文案（message.md 5.5、5.6） |

## 7. 验收标准 → 承载（PM-D01）
| AC | 承载 | 判定要点 |
|---|---|---|
| REQ-042-AC1 | API-352；catalog 商品详情按 `VIOLATION_OFF` 显示「该商品已下架」；product.md 商家端返回原因、上架不可用 | 买家端「该商品已下架」；商家后台「违规下架」+ 原因，「上架」不可用 |
| REQ-042-AC2 | API-356 + 1.2 连带取消（`SYSTEM_SHOP_FROZEN`）+ 补偿扫描；fulfillment 发货不受冻结限制；knowledge 刷新 | 待支付订单「已取消」；待发货可发货；商品显示已下架；P-14 后导购不引用 |
| REQ-042-AC3 | API-357；商品状态未被冻结改动（database.md 4.9 备注） | 5 件商品恢复可购买 |
| REQ-042-AC4 | API-358 / API-359（`OPS` 视图脱敏、无 `actions`，1.4） | 手机号脱敏，无修改入口 |
| REQ-042-AC5 | 冻结不改结算状态；settlement.md「店铺已冻结，暂停结算」；API-357 解冻后可执行 | 冻结期间记录仍可结算但不可勾选；解冻后可勾选执行 |
| REQ-042-AC6 | API-356 → knowledge 刷新；guide.md 1.2（发送时再校验上下文，`CONTEXT_REMOVED`） | 上下文解除并提示「该商品已下架」；来源无 G9 档案 |
| REQ-042-AC7 | API-356 连带取消 O14 → 合并支付单 P2 整体失效（trade / payment 取消路径）；之后到账 → 异常款项退回（payment.md） | O14 已取消、P2 失效、O13 可单独支付；P2 通知生成全额退回单 |
| REQ-042-AC8 | API-352（已售出孤品可违规下架，已支付订单继续）→ API-353（有未全额退款订单 → `SOLD`） | O1 仍已发货、可确认收货；解除后 G1 为「已售出」 |
| REQ-043-AC4 ～ AC7（CHG-003） | 生产侧：API-352 / 353 / 356 / 357 在状态事务内发布 `product.violation_off` / `product.violation_lifted`（含 `to_status`、`shop_frozen`）/ `shop.frozen` / `shop.unfrozen`；条件更新保证重复提交不产生第二个事件（23413 / 23414 / 23410 / 23411）。消息生成、文案与跳转见 message.md 第 7 节 | 每次成功的监管操作恰好 1 个事件、1 条操作日志；并发两次「解除冻结」只有 1 个 `shop.unfrozen` |

## 8. 待确认问题
本版无新的待确认问题。V0.1 的 SQ-01 已由用户于 2026-11-26 决策采纳（architecture.md 3.5「监管连带取消补偿」），结论已写入 1.2。
