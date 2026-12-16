# 接口分册 G15 · 系统与公共（system）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.12 |
| 状态 | 已评审 |
| 负责角色 | 架构师（接口包 A1） |
| 依据 | PRD V1.4（CHG-004：REQ-046-AC6）；api.md V0.4（1.10 文件上传、1.13、2.3 的 25xxx / 26xxx 段、G15 编号段 API-390～409）、architecture.md V0.4（3.4 StoragePort、6.5 配置管理、ADR-010 / 011）、database.md V0.4（4.47 sys_param、4.48、4.49 sys_file、sys_param、sys_operation_log、sys_file、5.15 文件用途、5.16 业务参数、5.17 操作日志动作）、PRD V1.2（REQ-038、REQ-044 规则 1 / 6、4.3 业务参数，以及 REQ-008/009/011/013/024/034/035/039/041 的文件规则）、交互说明 V1.1（PG-260、PG-060、PG-061、PG-062、ux-spec 6.14 / 6.17）；设计澄清 PRE-10（测试用例总纲 docs/06-test/test-cases.md 9.2 B 类，用户 2026-12-03 决定）；设计澄清（CR-T-006）：代码评审记录 docs/05-dev/reviews/CR-T-006.md 待确认 1、api.md V1.8 1.8 / 1.14；设计澄清（CR-T-008）：代码评审记录 docs/05-dev/reviews/CR-T-008.md 第 1 轮、architecture.md V1.9 3.5；设计澄清（T-009 开发）：开发上报 6 项、architecture.md V1.11 6.5 / 13.18、database.md V1.7、设计澄清（T-010 开发）；设计澄清（CR-T-010 第 1、2 轮）：代码评审记录 docs/05-dev/reviews/CR-T-010.md |
| 更新日期 | 2026-12-16 |

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿：本组错误码（25xxx 参数、26xxx 文件，客服图片文案按 ux-spec 5.7.7）；11 个接口（业务参数查看 / 修改 / 修改历史、文件上传、私有文件下载、公共字典、客户端最新版本、测试辅助：数据重置、参数覆盖、导购故障注入、导购限流与预算调整（配合 A3 guide.md））；共享结构「文件对象」与各用途的上传规则表 | 架构师 | — |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：(1) 分配测试辅助接口 API-401 注入支付通知、API-402 模拟支付通道行为开关、API-403 模拟物流行为开关（来自 payment.md / fulfillment.md 第 7 节），API-404～409 保留；(2) 新增 4.3 共享结构 `OperationRecord`（与 trade.md 1.2.4 取字段并集，字段名 `operation_records`）；(3) API-391 操作日志对象标识改为 `target_id = sys_param.id`，与 database.md 4.48 一致 | 架构师 | — |
| V0.3 | 2026-11-28 | 处理技术评审 design-review-v0.4：TL-B03（API-397～403 统一令牌校验，不符返回 HTTP 404 无响应体，错误码写法统一）；TL-A09（写明 API-397 重置步骤）；TL-B04（字段与列名同名：`param_value`、`min_value`、`max_value`、`value_scale`、`is_ops_editable`、`unit` 取库内取值；FileRef 的 `mime_type`、`size_bytes`、`duration_sec`）；TL-B15（类型只用 JSON 类型名）；TL-B20（第 3 节表格断开、依据版本）；TL-B19（422 / 409 口径核对，无改号） | 架构师 | design-review-v0.4 |
| V0.4 | 2026-11-28 | 框架定稿后的跟进（design-review-v0.4）：类型写法按 api.md V0.4 1.4 统一为 `object（结构名）` / `array（元素类型）`（TL-B15 跟进） | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-12-03 | 设计澄清 PRE-10（测试工具缺口，test-cases.md 9.2 B 类）：(1) 新增 API-404 可推进时钟（RQ-04、TF-Q02、QA-07、RQ-03）、API-405 模拟短信行为开关（RQ-09）、API-406 通用限流临时调整（RQ-05）；API-407～409 仍保留；(2) 第 1 节新增测试请求头 `X-Test-Client-IP`（构造多来源 IP，QA-08）；(3) API-397 增加 `clock_at`（重置后把时钟设到指定时刻）与 `fixtures`（test 专用夹具，首个为 REQ-014-AC7 店铺简介），重置范围补时钟、短信与通用限流覆盖；(4) API-398 写明只接受整数分钟（TF-Q02(3)）；(5) API-401 `handle_result` 重复注入返回 `DUPLICATE`（仅响应取值，不落库）并附 `original_handle_result`（TF-Q04）；(6) API-402 新增 `mock_create_mode`（TF-Q03，19501）；(7) 新增第 7 节「测试工具缺口澄清结论」（含 NFR-002 数据来源、沙箱故障构造与豁免） | 架构师 | 设计澄清 PRE-10 |
| V1.2 | 2026-12-03 | CHG-004 联动（已批准，PRD V1.4）项 12：API-404「作用范围」补「外部系统的时间」——支付宝沙箱 `time_expire` 按剩余时长换算（payment.md API-231 第 5 步），沙箱回归期间不建议推进时钟。接口契约不变 | 架构师 | CHG-004 |
| V1.3 | 2026-12-05 | 设计澄清（RISK-07 ②（test-cases.md RQ-14）、CR-T-003 偏差 ⑧；接口契约只放宽校验）：(1) API-397 `clock_at` 下限由「种子最晚时刻 `SEED_LATEST_AT`」改为 `CLOCK_AT_MIN = 2026-10-01T00:00:00+08:00`，使 REQ-030-AC4、REQ-020-AC5 / AC7 / AC8 等早于种子最晚时刻的绝对时刻类 AC 可按原日期执行（消除与 API-404 说明的矛盾），并写明种子行出现「未来时刻」时的判读口径；(2) API-397 新增第 3a 步：`DEMO` 重置后按实际文件重新回填 `sys_file` 演示图片的 `sha256` / `size_bytes`；(3) API-404 `set_to` 回拨的错误改为 40001 字段级 `errors`（`CLOCK_BACKWARD`），与 api.md V1.4 1.4 一致 | 架构师 | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07） |
| V1.4 | 2026-12-05 | 设计澄清 RQ-15（与 api.md V1.5 2.5 对齐）：25409 `current_value`、26007 `file_id` 保留并登记到 api.md 2.5（26007 写明多文件时取第一个不满足的）；26006 删除 `data` 中的 `purpose`，改为不带 `data`；API-391「幂等」对 `data.current_value` 的引用保持有效 | 架构师 | 设计澄清 RQ-15 |
| V1.5 | 2026-12-08 | 设计澄清（CR-T-006；**接口契约不变，无新错误码**）：(1) 第 1 节写明测试辅助令牌判定只有一份（`inkstone.test-support.token`，拦截器、`X-Test-Client-IP`、限流豁免共用）；(2) 第 1 节新增：test profile 下带有效令牌的 `/api/v1/test-support/**` 不受通用 IP 限流（api.md V1.8 1.14，由 T-131 实现），API-406 说明同步；(3) API-404「不随时钟变化」中幂等键改为「处理中」占位 60 秒 / 首次结果 10 分钟（api.md V1.8 1.8） | 架构师 | 设计澄清（CR-T-006） |
| V1.6 | 2026-12-09 | 设计澄清（CR-T-008 转架构师 3、4；**接口契约不变，无新参数、字段与错误码**）：API-404 `run_jobs = DEADLINE_SCAN` 的执行口径改为与扫描器一致的键集续批——每个任务按「截止时刻, ID」遍历全部到期记录一遍（某批不足 100 条或满 20 批即结束），失败或被他人锁住的记录本次不重试，`processed` 只计实际落库；扫描器自动运行开关不影响本接口 | 架构师 | 设计澄清（CR-T-008） |
| V1.7 | 2026-12-09 | 设计澄清（T-009 开发；**无新错误码，表结构不变**；API-398 增加可选请求参数 `item`、响应回显 `item`）：(1) API-397 第 2 步写明清空**全部 51 张表（含禁删表与 `sys_region`）**，`sys_region` 随 base 种子恢复，与 database.md V1.7 8.1 统一（原 8.1 写「除 `sys_region` 外」）；(2) API-397 新增「重置参与方」表：第 1 / 5 / 7 步由各模块经 `system/port/TestDataResetListener` 参与，种子账号密码（T-012）、知识片段补建（T-048）、可见来源快照（T-049）及各测试开关的承接任务与执行顺序；(3) API-398 重写：按参数逐项列出可覆盖项与单位——P-10 / P-11 用 `item` 指定子项（P-10 `ttl` 分钟 / `resend_interval` 秒 / `daily_limit` 次，P-10 位数不可覆盖；P-11 `lock_duration` 分钟（缺省）/ `max_failures` 次），P-13 改为**整数秒**；P-12、P-18 不经本接口（→ API-400），P-07 随 P-03 均返回 40001；P-01～P-09 越界时同步放宽 `min_value` / `max_value`（`ck_sys_param_range`，仅测试库，重置恢复）；(4) 4.3 `OperationRecord` 写明 `operator_name` 的取值口径与前端「申请人（…）」的判定（`operator_type = MERCHANT` 且 `action` 为 `APPLICATION_SUBMIT` / `APPLICATION_WITHDRAW`）；(5)**补充（CR-T-009 第 1 轮转架构师事项）**：第 1 节新增「测试辅助路径的判定」——按规范化（去路径参数、解码）后的路径段判定，令牌过滤器、重置闸门、通用限流豁免共用同一判定工具；含 `;` 或 `%` 的请求路径由 api.md V1.10 2.2 统一按「不存在的接口」拒绝；(6) API-397 第 1 步增加库名校验（`inkstone_test`）、在途请求归零等待与「暂停超时即本步失败」（各 10 秒） | 架构师 | 设计澄清（T-009 开发）、CR-T-009 第 1 轮 |
| V1.8 | 2026-12-16 | 设计澄清（T-010 开发）（**接口数量与表结构不变，新增错误码 26009**）：(1) 缩略图格式由 webp 改为 JPEG（现有组件不能编码 webp；**用户 2026-12-16 确认**），新增 4.4「图片与视频的处理规则」，写明命名、缩放、透明底、失败与删除口径；(2) 缩略图应用 EXIF 方向，`width` / `height` 改为按显示方向；(3) 像素上限 jpg / png 5100 万、webp 1600 万、边长 20,000，超限用新码 26009 说明原因与可用尺寸，大图独占解码名额；(4) 26008 登记动图 webp、四通道 JPEG、读不出时长的 mp4；(5) API-394 写明缩略图 `Content-Type` 与「签名地址不得保存」 | 架构师 | 设计澄清（T-010 开发） |
| V1.9 | 2026-12-16 | 设计澄清（CR-T-010 第 1 轮）（**接口数量、参数、响应字段与表结构不变，无新错误码**）：(1) 4.4 新增「解码资源」：JPEG 扫描段不超过 32（超过 → 26008）、取样目标约 1600 万像素、按像素数与解码字节数决定独占、解码字节数以增大取样步长控制在 128 MiB 以内（不因此拒绝）、等待名额最多 20 个请求（超过立即 26501）；(2) 26009 的 `suggested_side_px` 由固定值（7000 / 4000）改为按图片比例计算；(3) API-393 增加按账号限流（买家 20 次 / 分、商家与运营 60 次 / 分，42901），并写明前端同时上传不超过 3 张；(4) 4.4「拒绝的内容」补扫描段过多的 JPEG、盒长度为 0 的 mp4；(5) 4.2 写明申请人 40302 由 T-095 实现 | 架构师 | 设计澄清（CR-T-010 第 1 轮） |
| V1.10 | 2026-12-16 | 设计澄清（T-010 返工）（**接口数量、参数、响应字段与表结构不变，无新错误码**，登记已实现的防护口径）：4.4「拒绝的内容」补两类 JPEG，均返回 26008，且在读取宽高与取得解码名额之前判断（同时超尺寸时返回 26008 而不是 26009）：(1) 标记段总数超过 1000；(2) 首个 EOI 之前没有图像 | 架构师 | 设计澄清（T-010 返工） |
| V1.11 | 2026-12-16 | 设计澄清（CR-T-010 第 2 轮）（**接口数量、参数、响应字段与表结构不变，无新错误码**）：(1) 4.4「解码资源」改写为「处理资源」：图片与视频的内容解析全部放进独立子进程，超时 20 秒强制结束，自带内存上限，同一时刻只处理一个文件；(2) 删除按 JPEG 构造设置的三项限制（扫描段 ≤ 32、标记段 ≤ 1000、首个 EOI 前必须有图像）与「独占名额」规则，由子进程的超时与内存上限统一覆盖；(3) 同一账号的文件依次处理，同时处理中的上传不超过 3 个，超过返回 42901；(4) 26008、26501 的适用情形与 API-393 校验顺序相应调整。webp 仍接受 | 架构师 | 设计澄清（CR-T-010 第 2 轮） |
| V1.12 | 2026-12-16 | 设计澄清（T-010 第 2 次返工）（**只更正 4.4「处理资源」第 3 条的表述，接口、参数、字段、错误码与等待机制均不变**）：原写「他人每次最多多等 20 秒，仍能成功」不准确，更正为单个账号持续上传恶意文件时他人只传 1 张仍成功（实测最长 26.8 秒）、一次传多张部分得到 26501（实测 3 张中 2 张）；项目经理已决定接受，上云前复核 | 架构师 | 设计澄清（T-010 第 2 次返工） |

---

## 1. 本组约定
- **业务参数**：P-01～P-06、P-08、P-09 存 `sys_param`（Redis 缓存，修改即删缓存），Sprint 3 起运营可改；P-07 随 P-03；P-10～P-18 为技术配置（`application-*.yml` + 环境变量），接口只读展示（database.md 5.16）。时长类参数**以分钟为单位**传输与存储；佣金比例为字符串百分数（api.md 1.7）。参数修改**只影响之后新开始的计时与之后支付成功的订单**——截止时刻与比例快照在计时开始 / 支付成功时写入业务表（database.md 1.4），因此修改参数不需要任何回溯处理（REQ-038 规则 1、2）。
- **文件**：上传一个请求一个文件；以文件头魔数识别格式，不信任扩展名和 `Content-Type`；图片读取实际宽高；视频读取时长；图片生成 400px / 800px 宽的 JPEG 缩略图（规则见 4.4，V1.8）。公开文件随机文件名、经 Nginx `/files/` 直出；私有文件只经 API-394 下载（ADR-011）。上传后 24 小时未被业务对象引用的文件由清理任务删除（architecture.md 3.5）。
- **测试辅助接口（API-397～API-406，`/api/v1/test-support/**`）通用规则**（TL-B03）：只在 `test` profile 注册路由，演示与开发环境不存在；每个请求必须带请求头 `X-Test-Support-Token`，值等于环境变量 `INKSTONE_TEST_SUPPORT_TOKEN`（未配置该变量时全部拒绝）。令牌缺失或不符时由拦截器在解析参数之前直接返回 **HTTP 404、无响应体**（不使用统一响应结构，与路由不存在无法区分），不记录参数；通过后再按各接口规则校验，参数错误返回 40001。各接口「错误码」一栏统一写作「40001；令牌不符 → HTTP 404（无响应体）」。全部测试辅助状态（参数覆盖、时钟、各类开关）都只在 `test` profile 存在，API-397 重置时一并恢复默认；`dev` / `demo` profile 下对应的 Bean 不装配（实现以 `@Profile("test")` 区分，T-131 / T-009 的 DoD 含「非 test profile 不存在」测试）。
  - **令牌判定只有一份**（V1.5，设计澄清（CR-T-006））：配置项 `inkstone.test-support.token`（← `INKSTONE_TEST_SUPPORT_TOKEN`，只写在 `application-test.yml`，空值 = 一律无效；architecture.md 6.5）。本节的拦截器、`X-Test-Client-IP`（`ClientIpResolver`）与下述通用限流豁免使用**同一个判定**（非 test profile 恒为无效、常量时间比较），不另读环境变量、不另加属性名。
  - **测试辅助路径的判定**（V1.7，CR-T-009 问题 1）：「是否测试辅助路径」一律按**规范化后的路径**判定——去掉各段的路径参数（`;…`）、百分号解码、在应用上下文内的路径（与 Spring MVC 路由匹配同一口径，如 `UrlPathHelper` / `ServletRequestPathUtils` 得到的查找路径），再按**路径段**比较前三段是否为 `api`、`v1`、`test-support`；不得用原始 `getRequestURI()` 做字符串前缀判断。`common/web` 提供唯一的判定工具（如 `TestSupportPaths.matches(request)`），**令牌过滤器、重置闸门过滤器（API-397）与通用 IP 限流豁免（T-131）共用它**，不各写一份。另，含 `;` 或 `%` 的请求路径在全部 profile 下已被统一拒绝（api.md V1.10 2.2），本判定是第二道防线。必测：`/api/v1/test-support;a=b/reset`、`/api/v1;x/test-support/reset`、`/api/v1/%74est-support/reset` 无令牌 → 不执行重置（得到 404）。
  - **不受通用 IP 限流**（V1.5，api.md V1.8 1.14）：test profile 下带有效令牌的 `/api/v1/test-support/**` 请求不计入、也不受通用 IP 限流（42901），保证在测试机流量超限时仍能调用 API-406 / API-397；令牌缺失或不符的请求照常计数（随后得到 HTTP 404）。豁免只针对本组路径，带令牌的业务接口照常计数。
- **测试请求头 `X-Test-Client-IP`**（PRE-10，QA-08 / RQ-05）：仅 `test` profile 生效，且**同一请求必须带有效的 `X-Test-Support-Token`**；满足时，应用的客户端 IP 解析器（`common/web` `ClientIpResolver`）以该头的值作为本次请求的客户端 IP（必须是合法的 IPv4 / IPv6 字面量，否则忽略该头），作用于通用 IP 限流（42901）、导购每 IP 限流（15001）与日志中的客户端 IP。该头可用于**任何业务接口**（不只 `/test-support/**`）；令牌缺失或不符时业务接口不返回 404，只是忽略该头、按 `X-Real-IP` 处理。`dev` / `demo` profile 永远忽略该头。用途：在一台测试机上构造多个来源 IP（REQ-016-AC10「不同 IP 的用户」、并发类用例）。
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
| 26006 | 422 | 不支持的上传用途 | —（V1.4 删除原写的 `purpose`，RQ-15） | API-393 | api.md 1.10 按端白名单 |
| 26007 | 422 | 文件无效或已过期，请重新上传 | `{"file_id": 123}`（多个文件时为按请求顺序第一个不满足的） | 所有引用 `file_id` 的业务接口（G03、G04、G06、G10、G12 等） | api.md 1.10「文件不属于当前账号」 |
| 26008 | 422 | 文件已损坏或无法识别，请重新选择 | — | API-393 | 魔数可识别但无法解码；另含动图 webp、CMYK 等四通道 JPEG、读不出时长或没有视频轨的 mp4，以及处理超过 20 秒或超出子进程内存上限的文件（4.4，V1.11） |
| 26009 | 422 | 图片尺寸过大，请将长边缩小到 {suggested_side_px} 像素以内后重新上传 | `{"suggested_side_px": 8200, "width": 12000, "height": 9000}` | API-393 | 像素数或边长超过解码上限；建议值按图片比例计算（4.4，V1.9） |
| 26404 | 404 | 文件不存在 | — | API-394 | 越权与不存在同码（NFR-007） |
| 26501 | 503 | 上传失败，请重试 | — | API-393 | StoragePort 失败（architecture.md 3.4 降级「单张提示原因」）；已有 20 个请求在等待处理、等待超过 30 秒，或处理子进程启动失败 / 异常退出（4.4，V1.11） |

- 超过网关上限（110MB）由 Nginx 拒绝，返回通用 41301「文件过大」。
- 25006～25399、26010～26399 等未列出的码预留。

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
| API-404 | PUT | `/api/v1/test-support/clock` | 测试辅助：可推进时钟（PRE-10） | 仅 `test` profile | NFR-018；REQ-002-AC3；REQ-020-AC5 / AC7 / AC8、REQ-030-AC4、REQ-043-AC2 等绝对时刻类 AC；NFR-009 / NFR-014 / REQ-043 保留期；ux-spec 6.13 重放 | — | 1A |
| API-405 | PUT | `/api/v1/test-support/sms-modes` | 测试辅助：模拟短信行为开关（PRE-10） | 仅 `test` profile | REQ-001 异常与边界（短信能力不可用）、NFR-013 | — | 1A |
| API-406 | PUT | `/api/v1/test-support/access-limits` | 测试辅助：通用 IP 限流临时调整（PRE-10） | 仅 `test` profile | api.md 1.14（42901）；NFR-001～004 并发 / 性能用例的执行条件 | — | 1A |

API-407～API-409 预留给后续测试辅助接口（一致性核对 2026-11-26 分配了 API-401～API-403；设计澄清 PRE-10 于 2026-12-03 分配了 API-404～API-406）。

## 4. 共享结构（供其他分组引用）

### 4.1 文件对象 `FileRef`
所有返回图片、视频、凭证、资质的接口都用本结构（列表类接口为节省体积可只返回 `file_id`、`url`、`thumb_url`）。

| 字段 | 类型 | 说明 |
|---|---|---|
| `file_id` | integer | `sys_file.id` |
| `purpose` | string | 用途（database.md 5.15） |
| `visibility` | string | `PUBLIC` / `PRIVATE` |
| `url` | string | 公开文件：`/files/pub/…`（Nginx 直出，随机文件名）；私有文件：`/api/v1/{端}/files/{file_id}/content?exp={unix 秒}&sig={签名}`（见 API-394） |
| `thumb_url` | string \| null | 图片 800px 宽缩略图地址（JPEG，4.4；私有文件同样带签名）；视频为 `null` |
| `thumb_small_url` | string \| null | 图片 400px 宽缩略图（JPEG，4.4；列表卡片用）；视频为 `null` |
| `mime_type` | string | 识别出的 MIME：`image/jpeg`、`image/png`、`image/webp`、`video/mp4` |
| `size_bytes` | integer | 字节数 |
| `width` / `height` | integer \| null | 图片或视频**按显示方向**的像素尺寸（V1.8）：JPEG 带 EXIF 方向 5～8、mp4 视频轨带 90° / 270° 旋转时为宽高互换后的值，与浏览器实际显示的宽高比一致 |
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

- 申请人（入驻未通过）只能使用 `QUALIFICATION`、`WORKS_IMAGE`；申请人身份调用其他用途返回 40302（api.md 1.2「申请人可用」；申请人登录在 Sprint 3 才有，由 T-095 实现并测试，此前不会出现，V1.9）。已开通店铺的商家仍可上传这两种用途（无业务引用时 24 小时后清理）。
- 张数上限（实物图 3–15、档案配图 ≤ 9、凭证 ≤ 6、客服每次 ≤ 3 等）由**引用方业务接口**校验，上传接口不计张数。

---

### 4.3 操作记录 `OperationRecord`（全部分组的「操作记录 / 处理记录」统一使用，2026-11-26 一致性核对新增）
数据来自 `sys_operation_log`（database.md 4.48、5.17），部分条目可由状态字段派生（如结算「冻结期满 · 保持待结算」）。响应字段名统一为 `operation_records`（数组，时间倒序）。

| 字段 | 类型 | 说明 |
|---|---|---|
| `occurred_at` | string | 时刻 |
| `operator_type` | string | `BUYER` / `MERCHANT` / `OPS` / `SYSTEM`（database.md 5.1） |
| `operator_name` | string \| null | 买家昵称 / 店铺名（审核通过前为申请的店铺名）/ 运营账号——**名称本身，不含「买家（」等固定写法**；`SYSTEM` 为 null；买家视图中运营为 null（前端显示「平台」）。服务端由 `sys_operation_log.operator_name` 展示名快照取回（database.md V1.7 4.48 取回规则） |
| `action` | string | 动作编码（database.md 5.17） |
| `action_label` | string | 动作中文名（服务端按 database.md 5.17「含义」列映射，便于后台直接展示） |
| `note` | string \| null | 说明：原因、修改前 → 修改后、不符要点、批次号等（已按视图脱敏） |

前端按 ux-spec 6.17 渲染操作人：「买家（{昵称}）」「申请人（{店铺名}）」「{店铺名}」「运营管理员（{账号}）」「系统」。**「申请人」与「商家」的区分**（V1.7，设计澄清（T-009 开发））：`operator_type = MERCHANT` 且 `action` 为 `APPLICATION_SUBMIT` / `APPLICATION_WITHDRAW`（入驻申请对象上由商家发起的动作，只发生在审核通过前）时渲染为「申请人（{operator_name}）」，其余 `MERCHANT` 一律渲染为 `{operator_name}`；不按名称文字判断。

### 4.4 图片与视频的处理规则（V1.8，设计澄清（T-010 开发））
**缩略图（格式为 JPEG，用户 2026-12-16 确认，architecture.md 13.21）**
- 每张图片生成两张：`{thumb_key}_400.jpg`、`{thumb_key}_800.jpg`，`thumb_key` = 原图存储键去掉扩展名，与原图在同一可见性目录。原图格式不变；无论原图是 jpg、png 还是 webp，缩略图一律为 JPEG。
- 宽度 = min(400 或 800, 显示宽度)，按比例缩放，不放大；先转为 sRGB 三通道，**透明部分铺白色**；JPEG 质量 0.82；输出只含像素，不带 EXIF 等任何元数据。
- 缩略图由校验时已解码的图像生成，不重复解码原图。取样步长见「处理资源」。
- 生成或写入失败按 26501 处理：已写入的原图与缩略图全部删除，不插入 `sys_file`。删除文件时（上传失败回滚、24 小时未引用清理）三个文件一起删除。

**方向**
- 缩略图按 JPEG 的 EXIF 方向（1～8）旋转 / 翻转后输出；读不到或取值非法时按 1（不旋转）处理，不因此拒绝上传。png / webp 不处理方向。原图内容不改，方向由浏览器按 EXIF 显示。
- `width` / `height` 取显示方向（4.1）；26003、26004 的判断与方向无关，其 `data` 中的宽高同样取显示方向。

**像素上限**（在子进程内、解码之前判断；超出返回 26009）

| 格式 | 像素数上限 | 边长上限 |
|---|---|---|
| jpg / png | 5100 万（51,000,000；含 8192 × 6144 的手机 5000 万像素照片） | 20,000 |
| webp | 1600 万（16,000,000；解码器不能边解边取样，约 20 字节 / 像素） | 20,000 |

- `suggested_side_px`（V1.9 改为按比例计算）= min(20000, 长边 × √(像素数上限 ÷ 像素数))，向下取整到百位，即「保持比例缩小时，长边不超过它就能通过」。例：12000 × 9000 → 8200；3000 × 20000 → 18400；800 × 25000 → 20000。原来的固定值 7000 / 4000 虽然也能通过，但会让长条描述图缩到宽度只有二三百像素、文字无法辨认。

**处理资源**（V1.11 改写，CR-T-010 第 2 轮；依据与实测见 architecture.md ADR-016、13.24）

目的：任何上传内容——包括尚未发现的畸形构造——只能让**这一次上传**失败，不能拖垮应用或长期占住处理能力。不再逐格式识别恶意构造。

1. **独立子进程**：图片的读宽高、解码、生成缩略图，以及 mp4 的解析，全部在子进程中进行，一个文件一个子进程，处理完即退出。应用主进程只判断大小、按文件头 12 字节识别格式，**不得**用任何图片 / 视频解析库打开上传内容。
2. **上限**（子进程外部强制，与格式无关）：

   | 项 | 值 | 超过时 |
   |---|---|---|
   | 处理时长（从启动子进程算起） | 20 秒 | 强制结束 → 26008 |
   | 子进程堆 | 512MB | 子进程溢出退出 → 26008 |
   | 同时运行的子进程 | 1 个（先到先得） | 排队 |
   | 等待时长（含等本账号前一个文件） | 30 秒 | 26501 |
   | 等待的请求数 | 20 个（近似值） | 立即 26501 |

   等待 30 秒 + 处理 20 秒小于网关读超时 60 秒。等待数用于约束临时文件：每个请求最多占 2 份。
3. **同一账号依次处理**：一个账号的前一个文件处理完，下一个才进入全局排队。这样单个账号的文件不会连续占满处理能力，但**不能消除对他人的影响**（V1.12 更正）：单个账号持续上传恶意文件时，他人每次只传 1 张仍能成功（实测最长等待 26.8 秒）；他人一次传多张时，30 秒等待包含等本账号前一个文件，且攻击者的下一个文件会排在他人第 2 张之前，部分图片可能等满 30 秒返回 26501（实测同时传 3 张，1 张成功、2 张 26501）。停止攻击后自动恢复，重试即可。演示环境接受；上云前复核（可选办法：等本账号前一个文件的时间不计入 30 秒，需同时核对网关读超时 60 秒）。
4. **每账号同时处理中的上传不超过 3 个**（「端 + 账号」，图片与视频合计），超过立即返回 42901。从应用收完请求体开始计，到响应之前结束，因此与「同一页面同时上传不超过 3 张」一致：单个页面批量传图不会触发；同一账号开两个窗口同时批量传图时可能有个别失败，重试即可。
5. **取样步长**（jpg / png；webp 不取样；在子进程内计算，用于控制正常大图的内存）依次按：
   - `step = max(1, min(⌈√(像素数 ÷ 16,000,000)⌉, ⌊显示宽度 ÷ 800⌋))`，即取到约 1600 万像素，但取样后的显示宽度不低于大缩略图的宽度；
   - 解码字节数 = 取样后的宽 × 高 × 解码器输出的每像素字节数（8 位 RGB 为 3、RGBA 为 4，16 位 RGBA 为 8）。若超过 **128 MiB**（134,217,728），逐次 `step + 1` 直到不超过。**不因此拒绝上传**：只有宽 800～1599 且很长的 16 位 PNG 会触及，代价是 800px 缩略图可能略虚（取样后最窄约 420px）。

| 子进程的结局 | 返回 | 日志 |
|---|---|---|
| 正常结束，内容可用 | 成功，继续检查尺寸 / 时长 | — |
| 正常结束，内容不可用 | 26008 或 26009（由子进程给出，含 `data`） | DEBUG |
| 超时被结束；堆溢出（退出码 3）；被系统因内存终止（退出码 137） | 26008 | WARN，含端、账号、用途、格式、大小、原因 |
| 无法启动；其他退出码；没有结果或结果无法读取 | 26501 | ERROR，含退出码与子进程输出的前 20 行 |

| 典型文件 | step | 含进程启动的实测耗时（应用镜像） |
|---|---|---|
| 4000 × 3000 照片（JPEG） | 1 | 0.9 秒 |
| 8192 × 6144 照片（JPEG，普通 / 渐进式） | 2 | 1.2 秒 / 4～6 秒 |
| 2000 × 1600 webp | — | 1.3 秒 |
| 4000 × 4000 有损 webp（无透明 / 有透明，接近上限） | — | 5～7 秒 / 7～11 秒 |
| 1599 × 20000 PNG（16 位 RGBA） | 2 | 2.5 秒 |
| mp4 | — | 0.4 秒 |

**拒绝的内容**
- 动图 webp → 26008。四通道（CMYK / YCCK）JPEG → 26008：JDK 能解码，但转 RGB 后明显偏色，须显式判断。没有视频轨、读不出时长的 mp4 → 26008。
- **不再限制** JPEG 的扫描段数、标记段数，也不再单独拒绝「首个 EOI 之前没有图像」的 JPEG（V1.9、V1.10 的三项规则删除，V1.11）：它们只为防止长时间占用，可被同类构造绕过，现由第 2 条统一覆盖；能在时限内解码的按正常图片处理。
- 盒长度写为 0（「延伸到文件末尾」）的 mp4 → 26008（V1.9，维持现状）：只见于录制未正常结束的极少数文件，所用解析组件不支持，重新导出即可。
- `.mov`（QuickTime）、HEIC / AVIF → 26001（不在允许格式内）。

**元数据**：原图按上传的字节原样保存，其中的 EXIF（可能含拍摄位置）目前不去除；是否去除待用户决定（architecture.md 13.21）。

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
- **说明**：一个请求一个文件；前端多图上传时逐张调用，单张失败只影响该张（ux-spec 6.14）；同一页面同时上传不超过 3 张，其余在前端排队（V1.9）。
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
  {"code": 0, "message": "ok", "data": {"file_id": 123, "purpose": "PRODUCT_IMAGE", "visibility": "PUBLIC", "url": "/files/pub/2026/11/7f3a9c1e5b.jpg", "thumb_url": "/files/pub/2026/11/7f3a9c1e5b_800.jpg", "thumb_small_url": "/files/pub/2026/11/7f3a9c1e5b_400.jpg", "mime_type": "image/jpeg", "size_bytes": 2345678, "width": 1600, "height": 1200, "duration_sec": null}, "request_id": "…", "server_time": "…"}
  ```
- **校验顺序**：端与身份 → `purpose` 白名单（26006；申请人用其他用途 40302）→ 账号限流与同时处理数（42901）→ 大小（26002）→ 魔数识别格式（26001）→ 排队（26501）→ 在子进程中读取宽高并检查像素上限（26009）、解码或读取时长（26008）→ 尺寸（26003 / 26004）/ 时长（26005）→ 写存储（26501）→ 插入 `sys_file`。
- **限流**（V1.9，技术防护，PRD 无此要求）：按「端 + 账号」滑动 1 分钟窗口，买家 20 次、商家与运营 60 次，超过返回 42901；通过限流后无论上传成败都计 1 次。另外，同一账号同时处理中的上传不超过 3 个，超过同样返回 42901（V1.11，4.4 第 4 条）。口径见 api.md 1.14。
- **幂等**：不做；重复上传产生两个文件，未引用的 24 小时后清理。
- **副作用**：经 `StoragePort.put` 写入公开或私有目录；生成两张 JPEG 缩略图（4.4）；插入 `sys_file`（上传者类型与 ID、用途、可见性、MIME、大小、宽高、时长、SHA-256、缩略图键）。无事件。
- **错误码**：40001、40101、40302、41301、42901、26001、26002、26003、26004、26005、26006、26008、26009、26501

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

- **响应**：成功时直接返回文件流（`Content-Type`：`ORIGINAL` 为文件 MIME，缩略图为 `image/jpeg`；`Cache-Control: private, max-age=3600`，`Content-Disposition: inline`）；失败时返回统一 JSON。
- **校验顺序**：会话 → 文件存在且为私有（公开文件不经本接口，按不存在处理）→ 上传者或签名校验 → 输出。任何一项不满足都返回 26404（与不存在相同，NFR-007）。签名过期同样 26404，前端刷新所在页面重新获取地址。
- **签名地址不得保存**（V1.8）：签名只在 2 小时内、对指定账号有效，密钥可能随重启更换（architecture.md 6.5）。业务表、快照、消息内容、AI 回答与事件一律只存 `file_id`，每次返回时由 `FileRefService` 重新生成地址；幂等首次结果缓存（10 分钟）中的地址除外。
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
  | `clock_at` | body | string \| null | 否 | 时间格式（api.md 1.6），整秒；**不早于 `2026-10-01T00:00:00+08:00`**（实现中的常量 `CLOCK_AT_MIN`，早于 ux-spec 6.13 与全部绝对时刻类 AC 的最早日期，只用于拦截明显的笔误），否则 40001（`field=clock_at`）。**V1.3 设计澄清 RISK-07 ② 起不再要求不早于种子最晚时刻**（原常量 `SEED_LATEST_AT` = `2026-11-20T17:10:00+08:00` 废弃） | PRE-10：重置完成后把可推进时钟（API-404）设为该时刻（流动、不冻结）。不传则时钟恢复为真实时间（偏移 0）。用于复现绝对时刻类 AC（REQ-030-AC4、REQ-020-AC5 / AC7 / AC8 等可按 PRD 原日期执行）与 ux-spec 6.13 故事线（时钟只能前进，回到过去只能经本参数，见 API-404）。**`clock_at` 早于种子中的时刻时**：少量种子行（如演示商品上架时刻、G1 档案 V1 提交 / 审核时刻、知识条目发布时刻，最晚 `2026-11-20 17:10:00`）在时钟追上之前是「未来时刻」。种子不含任何截止时刻、订单、售后与结算，因此不影响截止判定、扫描与业务编号；只影响按这些时刻显示或排序的结果——用例判读不得依赖「种子行时刻早于当前时钟」 |
  | `fixtures` | body | array（string） | 否 | 每项必须是已登记的夹具名（见下表），否则 40001；夹具要求的 `dataset` 与本次不符 → 40001 | PRE-10：在种子之后执行的 **test 专用夹具**（不属于演示种子，不随 Flyway 加载） |

  test 专用夹具（`backend/src/main/resources/db/seed/test-fixtures/<名称>.sql`，只由本接口在 `test` profile 读取执行；写法同种子：固定主键、幂等、不得静默跳过）：

  | 夹具名 | 要求 `dataset` | 内容 | 用途 | 实现任务 |
  |---|---|---|---|---|
  | `REQ014_SHOP_STORY` | `DEMO` | 把墨石斋（`shop.id` 按种子）店铺「匠人 / 工作室故事」改为含「匠人师从陈石舟大师」的测试文本 | REQ-014-AC7（店铺简介不得作为文化来源；1B 时店铺资料修改接口 API-341 尚未提供，S3） | T-055 |

  新增夹具 = 新增 SQL 文件 + 在本表登记（走设计澄清，不改接口契约）。

- **重置步骤**（TL-A09，按顺序执行；任一步失败即中止，返回 50000，`data.failed_step` 给出步骤号与错误摘要）：
  1. 前置校验与暂停（V1.7 CR-T-009 问题 2、6、7 补充；本步失败时库与缓存都未改动，照常执行第 7 步恢复）：
     - (a) **库名校验**：`SELECT DATABASE()` 必须等于 **`inkstone_test`**（测试环境约定库名，与 `deploy/.env.test` 的 `INKSTONE_DB_NAME`、集成测试 Testcontainers / 本机 IT 库名一致；architecture.md 6.5），否则本步失败——防止 test profile 误连其他库后整库清空。不校验 RabbitMQ 虚拟主机（理由见 architecture.md 13.18）；
     - (b) **在途请求归零**：闸门关闭后，等待此前已通过闸门、仍在执行的请求结束（重置闸门过滤器维护在途计数；测试辅助路径不计入）。按 servlet 请求处理计数，已转入异步的流式响应（导购 SSE）不等待——重置前不应有进行中的流式回答，由测试编排保证；
     - (c) 暂停本实例的扫描器、事务外发表投递器与各监听方（`pauseForReset`，测试环境只部署 1 个实例），**等待进行中的批次结束**；
     - (b)、(c) 各最长等待 **10 秒**，超时即本步失败（`failed_step = "1: …"`，写明哪一项未结束），**不得**只记 WARN 后继续清表；
  2. 清空业务表：对 database.md 第 3 节全部 51 张表执行 `TRUNCATE`（**含禁删表与 `sys_region`**——仅测试库；只保留 `flyway_schema_history`）。实现按当前库全部基表减去 `flyway_schema_history` 取表清单，不维护排除名单；全库无外键，顺序不限。`sys_region` 由第 3 步 base 种子恢复（V1.7 设计澄清（T-009 开发），与 database.md 8.1 统一）；
  3. 执行 `db/seed/base` 种子；`dataset=DEMO` 时再执行 `db/seed/demo` 种子。与部署使用同一套种子脚本，任何违反 CHECK / 唯一约束的行都使本步失败、不得静默跳过（种子写法以 database.md 第 8 节修订为准）；运营与预置商家密码哈希在第 5 步由账号模块写入（见下方「重置参与方」）；
  3a. `dataset=DEMO` 时**重新回填演示图片的文件摘要**（V1.3，CR-T-003 偏差 ⑧）：种子中 `sys_file` 的 `public/demo/` 行 `sha256` 为占位值，按文件根目录（`inkstone.storage.root`）下实际文件重新计算 `sha256` 与 `size_bytes` 并更新（与 `deploy/demo-assets` 一次性任务相同的口径；演示图片已由该任务复制到 files 卷，重置不删除文件）；任一文件缺失即本步失败（`data.failed_step = "3a"`），提示先执行 demo-assets；
  4. 清空 Redis 中本环境的键：`SCAN MATCH ink:test:*` 分批 `UNLINK`（仅测试辅助允许，业务路径仍禁止 SCAN，architecture.md 3.9.4）；
  5. 清除进程内状态：参数覆盖（API-398）、导购故障与限流覆盖（API-399 / API-400）、模拟支付与物流开关（API-402 / API-403）、**时钟偏移与冻结（API-404）、模拟短信开关（API-405）、通用限流覆盖（API-406）**恢复默认；参数与字典缓存失效；种子账号密码哈希重写；知识片段补建与知识库可见快照全量重建（承接任务与顺序见下方「重置参与方」）；
  6. 清空 RabbitMQ 测试虚拟主机 `/inkstone-test` 中全部队列与死信队列的消息；
  6a. 传了 `fixtures` 时按数组顺序执行夹具；传了 `clock_at` 时把时钟设为该时刻（PRE-10）；
  7. 恢复扫描器与投递器。
- **重置参与方**（V1.7，设计澄清（T-009 开发））：第 1～7 步的骨架由 system（T-009）实现；持有后台处理、进程内状态或「按种子派生的数据」的模块以 `@Profile("test")` Bean 实现 `system/port/TestDataResetListener`（`pauseForReset` 第 1 步、`onDataReset` 第 5 步、`resumeAfterReset` 第 7 步，默认空实现；抛异常即本步失败，第 7 步无论成败都执行）。多个实现按 Spring `@Order` 升序调用（未标注者最后）；只有下表写明顺序的需要标注。新增实现方 = 在本表登记（走设计澄清）。

  | 步骤 | 内容 | 实现方式 | 承接任务 | 状态 / 顺序 |
  |---|---|---|---|---|
  | 1 / 7 | 暂停 / 恢复事务外发表投递器 | system 直接调用 `OutboxRelay` | T-009（T-007 提供） | 已实现 |
  | 1 / 7 | 暂停 / 恢复截止扫描器 | 监听端口（`DeadlineScannerResetPause`） | T-008 | 已实现 |
  | 1 / 7 | 暂停 / 恢复向量补偿扫描等知识后台处理（若为独立周期任务） | 监听端口 | T-048 | 待实现 |
  | 5 | 清除 API-398 覆盖、参数缓存失效 | system 直接调用 | T-009 | 已实现 |
  | 5 | **种子账号密码哈希**：重跑启动时的 bootstrap 例程（只对 `password_hash IS NULL` 的种子运营 / 商家账号按 `INKSTONE_BOOTSTRAP_*_PASSWORD` 写入；变量未配置则跳过，与启动一致） | 监听端口 `onDataReset` | T-012 | 待实现 |
  | 5 | **知识片段补建**：对可见来源（种子的生效档案版本、已发布修订）执行与启动时相同的「补建切片」（architecture.md 3.5），同事务写 `kb.chunks.created` 到事务外发表——投递器第 7 步恢复后才投递，不会被第 6 步清空队列 | 监听端口 `onDataReset`，`@Order(100)` | T-048 | 待实现 |
  | 5 | **知识库可见来源快照全量重建**（及其内存检索索引） | 监听端口 `onDataReset`，`@Order(200)`（在知识片段补建之后） | T-049 | 待实现 |
  | 5 | 导购故障注入、导购限流与预算覆盖（API-399 / API-400）恢复默认 | 监听端口（若 API-400 覆盖存于 `TechParamService`，随 T-009 的清除一并恢复） | T-055 | 待实现 |
  | 5 | 模拟支付通道开关（API-402） | 监听端口 | T-034 | 待实现 |
  | 5 | 模拟物流开关（API-403） | 监听端口 | T-056 | 待实现 |
  | 5 | 时钟进程内缓存（API-404，Redis 键已由第 4 步删除）、模拟短信开关（API-405）、通用限流覆盖（API-406） | 监听端口 | T-131 | 待实现 |
  | 3a、6a | 演示图片摘要回填、夹具、`clock_at` | system 重置流程内直接实现 | T-131 | 待实现 |

- **响应字段**：`{ "dataset": "DEMO", "fixtures": ["REQ014_SHOP_STORY"], "clock_now": "…", "reset_at": "…", "duration_ms": 1830 }`（`clock_now` 为重置完成时的时钟读数；`reset_at` 为真实时间）
- **错误码**：40001、50000；令牌不符 → HTTP 404（无响应体）

### API-398 测试辅助：运行时覆盖参数
- **方法与路径**：`PUT /api/v1/test-support/params/{code}`
- **说明**：仅 `test` profile。在运行时把业务参数或技术配置参数的**单个取值**设为任意正整数（如 P-02 设为 2 分钟、P-11 锁定时长设为 1 分钟），用于执行定时类验收标准（C-07）。**不写操作日志**，不受 25001 范围限制。凡经注入 `Clock` 判定的时长优先用 API-404 推进时钟按真实参数执行（第 7 节），本接口用于确需缩短参数的场景（如按真实时间等待的沙箱回归，payment.md 7.1）。
- **权限**：测试工具；令牌校验见 1 节
- **请求参数**：`code`（path）；body `{ "param_value": "2", "item": "lock_duration" }`。

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `code` | path | string | 是 | 下表「可覆盖项」中的编码；P-07、P-12、P-18 及其他值 → 40001（`field=code`） | 参数编码 |
  | `param_value` | body | string | 是 | **正整数**（`[1-9][0-9]{0,8}`），按下表单位解释；不接受小数（PRE-10 TF-Q02(3)），否则 40001（`field=param_value`） | 覆盖值 |
  | `item` | body | string \| null | 视参数 | 只对 P-10（必填）、P-11（可省略，缺省 `lock_duration`）有效，取值见下表；对其他参数传非空值、或取值不在下表 → 40001（`field=item`） | 复合参数的子项 |

  **可覆盖项与单位**（V1.7，设计澄清（T-009 开发）；单位取该项在 PRD 4.3 中的自然单位，秒级边界仍用 API-404 构造）：

  | 编码 | `item` | 单位 | 作用对象 | 说明 |
  |---|---|---|---|---|
  | P-01～P-06 | — | 分钟 | `sys_param` | |
  | P-08 | — | %（整数百分数） | `sys_param` | 只能设为整数百分比 |
  | P-09 | — | 笔 | `sys_param` | |
  | P-10 | `ttl` | 分钟 | 进程内覆盖 | 验证码有效期 |
  | P-10 | `resend_interval` | **秒** | 进程内覆盖 | 重发间隔（配置值 60 秒，分钟粒度不足） |
  | P-10 | `daily_limit` | 次 | 进程内覆盖 | 每手机号每天发送上限 |
  | P-11 | `lock_duration`（缺省） | 分钟 | 进程内覆盖 | 锁定时长 |
  | P-11 | `max_failures` | 次 | 进程内覆盖 | 连续失败多少次锁定 |
  | P-13 | — | **秒** | 进程内覆盖 | 导购响应超时（配置值 30 秒；V1.1 写的「整数分钟」对 P-13 不适用） |
  | P-14 | — | 分钟 | 进程内覆盖 | 知识库变更生效时延上限 |
  | P-15 | — | 轮 | 进程内覆盖 | |
  | P-16 | — | 分钟 | 进程内覆盖 | 客服会话无消息自动结束 |
  | P-17 | — | 次 | 进程内覆盖 | |

  **不可覆盖**（40001，`field=code`）：**P-07** 没有独立取值（随 P-03，database.md 5.16），改 P-03 即可；**P-12**（导购字数与三级限流）、**P-18**（月度预算）只经 **API-400** 调整——它同时清除限流计数与预算汇总缓存并带自动失效，两条路径并存会使生效值与清理范围不一致；P-12 单条字数不需要覆盖（直接提交 501 字即可验收）。**P-10 验证码位数**不可覆盖（影响前端输入框与演示验证码展示，且无用例需要）。

- **响应字段**：`{ "code": "P-10", "item": "daily_limit", "param_value": "2" }`（`item`：P-10 / P-11 为生效的子项，P-11 省略时回显 `lock_duration`；其他参数为 `null`）
- **副作用**：
  - P-01～P-06、P-08、P-09：更新 `sys_param.param_value` 并删缓存。值超出该行 `min_value` / `max_value` 时**同步放宽**范围到包含该值（`min_value = LEAST(min_value, 值)`、`max_value = GREATEST(max_value, 值)`），因为 `ck_sys_param_range` 要求 `min_value ≤ param_value ≤ max_value`（database.md 4.47）；放宽只发生在测试库，API-397 重置随 base 种子恢复。放宽后的范围在 API-390 展示与 API-391 校验中同样生效，因此**验证可调范围的用例（REQ-038-AC3、25001 边界）须在重置后、未调用本接口时执行**。
  - P-10～P-17：写入 `TechParamService` 的进程内覆盖值（按「编码 + 子项」存放，多实例时测试环境只部署 1 个实例）；读数方法返回覆盖后的生效值（如 P-10 的验证码规则对象中只替换被覆盖的子项）。API-397 第 5 步清除。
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
- **响应字段**（PRE-10 修订，TF-Q04）：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `handle_result` | string | `APPLIED`（入账）/ `RETURN_BACK`（转异常款项退回）/ `DUPLICATE`（「渠道 + 渠道交易号」已处理过：payment.md 6.1 第 2a 步命中，**未做任何变更、未插入任何行**）。`DUPLICATE` **只是本接口的响应取值**，不是库表枚举（database.md 5.10 `pay_notify.handle_result` 仍只有 `APPLIED` / `RETURN_BACK`） |
  | `original_handle_result` | string \| null | 仅 `DUPLICATE` 时返回：首次处理时落库的结果（读 `pay_notify` 已有行，`APPLIED` / `RETURN_BACK`）；其他情况 `null` |
  | `return_no` | string \| null | `RETURN_BACK` 时为新生成的退回单号；`DUPLICATE` 时为 `null`（首次处理生成的退回单不重复返回，按订单详情核对） |

  实现：6.1 统一处理方法返回内部结果枚举（入账 / 退回 / 重复），本接口把它原样映射为上表；真实回调（API-234）与模拟支付（API-232）对重复的外部表现不变。
- **错误码**：40001、19404；令牌不符 → HTTP 404（无响应体）

### API-402 测试辅助：模拟支付通道行为开关
- **方法与路径**：`PUT /api/v1/test-support/payment-channel-modes`（仅 `test` profile）
- **权限**：测试工具；令牌校验见 1 节（TL-B03）
- **请求参数**（body，均选填，只改传入项）：`notify_mode`（`DELIVER` / `INTERCEPT`：成功后只记通道侧已付款、不送达通知）、`query_mode`（`NORMAL` / `TIMEOUT`）、`refund_mode`（`SUCCESS` / `FAIL`）、`sandbox_create_mode`（`NORMAL` / `UNAVAILABLE`）、**`mock_create_mode`**（`NORMAL` / `UNAVAILABLE`，PRE-10 新增，TF-Q03）。非白名单值 → 40001。
- **`mock_create_mode=UNAVAILABLE`**：模拟通道的 `create` 立即抛出「通道不可用」，API-231 选择 `MOCK` 时返回 **19501**「支付通道暂不可用，请稍后重试」，按 payment.md API-231 第 5 步不写入任何数据、旧支付单仍有效、订单保持待支付（REQ-028 规则 9、NFR-013）；只影响发起支付，不影响已有支付单的 API-232、通道 `query` / `close`（分别由 `query_mode` 控制）与退款（`refund_mode`）。实现落在 T-034。
- **响应字段**：当前全部开关值。开关存于 Redis（`ink:test:paymock:modes`），不可用时进程内保存；`reset`（API-397）恢复默认值。
- **错误码**：40001；令牌不符 → HTTP 404（无响应体）

### API-403 测试辅助：模拟物流行为开关
- **方法与路径**：`PUT /api/v1/test-support/logistics-modes`（仅 `test` profile）
- **权限**：测试工具；令牌校验见 1 节（TL-B03）
- **请求参数**（body）：`query_mode`（`NORMAL` / `UNAVAILABLE`）。节点间隔仍由配置 `inkstone.logistics.mock.node-interval` 设置（可到秒级）。
- **响应字段**：当前开关值；`reset`（API-397）恢复 `NORMAL`。
- **错误码**：40001；令牌不符 → HTTP 404（无响应体）

### API-404 测试辅助：可推进时钟（PRE-10）
- **方法与路径**：`PUT /api/v1/test-support/clock`（仅 `test` profile）
- **说明**：`test` profile 下应用注入的 `Clock`（architecture.md 6.6，coding-standards.md 第 7 节「时间只取自注入的 Clock」）由 `TestSupportClock` 实现：读数 = 真实时间 + 偏移量（**流动**）或一个固定时刻（**冻结**），截断到秒。本接口只能让时钟**前进**；回到过去只能经 API-397 `clock_at`（重置数据后再设时刻，保证业务数据中不存在「未来」数据；种子行的时刻可能晚于该时钟，口径见 API-397 `clock_at`，V1.3）。用于：绝对时刻类 AC（如 REQ-030-AC4「2026-11-20 14:05:30」、REQ-020-AC5「当前时间为 2026-11-20 10:00」）、跨日（验证码当日次数）、后台 2 小时空闲与 24 小时绝对时长（REQ-002-AC3，按真实参数验收，不必缩短）、P-02 / P-03 等长周期定时、90 / 180 天保留期、ux-spec 6.13 故事线按原日期重放。
- **关联需求**：NFR-018；REQ-002-AC3；REQ-020-AC5 / AC7 / AC8；REQ-030-AC4；REQ-043-AC2；NFR-009、NFR-014、REQ-043 规则 2（保留期）；REQ-001 规则（当日次数跨日）
- **权限**：测试工具；令牌校验见 1 节
- **请求参数**（body；`advance_seconds` 与 `set_to` 至多传一个；都不传时只改 `frozen` 或只执行 `run_jobs`）：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `advance_seconds` | body | integer | 否 | 1–34560000（400 天） | 把时钟向前推进的秒数 |
  | `set_to` | body | string | 否 | 时间格式（api.md 1.6），整秒；**必须晚于或等于当前时钟读数**，否则 40001（`errors[0]` = `{"field": "set_to", "code": "CLOCK_BACKWARD", …}`；V1.3 按 api.md 1.4「40001 只带 `errors`、不带 `data`」更正，原写 `data.reason`） | 把时钟设为该时刻 |
  | `frozen` | body | boolean | 否 | — | `true`：时钟停在设定后的时刻不再走（用于需要精确到秒的步骤）；`false`：恢复流动（从冻结时刻继续走）。不传则保持当前模式（初始为流动） |
  | `run_jobs` | body | array（string） | 否 | 取值 `DEADLINE_SCAN` / `RETENTION_CLEANUP` | 调时之后**同步**执行一次：`DEADLINE_SCAN` = architecture.md 3.5 全部截止时刻扫描任务，与 5 秒周期运行使用同一个 `DeadlineScanner.scanAll()`、在本实例内串行（V1.6 口径：每个任务按「截止时刻, ID」升序**遍历全部到期记录一遍**——每批 ≤ 100 条、续批从上一批末行之后取，某批不足 100 条或满 20 批 / 任务即结束；失败或被其他实例锁住的记录**本次不重试**，留待之后的周期；`jobs[].processed` 只计实际落库条数。截止扫描的自动运行开关 `inkstone.scheduler.deadline-scan.auto-startup` 不影响本项）；`RETENTION_CLEANUP` = 每日 03:00 的数据保留清理（它按真实时间的 cron 触发，推进时钟后需用本项立即执行）。不传时扫描任务仍会在 5 秒周期内按新时钟自然执行 |

- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `now` | string | 调整后的时钟读数（与之后响应中的 `server_time` 一致） |
  | `offset_seconds` | integer | 相对真实时间的偏移（冻结时为冻结时刻 − 真实时间） |
  | `frozen` | boolean | 是否冻结 |
  | `jobs` | array（object） | `[{ "job": "DEADLINE_SCAN", "processed": 12, "duration_ms": 340 }]`；未执行为空数组 |

- **请求示例**：`{"advance_seconds": 7260, "run_jobs": ["DEADLINE_SCAN"]}`（推进 2 小时 1 分钟并立即扫描）；`{"set_to": "2026-11-20T14:05:30+08:00", "frozen": true}`
- **作用范围**（实现与测试判读口径）：
  - **随时钟变化**：一切经注入 `Clock` 取「当前时刻」的逻辑——截止时刻判定与 5 秒扫描器、会话空闲 / 绝对时长（`acc_session`）、验证码有效期与 60 秒间隔与当日次数（以 `acc_sms_code` 为准）、登录锁定（`acc_login_guard`）、业务编号中的时刻（ADR-014，因此 6.13 编号可按原日期生成，序号取决于同一秒内的发号顺序）、`created_at` / `updated_at` 与各业务时刻字段、响应 `server_time`（前端倒计时随之变化）、导购月度预算的「当月」、保留期清理的判定。
  - **不随时钟变化（按真实时间）**：Redis 键的过期时间（幂等键「处理中」占位 60 秒 / 首次结果 10 分钟、限流滑动窗口、会话缓存 60 秒、在线状态 60 秒、沙箱查询节流 3 秒、发号键 5 秒）、外部调用超时（P-13、通道 5 秒 / 3 秒）、调度周期本身（5 秒扫描、1 秒投递、30 秒知识快照刷新）、cron 触发时刻（每日 03:00 清理按真实时间触发，判定用时钟）、浏览器 Cookie 自身的过期。测试判读涉及这些机制时按真实时间等待。
  - **外部系统的时间**（CHG-004）：支付宝沙箱按真实时间判定交易过期与发送通知。沙箱适配器按「真实当前时间 +（最早 `pay_deadline` − `Clock.now()`）」换算 `time_expire`（payment.md API-231 第 5 步），推进时钟后剩余时长仍一致；但沙箱回归（REQ-046-AC6，payment.md 7.1）期间不建议推进时钟。
  - 推进跨越 24 小时以上时，全部已登录会话按绝对时长失效，前置脚本需重新登录。
- **冻结时的限制**：同一编号前缀在一个虚拟秒内最多 99 个号（ADR-014）；冻结期间用尽时**不等待下一秒**（会永远等不到），发号直接失败并返回 50000。冻结只用于少数需要精确时刻的步骤，完成后传 `frozen=false`。
- **状态保存**：偏移 / 冻结时刻存 Redis `ink:test:clock`（不设过期）并在进程内缓存；应用启动时读取，使重启后时钟不回退；Redis 不可用时只在进程内保存（重启即回到真实时间，此时须先调用 API-397 再继续）。测试环境只部署 1 个实例（与 API-398 / 399 相同前提）。API-397 第 4、5 步清除该状态。
- **副作用**：只改时钟状态；`run_jobs` 产生的业务处理与正常扫描相同（写库、留痕、事件）。不写操作日志。
- **错误码**：40001；令牌不符 → HTTP 404（无响应体）

### API-405 测试辅助：模拟短信行为开关（PRE-10）
- **方法与路径**：`PUT /api/v1/test-support/sms-modes`（仅 `test` profile）
- **说明**：控制 `MockSmsSender`（architecture.md 3.4）的发送结果，用于「短信能力不可用」降级验收（RQ-09）。状态保存在进程内（测试环境 1 个实例），到期或 API-397 重置后恢复 `NORMAL`。
- **关联需求**：REQ-001 异常与边界（短信能力不可用：提示「验证码发送失败，请稍后重试」，不计入当日次数）、REQ-002（商家验证码登录 API-018，真实短信配置下）、NFR-013
- **权限**：测试工具；令牌校验见 1 节
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `send_mode` | body | string | 是 | `NORMAL` / `FAIL` | `FAIL`：`SmsPort.sendVerifyCode` 立即抛出发送失败 |
  | `ttl_minutes` | body | integer | 否 | 1–120，默认 30 | 自动恢复 `NORMAL` 的时间（真实时间），防止遗留影响后续用例 |

- **效果**：`FAIL` 时 API-001（以及启用短信登录时的 API-018）返回 **10501**；按 account.md API-001 校验顺序，发送失败发生在写入 `acc_sms_code` 之前，因此**不写记录、不计入当日次数、不触发 60 秒间隔**（REQ-001 异常与边界）。登录、浏览、下单等其他功能不受影响（NFR-013）。
- **响应字段**：`{ "send_mode": "FAIL", "expires_at": "…" }`（`expires_at` 为真实时间）
- **副作用**：只改进程内开关；不写库、不留痕。
- **错误码**：40001；令牌不符 → HTTP 404（无响应体）

### API-406 测试辅助：通用 IP 限流临时调整（PRE-10）
- **方法与路径**：`PUT /api/v1/test-support/access-limits`（仅 `test` profile）
- **说明**：临时覆盖 api.md 1.14「其他接口 每 IP 每分钟 600 次」（42901，技术配置 `inkstone.rate-limit.general.ip-per-minute`）。本接口与其他测试辅助接口一样不受通用 IP 限流（第 1 节，V1.5），因此测试机超限时仍可调用本接口放宽。test 环境配置值**保持 600**（TC-235 按 600 验收）；并发 / 性能用例执行前用本接口放宽，执行后传 `null` 或 API-397 恢复。不设自动失效（性能轮次可能超过 2 小时）。导购三级限流用 API-400；验证码间隔与次数、登录锁定（P-10 / P-11）用 API-398；本接口不影响它们。
- **关联需求**：api.md 1.14；NFR-001～NFR-004 并发 / 性能用例的执行条件（RQ-05）
- **权限**：测试工具；令牌校验见 1 节
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `general_ip_per_minute` | body | integer \| null | 是 | 1–1000000；`null` 恢复配置值 | 通用每 IP 每分钟上限 |

- **响应字段**：`{ "general_ip_per_minute": 100000, "configured_value": 600, "is_overridden": true }`
- **副作用**：覆盖进程内门限，并删除 Redis 中通用限流计数（`ink:test:rl:general:*`）使新门限立即生效；不写库、不留痕。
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
| 定时、绝对时刻、保留期、后台空闲超时类验收的测试准备（PRE-10） | API-404（+ API-397 `clock_at`） |
| 短信不可用降级（REQ-001 异常与边界、NFR-013，PRE-10） | API-405 |
| 模拟支付通道不可用（REQ-028 规则 9，PRE-10） | API-402 `mock_create_mode` |
| 并发 / 性能用例的通用限流条件与多来源 IP（PRE-10） | API-406、请求头 `X-Test-Client-IP`（第 1 节） |
| REQ-014-AC7 店铺简介预置数据（PRE-10） | API-397 `fixtures=REQ014_SHOP_STORY` |
| PG-062 客户端设置（通知开关） | 客户端本地设置，不经接口（database.md 5.14「只在客户端本地设置」）；账号与保持登录信息见 G01 API-007 |

## 7. 测试工具缺口澄清结论（设计澄清 PRE-10，2026-12-03）
对应 docs/06-test/test-cases.md 9.2 B 类。所有能力只在 `test` profile 生效并沿用 `X-Test-Support-Token`（第 1 节）。

| # | 缺口（来源问题） | 结论 | 落点 |
|---|---|---|---|
| 1 | 可推进时钟（RQ-04、TF-Q02、QA-07） | 提供运行时时钟：只前进的 API-404（推进 / 设到某时刻 / 冻结 / 立即执行扫描与保留期清理）+ API-397 `clock_at`（重置后从指定过去时刻起步）。6.13 可按原日期与原编号格式重放；绝对时刻类 AC 可按原时刻执行；90 / 180 天保留期推进时钟后用 `RETENTION_CLEANUP` 立即验证。TF-Q02(1)(2) 不再需要「等价场景」，(3) 见 API-398：只接受整数分钟 | API-404、API-397 |
| 2 | 模拟支付通道不可用（TF-Q03） | API-402 新增 `mock_create_mode` | API-402 |
| 3 | 短信发送失败（RQ-09） | 新增模拟短信开关 | API-405 |
| 4 | 通用 IP 限流与多来源 IP（RQ-05、QA-08） | test 配置仍为 600（TC-235 照常验收）；并发 / 性能前用 API-406 放宽；多来源 IP 用请求头 `X-Test-Client-IP`（带令牌时生效，第 1 节）。REQ-016-AC10 用该头让每个虚拟用户使用不同 IP，全站上限用 API-400 设为 20 | API-406、第 1 节 |
| 5 | 后台空闲超时（RQ-03） | **不新增配置项**：按真实参数（2 小时 / 24 小时）验收，用 API-404 推进时钟代替真实等待（如登录后推进 121 分钟再点「订单管理」；后台请求不续期的检查同理）。会话 `last_active_at` 最多每 60 秒落库一次（database.md 4.4 `acc_session`），判读「仍有效」的检查点距空闲上限应留 ≥ 60 秒余量 | API-404 |
| 6 | NFR-002 服务端处理时间来源（TF-Q09） | 以 **Nginx 访问日志的 `upstream_response_time`** 为准（应用收到请求到响应结束，不含客户端网络与穿透隧道）；Nginx 以 JSON 行格式输出到容器标准输出，测试用 `docker compose -p inkstone-test logs nginx` 提取后按接口（方法 + 路径模板）计算 P95。统计接口：提交订单 API-197、支付结果处理 API-232（模拟支付成功，内含 payment.md 6.1；也可统计 API-401）、发货 API-253、确认收货 API-202、申请售后 API-271（S2 起）。详见 architecture.md 6.3 | Nginx 配置（T-003） |
| 7 | API-401 重复注入的返回（TF-Q04） | 返回 `handle_result=DUPLICATE`（仅响应取值，不落库）+ `original_handle_result` | API-401 |
| 8 | 沙箱下的故障构造（TF-Q05(2)） | 沙箱侧只能构造少数场景，其余**豁免，由模拟渠道结果代表**（两渠道共用 payment.md 6.1 / 6.3 同一处理入口）。清单见 payment.md 第 7 节 | payment.md 第 7 节 |
| 补 | REQ-014-AC7 店铺简介预置（T-055 引用 PRE-10） | API-397 `fixtures` 机制，首个夹具 `REQ014_SHOP_STORY`；不进入演示种子 | API-397 |
