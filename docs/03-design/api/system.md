# 接口分册 G15 · 系统与公共（system）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.0 |
| 状态 | 已评审 |
| 负责角色 | 架构师（接口包 A1） |
| 依据 | api.md V0.4（1.10 文件上传、1.13、2.3 的 25xxx / 26xxx 段、G15 编号段 API-390～409）、architecture.md V0.4（3.4 StoragePort、6.5 配置管理、ADR-010 / 011）、database.md V0.4（4.47 sys_param、4.48、4.49 sys_file、sys_param、sys_operation_log、sys_file、5.15 文件用途、5.16 业务参数、5.17 操作日志动作）、PRD V1.2（REQ-038、REQ-044 规则 1 / 6、4.3 业务参数，以及 REQ-008/009/011/013/024/034/035/039/041 的文件规则）、交互说明 V1.1（PG-260、PG-060、PG-061、PG-062、ux-spec 6.14 / 6.17） |
| 更新日期 | 2026-11-28 |

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿：本组错误码（25xxx 参数、26xxx 文件，客服图片文案按 ux-spec 5.7.7）；11 个接口（业务参数查看 / 修改 / 修改历史、文件上传、私有文件下载、公共字典、客户端最新版本、测试辅助：数据重置、参数覆盖、导购故障注入、导购限流与预算调整（配合 A3 guide.md））；共享结构「文件对象」与各用途的上传规则表 | 架构师 | — |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：(1) 分配测试辅助接口 API-401 注入支付通知、API-402 模拟支付通道行为开关、API-403 模拟物流行为开关（来自 payment.md / fulfillment.md 第 7 节），API-404～409 保留；(2) 新增 4.3 共享结构 `OperationRecord`（与 trade.md 1.2.4 取字段并集，字段名 `operation_records`）；(3) API-391 操作日志对象标识改为 `target_id = sys_param.id`，与 database.md 4.48 一致 | 架构师 | — |
| V0.3 | 2026-11-28 | 处理技术评审 design-review-v0.4：TL-B03（API-397～403 统一令牌校验，不符返回 HTTP 404 无响应体，错误码写法统一）；TL-A09（写明 API-397 重置步骤）；TL-B04（字段与列名同名：`param_value`、`min_value`、`max_value`、`value_scale`、`is_ops_editable`、`unit` 取库内取值；FileRef 的 `mime_type`、`size_bytes`、`duration_sec`）；TL-B15（类型只用 JSON 类型名）；TL-B20（第 3 节表格断开、依据版本）；TL-B19（422 / 409 口径核对，无改号） | 架构师 | design-review-v0.4 |
| V0.4 | 2026-11-28 | 框架定稿后的跟进（design-review-v0.4）：类型写法按 api.md V0.4 1.4 统一为 `object（结构名）` / `array（元素类型）`（TL-B15 跟进） | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |

---

## 1. 本组约定
- **业务参数**：P-01～P-06、P-08、P-09 存 `sys_param`（Redis 缓存，修改即删缓存），Sprint 3 起运营可改；P-07 随 P-03；P-10～P-18 为技术配置（`application-*.yml` + 环境变量），接口只读展示（database.md 5.16）。时长类参数**以分钟为单位**传输与存储；佣金比例为字符串百分数（api.md 1.7）。参数修改**只影响之后新开始的计时与之后支付成功的订单**——截止时刻与比例快照在计时开始 / 支付成功时写入业务表（database.md 1.4），因此修改参数不需要任何回溯处理（REQ-038 规则 1、2）。
- **文件**：上传一个请求一个文件；以文件头魔数识别格式，不信任扩展名和 `Content-Type`；图片读取实际宽高；视频读取时长；生成 400px / 800px webp 缩略图（图片）。公开文件随机文件名、经 Nginx `/files/` 直出；私有文件只经 API-394 下载（ADR-011）。上传后 24 小时未被业务对象引用的文件由清理任务删除（architecture.md 3.5）。
- **测试辅助接口（API-397～API-403，`/api/v1/test-support/**`）通用规则**（TL-B03）：只在 `test` profile 注册路由，演示与开发环境不存在；每个请求必须带请求头 `X-Test-Support-Token`，值等于环境变量 `INKSTONE_TEST_SUPPORT_TOKEN`（未配置该变量时全部拒绝）。令牌缺失或不符时由拦截器在解析参数之前直接返回 **HTTP 404、无响应体**（不使用统一响应结构，与路由不存在无法区分），不记录参数；通过后再按各接口规则校验，参数错误返回 40001。各接口「错误码」一栏统一写作「40001；令牌不符 → HTTP 404（无响应体）」。
- **业务接口引用文件**：业务接口只传 `file_id`（或 `file_ids` 数组）。引用方 service 调用 system 的文件校验方法，确认「文件存在、由当前账号上传、用途与字段要求一致」，不满足返回 26007；校验通过后标记文件已被引用（不再被清理）。同一文件可以被同一账号的多个对象引用（如档案修订草稿复制生效版本的配图）。

## 2. 本组错误码

### 2.1 25xxx 业务参数
| 错误码 | HTTP | 文案 | `data` 携带 | 使用接口 | 关联 |
|---|---|---|---|---|---|
| 25001 | 422 | {name}需在 {range_text} 之间 | `{"name": "支付时限", "range_text": "1–120 分钟", "min_value": "1", "max_value": "120", "unit": "分钟"}` | API-391 | REQ-038 异常、AC3（佣金：「佣金比例需在 0%–30% 之间」） |
| 25002 | 422 | 最多 2 位小数 | — | API-391 | REQ-038 异常 |
| 25003 | 422 | 与当前值相同 | — | API-391 | PG-260 交互 |
| 25004 | 422 | 该参数由技术人员按环境配置，不能在后台修改 | — | API-391 | REQ-038 规则 2、4.3 |
| 25005 | 422 | 请输入正整数 | — | API-391 | PG-260 表单校验 |
| 25404 | 404 | 参数不存在 | — | API-391 | — |
| 25409 | 409 | 参数已被修改，请刷新后重试 | `{"current_value": "15"}` | API-391 | 两名运营同时修改（并发保护，修改历史的「修改前」与确认弹窗一致） |

### 2.2 26xxx 文件
| 错误码 | HTTP | 文案 | `data` 携带 | 使用接口 | 关联 |
|---|---|---|---|---|---|
| 26001 | 422 | 仅支持 {formats} 格式的{kind_name} | `{"allowed": ["jpg", "png"], "formats": "jpg、png", "kind_name": "图片"}` | API-393 | REQ-008 异常；`CS_IMAGE` 即「仅支持 jpg、png 格式的图片」（ux-spec 5.7.7）；视频为「仅支持 mp4 格式的视频」 |
| 26002 | 422 | {kind_name}超过 {max_size}，请重新选择 | `{"max_size": "5MB", "max_mb": 5, "kind_name": "图片"}` | API-393 | `CS_IMAGE` 即「图片超过 5MB，请重新选择」（ux-spec 5.7.7）；商品图「图片超过 10MB，请重新选择」、视频「视频超过 100MB，请重新选择」（与 PRD「图片不能超过 10MB」同义） |
| 26003 | 422 | 图片短边需不小于 {min_px} 像素 | `{"min_px": 800, "width": 1200, "height": 640}` | API-393 | REQ-008 字段 |
| 26004 | 422 | 图片需为正方形，且边长不小于 {min_px} 像素 | `{"min_px": 200, "width": 300, "height": 200}` | API-393 | REQ-041 规则 1 |
| 26005 | 422 | 视频时长不能超过 {max_minutes} 分钟 | `{"max_minutes": 3, "duration_sec": 205}` | API-393 | REQ-008 字段 |
| 26006 | 422 | 不支持的上传用途 | `{"purpose": "QUALIFICATION"}` | API-393 | api.md 1.10 按端白名单 |
| 26007 | 422 | 文件无效或已过期，请重新上传 | `{"file_id": 123}` | 所有引用 `file_id` 的业务接口（G03、G04、G06、G10、G12 等） | api.md 1.10「文件不属于当前账号」 |
| 26008 | 422 | 文件已损坏或无法识别，请重新选择 | — | API-393 | 魔数可识别但无法解码 |
| 26404 | 404 | 文件不存在 | — | API-394 | 越权与不存在同码（NFR-007） |
| 26501 | 503 | 上传失败，请重试 | — | API-393 | StoragePort 失败（architecture.md 3.4 降级「单张提示原因」） |

- 超过网关上限（110MB）由 Nginx 拒绝，返回通用 41301「文件过大」。
- 25006～25399、26009～26399 等未列出的码预留。

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 关联需求 | 页面 | 迭代 |
|---|---|---|---|---|---|---|---|
| API-390 | GET | `/api/v1/ops/params` | 业务参数列表 | 运营 | REQ-038 | PG-260 | S3 |
| API-391 | PUT | `/api/v1/ops/params/{code}` | 修改业务参数 | 运营 | REQ-038（规则 1～3；AC1～AC3） | PG-260 | S3 |
| API-392 | GET | `/api/v1/ops/params/history` | 参数修改历史 | 运营 | REQ-038（规则 3；AC4） | PG-260 | S3 |
| API-393 | POST | `/api/v1/{buyer\|merchant\|ops}/files` | 上传文件 | 按端（见 4.2 用途白名单） | REQ-008/009/011/013/024/034/035/039/041 | PG-111、PG-112、PG-114、PG-213、PG-103、PG-150、PG-022、PG-123-L2、PG-042、PG-130 | 1A |
| API-394 | GET | `/api/v1/{buyer\|merchant\|ops}/files/{file_id}/content` | 下载私有文件 | 按端，签名鉴权 | NFR-007、ADR-011 | PG-114、PG-211、PG-221-L1、PG-023、PG-123、PG-042、PG-130、PG-242 / PG-243 | 1A |
| API-395 | GET | `/api/v1/common/dicts` | 公共字典 | 任意端，无需登录 | 横切（枚举中文名） | 全部前端 | 1A |
| API-396 | GET | `/api/v1/common/desktop/latest` | Windows 客户端最新版本 | 任意端，无需登录 | REQ-044（规则 1、6；AC4） | PG-060、PG-061 | S4 |
| API-397 | POST | `/api/v1/test-support/reset` | 测试辅助：重置为种子数据 | 仅 `test` profile | 测试（6.6 可测试性） | — | 1A |
| API-398 | PUT | `/api/v1/test-support/params/{code}` | 测试辅助：运行时覆盖参数 | 仅 `test` profile | 测试（C-07 分钟级参数） | — | 1A |
| API-399 | PUT | `/api/v1/test-support/guide-faults` | 测试辅助：导购故障注入 | 仅 `test` profile | REQ-017-AC3 / AC11、REQ-020 异常、REQ-021-AC7 / AC8、NFR-013 | — | 1B |
| API-400 | PUT | `/api/v1/test-support/guide-limits` | 测试辅助：导购限流与预算临时调整 | 仅 `test` profile | REQ-016-AC10、REQ-021-AC12、NFR-020 | — | 1B |
| API-401 | POST | `/api/v1/test-support/payments/notify` | 测试辅助：注入支付通知（payment.md 第 7 节） | 仅 `test` profile | REQ-028-AC3 / AC4 / AC6 / AC7 / AC9、REQ-027-AC6、REQ-042-AC7、REQ-029-AC5 | — | 1A |
| API-402 | PUT | `/api/v1/test-support/payment-channel-modes` | 测试辅助：模拟支付通道行为开关（payment.md 第 7 节） | 仅 `test` profile | REQ-029-AC4 / AC5、REQ-028-AC8、REQ-035-AC4、REQ-037-AC7、REQ-046-AC4 | — | 1A |
| API-403 | PUT | `/api/v1/test-support/logistics-modes` | 测试辅助：模拟物流行为开关（fulfillment.md 第 7 节） | 仅 `test` profile | REQ-032-AC1 / AC3 | — | 1B |

API-404～API-409 预留给后续测试辅助接口（一致性核对 2026-11-26 分配了 API-401～API-403）。

## 4. 共享结构（供其他分组引用）

### 4.1 文件对象 `FileRef`
所有返回图片、视频、凭证、资质的接口都用本结构（列表类接口为节省体积可只返回 `file_id`、`url`、`thumb_url`）。

| 字段 | 类型 | 说明 |
|---|---|---|
| `file_id` | integer | `sys_file.id` |
| `purpose` | string | 用途（database.md 5.15） |
| `visibility` | string | `PUBLIC` / `PRIVATE` |
| `url` | string | 公开文件：`/files/pub/…`（Nginx 直出，随机文件名）；私有文件：`/api/v1/{端}/files/{file_id}/content?exp={unix 秒}&sig={签名}`（见 API-394） |
| `thumb_url` | string \| null | 图片 800px 宽缩略图地址（私有文件同样带签名）；视频为 `null` |
| `thumb_small_url` | string \| null | 图片 400px 宽缩略图（列表卡片用） |
| `mime_type` | string | 识别出的 MIME：`image/jpeg`、`image/png`、`image/webp`、`video/mp4` |
| `size_bytes` | integer | 字节数 |
| `width` / `height` | integer \| null | 图片或视频的像素尺寸 |
| `duration_sec` | integer \| null | 视频时长（秒）；图片为 `null` |

### 4.2 上传用途白名单与校验规则
| 用途（`purpose`） | 允许的端 | 格式 | 大小上限 | 尺寸 / 时长 | 可见性 | 规则来源 |
|---|---|---|---|---|---|---|
| `PRODUCT_IMAGE`（商品实物图 / 商品图 / 规格图） | 商家 | jpg / png / webp | 10MB | 短边 ≥ 800px（26003） | 公开 | REQ-008、REQ-009 |
| `PRODUCT_VIDEO` | 商家 | mp4 | 100MB | ≤ 3 分钟（26005） | 公开 | REQ-008 |
| `DESCRIPTION_IMAGE` | 商家 | jpg / png / webp | 10MB | — | 公开 | REQ-008（描述配图） |
| `ARCHIVE_IMAGE` | 商家 | jpg / png / webp | 10MB | 短边 ≥ 800px | 公开 | REQ-011（规格同实物图） |
| `REFERENCE_IMAGE` | 商家 | jpg / png / webp | 10MB | — | 私有（商家本店、运营） | REQ-011 |
| `SHOP_LOGO` | 商家 | jpg / png | 2MB | 正方形且边长 ≥ 200px（26004） | 公开 | REQ-041 |
| `REJECT_EVIDENCE` | 商家 | jpg / png | 10MB | — | 私有（买家本人、本店、运营） | REQ-035 |
| `CS_IMAGE` | 买家、商家 | jpg / png | 5MB | — | 私有（会话双方；对方查看经 cs.md API-177 / API-187，见 API-394） | REQ-024 规则 3（双方都可发图片）；错误文案按 ux-spec 5.7.7；「每次最多发送 3 张图片」由 G06 发送接口校验 |
| `QUALIFICATION` | 商家（**申请人可用**） | jpg / png | 10MB | — | 私有（申请人本人、运营） | REQ-039 |
| `WORKS_IMAGE` | 商家（**申请人可用**） | jpg / png | 10MB | — | 私有（申请人本人、运营） | REQ-039、PG-103（C-Q4） |
| `AFTERSALE_EVIDENCE` | 买家 | jpg / png | 10MB | — | 私有（买家本人、本店、运营） | REQ-034 |
| `KNOWLEDGE_IMAGE` | 运营 | jpg / png / webp | 10MB | — | 公开 | REQ-013 |

- 申请人（入驻未通过）只能使用 `QUALIFICATION`、`WORKS_IMAGE`；申请人身份调用其他用途返回 40302（api.md 1.2「申请人可用」）。已开通店铺的商家仍可上传这两种用途（无业务引用时 24 小时后清理）。
- 张数上限（实物图 3–15、档案配图 ≤ 9、凭证 ≤ 6、客服每次 ≤ 3 等）由**引用方业务接口**校验，上传接口不计张数。

---

### 4.3 操作记录 `OperationRecord`（全部分组的「操作记录 / 处理记录」统一使用，2026-11-26 一致性核对新增）
数据来自 `sys_operation_log`（database.md 4.48、5.17），部分条目可由状态字段派生（如结算「冻结期满 · 保持待结算」）。响应字段名统一为 `operation_records`（数组，时间倒序）。

| 字段 | 类型 | 说明 |
|---|---|---|
| `occurred_at` | string | 时刻 |
| `operator_type` | string | `BUYER` / `MERCHANT` / `OPS` / `SYSTEM`（database.md 5.1） |
| `operator_name` | string \| null | 买家昵称 / 店铺名（审核通过前为申请的店铺名）/ 运营账号；`SYSTEM` 为 null；买家视图中运营为 null（前端显示「平台」） |
| `action` | string | 动作编码（database.md 5.17） |
| `action_label` | string | 动作中文名（服务端按 database.md 5.17「含义」列映射，便于后台直接展示） |
| `note` | string \| null | 说明：原因、修改前 → 修改后、不符要点、批次号等（已按视图脱敏） |

前端按 ux-spec 6.17 渲染操作人：「买家（{昵称}）」「申请人（{店铺名}）」「{店铺名}」「运营管理员（{账号}）」「系统」。

## 5. 接口详情

### API-390 业务参数列表
- **方法与路径**：`GET /api/v1/ops/params`
- **关联需求**：REQ-038；PRD 4.3
- **关联页面**：PG-260（参数表）
- **权限**：运营
- **请求参数**：无
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `items[]` | array（object） | 按 P-01、P-02 … P-18 的顺序 |
  | `items[].code` | string | `P-01` … `P-18` |
  | `items[].name` | string | 参数名（「支付时限」「佣金比例」…） |
  | `items[].param_value` | string \| null | 当前值：时长类为分钟数（如 `"30"`）；佣金为百分数（`"5.00"`）；P-09 为笔数；P-07 为 `null`（随 P-03）；P-10～P-18 为 `null`，见 `value_text` |
  | `items[].unit` | string \| null | 取 `sys_param.unit` 的库内取值：`分钟` / `%` / `笔`；技术参数为 `null` |
  | `items[].value_scale` | integer \| null | 允许的小数位：P-08 为 2，其余 0 |
  | `items[].value_text` | string | 展示文字：如「30 分钟」「10 天」「5%」「5 笔」「等于 P-03（7 天）」「6 位数字；有效期 5 分钟；重发间隔 60 秒；每个手机号每天最多 10 次」「演示环境 200 元 / 月」 |
  | `items[].min_value` / `items[].max_value` | string \| null | 可调范围（与 `unit` 同单位）；只对可修改参数给出 |
  | `items[].range_text` | string \| null | 「1–120 分钟」「1 分钟–30 天」「0%–30%」「1–20 笔」 |
  | `items[].effect_rule` | string | 「只影响之后新开始的计时」/「只影响之后支付成功的订单」/「由技术人员按环境配置」 |
  | `items[].is_ops_editable` | boolean | P-01～P-06、P-08、P-09 为 `true`（Sprint 3 起） |
  | `items[].updated_at` | string \| null | 最近修改时刻 |

- **响应示例**（节选）：
  ```json
  {"code": 0, "message": "ok", "data": {"items": [
    {"code": "P-01", "name": "支付时限", "param_value": "30", "unit": "分钟", "value_scale": 0, "value_text": "30 分钟", "min_value": "1", "max_value": "120", "range_text": "1–120 分钟", "effect_rule": "只影响之后新开始的计时", "is_ops_editable": true, "updated_at": null},
    {"code": "P-07", "name": "结算冻结期", "param_value": null, "unit": null, "value_scale": null, "value_text": "等于 P-03（7 天）", "min_value": null, "max_value": null, "range_text": null, "effect_rule": "与售后申请期限相同，不单独配置", "is_ops_editable": false, "updated_at": null},
    {"code": "P-08", "name": "佣金比例", "param_value": "5.00", "unit": "%", "value_scale": 2, "value_text": "5%", "min_value": "0.00", "max_value": "30.00", "range_text": "0%–30%", "effect_rule": "只影响之后支付成功的订单", "is_ops_editable": true, "updated_at": null}
  ]}, "request_id": "…", "server_time": "…"}
  ```
- **副作用**：无。
- **错误码**：40101、40102

### API-391 修改业务参数
- **方法与路径**：`PUT /api/v1/ops/params/{code}`
- **关联需求**：REQ-038（规则 1、2、3；AC1、AC2、AC3）
- **关联页面**：PG-260（行内编辑 → 确认弹窗「30 分钟 → 15 分钟」→ 调用）
- **权限**：运营
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `code` | path | string | 是 | 存在于 P-01～P-18（25404）；可修改白名单 P-01～P-06、P-08、P-09（25004） | 参数编码 |
  | `param_value` | body | string | 是 | 时长类、P-09：正整数（25005）；P-08：`^\d{1,2}(\.\d{1,2})?$`，超过 2 位小数 25002；范围见下 | 新值（时长类为分钟数；前端把「小时 / 天」换算为分钟后提交） |
  | `previous_value` | body | string | 是 | — | 确认弹窗上显示的「修改前」值；与库中当前值不一致时 25409 |

  可调范围（PRD 4.3，单位分钟）：P-01 1–120；P-02 1–43200；P-03 1–43200；P-04 1–10080；P-05 1–21600；P-06 1–21600；P-08 0.00–30.00；P-09 1–20。

- **请求示例**：`{"param_value": "15", "previous_value": "30"}`
- **响应字段**：修改后的参数项（结构同 API-390 `items[]`）。
- **校验顺序**：编码存在（25404）→ 可修改（25004）→ 值格式（25005 / 25002）→ 范围（25001，`data` 给出 `range_text`；例：佣金 35 → 「佣金比例需在 0%–30% 之间」，AC3）→ 与当前值相同（25003）→ 条件更新 `WHERE code=? AND param_value=previous_value`，影响 0 行 → 25409 → 写操作日志。任何一项不通过都不修改、不留痕。
- **幂等**：条件更新；同一请求重放时库中值已等于 `param_value`，返回 25409（`data.current_value` 即新值），前端刷新后显示已生效。
- **副作用**：更新 `sys_param`；删除 Redis 参数缓存；同一事务写 `sys_operation_log`（`action=PARAM_UPDATE`，对象类型 `PARAM`、`target_id` = `sys_param.id`、参数编码写入前后值 JSON（database.md 5.17），修改前后值 JSON，操作人「运营管理员（{账号}）」）。**不回溯**：已写入的 `pay_deadline`、`auto_confirm_at`、售后各截止时刻与订单佣金比例快照不变（REQ-038-AC1、AC2）。无事件。
- **错误码**：40001、25001、25002、25003、25004、25005、25404、25409

### API-392 参数修改历史
- **方法与路径**：`GET /api/v1/ops/params/history`
- **关联需求**：REQ-038（规则 3；AC4）；NFR-014
- **关联页面**：PG-260「修改历史」
- **权限**：运营
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `code` | query | string | 否 | P-01～P-18 | 只看某个参数 |
  | `page` / `page_size` | query | integer | 否 | api.md 1.5，默认 20 | 分页 |

- **响应字段**：分页结构（api.md 1.5），`items[]`：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `occurred_at` | string | 修改时刻（与 OperationRecord 同名） |
  | `operator_name` | string | 「运营管理员（admin）」（ux-spec 6.17） |
  | `code` / `name` | string | 参数编码与名称 |
  | `before_value` / `after_value` | string | 修改前后的值（与 `unit` 同单位） |
  | `before_text` / `after_text` | string | 展示文字，如「30 分钟」→「15 分钟」 |

  按修改时刻倒序。
- **副作用**：无。
- **错误码**：40001、40101

### API-393 上传文件
- **方法与路径**：`POST /api/v1/buyer/files`、`POST /api/v1/merchant/files`、`POST /api/v1/ops/files`（三端同一契约，按端白名单区分）
- **说明**：一个请求一个文件；前端多图上传时逐张调用，单张失败只影响该张（ux-spec 6.14）。
- **关联需求**：REQ-008、REQ-009、REQ-011、REQ-013、REQ-024、REQ-034、REQ-035、REQ-039、REQ-041
- **关联页面**：PG-111、PG-112、PG-114、PG-213、PG-103、PG-150、PG-022、PG-123-L2、PG-042-L2、PG-130
- **权限**：买家 / 商家（含**申请人可用**，仅限 4.2 所列用途）/ 运营；商家冻结不限制上传（引用文件的业务写操作另有冻结限制）
- **请求参数**（`multipart/form-data`）：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `file` | form | file | 是 | 按 4.2：格式（魔数）、大小、尺寸、时长 | 单个文件 |
  | `purpose` | form | string | 是 | database.md 5.15 编码；不在本端白名单 → 26006 | 用途 |

- **响应字段**：FileRef（4.1）
- **响应示例**：
  ```json
  {"code": 0, "message": "ok", "data": {"file_id": 123, "purpose": "PRODUCT_IMAGE", "visibility": "PUBLIC", "url": "/files/pub/2026/11/7f3a9c1e5b.jpg", "thumb_url": "/files/pub/2026/11/7f3a9c1e5b_800.webp", "thumb_small_url": "/files/pub/2026/11/7f3a9c1e5b_400.webp", "mime_type": "image/jpeg", "size_bytes": 2345678, "width": 1600, "height": 1200, "duration_sec": null}, "request_id": "…", "server_time": "…"}
  ```
- **校验顺序**：端与身份 → `purpose` 白名单（26006；申请人用其他用途 40302）→ 大小（26002）→ 魔数识别格式（26001）→ 解码读取宽高 / 时长（26008）→ 尺寸（26003 / 26004）/ 时长（26005）→ 写存储（26501）→ 插入 `sys_file`。
- **幂等**：不做；重复上传产生两个文件，未引用的 24 小时后清理。
- **副作用**：经 `StoragePort.put` 写入公开或私有目录；生成缩略图；插入 `sys_file`（上传者类型与 ID、用途、可见性、MIME、大小、宽高、时长、SHA-256、缩略图键）。无事件。
- **错误码**：40001、40101、40302、41301、26001、26002、26003、26004、26005、26006、26008、26501

### API-394 下载私有文件
- **方法与路径**：`GET /api/v1/buyer/files/{file_id}/content`、`GET /api/v1/merchant/files/{file_id}/content`、`GET /api/v1/ops/files/{file_id}/content`
- **说明**：私有文件（参考依据图片、资质、作品图、售后凭证、拒绝凭证、客服图片）只经本接口下载。**鉴权方式**：返回私有文件的业务接口（已完成归属校验，如售后详情只返回本人 / 本店的售后单）在 `FileRef.url` 中附带短期签名；本接口校验签名与当前会话，不再反查业务归属，避免 system 模块依赖上层模块。
- **关联需求**：NFR-007；ADR-011
- **关联页面**：PG-114、PG-211、PG-221-L1、PG-103、PG-023、PG-123、PG-042、PG-130、PG-243 等展示私有图片的页面
- **权限**：对应端已登录；满足以下任一条件
  1. 当前账号就是该文件的上传者（本人上传后预览，不需签名）；
  2. 签名有效：`sig = HMAC-SHA256(服务端密钥, file_id | 端 | 账号 ID | exp)`，`exp` 未过期（签发后 2 小时），且签名中的端与账号 = 当前会话。

  例外：`CS_IMAGE` 的会话对方不使用签名地址，由 G06 的客服图片接口（cs.md API-177 买家端 / API-187 商家端）按会话归属鉴权后输出；本接口对 `CS_IMAGE` 只认上传者。
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `file_id` | path | integer | 是 | — | 文件 ID |
  | `exp` | query | integer | 条件必填 | unix 秒 | 非上传者访问时必填 |
  | `sig` | query | string | 条件必填 | base64url | 同上 |
  | `variant` | query | string | 否 | `ORIGINAL`（默认）/ `THUMB_800` / `THUMB_400` | 取原图或缩略图 |

- **响应**：成功时直接返回文件流（`Content-Type` 为文件 MIME，`Cache-Control: private, max-age=3600`，`Content-Disposition: inline`）；失败时返回统一 JSON。
- **校验顺序**：会话 → 文件存在且为私有（公开文件不经本接口，按不存在处理）→ 上传者或签名校验 → 输出。任何一项不满足都返回 26404（与不存在相同，NFR-007）。签名过期同样 26404，前端刷新所在页面重新获取地址。
- **副作用**：无。
- **错误码**：40101、26404

### API-395 公共字典
- **方法与路径**：`GET /api/v1/common/dicts`
- **说明**：返回枚举编码与中文名（database.md 第 5 节），后端 `ErrorCode` / 枚举类是唯一来源；前端 shared 包内置同一份作离线兜底，启动时可用本接口校对。
- **关联需求**：横切（api.md 1.4、database.md 1.4「展示文字由前端按字典映射」）
- **关联页面**：全部前端
- **权限**：任意端，无需登录
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `types` | query | string | 否 | 逗号分隔，取值见下；不在白名单 40001 | 不传返回全部 |

  支持的字典类型：`PRODUCT_CATEGORY`（类目，5.3）、`PRODUCT_TYPE`、`PRODUCT_STATUS`、`STONE_TYPE`、`DRAINAGE_TYPE`、`ARCHIVE_VERSION_STATUS`、`ARCHIVE_CHECKPOINT`（审核要点 a～f 及全文）、`KNOWLEDGE_CATEGORY`（9 类，按展示顺序）、`KNOWLEDGE_ENTRY_STATUS`、`KNOWLEDGE_SOURCE_TYPE`、`SHOP_STATUS`、`APPLICATION_STATUS`、`ENTITY_TYPE`、`EXPRESS_COMPANY`、`ORDER_STATUS`、`CANCEL_REASON`（含三端展示文字）、`AFTERSALE_TYPE`、`AFTERSALE_STATUS`、`AFTERSALE_REASON`、`SETTLEMENT_STATUS`、`PAY_CHANNEL`、`RETURN_BACK_REASON`、`NOTICE_EVENT_TYPE`、`FEEDBACK_REASON`。
- **响应字段**：`{ "dicts": { "<类型>": [ { "code": "INKSTONE", "label": "砚台", "sort": 1, "extra": {} } ] } }`；`extra` 放附加展示文字（如取消原因的 `buyer_label` / `merchant_label`、审核要点的 `full_text`、石种的 `allowed_categories`）。
- **缓存**：`Cache-Control: public, max-age=3600`。
- **错误码**：40001

### API-396 Windows 客户端最新版本
- **方法与路径**：`GET /api/v1/common/desktop/latest`
- **说明**：客户端启动时检测新版本（REQ-044 规则 6），下载页显示版本信息（PG-060）。数据来自技术配置（`inkstone.desktop.*` + `INKSTONE_PUBLIC_BASE_URL`），不落库；发布新安装包时由运维更新配置（P7）。
- **关联需求**：REQ-044（规则 1、6；AC4）
- **关联页面**：PG-060、PG-061（新版本弹窗）
- **权限**：任意端，无需登录（客户端启动时可能尚未登录）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `current_version` | query | string | 否 | 语义化版本 `^\d+\.\d+\.\d+$` | 客户端当前版本；带上时服务端计算 `has_update` |

- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `version` | string | 最新版本号，如 `1.1.0` |
  | `released_at` | string | 发布时刻 |
  | `release_notes` | array（string） | 更新说明（逐条） |
  | `download_page_url` | string | 下载页（PG-060）完整地址，客户端「下载」在系统浏览器中打开 |
  | `package_url` | string | 安装包下载地址（`/files/pub/desktop/…exe`） |
  | `package_name` / `package_size` | string / integer | 安装包文件名与字节数 |
  | `package_sha256` | string | 安装包摘要 |
  | `min_os` | string | 「Windows 10 / 11 64 位」 |
  | `has_update` | boolean \| null | 传了 `current_version` 时返回是否有更新，否则 `null` |

- **响应示例**：`{"code": 0, "message": "ok", "data": {"version": "1.1.0", "released_at": "2026-12-20T10:00:00+08:00", "release_notes": ["修复若干问题"], "download_page_url": "https://xxxx.cpolar.top/client-download", "package_url": "/files/pub/desktop/inkstone-mall-setup-1.1.0-x64.exe", "package_name": "inkstone-mall-setup-1.1.0-x64.exe", "package_size": 98765432, "package_sha256": "…", "min_os": "Windows 10 / 11 64 位", "has_update": true}, …}`
- **降级**：接口失败时客户端不弹窗、不提示（REQ-044 异常与边界「版本检测失败」）。
- **错误码**：40001

### API-397 测试辅助：重置为种子数据
- **方法与路径**：`POST /api/v1/test-support/reset`
- **说明**：**仅 `test` profile 注册该路由**，演示与开发环境不存在（api.md 1.2）。清空业务数据后重新导入种子，供接口 / E2E 用例在固定数据上执行。
- **关联需求**：测试（architecture.md 6.6）
- **权限**：测试工具；令牌校验见 1 节（TL-B03）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `dataset` | body | string | 否 | `BASE` / `DEMO`（默认） | `BASE` 只执行 base 种子（参数、行政区划、运营账号）；`DEMO` 在 base 之后再执行 demo 种子 |

- **重置步骤**（TL-A09，按顺序执行；任一步失败即中止，返回 50000，`data.failed_step` 给出步骤号与错误摘要）：
  1. 暂停本实例的扫描器与事务外发表投递器（测试环境只部署 1 个实例），等待进行中的批次结束；
  2. 清空业务表：对 database.md 第 3 节全部 51 张表执行 `TRUNCATE`（含禁删表——仅测试库；不动 `flyway_schema_history`）；
  3. 执行 `db/seed/base` 种子；`dataset=DEMO` 时再执行 `db/seed/demo` 种子。与部署使用同一套种子脚本，任何违反 CHECK / 唯一约束的行都使本步失败、不得静默跳过（种子写法以 database.md 第 8 节修订为准）；运营与预置商家密码按环境变量写入哈希；
  4. 清空 Redis 中本环境的键：`SCAN MATCH ink:test:*` 分批 `UNLINK`（仅测试辅助允许，业务路径仍禁止 SCAN，architecture.md 3.9.4）；
  5. 清除进程内状态：参数覆盖（API-398）、导购故障与限流覆盖（API-399 / API-400）、模拟支付与物流开关（API-402 / API-403）恢复默认；参数与字典缓存失效；知识库可见快照全量重建；
  6. 清空 RabbitMQ 测试虚拟主机 `/inkstone-test` 中全部队列与死信队列的消息；
  7. 恢复扫描器与投递器。
- **响应字段**：`{ "dataset": "DEMO", "reset_at": "…", "duration_ms": 1830 }`
- **错误码**：40001、50000；令牌不符 → HTTP 404（无响应体）

### API-398 测试辅助：运行时覆盖参数
- **方法与路径**：`PUT /api/v1/test-support/params/{code}`
- **说明**：仅 `test` profile。允许把 P-01～P-18（含技术参数 P-10～P-18）在运行时设为任意正值（如 P-02 设为 2 分钟、P-11 锁定时长设为 1 分钟），用于执行定时类验收标准（C-07）。**不写操作日志**，不受 25001 范围限制。
- **权限**：测试工具；令牌校验见 1 节
- **请求参数**：`code`（path，P-01～P-18）；body `{ "param_value": "2" }`（string，时长类为分钟）
- **响应字段**：`{ "code": "P-02", "param_value": "2" }`
- **副作用**：P-01～P-09 更新 `sys_param` 并删缓存；P-10～P-18 写入进程内覆盖值（多实例时测试环境只部署 1 个实例）。
- **错误码**：40001；令牌不符 → HTTP 404（无响应体）

### API-399 测试辅助：导购故障注入（1B）
- **方法与路径**：`PUT /api/v1/test-support/guide-faults`
- **说明**：仅 `test` profile。在测试环境模拟导购依赖的外部能力或数据查询失败，用于执行降级类验收（guide.md「请 A1 配合」）。注入状态保存在进程内（测试环境只部署 1 个实例），API-397 重置或本接口传全部 `NONE` / `false` 时清除；对买家与游客的全部导购请求生效。只影响导购编排中的调用，不影响下单、详情页等其他功能（NFR-013 验收即依赖这一点）。
- **关联需求**：REQ-021-AC7（模型超时 / 不可用 →「导购暂时繁忙」）、REQ-021-AC8（知识库检索失败 →「文化资料暂时无法获取」）、REQ-017-AC3 / AC11（商品实时数据查询失败）、REQ-020 异常与边界（订单数据查询失败）、REQ-016-AC10（导购繁忙时其他功能可用）
- **权限**：测试工具；令牌校验见 1 节
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `model` | body | string | 否 | `NONE`（默认）/ `TIMEOUT` / `UNAVAILABLE` | `TIMEOUT`：`ChatModelPort` 调用挂起直至超过 P-13；`UNAVAILABLE`：立即抛出不可用。同时作用于意图模型与生成模型 |
  | `product_query_fail` | body | boolean | 否 | 默认 `false` | 导购装配商品实时数据时抛出查询失败 |
  | `order_query_fail` | body | boolean | 否 | 默认 `false` | 导购装配订单 / 售后 / 物流数据时抛出查询失败 |
  | `kb_search_fail` | body | boolean | 否 | 默认 `false` | 知识检索抛出失败（不调用模型） |
  | `ttl_minutes` | body | integer | 否 | 1–120，默认 30 | 注入自动失效时间，防止遗留影响后续用例 |

- **响应字段**：当前生效的注入状态 `{ "model", "product_query_fail", "order_query_fail", "kb_search_fail", "expires_at" }`
- **副作用**：只改进程内注入开关；不写库、不留痕。
- **错误码**：40001；令牌不符 → HTTP 404（无响应体）

### API-400 测试辅助：导购限流与预算临时调整（1B）
- **方法与路径**：`PUT /api/v1/test-support/guide-limits`
- **说明**：仅 `test` profile。临时覆盖 P-12 的三级限流上限与 P-18 月度预算（技术配置），到期或 API-397 重置后恢复配置值。
- **关联需求**：REQ-016-AC10（全站上限临时改为 20 条 / 分）、REQ-021-AC12（P-18 临时设为当月已用金额 → 「导购暂时繁忙」）、NFR-020
- **权限**：测试工具；令牌校验见 1 节
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `site_per_minute` | body | integer \| null | 否 | 1–10000 | 全站每分钟上限 |
  | `ip_per_minute` | body | integer \| null | 否 | 1–10000 | 每 IP 每分钟上限 |
  | `user_per_minute` | body | integer \| null | 否 | 1–1000 | 每用户（游客按游客键）每分钟上限 |
  | `monthly_budget` | body | string \| null | 否 | 金额格式（api.md 1.7） | P-18 月度预算（元） |
  | `budget_equals_used` | body | boolean | 否 | 默认 `false`；为 `true` 时忽略 `monthly_budget` | 把 P-18 设为当月已用金额（`gd_llm_call` 汇总），下一次提问即触发预算拦截 |
  | `ttl_minutes` | body | integer | 否 | 1–120，默认 30 | 覆盖自动失效时间 |

  传 `null` 的项恢复为配置值。
- **响应字段**：`{ "site_per_minute", "ip_per_minute", "user_per_minute", "monthly_budget", "used_this_month", "expires_at" }`（均为当前生效值）
- **副作用**：覆盖进程内限流门限与预算；同时清除 Redis 中该环境导购限流计数与预算汇总缓存（`ink:test:guide:*`），使新门限立即生效；不写库、不留痕。
- **错误码**：40001；令牌不符 → HTTP 404（无响应体）

### API-401 测试辅助：注入支付通知
- **方法与路径**：`POST /api/v1/test-support/payments/notify`（仅 `test` profile 注册）
- **权限**：测试工具；令牌校验见 1 节（TL-B03）
- **说明**：以模拟渠道的通知结构构造一条到账通知，进入与真实回调相同的统一处理入口（payment.md 6.1），用于重复通知、晚到、金额不一致、重复付款等场景。
- **请求参数**（body）：`pay_no`（string，必填）；`amount`（金额字符串，必填，可与应付金额不同）；`channel_trade_no`（string，选填，缺省生成新号；传入已用过的值可测重复通知）。
- **响应字段**：`handle_result`（database.md 5.10：`APPLIED` / `DUPLICATE` / `RETURN_BACK`）、`return_no`（转退回时）。
- **错误码**：40001、19404；令牌不符 → HTTP 404（无响应体）

### API-402 测试辅助：模拟支付通道行为开关
- **方法与路径**：`PUT /api/v1/test-support/payment-channel-modes`（仅 `test` profile）
- **权限**：测试工具；令牌校验见 1 节（TL-B03）
- **请求参数**（body，均选填，只改传入项）：`notify_mode`（`DELIVER` / `INTERCEPT`：成功后只记通道侧已付款、不送达通知）、`query_mode`（`NORMAL` / `TIMEOUT`）、`refund_mode`（`SUCCESS` / `FAIL`）、`sandbox_create_mode`（`NORMAL` / `UNAVAILABLE`）。非白名单值 → 40001。
- **响应字段**：当前全部开关值。开关存于 Redis（`ink:test:paymock:modes`），不可用时进程内保存；`reset`（API-397）恢复默认值。
- **错误码**：40001；令牌不符 → HTTP 404（无响应体）

### API-403 测试辅助：模拟物流行为开关
- **方法与路径**：`PUT /api/v1/test-support/logistics-modes`（仅 `test` profile）
- **权限**：测试工具；令牌校验见 1 节（TL-B03）
- **请求参数**（body）：`query_mode`（`NORMAL` / `UNAVAILABLE`）。节点间隔仍由配置 `inkstone.logistics.mock.node-interval` 设置（可到秒级）。
- **响应字段**：当前开关值；`reset`（API-397）恢复 `NORMAL`。
- **错误码**：40001；令牌不符 → HTTP 404（无响应体）

## 6. 覆盖检查
| 需求 / 验收标准 | 承载接口 |
|---|---|
| REQ-038-AC1（佣金只影响之后支付的订单） | API-391（只改参数）+ G08 支付成功时写比例快照（A2） |
| REQ-038-AC2（P-01 只影响新订单） | API-391 + G07 提交订单时写 `pay_deadline`（A2） |
| REQ-038-AC3（35% 提示范围） | API-391（25001） |
| REQ-038-AC4（修改历史） | API-392 |
| REQ-044 规则 1、6；AC4 | API-396 |
| 文件上传（REQ-008/009/011/013/024/034/035/039/041 共用） | API-393、API-394 |
| 导购降级与限流类验收的测试准备（A3 配合事项） | API-399、API-400 |
| PG-062 客户端设置（通知开关） | 客户端本地设置，不经接口（database.md 5.14「只在客户端本地设置」）；账号与保持登录信息见 G01 API-007 |
