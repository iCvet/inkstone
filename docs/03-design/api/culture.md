# 接口分册 G04 · 文化档案与知识条目（culture）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.1 |
| 状态 | 已评审 |
| 负责角色 | 架构师（接口包 A1） |
| 依据 | api.md V0.4（通用约定、G04 编号段 API-100～139、13xxx 段与预留码 13409）、architecture.md V0.4（3.2 依赖方向与监听端口、3.6 知识检索与可见性、3.8 条件更新）、database.md V0.4（4.16～4.22 cul_* 表、5.4 / 5.5 枚举、5.17 操作日志动作、5.19 `archive.reviewed`、6 版本号）、PRD V1.2（REQ-011、REQ-012、REQ-013、REQ-014 规则 1 / 3、REQ-042 规则 2a、4.2.7、4.2.8）、交互说明 V1.1（merchant.md PG-113 / PG-114、ops.md PG-210～PG-213 与 0.4.4、ux-spec 5.7「文化档案」「知识条目」、6.17） |
| 更新日期 | 2026-12-07 |

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿：本组错误码（13xxx）；22 个接口（商家档案摘要、列表、概览、版本详情、新建 / 发起修改、保存、提交、撤回、放弃、石品花纹选项；运营审核列表、详情、通过、驳回、下线；知识条目列表、详情、新建、保存、发布、下线、删除草稿）；共享结构「档案内容 ArchiveContent」「知识条目内容 EntryContent」 | 架构师 | — |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：操作记录字段统一为 `operation_records`（`OperationRecord`，system.md 4.3，时刻字段 `occurred_at`）；修订稿发布的动作编码改为 `ENTRY_REVISION_PUBLISH`（与 database.md 5.17 一致），`ARCHIVE_CREATE`、`ARCHIVE_SAVE`、`ENTRY_SAVE` 已补入 5.17 | 架构师 | — |
| V0.3 | 2026-11-28 | 处理技术评审 design-review-v0.4：TL-B04（字段与列名同名：档案 `stone_origin`、`author_name`、`author_intro`、`craft_note`、`care_note`、`is_evidence_involved`、`is_pledged`、`base_version_id`、花纹 `knowledge_entry_id`；条目出处 `sort_no`、`publish_year`、`accessed_on`；「更新日期」改为 `published_at`）；TL-B15（主键与路径统一为 `archive_version_id`、`knowledge_entry_id`、`knowledge_revision_id`；店铺对象用 ShopBrief；类型只用 JSON 类型名）；TL-B13 / TL-B19 核对（13404 覆盖本模块档案、版本、条目三类资源；状态冲突 13409～13411 为 409，无改号）；TL-B20（依据版本） | 架构师 | design-review-v0.4 |
| V0.4 | 2026-11-28 | 框架定稿后的跟进（design-review-v0.4）：类型写法按 api.md V0.4 1.4 统一为 `object（结构名）` / `array（元素类型）`（TL-B15 跟进） | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-12-07 | 设计澄清（T-004 开发；**接口契约只做明确化**，请求不变）：4.1 写明 `references` 的响应形态为 `[{ "content", "images": FileRef[] }]`（与档案配图 `image_file_ids` → `images` 同一规则；响应不返回 `image_file_ids`，回填编辑时取 `images[].file_id`），并补响应示例 | 架构师 | 设计澄清（T-004 开发） |

---

## 1. 本组约定
- **档案标识**：每个商品一份档案（`cul_archive`），商家端以 `product_id` 定位档案，以 `archive_version_id`（`cul_archive_version.id`）定位版本；`version_no` 每商品从 1 递增，展示为「V1」（database.md 6）。
- **生效版本与修订版本**（4.2.7）：同一商品最多 1 个「已通过」版本（生效版本，`effective_version_id`）和最多 1 个处于草稿 / 待审核 / 已驳回的版本（修订版本，`working_version_id`）。修订版本审核通过前，生效版本继续展示、继续被导购引用（REQ-011 规则 2）。
- **买家可见**（REQ-014 规则 1A、4）：生效版本存在，且商品为在售 / 已锁定 / 已售出，且店铺营业中。本组接口返回 `buyer_visibility` 供商家端 PG-114 标题、运营端 PG-211 说明使用：`SHOWN`（展示 Vn）/ `HIDDEN_PRODUCT_OFF`（商品已下架、违规下架或为草稿）/ `HIDDEN_SHOP_FROZEN`（店铺已冻结）/ `NONE`（没有生效版本，买家端显示「商家暂未提供文化档案」）。
- **知识库生效**：审核通过、下线、条目发布 / 修订稿发布 / 下线 / 重新发布提交后，culture 调用 `CultureContentListener`（由 knowledge 实现，见本包返回的框架变更建议）：同一事务内为新可见版本写入待生成片段与 `kb.chunks.created` 内部事件，提交后经 Redis Pub/Sub 广播「知识库已变化」，各实例立即刷新可见快照（30 秒全量刷新兜底），远小于 P-14（REQ-014 规则 3）。商品详情页「文化故事」与知识条目详情直接读库，立即生效。
- **冻结与违规下架**（REQ-042 规则 2a、ux-spec 5.7.4）：店铺 `FROZEN` 时商家端本组**全部写接口**返回 40303（含新建、保存、提交、撤回、放弃，merchant.md 0.2 C-Q7）；商品 `VIOLATION_OFF` 时可以新建与保存草稿，**提交审核**返回 13002。
- **操作日志**（NFR-014，ux-spec 6.17）：本组写接口在同一事务写 `sys_operation_log`，对象类型档案为 `ARCHIVE`（对象标识 = 版本 ID）、条目为 `KNOWLEDGE_ENTRY`。使用的动作编码：`ARCHIVE_CREATE`（新建 / 发起修改）、`ARCHIVE_SAVE`、`ARCHIVE_SUBMIT`、`ARCHIVE_WITHDRAW`、`ARCHIVE_ABANDON`、`ARCHIVE_APPROVE`、`ARCHIVE_REJECT`、`ARCHIVE_OFFLINE`；`ENTRY_CREATE`、`ENTRY_SAVE`、`ENTRY_PUBLISH`（首次发布）、`ENTRY_REVISION_PUBLISH`（修订稿发布）、`ENTRY_REPUBLISH`、`ENTRY_OFFLINE`、`ENTRY_DELETE`（均已登记于 database.md 5.17）。商品删除导致的作废 / 失效由系统写日志（操作人「系统」）。
- **与 G14 的内部协作**（message.md「请 A1 配合」）：culture 实现 `DashboardContributor` 中「已驳回档案数」（商家首页 PG-104）与「待审核档案数」（运营首页 PG-202）两项计数，口径分别为本店 `REJECTED` 版本数、全平台 `PENDING_REVIEW` 版本数。
- **差异高亮**（REQ-012 规则 2、AC3，S2）：审核详情同时返回修订版本与生效版本的完整内容，前端按字段做文字差异（新增 / 删除）渲染，服务端不计算差异。

## 2. 本组错误码（13xxx）
| 错误码 | HTTP | 文案 | `data` 携带 | 使用接口 | 关联 |
|---|---|---|---|---|---|
| 13001 | 422 | 已有修订版本，请在该版本上继续编辑 | `{"archive_version_id": 3012, "version_no": 2}` | API-104 | REQ-011 异常 |
| 13002 | 422 | 商品违规下架期间不能提交档案 | — | API-106 | REQ-011 异常、ux-spec 5.7.4 |
| 13003 | 422 | 档案信息不完整，请按提示修改 | `{"problems": [{"field": "references", "code": "REQUIRED", "message": "请填写参考依据（至少 1 条）"}]}` | API-106 | REQ-011 异常「列出所有问题字段」、AC2 |
| 13004 | 422 | 待审核的版本不能编辑，请先撤回 | — | API-105 | REQ-011 规则 5 |
| 13005 | 422 | 该版本不可编辑 | `{"status": "EXPIRED"}` | API-105、API-108 | 终态版本只读 |
| 13006 | 422 | 该分类下已存在同名条目 | `{"field": "title"}` | API-122、API-123、API-124 | REQ-013 异常 |
| 13007 | 422 | 条目信息不完整，请按提示修改 | `{"problems": [{"field": "sources", "code": "MIN_COUNT", "message": "请至少填写 1 条出处"}]}`；只有一个问题时 `message` 即该问题文案 | API-124 | REQ-013-AC2（问题含 `sources`）、正文 50–5000 字 |
| 13008 | 422 | 已发布或已下线的条目不能删除，可以下线 | — | API-126 | REQ-013 规则 2 |
| 13404 | 404 | 内容不存在 | — | 本组全部按标识访问的接口；G02 API-047 | 档案 / 版本 / 条目不存在或他店（NFR-007）；页面按场景显示「档案不存在」「条目不存在」 |
| 13409 | 409 | 该档案已被处理 | `{"status": "APPROVED", "reviewed_at": "…", "reviewer_name": "运营管理员（admin）"}` | API-106、API-107、API-112～API-114 | REQ-012 异常、REQ-040-AC3 同类（api.md 2.4 预留，不改号） |
| 13410 | 409 | 商家已撤回该版本 | — | API-112、API-113 | REQ-012 异常「审核期间商家撤回」 |
| 13411 | 409 | 条目状态已变化，请刷新后重试 | `{"status": "PUBLISHED"}` | API-123～API-126 | 两名运营并发操作同一条目 |

- 字段格式（长度、枚举、出处年份 / 网址 / 访问日期、驳回与下线原因 5–500 字等）一律 40001 + `errors[]`（如 `field=reason`，「请填写驳回原因（5–500 字）」）；引用文件不属于本人 / 用途不符 26007（G15）。
- 13009～13399、13412～13499、13500～13599 预留（14xxx 为 knowledge，A3）。

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 关联需求 | 页面 | 迭代 |
|---|---|---|---|---|---|---|---|
| API-100 | GET | `/api/v1/merchant/archives/summaries` | 按商品批量查询档案摘要 | 商家（本店） | REQ-011 | PG-110 | 1A |
| API-101 | GET | `/api/v1/merchant/archives` | 文化档案列表（按商品） | 商家（本店） | REQ-011 规则 6、REQ-012 规则 7 | PG-113 | 1A |
| API-102 | GET | `/api/v1/merchant/archives/{product_id}` | 档案概览（商品、买家可见性、版本列表、操作记录） | 商家（本店） | REQ-011 规则 1、2、6 | PG-114 | 1A |
| API-103 | GET | `/api/v1/merchant/archives/{product_id}/versions/{archive_version_id}` | 版本详情 | 商家（本店） | REQ-011 规则 6、REQ-012 规则 7 | PG-114 | 1A |
| API-104 | POST | `/api/v1/merchant/archives/{product_id}/versions` | 新建档案 / 发起修改（生成草稿版本） | 商家（本店），冻结受限 | REQ-011 规则 1、2、8 | PG-114、PG-113 | 1A |
| API-105 | PUT | `/api/v1/merchant/archives/{product_id}/versions/{archive_version_id}` | 保存草稿 | 商家（本店），冻结受限 | REQ-011 规则 5 | PG-114 | 1A |
| API-106 | POST | `/api/v1/merchant/archives/{product_id}/versions/{archive_version_id}/submit` | 提交审核 | 商家（本店），冻结受限 | REQ-011 规则 3、4；AC1～AC3 | PG-114 | 1A |
| API-107 | POST | `/api/v1/merchant/archives/{product_id}/versions/{archive_version_id}/withdraw` | 撤回 | 商家（本店），冻结受限 | REQ-011 规则 5、AC4 | PG-113、PG-114 | 1A |
| API-108 | POST | `/api/v1/merchant/archives/{product_id}/versions/{archive_version_id}/abandon` | 放弃版本 | 商家（本店），冻结受限 | REQ-011 规则 8、AC5 | PG-114 | 1A |
| API-109 | GET | `/api/v1/merchant/archives/pattern-options` | 石品花纹可选条目 | 商家 | REQ-011 字段「石品花纹」 | PG-114 | 1A |
| API-110 | GET | `/api/v1/ops/archive-reviews` | 档案审核列表 | 运营 | REQ-012 规则 1 | PG-210 | 1A |
| API-111 | GET | `/api/v1/ops/archive-reviews/{archive_version_id}` | 档案审核详情 | 运营 | REQ-012 规则 2、3、7；AC3 | PG-211 | 1A（差异 S2） |
| API-112 | POST | `/api/v1/ops/archive-reviews/{archive_version_id}/approve` | 审核通过 | 运营 | REQ-012 规则 4、5、7；AC1 | PG-211 | 1A |
| API-113 | POST | `/api/v1/ops/archive-reviews/{archive_version_id}/reject` | 驳回 | 运营 | REQ-012 规则 3、4、7；AC2 | PG-211-L1 | 1A |
| API-114 | POST | `/api/v1/ops/archive-reviews/{archive_version_id}/offline` | 下线生效版本 | 运营 | REQ-012 规则 6、7；AC4 | PG-211-L2 | 1A |
| API-120 | GET | `/api/v1/ops/knowledge-entries` | 知识条目列表与检索 | 运营 | REQ-013 规则 4 | PG-212 | 1A |
| API-121 | GET | `/api/v1/ops/knowledge-entries/{knowledge_entry_id}` | 知识条目详情（编辑回填） | 运营 | REQ-013 规则 1 | PG-213 | 1A |
| API-122 | POST | `/api/v1/ops/knowledge-entries` | 新建条目（草稿） | 运营 | REQ-013 | PG-213 | 1A |
| API-123 | PUT | `/api/v1/ops/knowledge-entries/{knowledge_entry_id}` | 保存（草稿 / 修订稿） | 运营 | REQ-013 规则 1；AC3 | PG-213 | 1A |
| API-124 | POST | `/api/v1/ops/knowledge-entries/{knowledge_entry_id}/publish` | 发布 / 发布修订稿 / 重新发布 | 运营 | REQ-013 规则 1；AC1、AC2 | PG-212、PG-213 | 1A |
| API-125 | POST | `/api/v1/ops/knowledge-entries/{knowledge_entry_id}/offline` | 下线 | 运营 | REQ-013 规则 3；AC4 | PG-212、PG-213 | 1A |
| API-126 | DELETE | `/api/v1/ops/knowledge-entries/{knowledge_entry_id}` | 删除草稿 | 运营 | REQ-013 规则 2 | PG-212、PG-213 | 1A |

API-115～API-119、API-127～API-139 预留。

## 4. 共享结构

### 4.1 档案内容 `ArchiveContent`（请求与响应同名字段；字段顺序 = PG-004「文化故事」= PG-114 = PG-211）
| 字段 | 类型 | 保存时（格式） | 提交审核时（必填） | 说明 |
|---|---|---|---|---|
| `stone_origin` | string \| null | ≤ 100 字 | 必填「请填写石种与产地」 | 石种与产地 |
| `pit` | string \| null | ≤ 50 字 | — | 坑口 |
| `patterns` | array（object） | ≤ 20 项；`[{ "knowledge_entry_id": 61\|null, "name": "鱼脑冻" }]`；`knowledge_entry_id` 必须是已发布的「石品花纹」条目（`name` 由服务端取条目标题快照）；自行填写时 `knowledge_entry_id=null`、`name` 1–20 字；不重复 | — | 石品花纹（从知识库多选 + 自行填写） |
| `pattern_note` | string \| null | ≤ 300 字 | — | 石品补充说明 |
| `shape` | string \| null | ≤ 50 字 | — | 形制 |
| `carving_theme` | string \| null | ≤ 50 字 | 砚台、案头摆件必填「请填写雕刻题材」；石茶盘选填 | 雕刻题材（G02 搜索匹配字段） |
| `meaning` | string \| null | ≤ 1000 字 | 填写了雕刻题材时必填，20–1000 字「请填写寓意说明（20–1000 字）」 | 寓意说明 |
| `author_name` | string \| null | ≤ 20 字 | — | 作者 / 匠人姓名 |
| `author_intro` | string \| null | ≤ 500 字 | — | 作者 / 匠人简介 |
| `creation_story` | string \| null | ≤ 2000 字 | — | 创作故事 |
| `craft_note` | string \| null | ≤ 1000 字 | — | 工艺说明 |
| `care_note` | string \| null | ≤ 1000 字 | — | 使用与保养 |
| `is_evidence_involved` | boolean \| null | — | 必选「请选择是否含需佐证内容」 | 含需佐证内容（历史典故、名人关联、获奖、名家监制） |
| `references` | array（object） | ≤ 10 条；`[{ "content": "…", "image_file_ids": [] }]`，`content` 1–200 字；图片 ≤ 9 张 / 条，用途 `REFERENCE_IMAGE` | `is_evidence_involved=true` 时至少 1 条「请填写参考依据（至少 1 条）」（REQ-011 规则 4、AC2） | 参考依据。**响应形态**（V1.1）：`[{ "content": "…", "images": FileRef[] }]`，按 `sort_no` 升序；`images` 为私有图片的 FileRef（system.md 4.1，`url` / `thumb_url` 为带签名地址），无图片时为 `[]` |
| `image_file_ids` | array（integer） | ≤ 9 张，用途 `ARCHIVE_IMAGE` | — | 档案配图（响应为 `images: FileRef[]`） |
| `is_pledged` | boolean | — | 必须为 `true`「请勾选真实性承诺」 | 真实性承诺（REQ-011 规则 3）；提交时记录勾选时刻 |

- **请求 → 响应的字段对应**（V1.1）：请求中的文件 ID 数组在响应中一律换成 FileRef 数组：顶层 `image_file_ids` → `images`，`references[].image_file_ids` → `references[].images`；响应不返回 `image_file_ids`。商家「修改」回填时，前端从 `images[].file_id` 取回 ID 组成请求。示例（商家端 / 运营端响应，节选）：`"references": [{ "content": "《端溪砚坑志》卷二，麻子坑条", "images": [{ "file_id": 3101, "purpose": "REFERENCE_IMAGE", "visibility": "PRIVATE", "url": "/api/v1/merchant/files/3101/content?…", "thumb_url": "…", "thumb_small_url": "…", "mime_type": "image/jpeg", "size_bytes": 412345, "width": 1600, "height": 1200, "duration_sec": null }] }]`。
- 字数按 Unicode 码点（扩展区汉字算 1 字，如砚铭「𪚥」）。
- 买家端（G02 API-042 `culture_story`）只返回 `stone_origin` 至 `care_note` 与 `images`；不返回 `is_evidence_involved`、`references`、`is_pledged`。
- 修订草稿由生效版本**完整复制**生成（含配图与参考依据的文件引用）。

### 4.2 档案版本摘要 `ArchiveVersionBrief`
`{ "archive_version_id", "version_no", "status", "status_label", "is_effective", "submitted_at", "reviewed_at", "reviewer_name", "reject_reason", "failed_checkpoints": ["A_CONSISTENT"], "offline_reason", "offline_at", "voided_at", "created_at", "updated_at" }`（`reviewer_name`、`voided_at` 取自操作日志，其余与 `cul_archive_version` 列同名；状态见 database.md 5.4；`failed_checkpoints` 为 5.4 编码，前端按字典显示 a～f 原文）。

### 4.3 知识条目内容 `EntryContent`
| 字段 | 类型 | 保存时（格式） | 发布时（必填） | 说明 |
|---|---|---|---|---|
| `title` | string \| null | 2–50 字；同分类不重名（13006，保存时也校验） | 必填「请填写标题」 | 标题 |
| `category` | string \| null | 9 个分类编码之一（database.md 5.5） | 必填「请选择分类」 | 分类 |
| `aliases` | array（string） | ≤ 10 个，每个 1–20 字，去重 | — | 别名 / 关键词（导购匹配、运营检索） |
| `body` | string \| null | ≤ 5000 字（纯文本，换行分段） | 50–5000 字「正文需 50–5000 字」 | 正文 |
| `sources` | array（object） | ≤ 10 条；每条 `{ "sort_no", "source_type", "title", "author", "publisher", "publish_year", "url", "accessed_on" }`（与 `cul_knowledge_source` 列同名；`sort_no` 由服务端按数组顺序写入）：`source_type` 为 `BOOK`/`PAPER`/`WEBSITE`/`MUSEUM`/`OTHER`；`title` 1–100 字；`author`、`publisher` ≤ 50 字；`publish_year` 4 位整数；`url` 以 `http://` 或 `https://` 开头、≤ 500 字符；`accessed_on` `YYYY-MM-DD` 且不晚于今天 | 至少 1 条「请至少填写 1 条出处」；每条类型与题名必填 | 出处（REQ-013 规则 1） |
| `image_file_ids` | array（integer） | ≤ 9 张，用途 `KNOWLEDGE_IMAGE` | — | 配图（响应为 `images: FileRef[]`） |

同名校验范围：同一分类下其他**未删除**条目的当前发布标题与草稿 / 修订稿标题（`cul_knowledge_entry` 唯一约束由数据库包落实）。

---

## 5. 接口详情 · 商家端文化档案

### API-100 按商品批量查询档案摘要
- **方法与路径**：`GET /api/v1/merchant/archives/summaries`
- **说明**：商品管理列表「文化档案」列（product 模块不读档案，由前端补查，product.md 1 节）。
- **关联需求**：REQ-011
- **关联页面**：PG-110
- **权限**：商家（本店）；申请人 40302
- **请求参数**：`product_ids`（query，逗号分隔整数，1–50 个；非本店商品静默忽略）
- **响应字段**：`{ "items": [{ "product_id", "summary_text": "生效中 V1" | "V2 待审核" | "V2 已驳回" | "V1 草稿" | "暂无档案", "effective_version_no", "working_version_no", "working_status" }] }`
- **错误码**：40001、40101、40302

### API-101 文化档案列表（按商品）
- **方法与路径**：`GET /api/v1/merchant/archives`
- **关联需求**：REQ-011（规则 6；AC1）；REQ-012（规则 7；AC2）
- **关联页面**：PG-113
- **权限**：商家（本店）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `tab` | query | string | 否 | `ALL`（默认）/ `DRAFT` / `PENDING_REVIEW` / `REJECTED` / `APPROVED` / `OFFLINE` / `NONE` | 按商品任一版本处于该状态筛选；`APPROVED` = 有生效版本；`OFFLINE` = 最近一个已通过版本被下线且当前无生效版本；`NONE` = 暂无档案 |
  | `page` / `page_size` | query | integer | 否 | 默认 20 | 分页 |

- **响应字段**：分页结构，另加 `tab_counts`（各页签数量）、`shop_status`；`items[]`：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `product` | object | `{ "product_id", "name", "product_type", "category", "status", "status_label" }`（不含已删除商品） |
  | `effective_version` | object（ArchiveVersionBrief） \| null | 生效版本（「2026-11-20 17:05:00 通过」） |
  | `working_version` | object（ArchiveVersionBrief） \| null | 修订 / 待处理版本 |
  | `latest_offline` | object（ArchiveVersionBrief） \| null | 无生效版本且最近一个版本被下线时返回（显示下线原因） |
  | `buyer_visibility` | string | 1 节 |
  | `primary_action` | string | `CREATE`（新建档案）/ `MODIFY`（修改档案）/ `CONTINUE_EDIT`（继续编辑 Vn）/ `WITHDRAW`（撤回 Vn）/ `RESUBMIT`（修改后重新提交）/ `NEW_VERSION`（新建版本）；冻结时前端置灰 |
  | `submit_blocked_reason` | string \| null | 商品违规下架时「商品违规下架期间不能提交档案」 |
  | `updated_at` | string | 最近一次版本变更时间（列表按此倒序） |

- **错误码**：40001、40101、40302

### API-102 档案概览（商品、买家可见性、版本列表、操作记录）
- **方法与路径**：`GET /api/v1/merchant/archives/{product_id}`
- **说明**：PG-114 的框架数据；商品还没有档案时也返回（`versions=[]`），前端显示新建空表单。
- **关联需求**：REQ-011（规则 1、2、6）；REQ-014 规则 4；REQ-012 规则 7
- **关联页面**：PG-114（标题、侧栏商品、审核要点、版本列表、操作记录）
- **权限**：商家（本店）；他店或已删除商品 13404
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `product` | object | `{ "product_id", "name", "category", "status", "status_label", "main_image", "attributes" }`（`attributes` 同 G02 API-042，侧栏核对要点 a） |
  | `buyer_visibility` | string | 1 节（标题「买家端「文化故事」当前：…」） |
  | `effective_version_id` / `working_version_id` | integer \| null | 头表指针 |
  | `versions` | array（ArchiveVersionBrief） | 全部版本，按版本号倒序（REQ-011 规则 6） |
  | `checkpoints` | array（object） | 审核要点 a～f：`[{ "code": "A_CONSISTENT", "label": "a", "text": "内容与商品实物图、类目属性一致（如石种、题材）" }]`（与 PG-211 同序同文） |
  | `operation_records` | array（OperationRecord） | system.md 4.3，倒序（ux-spec 6.17） |
  | `actions` | object | `{ "can_create_version", "can_submit", "submit_disabled_reason" }`；冻结时全部 `false`，原因「店铺已冻结」 |

- **错误码**：40101、40302、13404

### API-103 版本详情
- **方法与路径**：`GET /api/v1/merchant/archives/{product_id}/versions/{archive_version_id}`
- **关联需求**：REQ-011 规则 6；REQ-012 规则 7（驳回原因、不符要点、下线原因）；REQ-011-AC5（已作废版本仍可查看及其驳回原因）
- **关联页面**：PG-114（查看此版本 / 编辑表单回填）
- **权限**：商家（本店）
- **响应字段**：ArchiveVersionBrief（4.2）全部字段 + ArchiveContent（4.1，文件为 FileRef；参考依据图片为带签名的私有地址）+ `is_editable`（草稿 / 已驳回为 `true`）+ `base_version_id` / `base_version_no`（修订草稿所基于的生效版本，`cul_archive_version.base_version_id`）
- **错误码**：40101、40302、13404

### API-104 新建档案 / 发起修改（生成草稿版本）
- **方法与路径**：`POST /api/v1/merchant/archives/{product_id}/versions`
- **说明**：按当前情况生成一个新的草稿版本（`version_no` = 已有最大版本号 + 1）：
  - 商品还没有任何版本 → 用请求中的 `content` 作为 V1 草稿（首次保存）；
  - 有生效版本、没有修订版本（「修改档案」）→ 复制生效版本内容生成修订草稿，忽略 `content`（REQ-011 规则 2、AC3）；
  - 没有生效版本（已下线、已作废）、没有修订版本（「新建版本」）→ 复制最近一个版本的内容；
  - 已有修订版本 → 13001，`data` 返回该版本（REQ-011 异常，前端切换到该版本）。
- **关联需求**：REQ-011（规则 1、2、8；AC3、AC5「放弃后可以再次发起修改，生成 V3」）
- **关联页面**：PG-114、PG-113（主操作）
- **权限**：商家（本店），冻结受限
- **请求参数**：`product_id`（path）；body `{ "content": ArchiveContent \| null }`（只在首次新建时使用，按「保存时」规则校验格式）
- **响应字段**：新版本的 API-103 结构。
- **校验顺序**：冻结 / 申请人 → 归属（商品属本店且未删除，否则 13404）→ 格式 → 锁 `cul_archive` 行（不存在则创建头行）→ 已有修订版本（13001）→ 写入。
- **幂等**：重复点击的第二个请求因已有修订版本返回 13001（含版本 ID），前端直接切换到该版本。
- **副作用**：插入 `cul_archive_version`（`DRAFT`）及其 `cul_archive_pattern`、`cul_archive_reference`；`cul_archive.working_version_id` 指向它；操作日志 `ARCHIVE_CREATE`（说明「基于 V1 生成 V2 草稿」）。无事件。生效版本不受影响。
- **错误码**：40001、40101、40302、40303、13001、13404、26007

### API-105 保存草稿
- **方法与路径**：`PUT /api/v1/merchant/archives/{product_id}/versions/{archive_version_id}`
- **说明**：保存草稿或已驳回版本的内容（整体更新），只校验格式，不校验必填（ux-spec 6.14）。已驳回版本保存后仍为「已驳回」，修改后经 API-106 重新提交。
- **关联需求**：REQ-011（规则 5；异常「提交时网络中断：内容保留在草稿中」）
- **关联页面**：PG-114「保存草稿」
- **权限**：商家（本店），冻结受限（商品违规下架时**可以**保存，ux-spec 5.7.4）
- **请求参数**：path 两个标识；body 为 ArchiveContent（4.1）
- **响应字段**：同 API-103。
- **校验顺序**：冻结 → 格式 → 归属（13404）→ 锁版本行 → 状态：`PENDING_REVIEW` → 13004；终态（`APPROVED`/`EXPIRED`/`OFFLINE`/`VOIDED`）→ 13005 → 写入。
- **副作用**：更新版本内容（替换石品花纹、参考依据子表）；操作日志 `ARCHIVE_SAVE`。
- **错误码**：40001、40101、40302、40303、13004、13005、13404、26007

### API-106 提交审核
- **方法与路径**：`POST /api/v1/merchant/archives/{product_id}/versions/{archive_version_id}/submit`
- **说明**：前端先 API-105 保存，再调本接口（网络中断时内容已在草稿中）。
- **关联需求**：REQ-011（规则 3、4、5；AC1、AC2、AC3）；REQ-042 规则 2a
- **关联页面**：PG-114「提交审核」
- **权限**：商家（本店），冻结受限
- **请求参数**：path 两个标识；无 body
- **响应字段**：`{ "archive_version_id", "version_no", "status": "PENDING_REVIEW", "submitted_at" }`
- **校验顺序**：冻结（40303）→ 归属（13404）→ 锁版本行 → 状态必须为 `DRAFT` / `REJECTED`（否则 13409，`data` 给出当前状态）→ 商品 `VIOLATION_OFF`（13002）→ 提交必填（4.1「提交审核时」列，**一次返回全部问题** 13003）→ 条件更新 `WHERE status IN ('DRAFT','REJECTED')`。任何一项不通过都不改变状态、不出现在审核列表。
- **幂等**：重复点击的第二个请求返回 13409（状态已为待审核），只生成一次待审核记录（REQ-011 异常）。
- **副作用**：版本 → `PENDING_REVIEW`，记录提交时刻与承诺勾选时刻；运营 PG-210「待审核」出现该版本（AC1）；生效版本继续展示（AC3）；操作日志 `ARCHIVE_SUBMIT`。无事件（运营后台没有站内消息，待办计数见 G14）。
- **错误码**：40101、40302、40303、13002、13003、13404、13409

### API-107 撤回
- **方法与路径**：`POST /api/v1/merchant/archives/{product_id}/versions/{archive_version_id}/withdraw`
- **关联需求**：REQ-011（规则 5；AC4）
- **关联页面**：PG-113、PG-114（二次确认后调用）
- **权限**：商家（本店），冻结受限
- **响应字段**：`{ "archive_version_id", "status": "DRAFT" }`
- **校验顺序**：冻结 → 归属 → 条件更新 `WHERE status='PENDING_REVIEW'`；影响 0 行（运营已先作出结论）→ 13409（`data` 含结论、时间、审核人；页面刷新为最新状态，ux-spec 6.1 并发）。
- **副作用**：版本 → `DRAFT`（可编辑）；生效版本不受影响；运营审核页随后提示「商家已撤回该版本」（API-111 / API-112）；操作日志 `ARCHIVE_WITHDRAW`。
- **错误码**：40101、40302、40303、13404、13409

### API-108 放弃版本
- **方法与路径**：`POST /api/v1/merchant/archives/{product_id}/versions/{archive_version_id}/abandon`
- **关联需求**：REQ-011（规则 8；AC5）
- **关联页面**：PG-114（危险确认后调用）
- **权限**：商家（本店），冻结受限
- **响应字段**：`{ "archive_version_id", "status": "VOIDED", "voided_at" }`
- **校验顺序**：冻结 → 归属 → 锁版本行 → 状态必须为 `DRAFT` / `REJECTED`（`PENDING_REVIEW` → 13004「请先撤回」；终态 → 13005）→ 条件更新。
- **副作用**：版本 → `VOIDED`（内容与审核意见保留可查）；`working_version_id` 置空，之后可再发起修改（AC5 生成 V3）；生效版本不受影响；操作日志 `ARCHIVE_ABANDON`。
- **错误码**：40101、40302、40303、13004、13005、13404

### API-109 石品花纹可选条目
- **方法与路径**：`GET /api/v1/merchant/archives/pattern-options`
- **关联需求**：REQ-011 字段「石品花纹：可以从通用知识库『石品花纹』分类的条目标题中多选」
- **关联页面**：PG-114
- **权限**：商家（含冻结，只读）
- **请求参数**：`keyword`（query，选填，≤ 20 字，匹配标题与别名）
- **响应字段**：`{ "items": [{ "knowledge_entry_id", "title", "aliases" }] }`：「石品花纹」分类下 `PUBLISHED` 的条目，按标题排序（≤ 300 条，不分页）
- **错误码**：40001、40101、40302

## 6. 接口详情 · 运营端档案审核

### API-110 档案审核列表
- **方法与路径**：`GET /api/v1/ops/archive-reviews`
- **关联需求**：REQ-012 规则 1；REQ-011-AC1；REQ-002-AC4（落点页）
- **关联页面**：PG-210
- **权限**：运营
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `tab` | query | string | 否 | `PENDING_REVIEW`（默认）/ `APPROVED` / `REJECTED` / `OFFLINE` / `ALL` | `ALL` 不含从未提交过的草稿；已失效、已作废只在 `ALL` 中 |
  | `shop_id` | query | integer | 否 | — | 店铺 |
  | `keyword` | query | string | 否 | ≤ 50 字 | 商品名称关键词 |
  | `is_revision` | query | boolean | 否 | — | 是否修订版本（版本号 > 1 且提交时存在生效版本） |
  | `from` / `to` | query | string | 否 | `YYYY-MM-DD`，`from ≤ to`（否则 40001「开始日期不能晚于结束日期」） | 提交日期范围（含首尾） |
  | `page` / `page_size` | query | integer | 否 | 默认 20 | 分页 |

- **响应字段**：分页结构，另加 `tab_counts`；`items[]`：`{ "archive_version_id", "shop": ShopBrief{"shop_id","shop_name"}, "product": {"product_id","name","product_type","category","status_label"}, "version_no", "is_revision", "effective_version_no", "submitted_at", "status", "status_label", "reviewed_at" }`。排序：`PENDING_REVIEW` 按提交时间**从早到晚**（REQ-012 规则 1）；其他页签按审核时间倒序。
- **错误码**：40001、40101

### API-111 档案审核详情
- **方法与路径**：`GET /api/v1/ops/archive-reviews/{archive_version_id}`
- **关联需求**：REQ-012（规则 2、3、7；AC1、AC3）；REQ-011-AC3（运营端看到 V2 待审核、V1 仍生效）
- **关联页面**：PG-211
- **权限**：运营（从未提交过的草稿 13404）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `version` | object（ArchiveVersionBrief + ArchiveContent） | 审核对象全部字段（含需佐证内容、参考依据及附图、真实性承诺与勾选时间） |
  | `effective_version` | object（ArchiveVersionBrief + ArchiveContent） \| null | 修订版本时返回生效版本完整内容（并排对照；S2 前端据此做差异高亮，REQ-012-AC3） |
  | `is_revision` | boolean | — |
  | `shop` | object（ShopBrief） | `shop_id`、`shop_name`、`logo_url`，另加 `contact_phone_masked`、`status`（运营端脱敏，api.md 1.13） |
  | `product` | object | `{ "product_id", "name", "product_type", "category", "status_label", "images": FileRef[], "attributes" }`（核对要点 a） |
  | `versions` | array（ArchiveVersionBrief） | 版本记录 |
  | `checkpoints` | array（object） | 审核要点 a～f（同 API-102） |
  | `operation_records` | array（OperationRecord） | 该档案全部版本的操作记录，倒序（REQ-012-AC1 在此验证） |
  | `notice` | string \| null | 版本为撤回后的草稿时「商家已撤回该版本」 |
  | `actions` | object | `{ "can_approve", "can_reject", "can_offline", "disabled_reason" }`：待审核可通过 / 驳回；生效版本可下线；撤回时原因「商家已撤回该版本」 |
  | `effective_hint` | object \| null | 已通过时 `{ "approved_at", "effective_by": approved_at + P-14 }`（「不晚于 {时间} 生效」） |

- **错误码**：40101、13404

### API-112 审核通过
- **方法与路径**：`POST /api/v1/ops/archive-reviews/{archive_version_id}/approve`
- **关联需求**：REQ-012（规则 4、5、7；AC1）；REQ-014（规则 3；AC2、AC4 的时刻 T）
- **关联页面**：PG-211（确认弹窗后调用）
- **权限**：运营
- **请求参数**：`archive_version_id`（path）；无 body
- **响应字段**：`{ "archive_version_id", "status": "APPROVED", "approved_at", "expired_version_id": 3001\|null, "effective_by" }`
- **校验顺序**：版本存在且曾提交（13404）→ 锁 `cul_archive` 头行与版本行 → 状态：`DRAFT`（商家已撤回）→ 13410；`APPROVED`/`REJECTED`/终态 → 13409（`data` 含先处理者与时间）→ 条件更新 `WHERE status='PENDING_REVIEW'`。
- **幂等**：两名运营同时提交，先提交者生效，后提交者 13409（REQ-012 异常）。
- **副作用**（同一事务）：版本 → `APPROVED`；原生效版本 → `EXPIRED`；`effective_version_id` 指向本版本、`working_version_id` 置空；操作日志 `ARCHIVE_APPROVE`（操作人「运营管理员（{账号}）」，结论「通过」）；发布事件 **`archive.reviewed`**（载荷按 message.md 5.6：`archive_id`、`archive_version_id`、`version_no`、`product_id`、`product_name`、`shop_id`、`merchant_id`、`result`、`reason`、`reviewed_at`；`result=APPROVED`、`reason=null`；S2 起生成商家站内消息 `ARCHIVE_REVIEWED`）；调用 `CultureContentListener`（knowledge 切片与刷新，1 节）。商品详情页文化故事立即显示新版本（读库，REQ-012-AC1）。
- **错误码**：40101、13404、13409、13410

### API-113 驳回
- **方法与路径**：`POST /api/v1/ops/archive-reviews/{archive_version_id}/reject`
- **关联需求**：REQ-012（规则 3、4、7；AC2）
- **关联页面**：PG-211-L1
- **权限**：运营
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `reason` | body | string | 是 | 去首尾空白后 5–500 字（40001「请填写驳回原因（5–500 字）」） | 驳回原因 |
  | `failed_checkpoints` | body | array（string） | 否 | 白名单 `A_CONSISTENT` / `B_EVIDENCE` / `C_NO_EXAGGERATION` / `D_NO_ANTIQUE` / `E_NO_INSTRUCTION_OR_ADS` / `F_LEGAL`，去重 | 不符合的要点 |

- **请求示例**：`{"reason": "题材与实物图不符", "failed_checkpoints": ["A_CONSISTENT"]}`
- **响应字段**：`{ "archive_version_id", "status": "REJECTED", "reviewed_at" }`
- **校验顺序**：参数 → 存在（13404）→ 锁行 → 状态（13410 / 13409，同 API-112）→ 条件更新。
- **副作用**：版本 → `REJECTED`，保存原因、不符要点、审核人与时间；生效版本不受影响（REQ-012-AC2「详情页仍显示 V1」）；操作日志 `ARCHIVE_REJECT`（说明含原因与要点）；发布事件 **`archive.reviewed`**（同 API-112 载荷，`result=REJECTED`、`reason` = 驳回原因）。
- **错误码**：40001、40101、13404、13409、13410

### API-114 下线生效版本
- **方法与路径**：`POST /api/v1/ops/archive-reviews/{archive_version_id}/offline`
- **关联需求**：REQ-012（规则 6、7；AC4）；REQ-014-AC5
- **关联页面**：PG-211-L2
- **权限**：运营
- **请求参数**：`reason`（body，string，必填，5–500 字，「请填写下线原因（5–500 字）」）
- **响应字段**：`{ "archive_version_id", "status": "OFFLINE", "offline_at", "effective_by" }`
- **校验顺序**：参数 → 存在 → 锁头行与版本行 → 必须是当前生效版本（`status='APPROVED'`，否则 13409）→ 条件更新。
- **副作用**：版本 → `OFFLINE`；`effective_version_id` 置空（商品详情页显示「商家暂未提供文化档案」，AC4）；修订版本（如有）不受影响；操作日志 `ARCHIVE_OFFLINE`（原因）；调用 `CultureContentListener`（P-14 内导购不再引用）；发布事件 **`archive.reviewed`**（同 API-112 载荷，`result=OFFLINE`、`reason` = 下线原因，message.md 5.6 生成商家站内消息 `ARCHIVE_REVIEWED`），商家同时在 PG-113 / PG-114 看到下线原因。
- **错误码**：40001、40101、13404、13409

## 7. 接口详情 · 运营端知识条目

### API-120 知识条目列表与检索
- **方法与路径**：`GET /api/v1/ops/knowledge-entries`
- **关联需求**：REQ-013（规则 2、4）；G-5（1）内容基线核对
- **关联页面**：PG-212
- **权限**：运营
- **请求参数**：`keyword`（≤ 50 字，匹配当前标题、草稿标题与别名，支持扩展区汉字）；`category`（9 类之一）；`status`（`DRAFT` / `PUBLISHED` / `OFFLINE`）；`page` / `page_size`（默认 20）
- **响应字段**：分页结构，另加 `published_counts_by_category`（`{ "ORIGIN": 4, … }`，筛选下拉附已发布数）；`items[]`：`{ "knowledge_entry_id", "title", "category", "category_label", "aliases", "status", "status_label", "has_draft_revision", "source_count", "published_at", "last_operated_at", "last_operator_name", "actions": { "can_publish", "can_offline", "can_republish", "can_delete", "delete_disabled_reason" } }`。按最后操作时间倒序。`delete_disabled_reason` =「已发布或已下线的条目不能删除，可以下线」。
- **错误码**：40001、40101

### API-121 知识条目详情（编辑回填）
- **方法与路径**：`GET /api/v1/ops/knowledge-entries/{knowledge_entry_id}`
- **关联需求**：REQ-013 规则 1；REQ-013-AC3
- **关联页面**：PG-213
- **权限**：运营
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `knowledge_entry_id` / `status` / `status_label` | — | 条目状态（database.md 5.5） |
  | `editing` | object（EntryContent） | 编辑区内容：有草稿 / 修订稿时为该稿，否则为当前发布内容（附 `knowledge_revision_id`、`revision_no`、`saved_at`） |
  | `published` | object（EntryContent） \| null | 当前发布内容（只读折叠区「买家端与导购正在使用」），附 `knowledge_revision_id`、`published_at` |
  | `has_draft_revision` | boolean | 已发布 / 已下线条目是否有未发布的修订稿 |
  | `published_at` | string \| null | 当前发布修订的发布时刻（= 买家端「更新日期」） |
  | `operation_records` | array（OperationRecord） | 倒序；说明含前后值摘要（如「正文 186 字 → 214 字；出处 1 条 → 2 条」） |
  | `actions` | object | 同 API-120 |

- **错误码**：40101、13404

### API-122 新建条目（草稿）
- **方法与路径**：`POST /api/v1/ops/knowledge-entries`
- **关联需求**：REQ-013
- **关联页面**：PG-213（新建后首次保存）
- **权限**：运营
- **请求参数**：body 为 EntryContent（4.3，「保存时」规则；草稿不校验必填，各字段均可缺省）
- **响应字段**：同 API-121。
- **副作用**：插入 `cul_knowledge_entry`（`DRAFT`）与第 1 个修订（`DRAFT`，`revision_no=1`）及出处；操作日志 `ENTRY_CREATE`。
- **错误码**：40001、40101、13006、26007

### API-123 保存（草稿 / 修订稿）
- **方法与路径**：`PUT /api/v1/ops/knowledge-entries/{knowledge_entry_id}`
- **说明**：草稿条目 → 更新草稿修订；已发布 / 已下线条目 → 创建或更新修订稿（`draft_revision_id`），**当前发布内容继续生效**，买家端与导购不变（REQ-013 规则 1、AC3）。
- **关联需求**：REQ-013（规则 1；AC3）
- **关联页面**：PG-213「保存草稿 / 保存修订稿 / 保存」
- **权限**：运营
- **请求参数**：`knowledge_entry_id`（path）+ body EntryContent（「保存时」规则）+ `editing_revision_id`（integer \| null，页面加载时的编辑稿 ID；与当前不一致返回 13411，防止两人互相覆盖）
- **响应字段**：同 API-121。
- **副作用**：更新或插入 `cul_knowledge_revision`（`DRAFT`）与出处；操作日志 `ENTRY_SAVE`。不影响知识库。
- **错误码**：40001、40101、13006、13404、13411、26007

### API-124 发布 / 发布修订稿 / 重新发布
- **方法与路径**：`POST /api/v1/ops/knowledge-entries/{knowledge_entry_id}/publish`
- **说明**：把编辑稿发布为当前内容。前端在编辑页先 API-123 保存再调本接口；列表页可直接对草稿 / 已下线条目调用。
  - 草稿条目：草稿修订 → `PUBLISHED`，条目 → `PUBLISHED`（发布）；
  - 已发布且有修订稿：修订稿 → `PUBLISHED`，原发布修订 → `SUPERSEDED`（发布修订稿）；
  - 已下线：有修订稿时发布修订稿，否则重新启用原发布修订；条目 → `PUBLISHED`（重新发布）。
- **关联需求**：REQ-013（规则 1；AC1、AC2）；REQ-014 规则 1B、3；REQ-015 规则 2（列表随之变化）
- **关联页面**：PG-212、PG-213
- **权限**：运营
- **请求参数**：`knowledge_entry_id`（path）；无 body
- **响应字段**：`{ "knowledge_entry_id", "status": "PUBLISHED", "action": "PUBLISH" | "PUBLISH_REVISION" | "REPUBLISH", "knowledge_revision_id", "published_at", "effective_by" }`
- **校验顺序**：存在（13404）→ 锁条目行 → 状态（已发布且无修订稿 → 13411）→ 待发布内容按 4.3「发布时」规则**一次返回全部问题**（13007；无出处时问题含 `sources`，REQ-013-AC2）→ 同分类重名（13006）→ 条件更新。不通过时状态保持不变。
- **幂等**：重复发布的第二个请求返回 13411（已发布且无修订稿）。
- **副作用**：修订与条目状态变化（如上）；`published_revision_id` 指向新发布修订、`draft_revision_id` 置空；更新日期 = 当天；操作日志 `ENTRY_PUBLISH`（说明「发布 / 发布修订稿」）或 `ENTRY_REPUBLISH`；调用 `CultureContentListener`（knowledge 切片与刷新）。买家条目详情立即显示新内容（读库）。无站内消息事件。
- **错误码**：40101、13006、13007、13404、13411

### API-125 下线
- **方法与路径**：`POST /api/v1/ops/knowledge-entries/{knowledge_entry_id}/offline`
- **关联需求**：REQ-013（规则 3；AC4）；REQ-014（规则 1B、3、5）；REQ-015-AC6
- **关联页面**：PG-212、PG-213（确认后调用）
- **权限**：运营
- **请求参数**：`knowledge_entry_id`（path）；无 body（PRD 未要求下线原因）
- **响应字段**：`{ "knowledge_entry_id", "status": "OFFLINE", "effective_by" }`
- **校验顺序**：存在 → 条件更新 `WHERE status='PUBLISHED'`（否则 13411）。
- **副作用**：条目 → `OFFLINE`（修订保留，可重新发布）；买家详情页显示「该条目已下线」（AC4）；分类列表不再出现；操作日志 `ENTRY_OFFLINE`；调用 `CultureContentListener`（P-14 内导购不再引用，历史来源变为「已更新或下线」由 A3 判定）。
- **错误码**：40101、13404、13411

### API-126 删除草稿
- **方法与路径**：`DELETE /api/v1/ops/knowledge-entries/{knowledge_entry_id}`
- **关联需求**：REQ-013 规则 2
- **关联页面**：PG-212、PG-213（确认后调用）
- **权限**：运营
- **校验顺序**：存在 → 锁行 → 状态必须为 `DRAFT`（已发布 / 已下线 → 13008）→ 软删除。
- **响应字段**：`{ "knowledge_entry_id", "deleted": true }`
- **副作用**：写 `deleted_at`（database.md 1.3）；操作日志 `ENTRY_DELETE`。
- **错误码**：40101、13008、13404、13411

---

## 8. 覆盖检查
| 需求 / 验收标准 | 承载接口 |
|---|---|
| REQ-011-AC1（提交后 V1 待审核、审核列表出现、买家端无档案） | API-105 + API-106、API-110；买家端 G02 API-042（`culture_story=null`） |
| REQ-011-AC2（含需佐证选「是」且无参考依据不能提交） | API-106（13003，问题 `references`） |
| REQ-011-AC3（修改生效档案生成 V2 待审核、仍显示 V1） | API-104 + API-106 |
| REQ-011-AC4（撤回回到草稿） | API-107 |
| REQ-011-AC5（放弃 → 已作废、原因可见、可生成 V3） | API-108、API-103、API-104 |
| REQ-012-AC1（通过、操作日志、买家端显示） | API-112、API-111 `operation_records` |
| REQ-012-AC2（驳回原因、商家可见、仍显示 V1） | API-113、API-101 / API-103 |
| REQ-012-AC3（S2 差异高亮） | API-111（`version` + `effective_version` 全文，前端渲染差异） |
| REQ-012-AC4（下线后「商家暂未提供文化档案」） | API-114 |
| REQ-012 异常（并发审核、商家撤回） | API-112 / API-113（13409、13410）、API-107（13409） |
| REQ-013-AC1～AC4 | API-122～API-125；买家端 G02 API-047 |
| REQ-013 规则 2、4 | API-126（13008）、API-120 |
| REQ-014 规则 3（P-14 生效） | API-112、API-114、API-124、API-125 的 `CultureContentListener` |
| REQ-042 规则 2a（冻结不能提交档案）、违规下架不能提交 | 本组写接口 40303；API-106（13002） |
