# 接口设计 — 砚台文化电商平台（暂名，项目目录 inkstone-mall）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.11 |
| 状态 | 已评审 |
| 负责角色 | 架构师 |
| 依据 | PRD V1.4（含 CHG-001～CHG-004）、交互说明 V1.1、概要设计 architecture.md V0.5、数据库设计 database.md V0.5、技术评审记录 reviews/design-review-v0.4.md、用户 2026-11-25 选型决策、用户 2026-11-26 决策、设计澄清 PRE-10（test-cases.md 9.2 B 类）、设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07）、设计澄清（CR-T-004）、设计澄清（T-005 开发）、设计澄清（CR-T-006）、设计澄清（CR-T-132 遗留）；设计澄清（T-009 开发 / CR-T-009 第 1 轮）、设计澄清（T-010 开发） |
| 更新日期 | 2026-12-16 |

> 本文是前后端的**唯一契约**的总纲。**第一部分（本次）**定下通用约定、错误码规则与通用错误码、接口分组目录（编号段、路径前缀、分册文件）。**第二部分**由三个接口包按第 4 节分组并行编写分册 `docs/03-design/api/<分组英文名>.md`，并补齐第 3 节接口总清单。分册必须遵守第 1、2 节；分组的编号段只能在本组内使用，未用完的编号保留，不跨组借用。

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-25 | 第一部分（总纲）：通用约定 15 项（风格、端与路径、认证与三端会话、统一响应、分页、时间、金额、幂等、校验顺序、文件上传、WebSocket、SSE、脱敏与越权、限流、分册写法）；错误码结构与通用错误码、按模块分段规则与预留码；15 个接口分组目录 | 架构师 | CHG-002（取消原因与售后原因的服务端白名单、校验顺序、新增错误码已预留） |
| V0.2 | 2026-11-25 | 按用户 2026-11-25 选型决策修订：(1) 1.2 / 1.3 写明演示 / 测试环境统一经 cpolar 穿透地址访问，回调地址由 `INKSTONE_PUBLIC_BASE_URL` 生成；Q-08 会话时长确认；(2) 1.8 幂等键改存 Redis，新增通用码 40902「请求正在处理中」，写明 Redis 不可用时的兜底；(3) 1.11 WebSocket 跨实例经 Redis Pub/Sub 分发、站内消息先经 RabbitMQ 落库再推送；(4) 1.14 限流改为 Redis 滑动窗口并写明降级；(5) 1.15 分册「副作用」须列出事务内发布的事件类型（database.md 5.19）；(6) 第 4 节：G14 另负责通知类事件载荷与文案模板，G08 负责 `refund.requested` 载荷 | 架构师 | — |
| V0.3 | 2026-11-26 | 第二部分一致性收尾：(1) 第 3 节补全接口总清单（201 个，其中业务接口 194 个、测试辅助 7 个；新分配 API-401～API-403）；第 4 节补「编号使用情况」；(2) 合并各接口包的框架变更建议：1.5 列表允许 `summary`；1.8 / 1.9 写明幂等键占位规则；1.10 补签名下载、文件引用校验 26007、客服图片例外；1.11 补 `connected` / `pong` / `cs.workbench.state` 与关闭码；1.12 / 1.14 写明导购限流用业务码 15001 / 15002（HTTP 422）而非 42901，以及 15002 与 15501 同文案不同码的理由；1.15 操作记录统一为 `OperationRecord`；(3) 全量核对错误码（无重号，预留码 18001 / 21001 / 21002 / 40902 未改号）、事件类型（与 database.md 5.19 一致）、动作编码（与 5.17 对齐）| 架构师 | — |
| V0.4 | 2026-11-28 | 处理技术评审意见（design-review-v0.4）：(1) TL-A11（用户决策：接受并缓解）：三端 Cookie Path 收窄到各自接口前缀，WebSocket 端点移到 `/api/v1/buyer/ws`、`/api/v1/merchant/ws`（API-380 / 381 路径随之变更），Nginx 只代理必要路径；(2) TL-B03：`/test-support/**` 统一校验 `X-Test-Support-Token`，不符返回 HTTP 404 无响应体；(3) TL-B15：1.4 规定 JSON 类型名、`ShopBrief`、主键写 `<资源>_id`；TL-B04：接口字段与列名同名；(4) TL-B14：1.5 增加游标分页；(5) TL-B09：1.8 / 1.9 写明幂等占位可前置；1.8 幂等表补 API-237 并写明各场景接口编号；(6) TL-B13：2.1 写明 MM404、模块内其他资源不存在（MM401～MM408）与 40401 的口径；TL-B19：补 422 / 409 判定口径（不改号）；(7) TL-B20：1.11 表格缩进修正、1.14 写明验证码与登录锁定的错误码、2.3 中 13404 文案与 culture.md 一致；(8) TL-B06 / B07：模拟支付截止后按已到期拒绝，19410 文案「支付时间已到」登记于 2.4 | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-11-28 | CHG-003 联动（已批准）：第 3 节接口总清单「关联需求」同步分册——API-070 补 REQ-043 规则 1（新增可选参数 `product_id` 按商品定位，product.md V1.1）；API-351 补 REQ-043 异常与边界（新增响应字段 `shop_status`）；API-352 / 353 / 356 / 357 回指 REQ-043（规则 1、异常与边界；AC4～AC7）；API-376 补 AC4、AC6。接口数量不变（201 个），无新错误码 | 架构师 | CHG-003 |
| V1.2 | 2026-12-03 | 设计澄清 PRE-10（测试工具缺口）：第 3 节新增测试辅助接口 API-404 可推进时钟、API-405 模拟短信行为开关、API-406 通用 IP 限流临时调整（共 204 个，测试辅助 10 个）；API-401 / API-402 关联需求同步分册（`DUPLICATE` 响应取值、`mock_create_mode`）；1.2 登记测试请求头 `X-Test-Client-IP`；1.14 写明通用限流在 test 环境的调整方式；4.1 G15 编号使用情况更新（保留 API-407～409）。无新错误码 | 架构师 | 设计澄清 PRE-10 |
| V1.3 | 2026-12-03 | CHG-004 联动（已批准，PRD V1.4；**接口数量不变（204 个），无新错误码**，接口契约只做加法）：第 3 节接口总清单「关联需求」回指 PRD V1.4 新增 / 修改的 AC——API-142（REQ-017-AC12、REQ-018-AC9、REQ-019-AC7、REQ-021-AC2 / AC7；guide.md V1.2）、API-190 / 192 / 193 / 195（REQ-025 规则 5、异常与边界、AC5 / AC6；trade.md V1.1：API-192 新增响应字段 `cap_reason`，购物车按条目 SKU 判定售罄、库存为 0 的 SKU 返回 17004）、API-202（REQ-033-AC5、NFR-018；trade.md V1.1：截止后按 `AUTO_CONFIRMED` 完成，18413 `data` 增加 `complete_method`）、API-231（REQ-027-AC6 前置、REQ-046-AC6；payment.md V1.2） | 架构师 | CHG-004 |
| V1.4 | 2026-12-05 | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07；**接口数量不变（204 个），无新错误码**，不改任何接口的成功响应）：(1) 1.3 `Origin` 校验口径定稿（适用范围、缺失时看 `Referer`、二者都缺放行、按 profile 的允许清单，dev 含 `localhost:5173～5175`）；(2) 1.4 新增「失败响应的 `data`」规则（键 snake_case、文案占位符名 = 键名、40001 不带 `data`）与「字段级错误码」取值集合（`REQUIRED` / `LENGTH` / `INVALID_ENUM` / `INVALID` + 分册专用码），前端不依赖字段码；(3) 1.7 请求金额必须是 JSON 字符串；(4) 2.2 新增框架层错误归类（请求体字段类型错误 → 40001 + 字段；JSON 语法错误 → 40002；405 → 40401 / 404；应用内上传超限 → 41301；网关生成的 41301 / 50301）；(5) 新增 2.5 失败响应 `data` 键目录与示例；account.md 10001 文案占位符改名为 `{retry_after_seconds}`（文案不变） | 架构师 | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07） |
| V1.5 | 2026-12-05 | 设计澄清 RQ-15（test-cases.md 9.8、TC-166；无新错误码，接口数量不变）：2.5 补登 25409 `current_value`、26007 `file_id`，写明 26006 不带 `data`；全量核对各分册失败 `data` 与 2.5 一一对应（另更正 trade.md API-197 18004 失败示例多写的 `sku_id`） | 架构师 | 设计澄清 RQ-15 |
| V1.6 | 2026-12-07 | 设计澄清（CR-T-004；**接口数量不变（204 个），无新错误码，不改任何字段**）：1.7 写明查询参数金额只以普通查询参数传递、未登录时先返回 40101；新增「非 2 位小数的例外」——例外字段在本节登记（目前只有 `cost_amount`，6 位小数，api/guide.md 运营导购记录 `trace`），其余数值字段不会出现多于 2 位的小数（后端实现见 coding-standards.md 6-8） | 架构师 | 设计澄清（CR-T-004） |
| V1.7 | 2026-12-08 | 设计澄清（T-005 开发；**接口数量不变（204 个），无新错误码，不改任何接口字段**）：(1) 1.4 新增「响应不是统一结构时（前端）」：断网 / 连接失败、响应体不是 JSON 或缺少 `code` / `message` 时，前端 shared 按 50301 处理并标记 `is_network_error`、`http_status`（未到达服务端为 0），主动取消（`AbortError`）原样抛出；不触发登录处理、不校准服务器时钟、写操作不自动重试；(2) 1.8 新增「`Idempotency-Key` 的发送与接收范围」：只对声明了该请求头的 5 个接口（API-148 / 231 / 237 / 271 / 303）发送，由调用方显式传入，shared 客户端不自动生成；同一次操作的重发沿用同一个键；后端只在这 5 个接口读取与校验该头，其他接口一律忽略（不得返回 40001）；(3) 2.5 17004 `invalid_reason` 类型更正为「string 枚举 \| null」（`state = LOCKED` 时为 `null`，与 trade.md 4.6 一致） | 架构师 | 设计澄清（T-005 开发） |
| V1.8 | 2026-12-08 | 设计澄清（CR-T-006；**接口数量不变（204 个），无新错误码，不改任何接口字段**）：(1) 1.8「处理中」占位的有效期与首次结果的保存期分开——占位 **60 秒**（与网关读超时一致），首次结果 **10 分钟**；业务成功后首次结果写不进去（序列化失败、Redis 中断）时尽力删除占位，删不掉由 60 秒过期兜底，之后同键重发按新请求执行、由业务约束兜底（与 Redis 不可用同口径）；同一个键连续得到 40902 的时间由最长 10 分钟缩短为最长 60 秒；(2) 1.14 新增「通用 IP 限流的豁免」：test profile 下带有效 `X-Test-Support-Token` 的 `/api/v1/test-support/**` 请求不计入、不受通用 IP 限流；业务接口带令牌（含 `X-Test-Client-IP`）仍照常计数（api/system.md V1.5 第 1 节） | 架构师 | 设计澄清（CR-T-006） |
| V1.9 | 2026-12-09 | 设计澄清（CR-T-132 遗留；**接口数量不变（204 个），无新错误码，不改任何接口字段，客户端可见行为不变**）：1.8 占位规则细化为「占位属于本请求」——「处理中」占位带本请求标识，写入首次结果与删除占位只作用于本请求自己的占位；首个请求超过 60 秒、同键已被后来的请求重新占位时，首个请求完成不写入首次结果、失败也不删除后来请求的占位（CR-T-132 建议 3）。同步 api/trade.md V1.6 1.2.1、architecture.md V1.10、coding-standards.md V1.10 6-1 | 架构师 | 设计澄清（CR-T-132 遗留） |
| V1.10 | 2026-12-09 | 设计澄清（T-009 开发 / CR-T-009 第 1 轮问题 1；**接口数量与错误码不变**）：2.2「框架层错误的归类」新增一行——请求路径（不含查询串）含 `;` 或 `%` 的请求，在全部 profile 下由 `common/web` 最先执行的过滤器按「不存在的接口」返回 40401 / 404，不进入后续过滤器与路由（全部接口路径段只由 ASCII 字母、数字与 `-` `_` `.` 组成，不需要百分号编码）；测试辅助路径另按规范化路径段判定（api/system.md V1.7 第 1 节） | 架构师 | 设计澄清（T-009 开发）、CR-T-009 |
| V1.11 | 2026-12-16 | 设计澄清（T-010 开发）（**接口数量不变（204 个），新增错误码 26009**）：1.10 响应示例字段名更正为 `size_bytes` / `mime_type`（与 system.md 4.1 一致）并引用 system.md V1.8 4.4；2.3 / 2.5 登记 26009（图片尺寸过大）及其 `data` 键。后端 `ErrorCode` 与前端错误码目录的守卫测试以本表为期望，**须与 T-010 的代码同批合入** | 架构师 | 设计澄清（T-010 开发） |

---

## 1. 通用约定

### 1.1 风格与版本
- RESTful 风格，资源名用复数、小写、中划线分隔（`/knowledge-entries`）；状态变更类动作用资源下的动词子路径 `POST /orders/{order_no}/cancel`。
- Base URL：`/api/v1`。破坏性变更才升 `v2`（首期不预期）。
- 方法：`GET` 查询（无副作用）、`POST` 新建与动作、`PUT` 整体更新、`PATCH` 局部更新、`DELETE` 删除。
- 路径标识：订单用 `order_no`、支付单用 `pay_no`、售后单用 `aftersale_no`、结算记录用 `record_no`、结算批次用 `batch_no`；其余资源用数字 `id`。

### 1.2 端与路径前缀
| 前缀 | 调用方 | 身份 Cookie | 说明 |
|---|---|---|---|
| `/api/v1/buyer/` | 买家端网页、Windows 客户端 | `INK_B_SID`（买家）、`INK_GUEST`（游客键） | **默认需要买家登录**；游客可用的接口在分册中标注「游客可用」（服务端 `@GuestAllowed`） |
| `/api/v1/merchant/` | 商家后台 | `INK_M_SID` | 默认需要商家登录；入驻未通过的申请人只能访问入驻申请相关接口（分册标注「申请人可用」）；店铺已冻结时受限接口在分册标注「冻结受限」 |
| `/api/v1/ops/` | 运营后台 | `INK_O_SID` | 默认需要运营登录 |
| `/api/v1/common/` | 任意端 | 无 | 只放无身份的公共数据（行政区划、字典、客户端最新版本） |
| `/api/v1/callbacks/` | 支付通道 | 无（验签） | 支付异步通知；不使用 Cookie。演示 / 测试环境的回调地址 = `INKSTONE_PUBLIC_BASE_URL`（cpolar 穿透地址）+ 该路径，随每笔支付生成 |
| `/api/v1/test-support/` | 测试工具 | 无；请求头 `X-Test-Support-Token` | **仅 `test` profile 注册**，演示环境不存在。全部接口统一校验 `X-Test-Support-Token` 等于环境变量 `INKSTONE_TEST_SUPPORT_TOKEN`，缺失或不符一律返回 **HTTP 404、无响应体**（与路径不存在相同，TL-B03）。另有测试请求头 `X-Test-Client-IP`：仅 `test` profile、且同一请求带有效令牌时，作为该请求的客户端 IP（可用于任何接口，构造多来源 IP；system.md 第 1 节，PRE-10） |
| `/api/v1/buyer/ws`、`/api/v1/merchant/ws` | 买家端、商家后台 | 同所在前缀 | WebSocket 推送（1.11）；放在各端前缀下，使 Cookie Path 收窄后握手仍能带上会话 |

同一浏览器可以同时持有三端 Cookie；**每个 Cookie 的 Path 收窄到本端接口前缀**（`INK_B_SID`、`INK_GUEST` → `/api/v1/buyer`；`INK_M_SID` → `/api/v1/merchant`；`INK_O_SID` → `/api/v1/ops`），浏览器只把本端 Cookie 发给本端接口，三类账号互不通用（REQ-002 规则 2；TL-A11，用户 2026-11-27 决策「接受并缓解」）。Nginx 只代理必要路径（architecture.md 6.1）。

**访问地址**：演示与测试环境的三端网页、Windows 客户端、支付宝沙箱回跳都使用同一个 cpolar 穿透地址（architecture.md 7.4），保证同一来源、Cookie 一致；`http://localhost:8088` 只供演示机本机排障。穿透地址变化后 Cookie 随旧域名失效，需要重新登录。

### 1.3 认证与会话
- **登录**：各端登录接口成功后以 `Set-Cookie` 下发会话令牌（`Secure; HttpOnly; SameSite=Lax; Path=/api/v1/{端}`，见 1.2），响应体不返回令牌。退出接口删除会话并以相同 Path 清除 Cookie。
- **有效期**（architecture.md 6.1；用户 2026-11-25 确认，Q-08）：

  | 端 | 规则 |
  |---|---|
  | 买家网页 | 未勾选「7 天内免登录」：会话 Cookie，服务端绝对时长 24 小时；勾选：7 天 |
  | 买家 Windows 客户端 | 勾选「保持登录」：30 天（仅当请求头带 `X-Inkstone-Client: desktop/<版本>` 时接受该选项） |
  | 商家 / 运营后台 | 连续 2 小时无操作失效；绝对时长 24 小时 |
- **后台空闲计时**：只有用户主动发起的请求刷新活跃时间。前端的定时刷新、角标轮询等请求必须带 `X-Background-Request: 1`；WebSocket 心跳不刷新（REQ-002-AC3）。
- **未登录 / 过期**：返回 40101 / 40102。买家端前端弹出登录弹窗并在成功后继续原操作；后台前端跳转登录页并记录原地址（ux-spec 6.9）。
- **CSRF**：写操作只接受 `Content-Type: application/json`（上传接口为 `multipart/form-data`；其他类型返回 40002），并校验 `Origin` 属于允许来源（`INKSTONE_PUBLIC_BASE_URL` 与本机开发地址）；不一致返回 40301。**口径（V1.4 定稿）**：只对 `/api/v1/buyer|merchant|ops/**` 的写方法校验；带 `Origin` 时精确比对允许清单，`Origin: null` 视为不符；不带 `Origin` 时比对 `Referer` 的来源；**二者都没有时放行**（非浏览器客户端，如 Playwright 请求上下文、curl）。允许清单按 profile：dev = `http://localhost:5173`、`:5174`、`:5175`（及 `127.0.0.1` 同端口）、`http://localhost:8080`；test / demo = `INKSTONE_PUBLIC_BASE_URL`、`http://localhost:8088`、`http://127.0.0.1:8088`（architecture.md 6.1）。`/api/v1/callbacks/**` 与 `/api/v1/test-support/**` 不校验 `Origin`。
- **客户端标识**：Windows 客户端所有请求带 `X-Inkstone-Client: desktop/<版本>`；服务端只用于「保持登录」与统计，不改变业务规则。

### 1.4 请求与响应格式
- JSON，UTF-8；**字段名一律 snake_case**（请求、响应、查询参数相同）。
- 统一响应结构（成功与失败相同，HTTP 状态见 2.1）：
  ```json
  {
    "code": 0,
    "message": "ok",
    "data": {},
    "request_id": "c0a8012e-5f1b-4f7a-9c1e-2b7d1f0a9e33",
    "server_time": "2026-11-21T14:35:12+08:00"
  }
  ```
  | 字段 | 说明 |
  |---|---|
  | `code` | 0 成功；非 0 为错误码（第 2 节） |
  | `message` | 成功为 `ok`；失败为错误码映射的统一文案（含参数填充，如「库存不足，当前仅剩 3 件」） |
  | `data` | 成功时的业务数据；失败时可携带结构化参数（如 `{"available": 3}`、`{"current_price": "6900.00"}`），供前端渲染。**失败时的规则见下方「失败响应的 `data`」与 2.5（V1.4）**；没有结构化参数的错误码 `data` 为 `null` |
  | `errors` | 仅 40001 时出现：字段级错误数组 `[{"field": "reason", "code": "REQUIRED", "message": "请选择售后原因"}]`，前端回显到字段下方（ux-spec 6.14）。`code` 取值见下方「字段级错误码」（V1.4） |
  | `request_id` | 请求 ID，与日志关联 |
  | `server_time` | 服务器当前时间；倒计时一律基于它计算，不依赖本地时钟（ux-spec 6.4） |
- **失败响应的 `data`**（V1.4 定稿，CR-T-001 澄清 5；后端结构见 coding-standards.md 4.1）：
  - `data` 是一个 JSON 对象，**键为 snake_case**，取值类型只用 1.4「类型写法」中的 JSON 类型（金额为 1.7 的字符串、时刻为 1.6 的字符串、枚举为编码字符串）；数组元素为对象时字段同样 snake_case。
  - **文案占位符名 = `data` 键名**：错误码文案中的每个 `{变量}` 都必须作为同名键出现在 `data` 里（2.1）；`data` 还可以有文案中没有的键（如 18413 的 `complete_method`、25001 的 `min_value`）。
  - **哪些码带哪些键以 2.5 为准**（分册错误码表的「`data` 携带」列 / 触发说明是其来源）；不在 2.5 中的码 `data` 一律为 `null`。键只增不减；增加键在分册与 2.5 同时登记（设计澄清），前端对不认识的键忽略。
  - **40001 不带 `data`**（`data: null`），字段问题只放 `errors`；422 类「按提示修改」的多字段问题（12001、13003、13007、11007）放在 `data.problems`，元素结构与 `errors` 元素相同。
  - 网关（Nginx）生成的 41301 / 50301 `data` 为 `null`（architecture.md 6.4）。
- **字段级错误码**（`errors[].code`，V1.4 定稿，CR-T-001 澄清 4）：

  | `code` | 产生方式 | 含义 |
  |---|---|---|
  | `REQUIRED` | `@NotNull` / `@NotBlank` / `@NotEmpty`；缺少必填的查询参数 / 请求头 / 请求体字段；service 显式给出 | 缺失或为空（另：售后原因不在 6 项枚举内也按 `REQUIRED`「请选择售后原因」，2.4 预留写法） |
  | `LENGTH` | `@Size` / `@Length` / `common/text` 的码点长度注解 | 长度（码点）不在范围内 |
  | `INVALID_ENUM` | 枚举入参白名单转换失败（`XxxEnum.fromCode()`，coding-standards.md 6-2） | 枚举值不在白名单 |
  | `INVALID` | **缺省**：其余约束（`@Pattern`、`@Min` / `@Max`、`@DecimalMin` / `@DecimalMax` 等）、类型不符、时间 / 金额格式错误（1.6、1.7） | 格式或取值不正确 |
  | 分册专用码 | 自定义约束注解或 service 显式给出，**必须在分册参数表的「校验规则」列登记** | 已登记：`PHONE_FORMAT`、`PASSWORD_RULE`、`INVALID_REGION`（account.md）、`PATTERN`（fulfillment.md）、`PRICE_RANGE`（catalog.md）、`MIN_COUNT`（`data.problems` 中，product / culture / shop）、`CLOCK_BACKWARD`（system.md API-404） |

  `field` 为请求中的字段名（snake_case；嵌套用 JSON 路径，如 `specs[1].values[2].value`、`items[0].sku_id`）或请求头名（如 `Idempotency-Key`）。`message` 为该字段的中文提示（分册写了文案的用分册文案，否则用通用文案「不能为空」/「长度不符合要求」/「格式不正确」）。**前端只把 `errors[].message` 回显到对应字段下方，不依赖 `errors[].code` 的取值**（T-005 不做字段码 → 文案映射）；`code` 供测试判定与日志使用。
- **响应不是统一结构时（前端处理，V1.7 定稿，设计澄清（T-005 开发））**：对 `/api/v1/` 的请求，后端与网关（Nginx，含 41301 / 50301，architecture.md 6.4）总是返回上面的统一结构；仍可能拿不到统一结构的只有：断网 / 连接被拒 / DNS 失败（`fetch` 抛错）、开发环境 Vite 代理连不上后端、穿透隧道（cpolar）离线时返回的 HTML 页、响应体被截断。前端 shared 请求封装统一按下表处理：

  | 情形 | 前端得到的结果 |
  |---|---|
  | `fetch` 抛错且不是主动取消（含 `AbortSignal.timeout()` 产生的 `TimeoutError`） | `ApiError`：`code = 50301`、文案「服务暂不可用，请稍后重试」、`is_network_error = true`、`http_status = 0`、`request_id = null` |
  | 收到响应，但响应体不能解析为 JSON，或解析后不是对象、缺少数值型 `code` / 字符串型 `message`（与 HTTP 状态无关，2xx 也一样） | 同上，`http_status` = 实际 HTTP 状态 |
  | 调用方主动取消（`AbortError`，如切换页面、导购「停止生成」） | 原样抛出，不转换为 `ApiError`；页面忽略、不提示 |
  | 统一结构（含网关生成的 41301 / 50301） | 按 `code` 处理（2.1）；`is_network_error = false` |

  补充规则：(1) 上述 `is_network_error` 的情况**不触发**登录处理（40101 / 40102 回调）、**不**用来校准服务器时钟；(2) **写操作不自动重试**：这类失败时请求可能已被服务端处理，页面按 ux-spec 6.6 恢复按钮、保留输入并提示；用户再次提交时，带 `Idempotency-Key` 的接口沿用同一个键（1.8），其余接口由 `checkout_token` / `client_msg_id` / 条件更新兜底；读操作也不自动重试，由页面四态中的「加载失败 · 重试」处理（ux-spec 6.12）；(3) 客户端不设缺省超时；(4) 文案统一用 50301 的文案，不另设「网络异常」类文案（前端如需区分可读 `is_network_error`，但不新增错误码）；(5) 本条只约束 shared 请求封装；SSE（1.12）与 WebSocket（1.11）的断线处理按各自小节；Windows 客户端的断网页「网络连接已断开」（REQ-044 规则 5）由 desktop 主进程按 architecture.md ADR-010 处理，与本条并存。
- 空值：可空字段返回 `null`，不省略；空列表返回 `[]`。
- **类型写法**（TL-B15）：分册字段表的「类型」列只用 JSON 类型名 `string` / `integer` / `number` / `boolean` / `object` / `array`；对象与数组写作 `object（结构名）`、`array（元素类型）`，如 `object（ShopBrief）`、`array（OrderSummary）`、`array（string）`（与 A2 分册一致，全部分册统一此写法）；时间与金额按 1.6、1.7 为 `string`；可空写 `string \| null`。不写 `long`、`int`、`bool`、`decimal` 等语言类型。
- **字段命名**（TL-B04）：与数据库列名同义的字段**与列名同名**（以库为准，如 `cs_hours`、`buyer_remark`、`invalid_at`、`failure_reason`、`settle_base_amount`、`completion_refunded_amount`、`made_settleable_at`、`reject_reason`、`is_photo_pledged`、`is_ever_ordered`）；只在接口出现的派生值在分册写明计算方法（如 `apply_seq` = 同一订单商品下按申请时间的序号，不落库）。
- **主键与共享对象**（TL-B15）：响应中的资源主键写 `<资源>_id`（`order_id`、`aftersale_id`、`product_id`），不写裸 `id`；店铺对象统一为 `ShopBrief`：`{ "shop_id": integer, "shop_name": string, "logo_url": string | null }`（`logo_url` 按需返回），各分册引用、不另定义。
- 布尔字段用 `is_` / `has_` / `can_` 前缀（如 `can_cancel`、`has_active_aftersale`）。页面按钮可用性优先由服务端返回 `can_xxx` 与 `xxx_disabled_reason`，前端不重复推算规则（如原因矩阵，CHG-002 要点 1-2）。

### 1.5 分页与排序
- 请求：`page`（从 1 开始，默认 1）、`page_size`（默认值按 ux-spec 6.3：类目 / 搜索 / 店铺商品 20、知识条目 20、买家订单 10、商家订单 20，其余 20；**上限 50**）。
- 响应 `data`：`{ "items": [], "total": 25, "page": 2, "page_size": 20 }`。需要随筛选条件变化的汇总时（如结算台账、商家台账），`data` 中可另带 `summary` 对象（结构由分册定义，与 `items` 使用同一筛选条件，NFR-015）；其他列表不带。
- 页码超出范围时返回最后一页，`page` 为实际页码（REQ-004、REQ-015）；`total = 0` 时 `page = 1`、`items = []`。
- 排序：`sort` 取枚举值，分册列出允许值与默认值（如商品列表 `listed_desc`（默认）/ `price_asc` / `price_desc` / `relevance`）；非白名单值返回 40001。
- 时间范围筛选：`from`、`to`（`YYYY-MM-DD`，含首尾两天）。
- **游标分页**（TL-B14，用于消息流：导购消息、客服消息）：请求 `before_message_id`（取更早的消息）或 `after_message_id`（重连后补拉更新的消息，二者互斥）+ `limit`（1–100，默认 50）；响应 `data`：`{ "items": [], "has_more_before": boolean }`（补拉时为 `has_more_after`），`items` 按消息 ID 正序。不返回 `total`。

### 1.6 时间格式
- 时刻：ISO 8601 带时区偏移，固定 `+08:00`，精确到秒：`"2026-11-21T14:35:12+08:00"`。页面显示格式 `YYYY-MM-DD HH:mm:ss` 由前端 shared 包统一转换。
- 日期：`"2026-11-21"`。
- 时长参数：整数分钟（业务参数），或 ISO 8601 时长（技术配置，不经接口）。
- 截止时刻判定（NFR-018）：服务端以**截止时刻起（含）按已到期处理**；接口返回截止时刻字段（如 `pay_deadline`、`handle_deadline`），前端据 `server_time` 计算剩余时间。

### 1.7 金额与比例格式
- 金额：**字符串**，单位元，固定 2 位小数：`"6800.00"`、`"0.00"`；退款等减项在需要时由字段语义表达（如 `refund_amount`），不用负号字符串，展示时由前端加「-¥」。
- 请求中的金额同样为字符串，校验 `^\d{1,10}(\.\d{1,2})?$` 且在业务范围内（如价格 0.01–999,999.99）；超过 2 位小数返回 40001。**必须是 JSON 字符串**：传 JSON 数字（如 `6800`）、科学计数法（`"1e3"`）、负号或空串一律 40001（`code=INVALID`，`field` 为该金额字段）；查询参数中的金额（如 API-043 `min_price` / `max_price`）同样按此正则校验（V1.4，CR-T-001 澄清 6；后端以 `BigDecimal` + `@MoneyInput` 接收，coding-standards.md 6-8）。
- 查询参数中的金额只作为普通查询参数传递（`?min_price=100.00`），同名参数重复时每个值都按上式校验；校验顺序遵守 1.9：未登录访问需登录的接口时即使金额非法也先返回 40101（V1.6，CR-T-004）。
- 比例：字符串百分数，2 位小数：`"5.00"` 表示 5%（展示去掉末尾 0）。
- **非 2 位小数的例外**（V1.6，CR-T-004）：金额与比例默认一律 2 位小数；需要更多小数位的字段**只能在下表登记**，分册字段说明中注明位数并回指本节。前端对这些字段按表中「展示」列处理，不参与金额计算与比较。

  | 字段 | 小数位 | 出现位置 | 展示 | 理由 |
  |---|---|---|---|---|
  | `cost_amount` | 6（字符串，如 `"0.001280"`） | api/guide.md 运营导购记录 `trace.cost_amount`（`gd_llm_call` 合计） | 四舍五入到 4 位（database.md 1.4） | 单次模型调用费用常低于 0.01 元，2 位会归零（database.md 1.4 金额例外） |

  表外字段不会出现多于 2 位的小数；后端若出现会改变数值的舍入，按 2 位输出并记 ERROR（缺陷，coding-standards.md 6-8）。
- 千分位只在展示层添加（ux-spec 6.5）；接口与测试比对不含千分位。

### 1.8 幂等与防重复提交
| 场景 | 幂等依据 | 重复请求的结果 |
|---|---|---|
| 提交订单（立即购买 / 购物车结算） | `checkout_token`（进入确认订单页时由服务端生成，有效期 = P-01） | 已提交过：直接返回已生成的订单，不再校验、不再锁库存（REQ-010 规则 6） |
| 发起支付（API-231） | 请求头 `Idempotency-Key`（前端每次点击支付方式生成一个 UUID） | 同键 10 分钟内返回首次结果；同键的首个请求尚未处理完时返回 40902；不同键按规则生成新支付单并使旧支付单失效（REQ-028 规则 12） |
| 申请售后（API-271）、转人工（API-148）、执行结算（API-303）、退款异常重新发起（API-237） | 请求头 `Idempotency-Key` + 业务约束（同一订单商品最多 1 个进行中售后；结算条件更新；退款 / 退回请求只在「失败」时才能新增一次发起） | 同键返回首次结果 |
| 发送客服消息 / 导购消息 | 请求体 `client_msg_id`（UUID，会话内唯一） | 返回已保存的那条消息 |
| 状态变更类（取消、发货、修改物流、确认收货、同意 / 拒绝、审核、撤回、上下架、冻结等） | 条件更新（`WHERE 状态 = 原状态`） | 返回该模块的「已处理 / 状态已变化」错误码（如「订单已完成」「该档案已被处理」），前端刷新页面 |
| 支付通知 | 「渠道 + 渠道交易号」唯一 | 返回成功应答，不重复入账（REQ-028 规则 7） |
- `Idempotency-Key` 存在 Redis（键 `ink:{env}:idem:{端}:{账号}:{key}`；先以「处理中」占位（**60 秒**过期），完成后写入首次结果（**10 分钟**过期，V1.8，见下文占位规则））。**Redis 不可用时跳过幂等键检查**，由上表中的业务唯一约束与条件更新兜底，保证不会生成重复的订单、售后单或支付成功处理（architecture.md 3.9.1）。
- 幂等只针对同一账号；不同账号使用相同的键互不影响。
- **`Idempotency-Key` 的发送与接收范围**（V1.7 定稿，设计澄清（T-005 开发））：
  - **只有声明了该请求头的接口使用它**：API-148、API-231、API-237、API-271、API-303（以各分册参数表为准；新增使用方须在分册参数表与本节上表同时登记）。API-197 用 `checkout_token`，不用此头。
  - **前端**：shared 请求封装**只在调用方显式传入键时**发送该头，不为其他写操作自动生成；上述 5 个接口的封装函数把键作为必填参数。键的生命周期：API-231 每次点击支付方式生成一个（本节上表）；其余 4 个接口在用户**第一次提交**这次操作时生成，若上一次提交以 `is_network_error`（1.4）或 40902 结束，再次提交**沿用同一个键**，其他结果（成功、业务校验失败）之后的再次提交生成新键。
  - **后端**：只在这 5 个接口的处理中读取与校验该头（缺失或不是 UUID → 40001）；**其他接口一律忽略该头**（不读取、不校验、不返回 40001、不占位），不得用全局过滤器 / 拦截器对所有写操作校验它（coding-standards.md 6-1）。
- **占位规则**（trade.md 1.2.1 落地）：请求头缺失或不是 UUID → 40001（`field=Idempotency-Key`）；命中「完成结果」→ 原样返回首次结果；命中「处理中」→ 40902；未命中 → `SET NX` 写「处理中」占位（**60 秒**）后执行；成功写入首次结果（**10 分钟**，只在**本请求自己的**占位仍存在时写入）；**业务校验失败删除本请求的占位、不缓存错误结果**。占位只是请求去重标记，不属于 1.9 所说的「副作用」，因此**可以前置**到归属校验之后、业务校验之前执行（TL-B09）。
- **占位与结果的有效期**（V1.8，设计澄清（CR-T-006）问题 6 / 待确认 2）：
  - 「处理中」占位 **60 秒**：只需覆盖首个请求的最长处理时间。5 个接口中最慢的是 API-231（外部下单超时 5 秒，payment.md），其余只有数据库操作；60 秒与 Nginx 对应用的读超时一致——超过 60 秒客户端已经得到网关 50301（6.4），占位再长也没有意义。
  - 首次结果 **10 分钟**：完成时用首次结果替换占位并重新计 10 分钟。首个请求超过 60 秒才完成时占位已过期，首次结果**不写入**（只在占位仍存在时写入），这时同键重发按新请求执行。
  - **业务已成功、首次结果写不进去**：写入时 Redis 中断 → 本次请求照常返回成功结果；结果序列化失败（编程错误，同一结果也无法输出给客户端）→ 返回 50000 并记 ERROR。两种情况都**尽力删除占位**，删除也失败时由 60 秒过期兜底。之后同键重发按新请求执行，由上表的业务唯一约束 / 条件更新兜底——与「Redis 不可用时跳过幂等键检查」同一口径，不会生成重复的订单、售后单或支付成功处理（API-231 同键重发至多再生成一张支付单并使前一张失效，payment.md API-231「幂等」）。
  - **占位属于本请求**（V1.9，设计澄清（CR-T-132 遗留））：「处理中」占位带本请求的标识（服务端生成，不对外暴露），写入首次结果与删除占位都只在键的值仍是**本请求自己的占位**时生效（原子比较后替换 / 比较后删除）。首个请求超过 60 秒、占位已过期且同键已被后来的请求重新占位时：首个请求完成**不写入**首次结果（同上「占位已过期」口径），首个请求失败也**不删除**后来请求的占位——避免后来的请求仍在执行时，第三个同键请求拿到首个请求的结果或绕过 40902 并发执行。对客户端可见的行为不变。
  - 因此同一个键连续得到 40902 的时间最长 60 秒；前端按本节「沿用同一个键」的规则重发即可，不需要额外处理。
- 前端所有提交按钮点击后立即置为加载态（ux-spec 6.6），这只是体验层，不替代服务端幂等。

### 1.9 参数校验与校验顺序
- **枚举类入参一律服务端白名单校验**，不信任页面上的选项（CHG-002 要点 0-1）。非法值：一般返回 40001 + 字段级错误；分册另有规定的（如取消原因）按分册的专用错误码。
- 字符串长度按 **Unicode 码点**计（NFR-017），与 PRD「字数」一致；首尾空白先去除再校验。
- **校验顺序**（业务校验先于一切副作用：外部调用、加锁、库存、计数、消息）：
  1. 认证与端（拦截器）；
  2. 参数格式与枚举白名单；
  3. 归属（他人数据返回该资源的「不存在」码，1.13）；
  4. 状态与业务规则（按分册列出的固定顺序）；
  5. 幂等判断（`Idempotency-Key` 占位可前置到第 3 步之后，见 1.8）；
  6. 外部调用（如向支付通道确认）；
  7. 写入与副作用（库存、计数、消息、推送）。
  
  分册中每个有多条业务校验的接口，都要写明自己的校验顺序与「校验不通过时不产生的副作用」。已确定的两例：
  - **买家取消订单**（REQ-029，CHG-002 要点 2-3）：取消原因（买家 3 项之一）→ 归属 → 订单状态 → 幂等 → 向支付通道确认 → 取消并释放库存。原因无效时不调用支付通道、库存不变。
  - **提交售后申请**（REQ-034，CHG-002 要点 1-3）：原因是否属于 6 项枚举（否 → 40001「请选择售后原因」）→ 归属 → 订单状态与售后截止 → 原因是否在可选范围（先按订单状态分支：待发货 → 21002；已发货 / 已完成且孤品 → 21001）→ 凭证 → 金额与件数 → 进行中售后与 P-17。订单状态在提交事务内读取一次，后续校验都用这个值；任何一项不通过都不插入售后单、不计 P-17、不暂停自动确认、不阻止转可结算、不通知商家。「修改后重新申请」时，售后可申请信息接口始终按**当前**订单状态返回可选类型与原因，带入的原原因不在其中时页面不预选（CHG-002 附带决策 2）。

### 1.10 文件上传
- 接口：`POST /api/v1/{buyer|merchant|ops}/files`，`multipart/form-data`，字段 `file`（单个文件）与 `purpose`（database.md 5.15 编码，按端白名单：买家只能用 `AFTERSALE_EVIDENCE`、`CS_IMAGE`；运营只能用 `KNOWLEDGE_IMAGE`；其余为商家 / 申请人）。
- 校验：按用途限制格式（以文件头魔数识别，不信任扩展名）、大小、尺寸（如商品实物图短边 ≥ 800px、Logo 正方形 ≥ 200px）、视频时长；不合规返回 26xxx 中对应的码，**只影响该文件**（ux-spec 6.14）。
- 响应 `data`：`{ "file_id": 123, "url": "...", "thumb_url": "...", "width": 1600, "height": 1200, "size_bytes": 2345678, "mime_type": "image/jpeg" }`（节选，完整结构见 system.md 4.1）。图片同时生成 400px / 800px 宽的 JPEG 缩略图，方向、像素上限等处理规则见 system.md 4.4（V1.11）。私有文件的 `url` 指向 `/api/v1/{端}/files/{file_id}/content`，下载时按归属鉴权；公开文件的 `url` 为 `/files/...`（Nginx 直出）。
- 业务接口只传 `file_id`；服务端校验文件存在、由当前账号上传且用途匹配，不满足返回 26007（system.md 2.2）。上传后 24 小时未被引用的文件由清理任务删除。
- **私有文件下载**（system.md API-394）：返回私有文件的业务接口已完成归属校验，在 `FileRef.url` 中附带短期签名（`exp` + `sig`，2 小时）；下载接口只校验「上传者本人」或「签名有效且签名中的端与账号 = 当前会话」，失败一律 26404（与不存在相同）。
- **例外**：客服图片（`CS_IMAGE`）的会话对方不用签名地址，由 cs.md API-177（买家端）/ API-187（商家端）按会话归属鉴权后输出；API-394 对 `CS_IMAGE` 只认上传者。
- 用途与端的白名单、格式、大小、尺寸规则以 system.md 4.2 为准（买家：`AFTERSALE_EVIDENCE`、`CS_IMAGE`；运营：`KNOWLEDGE_IMAGE`；商家：其余用途及 `CS_IMAGE`；入驻申请人只能用 `QUALIFICATION`、`WORKS_IMAGE`）；张数上限由引用方业务接口校验。
- 网关上限 110MB（视频 100MB），超过返回 41301。

### 1.11 实时推送（WebSocket）
- 端点：`/api/v1/buyer/ws`（买家已登录，API-380）、`/api/v1/merchant/ws`（商家已登录，API-381）；运营后台不建连接（V0.4 起由 `/ws/*` 移到各端前缀下，见 1.2）。握手用 Cookie 会话鉴权，失败关闭连接（4401）。
- 事件信封（服务端 → 客户端）：
  ```json
  { "type": "cs.message.created", "id": "evt_01JD…", "ts": "2026-11-26T22:10:00+08:00", "data": {} }
  ```
- 客户端 → 服务端：`{"type": "ping"}`（每 25 秒）；商家工作台打开 / 关闭时发送 `cs.workbench.open` / `cs.workbench.close`（在线判定，REQ-024 规则 5）。服务端 60 秒未收到心跳即断开。
- 事件类型（第一部分定前缀，A3 包在 `api/message.md`、`api/cs.md` 中细化载荷）：

  | type | 接收方 | 用途 |
  |---|---|---|
  | `notice.created`、`notice.unread_count` | 买家、商家 | 站内消息与角标（REQ-043） |
  | `cs.message.created`、`cs.message.read`、`cs.conversation.updated` | 买家、商家 | 客服消息、已读、会话列表（含多浏览器同步，REQ-024） |
  | `cs.presence.changed` | 买家 | 商家在线 / 离线 |
  | `desktop.notify` | 买家 | 桌面通知事件（类别见 database.md 5.14；客户端按本地开关决定是否弹出，REQ-045）；同一会话的客服回复每条都推送并带 `merge_key` / `merged_count`，客户端按合并键替换显示（MQ-03） |
  | `connected`、`pong` | 买家、商家 | 握手成功、心跳应答（message.md 5.1.4） |
  | `cs.workbench.state` | 商家 | 回应 `cs.workbench.open` / `close`，返回在线偏好与实际在线状态 |

- 关闭码：4401 未登录或会话失效、4403 来源不允许或申请人不能使用推送、4408 心跳超时（message.md 5.1.5）。
- 推送不保证送达、不补发；客户端重连后重新拉取未读数与会话列表。业务状态以接口查询为准。
- 服务端可以多实例运行：推送经 Redis Pub/Sub 分发到持有该账号连接的实例（最多一次）；站内消息先由 RabbitMQ 通知消费者写入 `msg_notice`（至少一次、按事件去重），再推送 `notice.created`，因此推送丢失不影响消息中心内容（architecture.md 3.7、3.9）。

### 1.12 流式输出（SSE，导购回答）
- 请求：`POST /api/v1/buyer/guide/sessions/{session_id}/messages`，`Accept: text/event-stream`，请求体含 `client_msg_id`、`content`、当前上下文。
- **流开始前**的错误（未登录、限流、预算、内容为空或超长、会话不存在、人工模式）以普通 JSON 响应返回，不建立流。HTTP 状态按 2.1 分区：导购限流是导购模块的业务规则码 **15001 / 15002（HTTP 422）**，不用通用的 42901；预算达到 P-18 为 15501（HTTP 503）。
- **15002 与 15501 文案相同、编码不同**（2.1「一个问题一个码」的说明）：15002 表示「全站限流，该条没有发出」（不进入对话），15501 表示「已发出但模型不可用 / 超时 / 达预算」（进入对话、可重试），页面展示位置不同（guide.md 2.1）。
- 流事件（`event:` 名称固定，`data:` 为 JSON；A3 包在 `api/guide.md` 细化字段）：

  | event | 时机 | data 主要内容 |
  |---|---|---|
  | `accepted` | 已保存提问 | `question_id`、`answer_id`、上下文名称 |
  | `delta` | 逐段 | `text`（已去掉引用标记） |
  | `cards` | 结束前 | 商品卡片 / 订单卡片（展示时的实时数据） |
  | `sources` | 结束前 | 来源列表：类型、标题、版本、跳转目标 |
  | `actions` | 需要时 | 按钮：登录、转商家客服、联系商家、去申请售后、去我的订单、重试等 |
  | `done` | 结束 | `answer_id`、`status`（`COMPLETED` / `STOPPED`） |
  | `error` | 失败 | `code`、`message`（如导购繁忙、文化资料暂时无法获取） |
- 停止生成：客户端中断请求即可，服务端保存已生成部分（状态 `STOPPED`）。
- 超时：从受理起超过 P-13（30 秒）未结束 → `error`（导购繁忙），回答记为失败（REQ-021）。

### 1.13 脱敏与越权
- **越权统一返回「不存在」**（NFR-007）：访问他人的地址、购物车项、订单、支付单、售后单、结算记录、客服会话、导购会话时，返回该资源所属模块的 `MM404` 码（如订单 18404「订单不存在」），HTTP 404，响应中不含任何该资源的数据，与资源真的不存在时完全相同。
- 写操作越权同样返回 `MM404`，且对方数据不产生任何变化（如「对方会话不新增消息」）。
- 脱敏由服务端完成，按端与场景返回已脱敏的值（ux-spec 6.7、NFR-008）：

  | 端 | 手机号 | 收货地址 |
  |---|---|---|
  | 买家端本人页面（地址簿、确认订单、本人订单详情） | 完整 | 完整 |
  | 买家端账号标识、导购回答 | `138****0001` | 导购回答只到区县 |
  | 商家端：待发货 / 已发货订单详情、发货弹层 | 完整 | 完整 |
  | 商家端：其他场景（列表、其他状态订单、售后、客服、消息、顶栏） | 脱敏 | 只到区县 |
  | 运营端：全部页面 | 脱敏 | 只到区县 |
- 接口不得返回前端不需要的敏感字段（密码哈希、令牌、收款账户全号等）。

### 1.14 限流
| 对象 | 限额 | 错误码 | 来源 |
|---|---|---|---|
| 验证码发送 | 同一手机号 60 秒 1 次、每天 10 次 | 10001（间隔）、10002（当日上限）（account.md 2） | P-10 |
| 登录失败 | 连续 5 次锁定 15 分钟 | 10006（account.md 2） | P-11 |
| 导购提问 | 每用户（游客按游客键）10 条 / 分；每 IP 30 条 / 分；全站 200 条 / 分；当月费用达 P-18 | 15001（前两项，HTTP 422）、15002（全站，HTTP 422）、15501（预算，HTTP 503）（guide.md 2.1） | P-12、NFR-020 |
| 其他接口 | 每 IP 每分钟 600 次（防刷，技术配置） | 42901 | — |

- 导购三级限流与通用 IP 限流用 Redis 滑动窗口（Lua 原子操作），多实例共享计数；**Redis 不可用时降级为进程内计数**（门限按实例数折算，演示期 1 个实例即原值），不因此拒绝服务。
- **通用 IP 限流的豁免**（V1.8，设计澄清（CR-T-006）待确认 1）：只有一种请求不计入、也不受通用 IP 限流——**`test` profile 下、路径以 `/api/v1/test-support/` 开头、且带有效 `X-Test-Support-Token`**（与 api/system.md 第 1 节同一判定：同一配置项、常量时间比较）。理由：测试机只有一个来源 IP，E2E 并行加频繁重置可能超过 600 次 / 分，一旦超限连用于放宽门限的 API-406 也会得到 42901；测试辅助接口只在 test profile 存在且必须带令牌，豁免不会成为绕过防刷的途径。其余请求一律照常计数：令牌缺失或不符的 `/test-support/**` 请求（随后得到 HTTP 404）、`dev` / `demo` profile 下的同一路径、**带令牌的业务接口**（含带 `X-Test-Client-IP` 的请求，按该头的 IP 计数）——TC-235 与并发 / 性能用例的口径不变。
- 验证码间隔与次数、登录失败锁定以数据库记录为准（`acc_sms_code`、`acc_login_guard`），不受 Redis 影响。
- **测试环境**（PRE-10）：test 配置与演示一致（通用每 IP 600 次 / 分）；并发 / 性能用例执行前用 API-406 临时放宽，多来源 IP 用请求头 `X-Test-Client-IP`（1.2）；导购限流用 API-400，P-10 / P-11 用 API-398（system.md）。

### 1.15 分册写法（第二部分遵守）
每个分册 `api/<分组英文名>.md` 包含：文档信息与修订记录 → 本组错误码表（本组模块段内分配）→ 本组接口清单 → 接口详情。每个接口按以下格式：

```markdown
### API-xxx {接口名称}
- **方法与路径**：`POST /api/v1/buyer/orders/{order_no}/cancel`
- **说明**：
- **关联需求**：REQ-029（规则 1、3；AC1、AC6、AC7）
- **关联页面**：PG-021-L1、PG-020
- **权限**：买家（本人订单）｜游客可用 / 申请人可用 / 冻结受限（如适用）
- **请求参数**：| 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
- **请求示例**：
- **响应字段**（data 内）：| 字段 | 类型 | 说明 |
- **响应示例**：
- **校验顺序**：（多条业务校验时必写，见 1.9）
- **幂等**：（依据与重复请求的结果，见 1.8）
- **副作用**：（状态变化、库存、事务内发布的事件类型（database.md 5.19，如 `order.paid`）、推送事件 type、操作日志动作编码（database.md 5.17））
- 详情中的操作记录统一返回 `operation_records: OperationRecord[]`（system.md 4.3）。
- **错误码**：18001（…）、18404（…）
```
示例数据取自 ux-spec 6.13 统一示例数据（订单号、售后单号等与其一致）。

---

## 2. 错误码

### 2.1 结构与 HTTP 状态
- 错误码为 5 位整数。`0` 成功；`40000`～`59999` 为通用错误（2.2）；`10000`～`39999` 为模块业务错误，**前两位 = 模块段**（2.3），后三位按下表分区：

  | 后三位 | 含义 | HTTP 状态 |
  |---|---|---|
  | 001～399 | 业务规则不满足（如「该孤品已被其他买家拍下」） | 422 |
  | 404 | 本模块资源不存在（含越权，1.13），文案「××不存在」 | 404 |
  | 409 | 状态已变化 / 已被处理（并发冲突，如「该档案已被处理」） | 409 |
  | 410～499 | 其他状态冲突类（如「订单已支付」「订单已完成」） | 409 |
  | 500～599 | 本模块依赖的外部能力失败（如「支付通道暂不可用」「导购暂时繁忙」） | 503 |
- **前端只按 `code` 处理**（401 类除外，前端按 401 触发登录）；**测试按 `code` 判定，不按文案判定**。文案以后端 `ErrorCode` 枚举为唯一来源，前端 shared 包同步一份码 → 文案映射用于离线兜底（CHG-002 要点 0-1）。
- 同一个用户可见问题只对应一个错误码；文案需要变量的（剩余件数、当前价格、退款上限）用 `{变量}` 占位，变量值同时放进 `data`。
- **422 与 409 的判定口径**（TL-B19；已分配的码不改号）：**422** = 请求内容在当前业务规则下不被接受，用户改变输入或等条件满足后可重新提交（数量 / 次数上限、原因不可用、已超过时限、未勾选确认、价格已变化需确认）；**409** = 对象的当前状态与请求的前提不一致，通常因为别人或系统刚改了它，前端应刷新后再看（状态已变化、已被处理、已支付、已完成、并发冲突、重复提交处理中）。拿不准时：同样的请求「刷新页面后再发」就能区分结果的归 409，否则归 422。
- **「不存在」的口径**（TL-B13）：模块的主资源不存在或越权用 `MM404`；同一模块内**其他资源**不存在用 `MM401`～`MM403`、`MM405`～`MM408`（HTTP 404，文案「××不存在」，由所属分册分配）；`40401` 只用于路由不存在、功能未开放（迭代开关关闭）或无法归属任何模块的内容，不用于业务资源。

### 2.2 通用错误码
| 错误码 | HTTP 状态 | 含义（统一文案） | 前端处理建议 |
|---|---|---|---|
| 0 | 200 | 成功 | — |
| 40001 | 400 | 参数校验失败（含枚举值不在白名单）；详见 `errors` | 逐字段回显；长表单显示错误汇总 |
| 40002 | 400 | 请求格式错误 | 通用错误提示 |
| 40101 | 401 | 请先登录 | 买家端弹登录框；后台跳登录页 |
| 40102 | 401 | 登录已过期，请重新登录 | 同上，并提示文案（REQ-002-AC3） |
| 40301 | 403 | 无权限访问 | 显示无权限态 |
| 40302 | 403 | 入驻申请审核通过后开通 | 商家后台显示无权限态 +「查看入驻申请」（ux-spec 6.10） |
| 40303 | 403 | 店铺已冻结，暂不能使用该功能 | 显示冻结受限态（REQ-002 规则 4、REQ-042） |
| 40401 | 404 | 请求的内容不存在 | 通用「不存在」态；各模块资源优先用自己的 `MM404` |
| 40901 | 409 | 数据已变化，请刷新后重试 | Toast 后刷新页面 |
| 40902 | 409 | 请求正在处理中，请勿重复提交 | 保持按钮加载态，稍后查询结果（同一 `Idempotency-Key` 的首个请求尚未完成） |
| 41301 | 413 | 文件过大 | 在该文件位置提示 |
| 42901 | 429 | 操作太频繁，请稍后再试 | Toast |
| 50000 | 500 | 系统繁忙，请稍后重试 | Toast；保留用户已填内容 |
| 50301 | 503 | 服务暂不可用，请稍后重试 | Toast |

**框架层错误的归类**（V1.4 定稿，CR-T-001 澄清 7 / 问题 8；由 `common/web` 全局异常处理器统一实现）：

| 情形 | 错误码 / HTTP | 说明 |
|---|---|---|
| 请求体不是合法 JSON（语法错误）、需要请求体却为空、顶层类型不对（应为对象却是数组等） | 40002 / 400 | 无法定位到字段 |
| 请求体是合法 JSON，但**某个字段**类型或格式不符（整数字段传字符串、时间不是 1.6 格式、金额不是 1.7 字符串、嵌套对象类型错） | **40001 / 400** + `errors[{field, code: "INVALID"}]` | `field` 取 Jackson 异常中的 JSON 路径（snake_case，含数组下标）；路径为空时退回 40002。未知字段忽略，不报错 |
| 查询 / 路径参数类型不符；缺少必填查询参数或请求头 | 40001 / 400 + `errors`（`INVALID` / `REQUIRED`） | 已实现 |
| `Content-Type` 不被接受（415）、`Accept` 无法满足（406）、缺少 Cookie / 路径变量 / multipart 部分等其他 Spring MVC 4xx | 40002 / 400 | 记 WARN，不按 50000 告警 |
| **请求路径含 `;`（路径参数）或 `%`（百分号编码）**（V1.10，CR-T-009 问题 1） | **40401 / 404** | 只看请求路径，不看查询串。本项目全部接口路径段（路径前缀、`{id}`、`{order_no}`、`{code}` 等）只由 ASCII 字母、数字与 `-` `_` `.` 组成，合法客户端不会产生这两种写法；而它们会使「原始路径」与路由匹配用的「规范化路径」不一致，令按路径前缀工作的过滤器（测试辅助令牌、`Origin` 校验、Cookie 端前缀、限流豁免）被绕过。由 `common/web` 在 `RequestIdFilter` 之后、其他过滤器之前的过滤器统一拒绝，全部 profile 生效，记 WARN（不记原始路径之外的参数）。容器自身先行拒绝的（如 Tomcat 对编码斜杠返回 400）保持容器行为。新增路径参数如需非 ASCII 取值，须先走设计澄清 |
| **HTTP 方法不被支持**（405） | **40401 / 404** | 「方法 + 路径」整体视为不存在的接口，与路由不存在同一口径，不返回 `Allow` 头（不暴露接口存在性；维持 T-001 现状） |
| 应用内 multipart 超过上传上限（`MaxUploadSizeExceededException`） | 41301 / 413 | 与网关 41301 同码；各用途的具体大小上限仍由 26002 判定（system.md 4.2） |
| 网关生成（Nginx，应用未参与）：请求体超过 110MB → 41301 / 413；应用不可达或超时 → 50301 / 503 | 同左 | `data: null`；`request_id` 为 Nginx `$request_id`（32 位十六进制，demo / test 中应用也沿用它，architecture.md 6.3 / 6.4） |
| 客户端断开（SSE / 长响应中途断开，`AsyncRequestNotUsableException` 等） | 不写响应体 | 记 DEBUG，不计 50000（T-052 实现） |

### 2.3 模块错误码段与归属
| 段 | 模块 | 典型内容 | 分配方（第二部分接口包） |
|---|---|---|---|
| 10xxx | account 账号与认证、收货地址 | 验证码、登录锁定、账号或密码错误、密码规则、地址上限；10404 地址不存在 | A1 |
| 11xxx | shop 店铺与入驻 | 店铺名称已被使用、申请状态冲突、退货地址至少保留 1 个；11404 店铺不存在 | A1 |
| 12xxx | product 商品与库存 | 上架必填缺失、孤品至少 3 张实物图、规格组合上限、被引用 SKU 不能删除、已锁定不能下架；12404 商品不存在 | A1 |
| 13xxx | culture 文化档案与知识条目 | 已有修订版本、违规下架不能提交、驳回原因长度、该分类下已存在同名条目、发布须有出处；13404 内容不存在；13409 该档案已被处理 | A1 |
| 14xxx | knowledge 知识库 | 来源已更新或下线（打开历史来源时）；14501 文化资料暂时无法获取 | A3 |
| 15xxx | guide AI 导购 | 发送太频繁、导购暂时繁忙、内容为空 / 超长、会话处于人工模式；15404 会话不存在；15501 模型不可用 / 超时 / 达预算 | A3 |
| 16xxx | cs 在线客服 | 图片格式 / 大小 / 张数、订单卡片只能选本店订单、该店铺暂时无法接待、转接失败；16404 会话不存在 | A3 |
| 17xxx | cart 购物车 | 购物车已满（50 件）、该孤品已在购物车中、已达库存上限；17404 购物车商品不存在 | A2 |
| 18xxx | trade 确认订单与订单 | 已被其他买家拍下、库存不足、价格已变化、商品已下架、待支付订单达上限、未勾选七天无理由确认、取消原因、订单已支付、订单已完成、有进行中售后不能确认收货；18404 订单不存在 | A2 |
| 19xxx | payment 支付与退回 | 订单已超时取消、订单已支付、该支付方式暂不可用；19404 支付单不存在；19501 支付通道暂不可用 | A2 |
| 20xxx | fulfillment 履约 | 运单号格式、有待处理的退款申请不能发货、订单已关闭不能发货、已确认收货不能改物流；20501 物流信息暂时无法获取 | A2 |
| 21xxx | aftersale 售后 | 原因不可用、发货前只能全额、退款金额上限、凭证必传、次数上限、已超过售后期、售后处理中、买家已撤销、拒绝理由长度；21404 售后单不存在 | A2 |
| 22xxx | settlement 结算 | 非可结算记录、店铺已冻结暂停结算、部分记录已被结算；22404 记录不存在 | A2 |
| 23xxx | supervise 监管 | 原因长度、已冻结店铺不能再冻结、不满足解除条件 | A3 |
| 24xxx | message 消息 | 消息不存在 / 跳转目标已不存在（24404） | A3 |
| 25xxx | system 业务参数与系统 | 参数超出可调范围、佣金比例最多 2 位小数 | A1 |
| 26xxx | file 文件 | 格式不支持、超过大小、尺寸不符、尺寸过大（26009）、视频超时长、用途不允许、文件不属于当前账号 | A1 |
| 27xxx～39xxx | 预留 | 新模块时由架构师分配 | — |

### 2.4 已预留的业务错误码（第二部分不得改号）
| 错误码 | HTTP | 文案 | 关联 |
|---|---|---|---|
| 18001 | 422 | 请选择取消原因 | REQ-029 规则 1、REQ-029-AC6 / AC7（缺失、空值、系统原因编码、任意字符串均返回此码；CHG-002 要点 2-2） |
| 21001 | 422 | 该商品不支持七天无理由退货，请选择商品质量相关原因 | REQ-034-AC8（孤品订单已发货 / 已完成时选了 4 项以外的原因） |
| 21002 | 422 | 该原因不适用于发货前退款 | REQ-034-AC14 / AC15（订单待发货时原因不在可选范围；孤品选「七天无理由」也走此码；CHG-002 要点 1-3） |
| 19410 | 409 | 支付时间已到 | 支付截止时刻之后（含）点击支付方式或模拟支付「成功 / 失败」，一律按已到期拒绝，与沙箱行为一致（TL-B06 / B07，用户 2026-11-27 决策；码号由 payment.md 分配，本表登记文案） |
| 40001（`field=reason`，`code=REQUIRED`） | 400 | 请选择售后原因 | 售后原因不是 6 项枚举之一（CHG-002 要点 1-3） |

### 2.5 失败响应 `data` 键目录（V1.4 定稿，CR-T-001 澄清 5）
本表汇总全部分册中**失败时带 `data` 的错误码**及其键（规则见 1.4「失败响应的 `data`」）。后端 `ErrorCode` 为每个码声明同样的键集合（coding-standards.md 4.1），T-004 单元测试以本表为期望；前端 shared（T-005）据此定义各码的 `data` 类型。**未列出的码 `data` 为 `null`**。分册与本表冲突时提出设计澄清，不自行改键。

| 错误码 | `data` 键（类型） | 文案占位符 | 分册 |
|---|---|---|---|
| 10001 | `retry_after_seconds`（integer） | `{retry_after_seconds}` | account.md |
| 10006 | `locked_until`（string 时刻）、`minutes`（integer） | `{minutes}` | account.md |
| 10101 | `max`（integer） | — | account.md |
| 11002 | `field`（string） | — | shop.md |
| 11005 | `max`（integer） | — | shop.md |
| 11007 | `problems`（array（object：`field`、`code`、`message`）） | — | shop.md |
| 11409 | `status`（string）、`reviewed_at`（string 时刻） | — | shop.md |
| 12001 | `problems`（同 11007） | — | product.md |
| 12009 | `max`（integer）、`count`（integer） | — | product.md |
| 12010 | `field`（string，JSON 路径） | — | product.md |
| 12011 | `spec_values`（array（string））、`sku_ids`（array（integer）） | — | product.md |
| 12012 | `sku_id`（integer）、`current_stock`（integer） | — | product.md |
| 12409 | `current_status`（string 枚举） | — | product.md |
| 13001 | `archive_version_id`（integer）、`version_no`（integer） | — | culture.md |
| 13003 | `problems`（同 11007） | — | culture.md |
| 13005 | `status`（string 枚举） | — | culture.md |
| 13006 | `field`（string） | — | culture.md |
| 13007 | `problems`（同 11007） | — | culture.md |
| 13409 | `status`（string 枚举）、`reviewed_at`（string 时刻）、`reviewer_name`（string） | — | culture.md |
| 13411 | `status`（string 枚举） | — | culture.md |
| 17003 | `max_quantity`（integer） | — | trade.md |
| 17004 | `state`（string 枚举：`LOCKED` / `INVALID`）、`invalid_reason`（string 枚举 `SOLD` / `OFF_SHELF` / `SOLD_OUT` \| null；`state = LOCKED` 时为 `null`，V1.7） | — | trade.md 4.6 |
| 18003 | `available`（integer） | `{available}` | trade.md |
| 18004 | `current_price`（string 金额） | `{current_price}` | trade.md |
| 18006 | `pending_count`（integer）、`limit`（integer） | `{pending_count}` | trade.md |
| 18007 | `unconfirmed_sku_ids`（array（integer）） | — | trade.md |
| 18011 | `problem_items`（array（object：`sku_id` integer、`problem` string 枚举 `LOCKED` / `OFF_SHELF` / `STOCK_INSUFFICIENT` / `PRICE_CHANGED`、`available` integer \| null、`current_price` string \| null）） | — | trade.md |
| 18413 | `complete_method`（string：`BUYER_CONFIRMED` / `AUTO_CONFIRMED`） | — | trade.md |
| 19003 | `items`（array（object：`order_no` string、`status` string 枚举、`problem` string `PAID` / `CANCELLED` / `EXPIRED`）） | — | payment.md |
| 21004 | `max_amount`（string 金额） | `{max_amount}` | aftersale.md |
| 21005 | `max_qty`（integer） | `{max_qty}` | aftersale.md |
| 21009 | `active_aftersale_no`（string） | — | aftersale.md |
| 22001 | `record_nos`（array（string）） | — | settlement.md |
| 22002 | `shop_ids`（array（integer）） | — | settlement.md |
| 22409 | `record_nos`（array（string）） | — | settlement.md |
| 25001 | `name`、`range_text`、`min_value`、`max_value`、`unit`（均 string） | `{name}`、`{range_text}` | system.md |
| 25409 | `current_value`（string，库中当前值；同一请求重放时即本次新值，API-391「幂等」） | — | system.md（V1.5 补登，RQ-15） |
| 26001 | `allowed`（array（string））、`formats`（string）、`kind_name`（string） | `{formats}`、`{kind_name}` | system.md |
| 26002 | `max_size`（string）、`max_mb`（integer）、`kind_name`（string） | `{kind_name}`、`{max_size}` | system.md |
| 26003 | `min_px`、`width`、`height`（integer） | `{min_px}` | system.md |
| 26004 | `min_px`、`width`、`height`（integer） | `{min_px}` | system.md |
| 26005 | `max_minutes`（integer）、`duration_sec`（integer） | `{max_minutes}` | system.md |
| 26006 | **不带 `data`**（`data: null`；用途是请求方自己传的值，无需回显。V1.5 删除 system.md 原写的 `purpose`，RQ-15） | — | system.md |
| 26007 | `file_id`（integer，按请求中的顺序第一个不满足「存在、本人上传、用途匹配」的文件；页面据此在该文件位置提示，ux-spec 6.14） | — | system.md（V1.5 补登，RQ-15） |
| 26009 | `suggested_side_px`、`width`、`height`（integer） | `{suggested_side_px}` | system.md（V1.11 新增） |
| 50000 | `failed_step`（string，步骤号与错误摘要）——**仅** API-397（test profile）；其他 50000 一律 `data: null` | — | system.md API-397 |

**示例**（成功外的统一响应，字段顺序与 1.4 相同）：

```json
{"code":18413,"message":"订单已完成","data":{"complete_method":"AUTO_CONFIRMED"},"request_id":"5f0c3a9e2b7d41c8a1e6d0b4c9f27a13","server_time":"2026-12-01T14:38:07+08:00"}
```
```json
{"code":18011,"message":"部分商品无法下单，本次未生成任何订单","data":{"problem_items":[{"sku_id":5001,"problem":"LOCKED","available":null,"current_price":null},{"sku_id":5203,"problem":"PRICE_CHANGED","available":null,"current_price":"6900.00"}]},"request_id":"c0a8012e-5f1b-4f7a-9c1e-2b7d1f0a9e33","server_time":"2026-11-21T14:35:12+08:00"}
```
```json
{"code":40001,"message":"参数校验失败","data":null,"errors":[{"field":"tracking_no","code":"PATTERN","message":"运单号需为 6–30 位字母或数字"}],"request_id":"…","server_time":"…"}
```

---

## 3. 接口清单
共 **204** 个接口（业务接口 194 个，仅 `test` profile 的测试辅助接口 10 个：API-397～API-406；API-404～406 由设计澄清 PRE-10 于 2026-12-03 新增）。本表由各分册「接口清单」汇总（2026-11-26 一致性核对），字段含义与权限标注以分册为准；分册与本表不一致时以分册为准并回报架构师修正本表。

| 编号 | 方法 | 路径 | 名称 | 权限 | 关联需求 | 迭代 | 分组 · 分册 |
|---|---|---|---|---|---|---|---|
| API-001 | POST | `/api/v1/buyer/auth/sms-codes` | 买家获取短信验证码 | 游客可用 | REQ-001 | 1A（`BUYER_PASSWORD` S2） | G01 · `api/account.md` |
| API-002 | POST | `/api/v1/buyer/auth/sms-login` | 买家验证码登录（未注册自动注册） | 游客可用 | REQ-001、REQ-044 | 1A（30 天 S4） | G01 · `api/account.md` |
| API-003 | POST | `/api/v1/buyer/auth/password-login` | 买家密码登录 | 游客可用 | REQ-001 | S2 | G01 · `api/account.md` |
| API-004 | POST | `/api/v1/buyer/auth/sms-codes/verify` | 校验验证码（设置 / 修改 / 重置密码第 1 步） | 游客可用 | REQ-001 规则 3 | S2 | G01 · `api/account.md` |
| API-005 | POST | `/api/v1/buyer/auth/password-reset` | 重置密码（忘记密码） | 游客可用 | REQ-001 规则 3 | S2 | G01 · `api/account.md` |
| API-006 | POST | `/api/v1/buyer/auth/logout` | 买家退出登录 | 游客可用 | REQ-001、REQ-016 规则 9、REQ-044 规则 4 | 1A | G01 · `api/account.md` |
| API-007 | GET | `/api/v1/buyer/account/me` | 当前买家（含登录态） | 游客可用 | REQ-001、REQ-044 | 1A | G01 · `api/account.md` |
| API-008 | PATCH | `/api/v1/buyer/account/profile` | 修改昵称 | 买家 | REQ-001 规则 6 | 1A | G01 · `api/account.md` |
| API-009 | PUT | `/api/v1/buyer/account/password` | 设置 / 修改密码 | 买家 | REQ-001 规则 3 | S2 | G01 · `api/account.md` |
| API-010 | GET | `/api/v1/buyer/addresses` | 收货地址列表 | 买家（本人） | REQ-003 | 1A | G01 · `api/account.md` |
| API-011 | GET | `/api/v1/buyer/addresses/{id}` | 收货地址详情 | 买家（本人） | REQ-003 | 1A | G01 · `api/account.md` |
| API-012 | POST | `/api/v1/buyer/addresses` | 新增收货地址 | 买家 | REQ-003 规则 1、4 | 1A | G01 · `api/account.md` |
| API-013 | PUT | `/api/v1/buyer/addresses/{id}` | 修改收货地址 | 买家（本人） | REQ-003 | 1A | G01 · `api/account.md` |
| API-014 | DELETE | `/api/v1/buyer/addresses/{id}` | 删除收货地址 | 买家（本人） | REQ-003 规则 2、3 | 1A | G01 · `api/account.md` |
| API-015 | POST | `/api/v1/buyer/addresses/{id}/set-default` | 设为默认地址 | 买家（本人） | REQ-003 规则 1 | 1A | G01 · `api/account.md` |
| API-016 | GET | `/api/v1/common/regions` | 行政区划（按上级逐级加载） | 任意端，无需登录 | REQ-003、REQ-039、REQ-041 | 1A | G01 · `api/account.md` |
| API-017 | GET | `/api/v1/merchant/auth/login-options` | 商家后台可用登录方式 | 无需登录 | REQ-002 规则 1 | 1A | G01 · `api/account.md` |
| API-018 | POST | `/api/v1/merchant/auth/sms-codes` | 商家 / 申请人获取短信验证码 | 无需登录 | REQ-002、REQ-039 规则 2 | 1A（注册用途 S3） | G01 · `api/account.md` |
| API-019 | POST | `/api/v1/merchant/auth/login` | 商家 / 申请人登录 | 无需登录 | REQ-002、REQ-039 规则 4 | 1A（申请人 S3） | G01 · `api/account.md` |
| API-020 | POST | `/api/v1/merchant/auth/logout` | 商家退出登录 | 商家 / 申请人 | REQ-002 | 1A | G01 · `api/account.md` |
| API-021 | GET | `/api/v1/merchant/auth/me` | 当前商家身份（含店铺与冻结状态） | 商家 / 申请人可用 | REQ-002 规则 3、4、REQ-039 规则 4、REQ-042 规则 2 | 1A | G01 · `api/account.md` |
| API-022 | POST | `/api/v1/ops/auth/login` | 运营登录 | 无需登录 | REQ-002 | 1A | G01 · `api/account.md` |
| API-023 | POST | `/api/v1/ops/auth/logout` | 运营退出登录 | 运营 | REQ-002 | 1A | G01 · `api/account.md` |
| API-024 | GET | `/api/v1/ops/auth/me` | 当前运营身份 | 运营 | REQ-002 | 1A | G01 · `api/account.md` |
| API-040 | GET | `/api/v1/buyer/home` | 首页模块（孤品精选、新品上架） | 游客可用 | REQ-004 规则 1 | 1A | G02 · `api/catalog.md` |
| API-041 | GET | `/api/v1/buyer/categories/{category}/products` | 类目商品列表 | 游客可用 | REQ-004 规则 2～4 | 1A | G02 · `api/catalog.md` |
| API-042 | GET | `/api/v1/buyer/products/{id}` | 商品详情（含文化故事、按状态的展示字段） | 游客可用 | REQ-005、REQ-009 规则 5、REQ-010 规则 2、REQ-014 规则 4、REQ-042 规则 2a | 1A（规格 S2，店铺客服 S3） | G02 · `api/catalog.md` |
| API-043 | GET | `/api/v1/buyer/search` | 商品搜索与筛选 | 游客可用 | REQ-006 | S2 | G02 · `api/catalog.md` |
| API-044 | GET | `/api/v1/buyer/shops/{id}` | 店铺主页信息 | 游客可用 | REQ-007、REQ-041-AC1、REQ-042 规则 2g | S3 | G02 · `api/catalog.md` |
| API-045 | GET | `/api/v1/buyer/shops/{id}/products` | 店内商品列表 | 游客可用 | REQ-007 规则 1 | S3 | G02 · `api/catalog.md` |
| API-046 | GET | `/api/v1/buyer/knowledge-entries` | 知识条目分类列表 | 游客可用 | REQ-015 规则 1、2 | S4 | G02 · `api/catalog.md` |
| API-047 | GET | `/api/v1/buyer/knowledge-entries/{id}` | 知识条目详情（含相关在售商品） | 游客可用 | REQ-013 规则 3、REQ-014 规则 5 落点、REQ-015 规则 3、4 | 1A（相关商品 S4） | G02 · `api/catalog.md` |
| API-070 | GET | `/api/v1/merchant/products` | 商品列表与状态计数 | 商家（本店） | REQ-008 规则 4、6；REQ-009；REQ-042 规则 1；REQ-043 规则 1（`product_id` 定位，S4） | 1A（类型筛选 S2，违规下架与 `product_id` 定位 S4） | G03 · `api/product.md` |
| API-071 | GET | `/api/v1/merchant/products/{id}` | 商品详情（编辑回填） | 商家（本店） | REQ-008、REQ-009、REQ-010 规则 2 | 1A（标准品 S2） | G03 · `api/product.md` |
| API-072 | POST | `/api/v1/merchant/products` | 新建商品（保存为草稿） | 商家，冻结受限 | REQ-008、REQ-009 | 1A（标准品 S2） | G03 · `api/product.md` |
| API-073 | PUT | `/api/v1/merchant/products/{id}` | 保存编辑（整体更新） | 商家（本店），冻结受限 | REQ-008 规则 4、5；REQ-009 规则 2、6 | 1A（标准品 S2） | G03 · `api/product.md` |
| API-074 | PUT | `/api/v1/merchant/products/{id}/description` | 仅修改商品描述 | 商家（本店），冻结受限 | REQ-008 规则 4 | 1A | G03 · `api/product.md` |
| API-075 | POST | `/api/v1/merchant/products/{id}/list` | 上架 | 商家（本店），冻结受限 | REQ-008 规则 2、4；REQ-009；REQ-042 规则 1 | 1A | G03 · `api/product.md` |
| API-076 | POST | `/api/v1/merchant/products/{id}/delist` | 下架 | 商家（本店），冻结受限 | REQ-008 规则 4、REQ-010 规则 2 | 1A | G03 · `api/product.md` |
| API-077 | DELETE | `/api/v1/merchant/products/{id}` | 删除商品 | 商家（本店），冻结受限 | REQ-008 规则 4、REQ-011 规则 7 | 1A | G03 · `api/product.md` |
| API-100 | GET | `/api/v1/merchant/archives/summaries` | 按商品批量查询档案摘要 | 商家（本店） | REQ-011 | 1A | G04 · `api/culture.md` |
| API-101 | GET | `/api/v1/merchant/archives` | 文化档案列表（按商品） | 商家（本店） | REQ-011 规则 6、REQ-012 规则 7 | 1A | G04 · `api/culture.md` |
| API-102 | GET | `/api/v1/merchant/archives/{product_id}` | 档案概览（商品、买家可见性、版本列表、操作记录） | 商家（本店） | REQ-011 规则 1、2、6 | 1A | G04 · `api/culture.md` |
| API-103 | GET | `/api/v1/merchant/archives/{product_id}/versions/{version_id}` | 版本详情 | 商家（本店） | REQ-011 规则 6、REQ-012 规则 7 | 1A | G04 · `api/culture.md` |
| API-104 | POST | `/api/v1/merchant/archives/{product_id}/versions` | 新建档案 / 发起修改（生成草稿版本） | 商家（本店），冻结受限 | REQ-011 规则 1、2、8 | 1A | G04 · `api/culture.md` |
| API-105 | PUT | `/api/v1/merchant/archives/{product_id}/versions/{version_id}` | 保存草稿 | 商家（本店），冻结受限 | REQ-011 规则 5 | 1A | G04 · `api/culture.md` |
| API-106 | POST | `/api/v1/merchant/archives/{product_id}/versions/{version_id}/submit` | 提交审核 | 商家（本店），冻结受限 | REQ-011 规则 3、4；AC1～AC3 | 1A | G04 · `api/culture.md` |
| API-107 | POST | `/api/v1/merchant/archives/{product_id}/versions/{version_id}/withdraw` | 撤回 | 商家（本店），冻结受限 | REQ-011 规则 5、AC4 | 1A | G04 · `api/culture.md` |
| API-108 | POST | `/api/v1/merchant/archives/{product_id}/versions/{version_id}/abandon` | 放弃版本 | 商家（本店），冻结受限 | REQ-011 规则 8、AC5 | 1A | G04 · `api/culture.md` |
| API-109 | GET | `/api/v1/merchant/archives/pattern-options` | 石品花纹可选条目 | 商家 | REQ-011 字段「石品花纹」 | 1A | G04 · `api/culture.md` |
| API-110 | GET | `/api/v1/ops/archive-reviews` | 档案审核列表 | 运营 | REQ-012 规则 1 | 1A | G04 · `api/culture.md` |
| API-111 | GET | `/api/v1/ops/archive-reviews/{version_id}` | 档案审核详情 | 运营 | REQ-012 规则 2、3、7；AC3 | 1A（差异 S2） | G04 · `api/culture.md` |
| API-112 | POST | `/api/v1/ops/archive-reviews/{version_id}/approve` | 审核通过 | 运营 | REQ-012 规则 4、5、7；AC1 | 1A | G04 · `api/culture.md` |
| API-113 | POST | `/api/v1/ops/archive-reviews/{version_id}/reject` | 驳回 | 运营 | REQ-012 规则 3、4、7；AC2 | 1A | G04 · `api/culture.md` |
| API-114 | POST | `/api/v1/ops/archive-reviews/{version_id}/offline` | 下线生效版本 | 运营 | REQ-012 规则 6、7；AC4 | 1A | G04 · `api/culture.md` |
| API-120 | GET | `/api/v1/ops/knowledge-entries` | 知识条目列表与检索 | 运营 | REQ-013 规则 4 | 1A | G04 · `api/culture.md` |
| API-121 | GET | `/api/v1/ops/knowledge-entries/{id}` | 知识条目详情（编辑回填） | 运营 | REQ-013 规则 1 | 1A | G04 · `api/culture.md` |
| API-122 | POST | `/api/v1/ops/knowledge-entries` | 新建条目（草稿） | 运营 | REQ-013 | 1A | G04 · `api/culture.md` |
| API-123 | PUT | `/api/v1/ops/knowledge-entries/{id}` | 保存（草稿 / 修订稿） | 运营 | REQ-013 规则 1；AC3 | 1A | G04 · `api/culture.md` |
| API-124 | POST | `/api/v1/ops/knowledge-entries/{id}/publish` | 发布 / 发布修订稿 / 重新发布 | 运营 | REQ-013 规则 1；AC1、AC2 | 1A | G04 · `api/culture.md` |
| API-125 | POST | `/api/v1/ops/knowledge-entries/{id}/offline` | 下线 | 运营 | REQ-013 规则 3；AC4 | 1A | G04 · `api/culture.md` |
| API-126 | DELETE | `/api/v1/ops/knowledge-entries/{id}` | 删除草稿 | 运营 | REQ-013 规则 2 | 1A | G04 · `api/culture.md` |
| API-140 | GET | `/api/v1/buyer/guide/sessions/current` | 获取当前会话 | 买家 / 游客可用 | REQ-016 规则 8、13 | 1B | G05 · `api/guide.md` |
| API-141 | POST | `/api/v1/buyer/guide/sessions` | 新建会话（新对话） | 买家 / 游客可用 | REQ-016 规则 2、3、5 | 1B | G05 · `api/guide.md` |
| API-142 | POST | `/api/v1/buyer/guide/sessions/{session_id}/messages` | 发送提问并流式返回回答（SSE） | 买家 / 游客可用 | REQ-014、016～021、022 规则 1b / 1c、NFR-003 / 009 / 020；CHG-004：REQ-017-AC12、REQ-018-AC9、REQ-019-AC7、REQ-021-AC2 / AC7 | 1B（各能力按 1.4 开关） | G05 · `api/guide.md` |
| API-143 | PUT | `/api/v1/buyer/guide/sessions/{session_id}/context` | 切换 / 解除上下文 | 买家 / 游客可用 | REQ-016 规则 3、4；REQ-042 规则 2b | 1B | G05 · `api/guide.md` |
| API-144 | POST | `/api/v1/buyer/guide/sessions/claim` | 游客会话归入账号 | 买家 | REQ-016 规则 8、AC4 | 1B（见 GQ-01） | G05 · `api/guide.md` |
| API-145 | GET | `/api/v1/buyer/guide/sessions` | 历史会话列表 | 买家 | REQ-016 规则 8、AC4 | S2 | G05 · `api/guide.md` |
| API-146 | GET | `/api/v1/buyer/guide/sessions/{session_id}` | 会话详情（含消息） | 买家 / 游客可用 | REQ-016 规则 8、13、AC7；REQ-014 规则 5 | 1B | G05 · `api/guide.md` |
| API-147 | GET | `/api/v1/buyer/guide/sessions/{session_id}/messages/{message_id}/sources/{seq}` | 打开回答来源（历史来源状态） | 买家 / 游客可用 | REQ-014 规则 5、AC9；REQ-018 规则 2 | 1B（历史 S2） | G05 · `api/guide.md` |
| API-148 | POST | `/api/v1/buyer/guide/sessions/{session_id}/transfer` | 发起转人工 | 买家 | REQ-022 规则 1～8、AC1～AC6 | S3 | G05 · `api/guide.md` |
| API-149 | POST | `/api/v1/buyer/guide/sessions/{session_id}/return-to-ai` | 返回 AI 导购 | 买家 | REQ-022 规则 7 | S3 | G05 · `api/guide.md` |
| API-150 | PUT | `/api/v1/buyer/guide/sessions/{session_id}/messages/{message_id}/feedback` | 提交 / 修改回答反馈 | 买家 / 游客可用 | REQ-023 规则 1 | S4 | G05 · `api/guide.md` |
| API-151 | GET | `/api/v1/ops/guide-audits/feedbacks` | 反馈列表 | 运营 | REQ-023 规则 2、AC1 | S4 | G05 · `api/guide.md` |
| API-152 | GET | `/api/v1/ops/guide-audits/samples` | 随机抽取回答 | 运营 | REQ-023 规则 3、AC2 | S4 | G05 · `api/guide.md` |
| API-153 | GET | `/api/v1/ops/guide-audits/answers/{message_id}` | 抽检详情 | 运营 | REQ-023 规则 2、AC1；NFR-009 | S4 | G05 · `api/guide.md` |
| API-154 | PUT | `/api/v1/ops/guide-audits/feedbacks/{feedback_id}/audit` | 标记处理结果 | 运营 | REQ-023 规则 2 | S4 | G05 · `api/guide.md` |
| API-170 | GET | `/api/v1/buyer/cs/conversations` | 买家会话列表 | 买家 | REQ-024 规则 2；UQ-02 | S3 | G06 · `api/cs.md` |
| API-171 | POST | `/api/v1/buyer/cs/conversations` | 打开与店铺的会话（联系商家） | 买家 | REQ-024 规则 1、2；REQ-042 规则 2e | S3 | G06 · `api/cs.md` |
| API-172 | GET | `/api/v1/buyer/cs/conversations/{conversation_id}` | 会话详情（买家） | 买家 | REQ-024 规则 5、8；AC4、AC5 | S3 | G06 · `api/cs.md` |
| API-173 | GET | `/api/v1/buyer/cs/conversations/{conversation_id}/messages` | 会话消息（买家） | 买家 | REQ-024 规则 2；REQ-022 规则 4、8 | S3 | G06 · `api/cs.md` |
| API-174 | POST | `/api/v1/buyer/cs/conversations/{conversation_id}/messages` | 发送消息（买家） | 买家 | REQ-024 规则 3、6、7；AC1～AC3；REQ-022-AC2 | S3 | G06 · `api/cs.md` |
| API-175 | POST | `/api/v1/buyer/cs/conversations/{conversation_id}/read` | 标记已读（买家） | 买家 | REQ-024 规则 4 | S3 | G06 · `api/cs.md` |
| API-176 | GET | `/api/v1/buyer/cs/conversations/{conversation_id}/orders` | 可选订单 | 买家 | REQ-024 规则 3 | S3 | G06 · `api/cs.md` |
| API-177 | GET | `/api/v1/buyer/cs/conversations/{conversation_id}/files/{file_id}` | 客服图片下载（买家） | 买家 | REQ-024 规则 3；NFR-007 | S3 | G06 · `api/cs.md` |
| API-178 | GET | `/api/v1/merchant/cs/workbench` | 工作台概况 | 商家 | REQ-024 规则 4、5 | S3 | G06 · `api/cs.md` |
| API-179 | PUT | `/api/v1/merchant/cs/online-status` | 在线 / 离线切换 | 商家 | REQ-024 规则 5；AC4 | S3 | G06 · `api/cs.md` |
| API-180 | GET | `/api/v1/merchant/cs/conversations` | 会话列表（商家） | 商家 | REQ-024 规则 4；AC1；REQ-022-AC1 | S3 | G06 · `api/cs.md` |
| API-181 | GET | `/api/v1/merchant/cs/leave-messages` | 留言列表 | 商家 | REQ-024 规则 6；AC2；REQ-022-AC2 | S3 | G06 · `api/cs.md` |
| API-182 | GET | `/api/v1/merchant/cs/conversations/{conversation_id}` | 会话详情与侧栏 | 商家 | REQ-024 规则 4、9；AC1；REQ-022 规则 4、5；AC1、AC3、AC5 | S3 | G06 · `api/cs.md` |
| API-183 | GET | `/api/v1/merchant/cs/conversations/{conversation_id}/messages` | 会话消息（商家） | 商家 | REQ-024 规则 2、4；REQ-022-AC1、AC3 | S3 | G06 · `api/cs.md` |
| API-184 | POST | `/api/v1/merchant/cs/conversations/{conversation_id}/messages` | 发送消息 / 回复留言（商家） | 商家 | REQ-024 规则 3、6、10；AC2；REQ-043、REQ-045 | S3 | G06 · `api/cs.md` |
| API-185 | POST | `/api/v1/merchant/cs/conversations/{conversation_id}/read` | 标记已读（商家） | 商家 | REQ-024 规则 4；AC1 | S3 | G06 · `api/cs.md` |
| API-186 | GET | `/api/v1/merchant/cs/conversations/{conversation_id}/card-candidates` | 可选卡片（本店商品 / 该买家本店订单） | 商家 | REQ-024 规则 3；C-Q6 | S3 | G06 · `api/cs.md` |
| API-187 | GET | `/api/v1/merchant/cs/conversations/{conversation_id}/files/{file_id}` | 客服图片下载（商家） | 商家 | REQ-024 规则 3；NFR-007 | S3 | G06 · `api/cs.md` |
| API-190 | GET | `/api/v1/buyer/cart` | 购物车列表 | 买家 | REQ-025（含规则 5、AC6，CHG-004）、REQ-010、REQ-042 规则 2a | S2 | G07 · `api/trade.md` |
| API-191 | GET | `/api/v1/buyer/cart/count` | 购物车件数（页头角标） | 买家 | REQ-025 | S2 | G07 · `api/trade.md` |
| API-192 | POST | `/api/v1/buyer/cart/items` | 加入购物车 | 买家 | REQ-025 规则 1～3、5，异常与边界（AC3～AC6，CHG-004） | S2 | G07 · `api/trade.md` |
| API-193 | PATCH | `/api/v1/buyer/cart/items/{cart_item_id}` | 修改数量 | 买家（本人） | REQ-025 规则 5、6，异常与边界（AC6，CHG-004） | S2 | G07 · `api/trade.md` |
| API-194 | POST | `/api/v1/buyer/cart/items/batch-delete` | 删除购物车商品（单条 / 批量） | 买家（本人） | REQ-025 规则 6 | S2 | G07 · `api/trade.md` |
| API-195 | POST | `/api/v1/buyer/cart/clear-invalid` | 清除失效商品 | 买家 | REQ-025 规则 5（AC6，CHG-004） | S2 | G07 · `api/trade.md` |
| API-196 | POST | `/api/v1/buyer/checkouts` | 创建确认订单（立即购买 / 购物车结算） | 买家 | REQ-026、REQ-027、REQ-010 规则 6 | 1A（购物车 S2） | G07 · `api/trade.md` |
| API-197 | POST | `/api/v1/buyer/orders` | 提交订单（含拆单） | 买家 | REQ-026、REQ-027、REQ-010 | 1A（拆单 S2） | G07 · `api/trade.md` |
| API-198 | GET | `/api/v1/buyer/orders` | 买家订单列表 | 买家（本人） | REQ-030 规则 1、2 | 1A | G07 · `api/trade.md` |
| API-199 | GET | `/api/v1/buyer/orders/counts` | 买家订单各状态计数 | 买家（本人） | REQ-030 | 1A | G07 · `api/trade.md` |
| API-200 | GET | `/api/v1/buyer/orders/{order_no}` | 买家订单详情 | 买家（本人） | REQ-030 规则 3、REQ-026 规则 8、REQ-028、REQ-029 规则 6 | 1A | G07 · `api/trade.md` |
| API-201 | POST | `/api/v1/buyer/orders/{order_no}/cancel` | 取消订单 | 买家（本人待支付订单） | REQ-029 规则 1、3、4；REQ-027 规则 7 | 1A | G07 · `api/trade.md` |
| API-202 | POST | `/api/v1/buyer/orders/{order_no}/confirm-receipt` | 确认收货 | 买家（本人） | REQ-033 规则 1～5、异常与边界（AC5，CHG-004）；NFR-018；REQ-036 | 1A | G07 · `api/trade.md` |
| API-230 | GET | `/api/v1/buyer/payments/cashier` | 收银台信息 | 买家（本人订单） | REQ-028 规则 1、2、10；REQ-027 规则 2；REQ-046 规则 2 | 1A（合并 S2，沙箱 S4） | G08 · `api/payment.md` |
| API-231 | POST | `/api/v1/buyer/payments` | 发起支付（含合并支付） | 买家（本人订单） | REQ-028 规则 3、9、12；REQ-027 规则 2、7（AC6 前置，CHG-004）；REQ-046 规则 3、AC6（回归清单，payment.md 7.1） | 1A（合并 S2，沙箱 S4） | G08 · `api/payment.md` |
| API-232 | POST | `/api/v1/buyer/payments/{pay_no}/mock-result` | 模拟支付结果（成功 / 失败） | 买家（本人支付单） | REQ-028 规则 3～5 | 1A | G08 · `api/payment.md` |
| API-233 | GET | `/api/v1/buyer/payments/{pay_no}` | 支付结果查询（含沙箱「确认中」） | 买家（本人支付单） | REQ-028 规则 4；REQ-046 规则 3 | 1A（确认中 S4） | G08 · `api/payment.md` |
| API-234 | POST | `/api/v1/callbacks/payments/alipay-sandbox` | 支付宝沙箱异步通知 | 支付通道（验签） | REQ-046 规则 1、4；REQ-028 规则 4、6～8 | S4 | G08 · `api/payment.md` |
| API-235 | GET | `/api/v1/ops/refund-exceptions` | 退款异常列表 | 运营 | REQ-035 规则 7；REQ-028 规则 11；REQ-046 规则 5 | 1A（售后退款 S2，沙箱 S4） | G08 · `api/payment.md` |
| API-236 | GET | `/api/v1/ops/refund-exceptions/{biz_no}` | 退款异常详情 | 运营 | 同上 | 同上 | G08 · `api/payment.md` |
| API-237 | POST | `/api/v1/ops/refund-exceptions/{biz_no}/retry` | 重新发起退款 / 退回 | 运营 | REQ-035 规则 7（AC4）；REQ-028 规则 11（AC8）；4.2.9 | 同上 | G08 · `api/payment.md` |
| API-250 | GET | `/api/v1/merchant/orders` | 商家订单列表 | 商家（本店） | REQ-031 规则 1、2；REQ-029 规则 6（取消原因） | 1A | G09 · `api/fulfillment.md` |
| API-251 | GET | `/api/v1/merchant/orders/counts` | 商家订单各状态计数（含待发货角标） | 商家（本店） | REQ-031 规则 1 | 1A | G09 · `api/fulfillment.md` |
| API-252 | GET | `/api/v1/merchant/orders/{order_no}` | 商家订单详情 | 商家（本店） | REQ-031 规则 2、7、8；REQ-030-AC4；REQ-046 规则 4 | 1A | G09 · `api/fulfillment.md` |
| API-253 | POST | `/api/v1/merchant/orders/{order_no}/ship` | 发货 | 商家（本店） | REQ-031 规则 3～5、8；REQ-033 规则 2 | 1A | G09 · `api/fulfillment.md` |
| API-254 | PUT | `/api/v1/merchant/orders/{order_no}/shipment` | 修改物流信息 | 商家（本店） | REQ-031 规则 6；REQ-032 规则 4 | 1A | G09 · `api/fulfillment.md` |
| API-255 | GET | `/api/v1/merchant/orders/{order_no}/logistics` | 物流轨迹（商家） | 商家（本店） | REQ-032 | 1B | G09 · `api/fulfillment.md` |
| API-256 | GET | `/api/v1/buyer/orders/{order_no}/logistics` | 物流轨迹（买家） | 买家（本人） | REQ-032；REQ-030-AC2 | 1B | G09 · `api/fulfillment.md` |
| API-270 | GET | `/api/v1/buyer/order-items/{order_item_id}/aftersale-options` | 售后可申请信息（可选类型与原因由服务端计算） | 买家（本人） | REQ-034 规则 2～6、11；CHG-002 要点 1-2、附带决策 2 | S2 | G10 · `api/aftersale.md` |
| API-271 | POST | `/api/v1/buyer/aftersales` | 提交售后申请（含修改后重新申请） | 买家（本人） | REQ-034 | S2 | G10 · `api/aftersale.md` |
| API-272 | GET | `/api/v1/buyer/aftersales` | 买家售后列表 | 买家（本人） | REQ-034 规则 10 | S2 | G10 · `api/aftersale.md` |
| API-273 | GET | `/api/v1/buyer/aftersales/{aftersale_no}` | 买家售后详情 | 买家（本人） | REQ-034、REQ-035 规则 6～7；REQ-046 规则 5 | S2 | G10 · `api/aftersale.md` |
| API-274 | POST | `/api/v1/buyer/aftersales/{aftersale_no}/cancel` | 撤销申请 | 买家（本人） | REQ-034 规则 8 | S2 | G10 · `api/aftersale.md` |
| API-275 | POST | `/api/v1/buyer/aftersales/{aftersale_no}/return-shipment` | 填写退货物流 | 买家（本人） | REQ-034 规则 7 | S2 | G10 · `api/aftersale.md` |
| API-276 | GET | `/api/v1/merchant/aftersales` | 商家售后列表 | 商家（本店） | REQ-035 规则 1 | S2 | G10 · `api/aftersale.md` |
| API-277 | GET | `/api/v1/merchant/aftersales/counts` | 商家售后各状态计数 | 商家（本店） | REQ-035 规则 1 | S2 | G10 · `api/aftersale.md` |
| API-278 | GET | `/api/v1/merchant/aftersales/{aftersale_no}` | 商家售后详情 | 商家（本店） | REQ-035；REQ-034（原因 / 凭证展示）；REQ-046 规则 5 | S2 | G10 · `api/aftersale.md` |
| API-279 | POST | `/api/v1/merchant/aftersales/{aftersale_no}/agree` | 同意（仅退款 / 退货退款确认退货地址） | 商家（本店） | REQ-035 规则 2、6 | S2 | G10 · `api/aftersale.md` |
| API-280 | POST | `/api/v1/merchant/aftersales/{aftersale_no}/reject` | 拒绝 | 商家（本店） | REQ-035 规则 2 | S2 | G10 · `api/aftersale.md` |
| API-281 | POST | `/api/v1/merchant/aftersales/{aftersale_no}/confirm-receipt` | 确认收到退货 | 商家（本店） | REQ-035 规则 4、6 | S2 | G10 · `api/aftersale.md` |
| API-282 | POST | `/api/v1/merchant/aftersales/{aftersale_no}/inspection-fail` | 验货不通过 | 商家（本店） | REQ-035 规则 4 | S2 | G10 · `api/aftersale.md` |
| API-300 | GET | `/api/v1/ops/settlements` | 运营结算台账列表 | 运营 | REQ-036 规则 4、REQ-037 规则 1、REQ-042 规则 2f | 1A（可结算等流转 S2） | G11 · `api/settlement.md` |
| API-301 | GET | `/api/v1/ops/settlements/summary` | 运营台账汇总（台账汇总、按状态、平台代收） | 运营 | REQ-036 规则 4、REQ-037 规则 7 | 1A（按状态、平台代收 S2） | G11 · `api/settlement.md` |
| API-302 | GET | `/api/v1/ops/settlements/{record_no}` | 运营结算记录详情 | 运营 | REQ-036 规则 2、REQ-037 规则 2～5 | 1A（调整明细、批次 S2） | G11 · `api/settlement.md` |
| API-303 | POST | `/api/v1/ops/settlements/execute` | 执行结算（单条 / 按店铺批量） | 运营 | REQ-037 规则 4、5 | S2 | G11 · `api/settlement.md` |
| API-304 | GET | `/api/v1/ops/settlements/settleable-selection` | 某店铺全部可结算记录（批量选择用） | 运营 | REQ-037 规则 4 | S2 | G11 · `api/settlement.md` |
| API-305 | GET | `/api/v1/ops/settlements/shop-options` | 店铺筛选选项 | 运营 | REQ-036 规则 4 | 1A | G11 · `api/settlement.md` |
| API-306 | GET | `/api/v1/ops/settlement-batches` | 结算批次列表 | 运营 | REQ-037 规则 4 | S2 | G11 · `api/settlement.md` |
| API-307 | GET | `/api/v1/ops/settlement-batches/{batch_no}` | 结算批次明细 | 运营 | REQ-037 规则 4、5 | S2 | G11 · `api/settlement.md` |
| API-308 | GET | `/api/v1/merchant/settlements` | 商家结算台账列表（本店） | 商家（本店） | REQ-037 规则 6 | S2 | G11 · `api/settlement.md` |
| API-309 | GET | `/api/v1/merchant/settlements/summary` | 商家台账汇总（本店） | 商家（本店） | REQ-037 规则 6、AC5 | S2 | G11 · `api/settlement.md` |
| API-310 | GET | `/api/v1/merchant/settlements/{record_no}` | 商家结算记录详情（本店） | 商家（本店） | REQ-036、REQ-037 规则 3、4、6 | S2 | G11 · `api/settlement.md` |
| API-320 | POST | `/api/v1/merchant/register` | 商家申请账号注册（并以申请人身份登录） | 无需登录 | REQ-039 规则 1、2、5 | S3 | G12 · `api/shop.md` |
| API-321 | GET | `/api/v1/merchant/application` | 查看本人入驻申请 | 申请人可用 | REQ-039 规则 3、4；REQ-040 规则 4 | S3 | G12 · `api/shop.md` |
| API-322 | PUT | `/api/v1/merchant/application` | 保存入驻申请草稿 | 申请人可用 | REQ-039 规则 3 | S3 | G12 · `api/shop.md` |
| API-323 | POST | `/api/v1/merchant/application/submit` | 提交入驻申请 | 申请人可用 | REQ-039（规则 3、5；AC1、AC2、AC4） | S3 | G12 · `api/shop.md` |
| API-324 | POST | `/api/v1/merchant/application/withdraw` | 撤回入驻申请 | 申请人可用 | REQ-039 规则 3 | S3 | G12 · `api/shop.md` |
| API-330 | GET | `/api/v1/ops/applications` | 入驻审核列表 | 运营 | REQ-040 规则 1；REQ-039-AC1 | S3 | G12 · `api/shop.md` |
| API-331 | GET | `/api/v1/ops/applications/{id}` | 入驻审核详情 | 运营 | REQ-040 规则 2、5 | S3 | G12 · `api/shop.md` |
| API-332 | POST | `/api/v1/ops/applications/{id}/approve` | 审核通过（开通店铺） | 运营 | REQ-040（规则 3、4、5；AC1、AC3）、REQ-039 规则 6 | S3 | G12 · `api/shop.md` |
| API-333 | POST | `/api/v1/ops/applications/{id}/reject` | 驳回 | 运营 | REQ-040（规则 3、5；AC2、AC3） | S3 | G12 · `api/shop.md` |
| API-340 | GET | `/api/v1/merchant/shop` | 店铺信息 | 商家（本店） | REQ-041 规则 1～4 | S3 | G12 · `api/shop.md` |
| API-341 | PUT | `/api/v1/merchant/shop/profile` | 修改店铺展示信息 | 商家（本店），冻结受限 | REQ-041（规则 1、2；AC1、AC3） | S3 | G12 · `api/shop.md` |
| API-342 | GET | `/api/v1/merchant/shop/return-addresses` | 退货地址列表 | 商家（本店，冻结可读） | REQ-041 规则 1；REQ-035 规则 2 | S2（列表）/ S3 | G12 · `api/shop.md` |
| API-343 | POST | `/api/v1/merchant/shop/return-addresses` | 新增退货地址 | 商家（本店），冻结受限 | REQ-041 规则 1 | S3 | G12 · `api/shop.md` |
| API-344 | PUT | `/api/v1/merchant/shop/return-addresses/{id}` | 修改退货地址 | 商家（本店），冻结受限 | REQ-041 规则 1 | S3 | G12 · `api/shop.md` |
| API-345 | DELETE | `/api/v1/merchant/shop/return-addresses/{id}` | 删除退货地址 | 商家（本店），冻结受限 | REQ-041（规则 1；AC2） | S3 | G12 · `api/shop.md` |
| API-346 | POST | `/api/v1/merchant/shop/return-addresses/{id}/set-default` | 设为默认退货地址 | 商家（本店），冻结受限 | REQ-041 规则 1 | S3 | G12 · `api/shop.md` |
| API-350 | GET | `/api/v1/ops/supervision/products` | 商品监管列表 | 运营 | REQ-042 规则 1 | S4 | G13 · `api/supervise.md` |
| API-351 | GET | `/api/v1/ops/supervision/products/{product_id}` | 商品监管详情 | 运营 | REQ-042 规则 1、4；REQ-043 异常与边界 | S4 | G13 · `api/supervise.md` |
| API-352 | POST | `/api/v1/ops/supervision/products/{product_id}/violation-off` | 违规下架 | 运营 | REQ-042 规则 1、4；AC1、AC8；REQ-043 规则 1、AC4 | S4 | G13 · `api/supervise.md` |
| API-353 | POST | `/api/v1/ops/supervision/products/{product_id}/violation-lift` | 解除违规 | 运营 | REQ-042 规则 1、4；AC8；REQ-043 规则 1、异常与边界、AC4、AC5、AC7 | S4 | G13 · `api/supervise.md` |
| API-354 | GET | `/api/v1/ops/supervision/shops` | 店铺监管列表 | 运营 | REQ-042 规则 2 | S4 | G13 · `api/supervise.md` |
| API-355 | GET | `/api/v1/ops/supervision/shops/{shop_id}` | 店铺监管详情 | 运营 | REQ-042 规则 2、4 | S4 | G13 · `api/supervise.md` |
| API-356 | POST | `/api/v1/ops/supervision/shops/{shop_id}/freeze` | 冻结店铺 | 运营 | REQ-042 规则 2、4；AC2、AC6、AC7；REQ-043 规则 1、AC6 | S4 | G13 · `api/supervise.md` |
| API-357 | POST | `/api/v1/ops/supervision/shops/{shop_id}/unfreeze` | 解除冻结 | 运营 | REQ-042 规则 2、4；AC3、AC5；REQ-043 规则 1、异常与边界、AC6、AC7 | S4 | G13 · `api/supervise.md` |
| API-358 | GET | `/api/v1/ops/supervision/orders` | 订单监管列表 | 运营 | REQ-042 规则 3 | S4 | G13 · `api/supervise.md` |
| API-359 | GET | `/api/v1/ops/supervision/orders/{order_no}` | 订单监管详情（只读） | 运营 | REQ-042 规则 3、AC4；REQ-030-AC4；REQ-046-AC2、AC5 | S4 | G13 · `api/supervise.md` |
| API-360 | GET | `/api/v1/ops/supervision/orders/{order_no}/logistics` | 订单物流（只读） | 运营 | REQ-032（运营只读）、AC1、AC3 | S4 | G13 · `api/supervise.md` |
| API-361 | GET | `/api/v1/ops/supervision/aftersales` | 售后监管列表 | 运营 | REQ-042 规则 3；REQ-035（只读） | S4 | G13 · `api/supervise.md` |
| API-370 | GET | `/api/v1/buyer/notices` | 买家消息列表 | 买家 | REQ-043 规则 1、2 | S2 | G14 · `api/message.md` |
| API-371 | GET | `/api/v1/buyer/notices/unread-count` | 买家未读数 | 买家 | REQ-043 规则 2、AC3 | S2 | G14 · `api/message.md` |
| API-372 | POST | `/api/v1/buyer/notices/{notice_id}/open` | 打开消息（标记已读并取跳转目标） | 买家 | REQ-043 规则 2、异常与边界、AC1 | S2 | G14 · `api/message.md` |
| API-373 | POST | `/api/v1/buyer/notices/read-all` | 买家全部已读 | 买家 | REQ-043 规则 2、AC3 | S2 | G14 · `api/message.md` |
| API-374 | GET | `/api/v1/merchant/notices` | 商家消息列表 | 商家 | REQ-043 规则 1、2 | S2 | G14 · `api/message.md` |
| API-375 | GET | `/api/v1/merchant/notices/unread-count` | 商家未读数 | 商家 | REQ-043 规则 2、AC3 | S2 | G14 · `api/message.md` |
| API-376 | POST | `/api/v1/merchant/notices/{notice_id}/open` | 打开消息（商家） | 商家 | REQ-043 规则 1、2、异常与边界、AC2、AC4、AC6 | S2 | G14 · `api/message.md` |
| API-377 | POST | `/api/v1/merchant/notices/read-all` | 商家全部已读 | 商家 | REQ-043 规则 2、AC3 | S2 | G14 · `api/message.md` |
| API-378 | GET | `/api/v1/merchant/dashboard` | 商家首页（店铺概况与待办） | 商家 | REQ-002-AC1；REQ-042 规则 2（冻结说明）；UQ-03 | 1A | G14 · `api/message.md` |
| API-379 | GET | `/api/v1/ops/dashboard` | 运营首页待办 | 运营 | REQ-002；UQ-03 | 1A | G14 · `api/message.md` |
| API-380 | GET（WebSocket 升级） | `/api/v1/buyer/ws` | 买家实时推送通道 | 买家 | REQ-043、REQ-024、REQ-045 | S2 | G14 · `api/message.md` |
| API-381 | GET（WebSocket 升级） | `/api/v1/merchant/ws` | 商家实时推送通道 | 商家 | REQ-043、REQ-024 规则 5 | S2 | G14 · `api/message.md` |
| API-390 | GET | `/api/v1/ops/params` | 业务参数列表 | 运营 | REQ-038 | S3 | G15 · `api/system.md` |
| API-391 | PUT | `/api/v1/ops/params/{code}` | 修改业务参数 | 运营 | REQ-038（规则 1～3；AC1～AC3） | S3 | G15 · `api/system.md` |
| API-392 | GET | `/api/v1/ops/params/history` | 参数修改历史 | 运营 | REQ-038（规则 3；AC4） | S3 | G15 · `api/system.md` |
| API-393 | POST | `/api/v1/{buyer\|merchant\|ops}/files` | 上传文件 | 按端（见 4.2 用途白名单） | REQ-008/009/011/013/024/034/035/039/041 | 1A | G15 · `api/system.md` |
| API-394 | GET | `/api/v1/{buyer\|merchant\|ops}/files/{file_id}/content` | 下载私有文件 | 按端，签名鉴权 | NFR-007、ADR-011 | 1A | G15 · `api/system.md` |
| API-395 | GET | `/api/v1/common/dicts` | 公共字典 | 任意端，无需登录 | 横切（枚举中文名） | 1A | G15 · `api/system.md` |
| API-396 | GET | `/api/v1/common/desktop/latest` | Windows 客户端最新版本 | 任意端，无需登录 | REQ-044（规则 1、6；AC4） | S4 | G15 · `api/system.md` |
| API-397 | POST | `/api/v1/test-support/reset` | 测试辅助：重置为种子数据 | 仅 `test` profile | 测试（6.6 可测试性） | 1A | G15 · `api/system.md` |
| API-398 | PUT | `/api/v1/test-support/params/{code}` | 测试辅助：运行时覆盖参数 | 仅 `test` profile | 测试（C-07 分钟级参数） | 1A | G15 · `api/system.md` |
| API-399 | PUT | `/api/v1/test-support/guide-faults` | 测试辅助：导购故障注入 | 仅 `test` profile | REQ-017-AC3 / AC11、REQ-020 异常、REQ-021-AC7 / AC8、NFR-013 | 1B | G15 · `api/system.md` |
| API-400 | PUT | `/api/v1/test-support/guide-limits` | 测试辅助：导购限流与预算临时调整 | 仅 `test` profile | REQ-016-AC10、REQ-021-AC12、NFR-020 | 1B | G15 · `api/system.md` |
| API-401 | POST | `/api/v1/test-support/payments/notify` | 测试辅助：注入支付通知（payment.md 第 7 节；重复时返回 `DUPLICATE`，仅响应取值） | 仅 `test` profile | REQ-028-AC3 / AC4 / AC6 / AC7 / AC9、REQ-027-AC6、REQ-042-AC7、REQ-029-AC5 | 1A | G15 · `api/system.md` |
| API-402 | PUT | `/api/v1/test-support/payment-channel-modes` | 测试辅助：模拟支付通道行为开关（payment.md 第 7 节；含 `mock_create_mode`） | 仅 `test` profile | REQ-029-AC4 / AC5、REQ-028-AC8、REQ-028 规则 9、REQ-035-AC4、REQ-037-AC7、REQ-046-AC4、NFR-013 | 1A | G15 · `api/system.md` |
| API-403 | PUT | `/api/v1/test-support/logistics-modes` | 测试辅助：模拟物流行为开关（fulfillment.md 第 7 节） | 仅 `test` profile | REQ-032-AC1 / AC3 | 1B | G15 · `api/system.md` |
| API-404 | PUT | `/api/v1/test-support/clock` | 测试辅助：可推进时钟（PRE-10） | 仅 `test` profile | NFR-018；REQ-002-AC3；绝对时刻类 AC（REQ-020-AC5 / AC7 / AC8、REQ-030-AC4、REQ-043-AC2）；NFR-009 / NFR-014 / REQ-043 保留期 | 1A | G15 · `api/system.md` |
| API-405 | PUT | `/api/v1/test-support/sms-modes` | 测试辅助：模拟短信行为开关（PRE-10） | 仅 `test` profile | REQ-001 异常与边界、NFR-013 | 1A | G15 · `api/system.md` |
| API-406 | PUT | `/api/v1/test-support/access-limits` | 测试辅助：通用 IP 限流临时调整（PRE-10） | 仅 `test` profile | 1.14（42901）；NFR-001～NFR-004 执行条件 | 1A | G15 · `api/system.md` |

---

## 4. 接口分组目录
| 分组 | 分组名 | 分册文件 | 路径前缀 | 编号段 | 覆盖需求 | 对应页面 | 接口包 |
|---|---|---|---|---|---|---|---|
| G01 | 账号与地址 | `docs/03-design/api/account.md` | `/api/v1/buyer/auth/`、`/api/v1/buyer/account/`、`/api/v1/buyer/addresses`、`/api/v1/merchant/auth/`、`/api/v1/ops/auth/`、`/api/v1/common/regions` | API-001～API-039 | REQ-001、REQ-002、REQ-003、REQ-039（申请账号登录与申请人身份）、REQ-044（保持登录） | PG-050、PG-051、PG-052、PG-053、PG-054、PG-011-L1 / L2、PG-101、PG-201 | A1 |
| G02 | 买家端浏览与知识浏览 | `docs/03-design/api/catalog.md` | `/api/v1/buyer/home`、`/api/v1/buyer/categories`、`/api/v1/buyer/products`、`/api/v1/buyer/search`、`/api/v1/buyer/shops`、`/api/v1/buyer/knowledge-entries` | API-040～API-069 | REQ-004、REQ-005、REQ-006、REQ-007、REQ-013（规则 3）、REQ-014（规则 4、5 的落点页）、REQ-015 | PG-001、PG-002、PG-003、PG-004、PG-005、PG-044、PG-045 | A1 |
| G03 | 商家商品管理 | `docs/03-design/api/product.md` | `/api/v1/merchant/products` | API-070～API-099 | REQ-008、REQ-009、REQ-010（商家侧限制） | PG-110、PG-111、PG-112 | A1 |
| G04 | 文化档案与知识条目 | `docs/03-design/api/culture.md` | `/api/v1/merchant/archives`、`/api/v1/ops/archive-reviews`、`/api/v1/ops/knowledge-entries` | API-100～API-139 | REQ-011、REQ-012、REQ-013、REQ-014（审核通过的生效说明） | PG-113、PG-114、PG-210、PG-211、PG-212、PG-213 | A1 |
| G05 | AI 导购与抽检 | `docs/03-design/api/guide.md` | `/api/v1/buyer/guide/`、`/api/v1/ops/guide-audits` | API-140～API-169 | REQ-014（规则 5、6）、REQ-016、REQ-017、REQ-018、REQ-019、REQ-020、REQ-021、REQ-022（发起转人工）、REQ-023 | PG-040、PG-041、PG-250 | A3 |
| G06 | 在线客服 | `docs/03-design/api/cs.md` | `/api/v1/buyer/cs/`、`/api/v1/merchant/cs/` | API-170～API-189 | REQ-022（接收转接、AI 记录）、REQ-024 | PG-042、PG-042-L1 / L2、PG-130、PG-130-L1 | A3 |
| G07 | 购物车、下单与买家订单 | `docs/03-design/api/trade.md` | `/api/v1/buyer/cart`、`/api/v1/buyer/checkouts`、`/api/v1/buyer/orders` | API-190～API-229 | REQ-010、REQ-025、REQ-026、REQ-027（拆单）、REQ-029、REQ-030、REQ-033 | PG-010、PG-011、PG-020、PG-021、PG-021-L1 / L2 | A2 |
| G08 | 支付与退款异常 | `docs/03-design/api/payment.md` | `/api/v1/buyer/payments`、`/api/v1/callbacks/payments/`、`/api/v1/ops/refund-exceptions` | API-230～API-249 | REQ-027（合并支付）、REQ-028、REQ-035（规则 7 运营重试）、REQ-046 | PG-012、PG-012-L1、PG-013、PG-014、PG-233、PG-233-L1 | A2 |
| G09 | 商家订单与履约 | `docs/03-design/api/fulfillment.md` | `/api/v1/merchant/orders`、`/api/v1/buyer/orders/{order_no}/logistics` | API-250～API-269 | REQ-031、REQ-032 | PG-120、PG-120-L1、PG-121、PG-121-L1、PG-021（物流区块） | A2 |
| G10 | 售后 | `docs/03-design/api/aftersale.md` | `/api/v1/buyer/aftersales`、`/api/v1/buyer/order-items/{id}/aftersale-options`、`/api/v1/merchant/aftersales` | API-270～API-299 | REQ-034、REQ-035 | PG-022、PG-023、PG-023-L1 / L2、PG-122、PG-123、PG-123-L1 / L2 | A2 |
| G11 | 结算台账 | `docs/03-design/api/settlement.md` | `/api/v1/ops/settlements`、`/api/v1/ops/settlement-batches`、`/api/v1/merchant/settlements` | API-300～API-319 | REQ-036、REQ-037 | PG-230、PG-230-L1、PG-231、PG-232、PG-232-L1、PG-140、PG-141 | A2 |
| G12 | 入驻与店铺 | `docs/03-design/api/shop.md` | `/api/v1/merchant/register`、`/api/v1/merchant/application`、`/api/v1/ops/applications`、`/api/v1/merchant/shop` | API-320～API-349 | REQ-039、REQ-040、REQ-041 | PG-102、PG-103、PG-150、PG-150-L1、PG-220、PG-221、PG-221-L1 | A1 |
| G13 | 平台监管 | `docs/03-design/api/supervise.md` | `/api/v1/ops/supervision/` | API-350～API-369 | REQ-042（含订单与售后只读、REQ-032 运营只读物流） | PG-240、PG-240-L1、PG-241、PG-241-L1、PG-242、PG-243 | A3 |
| G14 | 站内消息、推送与待办 | `docs/03-design/api/message.md` | `/api/v1/buyer/notices`、`/api/v1/merchant/notices`、`/api/v1/merchant/dashboard`、`/api/v1/ops/dashboard`、`/api/v1/buyer/ws`、`/api/v1/merchant/ws` | API-370～API-389 | REQ-043、REQ-045；首页待办计数（UQ-03） | PG-043、PG-055、PG-063、PG-104、PG-131、PG-202 | A3 |
| G15 | 系统与公共 | `docs/03-design/api/system.md` | `/api/v1/ops/params`、`/api/v1/{buyer\|merchant\|ops}/files`、`/api/v1/common/dicts`、`/api/v1/common/desktop/latest`、`/api/v1/test-support/`（仅 test） | API-390～API-409 | REQ-038、REQ-044（版本检测）、文件上传（REQ-008/009/011/013/024/034/035/039/041 共用） | PG-260、PG-060、PG-061、PG-062 | A1 |

- API-410 及以后预留，由架构师按需分配。

### 4.1 编号使用情况（2026-11-26 一致性核对）
| 分组 | 分组名 | 编号段 | 已使用（个数） | 已使用编号 | 保留（未使用，只能本组使用） |
|---|---|---|---|---|---|
| G01 | 账号与地址 | API-001～API-039 | 24 | API-001～API-024 | API-025～API-039 |
| G02 | 买家端浏览与知识浏览 | API-040～API-069 | 8 | API-040～API-047 | API-048～API-069 |
| G03 | 商家商品管理 | API-070～API-099 | 8 | API-070～API-077 | API-078～API-099 |
| G04 | 文化档案与知识条目 | API-100～API-139 | 22 | API-100～API-114、API-120～API-126 | API-115～API-119、API-127～API-139 |
| G05 | AI 导购与抽检 | API-140～API-169 | 15 | API-140～API-154 | API-155～API-169 |
| G06 | 在线客服 | API-170～API-189 | 18 | API-170～API-187 | API-188～API-189 |
| G07 | 购物车、下单与买家订单 | API-190～API-229 | 13 | API-190～API-202 | API-203～API-229 |
| G08 | 支付与退款异常 | API-230～API-249 | 8 | API-230～API-237 | API-238～API-249 |
| G09 | 商家订单与履约 | API-250～API-269 | 7 | API-250～API-256 | API-257～API-269 |
| G10 | 售后 | API-270～API-299 | 13 | API-270～API-282 | API-283～API-299 |
| G11 | 结算台账 | API-300～API-319 | 11 | API-300～API-310 | API-311～API-319 |
| G12 | 入驻与店铺 | API-320～API-349 | 16 | API-320～API-324、API-330～API-333、API-340～API-346 | API-325～API-329、API-334～API-339、API-347～API-349 |
| G13 | 平台监管 | API-350～API-369 | 12 | API-350～API-361 | API-362～API-369 |
| G14 | 站内消息、推送与待办 | API-370～API-389 | 12 | API-370～API-381 | API-382～API-389 |
| G15 | 系统与公共 | API-390～API-409 | 17 | API-390～API-406（API-404～406 为 PRE-10 新增） | API-407～API-409 |

- 各组保留编号只能由本组后续使用（变更单或设计澄清时分配），不跨组借用。
- **事件载荷**：通知类事件（database.md 5.19 中消费方为 message 的事件）的载荷字段与站内消息 / 桌面通知文案模板由 G14（A3）在 `api/message.md` 统一定义；`refund.requested` 的载荷由 G08（A2）在 `api/payment.md` 定义。生产这些事件的分组只在「副作用」中引用事件类型，并按 message.md 的要求提供载荷字段。
- 跨组复用的结构（商品实时状态、订单 / 售后摘要、来源跳转目标、文件对象）由主责分组定义一次，其他分组引用（architecture.md 第 12 节交接点）。
- 主要接口示意（供第二部分参考，编号与路径以分册为准）：

  | 分组 | 示意 |
  |---|---|
  | G01 | 买家获取验证码、验证码登录、密码登录（S2）、设置 / 修改 / 重置密码（S2）、退出、当前用户、修改昵称；地址增删改查与设默认；商家 / 运营登录与退出；行政区划 |
  | G02 | 首页模块、类目商品列表、商品详情（含文化故事、按状态的展示字段）、搜索（S2）、店铺主页（S3）、知识条目详情、知识分类浏览（S4） |
  | G03 | 商家商品列表与筛选、新建 / 编辑孤品与标准品、上架、下架、删除、库存修改 |
  | G04 | 档案列表、版本详情、保存草稿、提交、撤回、放弃、发起修改；审核列表、审核详情（含差异，S2）、通过、驳回、下线；知识条目列表与检索、新建、编辑（修订稿）、发布、下线、重新发布、删除草稿 |
  | G05 | 当前会话、新建会话、发送消息（SSE）、历史会话列表与详情（S2）、打开历史来源、反馈（S4）、发起转人工（S3）、返回 AI；抽检列表、详情、标记处理结果、随机抽取（S4） |
  | G06 | 买家会话列表、会话消息、发送消息、可选订单列表、标记已读；商家工作台会话列表、留言列表、侧栏信息、发送消息、在线切换 |
  | G07 | 购物车增删改查、清除失效；创建确认订单会话（立即购买 / 购物车）、提交订单；买家订单列表、详情、取消、确认收货 |
  | G08 | 收银台信息、发起支付、模拟支付结果、支付结果查询（含沙箱「确认中」）、支付通知回调；退款异常列表、详情、重新发起 |
  | G09 | 商家订单列表与角标、订单详情、发货、修改物流、物流轨迹（买家 / 商家） |
  | G10 | 售后可申请信息（可选类型与原因由服务端计算，CHG-002 要点 1-2）、提交申请、买家售后列表与详情、撤销、填写退货物流；商家售后列表、详情、同意、拒绝、确认收到退货、验货不通过 |
  | G11 | 运营台账列表与汇总、记录详情（调整明细、批次）、执行结算（单条 / 按店铺批量）、批次列表与明细；商家台账列表与汇总、记录详情 |
  | G12 | 申请账号注册、入驻申请保存 / 提交 / 撤回 / 查看；入驻审核列表、详情、通过、驳回；店铺信息查看与修改、退货地址增删改与设默认 |
  | G13 | 商品监管列表与详情、违规下架、解除违规；店铺监管列表与详情、冻结、解除冻结；订单与售后监管列表与只读详情 |
  | G14 | 消息列表、未读数、标记已读、全部已读；商家 / 运营首页待办计数；WebSocket 事件定义 |
  | G15 | 业务参数查看与修改、修改历史；文件上传与私有文件下载；公共字典；客户端最新版本；测试辅助（仅 test） |

---

## 5. 接口详情
见第 4 节各分册（第二部分补充）。
