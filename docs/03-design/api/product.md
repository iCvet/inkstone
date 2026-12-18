# 接口分册 G03 · 商家商品管理（product）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.2 |
| 状态 | 已评审 |
| 负责角色 | 架构师（接口包 A1） |
| 依据 | api.md V0.4（通用约定、G03 编号段 API-070～099、12xxx 段）、architecture.md V0.4（3.2 模块依赖与监听端口、3.3 product 模块、3.8 并发与一致性）、database.md V0.4（4.11～4.15 prd_*、prd_* 表清单、5.3 商品枚举、5.15 文件用途、5.18 派生状态）、PRD V1.3（REQ-008、REQ-009、REQ-010 规则 2 / 4 / 5、REQ-042 规则 1 / 2a、REQ-043 规则 1 商品类监管消息定位与 AC4 / AC7（CHG-003）、4.2.2 商品状态图）、交互说明 V1.1（merchant.md 0.2、PG-110、PG-111、PG-112；ux-spec 5.7.4、6.10、6.14）；设计澄清（T-014 开发）：database.md V1.12（4.15、5.17）、coding-standards.md V1.14、architecture.md V1.23 13.27、api.md V1.15 1.9；代码评审 CR-T-014 第 1 轮问题 3、6 |
| 更新日期 | 2026-12-18 |

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿：本组错误码（12xxx）；8 个接口（商品列表与状态计数、详情、新建草稿、保存编辑、仅改描述、上架、下架、删除）；商品编辑请求体与上架必填清单 | 架构师 | — |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：响应字段 `has_ordered` 改名为 `is_ever_ordered`，与 `prd_product.is_ever_ordered` 同名（api.md 交接规则「与列名同义时同名」） | 架构师 | — |
| V0.3 | 2026-11-28 | 处理技术评审 design-review-v0.4：TL-B04（字段与列名同名：`is_photo_pledged`、`stone_other_name`、`length_mm` / `width_mm` / `height_mm`（不再嵌套 `size`）、`is_box_included`、`is_drain_pipe_included`、`description`、`violation_reason` / `violation_at`、规格值 `value_name`；规格图随 `prd_sku.image_file_id` 移到 SKU）；TL-B15（路径与响应主键 `product_id`，类型只用 JSON 类型名）；TL-B19（12012 按后三位口径改为 HTTP 422，不改号）；全局加锁顺序（商品 / SKU 排最后）；TL-B20（依据版本） | 架构师 | design-review-v0.4 |
| V0.4 | 2026-11-28 | 框架定稿后的跟进（design-review-v0.4）：类型写法按 api.md V0.4 1.4 统一为 `object（结构名）` / `array（元素类型）`（TL-B15 跟进） | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-11-28 | CHG-003 联动（已批准）D5：API-070 增加可选查询参数 `product_id`（本店范围精确匹配，查不到返回空列表、不报错，不影响 `status_counts`），供站内消息 `PRODUCT` 目标定位（message.md 5.3）；关联需求与覆盖检查补 REQ-043 规则 1、AC4、AC7 | 架构师 | CHG-003 |
| V1.2 | 2026-12-18 | 设计澄清（T-014 开发）（**接口数量、路径、请求字段不变，不新增错误码**（API-072 / 073 只补用已有的 40401）；响应只在 `actions.disabled_reasons` 增加冻结时的 `edit` 键）：(1) 1 节写明申请人判定（商家账号没有店铺）、已下架 / 违规下架保存时必备字段不能清空（12001）、操作日志动作；**同日按代码评审 CR-T-014 第 1 轮补充裁定（不再升号）**：店铺身份与冻结改由商家端店铺拦截器（`@RequiresShop`）在请求体解析之前判定，取代初稿「框架层参数错误先于冻结判定」的登记（问题 3）；1A 标准品写入由初稿的 40001 改为 40401「功能未开放」，API-072 / 073 错误码补 40401（问题 6）；(2) 4.1 登记开发拟定的 4 条格式文案与尺寸缺失合并为 1 条问题，孤品草稿未填价格时没有 SKU；(3) 4.2 写明 `actions` 计算口径（`can_edit` 含「编辑描述」入口、已锁定下架原因按 REQ-008-AC3、店铺冻结时的原因优先级与 `edit` 键）；(4) API-071 `top_notice` 补已售出、已下架，违规下架改为固定文字（原因由前端按 5.7.4 组装）；(5) API-072～077 副作用补操作日志与孤品 SKU 的建删 | 架构师 | 设计澄清（T-014 开发） |

---

## 1. 本组约定
- **权限**：全部接口为商家（本店）。入驻申请人调用返回 40302；他店商品与已删除商品返回 12404（NFR-007）。**申请人的判定**（V1.2）：商家账号（`acc_merchant`）没有对应的 `shop` 行即为申请人（database.md 4.2「身份由是否存在 `shop` 行判定」，与 api/account.md API-021 `role` 同一口径；该身份 S3 起才会出现，T-095）。
- **冻结受限**：店铺 `FROZEN` 时，本组**全部写接口**（新建、保存、改描述、上架、下架、删除）返回 40303「店铺已冻结，暂不能使用该功能」；列表与详情照常可查（merchant.md 0.2，C-Q7）。
- **店铺身份与冻结的判定位置**（V1.2，CR-T-014 问题 3）：本组全部接口由商家端店铺拦截器判定（api.md 1.9 第 1 步，coding-standards.md 6-15）：控制器标注 `@RequiresShop`（读接口）/ `@RequiresShop(writable = true)`（写接口，冻结受限），拦截器在认证之后、**请求体与参数解析之前**执行——没有店铺 → 40302，写接口且店铺 `FROZEN` → 40303，因此申请人或冻结店铺提交格式错误的请求同样先得到 40302 / 40303。拦截器把 `ShopAccess`（店铺 ID、是否冻结）放入请求，控制器以参数接收后传给 service；service **不再查询当前商家的店铺**，事务内第一次读即为商品行加锁读。店铺冻结与写请求并发时以拦截器读到的状态为准（店铺不在全局加锁顺序中，「先完成者为准」）。
- **状态与可用操作**（REQ-008 规则 4，4.2.2）：

  | 状态 | 编辑（API-073） | 仅改描述（API-074） | 上架（API-075） | 下架（API-076） | 删除（API-077） |
  |---|---|---|---|---|---|
  | `DRAFT` 草稿 | 全部字段（只校验格式） | 可以 | 可以（校验全部必填） | — | 可以 |
  | `ON_SALE` 在售 | 全部字段（校验全部必填，改价立即生效） | 可以 | — | 可以 | 12005 |
  | `LOCKED` 已锁定（孤品） | 12002 | 可以 | — | 12003 | 12002 |
  | `SOLD` 已售出（孤品） | 12004 | 可以 | 12004 | 12004 | 12004 |
  | `OFF_SHELF` 已下架 | 全部字段（只校验格式） | 可以 | 可以 | — | 从未产生过订单才可以，否则 12006 |
  | `VIOLATION_OFF` 违规下架 | 全部字段（只校验格式） | 可以 | 12007 | — | 12008 |
  | `DELETED` 已删除 | 12404 | 12404 | 12404 | 12404 | 12404 |

  标准品不使用 `LOCKED` / `SOLD`。「—」表示该状态下没有此动作，调用返回 12409「商品状态已变化」。
- **已下架 / 违规下架保存时的必备字段**（V1.2，设计澄清（T-014 开发））：这两个状态「只校验格式」，但已存库的商品不能被改成数据库约束不允许的样子——**类目、商品名称、长 / 宽 / 高，以及孤品的实物承诺（`is_photo_pledged = true`）与价格**不能清空或取消，否则返回 12001，`problems` 按 4.1「上架必填」列的文案逐项列出（只列这几项）。理由：`ck_prd_product_complete` / `ck_prd_product_pledge`（database.md 4.11）要求非草稿商品具备这些字段；孤品价格存于唯一 SKU（`prd_sku.price` 非空），该 SKU 可能被历史订单引用，不能删除。实物图张数、石种、石材名称等其他上架必填项保存时不检查，重新上架（API-075）时全部检查。
- **操作日志**（V1.2，database.md 5.17）：在业务事务内写 `sys_operation_log`（`target_type = PRODUCT`，操作人为商家，展示名为店铺名）：新建 `PRODUCT_CREATE`、上架 `PRODUCT_LIST`、下架 `PRODUCT_DELIST`、删除 `PRODUCT_DELETE`（前后值为状态），非草稿商品改价 `PRODUCT_PRICE_UPDATE`（前后值为价格）。其他字段的编辑、仅改描述、草稿改价不写日志。失败的请求不写。
- **标准品分期**（V1.2，CR-T-014 问题 6）：1A 只实现孤品写入，标准品写入属于「功能未开放」，按 api.md 2.1 返回 **40401**（HTTP 404，通用文案「请求的内容不存在」，无 `data`、无字段错误）：API-072 在店铺判定之后、service 内格式检查之前判断 `product_type = STANDARD`；API-073 在归属判定（他店 12404）之后、加锁之前判断该商品为标准品（类型创建后不可改，无需锁内复核）。API-070 / 071 对已有标准品只读返回；上架、下架、删除按状态表照常处理。前端 1A 没有标准品入口（PG-112 属 S2），不会触发。S2 T-063 去掉该限制及 40401。
- **并发**（「先完成者为准」，REQ-008 异常与边界；全局加锁顺序：令牌 → 买家 → 订单 → 支付单 → 售后单 → 结算记录 → 商品 / SKU（ID 升序），本组只锁商品行，处于末位）：所有写接口在事务内先 `SELECT prd_product … FOR UPDATE` 再判定状态；买家提交订单对孤品的条件更新（`WHERE status='ON_SALE'`）与之串行化。下架时若买家先锁定，返回 12003「商品已被拍下，无法下架」；买家后提交则下单失败「商品已下架」（G07）。
- **库存的乐观校验**：标准品 SKU 的可售库存会被下单并发扣减。保存时只有「新值 ≠ 页面加载时的值」才写库存，并以条件更新 `WHERE id=? AND stock=original_stock` 执行；影响 0 行返回 12012，`data` 带当前库存，前端刷新后由商家重新确认。商家没有改动的库存不会被页面旧值覆盖。
- **订单引用检查**：「被待支付 / 待发货 / 已发货订单引用的 SKU 或规格值不能删除」（REQ-009 规则 6）与「从未产生过订单才可删除」（REQ-008 规则 4）需要订单数据，而 trade 在 product 之上。约定：`prd_product` 的「是否产生过订单」由 trade 提交订单时经 product service 置位；SKU 是否被未完成订单引用由 product 定义端口 `SkuOrderReferencePort`、trade 实现（依赖倒置，见本包返回的框架变更建议）。
- **文化档案状态**：商品列表中的「文化档案」列由前端以本页商品 ID 调用 G04 API-100（档案摘要）获取（culture 在 product 之上，product 不读档案）。
- **与 G14 的内部协作**（message.md「请 A1 配合」）：product 实现 `NoticeTargetChecker`——站内消息跳转目标为 `PRODUCT` / `ARCHIVE` 时，商品已删除（或不存在）即判定目标不存在（买家跳 PG-055、商家页内提示「内容已不存在」）。
- **副作用与事件**：本组接口不发布 database.md 5.19 中的事件（无对应站内消息）。上架、下架、删除提交后调用 `ProductLifecycleListener`（culture、knowledge 实现，architecture.md 3.2）：删除时档案版本按 4.2.7 转「已作废 / 已失效」，上下架 / 删除刷新知识库可见快照（REQ-014 规则 3，P-14）。

## 2. 本组错误码（12xxx）
| 错误码 | HTTP | 文案 | `data` 携带 | 使用接口 | 关联 |
|---|---|---|---|---|---|
| 12001 | 422 | 商品信息不完整，请按提示修改 | `{"problems": [{"field": "image_file_ids", "code": "MIN_COUNT", "message": "孤品需上传至少 3 张实物图"}, {"field": "is_photo_pledged", "code": "REQUIRED", "message": "请勾选「图片均为该件商品实物拍摄」承诺"}]}` | API-073（在售时保存；已下架 / 违规下架清空必备字段，1 节）、API-075 | REQ-008 异常「列出所有缺失的字段名」、AC2；ux-spec 6.14 错误汇总 |
| 12002 | 422 | 商品已被拍下，无法修改 | — | API-073、API-077 | REQ-008-AC3 |
| 12003 | 422 | 商品已被拍下，无法下架 | — | API-076 | REQ-008 异常（下架与下单并发） |
| 12004 | 422 | 已售出，只能修改商品描述 | — | API-073、API-075、API-076、API-077 | REQ-008 规则 4 |
| 12005 | 422 | 在售商品不能删除，需先下架 | — | API-077 | REQ-008 规则 4 |
| 12006 | 422 | 已产生订单的商品不能删除 | — | API-077 | REQ-008-AC5 |
| 12007 | 422 | 违规下架的商品需平台解除后才能上架 | — | API-075 | REQ-042-AC1、ux-spec 5.7.4 |
| 12008 | 422 | 违规下架的商品不能删除 | — | API-077 | REQ-008 规则 4 |
| 12009 | 422 | 规格组合最多 50 个 | `{"max": 50, "count": 54}` | API-072、API-073 | REQ-009 异常 |
| 12010 | 422 | 规格值重复 | `{"field": "specs[1].values[2].value"}` | API-072、API-073 | REQ-009 异常（维度名重复同样用此码，PM-M02） |
| 12011 | 422 | 该规格存在未完成订单，不能删除，可将库存设为 0 | `{"spec_values": ["歙石"], "sku_ids": [2105]}` | API-073 | REQ-009 规则 6、AC5 |
| 12012 | 422 | 库存已变化，请刷新后重试 | `{"sku_id": 2101, "current_stock": 37}` | API-073 | 库存乐观校验（1 节） |
| 12404 | 404 | 商品不存在 | — | API-071、API-073～API-077 | REQ-008 异常「编辑他店商品」 |
| 12409 | 409 | 商品状态已变化，请刷新后重试 | `{"current_status": "ON_SALE"}` | API-073～API-077 | 重复点击「上架」等（REQ-008 异常「只处理一次」） |

- 字段格式（名称长度、价格格式与范围、尺寸、重量、库存整数、图片张数上限、描述字数等）一律 40001 + `errors[]`；文件不属于本人或用途不符 26007（G15）。
- 12013～12399、12410～12499、12500～12599 预留（G02 / G07 也使用 12404 表示商品不存在）。

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 关联需求 | 页面 | 迭代 |
|---|---|---|---|---|---|---|---|
| API-070 | GET | `/api/v1/merchant/products` | 商品列表与状态计数 | 商家（本店） | REQ-008 规则 4、6；REQ-009；REQ-042 规则 1；REQ-043 规则 1（消息定位，CHG-003） | PG-110 | 1A（类型筛选 S2，违规下架 S4） |
| API-071 | GET | `/api/v1/merchant/products/{product_id}` | 商品详情（编辑回填） | 商家（本店） | REQ-008、REQ-009、REQ-010 规则 2 | PG-111、PG-112 | 1A（标准品 S2） |
| API-072 | POST | `/api/v1/merchant/products` | 新建商品（保存为草稿） | 商家，冻结受限 | REQ-008、REQ-009 | PG-111、PG-112 | 1A（标准品 S2） |
| API-073 | PUT | `/api/v1/merchant/products/{product_id}` | 保存编辑（整体更新） | 商家（本店），冻结受限 | REQ-008 规则 4、5；REQ-009 规则 2、6 | PG-111、PG-112 | 1A（标准品 S2） |
| API-074 | PUT | `/api/v1/merchant/products/{product_id}/description` | 仅修改商品描述 | 商家（本店），冻结受限 | REQ-008 规则 4 | PG-111（已锁定 / 已售出） | 1A |
| API-075 | POST | `/api/v1/merchant/products/{product_id}/list` | 上架 | 商家（本店），冻结受限 | REQ-008 规则 2、4；REQ-009；REQ-042 规则 1 | PG-110、PG-111、PG-112 | 1A |
| API-076 | POST | `/api/v1/merchant/products/{product_id}/delist` | 下架 | 商家（本店），冻结受限 | REQ-008 规则 4、REQ-010 规则 2 | PG-110 | 1A |
| API-077 | DELETE | `/api/v1/merchant/products/{product_id}` | 删除商品 | 商家（本店），冻结受限 | REQ-008 规则 4、REQ-011 规则 7 | PG-110 | 1A |

API-078～API-099 预留。

## 4. 共享结构

### 4.1 商品编辑对象 `ProductForm`（API-072 / API-073 请求体，API-071 响应中的同名字段）
| 参数 | 类型 | 适用 | 校验规则（格式，保存时） | 上架必填（API-075 / 在售保存） | 说明 |
|---|---|---|---|---|---|
| `product_type` | string | 仅 API-072 | `UNIQUE` / `STANDARD`；创建后不可改 | — | 孤品 / 标准品 |
| `category` | string | 全部 | `INKSTONE` / `TEA_TRAY` / `ORNAMENT` | 「请选择类目」 | 切换类目时，原类目专有属性被服务端清空 |
| `name` | string | 全部 | 2–60 字（码点） | 「请填写商品名称」 | 商品名称，支持扩展区汉字 |
| `image_file_ids` | array（integer） | 全部 | ≤ 15 张（「实物图最多 15 张」，40001 `LENGTH`）；用途 `PRODUCT_IMAGE`；不重复（「实物图不能重复」，40001 `INVALID`） | 孤品 ≥ 3（「孤品需上传至少 3 张实物图」）；标准品 ≥ 1（「请上传至少 1 张商品图」） | 顺序即展示顺序，第 1 张为主图 |
| `video_file_id` | integer \| null | 全部 | 用途 `PRODUCT_VIDEO` | — | 0–1 个 |
| `attributes.stone_type` | string \| null | 砚台、石茶盘 | 砚台 `DUAN`/`SHE`/`TAO`/`CHENGNI`/`OTHER`；石茶盘 `WUJIN`/`DUAN`/`SHE`/`OTHER`（database.md 5.3）；编码合法但不属于所选类目时 40001 `INVALID_ENUM`「该类目不能选择此石种」 | 必填「请选择石种」 | 石种 |
| `attributes.stone_other_name` | string \| null | 同上 | ≤ 10 字 | 选 `OTHER` 时必填「请填写石种名称」 | 其他石种名称 |
| `attributes.material_name` | string \| null | 案头摆件 | ≤ 20 字 | 必填「请填写石材名称」 | 石材名称 |
| `attributes.length_mm` / `width_mm` / `height_mm` | integer | 全部 | 各为 1–2000 整数（「尺寸需为 1–2000 的整数（毫米）」） | 必填「请填写尺寸」：长、宽、高任一缺失时**只列 1 条**问题，`field` 为第一个缺失的维度（按长、宽、高顺序，如 `attributes.width_mm`），与 PG-111 把尺寸作为一个表单项一致 | 单一尺寸（标准品按最大规格填写，C-Q1） |
| `attributes.weight_g` | integer \| null | 全部 | 1–999999 正整数（「重量需为正整数（克）」） | — | 重量（克） |
| `attributes.shape` | string \| null | 砚台 | ≤ 20 字 | — | 形制 |
| `attributes.is_box_included` | boolean \| null | 砚台 | — | — | 是否配砚盒 |
| `attributes.drainage_type` | string \| null | 石茶盘 | `STORAGE` / `DRAIN` / `NONE` | — | 出水方式 |
| `attributes.is_drain_pipe_included` | boolean \| null | 石茶盘 | — | — | 是否配排水管 |
| `description` | array（object） | 全部 | `[{ "type": "TEXT", "text" }, { "type": "IMAGE", "file_id" }]`；TEXT 块合计 ≤ 5000 字（按码点，「商品描述文字最多 5000 字」，40001 `LENGTH`）；IMAGE 块 ≤ 20 个、用途 `DESCRIPTION_IMAGE`（「商品描述配图最多 20 张」）；不接受 HTML | — | 商品描述（Q-09）；不经审核、不属于知识库 |
| `is_photo_pledged` | boolean | 孤品 | — | 必须为 `true`（「请勾选「图片均为该件商品实物拍摄」承诺」） | 实物承诺（REQ-008 规则 2） |
| `price` | string \| null | 孤品 | 0.01–999999.99，最多 2 位小数（「价格需在 0.01–999,999.99 元之间，最多两位小数」） | 必填「请填写价格」 | 孤品价格；库存固定 1，不接受库存参数。价格存于该孤品唯一的 `prd_sku`：草稿未填价格时没有 SKU，首次填价格时建 SKU（库存 1），草稿清空价格时删除 SKU；非草稿商品始终恰有 1 条（database.md 4.15，V1.2） |
| `specs` | array（object） | 标准品 | 0–2 个维度；维度名 1–10 字，维度名不重复（12010）；每维度 1–10 个值，值 1–20 字，同维度内不重复（12010）；组合数 ≤ 50（12009） | 每个维度至少 1 个值 | `[{ "spec_id": 41\|null, "name": "尺寸", "values": [{ "spec_value_id": 301\|null, "value_name": "6 寸（200×133×25 毫米）" }] }]`；带 ID 表示保留（可改名），不带 ID 表示新增；请求中缺失的已有维度 / 值视为删除 |
| `skus` | array（object） | 标准品 | 必须恰好覆盖 `specs` 的全部组合（无维度时恰好 1 条，`spec_values=[]`）；价格同孤品规则；库存 0–99999 整数（「库存需为 0–99,999 的整数」） | 每个 SKU 必填价格与库存 | `[{ "spec_values": ["6 寸（200×133×25 毫米）"], "price": "168.00", "stock": 38, "original_stock": 38, "image_file_id": 88 }]`（`image_file_id` 为规格图，选填，用途 `PRODUCT_IMAGE`，与 `prd_sku.image_file_id` 同名）：`spec_values` 按维度顺序写规格值文字（与 `specs` 中的值对应）；`original_stock` 为页面加载时的库存（新 SKU 为 `null`），用于 1 节的乐观校验 |

- 服务端按 `category` 只保留该类目适用的属性，其余置空（PG-111「原类目已填属性不保留」）。
- 上表未写文案的格式错误用 api.md 1.4 通用文案；表中 40001 文案（V1.2 登记）显示在对应字段下方。
- 七天无理由由商品类型决定（孤品不支持、标准品支持），不在请求中（REQ-008 规则 7）。

### 4.2 商家端商品行 `MerchantProductRow`（API-070 列表项）
| 字段 | 类型 | 说明 |
|---|---|---|
| `product_id` / `name` | integer / string | — |
| `product_type` / `category` | string | — |
| `main_image` | object | `{ "file_id", "thumb_small_url" }` |
| `price` / `is_price_from` | string / boolean | 孤品价格；标准品最低价「¥X 起」 |
| `stock_summary` | object | 孤品 `{ "total": 1, "sku_count": 1, "is_fixed": true }`（「1 · 固定为 1」）；标准品 `{ "total": 53, "sku_count": 2, "is_fixed": false }` |
| `status` / `status_label` | string | 落库状态与中文名（商家端显示真实状态，含「违规下架」） |
| `is_sold_out` | boolean | 标准品全部 SKU 库存为 0（状态旁「已售罄」） |
| `violation_reason` / `violation_at` | string \| null | 违规下架原因与时刻（`prd_product` 同名列），前端按「违规下架原因：{原因}（平台于 {时间} 下架）」显示（ux-spec 5.7.4，S4） |
| `is_ever_ordered` | boolean | 是否产生过订单 |
| `relist_hint` | string \| null | 孤品「已下架」且产生过订单时为「请确认实物在手后再重新上架」（REQ-008 规则 4 末句） |
| `actions` | object | 按 1 节状态表计算：`{ "can_edit": boolean, "is_description_only": boolean, "can_list": boolean, "can_delist": boolean, "can_delete": boolean, "disabled_reasons": { "list": "违规下架的商品需平台解除后才能上架", "delete": "已产生订单的商品不能删除", "delist": "商品已被拍下，无法修改" } }`。口径（V1.2）：① `can_edit` 表示有「编辑」或「编辑描述」入口（已锁定 / 已售出也为 `true`），二者由 `is_description_only`（= `editable_scope` 为 `DESCRIPTION_ONLY`）区分；② `disabled_reasons` 只为**该状态下存在、但被规则禁止**的操作给出原因（按钮置灰显示原因）；该状态下本来没有的操作（状态表「—」）不给键，前端不显示按钮——即「按钮可见 = `can_x` 为 `true` 或有原因」；原因文案取对应错误码文案，**已锁定的下架例外**，用 REQ-008-AC3 / PG-110 的「商品已被拍下，无法修改」（下架与下单并发时 API-076 仍返回 12003「…无法下架」）；③ 店铺冻结时 `can_edit`、`can_list`、`can_delist`、`can_delete` 全为 `false`，`is_description_only` 仍按状态；`disabled_reasons` 对该状态下存在的操作给原因：有业务原因的用业务原因（如「已产生订单的商品不能删除」「违规下架的商品需平台解除后才能上架」），其余为「店铺已冻结」，并增加 `"edit": "店铺已冻结"`（非冻结时没有 `edit` 键） |
| `updated_at` | string | 更新时间 |

---

## 5. 接口详情

### API-070 商品列表与状态计数
- **方法与路径**：`GET /api/v1/merchant/products`
- **关联需求**：REQ-008（规则 4、6；AC1、AC3、AC5）；REQ-009；REQ-035-AC3 / AC9（退货后为已下架）；REQ-042-AC1；REQ-043（规则 1 商品类监管消息定位；AC4、AC7，CHG-003）
- **关联页面**：PG-110（含从 PG-131 商品类消息进入的「已定位」状态）
- **权限**：商家（本店），申请人 40302
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `status` | query | string | 否 | `DRAFT`/`ON_SALE`/`LOCKED`/`SOLD`/`OFF_SHELF`/`VIOLATION_OFF`；不传为全部（不含 `DELETED`） | 状态页签 |
  | `product_type` | query | string | 否 | `UNIQUE` / `STANDARD` | 类型（S2） |
  | `product_id` | query | integer | 否 | 正整数（否则 40001） | 按商品定位（CHG-003，S4）：只返回本店该商品（与 `status`、`product_type` 同时传时取交集）；商品不属于本店、已删除或不存在时返回空列表（`total = 0`），**不报错**、不返回 12404。PG-131 点击 `PRODUCT` 目标消息时使用（message.md 5.3），页面显示「已定位：{商品名}」+「查看全部」（去掉本参数重新查询） |
  | `page` / `page_size` | query | integer | 否 | 默认 20 | 分页 |

- **响应字段**：分页结构，`items` 为 MerchantProductRow[]（按更新时间倒序）；另加 `status_counts`：`{ "ALL": 15, "DRAFT": 1, "ON_SALE": 6, "LOCKED": 0, "SOLD": 5, "OFF_SHELF": 2, "VIOLATION_OFF": 1 }`（按当前 `product_type` 筛选计数，**不受 `product_id` 影响**）；`shop_status`（`OPEN` / `FROZEN`）。`product_id` 过滤为 mapper 的一个可选条件（`shop_id = 本店 AND id = ?`，走主键），不新增索引。
- **副作用**：无。
- **错误码**：40001、40101、40302

### API-071 商品详情（编辑回填）
- **方法与路径**：`GET /api/v1/merchant/products/{product_id}`
- **关联需求**：REQ-008（规则 1、4、7；AC3、AC6）；REQ-009（规则 2、5、6；AC5）；REQ-042-AC1
- **关联页面**：PG-111、PG-112
- **权限**：商家（本店）
- **请求参数**：`product_id`（path）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `product_id` | integer | — |
  | 4.1 的全部字段 | — | 当前值；图片返回 `images: FileRef[]`（与 `image_file_ids` 同序）、`video: FileRef\|null`；描述 IMAGE 块附 `image: FileRef` |
  | `specs[].values[].is_referenced` | boolean | 是否被待支付 / 待发货 / 已发货订单引用（PG-112 虚线框，不能删除） |
  | `skus[]` | array（object） | `{ "sku_id", "spec_values", "spec_value_ids", "price", "stock", "is_referenced" }`（`stock` 作为下次保存的 `original_stock`） |
  | `status` / `status_label` | string | 落库状态 |
  | `seven_day_return` | object | `{ "is_supported": false, "label": "不支持" }`（只读，REQ-008-AC6） |
  | `stock_fixed_note` | string \| null | 孤品「孤品库存固定为 1」 |
  | `editable_scope` | string | `ALL`（草稿 / 在售 / 已下架 / 违规下架）/ `DESCRIPTION_ONLY`（已锁定 / 已售出） |
  | `top_notice` | string \| null | 按状态的顶部提示（PG-111，V1.2 定稿全文）：草稿 `null`；在售「改价保存后立即生效；已提交的订单仍按下单时的价格」；已锁定「商品已被拍下，无法修改：价格、图片、类目属性等不可编辑，「下架」不可用；只能修改商品描述。买家付款超时或取消后恢复「在售」。」；已售出「已售出：只能修改商品描述；订单中保存的是下单时的商品快照，修改不影响已有订单。」；已下架「已下架：可以修改全部字段并重新上架。」，孤品且 `is_ever_ordered` 时为「已下架：可以修改全部字段并重新上架。请确认实物在手后再重新上架。」；违规下架「可以修改内容并保存；违规下架的商品需平台解除后才能上架」——原因行由前端用 `violation_reason` / `violation_at` 按 ux-spec 5.7.4 组装在其上方（与列表一致，服务端不拼时间） |
  | `violation_reason` / `violation_at` / `is_ever_ordered` / `actions` | — | 同 4.2 |
  | `listed_at` / `updated_at` | string | — |

- **错误码**：40101、40302、12404

### API-072 新建商品（保存为草稿）
- **方法与路径**：`POST /api/v1/merchant/products`
- **说明**：「发布孤品 / 发布标准品」页的首次「保存草稿」或首次「上架」前的保存。只校验已填字段的格式，不校验必填（REQ-008 异常「保存草稿时不限制」、ux-spec 6.14）。上架请再调用 API-075。
- **关联需求**：REQ-008（规则 1、2、7）；REQ-009（规则 1、2）
- **关联页面**：PG-111、PG-112
- **权限**：商家，冻结受限
- **请求参数**：body 为 4.1 `ProductForm`（`product_type` 必填，其余可缺省）。
- **请求示例**：
  ```json
  {"product_type": "UNIQUE", "category": "INKSTONE", "name": "端溪麻子坑 蝠寿双全随形砚", "image_file_ids": [501, 502, 503, 504, 505], "video_file_id": null, "attributes": {"stone_type": "DUAN", "stone_other_name": null, "length_mm": 210, "width_mm": 150, "height_mm": 32, "weight_g": 1250, "shape": "随形", "is_box_included": true}, "description": [{"type": "TEXT", "text": "端溪麻子坑石……"}], "is_photo_pledged": true, "price": "6800.00"}
  ```
- **响应字段**：同 API-071。
- **校验顺序**：冻结 / 申请人 → 字段格式 → 文件归属与用途（26007）→ 规格（12010、12009）→ 写入。
- **幂等**：不做幂等键；前端按钮防重复（重复创建会产生两个草稿，商家可删除）。
- **副作用**：插入 `prd_product`（`DRAFT`）、`prd_media`、`prd_spec` / `prd_spec_value`、`prd_sku`（孤品填了价格时 1 条、库存 1，未填价格时不建；标准品按组合）；标记引用的文件；操作日志 `PRODUCT_CREATE`（1 节）。
- **错误码**：40001、40101、40302、40303、40401（1A 标准品，1 节）、12009、12010、26007

### API-073 保存编辑（整体更新）
- **方法与路径**：`PUT /api/v1/merchant/products/{product_id}`
- **说明**：保存草稿 / 在售 / 已下架 / 违规下架商品的全部字段。**在售商品保存时校验全部上架必填**（不能把在售商品改成不完整）；其他状态只校验格式。改价立即生效（REQ-008-AC4）；已提交订单使用快照（REQ-008 规则 5）。
- **关联需求**：REQ-008（规则 4、5；AC3、AC4）；REQ-009（规则 2、3、6；AC1、AC5）
- **关联页面**：PG-111、PG-112
- **权限**：商家（本店），冻结受限
- **请求参数**：`product_id`（path）+ body 4.1 `ProductForm`（不含 `product_type`）。
- **响应字段**：同 API-071。
- **校验顺序**：冻结 / 申请人 → 字段格式 → 归属（12404）→ 事务内锁商品行 → 状态（`LOCKED` 12002、`SOLD` 12004、`DELETED` 12404）→ 在售时全部必填、已下架 / 违规下架时必备字段（12001，1 节）→ 文件归属（26007）→ 规格重复与组合数（12010、12009）→ 将被删除的 SKU / 规格值是否被未完成订单引用（12011）→ 库存乐观校验（12012）→ 写入。任何一项失败整体回滚，商品不变（REQ-009-AC5「规格保持不变」）。
- **幂等**：整体更新，重复提交结果相同（库存以 `original_stock` 判定，第二次提交时库存值未变即不写）。
- **副作用**：更新 `prd_product`、`prd_media`（重排）、`prd_spec` / `prd_spec_value` / `prd_sku`（新增、改名、删除未被引用的）；孤品草稿按价格有无建 / 删 SKU（4.1 `price`）；更新 `updated_at`。在售商品改价、改库存后，买家端下一次请求即读到新值（始终读库）。非草稿商品价格变化时写操作日志 `PRODUCT_PRICE_UPDATE`。无事件。
- **错误码**：40001、40101、40302、40303、40401（1A 标准品，1 节）、12001、12002、12004、12009、12010、12011、12012、12404、26007

### API-074 仅修改商品描述
- **方法与路径**：`PUT /api/v1/merchant/products/{product_id}/description`
- **说明**：已锁定、已售出的商品只能改描述（REQ-008 规则 4）；其他非删除状态也可使用。
- **关联需求**：REQ-008 规则 4
- **关联页面**：PG-111「保存商品描述」
- **权限**：商家（本店），冻结受限
- **请求参数**：`product_id`（path）；body `{ "description": [...] }`（规则同 4.1）
- **响应字段**：`{ "product_id", "description", "updated_at" }`
- **错误码**：40001、40101、40302、40303、12404、26007

### API-075 上架
- **方法与路径**：`POST /api/v1/merchant/products/{product_id}/list`
- **说明**：草稿或已下架 → 在售。不需要平台预审（REQ-008 规则 3）；文化档案另行审核。
- **关联需求**：REQ-008（规则 2、3、4；AC1、AC2）；REQ-009（规则 1）；REQ-035-AC3 / AC9（退货后已下架的孤品可重新上架）；REQ-042（规则 1；AC1）
- **关联页面**：PG-110（行内「上架」）、PG-111、PG-112（底部「上架」：前端先 API-073 保存，再调本接口）
- **权限**：商家（本店），冻结受限
- **请求参数**：`product_id`（path）；无 body
- **响应字段**：`{ "product_id", "status": "ON_SALE", "listed_at" }`
- **校验顺序**：冻结 / 申请人 → 归属（12404）→ 锁商品行 → 状态：`VIOLATION_OFF` → 12007；`SOLD` → 12004；`ON_SALE` / `LOCKED` → 12409；仅 `DRAFT` / `OFF_SHELF` 继续 → 上架必填（4.1「上架必填」列全部逐项检查，**一次返回全部问题** 12001）→ 条件更新 `WHERE status IN ('DRAFT','OFF_SHELF')`。不通过时商品保持原状态（AC2「保持草稿」）。
- **幂等**：重复点击的第二个请求返回 12409（`current_status=ON_SALE`），前端刷新显示已上架（REQ-008 异常「只处理一次」）。
- **副作用**：状态 → `ON_SALE`；`listed_at` = 当前时刻（catalog 1 节）；孤品库存保持 1。写操作日志 `PRODUCT_LIST`。提交后调用 `ProductLifecycleListener.onStatusChanged`：该商品若有生效档案，在 P-14 内重新纳入知识库（REQ-014 规则 3）。买家端类目页立即出现（AC1）。
- **错误码**：40101、40302、40303、12001、12004、12007、12404、12409

### API-076 下架
- **方法与路径**：`POST /api/v1/merchant/products/{product_id}/delist`
- **关联需求**：REQ-008（规则 4；AC3）；REQ-010 规则 2（已锁定不能下架）
- **关联页面**：PG-110（二次确认后调用）
- **权限**：商家（本店），冻结受限
- **请求参数**：`product_id`（path）；无 body
- **响应字段**：`{ "product_id", "status": "OFF_SHELF" }`
- **校验顺序**：冻结 / 申请人 → 归属 → 锁商品行 → 状态：`LOCKED` → 12003（买家已先拍下）；`SOLD` → 12004；非 `ON_SALE` → 12409 → 条件更新 `WHERE status='ON_SALE'`。
- **幂等**：重复下架返回 12409（`current_status=OFF_SHELF`）。
- **副作用**：状态 → `OFF_SHELF`；操作日志 `PRODUCT_DELIST`；买家端不再展示、导购不再推荐；`ProductLifecycleListener` 使该商品生效档案在 P-14 内退出知识库（REQ-014 规则 1A、AC8）。购物车中的该商品显示「已失效」（G07 读时判定）。
- **错误码**：40101、40302、40303、12003、12004、12404、12409

### API-077 删除商品
- **方法与路径**：`DELETE /api/v1/merchant/products/{product_id}`
- **关联需求**：REQ-008（规则 4；AC5）；REQ-011 规则 7；4.2.2 / 4.2.7
- **关联页面**：PG-110（危险确认后调用）
- **权限**：商家（本店），冻结受限
- **请求参数**：`product_id`（path）
- **响应字段**：`{ "product_id", "status": "DELETED" }`
- **校验顺序**：冻结 / 申请人 → 归属 → 锁商品行 → 状态：`ON_SALE` → 12005；`LOCKED` → 12002；`SOLD` → 12004；`VIOLATION_OFF` → 12008；`OFF_SHELF` 且产生过订单 → 12006；`DRAFT`、从未产生订单的 `OFF_SHELF` 继续 → 条件更新。
- **幂等**：再次删除返回 12404。
- **副作用**：状态 → `DELETED`（终态，记录保留，商家后台列表不再显示）；操作日志 `PRODUCT_DELETE`；同一事务内经 `ProductLifecycleListener`：该商品的草稿 / 待审核 / 已驳回档案版本 → `VOIDED`，已通过版本 → `EXPIRED`（4.2.7），知识库可见快照刷新。无站内消息事件。
- **错误码**：40101、40302、40303、12002、12004、12005、12006、12008、12404

---

## 6. 覆盖检查
| 需求 / 验收标准 | 承载接口 |
|---|---|
| REQ-008-AC1（上架为在售、库存 1 不可编辑、类目页出现） | API-072 / API-073 + API-075；买家端 G02 API-041 |
| REQ-008-AC2（2 张图上架失败、保持草稿） | API-075（12001 `MIN_COUNT`） |
| REQ-008-AC3（已锁定不能改价、下架） | API-071（`editable_scope`、`actions`）、API-073（12002）、API-076（12003） |
| REQ-008-AC4（改价立即生效、已有订单不变） | API-073；订单快照（G07） |
| REQ-008-AC5（产生过订单不能删除） | API-070 / API-071（`actions.can_delete=false` + 原因）、API-077（12006） |
| REQ-008-AC6（七天无理由不支持、只读） | API-071（`seven_day_return`） |
| REQ-009-AC1（4 个 SKU 自动生成） | API-072 / API-073（`specs` + `skus` 覆盖全部组合） |
| REQ-009-AC5（被引用规格不能删除） | API-071（`is_referenced`）、API-073（12011） |
| REQ-009-AC2 / AC3 / AC6（库存扣减与并发） | G07 下单（A2）；本组只负责商家设置库存 |
| REQ-010 规则 2（锁定期间商家不能下架、改价、删除） | API-073、API-076、API-077 |
| REQ-042-AC1（违规下架后上架不可用并显示原因） | API-070 / API-071（`violation_reason`、`actions`）、API-075（12007）；违规下架动作在 G13（A3） |
| REQ-043-AC4 / AC7（CHG-003：点击商品类监管消息定位商品；冻结期间「上架」不可用，解冻后可用） | API-070 `product_id`（定位）+ `actions.can_list`（店铺冻结时全部写操作 false，1 节「冻结受限」）；消息与跳转在 G14（message.md 5.3、第 7 节） |

> **2026-11-26 用户决策**（architecture.md 13.5）：Q-A1-3 按推荐——孤品重新上架时「确认实物在手」提示按商品是否产生过订单（`is_ever_ordered`）显示。`SkuOrderReferencePort` 已登记于 architecture.md 3.2。
