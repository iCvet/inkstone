# 接口分册 G02 · 买家端浏览与知识浏览（catalog）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.2 |
| 状态 | 已评审 |
| 负责角色 | 架构师（接口包 A1） |
| 依据 | PRD V1.4（CHG-004：REQ-025 规则 5、AC6；REQ-019 规则 5）；api.md V0.4（通用约定、G02 编号段 API-040～069、2.3 错误码段）、architecture.md V0.4（3.2 读模型例外、3.3 catalog 模块、3.6 可见性、3.7 商家在线、6.2 性能、第 12 节交接点 4）、database.md V0.4（4.9 / 4.11～4.22、5.3 商品、5.4 档案、5.5 条目、5.18 派生状态）、PRD V1.2（REQ-004、REQ-005、REQ-006、REQ-007、REQ-013 规则 3、REQ-014 规则 1 / 4 / 5、REQ-015、REQ-019 规则 4、REQ-042 规则 2）、交互说明 V1.1（buyer-trade.md PG-001～PG-005、buyer-service.md PG-044 / PG-045 与第 5 节交接口径、ux-spec 5.7「导购回答中的跳转」）、设计澄清（T-010 开发） |
| 更新日期 | 2026-12-16 |

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿：8 个接口（首页模块、类目商品列表、商品详情、搜索与筛选、店铺主页、店内商品、知识条目分类列表、知识条目详情）；跨组共享结构「商品实时状态」「SKU 实时状态」「可购买判定」「商品卡片」「来源跳转目标」；本组不新增错误码（复用 11404、12404、13404） | 架构师 | — |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：登记用户决策 Q-A1-1（「¥X 起」取有货 SKU 最低价，全部售罄取全部最低价） | 架构师 | — |
| V0.3 | 2026-11-28 | 处理技术评审 design-review-v0.4：TL-B04（字段与列名同名：商品 `is_photo_pledged`、`stone_other_name`、`length_mm` / `width_mm` / `height_mm`、`is_box_included`、`is_drain_pipe_included`、`description`、规格值 `value_name`；文化故事 `stone_origin`、`author_name`、`author_intro`、`craft_note`、`care_note`、`knowledge_entry_id`；店铺 `story`、`cs_hours`；条目 `knowledge_entry_id`、`knowledge_revision_id`、`published_at`、出处 `sort_no` / `publish_year` / `accessed_on`；SourceTarget `target.knowledge_entry_id`、`source_version_id`）；TL-B15（店铺对象用 ShopBrief、主键 `product_id` / `shop_id` / `knowledge_entry_id`、类型只用 JSON 类型名）；TL-B17（API-042 注释改为实际报错接口 API-196 / API-197）；TL-B20（依据版本） | 架构师 | design-review-v0.4 |
| V0.4 | 2026-11-28 | 框架定稿后的跟进（design-review-v0.4）：类型写法按 api.md V0.4 1.4 统一为 `object（结构名）` / `array（元素类型）`（TL-B15 跟进） | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-12-03 | CHG-004 联动（已批准，PRD V1.4；接口契约不变）：(1) 项 16（修正设计缺口）：3.1 购物车「已失效」增加「商品在售但条目 SKU 可售库存为 0」（按条目 SKU 判定，文字「已失效 · 已售罄」，归类见 trade.md 4.6）；(2) 项 8：3.3 写明导购推荐的条件过滤复用 API-043 筛选字段与「雕刻题材」匹配规则（不含石品花纹，guide.md 1.7） | 架构师 | CHG-004 |
| V1.2 | 2026-12-16 | 设计澄清（T-010 开发）（接口契约不变）：示例中的缩略图文件名由 `.webp` 改为 `.jpg`（用户 2026-12-16 确认，api/system.md V1.8 4.4） | 架构师 | 设计澄清（T-010 开发） |

---

## 1. 本组约定
- **全部接口游客可用**（`@GuestAllowed`），只读、无副作用、不发布事件。商家后台、运营后台不提供买家端浏览（PRD 第 3 章）。
- **始终读库**：商品列表、详情不走缓存，「已被拍下」「已售罄」等状态提交后立即可见（REQ-004-AC2，architecture.md 6.2）。列表与搜索属于读模型，允许在 catalog 的 mapper XML 中 JOIN `prd_*`、`shop`、`cul_*` 表（architecture.md 3.2 只读例外）。
- **列表展示范围**（REQ-004 规则 4，下文称「列表范围」）：店铺 `OPEN` 且商品为——在售（孤品 / 标准品，含全部 SKU 售罄的标准品）或已锁定的孤品。不展示已售出、已下架、违规下架、草稿、已删除的商品，以及已冻结店铺的全部商品。
- **上架时间** `listed_at`：商品最近一次由「草稿 / 已下架」转为「在售」的时刻（重新上架会刷新）；孤品因订单取消由已锁定回到在售不改变该时刻。「上架时间倒序」同值时按商品 ID 倒序。
- **展示价格**：孤品 = 唯一 SKU 价格；标准品 = 可售库存 > 0 的 SKU 中的最低价，全部售罄时取全部 SKU 的最低价；标准品 SKU 价格不全相同时 `is_price_from=true`（显示「¥X 起」，REQ-004 规则 3、REQ-009-AC4）。价格排序、价格区间筛选都按展示价格。
- **错误码**：本组不单独分段，复用所属模块的码：12404「商品不存在」（product）、11404「店铺不存在」（shop）、13404「内容不存在」（culture，买家端显示「条目不存在」）。分页与参数错误为 40001。

## 2. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 关联需求 | 页面 | 迭代 |
|---|---|---|---|---|---|---|---|
| API-040 | GET | `/api/v1/buyer/home` | 首页模块（孤品精选、新品上架） | 游客可用 | REQ-004 规则 1 | PG-001 | 1A |
| API-041 | GET | `/api/v1/buyer/categories/{category}/products` | 类目商品列表 | 游客可用 | REQ-004 规则 2～4 | PG-002 | 1A |
| API-042 | GET | `/api/v1/buyer/products/{product_id}` | 商品详情（含文化故事、按状态的展示字段） | 游客可用 | REQ-005、REQ-009 规则 5、REQ-010 规则 2、REQ-014 规则 4、REQ-042 规则 2a | PG-004、PG-004-L1 / L2 | 1A（规格 S2，店铺客服 S3） |
| API-043 | GET | `/api/v1/buyer/search` | 商品搜索与筛选 | 游客可用 | REQ-006 | PG-003 | S2 |
| API-044 | GET | `/api/v1/buyer/shops/{shop_id}` | 店铺主页信息 | 游客可用 | REQ-007、REQ-041-AC1、REQ-042 规则 2g | PG-005 | S3 |
| API-045 | GET | `/api/v1/buyer/shops/{shop_id}/products` | 店内商品列表 | 游客可用 | REQ-007 规则 1 | PG-005 | S3 |
| API-046 | GET | `/api/v1/buyer/knowledge-entries` | 知识条目分类列表 | 游客可用 | REQ-015 规则 1、2 | PG-044 | S4 |
| API-047 | GET | `/api/v1/buyer/knowledge-entries/{knowledge_entry_id}` | 知识条目详情（含相关在售商品） | 游客可用 | REQ-013 规则 3、REQ-014 规则 5 落点、REQ-015 规则 3、4 | PG-045 | 1A（相关商品 S4） |

API-048～API-069 预留。

---

## 3. 共享结构（跨组复用，A2 / A3 引用本节，不另行定义）

### 3.1 商品实时状态 `ProductLiveState`（A1 ↔ A2 交接点）
由 product 模块的 service 按「商品状态 + 店铺状态 + SKU 库存」**在请求时计算**，不落库（database.md 5.18）。G02 列表 / 详情、G07 购物车与确认订单、G05 导购商品卡片、G06 客服商品卡片一律使用本结构与下表判定。

| 字段 | 类型 | 说明 |
|---|---|---|
| `product_id` | integer | 商品 ID |
| `product_status` | string | 落库状态（database.md 5.3：`DRAFT`/`ON_SALE`/`LOCKED`/`SOLD`/`OFF_SHELF`/`VIOLATION_OFF`/`DELETED`）。**买家端接口不返回此字段**（避免暴露「违规下架」，ux-spec 5.7.1 A-Q3），商家端 / 内部使用 |
| `display_status` | string | 买家端展示状态，见下表 |
| `display_label` | string | 中文：「在售」「已被拍下」「已售出」「已售罄」「已下架」「商品不存在」 |
| `is_listed` | boolean | 是否属于列表范围（首页、类目、搜索、店铺商品） |
| `is_purchasable` | boolean | 是否**可购买**（3.3） |

`display_status` 判定（自上而下取第一条命中）：

| # | 条件 | `display_status` | `display_label` | 列表范围 | 可购买 | 详情页表现（REQ-005 规则 4） |
|---|---|---|---|---|---|---|
| 1 | 商品不存在、`DELETED`，或 `DRAFT`（从未对外展示） | `NOT_FOUND` | 商品不存在 | 否 | 否 | 返回 12404，「商品不存在」页 |
| 2 | 店铺 `FROZEN`，或商品 `OFF_SHELF` / `VIOLATION_OFF` | `OFF_SHELF` | 已下架 | 否 | 否 | 整页只显示「该商品已下架」 |
| 3 | 商品 `SOLD`（孤品） | `SOLD` | 已售出 | 否 | 否 | 显示「已售出」，不显示购买按钮，文化故事可看 |
| 4 | 商品 `LOCKED`（孤品） | `LOCKED` | 已被拍下 | 是 | 否 | 「已被拍下，等待付款；若对方未按时付款，将重新开放购买」，按钮置灰 |
| 5 | 商品 `ON_SALE`，标准品且全部 SKU 可售库存 = 0 | `SOLD_OUT` | 已售罄 | 是 | 否 | 「已售罄」，按钮置灰 |
| 6 | 商品 `ON_SALE`（孤品；或标准品至少一个 SKU 库存 > 0） | `ON_SALE` | 在售 | 是 | 是 | 购买按钮可用 |

- 购物车「已失效」（database.md 5.18）= `display_status ∈ {NOT_FOUND, OFF_SHELF, SOLD, SOLD_OUT}`，**或**商品为 `ON_SALE` 但购物车条目对应的 SKU 可售库存为 0（3.2 `is_sold_out`；按条目 SKU 判定，同商品其他 SKU 有货也是如此，REQ-025 规则 5、AC6，CHG-004；归类见 trade.md 4.6）；`LOCKED` 在购物车中显示「已被拍下」、不可勾选（REQ-010 异常与边界）。失效文字：`OFF_SHELF` →「已失效 · 商品已下架」（ux-spec 5.7.4），SKU 售罄为「已失效 · 已售罄」，其余用 `display_label`。
- 买家端只出现「已下架」，不区分商家下架、违规下架、店铺冻结（ux-spec 5.7.4）。

### 3.2 SKU 实时状态 `SkuLiveState`
| 字段 | 类型 | 说明 |
|---|---|---|
| `sku_id` | integer | SKU ID（孤品固定 1 个；下单、加购都以 `sku_id` 为准） |
| `spec_value_ids` | array（integer） | 该 SKU 的规格值 ID 组合（0～2 个；孤品与无规格标准品为 `[]`） |
| `spec_text` | string | 规格文字，维度按顺序以「 / 」连接，如「6 寸（200×133×25 毫米）/ 歙石」；无规格为 `""` |
| `price` | string | 当前价格（api.md 1.7） |
| `stock` | integer | 当前可售库存（孤品：在售 1，其余 0） |
| `is_sold_out` | boolean | `stock = 0` |
| `stock_hint` | string | 「仅剩 N 件」（1 ≤ 库存 ≤ 10）/「有货」（> 10）/「已售罄」（0）（REQ-009 规则 5） |
| `max_buy_qty` | integer | `min(stock, 99)`（REQ-009 规则 4；孤品固定 1） |
| `image` | object（FileRef） \| null | 规格图（取第一个带图的规格值的图；G15 FileRef 精简形式） |

### 3.3 可购买判定（REQ-019 规则 4，跨组统一口径）
商品「可购买」当且仅当 `display_status = ON_SALE`：商品在售；孤品未被锁定；标准品至少一个 SKU 有可售库存；店铺营业中。SKU 级「可购买」再要求该 SKU `stock > 0`。使用方：搜索「只看可购买」（REQ-006 规则 2）、知识条目「相关在售商品」（REQ-015 规则 3）、导购推荐（REQ-019，A3）、购物车可勾选（REQ-025，A2；按条目 SKU，见 3.1）。导购推荐的预算比较使用满足条件的 SKU 价格；推荐的条件过滤（类目、石种、题材、尺寸）复用 API-043 的筛选字段与「雕刻题材」匹配规则（只匹配当前生效且可见档案的 `carving_theme`，不含石品花纹），在 guide.md 1.7 细化（CHG-004）。

### 3.4 商品卡片 `ProductCard`
列表、搜索、店铺商品、相关在售商品使用；导购回答中的商品卡片（A3 `cards` 事件）与客服商品卡片（A3）复用本结构，价格与状态取展示时的实时数据（REQ-016 规则 10）。

| 字段 | 类型 | 说明 |
|---|---|---|
| `product_id` | integer | 商品 ID（前端据此进入 PG-004） |
| `name` | string | 商品名称（完整返回，前端最多显示 2 行） |
| `product_type` | string | `UNIQUE` / `STANDARD`（孤品显示「孤品」角标） |
| `category` | string | `INKSTONE` / `TEA_TRAY` / `ORNAMENT` |
| `main_image` | object | `{ "file_id", "url", "thumb_url", "thumb_small_url" }`（主图 = 排序第一的图片） |
| `price` | string | 展示价格（1 节） |
| `is_price_from` | boolean | 是否显示「起」 |
| `display_status` | string | 3.1；列表中只会出现 `ON_SALE` / `LOCKED` / `SOLD_OUT`；导购 / 客服卡片可能出现其他值 |
| `display_label` | string | 3.1 |
| `is_purchasable` | boolean | 3.3 |
| `shop` | object（ShopBrief） | api.md 1.4：`{ "shop_id", "shop_name" }` |
| `listed_at` | string | 上架时间 |

### 3.5 来源跳转目标 `SourceTarget`（A1 ↔ A3 交接点）
导购回答的来源（SSE `sources` 事件）与历史来源由 A3 组装，**跳转目标的结构与落点由本节定义**；来源的「已更新 / 已下线」状态由 A3 在 guide.md 定义（REQ-014 规则 5）。

| 字段 | 类型 | 说明 |
|---|---|---|
| `source_type` | string | `ARCHIVE`（商品文化档案）/ `ENTRY`（平台知识库），database.md 5.6 |
| `display_title` | string | 展示格式：`ARCHIVE` →「[商品文化档案] {商品名称}」；`ENTRY` →「[平台知识库] {分类} · {条目标题}」（ux-spec 6.8） |
| `target.kind` | string | `PRODUCT_CULTURE_STORY` / `KNOWLEDGE_ENTRY` |
| `target.product_id` | integer \| null | `ARCHIVE` 时为商品 ID → 落点 PG-004，前端定位锚点 `culture-story`，数据取 API-042 |
| `target.anchor` | string \| null | `ARCHIVE` 时固定 `"culture-story"` |
| `target.knowledge_entry_id` | integer \| null | `ENTRY` 时为条目 ID → 落点 PG-045，数据取 API-047 |
| `source_version_id` | integer | 被引用的版本（与 `gd_message_source.source_version_id` 同名）：`ARCHIVE` 为档案版本 ID（`cul_archive_version.id`），`ENTRY` 为条目修订 ID（`cul_knowledge_revision.id`），用于留痕与追溯（REQ-014 规则 6） |

- 落点页**只展示当前对买家可见的内容**：API-042 的 `culture_story` 只返回当前生效版本；API-047 只返回当前发布修订。打开来源前是否提示「该来源已更新或下线」「内容已更新」，由 A3 依据 `source_version_id` 判断后决定（REQ-014 规则 5、AC9）。
- 本节结构同样用于导购的其他跳转（商品卡片 → PG-004 用 `ProductCard.product_id`；订单 / 售后卡片的落点由 A2 结构给出）。

---

## 4. 接口详情

### API-040 首页模块（孤品精选、新品上架）
- **方法与路径**：`GET /api/v1/buyer/home`
- **说明**：首页的两个商品模块；类目入口、「砚文化」入口、导购入口为前端固定内容（类目名称取字典，G15 API-395）。
- **关联需求**：REQ-004（规则 1、3、4；AC3）；REQ-010-AC4；REQ-042-AC2（冻结店铺商品不出现）
- **关联页面**：PG-001
- **权限**：游客可用
- **请求参数**：无
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `unique_picks` | array（ProductCard） | 孤品精选：孤品、列表范围内（在售或已锁定）、店铺营业中，按上架时间倒序，最多 12 件 |
  | `new_arrivals` | array（ProductCard） | 新品上架：列表范围内的全部商品（含已锁定孤品、已售罄标准品），按上架时间倒序，最多 20 件 |

- **响应示例**：
  ```json
  {"code": 0, "message": "ok", "data": {"unique_picks": [{"product_id": 1001, "name": "端溪麻子坑 蝠寿双全随形砚", "product_type": "UNIQUE", "category": "INKSTONE", "main_image": {"file_id": 501, "url": "/files/pub/2026/11/g1a.jpg", "thumb_url": "/files/pub/2026/11/g1a_800.jpg", "thumb_small_url": "/files/pub/2026/11/g1a_400.jpg"}, "price": "6800.00", "is_price_from": false, "display_status": "ON_SALE", "display_label": "在售", "is_purchasable": true, "shop": {"shop_id": 1, "shop_name": "墨石斋"}, "listed_at": "2026-11-18T10:20:00+08:00"}], "new_arrivals": []}, "request_id": "…", "server_time": "2026-11-21T14:30:00+08:00"}
  ```
- **副作用**：无。
- **错误码**：无业务错误码（加载失败由前端按网络错误处理）

### API-041 类目商品列表
- **方法与路径**：`GET /api/v1/buyer/categories/{category}/products`
- **关联需求**：REQ-004（规则 2、3、4；AC1、AC2、AC3、AC4）；REQ-008-AC1（新上架孤品出现）；REQ-042-AC2
- **关联页面**：PG-002
- **权限**：游客可用
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `category` | path | string | 是 | 白名单 `INKSTONE` / `TEA_TRAY` / `ORNAMENT` | 类目 |
  | `sort` | query | string | 否 | `listed_desc`（默认）/ `price_asc` / `price_desc` | 价格排序按展示价格，同价按上架时间倒序 |
  | `page` | query | integer | 否 | ≥ 1，默认 1；超出范围返回最后一页 | 页码 |
  | `page_size` | query | integer | 否 | 1–50，默认 20 | 每页条数 |

- **响应字段**：分页结构（api.md 1.5），`items` 为 ProductCard[]，另加 `category`、`category_label`。
- **副作用**：无。
- **错误码**：40001

### API-042 商品详情
- **方法与路径**：`GET /api/v1/buyer/products/{product_id}`
- **说明**：详情页一次取全；按 3.1 的 `display_status` 裁剪返回内容：`OFF_SHELF` 时只返回 `product_id`、`name`、`category` 与状态（供导购上下文解除提示「该商品已下架」，buyer-service.md 第 5 节），不返回价格、图片、文化故事；`NOT_FOUND` 返回 12404。
- **关联需求**：REQ-005（规则 1～6；AC1～AC4、AC6～AC8）；REQ-009（规则 4、5；AC2、AC4）；REQ-010（规则 2；AC3、AC4）；REQ-014 规则 4（文化故事只取可见的生效版本；REQ-005-AC2、REQ-011-AC1 / AC3、REQ-012-AC1 / AC4）；REQ-007 规则 2；REQ-024 规则 5（店铺客服状态，S3）；REQ-042 规则 2a、AC1、AC3、AC8
- **关联页面**：PG-004、PG-004-L1（图片原图地址）、PG-004-L2（规格与 SKU）
- **权限**：游客可用
- **请求参数**：`product_id`（path，integer，必填）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `product_id` / `name` | integer / string | 商品 ID / 名称（完整，支持扩展区汉字；`name` 与 `prd_product.name` 同名） |
  | `product_type` | string | `UNIQUE` / `STANDARD` |
  | `category` / `category_label` | string | 类目 |
  | `live` | object（ProductLiveState） | 3.1（不含 `product_status`） |
  | `price` / `is_price_from` | string / boolean | 展示价格（未选规格时） |
  | `buy` | object | 购买按钮：`{ "is_visible": boolean, "can_buy": boolean, "disabled_reason": string\|null }`。`ON_SALE` 可用；`LOCKED` 置灰（「已被拍下」）；`SOLD_OUT` 置灰（「已售罄」）；`SOLD` / `OFF_SHELF` 不显示 |
  | `seven_day_return` | object | `{ "is_supported": boolean, "label": "不支持七天无理由退货" }`；**按商品类型固定**：孤品 `false`、标准品 `true`（REQ-005 规则 5、6，REQ-008 规则 7），不受描述内容影响 |
  | `is_unique_notice_required` | boolean | 是否显示孤品强提示「孤品 · 不支持七天无理由退货（商品存在质量问题时仍可申请售后）」：孤品且 `display_status ∈ {ON_SALE, LOCKED, SOLD}` 为 `true`（REQ-005-AC6、AC7） |
  | `is_photo_pledged` | boolean | 孤品发布时勾选的实物承诺（标签行「商家承诺：图片均为该件实物拍摄」） |
  | `media` | array（object） | 按排序：视频（0–1 个，在前）+ 图片；每项 `{ "media_type": "VIDEO"\|"IMAGE", "file": FileRef }`（G15 4.1，含原图 `url` 供 L1 放大到原图） |
  | `attributes` | object | 类目属性：`stone_type`（编码，5.3）、`stone_type_label`、`stone_other_name`（选「其他」时的名称）、`material_name`（案头摆件石材名称）、`length_mm` / `width_mm` / `height_mm`（单一尺寸）、`weight_g`、`shape`（形制）、`is_box_included`（砚台是否配砚盒）、`drainage_type`（石茶盘出水方式，5.3）、`is_drain_pipe_included`；字段与 `prd_product` 列同名；不适用的为 `null` |
  | `specs` | array（object） | 规格维度（S2；孤品与无规格标准品为 `[]`）：`[{ "spec_id", "name", "values": [{ "spec_value_id", "value_name", "is_all_sold_out": boolean }] }]`（规格图在 `skus[].image`，随 `prd_sku.image_file_id`）；`is_all_sold_out` 表示含该值的 SKU 全部售罄（前端「端石（已售罄）」不可选） |
  | `skus` | array（SkuLiveState） | 3.2；孤品 1 条 |
  | `description` | array（object） | 商品描述（结构化块，Q-09）：`[{ "type": "TEXT", "text": "…" }, { "type": "IMAGE", "image": FileRef }]`；不经审核、不属于知识库 |
  | `culture_story` | object \| null | 文化故事：仅当存在**生效版本**且商品为在售 / 已锁定 / 已售出且店铺营业中时返回（REQ-014 规则 1A、4），否则 `null`（前端显示「商家暂未提供文化档案」）。结构为 culture.md 4.1 `ArchiveContent` 的买家端子集：`archive_version_id`、`version_no`、`approved_at`、`stone_origin`、`pit`、`patterns`（`[{ "name", "knowledge_entry_id" }]`）、`pattern_note`、`shape`、`carving_theme`、`meaning`、`author_name`、`author_intro`、`creation_story`、`craft_note`、`care_note`、`images`（FileRef[]）。**不返回**「含需佐证内容」「参考依据」「真实性承诺」 |
  | `shop` | object（ShopBrief） | `shop_id`、`shop_name`、`logo_url`，另加 `cs_hours`（`shop.cs_hours`）、`is_cs_online`（S3）、`can_contact`（S3）。`is_cs_online` = 在线偏好 `ONLINE` 且存在工作台连接（cs.md 5.5 商家在线判定；由 shop 模块 `ShopCsPresenceService.isOnline(shopId)` 计算，读 `cs_online_pref` + common 在线登记，catalog 不依赖 cs，见 shop.md 1 节）；`can_contact` = 店铺营业中（冻结后商品页不出现联系入口，REQ-042 规则 2e） |
  | `listed_at` | string | 上架时间 |

- **响应示例**（孤品在售，节选）：
  ```json
  {"code": 0, "message": "ok", "data": {
    "product_id": 1001, "name": "端溪麻子坑 蝠寿双全随形砚", "product_type": "UNIQUE", "category": "INKSTONE", "category_label": "砚台",
    "live": {"product_id": 1001, "display_status": "ON_SALE", "display_label": "在售", "is_listed": true, "is_purchasable": true},
    "price": "6800.00", "is_price_from": false,
    "buy": {"is_visible": true, "can_buy": true, "disabled_reason": null},
    "seven_day_return": {"is_supported": false, "label": "不支持七天无理由退货"},
    "is_unique_notice_required": true, "is_photo_pledged": true,
    "media": [{"media_type": "IMAGE", "file": {"file_id": 501, "url": "/files/pub/2026/11/g1a.jpg", "thumb_url": "/files/pub/2026/11/g1a_800.jpg", "width": 2400, "height": 2400, "mime_type": "image/jpeg"}}],
    "attributes": {"stone_type": "DUAN", "stone_type_label": "端石", "stone_other_name": null, "material_name": null, "length_mm": 210, "width_mm": 150, "height_mm": 32, "weight_g": 1250, "shape": "随形", "is_box_included": true, "drainage_type": null, "is_drain_pipe_included": null},
    "specs": [], "skus": [{"sku_id": 2001, "spec_value_ids": [], "spec_text": "", "price": "6800.00", "stock": 1, "is_sold_out": false, "stock_hint": "仅剩 1 件", "max_buy_qty": 1, "image": null}],
    "description": [{"type": "TEXT", "text": "端溪麻子坑石，随形制砚……"}],
    "culture_story": {"archive_version_id": 3001, "version_no": 1, "approved_at": "2026-11-20T17:05:00+08:00", "stone_origin": "端石，产自广东肇庆", "pit": "麻子坑", "patterns": [{"name": "鱼脑冻", "knowledge_entry_id": 61}, {"name": "石眼", "knowledge_entry_id": 63}], "pattern_note": null, "shape": "随形", "carving_theme": "五福捧寿", "meaning": "砚额雕五只蝙蝠环绕寿桃，蝠与「福」谐音，寓意福寿双全", "author_name": "梁砚生", "author_intro": null, "creation_story": null, "craft_note": null, "care_note": null, "images": []},
    "shop": {"shop_id": 1, "shop_name": "墨石斋", "logo_url": "/files/pub/2026/11/msz.png", "cs_hours": "每日 9:00–21:00", "is_cs_online": false, "can_contact": true},
    "listed_at": "2026-11-18T10:20:00+08:00"}, "request_id": "…", "server_time": "2026-11-21T14:30:00+08:00"}
  ```
  `OFF_SHELF` 时：`{"product_id": 1012, "name": "…", "category": "INKSTONE", "category_label": "砚台", "live": {"display_status": "OFF_SHELF", "display_label": "已下架", "is_listed": false, "is_purchasable": false, …}}`，其余字段为 `null` / `[]`。
- **副作用**：无。
- **错误码**：12404（不存在、已删除、草稿、篡改标识）

> 「立即购买」时的状态复核由 G07 承担（A2，trade.md），本接口不另设校验接口：点击「立即购买」调用 API-196 创建确认订单会话时，已被他人拍下的孤品在商品项中以 `problem = LOCKED` 标出（API-196 本身不因此报错）；提交订单 API-197 时返回 18002「该孤品已被其他买家拍下」，前端提示并把详情页刷新为已锁定（TL-B17）。

### API-043 商品搜索与筛选（S2）
- **方法与路径**：`GET /api/v1/buyer/search`
- **关联需求**：REQ-006（规则 1～4；AC1～AC4）
- **关联页面**：PG-003
- **权限**：游客可用
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `q` | query | string | 是 | 去首尾空白后 1–30 字（码点）；为空 40001 `REQUIRED`「请输入关键词」 | 关键词，按普通文本处理（参数化查询 + `LIKE` 转义 `%` `_` `\`） |
  | `category` | query | string | 否 | `INKSTONE` / `TEA_TRAY` / `ORNAMENT` | 类目 |
  | `stone_type` | query | string | 否 | `DUAN` / `SHE` / `TAO` / `CHENGNI` / `WUJIN` / `OTHER` | 石种（案头摆件无石种，选石种时不会命中摆件） |
  | `product_type` | query | string | 否 | `UNIQUE` / `STANDARD` | 商品类型 |
  | `min_price` / `max_price` | query | string | 否 | 金额格式（api.md 1.7）；两者都填时 `min_price ≤ max_price`，否则 40001（`field=min_price`，`code=PRICE_RANGE`，「最低价不能高于最高价」，AC4） | 按展示价格筛选，含边界 |
  | `only_purchasable` | query | boolean | 否 | 默认 `false` | 只看可购买（3.3：排除已锁定与已售罄） |
  | `sort` | query | string | 否 | `relevance`（默认）/ `listed_desc` / `price_asc` / `price_desc` | 排序 |
  | `page` / `page_size` | query | integer | 否 | 同 API-041 | 分页 |

- **匹配与相关度**（REQ-006 规则 1）：在列表范围内，关键词出现在以下任一字段即命中——商品名称（权重 4）、生效档案的「雕刻题材」（权重 3；只匹配**当前生效且可见**的版本，AC1）、石种（石种中文名或「其他」名称 / 摆件石材名称，权重 2）、店铺名称（权重 1）。相关度 = 命中字段权重之和，同分按上架时间倒序。所有条件取交集。
- **响应字段**：分页结构，`items` 为 ProductCard[]；另加 `q`（原样回显，前端按文本渲染，不执行脚本）。无结果时 `total=0`、`items=[]`（前端显示「未找到相关商品」与「让 AI 导购帮你找」，AC3）。
- **副作用**：无（不记录搜索词）。
- **错误码**：40001

### API-044 店铺主页信息（S3）
- **方法与路径**：`GET /api/v1/buyer/shops/{shop_id}`
- **关联需求**：REQ-007（规则 1、3；AC2）；REQ-041-AC1；REQ-024 规则 5；REQ-042 规则 2e、2g
- **关联页面**：PG-005
- **权限**：游客可用
- **请求参数**：`shop_id`（path，integer）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `shop_id` / `shop_name` | integer / string | 店铺 ID / 名称（ShopBrief 字段，api.md 1.4） |
  | `logo_url` | string \| null | Logo |
  | `status` | string | `OPEN` / `FROZEN`；买家端 `FROZEN` 显示「店铺暂停营业」（REQ-042 规则 2g） |
  | `intro` | string \| null | 店铺简介（≤ 500 字）；`FROZEN` 时为 `null` |
  | `story` | string \| null | 匠人 / 工作室故事（≤ 2000 字，`shop.story`）；`FROZEN` 时为 `null` |
  | `cs_hours` | string \| null | 客服时间说明（`shop.cs_hours`） |
  | `is_cs_online` | boolean | 同 API-042 `shop.is_cs_online`；`FROZEN` 时 `false` |
  | `can_contact` | boolean | 营业中为 `true`；`FROZEN` 时 `false`（不显示「联系商家」） |
  | `product_count` | integer | 店内列表范围内的商品数；`FROZEN` 时 0 |

- **说明**：店铺简介与匠人故事**不属于知识库**（REQ-007 规则 3、REQ-014 规则 2），本接口只用于页面展示，导购不读取。
- **副作用**：无。
- **错误码**：11404（店铺不存在、篡改标识）

### API-045 店内商品列表（S3）
- **方法与路径**：`GET /api/v1/buyer/shops/{shop_id}/products`
- **关联需求**：REQ-007（规则 1；AC1）
- **关联页面**：PG-005
- **权限**：游客可用
- **请求参数**：`shop_id`（path）；`sort`、`page`、`page_size`（同 API-041）
- **响应字段**：分页结构，`items` 为 ProductCard[]；店铺已冻结时 `total=0`、`items=[]`。
- **副作用**：无。
- **错误码**：40001、11404

### API-046 知识条目分类列表（S4）
- **方法与路径**：`GET /api/v1/buyer/knowledge-entries`
- **关联需求**：REQ-015（规则 1、2；AC1、AC3、AC4、AC6）
- **关联页面**：PG-044
- **权限**：游客可用
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `category` | query | string | 否 | 9 个分类编码之一（database.md 5.5），默认 `ORIGIN`（名砚与产地） | 分类 |
  | `page` / `page_size` | query | integer | 否 | 默认 20，上限 50；超出范围返回最后一页 | 分页 |

- **响应字段**：分页结构，另加 `category`、`category_label`；`items[]`：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `knowledge_entry_id` | integer | 条目 ID |
  | `title` | string | 当前发布内容的标题 |
  | `excerpt` | string | 当前发布正文前 60 字（码点），超出部分以「…」结尾 |
  | `published_at` | string | 当前发布修订的发布时刻（`cul_knowledge_revision.published_at`）；前端显示为「更新于 YYYY-MM-DD」（ops.md 0.4.4） |

  只列 `status = PUBLISHED` 的条目、只取当前发布修订；草稿、未发布的修订稿、已下线条目不出现（AC1）。按 `published_at` 倒序，同时刻按条目 ID 倒序。数据直接读库，条目发布 / 下线 / 修订稿发布后立即反映（满足 P-14，AC6）。
- **副作用**：无。
- **错误码**：40001

### API-047 知识条目详情（含相关在售商品）
- **方法与路径**：`GET /api/v1/buyer/knowledge-entries/{knowledge_entry_id}`
- **关联需求**：REQ-013（规则 3；AC1、AC3、AC4）；REQ-014 规则 5（来源落点）；REQ-015（规则 3、4；AC2、AC3、AC5）；REQ-018（来源可打开）
- **关联页面**：PG-045
- **权限**：游客可用
- **请求参数**：`knowledge_entry_id`（path，integer）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `knowledge_entry_id` | integer | 条目 ID |
  | `status` | string | `PUBLISHED` / `OFFLINE`（`OFFLINE` 时前端整页显示「该条目已下线」，其余内容字段均为 `null` / `[]`，REQ-013-AC4） |
  | `knowledge_revision_id` | integer \| null | 当前发布修订 ID（与导购来源的 `source_version_id` 比较用） |
  | `category` / `category_label` | string | 分类 |
  | `title` | string \| null | 标题 |
  | `aliases` | array（string） | 别名 / 关键词（PG-045「别名：…」有才显示） |
  | `body` | string \| null | 正文（纯文本，按换行分段） |
  | `images` | array（FileRef） | 配图 0–9 张 |
  | `sources` | array（object） | 出处 1–10 条：`[{ "sort_no", "source_type", "source_type_label", "title", "author", "publisher", "publish_year", "url", "accessed_on" }]`（与 `cul_knowledge_source` 列同名）（空字段为 `null`，前端按「[类型] 题名，作者：…，出版方，年份 年，网址（访问日期）」省略空字段） |
  | `published_at` | string \| null | 当前发布修订的发布时刻；前端显示为「更新日期 YYYY-MM-DD」 |
  | `related_products` | array（ProductCard） | **S4**：生效且可见的档案中「石品花纹」名称或「雕刻题材」与本条目标题或任一别名**完全相同**、且**可购买**（3.3）的商品，按上架时间倒序最多 6 件；没有则 `[]`（前端不显示模块）；S4 前恒为 `[]` |

  草稿（从未发布）、已删除、标识不存在 → 13404。**修订稿发布前返回的仍是原发布内容**（REQ-013-AC3）。
- **响应示例**（节选）：
  ```json
  {"code": 0, "message": "ok", "data": {"knowledge_entry_id": 61, "status": "PUBLISHED", "knowledge_revision_id": 812, "category": "STONE_PATTERN", "category_label": "石品花纹", "title": "鱼脑冻", "aliases": ["鱼脑"], "body": "鱼脑冻是端石中……", "images": [], "sources": [{"sort_no": 1, "source_type": "BOOK", "source_type_label": "书籍", "title": "《端砚大观》", "author": "刘演良", "publisher": "某出版社", "publish_year": 2005, "url": null, "accessed_on": null}], "published_at": "2026-11-18T10:00:00+08:00", "related_products": []}, "request_id": "…", "server_time": "…"}
  ```
- **副作用**：无。
- **错误码**：13404

---

## 5. 覆盖检查
| 需求 / 验收标准 | 承载接口 |
|---|---|
| REQ-004-AC1～AC4；REQ-004 规则 1 | API-040、API-041 |
| REQ-005-AC1～AC4、AC6～AC8 | API-042（`media` 原图、`culture_story`、`buy`、`seven_day_return`、`is_unique_notice_required`、`live`）；AC5 为前端响应式 |
| REQ-006-AC1～AC4 | API-043 |
| REQ-007-AC1、AC2；REQ-041-AC1 | API-044、API-045 |
| REQ-009-AC2、AC4（买家端） | API-042（`skus[].stock_hint`、`price` / `is_price_from`） |
| REQ-010-AC2～AC4（买家端展示） | API-041、API-042（`display_status`） |
| REQ-013 规则 3、AC1、AC3、AC4 | API-047 |
| REQ-014 规则 4（文化故事 = A 部分纳入规则） | API-042 `culture_story` |
| REQ-014 规则 5（来源落点） | 3.5 SourceTarget + API-042 / API-047；状态判断由 A3 |
| REQ-015-AC1～AC6 | API-046、API-047；AC5（问问导购上下文）为前端调用 G05 |
| REQ-042-AC1、AC2、AC3、AC6、AC8（买家端浏览部分） | 3.1 判定第 2 条；API-042、API-044 |

> **2026-11-26 用户决策**（architecture.md 13.5）：Q-A1-1 按推荐——多规格「¥X 起」取有货 SKU 的最低价，全部售罄时取全部 SKU 最低价。
