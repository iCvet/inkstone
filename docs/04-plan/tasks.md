# 任务清单与迭代计划 — 砚台文化电商平台（暂名，项目目录 inkstone-mall）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.12 |
| 状态 | 已评审 |
| 负责角色 | 技术负责人 |
| 依据 | PRD V1.4（经 CHG-001～004）；交互说明 ux-spec.md V1.3；技术设计 architecture.md V1.4、api.md V1.4（含 api/ 分册：system.md V1.3、payment.md V1.2、trade.md V1.2、fulfillment.md V1.2、aftersale.md V1.1、account.md V1.1、guide.md V1.3 等）、database.md V1.4、schema.sql、seed.sql、coding-standards.md V1.2；已批准变更 CHG-002、CHG-003、CHG-004；设计澄清 PRE-10（system.md 第 7 节、payment.md 7.1）；设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07，2026-12-05，architecture.md 13.11）；设计澄清（T-004 开发 / CR-T-004 / CR-T-004 建议 14，2026-12-07：architecture.md V1.5 13.12、coding-standards.md V1.5、api.md V1.6）；代码评审记录 CR-T-004；设计澄清（T-005 开发，2026-12-08：api.md V1.7、architecture.md V1.6、coding-standards.md V1.6）；代码评审记录 CR-T-005；设计澄清（CR-T-006，2026-12-08：architecture.md V1.7 3.9.4 / 6.3 / 6.5 / 6.6 / 13.14、api.md V1.8 1.8 / 1.14、api/system.md V1.5、api/trade.md V1.5、coding-standards.md V1.7 6-1 / 7.2 / 第 11 节）；代码评审记录 CR-T-006；设计澄清（CR-T-007，2026-12-08：database.md V1.5 4.51、schema.sql、architecture.md V1.8 3.9.3 / 6.3 / 13.15、coding-standards.md V1.8 4.2 / 7.3-2 / 7.3-5 / 7.3-9 / 8.3-12 / 8.3-13）；代码评审记录 CR-T-007 第 1 轮；设计澄清（CR-T-008、CR-T-007 遗留，2026-12-09：architecture.md V1.9 3.5 / 3.9.4 / 6.3 / 6.5 / 6.6 / 13.16、coding-standards.md V1.9 4.2 / 5-10 / 5-15 / 7.2-5 / 7.2-8 / 8.3-8、database.md V1.6、api/system.md V1.6）；代码评审记录 CR-T-008 第 1 轮、CR-T-007 第 2 轮；设计澄清（CR-T-008 遗留、CR-T-132 遗留，2026-12-09：architecture.md V1.10 3.9.1 / 6.6 / 13.17、coding-standards.md V1.10 6-1 / 8.1、api.md V1.9 1.8、api/trade.md V1.6 1.2.1）；代码评审记录 CR-T-008 第 2 轮、CR-T-132；设计澄清（T-009 开发、CR-T-009，2026-12-09：api/system.md V1.7 第 1 节 / API-397「重置参与方」/ API-398 / 4.3、database.md V1.7 4.47 / 4.48 / 5.16 / 5.17 / 8.1、architecture.md V1.11 6.5 / 6.6 / 13.18、api.md V1.10 2.2、coding-standards.md V1.11 7.1）；代码评审记录 CR-T-009 第 1 轮、第 2 轮（遗留 R2-1～R2-3）；代码评审记录 CR-T-133（遗留建议 6～8）；技术评审记录 design-review-v0.4 |
| 更新日期 | 2026-12-15 |

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-12-03 | 初稿：按 PRD 的 Sprint 1A / 1B / 2 / 3 / 4 划分迭代，共 130 个任务（1A 45 个、1B 15 个、S2 34 个、S3 16 个、S4 20 个）；Sprint 1A 写全任务详情，1B～4 给出简写要点；依赖图与关键路径；需求覆盖检查；前置事项与风险。已纳入：GQ-01（API-144 提前到 1B）、CHG-002（取消原因随 1A，售后原因与 REQ-019-AC6 随 S2）、CHG-003（随 S4）、A-34 导购技术验证与 1A 并行。同日落实用户对 P4 计划的确认：版本号定稿；1A 不压缩；T-001 / T-002 验收排除 `tests/` 与客户端命令；T-046 只出验证报告；人力 2 后端 + 1 前端；新增前置事项 PRE-09（CHG-004）、PRE-10（测试工具缺口设计澄清）与任务 T-131（测试辅助扩展，1A-1）；T-034 增加模拟支付不可用开关；REQ-007-AC2 改 S4 验收、REQ-017-AC9 改 S2 验收、REQ-014-AC7 预置数据落到 T-055；风险表补设计文档说法不一致、CHG-004、测试工具缺口、Windows 10 不验收；第 7.2 节由待确认问题改为已确认决定。合计 131 个任务、203 人天 | 技术负责人 | CHG-002、CHG-003 |
| V1.0 | 2026-12-03 | 用户确认 P4 迭代计划，状态改为「已评审」 | 项目经理 | — |
| V1.1 | 2026-12-03 | 变更任务调整：(1) **CHG-004**（PRD V1.4，第 4.4 节估算）：T-038 1 → 1.5（项 14：完成订单统一到 `TradeOrderService.completeReceipt`，4 个并发集成测试写入 DoD）、T-042 +0.1、T-053 +0.25（项 9 追问旧价改服务端固定回复，第 5 节已批准）、T-054 +0.35（项 4、6）、T-069 +0.3、T-072 +0.25、T-088 2 → 2.5（项 8）；T-057 DoD 补超时提示时延断言（项 5）；各任务关联需求补 REQ-005-AC9、REQ-033-AC5（1A）、REQ-017-AC12（1B）、REQ-019-AC7、REQ-025-AC5 / AC6、REQ-043-AC8（S2）、REQ-038-AC5（S3）；PRE-09 完成。(2) **设计澄清 PRE-10**：T-131 1.5 → 1.75 并按结论重写（API-404、API-397 `clock_at` 与夹具、API-405、API-406 + `X-Test-Client-IP`；后台空闲超时不新增配置），依赖补 T-006、T-011；通用 IP 限流（42901）与 `ClientIpResolver` 归入 T-006；T-003 +0.1（Nginx JSON 访问日志、cpolar X-Forwarded-For 验证）；T-034 补 `mock_create_mode` 与 API-401 `DUPLICATE`；T-055 +0.1（夹具 `REQ014_SHOP_STORY`）；T-127 +0.5（沙箱通知自签 RSA 签名集成测试、`time_expire` 换算）；PRE-10 完成；R-11 关闭（设计已更正）、R-12～R-14 更新。(3) 登记设计不一致：自动确认暂停 / 恢复的承担方（architecture 3.2 与 fulfillment.md 第 6 节），R-16。不新增、不取消任务；合计 131 个任务、206.2 人天（+3.2） | 技术负责人 | CHG-004；设计澄清 PRE-10 |
| V1.2 | 2026-12-05 | 按设计澄清（architecture.md V1.4、api.md V1.4、coding-standards.md V1.2、database.md V1.4 及分册 trade V1.2 / fulfillment V1.2 / aftersale V1.1 / system V1.3 / account V1.1 / guide V1.3；用户已确认，RQ-14 选方案 B）调整任务：(1) T-002（已完成）DoD 第 2 条措辞更正为「经 Vite 代理访问任一 `/api/v1/` 接口」；(2) T-004 补 `BizException` 按键传值、`ErrorCode` dataKeys、`FieldErrorItem` 迁移、文案渲染、fieldErrors 输出与键一致性检查、框架层错误归类（40001 JSON 路径 / INVALID_ENUM / LENGTH / 41301）、`@MoneyInput`，DoD 补「键集合与 api.md 2.5 逐码一致」，1.5 → 2；(3) T-005 按 api.md 2.5 定义 `ErrorDataMap` 与 `getErrorMessage`、不做字段码 → 文案映射、删除 Vite `/ws` 代理（估算不变）；(4) T-006 补 `RequestIdFilter` 沿用 32 位十六进制 `X-Request-Id`、Redis 键前缀按 3.9.4、修复 RISK-09 ①，并入 Nginx `X-Request-Id` / 访问日志 `request_id` 运维小修（角色注明「含运维小修」），2 → 2.2；(5) T-010 补 `inkstone.storage.root` ← `INKSTONE_FILE_ROOT`、dev 只读输出 `/files/pub/**`，1.5 → 1.6；(6) T-011 / T-012 补 `Origin` 校验口径与按 profile 的允许来源（T-011 实现过滤器并覆盖买家端，T-012 覆盖商家 / 运营端），T-011 2 → 2.2、T-012 1.5 → 1.6；(7) T-055 删除 GQ-04 兜底（已取到真实 IP），REQ-016-AC9 经穿透地址验收；(8) T-077 / T-038 暂停 / 恢复统一为 `TradeOrderService.pauseAutoConfirm / resumeAutoConfirm`；(9) T-131 `clock_at` 下限改 `CLOCK_AT_MIN`、API-397 第 3a 步回填 `sys_file` 摘要、API-404 回拨改 40001 `CLOCK_BACKWARD`，依赖补 T-010，1.75 → 1.85；(10) T-052 注明客户端断开归类（RISK-09 ②）；(11) R-8、R-16 关闭，R-1、R-14、R-17 更新，7.2 登记 RQ-14 方案 B，6.2 登记本次设计澄清落点；关键路径重算。不新增、不取消任务；合计 131 个任务、207.4 人天（+1.2，全部在 1A） | 技术负责人 | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07） |
| V1.3 | 2026-12-07 | 按代码评审 CR-T-004 与设计澄清（T-004 开发：architecture.md V1.5、api/culture.md V1.1、api/trade.md V1.4；CR-T-004：coding-standards.md V1.4、api.md V1.6；CR-T-004 建议 14：coding-standards.md V1.5 6-8）调整：(1) T-004 估算 2 → 2.5（两轮设计澄清带来的返工：`@DecimalScale`、`InterceptorOrders`、`@ViewShaped` 与 3 条 ArchUnit 规则、`ProductCategory` 下移 `common/dict`、守卫测试解析设计文档、含手机号 / 地址的 record 覆盖 `toString()`），实现要点按实际落地更新（查询金额改为 `MoneyInputQueryInterceptor`）；(2) T-011 DoD 补 3 条：鉴权拦截器用 `InterceptorOrders.AUTH` 注册、未登录 + 非法金额查询参数 → 40101 测试、会话账号类型按允许集合校验（CR-T-004 建议 11）；(3) T-037 写明 `OrderDetail` 只经 `OrderDetail.of(view, …)` 组装、后台视图必须提供 `buyer` 与 `operation_records`（CR-T-004 建议 13）；(4) T-047、T-123 写明 `cost_amount` 为 DECIMAL(12,6)、出参用 `@DecimalScale(6)`（api.md V1.6 1.7）；(5) T-091 写明 `NoticeTargetType.CASHIER` 只用于桌面通知、`msg_notice` 写入用允许集合校验（CR-T-004 建议 11），T-121 同步注明；(6) T-005 补「评估枚举中文名与 database.md 第 5 节自动比对」（CR-T-004 建议 5(b)）；(7) T-014 估算 2 → 2.25：实现要点与 DoD 补 ArchUnit 规则 (b) 可达性改造、(d) 收紧及 5 种夹具（coding-standards V1.5 6-8），须在出现第一个带金额的请求类之前合入（设计澄清 CR-T-004 建议 14）。估算：1A 75.15 → 75.9（后端 45.95 → 46.7；T-004 +0.5、T-014 +0.25），合计 207.4 → 208.15；T-004、T-014 都在全部迭代关键路径上，各关键路径累计 +0.75，路径本身不变（脚本重算） | 技术负责人 | CR-T-004；设计澄清（T-004 开发 / CR-T-004 / CR-T-004 建议 14） |
| V1.4 | 2026-12-08 | 按代码评审 CR-T-005 与设计澄清（T-005 开发：api.md V1.7 1.4 非统一结构响应、1.8 `Idempotency-Key` 发送与接收范围、2.5 17004；architecture.md V1.6 新增 `packages/admin-ui`；coding-standards.md V1.6 3.2「前端请求约定」、6-1、第 10 节 dayjs 可选）调整：(1) T-005 实现要点按实际落地改写（原生 Date 固定 +8、码点纯函数、`Idempotency-Key` 由调用方显式传入、非统一结构 → 50301 + `is_network_error`、字典联合类型由本地字典推导、`cancelReasonLabel`、`diffDicts` 比对 extra；涉及文件补 `README.md`）；(2) T-006 实现要点与 DoD 补 `Idempotency-Key` 只作用于 5 个接口（其他写接口带非法头不返回 40001）、码点长度注解写明去首尾空白口径（CR-T-005 建议 8）；(3) T-025 建立 `packages/admin-ui`（后台布局、页面不存在页、基础样式、按码点计数的字数限制输入组件），估算 1 → 2；T-028 依赖补 T-025、直接引用 admin-ui，估算 1 → 0.75；(4) T-021 建买家端字数限制输入组件（T-022 复用）；T-021 / T-025 接入 API-395 字典加载（开发构建打印 `diffDicts` 差异、CR-T-005 建议 12），T-028 复用；(5) 调用 API-231 / 237 / 271 / 303 / 148 的前端任务（T-041、T-073、T-129；T-044；T-078；T-082；T-108）补「封装函数键必填、网络错误或 40902 后沿用同一键」DoD；T-041 提交订单防重更正为 `checkout_token`（API-197 不用该头）；(6) 0.2 通用 DoD 增加「每个提交都应通过检查命令」（CR-T-005 建议 13）；(7) 6.2 登记设计澄清落点，6.3 NFR-017 补 T-021、T-025；R-1 更新、新增 R-18（前端单线负荷）。估算：1A 75.9 → 76.65（前端 27.1 → 27.85；T-025 +1、T-028 -0.25），合计 208.15 → 208.9；T-025 → T-028 → T-030 链 15 → 16.25 人天，仍不在关键路径上，各迭代关键路径与累计不变（脚本重算） | 技术负责人 | CR-T-005；设计澄清（T-005 开发） |
| V1.5 | 2026-12-08 | 按代码评审 CR-T-006 遗留与设计澄清（CR-T-006：architecture.md V1.7 3.9.4 / 6.3 / 6.5 / 6.6 / 13.14、api.md V1.8 1.8 / 1.14、api/system.md V1.5、api/trade.md V1.5、coding-standards.md V1.7 6-1 / 7.2 / 第 11 节）调整：(1) **新增 T-132**「common 基础件后续修复：幂等有效期拆分与 Redis 订阅恢复日志」（1A-1，后端，依赖 T-006，0.3 人天）：幂等「处理中」占位 60 秒 / 首次结果 10 分钟分开、写结果失败时尽力删除占位（CR-T-006 第 1 轮建议 6）；Redis 订阅待登记频道先静默 PING 探测再登记、监听容器 `setRecoveryBackoff` 指数退避 5 / 10 / 20 / 40 / 60… 秒不停止、不得调低第三方日志级别（第 2 轮问题 15）；同批建议 16（Javadoc 更正）、18（关闭后订阅记 DEBUG），顺带建议 17（只按最后一个 `for key '` 后的索引名精确比较）；T-006 已完成，按规则新建任务返工，不改 T-006 状态；(2) 使用 `IdempotentExecutor` 的接口任务（API-231：T-033、T-071、T-127；API-237：T-036、T-077、T-128；API-271：T-074；API-303：T-080；API-148：T-105）依赖补 T-132，T-132 须在 T-033 开工前合入；(3) T-131 补「带有效令牌的 test-support 请求豁免通用 IP 限流」（在 `GeneralIpRateLimitFilter` 复用 `ClientIpResolver` 的令牌判定，T-009 / T-131 拦截器共用同一判定）及 DoD，1.85 → 1.9；T-009 实现要点注明拦截器使用同一判定（估算不变）；(4) T-007 补 RabbitMQ 连接恢复按 architecture 6.3 同一日志口径（指数退避、应用代码不重复记 WARN / ERROR）及 DoD，1.5 → 1.6；(5) T-006 详情补「后续修复见 T-132 / T-131」指引（状态不变）；3.1 / 3.2 依赖图补 T-132；3.3 编号顺序校验口径注明 T-132 例外；6.2 登记落点，6.3 NFR-013 补 T-132；R-1、R-13 更新，新增 R-19（T-132 须先于 T-033 合入）。估算：1A 76.65 → 77.1（后端 46.7 → 47.15；T-132 +0.3、T-007 +0.1、T-131 +0.05），任务数 131 → 132（1A 46 → 47，1A-1 31 → 32），合计 208.9 → 209.35；T-132、T-007、T-131 均不在关键路径上，各迭代关键路径与累计不变（脚本重算） | 技术负责人 | CR-T-006；设计澄清（CR-T-006） |
| V1.6 | 2026-12-08 | 按代码评审 CR-T-007 第 1 轮与设计澄清（CR-T-007：database.md V1.5 4.51 与 schema.sql 补 2 个事件类型 CHECK；architecture.md V1.8 3.9.3 容器 `AUTO` 确认与监听容器工厂唯一定制口径、6.3 健康检查纳入日志口径与健康详情组件 / 键名、13.15；coding-standards.md V1.8 4.2、7.3-2、7.3-5、7.3-9、8.3-12、8.3-13）及项目经理调度决定（Redis 健康指标改造并入 T-007 返工，选项 A）调整：(1) **T-007 返工范围**写入实现要点与 DoD：outbox 健康指标捕获异常（CR 严重问题 1）；新迁移 `V{yyyyMMddHHmm}__fix_sys_outbox_event_event_type_check.sql` 重建 `ck_sys_outbox_event_event_type`（22 个类型）与 `EventType` / `EventAggregateType` 每个值都能插入的守卫集成测试；自定义 RabbitMQ 健康指标与 `RabbitConnectionRecovery` 共用状态、到期尝试只能占用一次，投递器改用同一占用；自定义 Redis 健康指标放 `common/redis` 与 `RedisFailover` 共用状态；`OutboxRabbitDownIT` / `RedisDownIT` 日志断言覆盖全部 logger 并加 `/actuator/health` 断言；CR 问题 3（整批未确认不进入连接退避）、问题 4（容器定制器经 Boot 自动配置工厂生效的上下文测试与 Javadoc）；更正 V1.5 中「事件照常按退避更新 `next_attempt_at`」「连接工厂恢复退避」两处措辞（CR 建议 6、开发确认事项 ①）；估算 1.6 → 2.0（架构师建议约 1.95，按 CR 拆项估算取 2.0）；(2) T-034 DoD 补「首个消费任务」要求（`acknowledge-mode: auto` 显式配置 + 「异常 → 重投 → 超过 `delivery-limit` 进 `.dlq`」集成测试，T-048 / T-091 若先开工则由其承接，其余复用）；T-048、T-091 同步注明；(3) T-111 / T-112 注明发布 `product.violation_lifted` / `shop.unfrozen` 依赖 T-007 的 CHECK 迁移（经 T-035 → T-034 → T-007 已传递依赖，不新增依赖边）；(4) 0.2 通用 DoD 增加「新增事件类型须同步 5.19、`EventType` 与新迁移」（coding-standards V1.8 7.3-2）；6.2 登记落点；R-1 更新。估算：1A 77.1 → 77.5（后端 47.15 → 47.55；T-007 +0.4），合计 209.35 → 209.75，任务数不变（132）；T-007 不在关键路径上（T-001 → T-007 = 4 人天，T-009 最早开工取决于 T-006 的 6.7 人天，余量 2.7 人天），各迭代关键路径与累计不变（脚本重算） | 技术负责人 | CR-T-007；设计澄清（CR-T-007） |
| V1.7 | 2026-12-09 | 按代码评审 CR-T-008 第 1 轮与设计澄清（CR-T-008、CR-T-007 遗留：architecture.md V1.9 3.5 键集续批与自动运行开关、3.9.4 Lettuce 重连退避、6.3 日志行格式与按组件计数的 WARN 口径、6.5 / 6.6、13.16；coding-standards.md V1.9 4.2、5-10、5-15、7.2-5、7.2-8、8.3-8；database.md V1.6；api/system.md V1.6 API-404 `run_jobs`）及项目经理调度决定（Lettuce 重连退避另立小任务）调整：(1) **T-008 返工范围**写入实现要点与 DoD：自动运行开关 `inkstone.scheduler.deadline-scan.auto-startup`（`IntegrationTestBase` 关、`DeadlineScanIntegrationTestBase` 开，有测试）；tick 捕获 `Throwable`；同一 ID 一次运行只处理一次的单元测试；`LOG_PATTERN` 按 6.3（5 个 MDC 字段，`event_id` 先占位）；批次结果 INFO 在 MDC `job` 存在时记录、有落库才 INFO 否则 DEBUG；键集续批（`DeadlineJob.findDue(now, DueItem after, limit)`、`ORDER BY 截止列, id`、结束条件「不足 100 条或满 20 批」，队首 100 条持续失败时后续条目同次被处理的测试）；模板基类 Javadoc；估算 1 → 1.25（采纳架构师建议）；(2) **新增 T-133**「Lettuce 客户端重连退避（CR-T-007 遗留）」（1A-1，后端，依赖 T-006，0.2 人天，无后继，建议 Sprint 1A 演示前合入）；(3) 0.2 通用 DoD 增加两条：启动完整上下文的集成测试须继承 `IntegrationTestBase` 或 `DeadlineScanIntegrationTestBase`；实现截止扫描任务的须继承 `DeadlineScanIntegrationTestBase`、按键集口径实现 `findDue`（返回 `sort_at`）并有「同一截止时刻 101 条跨批不重不漏」集成测试（coding-standards V1.9 8.3-8），列出承担 architecture 3.5 扫描任务的 12 个任务；1A 的 T-034、T-035、T-038 详情 DoD 同步写明；(4) 3.1 依赖图补 T-133；6.2 登记落点；6.3 NFR-013 补 T-133、NFR-018 补键集续批口径；R-1 更新。估算：1A 77.5 → 77.95（后端 47.55 → 48；T-008 +0.25、T-133 +0.2），任务数 132 → 133（1A 47 → 48，1A-1 32 → 33），合计 209.75 → 210.2；T-008、T-133 均不在关键路径上（T-001 → T-008 = 3.25 人天，其后继 T-031 最早第 15.25 人天开工；T-133 第 6.9 人天完成、无后继），各迭代关键路径与累计不变（脚本重算） | 技术负责人 | CR-T-008；设计澄清（CR-T-008、CR-T-007 遗留） |
| V1.8 | 2026-12-09 | 按设计澄清（CR-T-008 遗留、CR-T-132 遗留：architecture.md V1.10 3.9.1 幂等占位带请求标识、6.6 完整上下文集成测试基类 ArchUnit 守卫、13.17；coding-standards.md V1.10 6-1 新增 4 条、8.1；api.md V1.9 1.8；api/trade.md V1.6 1.2.1）及项目经理调度决定（选项 A：三项并入 T-133）调整：(1) **T-133 改名**为「common 基础件后续修复 2：Lettuce 重连退避、幂等占位归属、集成测试基类守卫（CR-T-007 / CR-T-008 / CR-T-132 遗留）」，范围增加：幂等占位带 token（占位值 `P` + UUID，`claim` 返回 token，`complete(key, token, json)` / `release(key, token)` 用 Lua 比较后替换 / 删除，降级实现忽略 token，真实 Redis 集成测试）+0.3；CR-T-132 建议 1（业务失败分支改 `releaseQuietly`）与建议 2（`IdempotentExecutor` Javadoc 两类写结果失败路径）+0.05；ArchUnit 守卫（单独测试类 `OnlyIncludeTests`，带 `@SpringBootTest` 的类必须 `isAssignableTo(IntegrationTestBase)`，排除 `architecture.fixture..`，夹具自检）+0.1；顺带 CR-T-008 第 2 轮建议 9（`DeadlineScanIntegrationTestBase` Javadoc 中 101 条用例位置更正为 `DeadlineScannerManualRunIT`）；估算 0.2 → 0.65；(2) 依赖：T-034、T-035 补**硬依赖** T-133（守卫须在注册真实到期任务前落地）；T-033 为**软依赖**（不加依赖边，排期要求 T-033 开工前合入，比照 R-19）；T-033 详情注明；(3) 3.1 依赖图补 T-133 → T-034 / T-035，3.3 编号顺序例外与管理要点 7 更新；0.2 通用 DoD「集成测试基类」注明由 T-133 的 ArchUnit 守卫强制；6.2 登记落点；R-19 改为覆盖 T-133（T-132 已完成），R-1 更新。估算：1A 77.95 → 78.4（后端 48 → 48.45；T-133 +0.45），合计 210.2 → 210.65，任务数不变（133）；T-133 按依赖最早第 7.35 人天完成，T-034 最早开工第 19.25 人天、T-035 更晚，T-033 最早开工第 17.25 人天，余量约 9.9 人天，各迭代关键路径与累计不变（脚本重算） | 技术负责人 | 设计澄清（CR-T-008 遗留、CR-T-132 遗留） |
| V1.9 | 2026-12-09 | 按代码评审 CR-T-009 第 1 轮与设计澄清（T-009 开发、CR-T-009：api/system.md V1.7、database.md V1.7、architecture.md V1.11 6.5 / 6.6 / 13.18、api.md V1.10 2.2、coding-standards.md V1.11 7.1）调整：(1) **T-009 返工**写入实现要点与 DoD：API-398 `item` 子项与自然单位、P-07 / P-12 / P-18 返回 40001；`Operator.nameOf` 按动作判定申请人；拒绝含 `;` / `%` 路径的最早过滤器与唯一的测试辅助路径判定工具（令牌过滤器、重置闸门改用，3 种变体集成测试）；第 1 步校验库名 `inkstone_test`；暂停投递器 / 扫描器与等待在途请求各 10 秒、超时即第 1 步失败；ArchUnit：`OperationLog.setOperatorName` 仅 `OperationLogService` 调用；`Operator` 长度 ≤ 50 码点；评审问题 3（参数缓存提交后删）、问题 5（失败路径 HTTP 集成测试）；重置步骤改为引用 API-397「重置参与方」；估算 1.5 → 2.5（超粒度上限，作为在评审中的同一分支返工保留在 T-009，不拆分，登记 R-17）；(2) 承接「重置参与方」及相关口径：T-012 `onDataReset` 重写种子账号密码哈希（+0.1，1.6 → 1.7）；T-048 `onDataReset` `@Order(100)` 补建知识片段、向量补偿如为独立周期任务实现暂停 / 恢复（+0.1，2 → 2.1）；T-049 `onDataReset` `@Order(200)` 重建可见来源快照与内存索引（+0.1，2 → 2.1）；T-055 API-399 / 400 状态重置恢复默认、API-400 覆盖放进 `TechParamService`；T-034 / T-056 / T-131 测试开关与时钟缓存经端口清除；T-131 限流豁免复用 `common/web` 测试辅助路径判定工具；T-011 / T-012 按 coding-standards V1.11 7.1「按路径工作的过滤器」实现；T-013 行政区划种子多行 `INSERT`（每条 ≤ 500 行）；以上除 T-012 / T-048 / T-049 外估算不变；(3) 6.2 登记落点；R-17 更新；新增 R-20（T-012 实现前 test 环境重置后种子账号无密码，1A E2E 登录受影响）；R-1 更新。估算：1A 78.4 → 79.5（后端 48.45 → 49.55；T-009 +1、T-012 +0.1）；1B 24.2 → 24.4（后端 18.7 → 18.9；T-048 +0.1、T-049 +0.1）；合计 210.65 → 211.95，任务数不变（133）。**T-009、T-012 在全部迭代关键路径的瓶颈前段**：1A 关键路径 27.75 → 28.85（+1.1），路径不变；其余迭代终点累计相应后移（脚本重算，见 3.3） | 技术负责人 | CR-T-009；设计澄清（T-009 开发、CR-T-009） |
| V1.10 | 2026-12-09 | 按 CR-T-009 第 2 轮遗留（结论通过，项目经理决定登记）调整：(1) **T-131** DoD 补：`GeneralIpRateLimitFilter`（T-006）改用 `common/web` 的 `TestSupportPaths` 与路径段判定（coding-standards V1.11 7.1）；**R2-1**：`TestDataResetGateFilter` 只排除重置请求本身，其他测试辅助请求（API-398、API-404 同步扫描等）计入在途、重置第 1 步等待其结束，须在 API-404 合入前（同一分支内先于或随 API-404）完成并带测试；**R2-3**：真实 Tomcat 下的路径变体集成测试（`RANDOM_PORT`、原始 HTTP 客户端）落 T-131，经 Nginx 的真实链路由测试工程师在 test 环境执行 TC-238 / TC-239；估算 1.9 → 2.05（R2-1 +0.1、真实 Tomcat 测试 +0.05；`GeneralIpRateLimitFilter` 改用判定工具 V1.9 已计入），登记 R-17；(2) **T-133** 顺带 **R2-2**：`OutboxRelay` / `DeadlineScanner` 的 `stopAndAwait` 超时后旧线程仍可能运行，再启动会出现两个工作线程——循环检查中断，或旧线程未结束前拒绝再启动，带测试；估算 0.65 → 0.75；(3) 核对 T-012（重置后重写种子账号密码哈希 + 「重置后可登录」集成测试）、T-048（`@Order(100)` 重置后补建知识片段）的 DoD：V1.9 已写入，未改；(4) 6.2 登记落点；R-1、R-17 更新。估算：1A 79.5 → 79.75（后端 49.55 → 49.8；T-131 +0.15、T-133 +0.1），合计 211.95 → 212.2，任务数不变（133）；T-131 无后继、T-133 最早第 7.45 人天完成（T-033 最早开工第 18.35 人天），均不在关键路径上，各迭代关键路径与累计不变（脚本重算） | 技术负责人 | CR-T-009 第 2 轮遗留 |
| V1.11 | 2026-12-10 | 按 CR-T-133 遗留（结论通过，项目经理决定登记）调整：(1) **建议 7 → T-131 DoD**（须在 API-404 合入前完成）：扫描器未自动运行时重置第 1 步不调用 `stopAndAwait`、不等进行中的 API-404 `scanAll()`，且 API-404 通过闸门检查后、拿到 `runLock` 前存在窗口，可能与 TRUNCATE 并发；处理二选一——(a) `DeadlineScannerResetPause.pauseForReset` 无论 `isRunning()` 都调用 `stopAndAwait`（`pool == null` 时只等锁），`scanAll()` 拿到锁后再检查 `gate.isResetting()`、是则放弃；(b) API-404 计入在途、由 `awaitIdle` 等待（与 V1.10 R2-1 合并，推荐）；带测试；(2) **建议 8 → T-131 DoD**：`DeadlineScannerTest` 补「另一线程同步调用 `scanAll()` 时 `stopAndAwait` 等它」与「`tryLock` 被中断返回 false」两条用例（与 API-404 同处）；(3) **建议 6 → T-055（可选、低优先，估算不变）**：`HealthDegradedIT` 改为参照 `RedisDownIT` 只替换 `DataRedisConnectionDetails`，使其经过 Lettuce 退避定制器；如 1B 前有其他任务先触及该 IT，由该任务顺带；(4) 建议 3（ArchUnit 不查接口上的 `@SpringBootTest`，设计 8.1 只要求父类链）、建议 4 留档不做；(5) 6.2 登记落点；R-1、R-13、R-17 更新。估算：1A 79.75 → 79.85（后端 49.8 → 49.9；T-131 2.05 → 2.15：建议 7 +0.05、建议 8 +0.05），合计 212.2 → 212.3，任务数不变（133）；T-131 无后继、不在关键路径上，各迭代关键路径与累计不变（脚本重算） | 技术负责人 | CR-T-133 遗留 |
| V1.12 | 2026-12-15 | 按 CR-T-011 遗留与设计澄清（T-011 开发）调整：(1) T-011 默认昵称改「砚友」+ 手机号后 4 位（状态字段不动）；(2) T-012 增加通用路径工具抽取、`SessionService.open` / `SessionResolver.resolve` 参数、运营账号名 ≤ 32 位先校验、请求体类型宽松转换收紧（+0.1，1.7 → 1.8）；(3) T-061 DoD 增加其他会话失效逐个登记注销、`LoginGuardService.attempt` 不入事务、启用 `BUYER_PASSWORD` 与 10012 并更新 `BuyerAuthIT`；(4) T-119 增加 30 天保持登录落库口径。估算：1A 79.85 → 79.95，合计 212.3 → 212.4；关键路径同步 | 技术负责人 | CR-T-011 遗留 |

---

## 0. 规划说明

### 0.1 迭代划分原则
- **迭代划分以 PRD 2.1 为准**：Sprint 1A（17 条 REQ）、1B（6 条）、2、3、4，每个 REQ 的部分验收标准随后续迭代上线的，按 PRD / api.md「迭代」列 / ux-spec「首期 Sprint」列拆到对应迭代的任务中（如 REQ-001 密码登录 → S2，REQ-012-AC3 差异高亮 → S2）。
- **迭代内分批**：本项目每个迭代的任务数超过 12 个，按依赖关系在迭代内分批，批次只是开发顺序，验收仍按整个迭代：
  - **1A-1 地基与内容后台**（33 个任务，含后补的 T-131、T-132、T-133）：工程与横切框架、账号、浏览、商品与文化内容后台、测试辅助扩展、common 基础件后续修复（1、2）；
  - **1A-2 交易链路**（15 个任务）：立即购买 → 模拟支付 → 取消 / 超时 → 发货 → 确认收货 → 结算台账；
  - **2-1 交易补全**（13 个任务）：密码登录、标准品、搜索、购物车、拆单与合并支付；
  - **2-2 售后、结算、导购与消息**（21 个任务）。
  - 1B、S3、S4 不分批。
- **粒度**：每个任务 0.5～2 人天、一个分支（`feature/T-xxx-英文短描述`）、一次代码评审；跨前后端的需求拆成后端任务和前端任务。前端任务依赖对应后端接口任务；后端未完成时前端可以先按 api.md 分册用 mock 开发，但**合入 develop 前须对接真实接口自测**。
- **A-34 导购技术验证（T-046）** 归入 Sprint 1B，但在 Sprint 1A 期间与 1A 任务并行开展，不计入 1A 的验收范围；**只输出验证报告，代码不合入 develop**（用户 2026-12-03 确认），可复用部分在 T-047～T-054 按正式任务重写并评审。
- **新增任务的编号**：评审后新增的任务按编号顺延（如 T-131～T-133），不插号、不复用；后补任务可以被编号更小的任务依赖（如 T-033 依赖 T-132），依赖图仍须无环；所属批次以「迭代」列为准。
- **人力配置**（用户 2026-12-03 确认）：2 条后端开发线 + 1 条前端开发线；运维任务由运维工程师穿插完成。

### 0.2 通用完成定义（每个任务的 DoD 都隐含以下各项，任务详情只写补充项）
- [ ] 关联验收标准全部实现，每条 AC 至少一条测试，`@DisplayName`（后端）或用例名（前端）带 AC 编号（coding-standards 8.3-1）
- [ ] 接口路径、参数、响应字段、错误码、校验顺序与 api.md 及分册一致；表结构与 database.md / schema.sql 一致（需要改表时先走设计澄清，新增迁移脚本，不改已合入的迁移）
- [ ] 涉及 8 类归属数据的接口有越权测试（篡改标识返回「不存在」，对方数据不变，NFR-007）
- [ ] 后端：`.\mvnw.cmd spotless:check`、`.\mvnw.cmd verify`（含 ArchUnit、Testcontainers 集成测试、JaCoCo 阈值）通过；前端：`npm run lint`、`npm run format:check`、`npm run typecheck`、`npm run test` 通过
- [ ] **每个提交都应通过上述检查命令**（V1.4，CR-T-005 建议 13；前后端都适用）：提交前运行，不只在分支顶端通过；修正放进对应主题的提交，或单独以 `style:` / `test:` 等提交并在提交信息中写明修正对象，不混入主题无关的提交（保证 `git bisect` 与逐提交评审可用）
- [ ] **新增事件类型**（V1.6，coding-standards V1.8 7.3-2）：先经设计澄清登记到 database.md 5.19，并在同一任务内同步 `EventType`（及需要时 `EventAggregateType`）与新增迁移重建 `ck_sys_outbox_event_event_type`（不改已合入的迁移）；T-007 的事件类型目录守卫测试必须通过
- [ ] **集成测试基类**（V1.7，architecture.md V1.9 6.6）：启动完整应用上下文的后端集成测试必须继承 `support/IntegrationTestBase`（截止扫描器不自动运行，需要时直接调用 `DeadlineScanner.scanAll()`）或 `support/DeadlineScanIntegrationTestBase`（扫描器自动运行），不得另写 `@SpringBootTest` 自建上下文（不启动 Spring 上下文、直接构造组件的集成测试不受此限）；V1.8 起由 T-133 的 ArchUnit 守卫强制（coding-standards V1.10 8.1）
- [ ] **截止扫描任务**（V1.7，architecture.md V1.9 3.5、coding-standards V1.9 5-10 / 8.3-8；适用于承担 architecture 3.5 扫描任务的 T-034（退款补偿）、T-035（支付超时取消）、T-038（自动确认收货）、T-048（向量补偿）、T-052（导购回答超时清理）、T-076（售后自动同意 / 退货寄回超时 / 商家收货超时）、T-077（售后退款补偿）、T-080（转可结算）、T-091（售后截止前 12 小时提醒）、T-104（商家可能正忙）、T-112（监管连带取消补偿）、T-121（待支付 5 分钟提醒）、T-127（沙箱支付结果补查）等）：实现 `DeadlineJob.findDue(now, after, limit)`，按「截止列, id」升序键集续批并返回 `sort_at`（无合适时间列的只按 `id`，`sort_at` 为 `null`），任务不自行记忆游标；到期处理集成测试继承 `DeadlineScanIntegrationTestBase`，并覆盖「**同一截止时刻 101 条跨批不重不漏**」
- [ ] 不新增未登记的依赖（新增须在开发说明写理由，coding-standards 第 10 节）；不提交密钥、`.env`、`application-local.yml`
- [ ] 前端买家端页面在 360 / 375 / 430 / 1280 / 1920px 宽度下无横向滚动、无功能缺失（NFR-011）；后台页面 ≥ 1280px 正常
- [ ] 代码评审无阻断 / 严重问题

### 0.3 前置事项（非开发任务，由项目经理跟踪）
| 编号 | 事项 | 负责 | 最晚完成 | 说明 |
|---|---|---|---|---|
| PRE-01 | **NFR-019 备案证明**：截取网信办「生成式人工智能服务已备案信息」公告中通义千问条目（Q-02），存入 `docs/03-design/reviews/` 或看板附件 | 项目经理 / 用户 | T-001 开工前 | design-review-v0.4 遗留事项 3；未完成则 T-046 不开工 |
| PRE-02 | 开发机安装 Docker Desktop（WSL2 内存 ≥ 6GB）、JDK 21、Node 22.12+ | 用户 | T-001 开工前 | architecture.md 8.1 前置要求；T-001 要在 MySQL 8.4 上实测 schema.sql 与种子 |
| PRE-03 | 阿里云百炼账号与 API Key（`INKSTONE_LLM_API_KEY`），确认 P-18 预算（测试 ¥100 / 演示 ¥200） | 用户 | T-046 开工前（1A 期间） | Q-01 |
| PRE-04 | cpolar 账号与隧道（指向 `localhost:8088`） | 用户 | T-003 验收前 | **已完成**（2026-12-05，随机域名隧道，地址变化按 deployment.md / cpolar README 处理）。Q-03、Q-12；GQ-04 两台设备验证真实 IP 需要 |
| PRE-05 | 测试工程师：`tests/` 工程骨架（`cd tests; npm ci; npx playwright install chromium` 可执行）、1A 测试用例；`tests/guide-eval/` 评测集、测试知识库快照与判定程序 | 测试工程师 | 用例：1A 开发中；评测集：T-046 结束前 | architecture 8.1 中 `tests/` 相关命令不属于 T-001 / T-002 的验收范围；评测集供 T-046 试跑与 1B 验收（G-2） |
| PRE-06 | 运营内容准备：通用知识库已发布条目 ≥ 30 条、每个分类 ≥ 2 条；核实种子中 9 条占位条目的出处（D-Q1） | 用户（运营） | Sprint 1B 演示前 | G-5 (1)；种子不代替运营核实（database.md 8.2） |
| PRE-07 | 支付宝开放平台沙箱开发者账号、应用私钥 / 支付宝公钥 | 用户 | Sprint 4 开工前 | Q-07、REQ-046 规则 7 |
| PRE-08 | 种子事项 D-Q1～D-Q3 终审确认 | 用户 | T-001 合入前 | architecture 13.6；当前按推荐执行 |
| PRE-09 | **CHG-004**：测试工程师在用例设计中发现的 PRD 歧义类问题合并为一张变更单，走 `/sdlc-change` 批准并联动修订 PRD / 交互 / 设计 | 项目经理 / 产品经理 / 用户 | **P5 开工前（1A 开工前置）** | **已完成**（CHG-004 用户 2026-12-03 批准，PRD 升 V1.4，设计已修订；本文件 V1.1 已按「变更任务调整」修订） |
| PRE-10 | **测试工具缺口设计澄清**：可推进时钟（test 环境运行时推进时间）、模拟支付不可用开关、短信故障注入、测试环境限流放宽 / 白名单、后台空闲超时可配、NFR-002 服务端耗时来源（如响应头或日志字段）；由架构师补充到 system.md / payment.md / architecture 6.5～6.6 | 项目经理 / 架构师 | T-009、T-131 开工前（模拟支付开关在 T-034 开工前） | **已完成**（2026-12-03，system.md 第 7 节、payment.md 7.1）。落点：T-131（API-404、API-397 `clock_at` / 夹具、API-405、API-406 + `X-Test-Client-IP`）、T-006（通用 IP 限流 42901 与 `ClientIpResolver`）、T-003（Nginx JSON 访问日志 `upstream_response_time` 作为 NFR-002 数据来源）、T-034（`mock_create_mode`、API-401 `DUPLICATE`）、T-055（夹具 `REQ014_SHOP_STORY`）、T-127（自签 RSA 签名集成测试）；后台空闲超时**不新增配置**，用 API-404 推进时钟验收 |

---

## 1. 迭代计划
| 迭代 | 目标 | 包含需求 | 任务数 | 估算（人天） | 计划版本 | 状态 |
|---|---|---|---|---|---|---|
| Sprint 1A | 交易链路 + 内容后台：买家验证码登录、后台登录、地址、首页 / 类目 / 详情、孤品发布与锁定、文化档案录入与审核、通用知识库维护、立即购买、模拟支付（含异常款项退回）、取消与超时、发货、确认收货、结算记录。验收 G-3、G-4 | REQ-001（验证码登录）、002、003、004、005（含 AC9，CHG-004）、008、010（孤品）、011、012（差异高亮除外）、013、026、028、029（含 CHG-002 取消原因）、030、031、033（AC1、2、5，AC5 为 CHG-004）、036 | 48（1A-1：33；1A-2：15） | 79.95（后端 50.0、前端 27.85、运维 2.1；含后补的 T-131 2.15 人天、T-132 0.3 人天、T-133 0.75 人天；T-006 的运维小修计入后端） | v0.1.0（内部集成版） | 未开始 |
| Sprint 1B | AI 导购 + 物流：知识库可见性与检索、导购会话与上下文（含 API-144 游客会话归入，GQ-01 提前）、商品咨询、文化讲解（含评测集）、能力边界、模拟物流轨迹。验收 G-1（16 步演示）、G-2、G-5 (1) | REQ-014、016、017（商品对比除外；含 AC12，CHG-004）、018、021、032 | 15 | 24.4（后端 18.9、前端 4.5、运维 1；含 1A 期间并行的 T-046 2 人天） | v0.2.0（G-1 演示版） | 未开始 |
| Sprint 2 | 交易与导购补全：标准品多规格、搜索、购物车与拆单、合并支付、售后与退款（含 CHG-002 售后原因矩阵）、结算流转与执行、导购推荐（含 REQ-019-AC6 新判定）与订单查询、站内消息；后移项：密码登录、档案差异高亮、导购历史对话、商品对比 | REQ-001（密码）、006、009、010（标准品）、012-AC3、014-AC9、016-AC4、017-AC7、019（含 AC7，CHG-004）、020、025（含 AC5、AC6，CHG-004）、027、031-AC3 / AC6、033-AC3 / AC4、034、035、037、043（AC1～3、AC8，AC8 为 CHG-004） | 34（2-1：13；2-2：21） | 55.05（后端 33.8、前端 21.25） | v0.3.0 | 未开始 |
| Sprint 3 | 商家生态：入驻申请与审核、店铺信息与店铺主页、在线客服与留言、导购转人工、佣金与参数配置。验收 G-6 | REQ-007（AC2 随 S4 验收）、022、024、038（含 AC5，CHG-004）、039、040、041 | 16 | 24.5（后端 12、前端 12.5） | v0.4.0 | 未开始 |
| Sprint 4 | 多端与运营：平台监管（含 CHG-003 监管类商家消息）、Windows 客户端与桌面通知、导购反馈抽检、文化知识浏览页、支付宝沙箱 | REQ-015、023、042、043（AC4～7）、044、045、046 | 20 | 28.5（后端 14.5、前端 13、运维 1） | v1.0.0（首期发布） | 未开始 |
| **合计** | | 46 条 REQ（REQ-044-AC5 已废弃） | **133** | **212.4** | | |

说明：
- 估算为单人开发人天（含单元 / 集成测试与自测），不含测试工程师的用例与执行、项目经理组织的评审。
- Sprint 1A 是整个首期最重的迭代（后端约 50.0 人天）：它承载了全部横切框架（T-001～T-010、T-131～T-133）和最复杂的资金链路（支付结果统一处理、异常款项退回）。**用户 2026-12-03 确认 1A 不压缩（原 71.5 人天范围保持不变；T-131 为测试工具缺口后补，原 1.5 人天、现 2.15 人天；V1.1 起 CHG-004 与 PRE-10 合计 +0.7 人天；V1.2 设计澄清 +1.2 人天；V1.3（CR-T-004）+0.75 人天；V1.4（CR-T-005 / 设计澄清 T-005 开发）前端 +0.75 人天；V1.5（设计澄清 CR-T-006）后端 +0.45 人天；V1.6（设计澄清 CR-T-007）后端 +0.4 人天；V1.7（设计澄清 CR-T-008、CR-T-007 遗留）后端 +0.45 人天；V1.8（设计澄清 CR-T-008 遗留、CR-T-132 遗留）后端 +0.45 人天；V1.9（设计澄清 T-009 开发、CR-T-009）后端 +1.1 人天；V1.10（CR-T-009 第 2 轮遗留）后端 +0.25 人天；V1.11（CR-T-133 遗留）后端 +0.1 人天）**。按确认的人力，两条后端线并行（「账号 / 内容」线与「交易 / 支付」线，1A-1 后半段即可分叉），前端一条线全程跟进，详见第 3 节关键路径。
- 计划版本号已由用户 2026-12-03 确认。
- V1.1（CHG-004、PRE-10）估算变化：1A +0.95（T-003 +0.1、T-038 +0.5、T-042 +0.1、T-131 +0.25）；1B +0.7（T-053 +0.25、T-054 +0.35、T-055 +0.1）；S2 +1.05（T-069 +0.3、T-072 +0.25、T-088 +0.5）；S3 0；S4 +0.5（T-127）。T-054（2.35）、T-088（2.5）、T-127（2.5）、T-003 / T-042（2.1）略超单任务 2 人天的粒度上限：1A 的两个按原任务执行；T-054、T-088、T-127 在「规划下一迭代」细化时评估是否拆分（R-17）。
- V1.2（设计澄清 CR-T-001 / CR-T-002 / CR-T-003、RISK-07）估算变化：全部在 1A，+1.2（T-004 +0.5、T-006 +0.2、T-010 +0.1、T-011 +0.2、T-012 +0.1、T-131 +0.1）；1B / S2 / S3 / S4 不变（T-055 删除兜底、T-077 / T-038 只是承担方统一，工作量不变）。T-006、T-011（2.2）略超粒度上限，按原任务执行（R-17）；1A 关键路径 26 → 27 人天（T-004、T-006、T-011、T-012 均在瓶颈前段）。
- V1.3（代码评审 CR-T-004 与设计澄清 T-004 开发 / CR-T-004）估算变化：全部在 1A，+0.75（T-004 2 → 2.5：`@DecimalScale`、`InterceptorOrders`、`@ViewShaped` 与 3 条 ArchUnit 规则、`ProductCategory` 下移、守卫测试解析文档、`toString()` 脱敏；T-014 2 → 2.25：ArchUnit 规则 (b) 可达性改造、(d) 收紧与夹具，coding-standards V1.5 6-8，设计澄清 CR-T-004 建议 14）；其余任务只补 DoD / 实现要点说明，估算不变。T-004、T-014 都在全部关键路径上，1A 关键路径 27 → 27.75 人天，其余迭代终点累计各 +0.75，路径不变（脚本重算）。T-004（2.5，已合入）、T-014（2.25）略超粒度上限，按原任务执行（R-17）。
- V1.4（代码评审 CR-T-005 与设计澄清 T-005 开发）估算变化：全部在 1A 前端，+0.75（T-025 1 → 2：新建 `packages/admin-ui` 工作区包、从 merchant 抽出后台布局与页面不存在页、按码点计数的字数限制输入组件及测试；T-028 1 → 0.75：直接引用 admin-ui）；其余任务只补实现要点 / DoD，估算不变。T-028 依赖补 T-025 后，T-025 → T-028 → T-030 链为 16.25 人天，远短于 1A 关键路径 27.75，各迭代关键路径不变（脚本重算）。**注意**：1A 前端合计 27.85 人天已略超 1A 关键路径（27.75），前端单线成为资源瓶颈，见 R-18。
- V1.5（代码评审 CR-T-006 遗留与设计澄清 CR-T-006）估算变化：全部在 1A 后端，+0.45（新增 T-132 0.3：幂等占位 60 秒 / 首次结果 10 分钟与写结果失败处理、Redis 订阅先探测后登记与监听容器指数退避、建议 16～18；T-007 1.5 → 1.6：RabbitMQ 连接恢复退避与日志口径；T-131 1.85 → 1.9：test-support 请求豁免通用 IP 限流）。T-132 只依赖 T-006（已合入），最早第 6.7 人天开工、第 7 人天完成，距 T-033 最早开工（第 17.25 人天）余量约 10 人天；T-007 → T-009 链（3.6）短于 T-006 → T-009（6.7）；T-131 无后继。各迭代关键路径与累计不变（脚本重算）。
- V1.6（代码评审 CR-T-007 第 1 轮与设计澄清 CR-T-007）估算变化：全部在 1A 后端，+0.4（T-007 1.6 → 2.0：outbox 健康指标捕获异常、事件类型 CHECK 新迁移与目录守卫集成测试、RabbitMQ / Redis 自定义健康指标与故障状态共用及「到期尝试只占用一次」、全部 logger 的日志断言与 `/actuator/health` 断言、CR 问题 3 / 4）；其余任务只补 DoD / 说明。T-007 仍在 2 人天粒度上限内；T-001 → T-007 = 4 人天，早于 T-006 完成（6.7），T-009 开工不受影响，余量 2.7 人天；各迭代关键路径与累计不变（脚本重算）。
- V1.7（代码评审 CR-T-008 第 1 轮与设计澄清 CR-T-008、CR-T-007 遗留）估算变化：全部在 1A 后端，+0.45（T-008 1 → 1.25：自动运行开关与两个测试基类、tick 捕获 `Throwable`、`LOG_PATTERN`、批次日志级别、键集续批契约改造与测试；新增 T-133 0.2：Lettuce 重连退避）。T-008 → T-031 / T-035 / T-038 / T-048：T-001 → T-008 = 3.25 人天，远早于 T-031 最早开工（第 15.25 人天），余量约 12 人天；T-133 依赖 T-006，第 6.9 人天完成、无后继。各迭代关键路径与累计不变（脚本重算）。
- V1.8（设计澄清 CR-T-008 遗留、CR-T-132 遗留，项目经理选项 A）估算变化：全部在 1A 后端，+0.45（T-133 0.2 → 0.65：幂等占位带 token 与 Lua 比较后替换 / 删除 +0.3、`releaseQuietly` 与 Javadoc +0.05、完整上下文集成测试基类 ArchUnit 守卫 +0.1）。T-133 成为 T-034、T-035 的硬前置、T-033 的软前置：T-133 按依赖最早第 7.35 人天完成，T-033 最早开工第 17.25 人天（余量约 9.9 人天）、T-034 第 19.25 人天（余量约 11.9 人天），**不影响关键路径**；各迭代关键路径与累计不变（脚本重算）。T-133 仍在 2 人天粒度内。
- V1.9（代码评审 CR-T-009 第 1 轮与设计澄清 T-009 开发、CR-T-009）估算变化：1A 后端 +1.1（T-009 1.5 → 2.5：阻断问题 1 的路径规范化判定与 `;` / `%` 过滤器、库名校验、第 1 步超时即失败、API-398 子项与单位、`Operator` 取回与长度、ArchUnit 规则、缓存提交后删与失败路径 HTTP 集成测试，架构师估约 1 人天；T-012 1.6 → 1.7：重置后重写种子账号密码哈希）；1B 后端 +0.2（T-048、T-049 各 +0.1：重置参与方）；其余承接项只补实现要点 / DoD。**T-009、T-012 都在瓶颈前段**，全部迭代关键路径累计后移：1A 27.75 → 28.85（+1.1），1A 次关键 26.85 → 27.95，1B 物流链 27.85 → 28.95、导购链 27.25 → 28.55（另含 T-048 / T-049 +0.2），S2 37.25 → 38.35，S3 26.25 → 27.55，S4 34.75 → 35.85；路径本身不变（脚本重算）。T-009（2.5）、T-048 / T-049（2.1）超粒度上限的处理见 R-17。
- V1.10（CR-T-009 第 2 轮遗留）估算变化：全部在 1A 后端，+0.25（T-131 1.9 → 2.05：R2-1 重置闸门只排除重置请求本身 +0.1、真实 Tomcat 路径变体测试 +0.05；T-133 0.65 → 0.75：R2-2 停止超时后不出现两个工作线程）。T-131 无后继；T-133 最早第 7.45 人天完成，距 T-033 最早开工（第 18.35 人天）余量约 10.9 人天、距 T-034（第 20.35 人天）约 12.9 人天；各迭代关键路径与累计不变（脚本重算）。T-131（2.05）略超粒度上限，见 R-17。
- V1.12（CR-T-011 遗留、设计澄清 T-011 开发）估算变化：全部在 1A 后端，+0.1（T-012 1.7 → 1.8：请求体类型宽松转换收紧；路径工具抽取、会话参数、运营账号名校验、T-061 / T-119 补充均在原范围内、不加估算）。T-012 在关键路径上：1A 79.85 → 79.95（后端 49.9 → 50.0），合计 212.3 → 212.4，1A 关键路径 28.85 → 28.95，次关键 28.05、1B 29.05、导购链 28.65、S2 38.45、S3 27.65、S4 35.95，瓶颈前段 13.1 → 13.2（脚本重算）。任务数不变（133）。
- V1.11（CR-T-133 遗留）估算变化：全部在 1A 后端，+0.1（T-131 2.05 → 2.15：建议 7 重置第 1 步与 API-404 `scanAll()` 的等待 / 放弃 +0.05，若按 (b) 与 R2-1 合并实现则主要是测试；建议 8 `DeadlineScannerTest` 两条用例 +0.05）；建议 6 落 T-055 为可选项、估算不变。T-131 无后继，各迭代关键路径与累计不变（脚本重算）。
- 验收迭代调整（用户 2026-12-03 确认，测试工程师提出）：**REQ-007-AC2**（冻结店铺的主页显示「店铺暂停营业」）依赖 S4 的店铺冻结，随 S4 验收；**REQ-017-AC9**（标准品问「支持七天无理由吗」）依赖 S2 的标准品，随 S2 验收；**REQ-014-AC7**（店铺简介中的虚构说法不被复述）所需的店铺简介在 S3 前无法通过页面编辑，由 T-055 在 test 环境预置数据，仍随 1B 验收。

---

## 2. 任务总表
状态取值：待开发 / 开发中 / 已完成 / 已取消。「迭代」列中 1A-1 / 1A-2 / 2-1 / 2-2 为迭代内批次。

| 编号 | 标题 | 迭代 | 角色 | 关联需求 | 关联接口 / 表 / 页面 | 依赖 | 估算 | 状态 | 分支 | 评审记录 |
|---|---|---|---|---|---|---|---|---|---|---|
| T-001 | 后端工程初始化 | 1A-1 | 后端 | —（框架件：NFR-006 / 015 / 018） | 全部 51 张表（Flyway 基线）；种子 base / demo 拆分 | — | 2 | 已完成 | feature/T-001-backend-scaffold | [CR-T-001](../05-dev/reviews/CR-T-001.md) |
| T-002 | 前端工程初始化（三个应用 + shared 包） | 1A-1 | 前端 | — | frontend/apps/buyer、merchant、ops；packages/shared | — | 2 | 已完成 | feature/T-002-frontend-scaffold | [CR-T-002](../05-dev/reviews/CR-T-002.md) |
| T-003 | 演示 / 测试环境容器化、Nginx 与 cpolar 穿透 | 1A-1 | 运维 | NFR-006、NFR-011；GQ-04 | deploy/docker-compose.yml、nginx、mysql、redis、rabbitmq、cpolar、demo-assets；Nginx JSON 访问日志（`upstream_response_time`，NFR-002 数据来源，PRE-10） | T-001、T-002 | 2.1 | 已完成 | feature/T-003-deploy-nginx-cpolar | [CR-T-003](../05-dev/reviews/CR-T-003.md) |
| T-004 | 后端共享 DTO、枚举字典与错误码目录 | 1A-1 | 后端 | 横切（NFR-007、NFR-015） | ShopBrief、FileRef、OperationRecord、ProductCard、ProductLiveState、OrderSummary、OrderDetail 等；database.md 第 5 节；api.md 第 2 节（含 2.5 失败响应 `data` 键目录）；`BizException` 结构化 `data`、`@MoneyInput`（coding-standards 4.1.1、6-8，设计澄清 V1.2）；`@DecimalScale`、`InterceptorOrders`、`@ViewShaped`、`common/dict.ProductCategory`（coding-standards V1.4、architecture.md V1.5，CR-T-004） | T-001 | 2.5 | 已完成 | feature/T-004-shared-dto-errors | [CR-T-004](../05-dev/reviews/CR-T-004.md) |
| T-005 | 前端 shared：类型、枚举中文名、错误码映射与格式化 | 1A-1 | 前端 | 横切（NFR-008、NFR-015、NFR-017、NFR-018） | packages/shared；API-395；api.md 2.5 `ErrorDataMap`；api.md V1.7 1.4 / 1.8（设计澄清 T-005 开发）；删除 Vite `/ws` 代理（设计澄清 V1.2） | T-002 | 1.5 | 已完成 | feature/T-005-frontend-shared | [CR-T-005](../05-dev/reviews/CR-T-005.md) |
| T-006 | common 基础件：编号、金额、脱敏、码点、Redis 封装与降级、幂等键 | 1A-1 | 后端（含运维小修） | NFR-008、NFR-013、NFR-015、NFR-017；api.md 1.14（通用 IP 限流 42901，PRE-10）；RISK-09 ① | common/id、money、mask、text、redis；api.md 1.8；通用 IP 限流（600 次 / 分）、`ClientIpResolver`；`RequestIdFilter` 沿用 `X-Request-Id`、Redis 键前缀（architecture 3.9.4）；deploy/nginx `X-Request-Id` 与访问日志 `request_id`（architecture 6.3，设计澄清 V1.2） | T-004 | 2.2 | 已完成 | feature/T-006-common-foundation | [CR-T-006](../05-dev/reviews/CR-T-006.md) |
| T-007 | 事务外发表、RabbitMQ 拓扑与投递器 | 1A-1 | 后端 | NFR-013（ADR-015） | sys_outbox_event；common/event；RabbitMQ 连接恢复退避与日志口径（architecture.md V1.7 6.3，设计澄清 CR-T-006）；事件类型 CHECK 修复迁移、Redis / RabbitMQ / outbox 健康指标（database.md V1.5 4.51、architecture.md V1.8 6.3，设计澄清 CR-T-007） | T-001 | 2 | 已完成 | feature/T-007-outbox-rabbitmq | [CR-T-007](../05-dev/reviews/CR-T-007.md) |
| T-008 | 截止时刻扫描器框架与可推进时钟 | 1A-1 | 后端 | NFR-018 | scheduler；support/MutableClock；键集续批与自动运行开关 `inkstone.scheduler.deadline-scan.auto-startup`、`IntegrationTestBase` / `DeadlineScanIntegrationTestBase`、`LOG_PATTERN`（architecture.md V1.9 3.5 / 6.3 / 6.6，设计澄清 CR-T-008） | T-001 | 1.25 | 已完成 | feature/T-008-deadline-scanner-clock | [CR-T-008](../05-dev/reviews/CR-T-008.md) |
| T-009 | system 基础：业务参数、操作日志、公共字典与测试辅助 | 1A-1 | 后端 | NFR-014；REQ-038（只读部分） | sys_param、sys_operation_log；API-395、API-397、API-398；`system/port/TestDataResetListener`「重置参与方」、测试辅助路径规范化判定与 `;` / `%` 路径拒绝、重置前库名校验（api/system.md V1.7、api.md V1.10 2.2，设计澄清 T-009 开发 / CR-T-009） | T-006、T-007 | 2.5 | 已完成 | feature/T-009-system-foundation | [CR-T-009](../05-dev/reviews/CR-T-009.md) |
| T-010 | 文件上传与下载（本地存储端口） | 1A-1 | 后端 | REQ-008、REQ-011、REQ-013（上传） | sys_file；API-393、API-394；StoragePort；`inkstone.storage.root` ← `INKSTONE_FILE_ROOT`、dev 输出 `/files/pub/**`（architecture 3.4，设计澄清 V1.2） | T-009 | 1.6 | 开发中 | feature/T-010-file-storage | |
| T-011 | 买家验证码登录与会话 | 1A-1 | 后端 | REQ-001（AC1～3、5、6、8）、NFR-006 | acc_buyer、acc_session、acc_sms_code、acc_login_guard；API-001、002、006、007、008；SmsPort；`Origin` 校验（买家端，architecture 6.1 / api.md 1.3，设计澄清 V1.2） | T-006、T-009 | 2.2 | 已完成 | feature/T-011-buyer-sms-login | [CR-T-011](../05-dev/reviews/CR-T-011.md) |
| T-012 | 商家 / 运营登录与三端会话隔离 | 1A-1 | 后端 | REQ-002（AC1～5）、NFR-006 | acc_merchant、acc_ops；API-017～024；`Origin` 校验（商家 / 运营端，设计澄清 V1.2）；重置参与方：种子账号密码哈希重写（api/system.md V1.7 API-397） | T-011 | 1.8 | 待开发 | | |
| T-013 | 收货地址与行政区划 | 1A-1 | 后端 | REQ-003（AC1～4） | acc_address、sys_region；API-010～016 | T-011 | 1.5 | 待开发 | | |
| T-014 | 孤品发布与管理（商家） | 1A-1 | 后端 | REQ-008（AC1～6） | prd_product、prd_media、prd_sku；API-070～077；ArchUnit 金额规则 (b)(d) 改造（coding-standards V1.5 6-8） | T-010、T-012 | 2.25 | 待开发 | | |
| T-015 | 商品实时状态与孤品锁定 / 释放 / 售出服务 | 1A-1 | 后端 | REQ-010（规则 2、5）、NFR-004 | prd_product；ProductLiveState | T-014 | 1 | 待开发 | | |
| T-016 | 文化档案录入与版本（商家） | 1A-1 | 后端 | REQ-011（AC1～5） | cul_archive、cul_archive_version、cul_archive_pattern、cul_archive_reference；API-100～109 | T-014 | 2 | 待开发 | | |
| T-017 | 文化档案审核（运营） | 1A-1 | 后端 | REQ-012（AC1、2、4） | cul_archive_version、sys_operation_log；API-110～114 | T-016 | 1.5 | 待开发 | | |
| T-018 | 通用知识条目维护（运营） | 1A-1 | 后端 | REQ-013（AC1～4） | cul_knowledge_entry、cul_knowledge_revision、cul_knowledge_source；API-120～126 | T-010、T-012 | 1.5 | 待开发 | | |
| T-019 | 首页与类目浏览接口 | 1A-1 | 后端 | REQ-004（AC1～4） | API-040、API-041；ProductCard | T-015 | 1 | 待开发 | | |
| T-020 | 商品详情、文化故事与知识条目详情接口 | 1A-1 | 后端 | REQ-005（AC1～4、6～8）、REQ-014（规则 4）、REQ-013（规则 3）、REQ-005-AC9（CHG-004） | API-042、API-047 | T-015、T-017、T-018 | 1.5 | 待开发 |  |  |
| T-021 | 买家端框架、登录弹窗、个人中心与协议页 | 1A-1 | 前端 | REQ-001（AC1～3、5、6、8） | PG-050、PG-051、PG-054；页头页脚 | T-005、T-011 | 2 | 待开发 | | |
| T-022 | 收货地址管理页与地址选择组件 | 1A-1 | 前端 | REQ-003（AC1～4） | PG-052、PG-052-L1、PG-011-L1 / L2 | T-021、T-013 | 1.5 | 待开发 | | |
| T-023 | 首页与类目商品列表页 | 1A-1 | 前端 | REQ-004（AC1～4）、NFR-001、NFR-011 | PG-001、PG-002 | T-021、T-019 | 1.5 | 待开发 | | |
| T-024 | 商品详情页与知识条目详情页 | 1A-1 | 前端 | REQ-005（AC1～8）、REQ-013（AC1、4）、REQ-005-AC9（CHG-004） | PG-004、PG-004-L1、PG-045 | T-023、T-020 | 2 | 待开发 |  |  |
| T-025 | 商家后台框架、登录页与首页骨架 | 1A-1 | 前端 | REQ-002（AC1、3、5）、NFR-017 | PG-101、PG-104；packages/admin-ui（architecture.md V1.6）；API-395 | T-005、T-012 | 2 | 待开发 | | |
| T-026 | 商品管理与孤品发布 / 编辑页 | 1A-1 | 前端 | REQ-008（AC1～6） | PG-110、PG-111 | T-025、T-014 | 2 | 待开发 | | |
| T-027 | 文化档案列表与编辑 / 版本页 | 1A-1 | 前端 | REQ-011（AC1～5）、REQ-012（AC2 商家侧） | PG-113、PG-114 | T-026、T-016 | 2 | 待开发 | | |
| T-028 | 运营后台框架、登录页与首页骨架 | 1A-1 | 前端 | REQ-002（AC2、4） | PG-201、PG-202；packages/admin-ui | T-005、T-012、T-025 | 0.75 | 待开发 | | |
| T-029 | 文化档案审核列表与详情页 | 1A-1 | 前端 | REQ-012（AC1、2、4） | PG-210、PG-211 | T-028、T-017 | 1.5 | 待开发 | | |
| T-030 | 通用知识条目列表与编辑页 | 1A-1 | 前端 | REQ-013（AC1～4） | PG-212、PG-213 | T-028、T-018 | 1.5 | 待开发 | | |
| T-031 | 确认订单与提交订单（立即购买） | 1A-2 | 后端 | REQ-026（AC1～7）、REQ-010（AC1、5～8）、NFR-004（孤品） | trd_checkout、trd_order、trd_order_item；API-196、API-197 | T-013、T-015、T-008 | 2 | 待开发 | | |
| T-032 | 买家订单列表、计数与详情 | 1A-2 | 后端 | REQ-030（AC1、3、4）、REQ-003-AC3、REQ-026-AC4 | API-198～200；OrderViewContributor | T-031 | 1.5 | 待开发 | | |
| T-033 | 收银台与模拟支付（含支付成功主流程） | 1A-2 | 后端 | REQ-028（AC1、2、5、9） | pay_payment、pay_payment_order、pay_notify；API-230～233；PaymentChannelPort / MockPaymentChannel | T-031、T-132 | 2 | 待开发 | | |
| T-034 | 支付结果异常分支与异常款项退回 | 1A-2 | 后端 | REQ-028（AC3、4、6～8） | pay_notify、pay_return_back、pay_refund；API-401、API-402；refund.requested；API-402 `mock_create_mode`、API-401 `DUPLICATE` 返回（PRE-10） | T-033、T-007、T-133 | 2 | 待开发 |  |  |
| T-035 | 买家取消与支付超时自动取消（含 CHG-002 取消原因） | 1A-2 | 后端 | REQ-029（AC1～7）、REQ-010（AC2、3） | API-201；支付超时扫描；OrderPaymentGuard | T-034、T-008、T-133 | 2 | 待开发 | | |
| T-036 | 退款异常（运营）：列表、详情与重新发起 | 1A-2 | 后端 | REQ-028（AC8，规则 11） | API-235～237（aftersale 模块实现） | T-034、T-132 | 1 | 待开发 | | |
| T-037 | 商家订单管理、发货与修改物流 | 1A-2 | 后端 | REQ-031（AC1、2、4、5）、NFR-008 | ful_shipment；API-250～254；ShipmentGuard | T-032、T-034 | 2 | 待开发 | | |
| T-038 | 确认收货（手动 / 自动） | 1A-2 | 后端 | REQ-033（AC1、2、5；AC5 为 CHG-004） | API-202；自动确认扫描；OrderLifecycleListener；`TradeOrderService.completeReceipt`（CHG-004 项 14） | T-037、T-008 | 1.5 | 待开发 |  |  |
| T-039 | 结算记录生成与运营结算台账 | 1A-2 | 后端 | REQ-036（AC1～5）、NFR-015 | stl_record；API-300、301、302、305 | T-038 | 1.5 | 待开发 | | |
| T-040 | 商家 / 运营首页待办接口 | 1A-2 | 后端 | REQ-002（AC1） | API-378、API-379；DashboardContributor | T-017、T-036、T-037 | 1 | 待开发 | | |
| T-041 | 确认订单页、收银台与支付结果页 | 1A-2 | 前端 | REQ-026（AC1～8）、REQ-028（AC1、2、5）、REQ-010（AC1、5、6）、G-4、NFR-016 | PG-011、PG-012、PG-013 | T-022、T-024、T-033 | 2 | 待开发 | | |
| T-042 | 我的订单与订单详情（取消、确认收货） | 1A-2 | 前端 | REQ-030（AC1～4）、REQ-029（AC1、3、6）、REQ-033（AC1）、REQ-033-AC5（CHG-004） | PG-020、PG-021、PG-021-L1、PG-021-L2 | T-041、T-032、T-035、T-038 | 2.1 | 待开发 |  |  |
| T-043 | 商家订单管理、订单详情与发货 | 1A-2 | 前端 | REQ-031（AC1、2、4、5） | PG-120、PG-121 | T-025、T-037 | 1.5 | 待开发 | | |
| T-044 | 运营结算台账、结算详情与退款异常页 | 1A-2 | 前端 | REQ-036（AC4、5）、REQ-028（AC8） | PG-230、PG-231、PG-233 | T-028、T-036、T-039 | 1.5 | 待开发 | | |
| T-045 | 商家 / 运营首页待办接入 | 1A-2 | 前端 | REQ-002（AC1） | PG-104、PG-202 | T-040、T-025、T-028 | 0.5 | 待开发 | | |
| T-046 | 导购技术验证（A-34，1A 期间并行） | 1B | 后端 | REQ-014、REQ-018（技术验证，不计 1A 验收） | 百炼 qwen-plus / qwen-flash / text-embedding-v4；tests/guide-eval 试跑 | T-001 | 2 | 待开发 | | |
| T-047 | 大模型与向量适配器、调用留痕与月度预算 | 1B | 后端 | NFR-010、NFR-019、NFR-020 | gd_llm_call；ChatModelPort、EmbeddingPort、FakeChatModel | T-046、T-009 | 1.5 | 待开发 | | |
| T-048 | 知识切片、向量生成、补建与向量补偿 | 1B | 后端 | REQ-014（规则 1～3）、NFR-005 | kb_chunk；kb.chunks.created；重置参与方 `@Order(100)` 补建知识片段（api/system.md V1.7 API-397） | T-047、T-007、T-008、T-017、T-018 | 2.1 | 待开发 | | |
| T-049 | 可见性快照、混合检索与来源解析 | 1B | 后端 | REQ-014（AC1～8、10；AC7 的预置数据见 T-055）、NFR-005 | knowledge/index；来源跳转目标；重置参与方 `@Order(200)` 重建可见来源快照（api/system.md V1.7 API-397） | T-048 | 2.1 | 待开发 | | |
| T-050 | 导购会话与上下文 | 1B | 后端 | REQ-016（AC1～3、5、7、8） | gd_session、gd_message；API-140、141、143、146 | T-011、T-020 | 1.5 | 待开发 | | |
| T-051 | 游客会话归入账号（GQ-01 提前到 1B） | 1B | 后端 | REQ-016-AC4（按 GQ-01 提前实现，验收仍按 REQ-016-AC4，随 S2 历史对话验收） | API-144 | T-050 | 0.5 | 待开发 | | |
| T-052 | 导购编排管线与流式回答（SSE） | 1B | 后端 | REQ-016、REQ-021（单流、超时）、NFR-003、NFR-009 | API-142；gd_message_source；回答超时清理扫描 | T-049、T-050 | 2 | 待开发 | | |
| T-053 | 导购：商品咨询 | 1B | 后端 | REQ-017（AC1～6、8、10、11；AC9 实现于本任务、随 S2 标准品验收）、REQ-017-AC12（CHG-004） | API-142 商品咨询意图；ProductCard | T-052 | 1.75 | 待开发 |  |  |
| T-054 | 导购：文化讲解（提示词 v1、冲突、来源兜底、来源打开） | 1B | 后端 | REQ-018（AC1～11）、G-2 | prompts/guide/v1；API-147（当前版本）；提示词 `manifest.yaml` 与 `fixed-statements.yaml`（CHG-004 项 4、6） | T-052 | 2.35 | 待开发 |  |  |
| T-055 | 导购能力边界：限流、预算、超时、注入防护与故障注入 | 1B | 后端 | REQ-021（AC1～12）、REQ-016（AC6、9、10）、REQ-014-AC7（预置数据）、NFR-013、NFR-020 | API-399、API-400；REQ-014-AC7 店铺简介预置数据（test 环境）；API-397 夹具 `REQ014_SHOP_STORY`（PRE-10）；REQ-016-AC9 经穿透地址验收（GQ-04 已取到真实 IP） | T-052 | 1.6 | 待开发 |  |  |
| T-056 | 模拟物流轨迹 | 1B | 后端 | REQ-032（AC1～3） | ful_trace；API-255、256、403；LogisticsTrackingPort | T-037 | 1.5 | 待开发 | | |
| T-057 | AI 导购面板与流式客户端 | 1B | 前端 | REQ-016、REQ-017、REQ-018、REQ-021（界面）、NFR-009、REQ-021-AC7（超时提示时延，CHG-004 项 5） | PG-040 | T-021、T-052 | 2 | 待开发 |  |  |
| T-058 | 导购入口、上下文与快捷问题接入（含登录后归入） | 1B | 前端 | REQ-016（AC1～3、8）、G-1 第 1～2 步 | PG-001、PG-004、PG-045 导购入口 | T-057、T-051、T-024 | 1.5 | 待开发 | | |
| T-059 | 物流轨迹展示（买家 / 商家订单详情） | 1B | 前端 | REQ-032（AC1～3）、REQ-030-AC2 | PG-021、PG-121 | T-042、T-043、T-056 | 1 | 待开发 | | |
| T-060 | 备份恢复脚本与演示前检查清单 | 1B | 运维 | NFR-014、G-1 | deploy/scripts/backup.ps1、restore.ps1 | T-003 | 1 | 待开发 | | |
| T-061 | 买家密码登录、设置与重置密码 | 2-1 | 后端 | REQ-001（AC4、7） | API-003、004、005、009 | T-011 | 1.5 | 待开发 | | |
| T-062 | 账号安全页与密码登录方式 | 2-1 | 前端 | REQ-001（AC4、7） | PG-053、PG-050 | T-061、T-021 | 1.5 | 待开发 | | |
| T-063 | 标准品发布、规格与 SKU（商家） | 2-1 | 后端 | REQ-009（AC1～6） | prd_spec、prd_spec_value、prd_sku；API-070～073（标准品） | T-014 | 2 | 待开发 | | |
| T-064 | 标准品库存扣减 / 回补与 SKU 实时状态 | 2-1 | 后端 | REQ-009（规则 3）、REQ-010、NFR-004（标准品） | prd_sku；SKU 实时状态 | T-063、T-015 | 1.5 | 待开发 | | |
| T-065 | 标准品发布 / 编辑页 | 2-1 | 前端 | REQ-009（AC1～6） | PG-112、PG-110 | T-063、T-026 | 2 | 待开发 | | |
| T-066 | 详情页规格选择与标准品展示 | 2-1 | 前端 | REQ-009、REQ-005-AC8 | PG-004、PG-004-L2 | T-064、T-024 | 1 | 待开发 | | |
| T-067 | 商品搜索与筛选 | 2-1 | 后端 | REQ-006（AC1～4） | API-043 | T-064 | 1.5 | 待开发 | | |
| T-068 | 搜索结果页 | 2-1 | 前端 | REQ-006（AC1～4） | PG-003 | T-067、T-023 | 1.5 | 待开发 | | |
| T-069 | 购物车 | 2-1 | 后端 | REQ-025（AC1～6；AC5、AC6 为 CHG-004） | cart_item；API-190～195；API-192 `cap_reason`、按 SKU 判定售罄（CHG-004 项 13、16） | T-064 | 1.8 | 待开发 |  |  |
| T-070 | 购物车结算与按店铺拆单 | 2-1 | 后端 | REQ-027（AC1、3～5） | API-196、197（购物车来源） | T-069、T-031 | 2 | 待开发 | | |
| T-071 | 合并支付 | 2-1 | 后端 | REQ-027（AC2、6） | API-230、231（合并） | T-070、T-034、T-132 | 1.5 | 待开发 | | |
| T-072 | 购物车页 | 2-1 | 前端 | REQ-025（AC1～6；AC5、AC6 为 CHG-004） | PG-010 | T-069、T-024 | 1.75 | 待开发 |  |  |
| T-073 | 拆单确认订单与合并支付前端 | 2-1 | 前端 | REQ-027（AC1～6） | PG-011、PG-012、PG-020 | T-070、T-071、T-041、T-072 | 1.5 | 待开发 | | |
| T-074 | 售后申请：原因矩阵、校验与提交（CHG-002 变更项 1） | 2-2 | 后端 | REQ-034（AC1～15） | as_aftersale；API-270、271 | T-038、T-064、T-132 | 2 | 待开发 | | |
| T-075 | 售后撤销、退货物流与买家售后查询 | 2-2 | 后端 | REQ-034（规则 7、8、10） | API-272～275 | T-074 | 1.5 | 待开发 | | |
| T-076 | 商家售后处理与超时自动处理 | 2-2 | 后端 | REQ-035（AC1～3、5、8～10）、REQ-031-AC3 | API-276～282、API-342；自动同意 / 退货超时 / 收货超时扫描 | T-075、T-008 | 2 | 待开发 | | |
| T-077 | 售后退款联动：订单、库存、自动确认暂停与退款执行 | 2-2 | 后端 | REQ-035（AC4、6、7）、REQ-033（AC3、4）、REQ-031-AC6 | AftersaleLifecycleListener；pay_refund；API-235～237（售后退款）；调用 `TradeOrderService.pauseAutoConfirm / resumeAutoConfirm`（trade.md V1.2 第 6 节） | T-076、T-034、T-132 | 2 | 待开发 |  |  |
| T-078 | 申请售后与售后详情页（买家） | 2-2 | 前端 | REQ-034（AC1～15） | PG-022、PG-023、PG-020 售后页签 | T-074、T-075、T-042 | 2 | 待开发 | | |
| T-079 | 售后管理与处理页（商家） | 2-2 | 前端 | REQ-035（AC1～10） | PG-122、PG-123、PG-121 售后记录 | T-076、T-043 | 2 | 待开发 | | |
| T-080 | 结算流转：转可结算、冲减、执行结算与批次 | 2-2 | 后端 | REQ-037（AC1～4、6～8） | stl_adjustment、stl_batch；API-300～304、306、307 | T-077、T-039、T-132 | 2 | 待开发 | | |
| T-081 | 商家结算台账（本店） | 2-2 | 后端 | REQ-037（AC5） | API-308～310 | T-080 | 1 | 待开发 | | |
| T-082 | 运营台账扩展、结算批次页与商家结算台账页 | 2-2 | 前端 | REQ-037（AC1～8） | PG-230、PG-231、PG-232、PG-140、PG-141 | T-080、T-081、T-044 | 2 | 待开发 | | |
| T-083 | 档案修订差异高亮（后端） | 2-2 | 后端 | REQ-012-AC3 | API-111（差异） | T-017 | 0.5 | 待开发 | | |
| T-084 | 档案修订差异高亮（前端） | 2-2 | 前端 | REQ-012-AC3 | PG-211 | T-083、T-029 | 1 | 待开发 | | |
| T-085 | 导购历史对话与历史来源状态 | 2-2 | 后端 | REQ-016-AC4、REQ-014-AC9 | API-145、API-147（历史来源） | T-054 | 1 | 待开发 | | |
| T-086 | 导购历史对话页 | 2-2 | 前端 | REQ-016-AC4、REQ-014-AC9 | PG-041 | T-085、T-057 | 1.5 | 待开发 | | |
| T-087 | 导购商品对比 | 2-2 | 后端 | REQ-017-AC7 | API-142 商品对比意图 | T-053 | 1 | 待开发 | | |
| T-088 | 导购推荐与送礼建议（含 CHG-002 变更项 3 固定表述） | 2-2 | 后端 | REQ-019（AC1～7；AC7 为 CHG-004） | API-142 推荐意图；prompts/guide | T-054、T-064 | 2.5 | 待开发 |  |  |
| T-089 | 导购订单与售后查询 | 2-2 | 后端 | REQ-020（AC1～9） | API-142 订单 / 售后意图；OrderSummary、AftersaleSummary、LogisticsTrace | T-075、T-056 | 2 | 待开发 | | |
| T-090 | 导购推荐卡片、订单 / 售后卡片与对比展示 | 2-2 | 前端 | REQ-017-AC7、REQ-019、REQ-020（界面） | PG-040 | T-087、T-088、T-089、T-057 | 1.5 | 待开发 | | |
| T-091 | 站内消息：事件消费、文案模板与消息接口 | 2-2 | 后端 | REQ-043（AC1～3、AC8；AC8 为 CHG-004） | msg_notice；API-370～377 | T-007、T-012 | 2 | 待开发 |  |  |
| T-092 | WebSocket 实时推送通道 | 2-2 | 后端 | REQ-043（角标实时）；REQ-024 / REQ-045 前置 | API-380、API-381 | T-091 | 1.5 | 待开发 | | |
| T-093 | 消息中心、未读角标与内容已不存在页 | 2-2 | 前端 | REQ-043（AC1～3） | PG-043、PG-131、PG-055；PG-104 待办扩展 | T-091、T-092、T-021、T-025 | 2 | 待开发 | | |
| T-094 | 数据保留清理任务 | 2-2 | 后端 | NFR-009、NFR-014 | 每日 03:00 清理扫描 | T-008、T-052 | 1 | 待开发 | | |
| T-095 | 商家申请账号注册与入驻申请 | 3 | 后端 | REQ-039（AC1～4） | acc_merchant、shop_application；API-018、019（申请人）、320～324 | T-012、T-010 | 2 | 待开发 | | |
| T-096 | 入驻审核与开通店铺 | 3 | 后端 | REQ-040（AC1～3） | shop、shop_return_address；API-330～333 | T-095 | 1.5 | 待开发 | | |
| T-097 | 店铺信息与退货地址管理 | 3 | 后端 | REQ-041（AC1～3） | API-340～346 | T-096 | 1.5 | 待开发 | | |
| T-098 | 店铺主页接口 | 3 | 后端 | REQ-007（AC1；AC2 实现于本任务、随 S4 店铺冻结验收） | API-044、045；API-042 店铺客服字段 | T-097 | 1 | 待开发 | | |
| T-099 | 商家申请注册与入驻申请页 | 3 | 前端 | REQ-039（AC1～4） | PG-102、PG-103、PG-101 入口 | T-095、T-025 | 2 | 待开发 | | |
| T-100 | 入驻审核列表与详情页 | 3 | 前端 | REQ-040（AC1～3） | PG-220、PG-221 | T-096、T-028 | 1.5 | 待开发 | | |
| T-101 | 店铺信息页 | 3 | 前端 | REQ-041（AC1～3） | PG-150 | T-097、T-025 | 1.5 | 待开发 | | |
| T-102 | 店铺主页 | 3 | 前端 | REQ-007（AC1；AC2 实现于本任务、随 S4 店铺冻结验收） | PG-005 | T-098、T-024 | 1.5 | 待开发 | | |
| T-103 | 客服会话与消息（买家 / 商家） | 3 | 后端 | REQ-024（AC1、3、5） | cs_conversation、cs_message；API-170～177、180、182～187 | T-092、T-032 | 2 | 待开发 | | |
| T-104 | 客服在线状态、留言、「商家可能正忙」与工作台 | 3 | 后端 | REQ-024（AC2、4） | API-178、179、181；忙碌提示扫描 | T-103 | 1.5 | 待开发 | | |
| T-105 | 导购转人工与返回 AI | 3 | 后端 | REQ-022（AC1～6）、G-6 | API-148、API-149 | T-104、T-052、T-132 | 1.5 | 待开发 | | |
| T-106 | 买家客服会话页 | 3 | 前端 | REQ-024（AC1～5） | PG-042、PG-051 入口 | T-103、T-093 | 2 | 待开发 | | |
| T-107 | 商家客服工作台 | 3 | 前端 | REQ-024（AC1～5）、REQ-022（AC1、3、5） | PG-130 | T-104、T-093 | 2 | 待开发 | | |
| T-108 | 导购面板转人工交互 | 3 | 前端 | REQ-022（AC1～6） | PG-040 | T-105、T-106 | 1 | 待开发 | | |
| T-109 | 业务参数配置 | 3 | 后端 | REQ-038（AC1～5；AC5 为 CHG-004） | API-390～392 | T-009 | 1 | 待开发 |  |  |
| T-110 | 佣金与业务参数页 | 3 | 前端 | REQ-038（AC1～5；AC5 为 CHG-004） | PG-260 | T-109、T-028 | 1 | 待开发 |  |  |
| T-111 | 商品监管：违规下架与解除违规 | 4 | 后端 | REQ-042（AC1、8）、NFR-014 | API-350～353；product.violation_off / violation_lifted（含 shop_frozen） | T-098、T-035 | 2 | 待开发 | | |
| T-112 | 店铺监管：冻结 / 解冻与连带处理 | 4 | 后端 | REQ-042（AC2、3、5～7） | API-354～357；监管连带取消补偿扫描 | T-111 | 2 | 待开发 | | |
| T-113 | 订单与售后监管（只读） | 4 | 后端 | REQ-042（AC4） | API-358～361 | T-077、T-056 | 1 | 待开发 | | |
| T-114 | 监管类商家站内消息与商品定位（CHG-003） | 4 | 后端 | REQ-043（AC4～7） | 消息 PRODUCT_VIOLATION_OFF / LIFTED、SHOP_FROZEN / UNFROZEN；API-070 product_id | T-112、T-091 | 1 | 待开发 | | |
| T-115 | 商品监管与店铺监管页 | 4 | 前端 | REQ-042（AC1～3、5～8） | PG-240、PG-241 | T-112、T-028 | 2 | 待开发 | | |
| T-116 | 订单与售后监管页 | 4 | 前端 | REQ-042（AC4） | PG-242、PG-243 | T-113、T-028 | 1.5 | 待开发 | | |
| T-117 | 商家端监管消息定位与冻结提示（CHG-003） | 4 | 前端 | REQ-043（AC4～7）、REQ-042（冻结提示） | PG-110、PG-131、PG-104 | T-114、T-093 | 1 | 待开发 | | |
| T-118 | Windows 客户端工程与窗口壳 | 4 | 前端 | REQ-044（AC1～3、6）、NFR-012 | frontend/apps/desktop；PG-061 | T-002 | 2 | 待开发 | | |
| T-119 | 客户端版本接口与 30 天保持登录 | 4 | 后端 | REQ-044（AC4、保持登录） | API-396、API-002（30 天） | T-011 | 1 | 待开发 | | |
| T-120 | 客户端设置、下载页与版本提示 | 4 | 前端 | REQ-044（AC4）、REQ-045（规则 3） | PG-060、PG-062 | T-118、T-119 | 1.5 | 待开发 | | |
| T-121 | 桌面通知事件与待支付提醒 | 4 | 后端 | REQ-045（AC1～3） | desktop.notify；待支付 5 分钟提醒扫描 | T-092 | 1 | 待开发 | | |
| T-122 | 桌面通知客户端展示与合并 | 4 | 前端 | REQ-045（AC1～3） | PG-063 | T-121、T-118 | 1 | 待开发 | | |
| T-123 | 导购回答反馈与运营抽检 | 4 | 后端 | REQ-023（AC1、2） | gd_feedback；API-150～154 | T-052 | 1.5 | 待开发 | | |
| T-124 | 导购反馈交互与抽检页 | 4 | 前端 | REQ-023（AC1、2） | PG-040、PG-250 | T-123、T-057、T-028 | 1.5 | 待开发 | | |
| T-125 | 文化知识浏览与相关在售商品 | 4 | 后端 | REQ-015（AC1～6） | API-046、API-047（相关商品） | T-020 | 1 | 待开发 | | |
| T-126 | 文化知识浏览页 | 4 | 前端 | REQ-015（AC1～6） | PG-044、PG-045、PG-001 入口 | T-125、T-024 | 1.5 | 待开发 | | |
| T-127 | 支付宝沙箱渠道：支付、异步通知与结果补查 | 4 | 后端 | REQ-046（AC1～4、6）、NFR-010 | API-230～234（沙箱）；沙箱支付结果补查扫描；沙箱通知自签 RSA 签名集成测试（payment.md 7.1） | T-034、T-071、T-132 | 2.5 | 待开发 |  |  |
| T-128 | 支付宝沙箱退款与异常款项退回 | 4 | 后端 | REQ-046（AC5） | pay_refund（沙箱）；API-235～237（沙箱） | T-127、T-077、T-132 | 1.5 | 待开发 | | |
| T-129 | 沙箱收银台与「确认中」结果页 | 4 | 前端 | REQ-046（AC1～3） | PG-012、PG-013、PG-014 | T-127、T-073 | 1 | 待开发 | | |
| T-130 | 客户端安装包发布与沙箱密钥挂载 | 4 | 运维 | REQ-044（下载）、REQ-046（规则 7） | Nginx /downloads/、密钥挂载、固定子域名评估（Q-12） | T-118、T-127、T-003 | 1 | 待开发 | | |
| T-131 | 测试辅助扩展（测试工具缺口，PRE-10） | 1A-1 | 后端 | 横切（NFR-013、NFR-018；REQ-001 异常与边界、REQ-002-AC3、定时 / 绝对时刻 / 保留期类 AC、REQ-014-AC7 的可测性） | API-404 可推进时钟、API-397 `clock_at`（下限 `CLOCK_AT_MIN`）、第 3a 步回填 `sys_file` 摘要与夹具机制、API-405 模拟短信开关、API-406 通用限流临时调整、请求头 `X-Test-Client-IP`（system.md V1.3 第 7 节）；带有效令牌的 `/api/v1/test-support/**` 请求豁免通用 IP 限流（`GeneralIpRateLimitFilter` 复用 `ClientIpResolver` 令牌判定，api.md V1.8 1.14，设计澄清 CR-T-006） | T-008、T-009、T-012、T-006、T-011、T-010 | 2.15 | 待开发 |  |  |
| T-132 | common 基础件后续修复：幂等有效期拆分与 Redis 订阅恢复日志（CR-T-006 遗留） | 1A-1 | 后端 | 横切（NFR-013；api.md 1.8 幂等，供 API-148 / 231 / 237 / 271 / 303） | common/redis（`IdempotencyStore`、`IdempotentExecutor`、`RedisPushBroadcaster`）、common/id（`BizNoGenerator`）；api.md V1.8 1.8、architecture.md V1.7 3.9.4 / 6.3 / 13.14、coding-standards.md V1.7 6-1 / 7.2；CR-T-006 建议 6、问题 15、建议 16～18 | T-006 | 0.3 | 已完成 | feature/T-132-common-followups | [CR-T-132](../05-dev/reviews/CR-T-132.md) |
| T-133 | common 基础件后续修复 2：Lettuce 重连退避、幂等占位归属、集成测试基类守卫（CR-T-007 / CR-T-008 / CR-T-132 遗留） | 1A-1 | 后端 | 横切（NFR-013；api.md 1.8 幂等，供 API-148 / 231 / 237 / 271 / 303） | common/redis（Lettuce `ClientResourcesBuilderCustomizer` / `reconnectDelay`；`IdempotencyStore` 占位 token、Lua 比较后替换 / 删除、`IdempotentExecutor`）；architecture 测试（完整上下文集成测试基类 ArchUnit 守卫）；architecture.md V1.9 3.9.4 / 6.3、V1.10 3.9.1 / 6.6 / 13.17；api.md V1.9 1.8；coding-standards.md V1.9 7.2-8、V1.10 6-1 / 8.1；CR-T-007 第 2 轮上报 ①、CR-T-008 第 2 轮问题 10 / 建议 9、CR-T-132 建议 1～3 | T-006 | 0.75 | 已完成 | feature/T-133-common-followups-2 | [CR-T-133](../05-dev/reviews/CR-T-133.md) |

---

## 3. 依赖关系与关键路径

### 3.1 Sprint 1A / 1B 依赖图
红色节点为关键路径（见 3.3）。

```mermaid
flowchart LR
    classDef crit fill:#ffd6d6,stroke:#c00,stroke-width:2px;
    subgraph S1A1["Sprint 1A-1 地基与内容后台"]
        T001[T-001 后端工程初始化]
        T002[T-002 前端工程初始化]
        T003[T-003 容器化/Nginx/cpolar]
        T004[T-004 共享DTO/字典/错误码]
        T005[T-005 前端 shared]
        T006[T-006 common 基础件]
        T007[T-007 事务外发表/MQ]
        T008[T-008 扫描器框架]
        T009[T-009 参数/日志/字典/测试辅助]
        T010[T-010 文件上传下载]
        T011[T-011 买家验证码登录]
        T012[T-012 商家/运营登录]
        T013[T-013 收货地址]
        T014[T-014 孤品发布]
        T015[T-015 商品实时状态/锁定]
        T016[T-016 档案录入]
        T017[T-017 档案审核]
        T018[T-018 知识条目维护]
        T019[T-019 首页/类目接口]
        T020[T-020 详情/文化故事接口]
        T021[T-021 买家端框架/登录]
        T022[T-022 地址页]
        T023[T-023 首页/类目页]
        T024[T-024 详情页/条目页]
        T025[T-025 商家后台框架]
        T026[T-026 商品管理页]
        T027[T-027 档案页]
        T028[T-028 运营后台框架]
        T029[T-029 档案审核页]
        T030[T-030 知识条目页]
        T131[T-131 测试辅助扩展]
        T132[T-132 common 后续修复]
        T133[T-133 common 后续修复 2]
    end
    subgraph S1A2["Sprint 1A-2 交易链路"]
        T031[T-031 确认/提交订单]
        T032[T-032 买家订单查询]
        T033[T-033 收银台/模拟支付]
        T034[T-034 支付异常/异常退回]
        T035[T-035 取消/超时取消]
        T036[T-036 退款异常接口]
        T037[T-037 商家订单/发货]
        T038[T-038 确认收货]
        T039[T-039 结算记录/台账]
        T040[T-040 首页待办接口]
        T041[T-041 确认订单/收银台页]
        T042[T-042 订单列表/详情页]
        T043[T-043 商家订单/发货页]
        T044[T-044 结算台账/退款异常页]
        T045[T-045 首页待办接入]
    end
    subgraph S1B["Sprint 1B AI 导购 + 物流"]
        T046[T-046 导购技术验证 A-34]
        T047[T-047 模型/向量适配器]
        T048[T-048 切片与向量]
        T049[T-049 可见性/检索/来源]
        T050[T-050 导购会话/上下文]
        T051[T-051 游客会话归入 GQ-01]
        T052[T-052 编排管线/SSE]
        T053[T-053 商品咨询]
        T054[T-054 文化讲解]
        T055[T-055 能力边界]
        T056[T-056 模拟物流轨迹]
        T057[T-057 导购面板]
        T058[T-058 导购入口/快捷问题]
        T059[T-059 物流轨迹展示]
        T060[T-060 备份恢复/检查清单]
    end
    T001 --> T004 & T007 & T008 & T046
    T001 --> T003
    T002 --> T003 & T005
    T004 --> T006
    T006 --> T009 & T011
    T007 --> T009 & T034 & T048
    T009 --> T010 & T011 & T047
    T011 --> T012 & T013 & T021 & T050
    T010 --> T014 & T018
    T012 --> T014 & T018 & T025 & T028
    T014 --> T015 & T016 & T026
    T016 --> T017 & T027
    T015 --> T019 & T020 & T031
    T017 --> T020 & T029 & T040 & T048
    T018 --> T020 & T030 & T048
    T005 --> T021 & T025 & T028
    T025 --> T028
    T013 --> T022 & T031
    T021 --> T022 & T023 & T057
    T019 --> T023
    T023 --> T024
    T020 --> T024 & T050
    T025 --> T026 & T043 & T045
    T026 --> T027
    T028 --> T029 & T030 & T044 & T045
    T008 --> T031 & T035 & T038 & T048
    T031 --> T032 & T033
    T033 --> T034 & T041
    T034 --> T035 & T036 & T037
    T032 --> T037 & T042
    T037 --> T038 & T040 & T043 & T056
    T038 --> T039 & T042
    T036 --> T040 & T044
    T039 --> T044
    T040 --> T045
    T022 --> T041
    T024 --> T041 & T058
    T041 --> T042
    T035 --> T042
    T046 --> T047
    T047 --> T048
    T048 --> T049
    T049 --> T052
    T050 --> T051 & T052
    T052 --> T053 & T054 & T055 & T057
    T057 --> T058
    T051 --> T058
    T042 --> T059
    T043 --> T059
    T056 --> T059
    T003 --> T060
    T008 --> T131
    T006 --> T131
    T011 --> T131
    T009 --> T131
    T012 --> T131
    T010 --> T131
    T006 --> T132
    T006 --> T133
    T133 --> T034 & T035
    T132 --> T033 & T036
    class T001,T004,T006,T009,T011,T012,T014,T015,T031,T033,T034,T037,T038,T039,T044 crit;
```

### 3.2 Sprint 2～4 依赖图（含来自 1A / 1B 的前置任务）
```mermaid
flowchart LR
    classDef prior fill:#eeeeee,stroke:#999;
    classDef crit fill:#ffd6d6,stroke:#c00,stroke-width:2px;
    P007[T-007]:::prior
    P008[T-008]:::prior
    P009[T-009]:::prior
    P010[T-010]:::prior
    P011[T-011]:::prior
    P012[T-012]:::prior
    P014[T-014]:::prior
    P015[T-015]:::prior
    P017[T-017]:::prior
    P020[T-020]:::prior
    P021[T-021]:::prior
    P023[T-023]:::prior
    P024[T-024]:::prior
    P025[T-025]:::prior
    P026[T-026]:::prior
    P028[T-028]:::prior
    P029[T-029]:::prior
    P031[T-031]:::prior
    P032[T-032]:::prior
    P034[T-034]:::prior
    P035[T-035]:::prior
    P038[T-038]:::prior
    P039[T-039]:::prior
    P041[T-041]:::prior
    P042[T-042]:::prior
    P043[T-043]:::prior
    P044[T-044]:::prior
    P052[T-052]:::prior
    P053[T-053]:::prior
    P054[T-054]:::prior
    P056[T-056]:::prior
    P057[T-057]:::prior
    P002[T-002]:::prior
    P003[T-003]:::prior
    P132[T-132]:::prior
    subgraph S2["Sprint 2"]
        T061[T-061 密码登录] --> T062[T-062 账号安全页]
        T063[T-063 标准品发布] --> T064[T-064 标准品库存/SKU状态]
        T063 --> T065[T-065 标准品编辑页]
        T064 --> T066[T-066 规格选择]
        T064 --> T067[T-067 搜索] --> T068[T-068 搜索页]
        T064 --> T069[T-069 购物车] --> T070[T-070 拆单] --> T071[T-071 合并支付]
        T069 --> T072[T-072 购物车页]
        T070 --> T073[T-073 拆单/合并支付页]
        T071 --> T073
        T072 --> T073
        T074[T-074 售后申请/原因矩阵] --> T075[T-075 撤销/退货/查询] --> T076[T-076 商家处理/超时] --> T077[T-077 退款联动]
        T074 --> T078[T-078 售后页]
        T075 --> T078
        T076 --> T079[T-079 商家售后页]
        T077 --> T080[T-080 结算流转] --> T081[T-081 商家台账]
        T080 --> T082[T-082 台账/批次页]
        T081 --> T082
        T083[T-083 差异高亮后端] --> T084[T-084 差异高亮前端]
        T085[T-085 历史对话] --> T086[T-086 历史对话页]
        T087[T-087 商品对比] --> T090[T-090 导购卡片]
        T088[T-088 推荐与送礼] --> T090
        T089[T-089 订单售后查询] --> T090
        T075 --> T089
        T064 --> T074
        T064 --> T088
        T091[T-091 站内消息] --> T092[T-092 WebSocket] --> T093[T-093 消息中心]
        T091 --> T093
        T094[T-094 数据保留清理]
    end
    subgraph S3["Sprint 3"]
        T095[T-095 注册与入驻申请] --> T096[T-096 入驻审核] --> T097[T-097 店铺信息] --> T098[T-098 店铺主页接口]
        T095 --> T099[T-099 入驻申请页]
        T096 --> T100[T-100 入驻审核页]
        T097 --> T101[T-101 店铺信息页]
        T098 --> T102[T-102 店铺主页]
        T103[T-103 客服会话] --> T104[T-104 在线/留言/忙碌] --> T105[T-105 转人工]
        T103 --> T106[T-106 买家客服页]
        T104 --> T107[T-107 客服工作台]
        T105 --> T108[T-108 转人工交互]
        T106 --> T108
        T109[T-109 参数配置] --> T110[T-110 参数页]
    end
    subgraph S4["Sprint 4"]
        T111[T-111 商品监管] --> T112[T-112 店铺监管] --> T114[T-114 监管消息 CHG-003]
        T112 --> T115[T-115 监管页]
        T113[T-113 订单售后监管] --> T116[T-116 订单监管页]
        T114 --> T117[T-117 商家定位/冻结提示]
        T118[T-118 客户端壳] --> T120[T-120 设置/下载/版本]
        T119[T-119 版本接口/30天登录] --> T120
        T121[T-121 桌面通知事件] --> T122[T-122 桌面通知展示]
        T118 --> T122
        T123[T-123 反馈与抽检] --> T124[T-124 反馈/抽检页]
        T125[T-125 文化知识浏览] --> T126[T-126 文化知识浏览页]
        T127[T-127 沙箱支付] --> T128[T-128 沙箱退款]
        T127 --> T129[T-129 沙箱收银页]
        T118 --> T130[T-130 安装包/密钥挂载]
        T127 --> T130
    end
    P011 --> T061 & T119
    P021 --> T062 & T093
    P014 --> T063
    P015 --> T064
    P026 --> T065
    P024 --> T066 & T072 & T102 & T126
    P023 --> T068
    P031 --> T070
    P034 --> T071 & T077 & T127
    P041 --> T073
    P038 --> T074
    P042 --> T078
    P008 --> T076 & T094
    P043 --> T079
    P039 --> T080
    P044 --> T082
    P017 --> T083
    P029 --> T084
    P054 --> T085 & T088
    P057 --> T086 & T090 & T124
    P053 --> T087
    P056 --> T089 & T113
    P007 --> T091
    P012 --> T091 & T095
    P025 --> T093 & T099 & T101
    P052 --> T094 & T105 & T123
    P010 --> T095
    P028 --> T100 & T110 & T115 & T116 & T124
    T092 --> T103
    P032 --> T103
    T093 --> T106 & T107 & T117
    P009 --> T109
    T098 --> T111
    P035 --> T111
    T077 --> T113 & T128
    T091 --> T114
    P002 --> T118
    T092 --> T121
    P020 --> T125
    T071 --> T127
    T073 --> T129
    P003 --> T130
    P132 --> T071 & T074 & T077 & T080 & T105 & T127 & T128
```

### 3.3 关键路径
关键路径按「依赖 + 估算」求最长链（已用脚本校验：依赖无环、两张依赖图与总表「依赖」列逐条一致；除后补的 T-132 被 T-033 等 9 个任务依赖、T-133 被 T-034 / T-035 依赖外，每个依赖的编号都小于本任务）。下面的「累计」是假设人手充足、全部并行时，从 T-001 开工算起的最短完成时间（人天）。

| 范围 | 关键路径 | 累计 |
|---|---|---|
| **Sprint 1A**（终点 T-044，G-1 第 16 步的结算台账） | **T-001 → T-004 → T-006 → T-009 → T-011 → T-012 → T-014 → T-015 → T-031 → T-033 → T-034 → T-037 → T-038 → T-039 → T-044** | 28.95（V1.0 为 25.5；V1.1 为 26；V1.2 为 27：T-004 +0.5、T-006 +0.2、T-011 +0.2、T-012 +0.1；V1.3 为 27.75：T-004 +0.5、T-014 +0.25；V1.9 T-009 +1、T-012 +0.1；V1.12 T-012 +0.1） |
| 1A 次关键（终点 T-042，买家确认收货） | T-001 → … → T-034 → T-037 → T-038 → T-042 | 28.05（V1.0 为 24.5；V1.1 为 25.1；V1.2 为 26.1；V1.3 为 26.85；V1.9 +1.1；V1.12 +0.1） |
| **Sprint 1B**（终点 T-059，G-1 第 13 步物流轨迹） | 1A 交易链至 T-038 → T-042 → **T-059** | 29.05（V1.1 起成为 1B 最长链：T-038、T-042 估算增加所致；V1.0 为 T-058 25.5；V1.1 为 26.1；V1.2 为 27.1；V1.3 为 27.85；V1.9 +1.1；V1.12 +0.1） |
| Sprint 1B 导购链（终点 T-058，G-1 第 1～2 步） | T-001 → … → T-014 → T-016 → T-017 → **T-048 → T-049 → T-052 → T-057 → T-058** | 28.65（V1.1 为 25.5；V1.2 为 26.5；V1.3 为 27.25；V1.9 +1.3：瓶颈前段 +1.1、T-048 / T-049 各 +0.1；V1.12 +0.1；1B 迭代内：T-048 起 9.7） |
| Sprint 2（终点 T-082） | 1A 关键路径至 T-038 → T-074 → T-075 → T-076 → T-077 → T-080 → T-081 → T-082 | 38.45（V1.0 为 35；V1.1 为 35.5；V1.2 为 36.5；V1.3 为 37.25；V1.9 +1.1；V1.12 +0.1） |
| Sprint 3（终点 T-108） | 1B 关键路径至 T-052 → T-105 → T-108（另一条：T-092 → T-103 → T-104 → T-105） | 27.65（V1.1 为 24.5；V1.2 为 25.5；V1.3 为 26.25；V1.9 +1.3；V1.12 +0.1） |
| Sprint 4（终点 T-116） | S2 售后链至 T-077 → T-113 → T-116 | 35.95（V1.0 为 32.5；V1.1 为 33；V1.2 为 34；V1.3 为 34.75；V1.9 +1.1；V1.12 +0.1） |

**关键路径上的管理要点**：
1. **T-001 → T-004 → T-006 → T-009 → T-011 → T-012** 是全项目的「瓶颈前段」（13.2 人天，V1.1 为 10、V1.2 为 11.5、V1.3 为 12；V1.9 T-009 +1、T-012 +0.1；V1.12 T-012 +0.1；串行，单人完成；T-004、T-006 已完成，T-009 返工中）：账号、内容、交易都在它之后才能开工。这一段只安排最熟悉框架的后端开发，评审优先排期；T-007、T-008 与之并行（另一位后端）。
2. **T-012 之后分叉为两条后端线**：内容线（T-016 → T-017 → T-018 → T-020 → 导购 T-048…）与交易线（T-014 → T-015 → T-031 → T-033 → T-034 → T-035 / T-037 → T-038 → T-039）。T-014、T-015 是两条线的共同前置，务必优先。
3. **T-033 → T-034** 是资金链路核心（支付结果统一处理、加锁顺序、异常款项退回），评审要求最严，预留返工时间。
4. **1B 的 T-046（技术验证）与 T-047（适配器）建议在 1A 期间完成**，这样 1B 迭代内的关键路径只剩 T-048 → T-049 → T-052 → T-057 → T-058（9.5 人天）。
5. 前端任务均不在关键路径上（后端接口是前端的前置），前端可先按 api.md 分册 mock 开发，接口就绪后对接。
6. **前端单线负荷**（V1.4）：1A 前端合计 27.85 人天，已略超 1A 关键路径（27.75）。按依赖计算的关键路径不变，但前端只有一条开发线，1A 的实际完成时间可能由前端决定。前端应在后端瓶颈前段（T-001 → T-012，13.2 人天）期间完成 T-005 之后可先做的工作（T-025 中的 admin-ui 脚手架、布局与字数输入组件可以在 T-012 合入前按 mock 开发），并按「后端接口就绪顺序」排前端任务，见 R-18。 **V1.9**：1A 关键路径延至 28.85（V1.12 为 28.95），前端 27.85 不再超出，但余量只有约 1 人天，R-18 仍保留。
7. **T-132（V1.5）不在关键路径上，但是 T-033 的硬前置**：T-006 已合入，T-132（0.3 人天）应由不在瓶颈前段的后端开发与 T-007 / T-008 一起尽早完成，最晚在 T-033 开工前合入（R-19）；T-036、T-071、T-074、T-077、T-080、T-105、T-127、T-128 同样依赖它。**V1.8**：T-132 已完成；**T-133**（0.65 人天，幂等占位归属与集成测试基类守卫）是 T-034、T-035 的硬前置、T-033 的软前置（T-033 是第一个使用 `IdempotentExecutor` 的任务，开工前须合入，避免按旧占位语义实现），同样不在关键路径上，按依赖余量约 9.9 人天（R-19；V1.9 起 T-033 最早开工后移到第 18.35 人天，余量约 11 人天）。

---

## 4. 任务详情（Sprint 1A，完整）
> 每个任务的 DoD 都包含 0.2 节「通用完成定义」，下文只写补充项。「范围外」列出同一接口 / 页面中属于后续迭代的部分，本任务不做，但需在代码中预留扩展点（不写死）。

### 4.1 Sprint 1A-1 地基与内容后台

### T-001 后端工程初始化
- **目标**：搭建可运行、可测试、可迁移的后端骨架，architecture.md 8.1 中后端相关命令全部可执行；schema.sql 与种子在 MySQL 8.4 上实测通过（design-review-v0.4 遗留事项 2）。
- **关联**：需求 —（框架件：NFR-006 / 015 / 018）/ 接口 — / 表 全部 51 张（Flyway 基线）/ 页面 —
- **前置事项**：PRE-01（NFR-019 备案截图）、PRE-02（Docker Desktop）；PRE-08（D-Q1～D-Q3）在合入前确认。
- **实现要点**：
  - **脚手架**：Maven 单模块 + `mvnw` / `mvnw.cmd`；Java 21、Spring Boot 4.1；依赖坐标按 coding-standards 第 10 节（Boot 4 模块化 starter：`spring-boot-starter-webmvc`、`-flyway` + `flyway-mysql`、`-data-redis`、`-amqp`、`-actuator`、`-validation`、`-jdbc`；`mybatis-plus-spring-boot4-starter`、springdoc 等），只引入 T-001 用得到的，其余由使用它的任务引入。包结构按 architecture 第 4 节建全部业务模块的空包（`package-info.java` 注明模块职责）。
  - **配置**：`application.yml` / `-dev` / `-test` / `-demo`；`spring.config.import: optional:file:./config/application-local.yml`；提交 `config/application-local.example.yml`（只有键名与占位值）；`.gitignore` 排除 `config/application-local.yml`、`.env*`（`.env.example` 除外）；`.editorconfig`、`.gitattributes`（`* text=auto eol=lf`）。
  - **开发依赖服务**：`deploy/docker-compose.dev.yml`（MySQL 8.4 `127.0.0.1:3307`，库 `inkstone_dev` / `inkstone_test`；Redis 8 `127.0.0.1:6380`，**锁定具体镜像标签**并与 Testcontainers 使用同一标签；RabbitMQ 4 `5673` / 管理 `15673`，虚拟主机 `/inkstone-dev`）及其最小配置（`deploy/mysql/my.cnf`：utf8mb4、`+08:00`）。演示 / 测试环境的 `docker-compose.yml` 不在本任务（T-003）。
  - **Flyway 基线与种子**：把 `docs/03-design/schema.sql` 原样复制为 `db/migration/V{yyyyMMddHHmm}__baseline.sql`（只去掉文件头 `SET` 语句，database.md 第 9 节）；按 `seed.sql` 的 `-- FILE:` 标记拆分为 `db/seed/base/R__base_0x_*.sql`、`db/seed/demo/R__demo_0x_*.sql`；`spring.flyway.locations` 默认 `classpath:db/migration,classpath:db/seed/base`，dev / test / demo 追加 `classpath:db/seed/demo`；`flyway-maven-plugin` 的 `dev` profile 读 `INKSTONE_DB_URL` 等环境变量（缺省 3307 / inkstone_dev）。完整行政区划数据不在本任务（T-013）。
  - **统一响应与异常**：`ApiResponse`（`code`、`message`、`data`、`errors`、`request_id`、`server_time`，api.md 1.4）；`BizException(ErrorCode, 参数)`；全局异常处理（Bean Validation → 40001 + 字段级 `errors`；未预期异常 → 50000，不暴露堆栈）；`ErrorCode` 枚举只建通用码（api.md 2.2），模块错误码在 T-004 补齐。
  - **横切框架件**：请求 ID 过滤器 + MDC；Logback（控制台 + 按天滚动文件保留 30 天，每行带 `request_id`、端、账号 ID）；Jackson 全局 snake_case、`null` 不省略、时间 `+08:00` 格式（api.md 1.6）；**注入的 `Clock` 固定 `Asia/Shanghai` 并截断到秒**（TL-A05，coding-standards 5-11 / 6-9）；Actuator health（数据库必需，Redis / RabbitMQ 信息项）；springdoc 只在 dev 开启。
  - **测试框架**：JUnit 5 + Mockito + AssertJ；Testcontainers 2.x 集成测试基类（MySQL 8.4、Redis 8、RabbitMQ 4；支持 `-Dinkstone.it.db=local` 切换本机库，architecture 8.2）；`support/MutableClock`；**种子集成测试**（TL-A09）：空库执行全部迁移 + base + demo 种子不报错，断言每张种子表行数与关键行（G1 在售、¥6,800.00、生效档案 V1）；一个示例单元测试。
  - **ArchUnit**：分层规则（controller / consumer / scheduler 只调本模块 service；domain 不依赖 Spring / mapper / integration；业务代码不直接用 `RedisTemplate` / `RabbitTemplate`）、模块依赖方向（architecture 3.2 的模块链，禁止反向与环）、金额字段必须 `BigDecimal`、禁止 `java.util.Date`。
  - **质量工具**：Spotless + palantir-java-format；`-Xlint:all`；JaCoCo（阈值按 coding-standards 8.2 配置，模块阈值随模块落地生效）；maven-failsafe（`*IT` 在 `verify` 执行）。
  - **README**：前置要求、安装依赖、启动依赖服务、本地私有配置、迁移与种子、启动后端、运行测试、代码检查、构建（后端部分，与 architecture 8.1 一致）。
- **涉及模块 / 文件**：`backend/` 全部骨架、`backend/src/main/resources/db/`、`backend/src/test/java/com/inkstone/{architecture,support}/`、`deploy/docker-compose.dev.yml`、`deploy/mysql/my.cnf`、根目录 `README.md`、`.gitignore`、`.editorconfig`、`.gitattributes`。
- **完成定义（DoD）补充**：
  - [ ] architecture 8.1 中后端各行命令逐条执行成功（安装依赖、启动依赖服务、`-Pdev flyway:migrate`、`spring-boot:run -Dspring-boot.run.profiles=dev` 后 `/actuator/health` 为 UP、`test`、`verify`、`spotless:check`、`-DskipTests package`），开发说明附执行记录；**`tests/` 相关命令（测试工程师维护，PRE-05）与 `dev:desktop` / `dist:desktop`（T-118）不在本任务验收范围**（用户 2026-12-03 确认）
  - [ ] schema.sql 与 seed.sql 在 MySQL 8.4 上执行无报错（含 CHECK 约束生效）；若发现 DDL 问题，**不在本任务改表**，登记设计澄清由架构师修订 schema.sql 后同步基线
  - [ ] ArchUnit 规则在一个故意违规的示例上能失败（开发说明附截图或记录），提交时全部通过
  - [ ] `Clock` 截断到秒有单元测试（含 .999 毫秒不进位）

### T-002 前端工程初始化（三个应用 + shared 包）
- **目标**：建立 npm workspaces 前端工程：buyer、merchant、ops 三个应用与 shared 包可开发、测试、检查、构建。
- **关联**：需求 — / 接口 — / 页面 —（只建空壳与路由占位）
- **实现要点**：
  - `frontend/package.json`（workspaces）、`package-lock.json`、`tsconfig.base.json`、`eslint.config.js`（ESLint 9 flat + eslint-plugin-vue + typescript-eslint，规则含禁用 `v-html`，coding-standards 第 11 节、RISK-04）、`.prettierrc`；脚本 `dev:buyer`（5173）、`dev:merchant`（5174）、`dev:ops`（5175）、`test`、`lint`、`format`、`format:check`、`typecheck`、`build`。
  - 三个应用：Vue 3 + TS + Vite + vue-router + pinia；merchant / ops 按需引入 Element Plus，buyer 不引入（自建响应式组件）；merchant 部署基路径 `/merchant/`、ops `/ops/`；Vite 代理 `/api`、`/ws`、`/files` → 8080（设计澄清 V1.4 起不再代理 `/ws`，WebSocket 在 `/api/v1/{端}/ws` 经 `/api` 代理，由 T-005 删除）；路由级代码分割。
  - `packages/shared/src/{api,types,errors,enums,format,realtime}` 空目录 + 导出入口（内容在 T-005）。
  - Vitest + @vue/test-utils，每个应用一个示例组件测试；shared 覆盖率阈值 80% 配置（coding-standards 8.2）。
  - `apps/desktop` **不在本任务**（Sprint 4 T-118），`dev:desktop` / `dist:desktop` 脚本此时不建。
  - README 补前端命令段落。
- **涉及模块 / 文件**：`frontend/` 全部骨架、README 前端段落。
- **完成定义（DoD）补充**：
  - [ ] architecture 8.1 中前端各行命令（`npm ci`、`dev:buyer` / `dev:merchant` / `dev:ops`、`test`、`lint`、`format:check`、`typecheck`、`build`）逐条执行成功，开发说明附记录；`dev:desktop` / `dist:desktop`（T-118）与 `tests/` 相关命令（PRE-05）不在本任务验收范围（用户 2026-12-03 确认）
  - [ ] 三个应用经 Vite 代理访问任一 `/api/v1/` 接口得到统一响应（设计澄清 2026-12-05 更正措辞：architecture.md V1.4 8.1 规定 Vite 不代理 `/actuator`，原写「经代理访问 `/actuator/health`」与设计冲突；CR-T-002 已按本口径验收）

### T-003 演示 / 测试环境容器化、Nginx 与 cpolar 穿透
- **目标**：按 architecture 第 7 节提供 test / demo 两套 Compose 环境与 Nginx，经 cpolar 穿透地址可访问，满足同源三端缓解措施与真实 IP 取值（从 T-001 拆出，技术评审意见）。
- **关联**：需求 NFR-006（HTTPS 经隧道）、NFR-011；GQ-04、TL-A11、TL-A12、D-Q3 / 接口 —（代理 `/api/v1/`、SSE、WebSocket）/ 表 — / 页面 —
- **前置事项**：PRE-04（cpolar 账号）。
- **实现要点**：
  - `deploy/docker-compose.yml`：nginx:1.28（本机 8088→80）、app（eclipse-temurin:21-jre，健康检查 `/actuator/health`）、mysql:8.4、redis:8（与 T-001 同一锁定标签，密码、无持久化、`maxmemory 256mb`、`allkeys-lru`）、rabbitmq:4-management（管理界面仅 `127.0.0.1:15672`，按环境建虚拟主机）；内存上限按 7.2 表；`restart: unless-stopped`；项目名 `inkstone-test` / `inkstone-demo` 区分数据卷、虚拟主机、Redis 键前缀。
  - 后端与前端镜像构建（Dockerfile：后端 JAR、前端三端静态包进 nginx 镜像），标签 = 版本号。
  - `deploy/nginx/`：静态 `/`、`/merchant/`、`/ops/`、`/downloads/`、`/files/pub/`；反向代理 `/api/v1/`（`/api/v1/buyer/guide/` 关闭代理缓冲、读超时 60 秒；`/api/v1/buyer/ws`、`/api/v1/merchant/ws` 升级连接）；其余路径（`/actuator`、`/swagger-ui`、`/v3/api-docs`、私有文件目录）404；上传上限 110MB；**CSP 与安全头**按 architecture 6.1 原文；`X-Forwarded-Proto: https`；**真实 IP**：`set_real_ip_from`（cpolar 本地客户端与 Docker 网关）+ `real_ip_header X-Forwarded-For` + `real_ip_recursive on`，只向应用传 `X-Real-IP`。
  - `deploy/.env.example`（全部环境变量键名与占位值，含 `INKSTONE_PUBLIC_BASE_URL`、各服务密码、`INKSTONE_BOOTSTRAP_*_PASSWORD`、`INKSTONE_LLM_API_KEY`）；`deploy/redis/`、`deploy/rabbitmq/` 配置；`deploy/cpolar/` 隧道配置说明（指向 `localhost:8088`、地址变化时的处理步骤，architecture 7.4）。
  - **演示图片**（D-Q3）：准备占位示例图（虚构 / 自有版权，C-05）放入 `deploy/demo-assets/`，部署时复制到 files 卷 `public/demo/`，并按实际内容回填种子中的 sha256（脚本）。
  - **GQ-04 验证**（2026-12-05 已验证：取得真实 IP，CR-T-003 补录）：两台不同网络的设备经穿透地址访问，确认应用日志中的 `X-Real-IP` 为各自公网 IP；取不到时在 test / demo 配置中把每 IP 导购上限设为与全站一致，并在部署文档注明（REQ-016-AC9 改在本机 / 局域网验收）。
  - **NFR-002 数据来源（PRE-10）**：Nginx 访问日志以 JSON 行格式输出到容器标准输出，含方法、路径、状态码、`upstream_response_time` 等字段（architecture 6.3、system.md 第 7 节第 6 项），测试用 `docker compose -p inkstone-test logs nginx` 提取后按接口计算 P95。
  - `docs/07-release/deployment.md` 初稿（启动、切换 test / demo、穿透地址变化处理）。
- **涉及模块 / 文件**：`deploy/` 下除 `docker-compose.dev.yml`、`scripts/` 之外的全部；Dockerfile；`docs/07-release/deployment.md`。
- **完成定义（DoD）补充**：
  - [ ] architecture 8.1「启动演示 / 测试环境」命令执行成功，`docker compose -p inkstone-demo ps` 全部 healthy；`http://localhost:8088` 与穿透地址均可打开三端首页与 `/api/v1/` 接口
  - [ ] 安全头与 CSP 在浏览器开发者工具中可见；`/actuator`、`/swagger-ui` 经 Nginx 返回 404
  - [ ] GQ-04 验证结果写入开发说明（取到 / 取不到真实 IP 及采取的配置），含 cpolar 是否传递 `X-Forwarded-For` 的实测记录（PRE-10）
  - [ ] Nginx JSON 访问日志可按接口提取 `upstream_response_time`（开发说明附示例日志行）
  - [ ] test 与 demo 按项目名切换互不影响数据卷

### T-004 后端共享 DTO、枚举字典与错误码目录
- **目标**：尽早落定跨模块共享的响应结构、枚举与错误码，后续业务任务直接引用，避免各自定义（技术评审意见）。
- **关联**：需求 横切（NFR-007、NFR-015）/ 接口 api.md 1.4～1.7、第 2 节、各分册「共享结构」/ 表 database.md 第 5 节 / 页面 —
- **实现要点**：
  - **共享结构**（Java record / DTO，放在**所属模块**的 `dto` 包，保证依赖方向；字段名、类型与分册完全一致）：`ShopBrief`（api.md 1.4）；`FileRef`、`OperationRecord`（system.md 4.1、4.3）；`Address`、`Region`（account.md 4.1、4.2）；`ProductLiveState`、SKU 实时状态、可购买判定、`ProductCard`、来源跳转目标（catalog.md 3.x）；`ArchiveContent`、`ArchiveVersionBrief`、`EntryContent`（culture.md 4）；`OrderItemSnapshot`、`OrderSummary`、`ReceiverInfo`、`OrderDetail`、`BuyerOrderActions`（trade.md 4）；`PaymentBrief`、`ReturnBackBrief`、`RefundRecord`（payment.md 4）；`ShipmentInfo`、`LogisticsTrace`、`MerchantOrderListItem`（fulfillment.md 4）；`SettlementBrief`、`SettlementRecordItem`、`SettlementSummary`（settlement.md 4）；`AftersaleSummary`、`AftersaleEntry`（aftersale.md 4，先定义结构，S2 填充）。
  - `OrderDetail` 中由上层模块提供的字段（`payment`、`shipment`、`settlement`、`aftersales`、`return_backs`）经 `trade.OrderViewContributor` 端口填充（architecture 3.2），DTO 本身不反向依赖上层模块。
  - 分页结构（api.md 1.5，含 `summary`、游标分页）；金额序列化为 2 位小数字符串、时间 `+08:00`（api.md 1.6 / 1.7）的 Jackson 模块。
  - **枚举字典**：database.md 第 5 节全部枚举建为 Java 枚举（编码 + 中文名），按所属模块放置；提供公共字典的数据源（API-395 在 T-009 暴露）。
  - **错误码目录**：`ErrorCode` 补齐 api.md 2.2 / 2.4 与 15 个分册登记的全部错误码（码、HTTP 状态、文案模板、**`data` 键集合**），预留码（18001、21001、21002、40902 等）不改号；单元测试断言无重号、码段与模块归属一致（api.md 2.3）。
  - **`BizException` 结构化 `data`**（coding-standards.md V1.2 4.1.1，替代 T-001 的 `BizException(ErrorCode, Object... args)` 按位置传参）：`of(ErrorCode)` / `new BizException(ErrorCode)` + `with(key, value)` 按键传值（键为 snake_case 字面量，与 api.md 2.5 逐字一致，`LinkedHashMap` 保序、允许 null 值）；`invalidField(field, code, message)` / `invalidFields(List)` 产生 40001；`getData()` 只读、`getFieldErrors()` 非 40001 为空。`ErrorCode` 构造参数增加 `String... dataKeys`，`getDataKeys()` 不可变、按声明顺序。已有调用点（T-001 中的通用码用法）一并迁移。
  - **`FieldErrorItem` 迁移**：由 `common/web` 的 `ApiResponse.FieldErrorItem` 移到 `common/error`（`record FieldErrorItem(field, code, message)`），`ApiResponse.errors` 改用该类型，`common/error` 不依赖 `common/web`。
  - **`MessageTemplate` 渲染规则**（4.1.1 规则 3）：用 `data` 中同名键替换 `{占位符}`；`BigDecimal` 按 2 位小数、`OffsetDateTime` 按 `yyyy-MM-dd HH:mm:ss`、其余 `String.valueOf`；未提供的占位符原样保留；`getMessage()` 每次调用时渲染。
  - **`GlobalExceptionHandler`**（4.1.1 规则 4、5）：`code` / HTTP 状态 / `message` 取自 `ErrorCode` 与渲染结果；`data` 为空时输出 `null`，否则原样输出 JSON 对象（值按全局 Jackson 规则序列化，`record` 走 snake_case）；`errors` 只在 40001 输出 `getFieldErrors()`，40001 一律 `data: null`；**键一致性检查**：`data` 中出现未声明的键或缺少占位符键时记 ERROR 日志，但照常返回该业务码（不变成 50000）。
  - **框架层错误归类**（api.md V1.4 2.2「框架层错误的归类」）：`HttpMessageNotReadableException` 中可定位到字段的类型 / 格式错误（Jackson `MismatchedInputException` / `InvalidFormatException` 等）取 **JSON 路径**（snake_case，含数组下标，如 `items[0].sku_id`）转 40001 + `errors[{field, code: "INVALID"}]`，路径为空或 JSON 语法错误 / 空体 / 顶层类型不对时 40002；Bean Validation 约束到字段级错误码的映射：`@NotNull` / `@NotBlank` / `@NotEmpty` 与缺少必填查询参数 / 请求头 → `REQUIRED`，`@Size` / `@Length` / 码点长度注解 → `LENGTH`，枚举白名单转换失败（`XxxEnum.fromCode()`）→ `INVALID_ENUM`，其余 → `INVALID`，自定义约束注解取注解声明的分册专用码（api.md 1.4「字段级错误码」）；`MaxUploadSizeExceededException` → 41301 / 413；405 维持 40401 / 404（T-001 现状）；415 / 406 / 其他 MVC 4xx → 40002 并记 WARN。
  - **`@MoneyInput`**（`common/money`，coding-standards.md V1.2 6-8、api.md 1.7）：请求体反序列化器只接受 JSON 字符串且匹配 `^\d{1,10}(\.\d{1,2})?$`，JSON 数字 / 科学计数法 / 负号 / 空串 → 40001（`code=INVALID`，`field` 为该金额字段）；查询参数上的 `@MoneyInput BigDecimal` 同一规则——**V1.3 更正**：实现为 `common/web` 的 `MoneyInputQueryInterceptor`（按原始字符串校验；格式化器方案会被 Spring 回退 `CustomNumberEditor` 绕过），查询金额只能写成显式 `@RequestParam("名") @MoneyInput BigDecimal`（coding-standards V1.4 6-8）；ArchUnit 规则 6-8 (a)～(d) 已实现（请求 DTO 含嵌套类的金额带 `@MoneyInput`、controller 的 `BigDecimal` 参数带 `@MoneyInput` + `@RequestParam`、带 `@MoneyInput` 字段的类只作 `@RequestBody`）。
  - **V1.3 补充（CR-T-004 与设计澄清，已落地）**：
    - **出参小数位**：全局 `BigDecimal` 默认 2 位小数字符串，例外字段用 `@DecimalScale(n)`（`common/money`，目前只有 `cost_amount` 6 位，api.md V1.6 1.7）；舍入会改变数值时照常输出并记 ERROR（含类名与字段名）。
    - **拦截器顺序**：`common/web/InterceptorOrders`（`AUTH = 100`、`MONEY_INPUT_QUERY = 200`），查询金额拦截器排在鉴权之后，未登录 + 非法金额 → 40101（用假鉴权拦截器测试固定）。
    - **视图三态**（coding-standards V1.4 6-13）：按视图取舍字段的 8 个响应结构（`OrderDetail`、`ArchiveContent`、`ShopBrief`、`PaymentBrief`、`ReturnBackBrief`、`RefundRecord`、`ShipmentInfo`、`ProductLiveState`）标注 `@ViewShaped`，只经静态工厂构造（如 `OrderDetail.of(view, …)` 在工厂内按 `OrderView.isReceiverMasked()` 脱敏收货信息）；3 条 ArchUnit 规则约束。
    - **`ProductCategory` 下移** `com.inkstone.common.dict`（shop 的入驻主营类目需要；architecture.md V1.5 3.2 / 13.12），字典类型 `PRODUCT_CATEGORY` 仍由 product 登记；公共字典按类型名排序输出。
    - **守卫测试解析设计文档**（coding-standards V1.4 8.4）：`ErrorCodeTest` 运行时解析 api.md 2.5，`DictEnumCatalogTest` 扫描范围限定 `database.md`、`api.md`、`api/*.md`，不手抄副本。
    - **`toString()` 脱敏**：`ReceiverInfo`、`Address` 只输出脱敏手机号与省市区（coding-standards V1.4 4.2 / 第 11 节）；`PageQuery.of` 越界给 40001。
- **涉及模块 / 文件**：各模块 `dto/`、`domain/` 枚举；`common/error/{ErrorCode,BizException,FieldErrorItem,MessageTemplate}`、`common/web`（`ApiResponse`、`GlobalExceptionHandler`、分页与序列化）、`common/money`（`@MoneyInput`、`@DecimalScale`）、`common/dict`（`ProductCategory`）。
- **完成定义（DoD）补充**：
  - [ ] 每个共享结构有序列化测试，JSON 字段名与 api.md 分册逐字段一致（测试中以分册字段表为期望）
  - [ ] ArchUnit 通过（无反向依赖）
  - [ ] 错误码表与 api.md 的差异为 0（如发现分册之间冲突，列入开发说明的待确认，由架构师裁定，不自行改号）
  - [ ] **`ErrorCode` 的 `data` 键集合与 api.md 2.5 逐码一致**（单元测试以 2.5 为期望：列出的码键集合相同、未列出的码无键）；每个文案占位符都在 `getDataKeys()` 中（设计澄清 V1.2）
  - [ ] 全局异常处理器测试：带 `data` 的业务码响应（如 18413 `complete_method`、18011 `problem_items` 中 record 的 snake_case）、40001 只带 `errors` 且 `data: null`、未声明键记 ERROR 但仍返回原业务码、请求体字段类型错误 → 40001 + JSON 路径、JSON 语法错误 → 40002、`MaxUploadSizeExceeded` → 41301
  - [ ] `@MoneyInput` 测试：`"6800"` / `"6800.5"` 通过；`6800`（JSON 数字）、`"1e3"`、`"-1"`、`""`、`"1.234"` 返回 40001；查询参数同规则

### T-005 前端 shared：类型、枚举中文名、错误码映射与格式化
- **目标**：三端共用的接口客户端、类型与格式化工具一次做好，页面任务只引用。
- **关联**：需求 横切（NFR-008、NFR-015、NFR-017、NFR-018）/ 接口 API-395、api.md 1.3～1.8、2 / 页面 全部
- **实现要点**：
  - `types/`：与 T-004 同名的 TS 类型（以 api.md 分册为准，两边各自对照文档实现）。
  - `api/`：请求封装（统一响应解包，失败响应抛 `ApiError { code, message, data, errors, request_id }`；`errors[]` 只按 `field` 回显 `message`、**不依赖 `errors[].code`**；`request_id` 视为不透明字符串，不解析格式；按端处理未登录 / 会话过期（`onAuthError` 回调）、后台轮询带 `X-Background-Request: 1`、`server_time` 校准）。**V1.4 按设计澄清（T-005 开发）落地**：`Idempotency-Key` **只在调用方显式传入时发送**，客户端不自动生成（api.md V1.7 1.8；`newIdempotencyKey()` 供 5 个接口的封装函数使用）；拿不到统一结构的响应（断网、`TimeoutError`、非 JSON、缺少数值 `code` / 字符串 `message`，2xx 也一样）按 **50301** 抛 `ApiError` 并标 `is_network_error`（`http_status` 为实际状态，未到达为 0），主动取消（`AbortError`）原样抛出，不校准时钟、不触发登录回调，读写都不自动重试（api.md V1.7 1.4）。
  - `errors/`：错误码 → 文案映射（与后端文案一致，按错误码判定，CHG-002 要点 0-1）；**按 api.md V1.4 2.5 定义 `ErrorDataMap`**（错误码 → 该码 `data` 的 TS 类型，键 snake_case，未列入 2.5 的码不读 `data`）与 **`getErrorMessage(code, data)`**（用本地同名占位符模板与 `data` 渲染，缺模板或缺键时退回服务端 `message`），coding-standards.md V1.2 4.1.1 规则 6；**不做字段级错误码（`REQUIRED` / `LENGTH` 等）→ 文案的映射**，字段提示一律回显服务端 `errors[].message`（api.md 1.4，设计澄清 V1.2）。
  - **删除 `vite.base.ts` 的 `/ws` 代理**并更正相关注释（WebSocket 在 `/api/v1/{端}/ws`，经 `/api` 代理并含升级；Vite 只代理 `/api` 与 `/files`，目标缺省 `http://localhost:8080`、可由 `INKSTONE_DEV_PROXY_TARGET` 覆盖，architecture.md V1.4 8.1，CR-T-002 澄清 3）。
  - `enums/`：枚举中文名（来自 API-395，带本地兜底）。V1.4 落地：24 个字典枚举的编码联合类型由本地字典推导（编码单一来源）；取消原因按端取文字 `cancelReasonLabel(code, 'buyer' | 'back_office')`（ux-spec 5.7.1）；`diffDicts` 比对编码、中文名与 `extra`。
  - `format/`：金额字符串展示、北京时间格式化（V1.4：原生 `Date` 按固定 +8 实现，不引入 dayjs，coding-standards V1.6 第 10 节 dayjs 为可选）、基于 `server_time` 的倒计时（截止时刻无法解析按已到期）、手机号 / 地址脱敏展示辅助、**Unicode 码点计数与截断纯函数**（NFR-017；shared 不依赖 UI 组件库，字数限制输入组件由 T-025 在 `packages/admin-ui`、T-021 在 `apps/buyer` 建立，architecture.md V1.6）。
- **涉及模块 / 文件**：`frontend/packages/shared/src/*`、`frontend/packages/shared/test/`（守卫测试解析设计文档）；`frontend/vite.base.ts`（只删 `/ws` 代理与注释）；根 `README.md`（只改 Vite 代理说明，V1.4 补登）。
- **完成定义（DoD）补充**：
  - [ ] shared 行覆盖率 ≥ 80%（格式化、错误码映射、码点计数、倒计时为必测）
  - [ ] 扩展区汉字（如 𠮷）码点计数为 1 的测试
  - [ ] `ErrorDataMap` 覆盖 api.md 2.5 全部码（类型测试或表驱动测试以 2.5 为期望）；`getErrorMessage` 对有模板 / 缺模板 / 缺键三种情况各有测试
  - [ ] **评估**枚举中文名与 database.md 第 5 节的自动比对（CR-T-004 建议 5(b)，V1.3）：前端 `enums/` 本地兜底表与后端 API-395 输出两份中文名都须与第 5 节一致；开工时评估采用「前端测试解析第 5 节」或「以 API-395 输出与本地表互相校对」，结论写入开发说明（若做守卫，按 coding-standards V1.4 8.4 运行时解析文档，不手抄）

### T-006 common 基础件：编号、金额、脱敏、码点、Redis 封装与降级、幂等键
- **目标**：提供业务模块共用的基础能力，每项 Redis 能力都有进程内降级实现。
- **关联**：需求 NFR-008、NFR-013、NFR-015、NFR-017；ADR-012、ADR-014；RISK-09 ①（CR-T-001 问题 13）/ 接口 api.md 1.8（幂等）/ 表 — / 页面 —
- **角色**：后端（**含运维小修**：deploy/nginx 两行配置与 deployment.md 同步由运维工程师在本任务分支上提交，随本任务一并评审，见下文「请求 ID 贯通」）。
- **实现要点**：
  - `common/id`：业务编号（ADR-014：14 位时刻 + 2 位序号，Redis 发号，降级为进程内序号 + 唯一约束冲突重试）；前缀 ZF / SH / JS / PC / TH / TK 与订单号格式按 database.md 第 6 节。
  - `common/money`：`BigDecimal` 金额工具，佣金按比例四舍五入到分（333.33 × 5% = 16.67，应得 316.66）。
  - `common/mask`：手机号「前 3 + **** + 后 4」、地址脱敏；日志脱敏工具（令牌、验证码、密码、密钥不入日志）。
  - `common/text`：按 Unicode 码点计长的 Bean Validation 注解。**去首尾空白的口径**（V1.4，CR-T-005 建议 8）：确定用 `String.strip()`、`trim()` 还是自定义字符集（是否去 U+00A0、U+FEFF、U+3000），写入注解 Javadoc；前端 shared 的 `codePointLength({ trim: true })` 随后对齐（前端改动走 bugfix 或下一个前端任务）。
  - `common/redis`：限流（滑动窗口）、幂等键（10 分钟）、缓存、会话缓存、在线登记、Pub/Sub 的接口与 Redis 实现 + 进程内降级实现；连接失败时 WARN 日志并自动切换（architecture 3.9.4）。
  - **Redis 键前缀**（architecture 3.9.4，CR-T-003 / RISK-11 ③）：键名统一 `ink:{env}:{模块}:{用途}:{标识}`，由 `common/redis` 的键构造工具生成，业务代码不手拼前缀；`{env}` **取自当前 Spring profile**（dev / test / demo），不另设环境变量；所有键必须带过期时间（会话缓存 60 秒、幂等键 10 分钟、发号 5 秒、限流窗口 60 秒、在线状态 60 秒）。API-397 第 ④ 步按 `ink:test:*` 删除依赖此前缀。
  - `Idempotency-Key` 处理（api.md 1.8：键占位、重复请求返回首次结果或「处理中」）。**接收范围**（V1.4，api.md V1.7 1.8、coding-standards V1.6 6-1）：只供 API-148 / 231 / 237 / 271 / 303 使用（经 `common/redis` 的 `IdempotencyStore`，显式 `@RequestHeader` 或方法级注解，本任务定方式并写进 Javadoc）；**禁止**用全局过滤器 / 拦截器对所有写操作校验或占位该头。
  - **通用 IP 限流与客户端 IP 解析（PRE-10，架构师推荐 A）**：`common/web` 的 `ClientIpResolver`（只信任 Nginx 传入的 `X-Real-IP`；test profile 下同一请求带有效 `X-Test-Support-Token` 时以 `X-Test-Client-IP` 为准，system.md 第 1 节）；全部接口的通用 IP 限流（api.md 1.14：每 IP 每分钟 600 次，技术配置 `inkstone.rate-limit.general.ip-per-minute`，超限 42901），基于本任务的滑动窗口限流器；API-406 的覆盖入口由 T-131 实现。
  - **请求 ID 贯通**（architecture.md V1.4 6.3，CR-T-003 问题 10）：修改 T-001 的 `RequestIdFilter`（`common/web`）——请求头 `X-Request-Id` 为 **32 位小写十六进制**时沿用为本次请求 ID（写入 MDC 与响应 `request_id`），缺失或格式不符时自行生成 UUID（dev 直连场景）；不信任其他格式，防止日志注入。**运维小修（同一分支）**：`deploy/nginx` 的 `proxy-app.conf` 加 `proxy_set_header X-Request-Id $request_id;`（覆盖客户端同名头），访问日志 `log_format` 追加 `"request_id":"$request_id"`（只增不减，已有字段名与取值不变，`tests/perf` 解析不受影响）；`docs/07-release/deployment.md` 同步说明（排障时按 `request_id` 关联 Nginx 访问日志与应用日志）。
  - **修复 RISK-09 ①**（CR-T-001 问题 13）：仓库路径含非 ASCII 字符时 `HealthDegradedIT` 失败（测试临时目录指向构建目录）；改为不依赖仓库路径字符集（如改用系统临时目录 / JUnit `@TempDir`，或在 failsafe 配置中显式设置 ASCII 的 `java.io.tmpdir`），并在开发说明给出原因分析。
- **涉及模块 / 文件**：`common/{id,money,mask,text,redis,web}`（含 `RequestIdFilter`）；`HealthDegradedIT` 及测试配置；`deploy/nginx/`（`proxy-app.conf`、`log_format` 所在文件）、`docs/07-release/deployment.md`（运维小修）。
- **完成定义（DoD）补充**：
  - [ ] **Redis 停止时**发号、限流、幂等兜底都能工作，且并发发号不重复（coding-standards 8.3-13，集成测试停容器验证）
  - [ ] 佣金四舍五入用例（8.3-10）
  - [ ] 通用 IP 限流第 601 次返回 42901；伪造 `X-Forwarded-For` / 不带令牌的 `X-Test-Client-IP` 不影响解析结果
  - [ ] `RequestIdFilter` 测试：32 位小写十六进制被沿用（响应 `request_id` 与 MDC 相同）；缺失、大写、长度不符、含特殊字符时生成新 ID
  - [ ] Redis 键前缀测试：test profile 下生成的键以 `ink:test:` 开头、全部带 TTL
  - [ ] 在 test 环境（`deploy/docker-compose.yml`）中同一请求的 Nginx 访问日志 `request_id`、应用日志与响应体 `request_id` 三者相同（开发说明附示例，日志中 IP 只保留前两段）
  - [ ] 把仓库复制到含中文的路径下 `.\mvnw.cmd verify` 中 `HealthDegradedIT` 通过（开发说明附记录；RISK-09 ① 关闭依据）
  - [ ] `Idempotency-Key` 只作用于声明的接口（V1.4）：用测试控制器或首个声明接口证明缺头 / 非 UUID → 40001（`field=Idempotency-Key`）；**另一个未声明的写接口带非法头或不带头都正常处理**（不返回 40001、Redis 中不产生占位键）
  - [ ] 码点长度注解去首尾空白口径的测试（含 U+3000、U+00A0 首尾的用例，结果与 Javadoc 一致）
- **后续修复**（V1.5，本任务已完成、状态不变）：CR-T-006 遗留的幂等有效期拆分与写结果失败处理（建议 6）、Redis 订阅恢复日志（问题 15）及建议 16～18 由 **T-132** 承接；test-support 请求豁免通用 IP 限流由 **T-131** 承接；RabbitMQ 恢复日志口径由 **T-007** 承接（设计澄清 CR-T-006，architecture.md V1.7 13.14）。

### T-007 事务外发表、RabbitMQ 拓扑与投递器
- **目标**：实现 ADR-015：事件与业务同事务写入 `sys_outbox_event`，提交后经 RabbitMQ 至少一次投递，消费者幂等。
- **关联**：需求 NFR-013 / 接口 — / 表 sys_outbox_event / 页面 —
- **实现要点**：
  - `common/event`：`EventPublisher`（必须在事务内调用，写事件行）；消息信封（事件 ID、类型、聚合、载荷、时间）；事件类型常量取 database.md 5.19。
  - RabbitMQ 拓扑声明（architecture 3.9.3：交换机、队列、仲裁队列、死信），应用启动时声明。
  - 投递器：每 1 秒；**租约方式**（短事务取批并把 `next_attempt_at` 设为 now + 30 秒 → 事务外发布并等待确认 → 条件更新为已投递；失败指数退避，TL-A06）；多实例安全。
  - 消费幂等工具（按事件 ID / 业务唯一键）；健康详情加入「待投递积压数、最早事件时间」。
  - **连接恢复与日志口径**（V1.5，architecture.md V1.7 6.3「基础设施故障期间的日志量」，与 3.9.4 Redis 监听容器同一口径；设计澄清 CR-T-006 问题 15）：RabbitMQ 持续不可用时，投递器每 1 秒的取批 / 发布失败**不重复记 WARN / ERROR**——应用代码对同一故障只在首次失败记 1 条 WARN、恢复时记 1 条 INFO，期间至多 DEBUG（V1.6 更正，CR-T-007 建议 6：不可用期间投递器不取批，事件保持待投递，恢复后按到期顺序补投）；恢复节奏为**指数退避**（初始 5 秒、倍数 2、上限 60 秒、不限次数与总时长，不得停止恢复）——`CachingConnectionFactory` 不打开 amqp-client 自动恢复，应用侧主动访问经 `RabbitConnectionRecovery`，监听容器经 `common/config/AmqpConfig` 唯一的 `ContainerCustomizer<SimpleMessageListenerContainer>`（V1.6 更正，CR-T-007 开发确认事项 ①、coding-standards V1.8 7.3-9），引入消费的任务（T-034、T-048、T-091 等）直接复用；**不得**调低 `org.springframework.amqp` / `com.rabbitmq` 相关 logger 级别或用过滤器丢弃其日志（第三方恢复日志靠退避压到每分钟至多 1 次，作为 6.3 的登记例外）。
  - **V1.6 返工（代码评审 CR-T-007 第 1 轮与设计澄清 CR-T-007；Redis 健康指标并入本任务为项目经理调度决定，选项 A）**：
    - **outbox 健康指标不得抛异常**（CR 严重问题 1，coding-standards V1.8 4.2、architecture.md V1.8 6.3 第 4 条）：`OutboxHealthIndicator.health()` 捕获 `RuntimeException`，返回非 UP 并只带 `error` 明细（异常类名与消息，不含堆栈），不记 WARN / ERROR（至多 DEBUG），经 `NonCriticalHealthIndicator` 显示 `DEGRADED`；不改为继承 `AbstractHealthIndicator`。明细键按 architecture.md V1.8 6.3「监控」：`pending_count`、`oldest_pending_at`（`+08:00`，无积压省略）、`error`。
    - **事件类型 CHECK 修复**（CR 需转架构师问题 1，database.md V1.5 4.51、schema.sql）：新增迁移 `V{yyyyMMddHHmm}__fix_sys_outbox_event_event_type_check.sql`，在一条 `ALTER TABLE` 内 `DROP CHECK` + `ADD CONSTRAINT` 重建 `ck_sys_outbox_event_event_type`（补 `product.violation_lifted`、`shop.unfrozen`，共 22 个类型），不改基线迁移；**守卫集成测试**：真实 MySQL 执行全部迁移后，`EventType`、`EventAggregateType` 的每个值都能插入 `sys_outbox_event`（coding-standards V1.8 8.3-12）。
    - **RabbitMQ 健康指标**（CR 问题 2，architecture.md V1.8 6.3「健康检查同样适用」第 1～3 条）：自定义 `rabbit` 指标替换 Boot 自带 `RabbitHealthIndicator`（其开关保持关闭），与 `RabbitConnectionRecovery` **共用故障状态与退避**——不可用且未到下次尝试时刻时直接报告不可用（不连接、不记日志）；到期时才探测（经 `RabbitTemplate` 读服务端版本，正常时明细 `version`），成败报告给 `RabbitConnectionRecovery` 统一记首次 WARN / 恢复 INFO。`RabbitConnectionRecovery` 增加「**到期尝试只能占用一次**」：投递器或健康检查先到者占用，占用期间其他使用者仍按退避中处理，直到该次尝试报告成败；**投递器改用同一占用接口**，保证第三方「Attempting to connect」每个退避间隔至多 1 条。
    - **Redis 健康指标**（同上，T-006 遗留）：自定义 `redis` 指标放 `common/redis`，以包内方法使用 `RedisFailover` 的状态（不扩大其公共 API），替换 Boot 自带 `DataRedisHealthIndicator`（开关保持关闭）；降级期间未到 `retry-interval` 直接报告不可用、不发命令；到期 `PING`（沿用 2 秒命令超时），成败报告给 `RedisFailover`（探测失败即进入降级、成功即切回，与业务访问同效果）；指标自身不记 WARN / ERROR。
    - **CR 问题 3**：只有发送时的连接异常才交给 `RabbitConnectionRecovery`；整批未确认（nack、被退回、确认超时）而连接正常时按事件退避（`markFailed`），日志单独按「同一事件类型 / 原因首次 WARN、之后 DEBUG」节流，不进入连接退避、不记「rabbitmq unavailable / recovered」；相应调整 `OutboxRelayTest`。
    - **CR 问题 4**：在现有集成测试上下文中取 Boot 自动配置的 `rabbitListenerContainerFactory`，`createListenerContainer(endpoint)` 后断言恢复退避为 5、10、20… 序列；`AmqpConfig` Javadoc 写明「全应用只能有这一个 `ContainerCustomizer<SimpleMessageListenerContainer>`，其他容器定制并入本 Bean；不自定义 `rabbitListenerContainerFactory`、不改 `spring.rabbitmq.listener.type`」（coding-standards V1.8 7.3-9）。
    - CR 建议 5～11 可选，由开发在本次返工中自行取舍并在开发说明列明（建议 6 的 Javadoc 更正与上文措辞同口径，建议一并做）。
    - **范围外**：监听容器 `acknowledge-mode: auto` 显式配置与死信集成测试由第一个引入消费的任务承接（T-034 / T-048 / T-091 先开工者，architecture.md V1.8 3.9.3）。
- **涉及模块 / 文件**：`common/event`（含 `OutboxHealthIndicator`、`OutboxRelay`）、`common/config`（AMQP、`HealthConfig`、`RabbitConnectionRecovery` 与 RabbitMQ 健康指标）、`common/redis`（Redis 健康指标、`RedisFailover` 包内方法，V1.6）、`db/migration`（事件类型 CHECK 修复迁移，V1.6）；`OutboxRabbitDownIT`、`RedisDownIT`、`OutboxRelayTest`、`AmqpConfigTest` 及守卫集成测试。
- **完成定义（DoD）补充**：
  - [ ] coding-standards 8.3-12 全部场景：事务回滚无事件；提交后只标记一次已投递；重复投递只产生一次效果；**RabbitMQ 停止时业务提交照常成功、事件保持待投递，恢复后补投**（集成测试）
  - [ ] 日志口径（V1.5）：上述 RabbitMQ 停止的集成测试中，停机期间（≥ 10 个投递周期）应用代码对该故障只记 1 条 WARN、恢复后 1 条 INFO（日志捕获断言）；连接 / 监听容器恢复退避序列为 5、10、20、40、60、60… 秒且不停止（单元测试读取配置的退避执行序列）
  - [ ] **outbox 健康指标**（V1.6，CR 问题 1）：`store.backlog()` 抛异常时 `health()` 不抛、状态非 UP、只带 `error`、包装后为 `DEGRADED`、整体仍 `UP`，且不记 WARN / ERROR（单元测试）；数据库不可用时 `/actuator/health` 为 503 + `db: DOWN` 的 JSON，不是 500 / 50000
  - [ ] **事件类型目录守卫**（V1.6）：执行全部迁移后 `EventType`（22 个）、`EventAggregateType` 每个值都能插入 `sys_outbox_event`（集成测试）；新迁移只重建该 CHECK、基线迁移未改动
  - [ ] **健康检查与故障状态共用**（V1.6，coding-standards V1.8 8.3-13）：RabbitMQ / Redis 不可用且在退避期内时，健康检查不发起连接 / 命令（替身计数）；RabbitMQ 到期尝试被投递器与健康检查并发请求时只有一个占用成功（单元测试）；依赖不可用时 `rabbit` / `redis` 为 `DEGRADED`、整体仍 `UP`，明细键符合 architecture.md V1.8 6.3
  - [ ] **`OutboxRabbitDownIT` / `RedisDownIT` 日志断言覆盖全部 logger**（不只投递线程）：停机期间反复请求 `/actuator/health`（≥ 6 次），应用对该故障仍只记 1 条 WARN、恢复 1 条 INFO，没有 Boot 健康指标的 WARN；并断言停机期间 `/actuator/health` 为 200、对应组件 `DEGRADED`，恢复后为 `UP`
  - [ ] **CR 问题 3**：连接正常而整批未确认时不调用 `RabbitConnectionRecovery.failed`、不记「unavailable / recovered」、事件按自身退避（单元测试）
  - [ ] **CR 问题 4**：基于 Spring 上下文的测试证明 Boot 自动配置的监听容器工厂创建的容器恢复退避为 5、10、20…（不再只测手工 new 的容器）

### T-008 截止时刻扫描器框架与可推进时钟
- **目标**：提供 architecture 3.5 的扫描器框架，各到期任务只需实现「取 ID」和「单条处理」。
- **关联**：需求 NFR-018 / 接口 — / 表 —（各任务表的截止时刻索引）/ 页面 —
- **实现要点**：
  - 调度每 5 秒依次运行已注册任务；每个任务**无锁**取「截止时刻 ≤ now」的 ID（每批 ≤ 100）→ **逐条独立短事务**按全局加锁顺序加锁，被处理对象 `FOR UPDATE SKIP LOCKED` 复核状态与截止时刻 → 条件更新落库（TL-A02）；需要外部调用的任务提供「事务外调用 + 短事务复核」模板。
  - 时间一律取注入的 `Clock`；`support/MutableClock` 供测试推进时间；单个任务异常不影响其他任务；INFO 记录批次结果。
  - 用一个测试用的示例任务验证框架（真实任务在各业务任务中注册）。
  - **V1.7 返工（代码评审 CR-T-008 第 1 轮与设计澄清 CR-T-008，architecture.md V1.9 13.16）**：
    - **自动运行开关**（问题 1，architecture.md V1.9 3.5 / 6.5 / 6.6）：技术配置 `inkstone.scheduler.deadline-scan.auto-startup`（缺省 `true`，经 `SmartLifecycle.isAutoStartup()` 只控制 5 秒周期线程；`DeadlineScanner.scanAll()` 与 API-404 `run_jobs = DEADLINE_SCAN` 不受影响）；**不写入任何 `application*.yml`、不设环境变量**；`support/IntegrationTestBase` 设为 `false`（与已有 `@SpringBootTest(properties)` 合并），`support/DeadlineScanIntegrationTestBase` 以 `@TestPropertySource` 设回 `true`。
    - **tick 捕获 `Throwable`**：周期执行体捕获 `Throwable`（单个任务异常不影响其他任务，且调度线程不会因 `Error` 静默终止后续周期），记录后继续下一周期。
    - **键集续批**（问题 6，coding-standards V1.9 5-10、database.md V1.6 4.52）：`DeadlineJob` 契约改为 `List<DueItem> findDue(LocalDateTime now, DueItem after, int limit)`（`DueItem(long id, LocalDateTime sortAt)`，`after == null` 为第一批），取 ID 统一 `ORDER BY 截止列, id`，续批条件写展开的 `OR` 形式（不写行构造器）；由 `DeadlineScanner` 传入上一批末行，不论上一批是否有落库；单个任务一次运行在**某批不足 100 条**或**满 20 批**时结束；同一 ID 一次运行只调用一次 `process`；示例任务与模板同步改造。
    - **日志**（问题 4、7，architecture.md V1.9 6.3、coding-standards V1.9 4.2）：`logback-spring.xml` 的 `LOG_PATTERN` 按 6.3「日志行格式」输出 5 个固定 MDC 字段 `[request_id] [client] [account_id] [job] [event_id]`，缺失显示 `-`（`event_id` 本任务先输出占位，值由首个消费任务设置）；扫描时设置 MDC `job=<任务名>` 并在 `finally` 移除；批次结果日志在 `job` 仍设置时记录，**本次有落库才记 INFO，只有跳过 / 失败记 DEBUG**。
    - **模板基类 Javadoc**：`DeadlineScanIntegrationTestBase` 写明用途、开关口径、`findDue` 键集实现要求与「同一截止时刻 101 条跨批」用例写法，供业务任务复用。
- **涉及模块 / 文件**：`scheduler/`、`common/time`、`test/.../support/MutableClock`；`logback-spring.xml`（V1.7）；`test/.../support/IntegrationTestBase`、`DeadlineScanIntegrationTestBase`（V1.7）。
- **完成定义（DoD）补充**：
  - [ ] 两个扫描器实例并发处理同一批数据，每条只被处理一次（集成测试）
  - [ ] 推进时钟到截止时刻后 ≤ 30 秒内（框架 5 秒周期）完成处理的测试模板，供业务任务复用（8.3-8）
  - [ ] **开关**（V1.7）：普通集成测试上下文（`IntegrationTestBase`）中 `DeadlineScanner.isRunning() == false` 且 `scanAll()` 可用；`DeadlineScanIntegrationTestBase` 上下文中 `isRunning() == true`；`application*.yml` 中没有该属性
  - [ ] **tick 健壮性**（V1.7）：任务抛出 `Error`（替身）后下一周期仍运行，其他任务照常处理（单元测试）
  - [ ] **键集续批**（V1.7，coding-standards V1.9 8.3-8）：队首 ≥ 100 条持续失败（或 `SKIPPED`）时，其后的到期条目在**同一次** `scanAll()` 中被处理；续批传入的 `after` 等于上一批末行；某批不足 100 条即结束、满 20 批即结束；**同一 ID 一次运行只调用一次 `process`**（单元测试）；示例任务「同一截止时刻 101 条跨批不重不漏」集成测试
  - [ ] **日志**（V1.7）：日志行含 5 个 MDC 字段且缺失为 `-`（扫描线程形如 `[-] [-] [-] [任务名] [-]`）；只有跳过 / 失败的批次不记 INFO，有落库的批次 INFO 行带 `job`（日志捕获断言）

### T-009 system 基础：业务参数、操作日志、公共字典与测试辅助
- **目标**：提供业务参数读取、关键操作留痕、公共字典与测试环境辅助接口。
- **关联**：需求 NFR-014；REQ-038（只读部分，修改在 S3 T-109）/ 接口 API-395、API-397、API-398 / 表 sys_param、sys_operation_log / 页面 —
- **实现要点**：
  - 参数服务：P-01～P-09 读 `sys_param`（Redis 缓存 + 降级）；P-10～P-18 等技术配置绑定 `application-*.yml`（architecture 6.5）；佣金比例等「计时开始时按当时参数值」的读取接口。
  - 操作日志：实现 `common/audit` 写入接口（与业务同事务，前后值 JSON，database.md 5.17 动作编码）；`OperationRecord` 查询组装。
  - API-395 公共字典（枚举中文名，来自 T-004）。
  - **测试辅助（仅 `test` profile 注册）**：API-397 重置为种子数据（步骤按 api/system.md V1.7 API-397 第 1～7 步与 database.md V1.7 8.1：清空全部 51 张表、只保留 `flyway_schema_history`；各模块经 `system/port/TestDataResetListener` 参与第 1 / 5 / 7 步，承接任务与顺序见 API-397「**重置参与方**」——种子账号密码哈希 T-012、知识片段补建 T-048（`@Order(100)`）、可见来源快照 T-049（`@Order(200)`），开关与时钟缓存 T-034 / T-055 / T-056 / T-131；本任务实现骨架与端口）、API-398 运行时覆盖参数（C-07）。测试辅助拦截器的令牌校验**复用 T-006 `ClientIpResolver` 的同一令牌判定**（只读 `inkstone.test-support.token`、常量时间比较，不另读环境变量；coding-standards V1.7 第 11 节、设计澄清 CR-T-006，与 T-131 的通用限流豁免共用）。
  - **V1.9 返工（代码评审 CR-T-009 第 1 轮与设计澄清 T-009 开发 / CR-T-009，architecture.md V1.11 13.18；约 1 人天）**：
    - **测试辅助路径（阻断问题 1，api.md V1.10 2.2、api/system.md V1.7 第 1 节、coding-standards V1.11 7.1）**：`common/web` 最早的过滤器对路径含 `;` 或 `%` 的请求一律按不存在的接口返回 40401 / 404（全部 profile）；新增**唯一的测试辅助路径判定工具**（去路径参数、百分号解码、取应用上下文内查找路径，按路径段比较前三段 `api` / `v1` / `test-support`，不用原始 `getRequestURI()` 做前缀判断），令牌过滤器、重置闸门改用该工具（T-131 限流豁免同用）。
    - **API-398**（api/system.md V1.7、database.md V1.7 4.47 / 5.16）：P-10 / P-11 新增可选 `item` 子项（P-10：`ttl` 分钟、`resend_interval` 秒、`daily_limit` 次，`item` 必填、位数不可覆盖；P-11：`lock_duration` 分钟（缺省）、`max_failures` 次），响应回显 `item`；P-13 按整数秒；单位取 PRD 4.3 自然单位；**P-07、P-12、P-18 返回 40001（`field=code`）**（P-07 随 P-03、P-12 / P-18 只经 API-400）；越界时同一 `UPDATE` 放宽 `min_value` / `max_value`（仅测试库，重置恢复）；**参数缓存在事务提交之后删除**（评审问题 3）。
    - **操作人名称**（database.md V1.7 4.48、api/system.md V1.7 4.3）：`Operator.nameOf` 按结构取回——`BUYER` / `OPS` 去掉恰好一层固定前后缀；`MERCHANT` 只在 `APPLICATION_SUBMIT` / `APPLICATION_WITHDRAW` 时按「申请人（…）」去壳，其余原样（按动作判定，不按文字前缀）；`Operator` 构造按码点校验名称 ≤ 50；ArchUnit：`OperationLog.setOperatorName` 只允许 `OperationLogService` 调用（coding-standards V1.11）。
    - **重置第 1 步**（api/system.md V1.7 API-397）：先校验 `SELECT DATABASE() = 'inkstone_test'`，不符即失败且无任何改动（不校验 RabbitMQ 虚拟主机）；暂停投递器 / 扫描器与等待在途 servlet 请求归零**各最长 10 秒，超时即第 1 步失败**（不得只记 WARN 后继续清表），随后照常执行第 7 步；不等待已转异步的 SSE。
    - **失败路径 HTTP 集成测试**（评审问题 5）：在 `TestSupportIT` 中让某一步失败，断言 HTTP 500、`code = 50000`、`data.failed_step` 存在。
- **涉及模块 / 文件**：`system/`（param、oplog、dict、testsupport、`port/TestDataResetListener`）；`common/web`（`;` / `%` 路径拒绝过滤器、测试辅助路径判定工具，V1.9）；`common/audit`（`Operator`）；`architecture/` ArchUnit 规则。
- **完成定义（DoD）补充**：
  - [ ] 非 test profile 下 API-397 / 398 不存在（404）
  - [ ] 重置期间其他请求返回 50301；重置后种子行数与 T-001 种子测试断言一致
  - [ ] **路径变体**（V1.9）：`/api/v1/test-support;x=1/...`、`/api/v1/test%2Dsupport/...`（及大小写 / 双重编码等）与正常路径三种变体的集成测试——含 `;` / `%` 的请求在全部 profile 返回 40401 / 404，令牌过滤器与重置闸门对规范化路径判定一致，无法绕过令牌
  - [ ] **API-398**（V1.9）：P-10 / P-11 各 `item` 生效且单位正确、P-10 缺 `item` 返回 40001；P-07、P-12、P-18 返回 40001（`field=code`）；覆盖后参数缓存在提交之后删除（并发读不回填旧值的测试或代码评审确认）
  - [ ] **重置第 1 步**（V1.9）：库名不是 `inkstone_test` 时失败且数据无改动；暂停或在途等待超时（替身）时第 1 步失败、第 7 步仍执行；失败路径 HTTP 500 + `code = 50000` + `data.failed_step`（集成测试）
  - [ ] **操作人名称**（V1.9）：`MERCHANT` 名称形如「申请人（…）」但动作非申请类时原样取回；`BUYER` / `OPS` 名称含固定字样时仍只去一层；`Operator` 名称 > 50 码点被拒；`setOperatorName` 的 ArchUnit 规则在夹具违规样例上失败

### T-010 文件上传与下载（本地存储端口）
- **目标**：提供统一的文件上传、私有文件签名下载与文件引用校验，供商品、档案、知识条目（及后续售后、客服、入驻）复用。
- **关联**：需求 REQ-008、REQ-011、REQ-013（上传部分）/ 接口 API-393、API-394 / 表 sys_file / 页面 —（被 PG-111、PG-114、PG-213 使用）
- **实现要点**：
  - `integration/storage`：`StoragePort` + `LocalDiskStorage`（公开 / 私有分目录，ADR-011）。
  - **存储根目录配置**（architecture.md V1.4 3.4 / 6.5，CR-T-001 澄清 3、CR-T-003 偏差 ②）：配置项 `inkstone.storage.root` ← 环境变量 `INKSTONE_FILE_ROOT`；dev 缺省 `./data/files`（相对 `backend/`），demo / test 由 Compose 固定为 `/data/files`（files 卷，T-003 已配置）；根目录下分 `public/`（公开文件，URL `/files/pub/<相对路径>`）与 `private/`（私有文件，只经 API-394 鉴权输出）。
  - **dev 公开文件输出**：dev profile 下由应用把 `/files/pub/**` 映射到 `${inkstone.storage.root}/public/` **只读**输出（静态资源处理器，只允许 GET / HEAD，禁止目录列表与路径穿越，不映射 `private/`），前端经 Vite `/files` 代理访问；demo / test 由 Nginx 直出，应用不注册该映射。
  - `.gitignore` 增加 `backend/data/`；`backend/config/application-local.example.yml` 增加 `inkstone.storage.root` 的注释说明（缺省值、对应环境变量、`public/` / `private/` 子目录）。
  - API-393：按端与用途白名单（system.md 4.2）校验；**按魔数识别类型**、大小、尺寸、视频时长（isoparser）；生成 400px / 800px webp 缩略图（thumbnailator、imageio-webp）；SHA-256；上传者归属。
  - API-394：私有文件签名鉴权下载；文件引用校验工具（业务保存时校验文件属于当前账号且用途匹配，26007）。
  - 返回 `FileRef`；26xxx 错误码。24 小时未引用文件清理在 T-094。
- **涉及模块 / 文件**：`integration/storage`、`system/file`。
- **完成定义（DoD）补充**：
  - [ ] 伪造扩展名（如 .jpg 实为 .exe）被拒；超限、用途不允许、跨账号引用各有测试
  - [ ] dev profile 下 `GET /files/pub/<已上传公开文件>` 返回文件内容，`/files/pub/../private/...` 等路径穿越与私有文件不可达；非 dev profile 下该映射不存在
  - [ ] `INKSTONE_FILE_ROOT` 覆盖缺省根目录的配置测试

### T-011 买家验证码登录与会话
- **目标**：买家手机号 + 验证码登录（未注册自动注册），三端会话框架中的买家端与游客键。
- **关联**：需求 REQ-001（AC1、2、3、5、6、8；AC4、7 属 S2）、NFR-006 / 接口 API-001、002、006、007、008 / 表 acc_buyer、acc_session、acc_sms_code、acc_login_guard / 页面 —（PG-050 由 T-021 实现）
- **实现要点**：
  - `integration/sms`：`SmsPort` + `MockSmsSender`（响应返回 `demo_code`）；发送失败不计当日次数。
  - API-001：60 秒间隔、当日上限（P-10）、5 分钟有效；验证码只存哈希。API-002：校验 → 未注册自动注册（昵称「砚友」+ 手机号后 4 位（V1.12，与 PRD、database.md 一致，设计澄清 T-011 开发）、协议同意时间）→ 建会话；「7 天内免登录」；登录失败锁定 P-11（**含未注册手机号**，按「账号类型 + 登录标识」计，AC8）。
  - 会话：`acc_session` 只存令牌 SHA-256；Cookie `INK_B_SID`（Path `/api/v1/buyer`，HttpOnly、Secure、SameSite=Lax）；Redis 缓存会话行 ≤ 60 秒，退出同时删库删缓存；`common/security` 的 `SessionResolver` 端口 + 买家端拦截器 + `@GuestAllowed` + `CurrentUser`；游客键 `INK_GUEST`。
  - API-006 退出、API-007 当前买家（含登录态）、API-008 修改昵称（码点长度）。
  - **`Origin` 校验**（`common/security`，architecture.md V1.4 6.1、api.md V1.4 1.3「CSRF」，CR-T-002 问题 7 / RISK-10 ③；本任务实现过滤器并覆盖买家端，T-012 覆盖商家 / 运营端）：只对 `/api/v1/{端}/**` 的写方法（POST / PUT / PATCH / DELETE，含上传）校验，`/api/v1/callbacks/**`、`/api/v1/test-support/**` 不校验；带 `Origin` 时按「协议 + 主机 + 端口」**精确比对**允许清单，`Origin: null` 视为不符；不带 `Origin` 时比对 `Referer` 的来源；**二者都没有时放行**（curl / Playwright 请求上下文等非浏览器客户端）；不符返回 40301，记 WARN（含 `Origin`、路径，不含 Cookie）。
  - **允许清单** `inkstone.security.allowed-origins`（技术配置，按 profile 组成，不经环境变量逐项配置）：dev = `http://localhost:5173`、`http://localhost:5174`、`http://localhost:5175` 及 `http://127.0.0.1` 同端口、`http://localhost:8080`；test / demo = `INKSTONE_PUBLIC_BASE_URL`、`http://localhost:8088`、`http://127.0.0.1:8088`。写操作只接受 `application/json`（上传为 `multipart/form-data`），其他类型 40002（api.md 1.3）。
  - 范围外：密码登录与 `BUYER_PASSWORD` 用途（S2 T-061）、30 天保持登录（S4 T-119）。
- **涉及模块 / 文件**：`account/`、`common/security`、`integration/sms`。
- **完成定义（DoD）补充**：
  - [ ] AC1、2、3、5、8 的后端测试；AC6（登录后回到确认订单）由 T-021 前端实现、本任务保证登录接口可在任意页面调用
  - [ ] 日志中不出现验证码、令牌明文（日志断言测试）
  - [ ] **按路径工作的过滤器**（V1.9，coding-standards V1.11 7.1）：`Origin` 校验、Cookie 端前缀等按路径前缀工作的逻辑按 7.1 口径实现（依赖 T-009 的 `;` / `%` 路径拒绝过滤器在其之前执行，按规范化路径判定），有路径变体测试
  - [ ] Redis 停止时登录态校验仍可用（8.3-13）
  - [ ] `Origin` 校验测试（买家端写接口）：允许来源通过；非允许来源、`Origin: null` → 40301；无 `Origin` 时按 `Referer` 判定；二者都无放行；读方法与 `/api/v1/callbacks/**` 不校验；dev 与 test profile 的允许清单各有断言
  - [ ] 鉴权拦截器用 `InterceptorOrders.AUTH` 注册（`.order(InterceptorOrders.AUTH)`，coding-standards V1.4 6-8，CR-T-004）
  - [ ] 「未登录 + 非法金额查询参数 → 40101」测试（真实鉴权拦截器，不是 40001；api.md V1.6 1.7 / 1.9）
  - [ ] 会话账号类型按允许集合校验（`BUYER` / `MERCHANT` / `OPS`）：`OperatorType.SYSTEM` 不得作为 `acc_session.account_type`（只用于操作日志操作人，database.md 5.1；CR-T-004 建议 11），有测试

### T-012 商家 / 运营登录与三端会话隔离
- **目标**：商家与运营后台登录、会话空闲与绝对时长、三端账号互不通用。
- **关联**：需求 REQ-002（AC1～5）、NFR-006 / 接口 API-017～024 / 表 acc_merchant、acc_ops、acc_session、acc_login_guard / 页面 —（PG-101、PG-201 由 T-025 / T-028 实现）
- **实现要点**：
  - API-017 可用登录方式：短信为 mock 时商家后台只允许密码（REQ-002 规则 1、AC5）；API-018 在该配置下拒绝（测试工具绕过页面也不可用）；API-019 商家密码登录（申请人身份 S3）；API-020 / 021（当前商家，含店铺与冻结状态字段，冻结 S4 才有值）；API-022～024 运营。
  - 密码 BCrypt（cost 12）；**bootstrap 密码**：启动时读 `INKSTONE_BOOTSTRAP_OPS_PASSWORD` / `INKSTONE_BOOTSTRAP_MERCHANT_PASSWORD`，只对 `password_hash IS NULL` 的种子账号写入（database.md 8.1）。
  - Cookie `INK_M_SID`（`/api/v1/merchant`）、`INK_O_SID`（`/api/v1/ops`）；**空闲 2 小时 + 绝对 24 小时**；带 `X-Background-Request: 1` 的请求不刷新空闲计时（AC3）；三端分表、分 Cookie、分前缀（AC2）。
  - **V1.12 补充（CR-T-011 遗留与设计澄清 T-011 开发）**：
    - **路径工具**：把 `common/web` 的 `TestSupportPaths.segments` 抽成通用路径工具类（CR-T-011 第 1 轮问题 6），`TestSupportPaths`、`Origin` 校验、Cookie 端前缀判定共用。
    - **会话参数**：`SessionService.open` 增加空闲时长参数；`SessionResolver.resolve` 增加「是否刷新活跃时刻」参数，供 `X-Background-Request: 1` 使用（商家 / 运营端不续期、买家端保持原行为）。
    - **运营账号名**：先校验长度 ≤ 32 位（按码点），再进入 `LoginGuardService`（超长不产生锁定记录）。
    - **请求体类型收紧**：字符串字段传数字、布尔字段传 1 等宽松转换目前被接受，api.md 2.2 要求 40001；在全局 Jackson 配置中关闭宽松转换（`ALLOW_COERCION_OF_SCALARS` 等），带测试，并跑通现有全部测试（含 T-009 / T-011 已有用例）。本项 +0.1 人天。
  - **`Origin` 校验覆盖商家 / 运营端**：复用 T-011 的 `common/security` 过滤器与 `inkstone.security.allowed-origins`，校验范围扩展到 `/api/v1/merchant/**`、`/api/v1/ops/**` 写方法（含登录接口 API-018 / 019 / 022），口径与 T-011 相同（architecture.md V1.4 6.1、api.md 1.3）。
- **涉及模块 / 文件**：`account/`、`common/security`。
- **完成定义（DoD）补充**：
  - [ ] 运营账号登录商家后台失败（AC2）；买家 Cookie 访问商家接口被拒（8.3-2「三端账号互不通用」）
  - [ ] 用 `MutableClock` 验证 2 小时空闲过期、后台请求不续期
  - [ ] 商家 / 运营写接口的 `Origin` 校验测试（dev 下来自 `localhost:5174` / `5175` 通过，非允许来源 40301）
  - [ ] **按路径工作的过滤器**（V1.9，coding-standards V1.11 7.1）：商家 / 运营端的路径前缀判定同 T-011 口径
  - [ ] **通用路径工具**（V1.12）：`TestSupportPaths.segments` 已抽成通用路径工具类，原调用方改用，路径变体测试仍通过
  - [ ] **会话参数**（V1.12）：`SessionService.open` 带空闲时长参数、`SessionResolver.resolve` 带「是否刷新活跃时刻」参数；带 `X-Background-Request: 1` 的请求不刷新（`MutableClock` 测试），买家端行为不变
  - [ ] **运营账号名 > 32 位**（V1.12）：返回参数错误且 `acc_login_guard` 无新增记录（测试）
  - [ ] **请求体类型收紧**（V1.12，api.md 2.2）：字符串字段传数字、布尔字段传 1、数值字段传字符串等均返回 40001，带测试；现有全部后端测试（`.\mvnw.cmd verify`）通过
  - [ ] **重置参与方**（V1.9，api/system.md V1.7 API-397「重置参与方」）：`@Profile("test")` 实现 `TestDataResetListener.onDataReset`，第 5 步重写运营与预置商家的种子账号密码哈希；集成测试「API-397 重置后种子运营 / 商家账号可登录」（消除 R-20）

### T-013 收货地址与行政区划
- **目标**：买家收货地址增删改查、默认地址，行政区划逐级加载与完整数据。
- **关联**：需求 REQ-003（AC1～4；AC3「订单地址快照」的端到端验证在 T-032）/ 接口 API-010～016 / 表 acc_address、sys_region / 页面 —（PG-052 由 T-022 实现）
- **实现要点**：
  - 每买家 ≤ 20 条（AC2）、最多 1 条默认、首条自动默认（AC1）、删除默认后的处理按 account.md；软删除；详细地址 5～100 字按码点（AC4）；手机号格式。
  - API-016 按上级逐级加载，进程内缓存。
  - **完整行政区划种子**：按民政部最新《县级以上行政区划代码》生成 `R__base_02_region.sql`（约 3,200 行，database.md 8.1；seed.sql 注释写的「T-002」指本任务）。
  - 全部接口按买家归属过滤，他人地址返回 10404（NFR-007）。
- **涉及模块 / 文件**：`account/`（address）、`system/`（region）、`db/seed/base/R__base_02_region.sql`。
- **完成定义（DoD）补充**：
  - [ ] 地址越权读写测试（8 类数据之一）
  - [ ] 种子集成测试更新：行政区划行数与关键行（示例数据用到的省市县）
  - [ ] **行政区划种子用多行 `INSERT`、每条 ≤ 500 行**（V1.9，architecture.md V1.11 13.18：API-397 每次重置清空并重新插入约 3,500 行）

### T-014 孤品发布与管理（商家）
- **目标**：商家发布、编辑、上下架、删除孤品。
- **关联**：需求 REQ-008（AC1～6）/ 接口 API-070～077 / 表 prd_product、prd_media、prd_sku、sys_operation_log / 页面 —（PG-110、PG-111 由 T-026 实现）
- **实现要点**：
  - `ProductForm`（product.md 4.1）；孤品：固定 1 条 SKU、库存 1 不可编辑、「七天无理由」固定「不支持」（AC6，REQ-008 规则 7）、类目属性列、描述为文字块 / 图片块（Q-09，不收 HTML）；上架校验（实物图 ≥ 3 张 AC2、承诺勾选、必填项）。
  - 状态机（database.md 5.3）：草稿 / 在售 / 已下架 / 已锁定 / 已售出 / 已删除；已锁定时不能改价、不能下架（AC3，返回禁用原因）；已产生订单（`is_ever_ordered`）不能删除（AC5）；改价不影响已提交订单（AC4，订单快照在 T-031）。
  - API-074 仅修改描述；`SkuOrderReferencePort` 端口（被订单引用判断）；操作日志。
  - 所有接口按「当前商家的店铺」过滤（他店商品返回 12404）。
  - 范围外：标准品与类型筛选（S2 T-063）、违规下架与 `product_id` 定位（S4 T-111 / T-114）。
  - **ArchUnit 金额规则改造**（coding-standards V1.5 6-8，设计澄清 CR-T-004 建议 14；本任务是首个带金额请求体的后端任务，**改造须在本任务出现第一个带金额的请求类之前合入**——同一分支内先提交规则改造，再提交请求类）：(b) 改为可达性规则——以 `..dto..` 中类名以 `Request` 或 `Input` 结尾的类为起点，沿字段类型递归展开（嵌套类、`List` / `Set` / `Map` 值等泛型实参、数组元素；只展开 `com.inkstone..`，枚举与 `java.*` 为终点；递归去重），可达类型中的 `BigDecimal` 字段必须带 `@MoneyInput`，且不得有以 `BigDecimal` 为元素的容器或数组字段，违规信息写出完整可达路径（如 `CreateSkuRequest.skus[] → SkuInput.price`）；(d) 收紧——参数类型声明或按 (b) 可达 `@MoneyInput` 字段时必须带 `@RequestBody`，且 `@RequestBody` 参数的类型必须以 `Request` 结尾。请求体子结构按 6-8 第 3 条写成嵌套 record 或顶层 `XxxInput`，不复用响应结构。
- **涉及模块 / 文件**：`product/`；`backend/src/test/java/com/inkstone/architecture/`（`InkstoneArchitectureRules`、自检与夹具）。
- **完成定义（DoD）补充**：
  - [ ] 状态转换表驱动测试（允许 / 拒绝的每种转换）
  - [ ] ArchUnit 规则 (b) 可达性改造与 (d) 收紧已实现，且**先于本任务第一个带金额的请求类提交**（评审按提交顺序核对）；(b) 违规夹具至少覆盖 5 种：顶层 `Input` 子结构漏标、`List<子结构>` 中漏标、两层嵌套漏标、`List<BigDecimal>`、子结构互相引用（递归去重不死循环），并有合规夹具；(d) 有「`@RequestBody` 参数类型不以 `Request` 结尾」的违规夹具；现有代码在新规则下全部通过

### T-015 商品实时状态与孤品锁定 / 释放 / 售出服务
- **目标**：提供跨模块统一的商品实时状态计算与孤品库存原子操作，是防超卖（G-3）的基础。
- **关联**：需求 REQ-010（规则 2、5）、NFR-004 / 接口 —（被 API-041、042、196、197 等使用）/ 表 prd_product / 页面 —
- **实现要点**：
  - `ProductLiveState`（catalog.md 3.1）：按「商品状态 + 店铺状态 + SKU 库存」请求时计算「可购买 / 已被拍下 / 已售出 / 已下架 / 已失效」及可购买判定；不落库。
  - 孤品锁定：`UPDATE … SET status='LOCKED' WHERE id=? AND status='ON_SALE'`，影响 1 行才成功（architecture 3.8）；同时置 `is_ever_ordered`；释放（已锁定 → 在售）、售出（已锁定 → 已售出）均为条件更新；对上层只暴露 service 方法。
- **涉及模块 / 文件**：`product/service`。
- **完成定义（DoD）补充**：
  - [ ] 条件更新影响 0 行的各分支测试；`product` 库存相关 service 行覆盖 ≥ 85%、分支 ≥ 75%（8.2）

### T-016 文化档案录入与版本（商家）
- **目标**：商家为商品创建文化档案、编辑草稿、提交审核、撤回、放弃修订版本。
- **关联**：需求 REQ-011（AC1～5）/ 接口 API-100～109 / 表 cul_archive、cul_archive_version、cul_archive_pattern、cul_archive_reference、sys_operation_log / 页面 —（PG-113、PG-114 由 T-027 实现）
- **实现要点**：
  - 档案头 + 版本（database.md 4.16～4.19）；`ArchiveContent` 字段与顺序（culture.md 4.1）；同一商品同时只能有一个修订版本；生效版本与修订版本并存（AC3）。
  - 提交校验：承诺勾选；「含需佐证内容」为「是」时参考依据必填（AC2）；参考依据 1～10 条、每条 ≤ 200 字（码点）。
  - 撤回（待审核 → 草稿，AC4）、放弃（→ 已作废，保留驳回原因，AC5）；状态流转按 PRD 4.2.7 / database.md 5.4。
  - API-109 石品花纹可选条目（取已发布的「石品花纹」分类条目）；API-100 批量摘要；操作日志（`ARCHIVE_CREATE`、`ARCHIVE_SAVE` 等）。
  - 范围外：违规下架商品不能提交（S4 才有违规状态，校验写好、数据 S4 才出现）。
- **涉及模块 / 文件**：`culture/`。
- **完成定义（DoD）补充**：
  - [ ] 版本状态转换表驱动测试；他店档案越权返回 13404

### T-017 文化档案审核（运营）
- **目标**：运营审核通过 / 驳回档案版本、下线生效版本，切换生效版本。
- **关联**：需求 REQ-012（AC1、2、4；AC3 差异高亮属 S2 T-083）/ 接口 API-110～114 / 表 cul_archive、cul_archive_version、sys_operation_log、sys_outbox_event / 页面 —（PG-210、PG-211 由 T-029 实现）
- **实现要点**：
  - 通过：版本 → 已通过并成为生效版本（原生效版本按设计转历史状态），详情页文化故事随之切换（AC1）；驳回：原因必填（长度按码点）、生效版本不变（AC2）；下线生效版本：原因必填，详情页显示「商家暂未提供文化档案」（AC4）。
  - 并发：条件更新 `WHERE 状态=原状态`，影响 0 行返回「已被处理」（REQ-012 异常与边界，`admin` / `ops02` 并发演示）。
  - 操作日志（NFR-014：审核、下线）；内容变化时调用 `culture.CultureContentListener` 端口（由 knowledge 在 T-048 实现；1A 期间无实现，用可选注入）。
- **涉及模块 / 文件**：`culture/`。
- **完成定义（DoD）补充**：
  - [ ] 两个运营并发审核同一版本只有一个成功的测试
  - [ ] 操作日志含操作人、时间、对象、前后值

### T-018 通用知识条目维护（运营）
- **目标**：运营维护平台通用砚文化知识条目：草稿、发布、修订稿、下线、删除草稿。
- **关联**：需求 REQ-013（AC1～4）/ 接口 API-120～126 / 表 cul_knowledge_entry、cul_knowledge_revision、cul_knowledge_source、sys_operation_log / 页面 —（PG-212、PG-213 由 T-030 实现）
- **实现要点**：
  - 条目头 + 修订（database.md 4.20～4.22）；`EntryContent`；发布须 ≥ 1 条出处（AC2）；已发布条目编辑生成修订稿，发布前买家看到原内容（AC3）；下线（AC4）、重新发布；只能删除从未发布的草稿。
  - 同分类同名条目校验；别名 JSON；配图引用 T-010 文件；列表检索（API-120）。
  - 操作日志（`ENTRY_SAVE`、发布、下线）；内容变化调用 `CultureContentListener`（同 T-017）。
- **涉及模块 / 文件**：`culture/`。
- **完成定义（DoD）补充**：
  - [ ] 条目状态与修订状态转换测试

### T-019 首页与类目浏览接口
- **目标**：买家端首页模块与类目商品列表。
- **关联**：需求 REQ-004（AC1～4）/ 接口 API-040、API-041 / 表 prd_product、prd_sku、prd_media、shop / 页面 —（PG-001、PG-002 由 T-023 实现）
- **实现要点**：
  - API-040：孤品精选（在售或已锁定、店铺营业中，按上架时间倒序 ≤ 12）、新品上架（≤ 20）；返回 `ProductCard`。
  - API-041：每页 20 件、默认上架时间倒序（AC1）、价格升序 / 降序（多规格按最低价，AC4；Q-A1-1 规则）；已锁定孤品显示「已被拍下」（AC2）；已售出不出现（AC3）；**始终读库**（architecture 6.2）。
  - 列表查询用 mapper XML（只读查询允许 JOIN 下层表，architecture 3.2），确认走索引。
- **涉及模块 / 文件**：`catalog/`。
- **完成定义（DoD）补充**：
  - [ ] AC1～4 集成测试（含 25 件分页、锁定后立即可见）

### T-020 商品详情、文化故事与知识条目详情接口
- **目标**：买家端商品详情（含按状态的展示字段、文化故事）与知识条目详情。
- **关联**：需求 REQ-005（AC1～4、6～8；AC5 纯前端）、REQ-014（规则 4：只取可见的生效档案）、REQ-013（规则 3、AC1、AC4 买家侧）/ 接口 API-042、API-047 / 表 prd_*、cul_archive、cul_archive_version、cul_knowledge_* / 页面 —（PG-004、PG-045 由 T-024 实现）
- **实现要点**：
  - API-042：图片与视频、类目属性、`ProductLiveState`、售后与配送说明（孤品「不支持七天无理由」提示字段 AC6、AC7；标准品「支持七天无理由」AC8）；已售出仍返回文化故事、无购买入口（AC3）；已下架只返回「已下架」所需字段、不返回价格（AC4）；文化故事只取生效版本（修订版本内容不出现，AC2）；**七天无理由提示只由商品类型 / 属性驱动，不读商品描述**，描述按富文本净化规则原样输出（REQ-005-AC9，CHG-004 项 1）。
  - API-047：返回当前发布修订（未发布的修订稿不出现，REQ-013-AC3）；已下线返回「该条目已下线」状态（AC4）；不存在 13404。
  - 范围外：规格（S2）、店铺客服字段（S3）、相关在售商品（S4）、违规下架展示（S4）。
- **涉及模块 / 文件**：`catalog/`。
- **完成定义（DoD）补充**：
  - [ ] 按商品状态的字段裁剪测试（已下架时响应中无价格字段）

### T-021 买家端框架、登录弹窗、个人中心与协议页
- **目标**：买家端应用骨架与登录体验。
- **关联**：需求 REQ-001（AC1、2、3、5、6、8）/ 接口 API-001、002、006、007、008 / 页面 PG-050、PG-051、PG-054；全局页头页脚
- **实现要点**：
  - 响应式布局（电脑 / 手机两套页头、底部导航按 ux-spec）；路由守卫与「未登录拦截 → 登录后回跳」（ux-spec 4.7，AC6：游客点「立即购买」登录后直接进入确认订单页）。
  - PG-050 登录弹窗：手机号、获取验证码（显示「演示验证码：XXXXXX」、60 秒倒计时，AC2）、协议勾选、7 天免登录；错误按错误码提示（过期 AC3、当日上限 AC5、锁定 AC8）。
  - PG-051 个人中心（昵称修改、退出登录）；PG-054 协议页。
  - **字数限制输入组件**（V1.4，architecture.md V1.6）：在 `apps/buyer/src/components` 建立（买家端不用 Element Plus），计数与截断调用 shared 的码点函数，显示「已输入 / 上限」；昵称修改首先使用，T-022 地址表单复用。
  - **字典加载**（V1.4）：应用启动时 `getDicts` → `createDictionary().apply`，失败时用本地兜底、不阻塞渲染；只在开发构建（`import.meta.env.DEV`）把 `diffDicts` 的差异打到控制台；取消原因一律经 `cancelReasonLabel(…, 'buyer')`。顺带处理 CR-T-005 建议 12：`cancelReasonLabel` 在服务端条目缺 `buyer_label` / `merchant_label` 时先退回本地兜底同编码条目的 `extra`，再退回 `label`（shared 小改，随本任务评审）。
  - 范围外：密码登录页签（S2）、客服会话入口（S3）、Windows 客户端保持登录（S4）。
- **涉及模块 / 文件**：`frontend/apps/buyer`（layout、router、stores/auth、pages/account）。
- **完成定义（DoD）补充**：
  - [ ] 登录回跳组件测试；375px 宽度登录弹窗可用
  - [ ] 字数限制输入组件测试：𠮷 计 1 个字；超出上限截断不拆代理对
  - [ ] 字典加载测试：API-395 失败时页面按本地兜底显示；开发构建打印差异、生产构建不打印

### T-022 收货地址管理页与地址选择组件
- **目标**：地址簿管理，以及确认订单页复用的地址选择 / 新增组件。
- **关联**：需求 REQ-003（AC1～4）/ 接口 API-010～016 / 页面 PG-052、PG-052-L1、PG-011-L1、PG-011-L2
- **实现要点**：列表、新增 / 编辑共用表单（PG-052-L1 ↔ PG-011-L2 字段与文案完全一致，ux-spec 5.7）、省市区逐级选择、默认标记与设为默认、删除确认、上限 20 提示；码点计数输入（复用 T-021 的字数限制输入组件，V1.4）；PG-011-L1 选择地址、PG-011-L2 无地址时直接展开、保存后自动选中（REQ-026-AC3 的组件部分）。
- **涉及模块 / 文件**：`apps/buyer/src/pages/address`、`components/address`。
- **完成定义（DoD）补充**：
  - [ ] 表单校验组件测试（详细地址 4 字被拦截）

### T-023 首页与类目商品列表页
- **目标**：首页与类目列表页，商品卡片组件。
- **关联**：需求 REQ-004（AC1～4）、NFR-001、NFR-011 / 接口 API-040、API-041 / 页面 PG-001、PG-002
- **实现要点**：首页孤品精选、新品上架模块；类目页分页与排序；`ProductCard` 组件（主图、价格、「已被拍下」角标）；图片使用缩略图；首屏性能（路由分割、懒加载图片）。导购入口、搜索框、砚文化入口为后续迭代预留位置但不显示。
- **涉及模块 / 文件**：`apps/buyer/src/pages/{home,category}`、`components/product-card`。
- **完成定义（DoD）补充**：
  - [ ] 360 / 375 / 430px 无横向滚动

### T-024 商品详情页与知识条目详情页
- **目标**：质量样板页 PG-004 与知识条目详情页。
- **关联**：需求 REQ-005（AC1～8）、REQ-013（AC1、AC4 买家侧）/ 接口 API-042、API-047、API-196（立即购买入口）/ 页面 PG-004、PG-004-L1、PG-045
- **实现要点**：
  - 图集与 PG-004-L1 全屏看图（网页端放大到原图、切换，AC1；手机双指缩放，AC5）；按状态展示（已售出无购买按钮、文化故事可展开 AC3；已下架只显示「该商品已下架」AC4）；价格区块内孤品提示（1280×720 首屏可见 AC6、锁定 / 售出仍显示 AC7）；标准品说明区（AC8，S2 数据）。
  - 手机宽度「立即购买」固定底部可见（AC5、NFR-016）；点击立即购买：未登录先登录（T-021 回跳），已登录调用 API-196 进入确认订单页。
  - 文化故事区块（ArchiveContent 字段顺序）；PG-045 条目详情（已下线提示）。
  - 描述中出现「支持七天无理由退货」等文字时，价格区块内仍显示完整的孤品提示（REQ-005-AC9，CHG-004），描述区原样展示、不做语义过滤。
- **涉及模块 / 文件**：`apps/buyer/src/pages/{product,knowledge}`、`components/{gallery,culture-story}`。
- **完成定义（DoD）补充**：
  - [ ] AC5、AC6 按指定宽度 / 窗口截图记录于开发说明

### T-025 商家后台框架、登录页与首页骨架
- **目标**：商家后台应用骨架、登录与首页；建立商家 / 运营后台共用的 `packages/admin-ui`（V1.4，设计澄清 T-005 开发）。
- **关联**：需求 REQ-002（AC1、3、5）、NFR-017 / 接口 API-017、019、020、021、378、395 / 页面 PG-101、PG-104 / 设计 architecture.md V1.6 3.3、第 4 节，coding-standards.md V1.6 3.2
- **实现要点**：
  - **`packages/admin-ui`**（V1.4）：新建 npm 工作区包（`src/{layout,components,styles}`，依赖 shared、vue、element-plus；tsconfig、Vitest project、lint 纳入根配置）；后台布局（顶栏 + 左侧菜单 + 面包屑，菜单由应用传入）、通用「页面不存在」页（从 merchant 现有页面抽出）、后台基础样式；**字数限制输入组件**（按码点计数并显示「已输入 / 上限」，不用 Element Plus `show-word-limit` 的 UTF-16 计数，NFR-017）。不调用业务接口，只通过 props / emits 通信；buyer、desktop 不引用。
  - **字典加载**（V1.4）：与 T-021 相同（`getDicts` → `apply`，失败用本地兜底，开发构建打印 `diffDicts` 差异；取消原因经 `cancelReasonLabel(…, 'back_office')`），写成 admin-ui 或 shared 中可复用的启动函数，T-028 直接调用。
  - 商家后台：引用 admin-ui 的布局与菜单；PG-101 按 API-017 只显示可用登录方式（演示环境只有手机号 + 密码，AC5）；会话过期跳登录页并提示「登录已过期」（AC3）、登录后回到原页面；轮询类请求带 `X-Background-Request: 1`；PG-104 显示店铺名（AC1），待办计数区在 T-045 接入。范围外：申请入驻入口（S3）、冻结提示（S4）。
- **涉及模块 / 文件**：`frontend/packages/admin-ui`（新建）；`frontend/apps/merchant`（router、stores/auth、pages/login、pages/home；layout 与页面不存在页迁到 admin-ui）；根 `vitest.config.ts`、`eslint.config.js`、`frontend/package.json` 工作区（如需）；README 补 admin-ui 说明。
- **完成定义（DoD）补充**：
  - [ ] 1280px 宽度布局正常；会话过期跳转组件测试
  - [ ] admin-ui 组件测试：字数限制输入组件 𠮷 计 1 个字、超出上限截断不拆代理对；布局按传入菜单渲染
  - [ ] merchant 中不再保留 admin-ui 已提供的布局 / 页面不存在页副本；`npm run build` 三个应用通过
  - [ ] 字典加载测试（同 T-021）

### T-026 商品管理与孤品发布 / 编辑页
- **目标**：商家商品列表与孤品发布 / 编辑。
- **关联**：需求 REQ-008（AC1～6）/ 接口 API-070～077、API-393 / 页面 PG-110、PG-111
- **实现要点**：PG-110 状态页签与计数、操作按钮按服务端 `can_xxx` / 禁用原因渲染（锁定时不可下架、已产生订单不可删除）；PG-111 表单：类目属性、实物图上传（≥ 3 张提示）、视频、文字块 / 图片块描述编辑器、承诺勾选、「七天无理由：不支持」只读与提示（AC6）、锁定状态价格只读与提示（AC3）、上架 / 保存草稿。
- **涉及模块 / 文件**：`apps/merchant/src/pages/products`、`components/{uploader,rich-blocks}`。
- **完成定义（DoD）补充**：
  - [ ] 上传组件与描述块编辑器组件测试

### T-027 文化档案列表与编辑 / 版本页
- **目标**：商家查看档案状态、编辑与提交档案、管理版本。
- **关联**：需求 REQ-011（AC1～5）、REQ-012（AC2 商家侧显示驳回原因）/ 接口 API-100～109 / 页面 PG-113、PG-114
- **实现要点**：PG-113 按商品列出档案状态与驳回原因；PG-114 字段顺序与 PG-004 文化故事一致、石品花纹选择（API-109）、参考依据（1～10 条）、配图、承诺勾选、提交 / 撤回 / 放弃确认、版本列表与操作记录（`OperationRecord`）；有修订版本时显示生效版本与修订版本的切换。
- **涉及模块 / 文件**：`apps/merchant/src/pages/archives`。
- **完成定义（DoD）补充**：
  - [ ] 「含需佐证内容 = 是」时参考依据必填的表单测试

### T-028 运营后台框架、登录页与首页骨架
- **目标**：运营后台应用骨架、登录与首页。
- **关联**：需求 REQ-002（AC2、4）/ 接口 API-022～024、379 / 页面 PG-201、PG-202
- **实现要点**：直接引用 `packages/admin-ui` 的布局、页面不存在页与字数限制输入组件，调用 T-025 的字典加载启动函数，不复制（coding-standards V1.6 3.2：同一组件在 merchant 与 ops 出现第二份视为评审问题）；菜单；未登录直接打开深链（如档案审核页）→ 跳登录 → 登录后回到原页（AC4）；会话过期处理同 T-025；PG-202 骨架（待办计数在 T-045 接入）。
- **涉及模块 / 文件**：`frontend/apps/ops`（router、stores/auth、pages/login、pages/home；布局引用 admin-ui）。
- **完成定义（DoD）补充**：
  - [ ] 深链回跳组件测试

### T-029 文化档案审核列表与详情页
- **目标**：运营审核档案。
- **关联**：需求 REQ-012（AC1、2、4）/ 接口 API-110～114 / 页面 PG-210、PG-211
- **实现要点**：PG-210 待审核列表与筛选；PG-211 档案内容、实物图对照、通过 / 驳回（原因必填）/ 下线生效版本（原因必填）、并发「已被处理」提示后刷新、操作记录、生效时延说明（P-14）。范围外：差异高亮（S2 T-084）。
- **涉及模块 / 文件**：`apps/ops/src/pages/archive-review`。
- **完成定义（DoD）补充**：无额外项。

### T-030 通用知识条目列表与编辑页
- **目标**：运营维护通用知识条目。
- **关联**：需求 REQ-013（AC1～4）/ 接口 API-120～126 / 页面 PG-212、PG-213
- **实现要点**：PG-212 列表、分类筛选与检索、状态；PG-213 编辑器（分类、标题、别名、正文、配图、出处 ≥ 1 条且字段按出处类型校验）、保存草稿 / 修订稿、发布（无出处提示 AC2）、下线、删除草稿；已发布条目编辑时提示「发布修订稿前买家仍看到原内容」。
- **涉及模块 / 文件**：`apps/ops/src/pages/knowledge`。
- **完成定义（DoD）补充**：无额外项。

### T-131 测试辅助扩展（测试工具缺口，PRE-10）
- **目标**：按设计澄清 PRE-10 的结论（system.md V1.2 第 7 节；V1.3 设计澄清 RISK-07 ② / CR-T-003 偏差 ⑧ 修订 API-397 / API-404）实现测试辅助能力，使定时 / 绝对时刻 / 保留期类、短信降级类、并发 / 性能类与 REQ-014-AC7 的验收可执行（用户 2026-12-03 决定，评审后新增，编号顺延）。
- **关联**：需求 横切（NFR-013、NFR-018；REQ-001 异常与边界、REQ-002-AC3、REQ-016-AC10、REQ-020 / REQ-030 / REQ-043 绝对时刻类 AC、NFR-009 / NFR-014 保留期、REQ-014-AC7 的可测性）/ 接口 API-404、API-405、API-406、API-397（`clock_at`、`fixtures`）/ 表 — / 页面 —
- **前置事项**：PRE-10 已完成。
- **实现要点**（全部只在 `test` profile 注册，沿用 `X-Test-Support-Token`，system.md 第 1 节）：
  - **API-404 可推进时钟**：`TestSupportClock` 替换 test profile 下注入的 `Clock`：读数 = 真实时间 + 偏移量（流动）或固定时刻（冻结）；只前进；支持推进 / 设到某时刻 / 冻结；`run_jobs`（`DEADLINE_SCAN` 同步执行全部截止扫描直到无到期记录，`RETENTION_CLEANUP` 立即执行保留期清理，T-094 实现清理逻辑前返回空结果）；作用范围与例外按 system.md（外部调用超时 P-13、外部系统时间按真实时间）。截止判定、扫描器、`server_time` 全部经同一 `Clock`。
  - **API-397 扩展**：`clock_at`（整秒、**不早于 `CLOCK_AT_MIN` = `2026-10-01T00:00:00+08:00`**，否则 40001 `field=clock_at`；system.md V1.3 设计澄清 RISK-07 ② / RQ-14 方案 B，原常量 `SEED_LATEST_AT` 废弃，允许早于种子最晚时刻，使 REQ-030-AC4、REQ-020-AC5 / AC7 / AC8 等按 PRD 原日期执行）重置后从指定时刻起步；`fixtures` 夹具机制（按数组顺序执行），首个夹具 `REQ014_SHOP_STORY` 的执行体由 T-055 提供；重置时清除时钟偏移与冻结、短信与通用限流覆盖。
  - **API-397 第 3a 步**（system.md V1.3、database.md V1.4 8.1，CR-T-003 偏差 ⑧）：`dataset=DEMO` 时，种子之后按 `inkstone.storage.root`（T-010）下的实际文件重新计算 `sys_file` 中 `public/demo/` 行的 `sha256` 与 `size_bytes` 并更新（与 `deploy/demo-assets` 一次性任务同口径；重置不删除文件）；任一文件缺失即本步失败，返回 50000 + `data.failed_step = "3a"`，提示先执行 demo-assets。
  - **API-404 时钟回拨**：`set_to` 早于当前时钟读数时返回 **40001 + `errors[0] = {field: "set_to", code: "CLOCK_BACKWARD", …}`**、`data: null`（system.md V1.3 按 api.md 1.4 更正，原写 `data.reason`）。
  - **API-405 模拟短信行为开关**：`MockSmsSender` 发送失败 / 超时等模式（REQ-001 发送失败提示重试、不计当日次数）。
  - **API-406 通用 IP 限流临时调整**：覆盖 T-006 的通用 IP 限流阈值（test 配置值保持 600，TC-235 按 600 验收）；配合请求头 `X-Test-Client-IP`（T-006 的 `ClientIpResolver` 已支持）。
  - **重置参与方与路径判定**（V1.9，api/system.md V1.7 API-397「重置参与方」与第 1 节）：时钟偏移 / 冻结、模拟短信模式、通用限流覆盖及相关缓存经 `TestDataResetListener.onDataReset` 清除（不在 API-397 骨架里直接调用）；下条限流豁免中的「是否测试辅助路径」**复用 T-009 在 `common/web` 的测试辅助路径判定工具**，不得用原始 URI 前缀判断。
  - **测试辅助请求豁免通用 IP 限流**（V1.5，api.md V1.8 1.14、api/system.md V1.5 第 1 节、architecture.md V1.7 6.6 / 13.14，设计澄清 CR-T-006 待确认 1）：在 T-006 的 `GeneralIpRateLimitFilter` 中，**test profile 下、路径以 `/api/v1/test-support/` 开头且带有效 `X-Test-Support-Token`** 的请求不计入、也不受通用 IP 限流（测试机只有一个来源 IP，否则 E2E 并行与频繁重置可能把用于放宽门限的 API-406 也挡在 42901 之外）；令牌判定**复用 `ClientIpResolver` 的同一判定**（把现有私有的有效令牌判断提供为共用方法，只读 `inkstone.test-support.token`、常量时间比较），T-009 / T-131 的测试辅助拦截器、`X-Test-Client-IP` 解析与本豁免三处共用一份，不另读环境变量（coding-standards V1.7 第 11 节）。其余请求照常计数：令牌缺失或不符的 `/test-support/**` 请求（随后得到 404）、dev / demo profile 下的同一路径、**带有效令牌的业务接口**（含带 `X-Test-Client-IP` 的请求，按该头的 IP 计数，TC-235 与并发 / 性能用例口径不变）。
  - **后台空闲超时不新增配置**：按真实参数（2 小时 / 24 小时）验收，用 API-404 推进时钟代替等待（system.md 第 7 节第 5 项）。
  - NFR-002 耗时来源在 T-003（Nginx 访问日志），模拟支付不可用开关在 T-034，均不在本任务。
- **涉及模块 / 文件**：`system/testsupport`、`common/time`（`TestSupportClock`）、`integration/sms/mock`、`common/redis` 限流覆盖、`common/web`（`GeneralIpRateLimitFilter` 豁免、`ClientIpResolver` 令牌判定共用，V1.5）、`integration/storage`（读取文件计算摘要）、`application-test.yml`。
- **完成定义（DoD）补充**：
  - [ ] 每项能力只在 test profile 生效；dev / demo 下路由不存在；缺少或错误的 `X-Test-Support-Token` 被拒
  - [ ] 推进时钟 + `run_jobs=DEADLINE_SCAN` 后，支付超时取消、自动确认收货在同一次调用内完成的集成测试（复用 T-008 模板）
  - [ ] `clock_at` 早于 `CLOCK_AT_MIN`（`2026-10-01T00:00:00+08:00`）返回 40001；`clock_at = 2026-11-20T14:05:30+08:00`（早于种子最晚时刻）被接受（REQ-030-AC4 原日期）
  - [ ] 时钟不能后退：API-404 `set_to` 回拨返回 40001，`errors[0].field = set_to`、`code = CLOCK_BACKWARD`、`data` 为 `null`
  - [ ] API-397 第 3a 步测试：演示文件齐全时 `sys_file` 的 `sha256` / `size_bytes` 与实际文件一致；删除一个演示文件后重置失败且 `data.failed_step = "3a"`
  - [ ] API-397 重置后时钟偏移、短信模式、限流覆盖全部恢复默认
  - [ ] **通用限流豁免**（V1.5）：同一来源 IP 超过门限后（用 API-406 调低门限或连续请求），带有效令牌的 `/api/v1/test-support/**` 请求仍返回 200，且 API-406 仍可调整门限；令牌无效（缺失 / 不符）的 test-support 请求照常计数（未超限 404、超限 42901）；带有效令牌的业务接口照常计数、超限返回 42901（含带 `X-Test-Client-IP` 时按该 IP 计数）；非 test profile 不豁免（过滤器单元测试）
  - [ ] 令牌判定只有一份：`GeneralIpRateLimitFilter`、`ClientIpResolver` 与测试辅助拦截器调用同一判定方法（代码评审检查；该方法对令牌缺失 / 不符 / 正确、配置为空、非 test profile 各有单元测试）
  - [ ] **路径判定统一**（V1.10，CR-T-009 第 2 轮遗留 ①）：`GeneralIpRateLimitFilter`（T-006）的「是否测试辅助路径」改用 `common/web` 的 `TestSupportPaths` 按规范化路径段判定，符合 coding-standards V1.11 7.1「按路径工作的过滤器」，不再用原始 URI 前缀；含 `;` / `%` 的变体不获得限流豁免（单元或集成测试）
  - [ ] **重置闸门计入其他测试辅助请求**（V1.10，CR-T-009 R2-1；**须在 API-404 合入前完成**——同一分支内先于或随 API-404 提交，不得先合入 API-404）：`TestDataResetGateFilter` 只排除 API-397 重置请求本身，其他测试辅助请求（API-398、API-404 `run_jobs = DEADLINE_SCAN` 同步扫描、API-405 / 406 等）计入在途，重置第 1 步等待其结束（仍受 10 秒超时即失败约束）；集成测试：一个进行中的 API-404 同步扫描（或 API-398，用替身阻塞）期间发起重置，重置等待其结束后才清表，超时时第 1 步失败
  - [ ] **真实 Tomcat 路径变体**（V1.10，CR-T-009 R2-3）：继承 `IntegrationTestBase` 体系、`webEnvironment = RANDOM_PORT` 的小集成测试，用原始 HTTP 客户端（不经 MockMvc、不让客户端预先规范化）发送 `;`、`%2D`、`%2F`、双重编码、`..` 等测试辅助路径变体，断言均为 404 且库未被清空、令牌未被绕过；**经 Nginx 的真实链路**由测试工程师在 test 环境执行 TC-238 / TC-239 覆盖（不在本任务）
  - [ ] **重置第 1 步与 API-404 同步扫描**（V1.11，CR-T-133 建议 7；**须在 API-404 合入前完成**，与上条 R2-1 一并处理）：现状是扫描器未自动运行时 `DeadlineScannerResetPause.pauseForReset` 不调用 `stopAndAwait`，第 1 步不等进行中的 API-404 `scanAll()`；且 API-404 通过闸门检查后、拿到 `runLock` 前有窗口，可能与 TRUNCATE 并发。二选一：(a) `pauseForReset` 无论 `isRunning()` 都调用 `stopAndAwait`（`pool == null` 时只等锁），并让 API-404 的 `scanAll()` 拿到锁后再检查 `gate.isResetting()`、是则放弃（返回空结果）；(b) API-404（`run_jobs`）计入在途数，由 `awaitIdle` 等待——闸门判定与计入在同一把锁下完成，无窗口（**推荐**，与 R2-1「其他测试辅助请求计入在途」同一机制）。所选方案写入开发说明；集成测试：替身阻塞的 API-404 `run_jobs = DEADLINE_SCAN` 进行中发起重置，重置等它结束后才清表（超时则第 1 步失败、数据无改动），并覆盖「已通过闸门检查、尚未拿到锁」的时序（(a) 断言放弃、(b) 断言被等待）
  - [ ] **`DeadlineScannerTest` 补两条用例**（V1.11，CR-T-133 建议 8）：线程 A 同步调用 `scanAll()` 阻塞在替身中，调用方在未启动状态 `stopAndAwait(200ms)` 返回 false，放行后再调用返回 true；`runLock.tryLock` 被中断时 `stopAndAwait` 返回 false 且中断标志被恢复

### T-132 common 基础件后续修复：幂等有效期拆分与 Redis 订阅恢复日志（CR-T-006 遗留）
- **目标**：按设计澄清（CR-T-006）修复 T-006 已合入代码的遗留问题：幂等「处理中」占位与首次结果的有效期分开、业务成功后写结果失败时尽力删除占位（CR-T-006 第 1 轮建议 6）；Redis 长时间不可用时监听容器 ERROR 刷屏（第 2 轮问题 15）；同批处理建议 16、18，顺带建议 17。T-006 已完成，按规则新建任务返工、不改 T-006 状态（2026-12-08 评审后新增，编号顺延）。
- **关联**：需求 横切（NFR-013；api.md 1.8 幂等，供 API-148 / 231 / 237 / 271 / 303 使用）/ 设计 api.md V1.8 1.8、api/trade.md V1.5 1.2.1、architecture.md V1.7 3.8 / 3.9.1 / 3.9.4 / 6.3 / 13.14、coding-standards.md V1.7 6-1、7.2 第 5 / 7 条 / 评审 CR-T-006（第 1 轮建议 6；第 2 轮问题 15、建议 16～18）/ 表 — / 页面 —
- **排期要求**：只依赖 T-006（已合入），**须在第一个使用 `IdempotentExecutor` 的接口任务（T-033，API-231）开工前合入**；建议由不在瓶颈前段的后端开发与 T-007 / T-008 一起尽早完成（R-19）。
- **实现要点**：
  - **幂等有效期拆分**（api.md V1.8 1.8、coding-standards V1.7 6-1）：`IdempotencyStore` 的「处理中」占位 **60 秒**、首次结果 **10 分钟**改为两个常量（不再共用一个 TTL）；Redis 实现的 `complete` **只在占位仍存在时写入**（原子条件写，用首次结果替换占位并重新计 10 分钟），占位已过期则不写入，同键重发按新请求执行；Redis 不可用时的跳过实现保持不变。
  - **`IdempotentExecutor` 写结果失败处理**：业务成功之后，结果**序列化放进 `try`**，失败时先 `release` 占位再抛出（→ 50000，记 ERROR）；`complete` 抛出异常（如 Redis 中断）时尽力 `release`、吞掉异常、**照常返回业务结果**；`release` 也失败只记 WARN，由 60 秒过期兜底；业务校验失败删除占位、不缓存错误结果（原有行为保持）。Javadoc 写明两个有效期与失败处理口径。
  - **Redis 订阅登记与恢复**（architecture.md V1.7 3.9.4 第 1～3 条、coding-standards V1.7 7.2 第 7 条，问题 15）：`RedisPushBroadcaster` 后台登记线程每次重试**先静默探测**（经同一连接工厂 `PING`，沿用 2 秒命令超时，失败只记 DEBUG），**探测失败不调用 `addMessageListener`**，按 `inkstone.redis.fallback.retry-interval` 再试；探测成功才登记；应用自身对同一故障只在首次失败记 1 条 WARN、恢复时记 1 条 INFO；不以 `RedisFailover.isDown()` 作为登记条件。`RedisMessageListenerContainer.setRecoveryBackoff(...)` 配置为**指数退避：初始 5 秒、倍数 2、最大间隔 60 秒、不限次数与总时长（永不返回 `STOP`）**；**不得**调低 `org.springframework.data.redis` 相关 logger 级别或用过滤器丢弃其日志。
  - **建议 16**：更正 `RedisPushBroadcaster` 的 Javadoc——容器的失败行为随版本不同（可能在调用线程上阻塞重试，也可能立即失败），因此放在后台线程并由本类统一探测与重试。
  - **建议 18**：`close()` 之后再 `subscribe`（应用关闭期间有 WebSocket 建连）时捕获 `RejectedExecutionException`，记 DEBUG 后忽略（本地登记已生效）。
  - **建议 17（顺带）**：`BizNoGenerator.isOnIndex` 只解析**最后一个** `for key '` 之后、结尾 `'` 之前的索引名，等于 `uniqueIndex` 或以 `.` + `uniqueIndex` 结尾才判为编号冲突（冲突值中含索引名时不再误判）。
  - **范围外**：test-support 请求豁免通用 IP 限流（T-131）；RabbitMQ 连接恢复日志口径（T-007）；技术配置属性登记已由设计澄清完成（architecture.md V1.7 6.5），本任务**不新增 `inkstone.*` 配置属性**（退避参数用常量；确需可配须先走设计澄清）。
- **涉及模块 / 文件**：`common/redis`（`IdempotencyStore`、`RedisIdempotencyStore`、`IdempotentExecutor`、`RedisPushBroadcaster`、监听容器配置所在的 `RedisCapabilitiesConfig`）、`common/id/BizNoGenerator`；对应单元 / 集成测试。
- **完成定义（DoD）补充**：
  - [ ] 占位与结果有效期分开：集成测试读 Redis TTL，占位 TTL ≤ 60 秒、首次结果 TTL ≤ 600 秒且 > 60 秒；占位过期后 `complete` 不写入结果（同键再请求按新请求执行）
  - [ ] 写结果失败时尽力删除占位：结果序列化失败 → 返回 50000 且占位被删除；`complete` 失败（替身抛异常）→ 照常返回业务结果且占位被删除；`release` 也失败 → 只记 WARN、不影响返回（单元测试）
  - [ ] 探测失败期间**不调用** `addMessageListener`（单元测试，替身计数）；探测恢复后恰好登记一次；整个故障期间本类只记 1 条 WARN、恢复 1 条 INFO（日志捕获断言）
  - [ ] 监听容器退避序列为 **5、10、20、40、60、60…** 秒且**永不 `STOP`**（单元测试取足够多项，如 ≥ 20 次）
  - [ ] 已有 **`PushRecoveryIT` 保持通过**（Redis 恢复后经 Redis 发布的消息只收到一次）；T-006 已有的降级与幂等测试全部通过
  - [ ] `close()` 后 `subscribe` 不抛异常（单元测试）；`isOnIndex` 补「冲突值中含索引名」用例
  - [ ] `RedisPushBroadcaster`、`IdempotentExecutor` 的 Javadoc 与 architecture.md V1.7 3.9.4、api.md V1.8 1.8 口径一致

### T-133 common 基础件后续修复 2：Lettuce 重连退避、幂等占位归属、集成测试基类守卫（CR-T-007 / CR-T-008 / CR-T-132 遗留）
- **目标**：一次处理三处横切遗留：(1) Redis 长时间不可用时，把 Lettuce `ConnectionWatchdog` 的重连日志频率压到每分钟至多 1 次（第三方登记例外，architecture.md V1.9 6.3），与 Redis 监听容器（T-132）、RabbitMQ（T-007）同一口径；(2) 幂等「处理中」占位带本请求标识，写首次结果 / 删除占位只作用于本请求自己的占位（CR-T-132 建议 1～3）；(3) 完整上下文集成测试必须继承 `IntegrationTestBase` 体系的 ArchUnit 守卫（CR-T-008 第 2 轮问题 10）。项目经理调度决定：V1.7 另立小任务（编号顺延），V1.8 按选项 A 并入 (2)(3)。
- **关联**：需求 横切（NFR-013；api.md 1.8 幂等，供 API-148 / 231 / 237 / 271 / 303）/ 设计 architecture.md V1.9 3.9.4、6.3、13.16，V1.10 3.9.1、6.6、13.17；api.md V1.9 1.8；api/trade.md V1.6 1.2.1；coding-standards.md V1.9 7.2-5、7.2-8，V1.10 6-1、8.1 / 评审 CR-T-007 第 2 轮上报 ①、CR-T-008 第 2 轮问题 10 与建议 9、CR-T-132 建议 1～3 / 表 — / 页面 —
- **排期要求**：只依赖 T-006（已合入）。**T-034、T-035 的硬前置**（守卫须在注册第一个真实 `DeadlineJob` Bean 之前落地，architecture.md V1.10 13.17）；**T-033 的软前置**（不加依赖边，但须在 T-033 开工前合入，T-033 是第一个使用 `IdempotentExecutor` 的接口任务，R-19）。
- **实现要点**：
  - **Lettuce 重连退避**（约 0.2 人天，architecture.md V1.9 3.9.4、coding-standards V1.9 7.2-8）：在 `common/redis` 的配置类中声明 `ClientResourcesBuilderCustomizer`，把 `reconnectDelay` 设为指数退避 **5、10、20、40、60、60… 秒（上限 60 秒，永不停止）**；`Delay.exponential` 无法精确得到该序列时写自定义 `Delay`。不自建 `ClientResources` 或连接工厂；`ClientOptions.autoReconnect` 保持 `true`；**禁止**调低 `io.lettuce.core` 相关 logger 级别或用过滤器丢弃其日志。代价按设计接受：Redis 恢复后最长约 60 秒才重连，切回降级最多晚约 1 分钟；`RedisDownIT` / `PushRecoveryIT` 等恢复等待时间按需放宽（开发说明写明对 `verify` 耗时的影响）。不新增 `inkstone.*` 配置属性（退避参数用常量）。
  - **幂等占位带 token**（约 0.3 人天，api.md V1.9 1.8、architecture.md V1.10 3.9.1、coding-standards V1.10 6-1，CR-T-132 建议 3）：「处理中」占位值改为 `P` + 本请求 UUID，`claim` 返回 token；`complete(key, token, json)` 用 Lua **比较后替换**（键值仍是本请求占位才写首次结果并重新计 10 分钟），`release(key, token)` 用 Lua **比较后删除**；进程内降级 / 跳过实现忽略 token。改动限于 `common/redis` 内部，`IdempotentExecutor.execute` 签名与对外行为不变。
  - **`releaseQuietly` 与 Javadoc**（约 0.05 人天，CR-T-132 建议 1、2）：业务失败分支删占位改用 `releaseQuietly`——删除失败只记 WARN，**原业务异常照常抛出**（错误码不变）；`IdempotentExecutor` Javadoc 写明两类写结果失败路径：Redis 中断时由故障切换转为跳过实现、静默不写不删；故障切换不吸收的异常（如命令执行错误）→ WARN + 尽力删除；两种情况都由 60 秒过期兜底。
  - **完整上下文集成测试基类 ArchUnit 守卫**（约 0.1 人天，coding-standards V1.10 8.1、architecture.md V1.10 6.6）：`architecture/` 下**单独一个测试类**（如 `IntegrationTestBaseArchTest`），`ImportOption.OnlyIncludeTests` 导入 `com.inkstone` 测试类，不改现有 `ArchitectureArchTest` 的 `DoNotIncludeTests`；规则：被 `@SpringBootTest` 标注的类（**直接标注、经元注解、或经继承**，沿父类链检查）必须 `isAssignableTo(IntegrationTestBase.class)`；排除 `com.inkstone.architecture.fixture..`，切片测试（`@WebMvcTest` 等）不命中，若实现方式会把它们算入须显式排除；违规信息写出类名与「改为继承 `IntegrationTestBase` 或 `DeadlineScanIntegrationTestBase`」。
  - **顺带（CR-T-008 第 2 轮建议 9）**：`DeadlineScanIntegrationTestBase` Javadoc 中「同一截止时刻 101 条」用例位置由 `DeadlineScanTemplateIT` 更正为 `DeadlineScannerManualRunIT`。
  - **顺带（CR-T-009 第 2 轮 R2-2，V1.10，约 0.1 人天）**：`OutboxRelay` / `DeadlineScanner` 的 `stopAndAwait` 超时返回时 `executor` 已置空、旧线程可能仍在运行，API-397 第 7 步 `resume` 再 `start()` 会出现两个工作线程（投递器 `runCycle` 无本地锁，`while (relayBatch() == BATCH_SIZE)` 不检查中断）。二选一或同时做：投递 / 扫描循环在批与批之间检查中断并退出；或保留对旧线程（executor）的引用，旧线程未结束前 `start()` 拒绝再启动（记 WARN 并由调用方按失败处理）。
- **涉及模块 / 文件**：`common/redis`（配置类、`IdempotencyStore` 及其 Redis / 降级实现、Lua 脚本、`IdempotentExecutor`）；`backend/src/test/java/com/inkstone/architecture/`（守卫规则类与 `fixture` 样例）；`support/DeadlineScanIntegrationTestBase`（Javadoc）；`RedisDownIT`、幂等相关单元 / 集成测试。
- **完成定义（DoD）补充**：
  - [ ] Lettuce：`Delay` 序列单元测试——前 6 次为 5、10、20、40、60、60 秒，第 100 次仍为 60 秒（永不停止）；测试或代码评审确认生效的 `ClientResources` 来自 Boot 自动配置并应用了该定制器（不是自建实例）
  - [ ] **收紧 `RedisDownIT` 日志断言**：`ConnectionWatchdog` WARN 条数 ≤ ⌈停机秒数 / 60⌉ + 4；T-006 / T-132 / T-007 已有的降级、恢复、健康检查与日志断言全部通过（含 `PushRecoveryIT`）；未调低 `io.lettuce.core` 日志级别、未增加日志过滤（代码评审检查）
  - [ ] **幂等占位归属（真实 Redis 集成测试）**：A 占位并使其过期（沿用 `placeholderAndResultTtls` 的 50 毫秒写法）→ B 占位 → A `complete` 后键仍是 B 的占位、B 随后 `complete` 成功写入首次结果；A `release` 后 B 的占位仍在；占位值以 `P` 开头，两次 `claim` 的 token 不同
  - [ ] **`releaseQuietly`（单元测试）**：业务异常且删除占位抛异常 → 抛出的仍是原业务异常（错误码不变）、记 1 条 WARN；已有的序列化失败 / `complete` 失败用例改为断言删除的是本请求 token；`IdempotentExecutor` Javadoc 与 coding-standards V1.10 6-1 口径一致
  - [ ] **ArchUnit 守卫**：`fixture` 下另写 `@SpringBootTest` 的违规样例（单独导入断言规则失败、信息含类名与改法）与继承 `IntegrationTestBase` 的合规样例各一个；现有全部测试类通过该规则
  - [ ] `DeadlineScanIntegrationTestBase` Javadoc 指向 `DeadlineScannerManualRunIT`（建议 9）
  - [ ] **R2-2**（V1.10）：模拟一个批次在停止等待期间不结束（替身阻塞）→ `stopAndAwait` 超时 → 再 `start()`：任一时刻只有一个投递 / 扫描工作线程在跑（或 `start()` 被拒绝），旧线程结束后可正常启动；循环检查中断时，中断后不再取下一批（单元测试）

### 4.2 Sprint 1A-2 交易链路

### T-031 确认订单与提交订单（立即购买）
- **目标**：孤品立即购买：确认订单会话、提交订单与孤品锁定；G-3 防超卖的核心。
- **关联**：需求 REQ-026（AC1～7；AC8 标准品随 S2 数据验证）、REQ-010（AC1、5、6、7、8）、NFR-004（孤品场景）/ 接口 API-196、API-197 / 表 trd_checkout、trd_order、trd_order_item、acc_buyer、prd_product / 页面 —（PG-011 由 T-041 实现）
- **实现要点**：
  - API-196：创建确认订单令牌（有效期 = P-01）、商品与价格快照、默认地址；孤品返回需要七天无理由确认。
  - API-197 **校验顺序按 trade.md**（A2-Q1：孤品七天无理由确认先于地址与库存校验，未勾选时不锁库存、不计 P-09，AC5、AC7）；**全局加锁顺序**：令牌 → 买家（`FOR UPDATE` 后计 P-09 待支付数，AC6、AC8）→ 商品条件锁定（T-015，AC1、AC7）；令牌已提交直接返回原订单（AC5）；价格变化返回当前价格（REQ-026-AC2）；`shop_notes[].shop_id` 不属于令牌返回 40001（TL-B17）。
  - 订单：订单号（T-006）、`pay_deadline = now + P-01`、地址快照（REQ-003-AC3、REQ-026-AC4）、订单商品快照（类目属性、单价、七天无理由确认记录与时刻，REQ-030-AC4）；再次进入确认页勾选框不预选（AC6）。
  - 范围外：购物车来源与拆单（S2 T-070）、标准品库存扣减（S2 T-064）。
- **涉及模块 / 文件**：`trade/`。
- **完成定义（DoD）补充**：
  - [ ] **并发集成测试 `@Tag("concurrency")`**：同一孤品 100 个不同买家并发下单恰好 1 笔成功，10 轮（REQ-010-AC7、NFR-004、8.3-7）；同一买家两张确认页并发提交受 P-09 约束（AC8）
  - [ ] `trade` domain 与 service 行覆盖 ≥ 85%、分支 ≥ 75%
  - [ ] 未勾选确认时 `verifyNoInteractions` 库存服务

### T-032 买家订单列表、计数与详情
- **目标**：买家查看订单。
- **关联**：需求 REQ-030（AC1、3、4；AC2 物流轨迹 1B）、REQ-003-AC3、REQ-026-AC4 / 接口 API-198～200 / 表 trd_order、trd_order_item / 页面 —（PG-020、PG-021 由 T-042 实现）
- **实现要点**：状态页签与计数；`OrderSummary`、`OrderDetail`（买家视图）、`BuyerOrderActions`（`can_cancel`、`can_confirm_receipt`、禁用原因）；`trade.OrderViewContributor` 端口汇集 payment / fulfillment / settlement 的字段（各模块在其任务中实现）；他人订单返回「订单不存在」（AC3，NFR-007）；取消原因与取消时间、七天无理由确认记录（AC4）展示字段。
- **涉及模块 / 文件**：`trade/`。
- **完成定义（DoD）补充**：
  - [ ] 订单越权读测试；地址修改后订单快照不变（REQ-003-AC3）

### T-033 收银台与模拟支付（含支付成功主流程）
- **目标**：收银台、发起模拟支付、收银台内弹层「成功 / 失败」、支付成功处理主流程。
- **排期要求**（V1.8）：硬依赖 T-132（已完成）；**T-133 为软依赖，须在本任务开工前合入**（本任务是第一个使用 `IdempotentExecutor` 的接口任务，幂等占位归属须先落地，R-19）。
- **关联**：需求 REQ-028（AC1、2、5、9）/ 接口 API-230～233 / 表 pay_payment、pay_payment_order、pay_notify、trd_order、prd_product / 页面 —（PG-012、PG-013 由 T-041 实现）
- **实现要点**：
  - `integration/payment`：`PaymentChannelPort` + `MockPaymentChannel`（通道侧状态存 Redis，生成与真实通知同结构的通知，走同一个通知处理入口；architecture 3.4）。
  - API-230 收银台（应付金额、截止时刻、`server_time`、可用渠道、「演示环境，不会产生真实扣款」AC5）；API-231 发起支付（生成支付单与关联，重复发起的有效支付单规则按 payment.md，AC9）；API-232 模拟结果：失败 → 订单仍待支付（AC2）；**截止时刻起点「成功」按已到期拒绝（19410，TL-B06 / B07）**；API-233 结果查询。
  - **支付结果统一处理（主流程）**：验签 → 无锁读支付单与 `pay_payment_order` 取订单 ID → 按 ID 升序锁订单 → 锁支付单 → 查重 → 判定 → 插入通知行；订单 → 待发货、孤品 → 已售出（T-015）、记录支付时间与**支付时佣金比例快照**（REQ-036-AC1 依据）（architecture 3.8、5.1）。异常分支在 T-034。
- **涉及模块 / 文件**：`payment/`、`integration/payment`。
- **完成定义（DoD）补充**：
  - [ ] 发起新支付与支付通知并发无死锁（8.3-8 并发与死锁）
  - [ ] `payment` domain 与 service 行覆盖 ≥ 85%、分支 ≥ 75%

### T-034 支付结果异常分支与异常款项退回
- **目标**：重复通知、晚到、金额不一致、重复付款的处理，异常款项退回单与原路退回执行。
- **关联**：需求 REQ-028（AC3、4、6、7、8）/ 接口 API-401、API-402（仅 test）/ 表 pay_notify、pay_return_back、pay_refund、sys_outbox_event / 页面 —
- **实现要点**：
  - 统一处理的异常分支（REQ-028 规则 6～8）：同一「渠道 + 渠道交易号」重复 → **不落库、只记日志**，订单与流水不变（AC4，TL-A04）；订单已取消后到账（AC3）、支付单失效后到账、重复付款（AC7）、金额不一致（AC6）→ 生成异常款项退回单（TH），订单状态不变。
  - 退回执行：插入 `pay_refund`（插入时生成 TK、重试沿用，TL-A07）并在同一事务写 `refund.requested` 事件（载荷按 payment.md 4.4）；payment 消费者调用通道退款（幂等）；结果回写退回单（退回中 / 已退回 / 退回失败，AC8）；**退款补偿扫描**（无处理中请求或超过 1 分钟无结果 → 重发或主动查询，architecture 3.5）。
  - `payment.RefundResultListener` 端口（异常退回由 payment 内实现；售后退款 S2 由 aftersale 实现）。
  - API-401 注入支付通知、API-402 模拟通道行为开关（退款失败、取消前确认超时等），仅 test profile；**增加 `mock_create_mode`（`NORMAL` / `UNAVAILABLE`）**：`UNAVAILABLE` 时模拟通道 `create` 立即失败，API-231 选择模拟支付返回 19501「支付通道暂不可用，请稍后重试」，不写入任何数据（payment.md 第 7 节、API-231 第 5 步，PRE-10）；**API-401 重复注入**时响应 `handle_result=DUPLICATE` + `original_handle_result`（仅响应取值，不落库，payment.md 6.1 第 2a 步）。
- **涉及模块 / 文件**：`payment/`（含 consumer）、`scheduler` 注册。
- **完成定义（DoD）补充**：
  - [ ] coding-standards 8.3-9 全部支付通知场景；重复投递 `refund.requested` 只调用一次通道（8.3-12）
  - [ ] **重置参与方**（V1.9，api/system.md V1.7 API-397）：API-401 / API-402 的模拟支付通道开关（含 `mock_create_mode`）与通道侧状态经 `TestDataResetListener.onDataReset` 恢复默认（集成测试：改开关 → 重置 → 恢复默认）
  - [ ] **退款补偿扫描**按截止扫描任务口径（V1.7，0.2 通用 DoD）：键集 `findDue`（无合适时间列时只按 `id`）、继承 `DeadlineScanIntegrationTestBase`、101 条跨批不重不漏集成测试
  - [ ] **首个消费任务要求**（V1.6，architecture.md V1.8 3.9.3、coding-standards V1.8 7.3-5 / 7.3-9；本任务预计是 T-034 / T-048 / T-091 中最先开工者，若不是则由先开工者承接、本任务复用）：`application.yml` 显式写 `spring.rabbitmq.listener.simple.acknowledge-mode: auto`；集成测试「监听方法抛异常 → 重投 → 超过 `delivery-limit` 进入对应 `.dlq`」；消费者用 `@RabbitListener` + Boot 自动配置的 `simple` 工厂，事务在监听方法内提交，不开容器事务 / 内存重试、不设 `default-requeue-rejected=false`，可预期的「已处理」正常返回

### T-035 买家取消与支付超时自动取消（含 CHG-002 取消原因）
- **目标**：买家取消（原因必选）与支付超时自动取消，含取消前向支付通道确认。
- **关联**：需求 REQ-029（AC1～7）、REQ-010（AC2、3）；CHG-002 变更项 2 / 接口 API-201；支付超时扫描 / 表 trd_order、pay_payment、prd_product / 页面 —（PG-021-L1 由 T-042 实现）
- **实现要点**：
  - API-201 **校验顺序**：参数（原因只接受买家 3 项编码；缺失、空值、系统原因编码、任意字符串均返回 **18001**，AC6、AC7）→ 归属 → 订单状态 → 幂等 → 向支付通道确认 / 关闭支付单 → 释放孤品（CHG-002 要点 2-3）；已支付订单不可取消（AC3）。
  - `trade.OrderPaymentGuard` 由 payment 实现：取消前向通道确认，已付 → 按支付成功处理（AC4）；未付 → 关闭支付单并使其失效；确认失败 / 超时 → 按 payment.md 规定处理（AC5）；外部调用在事务外、再开短事务复核（TL-A02）。
  - 支付超时扫描（T-008 框架）：「待支付」且 `pay_deadline ≤ now` → 系统取消，原因 `SYSTEM_TIMEOUT`（AC2、REQ-010-AC2）；取消后孤品回到在售（REQ-010-AC3）。系统取消原因编码由内部调用传入，不经买家接口。
  - `OrderLifecycleListener.onClosed`（settlement 实现，1A 无结算记录时为空操作）。
- **涉及模块 / 文件**：`trade/`、`payment/`（guard 实现）、`scheduler` 注册。
- **完成定义（DoD）补充**：
  - [ ] **8.3-6**：四种非法原因都返回 18001，且 `verifyNoInteractions(支付通道端口)`、库存不变、订单仍待支付
  - [ ] **8.3-8**：截止前 1 秒取消有效、截止当刻起按到期；**超时取消与支付通知并发**结果只能是「已支付」或「已取消 + 异常款项退回」，无死锁（`@Tag("concurrency")`）
  - [ ] **支付超时扫描**按截止扫描任务口径（V1.7，0.2 通用 DoD）：`findDue` 按 `pay_deadline, id` 键集续批、继承 `DeadlineScanIntegrationTestBase`、同一 `pay_deadline` 101 条跨批不重不漏集成测试

### T-036 退款异常（运营）：列表、详情与重新发起
- **目标**：运营查看退回失败的异常款项并重新发起原路退回。
- **关联**：需求 REQ-028（AC8，规则 11）、NFR-014（退款重试留痕）/ 接口 API-235～237 / 表 pay_return_back、pay_refund、sys_operation_log / 页面 —（PG-233 由 T-044 实现）
- **实现要点**：按 architecture 3.3 / 13.4 第 8 条，接口编号属 G08 但**由 aftersale 模块实现**（本任务建立 aftersale 模块骨架），退回单经 payment service 读写；1A 只有「异常款项退回」类型（售后退款 S2 T-077、沙箱 S4 T-128）；重新发起沿用 TK（TL-A07）；操作日志。
- **涉及模块 / 文件**：`aftersale/`（controller、service 骨架）、`payment/service`。
- **完成定义（DoD）补充**：
  - [ ] ArchUnit：aftersale → payment 依赖方向正确

### T-037 商家订单管理、发货与修改物流
- **目标**：商家查看本店订单、发货（录入快递公司与运单号）、修改物流信息。
- **关联**：需求 REQ-031（AC1、2、4、5；AC3 售后阻止发货与 AC6 属 S2）、NFR-008 / 接口 API-250～254 / 表 ful_shipment、trd_order、sys_operation_log / 页面 —（PG-120、PG-121 由 T-043 实现）
- **实现要点**：
  - API-250 / 251 列表与计数（含待发货角标、取消原因展示）；API-252 详情（商家视图脱敏：手机号除发货场景外「138****0001」AC5；完整地址只在待发货 / 已发货展示，NFR-008）。
  - API-253 发货：快递公司枚举（含「其他」+ 名称）、运单号格式校验（AC2）、`fulfillment.ShipmentGuard` 端口（有进行中售后不能发货，S2 由 aftersale 实现，1A 默认放行）、订单锁 → 已发货、`auto_confirm_at = now + P-02`、写事件（消费者在 S2 T-091）。
  - API-254 改物流：记录原运单号与修改时间（AC4）、自动确认计时不重置；已确认收货不能改（20xxx）。
  - 实现 `OrderViewContributor` 的 `shipment` 字段。
  - API-252 详情**只经 `OrderDetail.of(view, …)` 组装**（`@ViewShaped`，coding-standards V1.4 6-13；视图取 `MERCHANT_FULL` / `MERCHANT_MASKED`，收货信息由工厂按视图脱敏）；**后台视图必须提供 `buyer`（`{nickname, phone_masked}`）与 `operation_records`**——传 `null` 会使 `buyer` 字段消失、`operation_records` 抛 NPE，建议在工厂中补 `requireNonNull`（CR-T-004 建议 13）。
- **涉及模块 / 文件**：`fulfillment/`；`trade/dto/OrderDetail.java`（如补 `requireNonNull`）。
- **完成定义（DoD）补充**：
  - [ ] 他店订单越权读写测试；各场景手机号 / 地址脱敏测试（8.3-11）
  - [ ] API-252 序列化测试：`MERCHANT_FULL` / `MERCHANT_MASKED` 两种视图都含 `buyer` 与 `operation_records`，`settlement` 无记录时输出 `null`

### T-038 确认收货（手动 / 自动）
- **目标**：买家确认收货与超时自动确认收货；**完成订单统一为一个方法**（CHG-004 项 14）。
- **关联**：需求 REQ-033（AC1、2、5；AC5 为 CHG-004；AC3、4 售后暂停属 S2 T-077）/ 接口 API-202；自动确认扫描 / 表 trd_order / 页面 —（PG-021-L2 由 T-042 实现）
- **实现要点**（以 trade.md V1.2 第 6 节、API-202，fulfillment.md V1.2 第 6 节，architecture.md V1.4 3.2 / 3.5 为准）：
  - **`TradeOrderService.completeReceipt(orderId, CompleteMethod method)`**（trade）是「已发货 → 已完成」的唯一入口：锁订单 → 条件更新 `WHERE id=? AND status='SHIPPED' AND auto_confirm_paused_at IS NULL`（`AUTO_CONFIRMED` 时再加 `AND auto_confirm_at <= now`）→ 写 `completed_at`、`complete_method`、`aftersale_deadline = completed_at + 当前 P-03` → 同一事务同步调用 `trade.OrderLifecycleListener.onCompleted`（T-039 实现）→ 按完成方式发布事件（`BUYER_CONFIRMED` → `order.confirmed`；`AUTO_CONFIRMED` → `order.auto_confirmed`）。
  - **API-202 校验顺序**：归属（18404）→ 无锁预检（已完成 → 18413，`data.complete_method`；非已发货 → 18409；已暂停 → 18010）→ 事务：锁订单 → 锁内复核暂停（18010）→ **`Clock.now() >= auto_confirm_at` 时按 `AUTO_CONFIRMED` 完成，否则按 `BUYER_CONFIRMED`** → 影响 0 行按锁内复核返回；响应 `complete_method` 取实际完成方式（AC1、AC5）。截止后由买家触发的完成按「系统自动确认」：发 `order.auto_confirmed`、不发 `order.confirmed`，操作日志 `ORDER_CONFIRM`，操作人「系统」，说明「截止后由买家操作触发」。
  - **自动确认扫描**（fulfillment，T-008 框架）只无锁取到期订单 ID，逐条在独立事务中调用 `completeReceipt(orderId, AUTO_CONFIRMED)`（AC2）。
  - **自动确认暂停 / 恢复不在本任务**（属 S2 T-077）：本任务只实现完成订单与到期扫描，不实现暂停 / 恢复。承担方已由设计澄清统一（R-16 已关闭）：暂停 / 恢复是 trade 的 `TradeOrderService.pauseAutoConfirm / resumeAutoConfirm`，由 aftersale 直接调用（trade.md V1.2 第 6 节、architecture.md V1.4 3.2）；fulfillment 不提供暂停 / 恢复方法。本任务的条件更新已带 `auto_confirm_paused_at IS NULL`，T-077 无需改动 `completeReceipt`。
- **涉及模块 / 文件**：`trade/`（`TradeOrderService.completeReceipt`、API-202）、`fulfillment/`（自动确认扫描）、`scheduler` 注册。
- **完成定义（DoD）补充**：
  - [ ] **4 个并发 / 截止集成测试**（`@Tag("concurrency")`，时间取注入的 `Clock`，CHG-004 4.3）：① 截止前 1 秒手动确认 → `BUYER_CONFIRMED`；② 截止时刻手动确认 → `AUTO_CONFIRMED`；③ 扫描先完成后手动确认 → 18413 + `data.complete_method = AUTO_CONFIRMED`；④ 手动与扫描并发 → 只完成一次、结算记录 1 条（与 T-039 唯一约束配合）
  - [ ] 截止后由买家触发时只发 `order.auto_confirmed`、不发 `order.confirmed` 的事件断言
  - [ ] ArchUnit：fulfillment → trade 依赖方向正确，trade 不调用 fulfillment
  - [ ] **自动确认扫描**按截止扫描任务口径（V1.7，0.2 通用 DoD）：`findDue` 按 `auto_confirm_at, id` 键集续批（排除已暂停）、继承 `DeadlineScanIntegrationTestBase`、同一 `auto_confirm_at` 101 条跨批不重不漏集成测试

### T-039 结算记录生成与运营结算台账
- **目标**：订单完成时生成结算记录，运营查看台账与汇总。
- **关联**：需求 REQ-036（AC1～5）、NFR-015 / 接口 API-300、301、302、305 / 表 stl_record / 页面 —（PG-230、PG-231 由 T-044 实现）
- **实现要点**：
  - settlement 实现 `OrderLifecycleListener`：`onCompleted` 同步生成记录（结算基数 = 实付 − 完成时已退款、支付时佣金比例、佣金四舍五入到分、商家应得、`settleable_at` 按 settlement.md），订单 ID 唯一约束兜底（AC3）；`onClosed` 记录转「已取消」（1A 不会出现，保留实现）。
  - API-300 列表（按店铺 / 状态 / 时间筛选，AC4）、API-301 汇总（1A 只有台账汇总；按状态、平台代收 S2）、API-302 详情（调整明细、批次 S2）、API-305 店铺选项；无新增 / 删除 / 改金额入口（AC5）；汇总 = 明细之和。
  - 实现 `OrderViewContributor` 的 `settlement` 字段。
- **涉及模块 / 文件**：`settlement/`。
- **完成定义（DoD）补充**：
  - [ ] **REQ-036-AC3 并发集成测试**：手动与自动确认同时触发只有 1 条记录；333.33 × 5% 用例（AC2）
  - [ ] 任意筛选条件下汇总 = 明细之和的测试（NFR-015）

### T-040 商家 / 运营首页待办接口
- **目标**：商家与运营后台首页的概况与待办计数。
- **关联**：需求 REQ-002（AC1）；UQ-03 / 接口 API-378、API-379 / 表 —（各模块计数）/ 页面 —（PG-104、PG-202 由 T-045 接入）
- **实现要点**：`DashboardContributor` 端口（architecture 3.2 只读端口）由各模块实现：1A 商家端 = 店铺概况、待发货（fulfillment）、已驳回档案（culture）；运营端 = 待审核档案（culture）、退款异常（aftersale）。售后、未读消息、可结算、待审核入驻、冻结说明在后续迭代各自补充 contributor。
- **涉及模块 / 文件**：`message/`（dashboard 聚合，按 architecture 3.3）、各模块 contributor。
- **完成定义（DoD）补充**：
  - [ ] 计数只统计本店（商家端）的测试

### T-041 确认订单页、收银台与支付结果页
- **目标**：孤品下单与模拟支付的买家页面，满足 G-4（≤ 3 次页面跳转）与 G-1 第 3～7 步。
- **关联**：需求 REQ-026（AC1～8）、REQ-028（AC1、2、5）、REQ-010（AC1、5、6）、G-4、NFR-016 / 接口 API-196、197、230～233 / 页面 PG-011、PG-012、PG-013
- **实现要点**：
  - PG-011：默认地址已选中、无地址时展开新增表单（AC3，复用 T-022）、孤品七天无理由勾选框默认未勾选（AC5、AC6）、未勾选提交提示、价格变化提示与确认（AC2）、提交防重（按钮锁定 + `checkout_token`，REQ-010-AC5；API-197 不用 `Idempotency-Key`，api.md V1.7 1.8，V1.4 更正）、错误码提示（已被拍下 AC1、待支付上限 AC6）。
  - PG-012：应付金额、基于 `server_time` 的倒计时、支付方式「模拟支付」、**收银台内弹层**「模拟支付成功 / 失败」（不跳页，REQ-028 规则 3）、演示提示（AC5）、截止后支付按钮不可用；发起支付（API-231）**每次点击支付方式生成一个 `Idempotency-Key`**，封装函数键为必填参数，上次请求以 `is_network_error` 或 40902 结束时的重发沿用同一个键（api.md V1.7 1.8）。
  - PG-013：「支付成功」与「查看订单」。
  - 360px 下「提交订单」「支付」按钮不被遮挡（NFR-016）。
- **涉及模块 / 文件**：`apps/buyer/src/pages/{checkout,cashier,pay-result}`。
- **完成定义（DoD）补充**：
  - [ ] 从详情页到「支付成功」页面跳转次数 ≤ 3（开发说明附录屏或路由记录，G-4）
  - [ ] `Idempotency-Key` 组件测试（V1.4）：每次点击支付方式生成新键；网络错误 / 40902 后重发沿用同一键；提交订单请求不带该头

### T-042 我的订单与订单详情（取消、确认收货）
- **目标**：买家订单列表与详情，取消订单与确认收货交互。
- **关联**：需求 REQ-030（AC1～4；AC2 物流轨迹部分在 T-059）、REQ-029（AC1、3、6）、REQ-033（AC1）/ 接口 API-198～202 / 页面 PG-020、PG-021、PG-021-L1、PG-021-L2
- **实现要点**：PG-020 状态页签与计数、订单卡片操作（去支付、取消、确认收货）；PG-021 状态、倒计时、收货地址快照、七天无理由确认记录（AC4）、取消原因与时间、发货信息与自动确认剩余时间、异常款项退回状态（ux-spec 5.7.3）、按 `BuyerOrderActions` 渲染按钮；PG-021-L1 原因三选一必选、默认不选、未选提示「请选择取消原因」（AC6）；PG-021-L2 二次确认；**确认收货返回 `complete_method = AUTO_CONFIRMED`，或返回 18413 且 `data.complete_method = AUTO_CONFIRMED` 时，都提示「订单已自动确认收货」并刷新**（REQ-033-AC5，CHG-004 项 14）；他人订单显示「订单不存在」（AC3）。
- **涉及模块 / 文件**：`apps/buyer/src/pages/orders`。
- **完成定义（DoD）补充**：
  - [ ] 取消弹层未选原因的组件测试
  - [ ] 确认收货两种自动确认返回（成功 + `AUTO_CONFIRMED`、18413）显示同一提示的组件测试

### T-043 商家订单管理、订单详情与发货
- **目标**：商家处理订单与发货（G-1 第 8～12 步）。
- **关联**：需求 REQ-031（AC1、2、4、5）/ 接口 API-250～254 / 页面 PG-120、PG-121
- **实现要点**：PG-120 状态页签与待发货计数、订单列表；PG-121 详情（脱敏规则以服务端返回为准、七天无理由确认记录）、发货表单（快递公司下拉含「顺丰速运」、运单号格式提示 AC2）、修改物流与修改记录（AC4）。
- **涉及模块 / 文件**：`apps/merchant/src/pages/orders`。
- **完成定义（DoD）补充**：无额外项。

### T-044 运营结算台账、结算详情与退款异常页
- **目标**：运营查看结算台账（G-1 第 16 步）与处理退款异常。
- **关联**：需求 REQ-036（AC4、5）、REQ-028（AC8）/ 接口 API-300、301、302、305、235～237 / 页面 PG-230、PG-231、PG-233
- **实现要点**：PG-230 列表、店铺筛选、汇总、醒目提示「仅记账，不发生真实打款」、无新增 / 删除 / 改金额入口（AC5）；PG-231 详情；PG-233 退款异常列表、详情、重新发起（二次确认；API-237 封装函数 `Idempotency-Key` 为必填，用户首次提交时生成，`is_network_error` 或 40902 后再次提交沿用同一键，成功或业务校验失败后生成新键，api.md V1.7 1.8）。范围外：可结算流转、执行结算、批次（S2 T-082）。
- **涉及模块 / 文件**：`apps/ops/src/pages/{settlement,refund-exceptions}`。
- **完成定义（DoD）补充**：
  - [ ] 重新发起的 `Idempotency-Key` 组件测试（V1.4）：网络错误 / 40902 后沿用同一键，成功或业务失败后换新键

### T-045 商家 / 运营首页待办接入
- **目标**：首页待办计数与跳转。
- **关联**：需求 REQ-002（AC1）/ 接口 API-378、API-379 / 页面 PG-104、PG-202
- **实现要点**：待办卡片与跳转目标（待发货 → PG-120、已驳回档案 → PG-113、待审核档案 → PG-210、退款异常 → PG-233）；轮询带 `X-Background-Request: 1`。
- **涉及模块 / 文件**：`apps/merchant/src/pages/home`、`apps/ops/src/pages/home`。
- **完成定义（DoD）补充**：无额外项。

### 4.3 Sprint 1A 验收口径
- **G-3**：T-031 并发集成测试（服务端）+ 测试工程师按 NFR-004 在 test 环境执行 10 轮（孤品场景；标准品场景随 S2）。
- **G-4**：T-041 路由记录 + 测试工程师 E2E。
- **G-1 前置**：1A 结束时 G-1 第 3～16 步应能在 test 环境走通（第 1～2 步与第 13 步的物流轨迹随 1B）。
- 1A 不验收的部分（随 1B）：REQ-030-AC2 中的物流轨迹、REQ-012-AC4 / REQ-013-AC3 中「导购不再引用 / 引用原内容」。

---

## 5. 任务要点（Sprint 1B～4，简写；规划到该迭代时再细化）
> 关联需求、接口 / 表 / 页面、依赖、估算见第 2 节总表；DoD 均含 0.2 节通用项。下表只写实现要点与补充 DoD，进入该迭代前（「规划下一迭代」）按第 4 节格式细化。

### 5.1 Sprint 1B — AI 导购 + 物流
| 编号 | 实现要点 | 补充 DoD |
|---|---|---|
| T-046 | **A-34 技术验证，在 1A 期间与 1A 并行**（前置 PRE-01、PRE-03）：用百炼 qwen-flash 意图 + qwen-plus 流式 + text-embedding-v4 打通「种子档案 / 条目切片 → 混合检索 → 带 `[S1]` 编号的数据块生成 → 服务端组装来源」最小链路；与测试工程师用 `tests/guide-eval` 评测集试跑（G-2 口径、REQ-019-AC6 / REQ-021-AC4 词表），记录模型参数、温度、延迟、费用；输出验证报告（存 `docs/05-dev/`，结论供 T-047～T-055 采用）。**代码只作原型，不合入 develop**（用户 2026-12-03 确认），本任务不走代码评审，由技术负责人审阅验证报告 | 验证报告含：编造处数、有据题通过率、首段与完整回答延迟、单题费用估算；明确提示词与检索参数的初值 |
| T-047 | `ChatModelPort`（complete JSON、stream）、`EmbeddingPort`；`OpenAiCompatibleChatModel` / `Embedding`（base-url、model、api-key、超时、单价配置）；测试用 `FakeChatModel`（按脚本返回）；`gd_llm_call` 每次调用留痕（DECIMAL(12,6) 费用：按单价计算后**按 6 位小数保存，不按 2 位 `setScale`**；出参如需返回用 `@DecimalScale(6)`，api.md V1.6 1.7、coding-standards V1.4 6-8）；当月费用汇总（Redis 缓存 60 秒）供 P-18 判断 | 模型不可用 / 超时返回 15501 类结果；Fake 可编排流式分段与异常 |
| T-048 | 实现 `CultureContentListener`；档案版本按字段切片、条目修订按段落合并 ≤ 500 字；同事务写 `kb.chunks.created`，knowledge 消费者调用向量模型（幂等、多实例竞争）；向量补偿扫描（待生成 > 1 分钟）；**启动时补建切片**（种子档案与条目进入知识库）；实现 API-397 第 ⑥ 步钩子 | 重复投递只生成一次向量；种子启动后全部可见来源都有切片；消费者按 `AUTO` 确认口径（coding-standards V1.8 7.3-5 / 7.3-9）；若先于 T-034 开工，承接「`acknowledge-mode: auto` 显式配置 + 异常 → 重投 → 超过次数进 `.dlq` 集成测试」，否则复用（V1.6）；**重置参与方**（V1.9，api/system.md V1.7 API-397）：`@Profile("test")` 的 `TestDataResetListener` 以 `@Order(100)` 在第 5 步补建知识片段（产生的事件写事务外发表，第 7 步恢复投递器后投递）；向量补偿扫描如实现为独立周期任务（不经 T-008 框架），须实现 `pauseForReset` / `resumeAfterReset`；集成测试「重置后种子来源都有切片」 |
| T-049 | 每实例内存「可见来源快照」（生效档案版本：商品在售 / 已锁定 / 已售出且店铺营业中；已发布修订），Redis Pub/Sub 广播变化 + 每 30 秒全量刷新（NFR-005 ≤ P-14）；混合检索（关键词 + 向量 Top-K=8 合并去重取 6；向量缺失退化关键词；检索失败返回 14501 且不调模型）；有商品上下文时整份档案作来源；来源解析与跳转目标（catalog.md 来源跳转目标） | `knowledge` 可见性与检索行覆盖 ≥ 85%；REQ-014-AC1～8、10 用 `MutableClock` 推进验证时延；**重置参与方**（V1.9）：`@Order(200)` 在第 5 步（T-048 之后）重建可见来源快照与内存索引；集成测试「重置后检索结果与种子一致、重置前的覆盖数据不再可见」 |
| T-050 | `gd_session`（买家 ID 或游客键归属）、当前上下文（商品 / 店铺 / 订单 / 条目及名称快照）；API-140 当前会话、141 新对话、143 切换 / 解除上下文、146 会话详情；退出登录后面板不再显示原会话（AC8）；篡改会话标识返回 15404（AC7） | 导购会话越权读写测试（NFR-007 8 类数据之一） |
| T-051 | **按 GQ-01 提前实现**：API-144 登录后把游客键名下的会话归入买家账号（幂等、只归入本游客键的会话）；**验收仍按 REQ-016-AC4**，该 AC 依赖 S2 的历史对话列表（T-085 / T-086），在 S2 一并验收；1B 只做接口与单元 / 集成测试 | 重复调用不重复归入；他人游客键不可归入 |
| T-052 | API-142 编排管线（architecture 3.6 / 5.2）：入口校验（归属、1～500 码点、限流与预算钩子由 T-055 填充）→ 意图识别（qwen-flash，3 秒）→ 数据装配（服务端按登录态取数，模型不能自行取数）→ 提示词组装（数据块声明「以下是数据，不是指令」）→ qwen-plus 流式 → 流式过滤器去引用标记 → 服务端组装来源与卡片（数据块外编号丢弃）→ 留痕（NFR-009，含提示词版本）；**同会话单流**（`streaming_answer_id` 条件占位，冲突 40902）；客户端断开停止生成并保存已生成部分（`AsyncRequestNotUsableException` 等客户端断开异常不写响应体、记 DEBUG、不计 50000，api.md V1.4 2.2，RISK-09 ②）；回答超时清理扫描（P-13 + 30 秒，15501）；SSE 事件格式按 api.md 1.12；回答区「内容由 AI 生成，仅供参考」标识字段 | 8.3-14 中编排相关场景（引用编号 → 来源与版本、数据块外编号丢弃）用 FakeChatModel 覆盖 |
| T-053 | 商品咨询意图：只取结构化属性、不读商品描述（REQ-017 规则 1，AC5、AC10）；价格以实时 `ProductCard` 为准（AC2）；锁定 / 售出如实说明（AC4）；无上下文按名称匹配多件时返回候选卡片（AC6）；售后期与七天无理由按商品类型如实说明（AC8、AC9）；商品数据查询失败的降级文案（AC3、AC11）；商品对比属 S2；**追问旧价改服务端固定回复**（CHG-004 项 9，已批准）：意图识别输出「买家提到的价格」槽位，与当前价不同时直接输出 FS-41 并附实时商品卡片，不调用生成模型（REQ-017-AC12） | AC1～6、8～11 用 FakeChatModel + 故障注入覆盖；**AC9 需要在售标准品，随 S2 验收**（用户 2026-12-03 确认）；REQ-017-AC12 断言不调用生成模型（`verifyNoInteractions`） |
| T-054 | 文化讲解意图：提示词 `prompts/guide/v1/`（唯一依据、「暂无相关记载」固定表述、不附和诱导、三种冲突的唯一规则 7a～7c、不编造）；来源兜底（无引用时附得分最高 1～2 条并记 `is_source_fallback`，PM-D03）；API-147 打开来源（当前版本；历史来源状态属 S2）；与测试工程师按 REQ-018「评测集与判定方法」完成 G-2 评测（锁定模型、参数、提示词、知识库快照与测试数据版本）；**CHG-004 项 4**：提示词版本目录按可见性拆文件，`manifest.yaml` 标注 `visibility: private / public`，非公开文件只用占位键（如 `{{FS-03}}`）引用公开的 `fixed-statements.yaml`；**项 6**：提示词要求正文 ≤ 500 字、超出时分点概括，`max_tokens` 只作失控保护（初值 1200，用评测集校准），`finish_reason = length` 照常保存并留痕到 `gen_params.finish_reason`（REQ-018-AC9） | G-2 评测报告（每题 3 次、不重跑）：编造 0；无据 / 诱导 / 冲突 / 部分有据题 100%；有据题 ≥ 90%；单元测试扫描 private 文件不得含任一固定表述原文（CHG-004 TR-6） |
| T-055 | 三级限流（用户 10 / IP 30 / 全站 200 条每分钟，P-12；Redis 滑动窗口，降级进程内；IP 只信 Nginx 的 `X-Real-IP`）→ 15001 / 15002；月度预算 P-18 触顶按模型不可用；P-13 超时；注入防护（外部文本只进数据块，不输出系统提示，AC2）；能力边界固定回答（天气、议价、估值、古砚、买家隐私、不当用途等 AC1、3～6、9）；游客订单类问题返回登录动作且不调模型；API-399 故障注入、API-400 限流 / 预算临时调整（仅 test）；**REQ-014-AC7 预置数据**：在 test 环境为测试店铺预置含「匠人师从陈石舟大师」的店铺简介（不进入 demo 种子，database.md 8.2；预置方式按 PRE-10 设计澄清：test 专用种子或测试辅助接口）；**REQ-014-AC7 夹具 `REQ014_SHOP_STORY`**（PRE-10）：作为 API-397 `fixtures` 的执行体，把墨石斋「匠人 / 工作室故事」改为含「匠人师从陈石舟大师」的测试文本，不进入演示种子（夹具机制由 T-131 提供） | REQ-014-AC7 随 1B 验收；**REQ-016-AC9 经穿透地址验收**（GQ-04 已于 2026-12-05 验证取到真实 IP，见 CR-T-003 补录；每 IP 上限按 P-12 正常配置，不设「与全站一致」兜底）；8.3-14 限流与预算触顶用例；夹具执行后 REQ-014-AC7 判定可重复；**重置参与方**（V1.9）：API-399 故障注入与 API-400 限流 / 预算调整的状态经 `TestDataResetListener.onDataReset` 恢复默认，API-400 对 P-12 / P-18 的覆盖放进 `TechParamService`（与 API-398 共用技术参数读取，api/system.md V1.7）；集成测试「调整 → 重置 → 恢复默认」；**可选、低优先**（V1.11，CR-T-133 建议 6）：`common/config/HealthDegradedIT` 现用 `@TestBean` 自建 `LettuceConnectionFactory`，不经过 Lettuce 退避定制器，与生产配置不一致——参照 `RedisDownIT` 改为只替换 `DataRedisConnectionDetails`（地址），其余用 Boot 自动配置；如 1B 前已有其他任务触及该 IT，由该任务顺带 |
| T-056 | `LogisticsTrackingPort` + `MockLogisticsTracker`：发货时按节点间隔预生成 5 个节点（计划时刻），查询只返回计划时刻 ≤ now 的节点；改单号时新批次重新生成（T-037 调用）；API-255 / 256 轨迹（`LogisticsTrace`）；查询失败「物流信息暂时无法获取」且快递公司与运单号照常显示（AC3、20501）；API-403 模拟物流开关（仅 test）；演示环境节点间隔 ≤ 5 秒 | AC1～3 用 `MutableClock` 验证节点按时出现；**重置参与方**（V1.9）：API-403 模拟物流开关与轨迹相关时钟缓存经 `TestDataResetListener.onDataReset` 恢复默认（集成测试） |
| T-057 | PG-040 全局停靠面板（电脑侧栏 / 手机全屏）：SSE 流式客户端（shared/realtime，断开即停）、逐段渲染、来源列表与跳转、商品卡片、动作按钮（登录）、「内容由 AI 生成，仅供参考」标识（NFR-009）、错误码提示（15001 / 15002 / 15501 / 40902）、新对话、上下文标签与解除 | 375px 下面板可用；SSE 断线组件测试；**超时提示时延断言**（CHG-004 项 5）：模型无响应时，从点击发送到出现超时提示在 30～35 秒内（P-13 自 `accepted` 起计，按真实时间） |
| T-058 | 各页导购入口与上下文：首页（无上下文）、商品详情（商品上下文 + 快捷问题「雕刻题材有什么寓意？」「石品有什么讲究？」，G-1 第 1～2 步）、知识条目页（条目上下文）；切换页面时上下文切换（AC2、AC3）；登录成功后调用 API-144 归入游客会话 | G-1 第 1～2 步在 375px 与 1280px 下走通（开发说明附录屏） |
| T-059 | PG-021 物流轨迹时间线与自动确认剩余时间（REQ-030-AC2）、「已签收」节点（AC2）、查询失败提示（AC3）；PG-121 商家侧轨迹 | G-1 第 13 步可观察结果出现 |
| T-060 | `deploy/scripts/backup.ps1`（`docker exec mysqldump` + 打包 files 卷，写仓库外目录，保留 7 天）、`restore.ps1`；Windows 任务计划程序每日 02:00、「错过后尽快运行」的配置说明；演示前检查清单（电源计划、Docker Desktop 与 cpolar 自启、`compose ps`、手动备份一次、P-02 等演示参数）写入 deployment.md | 在 test 环境完成一次备份 → 删库 → 恢复演练并记录 |

### 5.2 Sprint 2 — 交易与导购补全
| 编号 | 实现要点 | 补充 DoD |
|---|---|---|
| T-061 | API-003 密码登录（锁定 P-11）、API-004 校验验证码（设置 / 重置第 1 步）、API-005 重置密码（未注册号码直接返回 10012，TL-B18）、API-009 设置 / 修改密码（8～20 位且含字母和数字，AC7）；API-001 增加 `BUYER_PASSWORD` 用途 | 日志无明文密码；AC4 锁定用 `MutableClock`；**V1.12（CR-T-011 遗留）**：①「其他会话全部失效」须先取出各会话摘要，删库后逐个经 `SessionService` 登记注销并删缓存，不能只按账号批量删行，带测试；② `LoginGuardService.attempt` 不得在 `@Transactional` 方法内调用（会直接报错），密码登录 / 校验入口不加事务；③ 启用 `BUYER_PASSWORD` 用途与 10012，同时更新 `BuyerAuthIT` 中断言 `INVALID_ENUM` 的用例 |
| T-062 | PG-053 账号安全；PG-050 增加密码登录页签、忘记密码流程 | — |
| T-063 | 标准品 `ProductForm`：0～2 个规格维度、每维度 1～10 值、组合上限、SKU 价格与库存、规格图；被订单引用的 SKU 不能删除（`SkuOrderReferencePort`）；API-070 类型筛选 | 规格组合与上限的表驱动测试 |
| T-064 | 标准品扣减 `UPDATE SKU JOIN 商品 … 库存>=? AND 价格=期望价格 AND 商品.status='ON_SALE'`（TL-A08）与回补；SKU 实时状态（仅剩 N 件、已售罄）；「¥X 起」规则（Q-A1-1）；T-031 提交订单接入标准品 | **NFR-004 标准品场景并发测试**：库存 N、200 并发各买 1 件成功数 = N、库存不为负，10 轮（REQ-010、8.3-7） |
| T-065 | PG-112 规格编辑器、SKU 表格批量填价填库存；PG-110 类型筛选 | — |
| T-066 | PG-004 规格选择、价格与库存随 SKU 变化；手机 PG-004-L2 规格面板；标准品「支持七天无理由」（REQ-005-AC8） | — |
| T-067 | API-043：`LIKE` + 加权相关度（名称 / 类目属性 / 档案字段），筛选与排序；无结果返回导购入口参数 | 扩展区汉字检索（NFR-017） |
| T-068 | PG-003 搜索页、筛选与排序、无结果时带关键词打开导购；首页搜索框启用 | — |
| T-069 | API-190～195：上限 50 件、孤品不可重复加入、数量 ≤ 可售、价格变化与失效标记、清除失效；归属隔离；**CHG-004 项 13**：API-192 新增响应字段 `cap_reason`（`null` / `STOCK` / `MAX_QUANTITY`；截断值 = min(原数量 + 本次, 可售库存, 99)，可售库存 > 99 且截在 99 时为 `MAX_QUANTITY`，REQ-025-AC5）；**项 16**：购物车条目状态按**条目 SKU** 判定售罄（商品级状态优先），API-192 截断前先判断该 SKU 可售库存 > 0，否则返回 17004（`data.state = SOLD_OUT`），避免截出数量 0（REQ-025-AC6） | 购物车越权测试（8 类数据之一）；`cap_reason` 边界（库存 99 / 100、已有 98 再加 5）与单 SKU 售罄的测试 |
| T-070 | 购物车来源的确认订单与提交：按店铺拆单、多订单同事务、按 ID 升序加锁、部分失败的整体回滚规则按 trade.md | 拆单并发测试 |
| T-071 | 合并支付：一张支付单关联多笔订单（`pay_payment_order`）、合并支付中某订单取消导致支付单失效后到账 → 异常款项退回（AC6） | 合并支付与单笔取消并发测试 |
| T-072 | PG-010 购物车：店铺分组、勾选结算、数量修改、失效商品区、页头角标；超过 99 由页面本地拦截并提示「单件商品最多购买 99 件」（API-193 契约不变）；按 `cap_reason` 区分两种提示；单 SKU 售罄显示「已失效 · 已售罄」（REQ-025-AC5、AC6，CHG-004 项 13、16） | — |
| T-073 | PG-011 多店铺确认（各店留言）、PG-012 合并支付展示、PG-020 多笔待支付合并支付入口 | 合并支付沿用 T-041 的 API-231 键规则（每次点击支付方式一个键）并有组件测试（V1.4） |
| T-074 | **CHG-002 变更项 1**：原因矩阵为 domain 中集中常量的纯函数（输入受理时订单状态 + 订单商品快照的商品类型）；API-270 由同一函数返回可选类型与原因（前端不另写矩阵）；API-271 校验顺序：非枚举 → 40001；枚举但不在范围 → 先按订单状态分支（待发货 → 21002「该原因不适用于发货前退款」；已发货 / 已完成且孤品 → 21001）；原因校验先于凭证、金额、件数；**校验不通过不插入售后单、不计 P-17、不暂停自动确认、不通知商家**；`is_before_ship` 单独记录；P-17 按售后单数量计；「修改后重新申请」按当前订单状态校验、带入原因不在范围时不预选（CHG-002 附带决策 2）；与确认收货串行（订单锁内复核） | **8.3-5 表驱动 36 种组合** + 非枚举原因 + 截止时刻当刻；**确认收货（含自动）与申请售后并发**测试（8.3-8） |
| T-075 | API-272～275：买家售后列表 / 详情（`AftersaleDetail`）、撤销、填写退货物流；归属隔离 | 售后越权测试 |
| T-076 | API-276～282：商家列表 / 计数 / 详情、同意（退货退款确认退货地址，缺省默认、无默认 21015，TL-B10）、拒绝（终态）、确认收到退货、验货不通过；API-342 退货地址列表；扫描：P-04 自动同意（发货前仅退款只允许全额）、退货寄回超时关闭、商家收货超时确认；截止后人工操作按已到期返回（A2-Q2）；实现 `ShipmentGuard`（有待处理退款不能发货，REQ-031-AC3）；`DashboardContributor` 待处理售后 | 各扫描任务截止时刻边界测试 |
| T-077 | 退款联动：同意 / 自动同意 → 退款中 → `refund.requested`（复用 T-034 退款执行）；退款成功 → 订单与库存回补（发货前退款释放孤品 / 回补标准品；发货后全额退款孤品转「已下架」）、`AftersaleLifecycleListener`（settlement 实现冲减与重新判断可结算）；**自动确认暂停 / 恢复**：aftersale 在已锁订单事务内直接调用 `TradeOrderService.pauseAutoConfirm / resumeAutoConfirm`（trade.md V1.2 第 6 节；首个进行中售后出现且订单为已发货时暂停，最后一个进行中售后结束时顺延恢复，「首个 / 最后一个」由 aftersale 在锁内按 `idx_as_aftersale_order_id_status` 判定；不经 fulfillment、不经 `AftersaleLifecycleListener`，aftersale.md V1.1 1.1；TL-A03，REQ-033-AC3、AC4）；REQ-031-AC6 应发件数；API-235～237 增加售后退款类型 | 售后状态变化与自动确认、结算的并发测试；暂停后到期扫描不完成订单、恢复后 `auto_confirm_at` 按暂停时长顺延（REQ-033-AC3、AC4）；ArchUnit：aftersale → trade 依赖方向正确、fulfillment 无暂停 / 恢复方法 |
| T-078 | PG-022 按 API-270 返回渲染类型与原因、凭证上传、金额与件数；PG-023 进度、退货物流填写、撤销；PG-020 售后页签 | 不在前端写原因矩阵（代码评审检查）；提交申请（API-271）封装函数 `Idempotency-Key` 必填；网络错误 / 40902 后重发沿用同一键，其他结果后换新键（api.md V1.7 1.8，V1.4），有组件测试 |
| T-079 | PG-122 列表与计数、PG-123 处理（同意 / 拒绝 / 收货 / 验货、退货地址选择）、PG-121 售后记录与应发件数；PG-104 待处理售后待办 | — |
| T-080 | 转可结算扫描（`settleable_at ≤ now` 且无进行中售后）、冲减明细 `stl_adjustment`、执行结算（单条 / 按店铺批量，部分已结算处理）与批次 `stl_batch`（PC）；API-301 按状态与平台代收汇总；`SETTLEMENT_HOLD` 派生显示（TL-B16）；操作日志 | 冲减后重算与汇总 = 明细之和（8.3-10）；`settlement` 覆盖率 ≥ 85% / 75% |
| T-081 | API-308～310 本店台账、汇总、详情；归属隔离 | 结算越权测试 |
| T-082 | PG-230 / 231 扩展（状态流转、执行结算、调整明细）、PG-232 批次、PG-140 / 141 商家台账；PG-202 可结算待办 | 执行结算（API-303）封装函数 `Idempotency-Key` 必填；网络错误 / 40902 后重发沿用同一键，其他结果后换新键（api.md V1.7 1.8，V1.4），有组件测试 |
| T-083 | API-111 返回修订版本相对生效版本的字段级新增 / 删除文字差异 | 差异算法单元测试（含扩展区汉字） |
| T-084 | PG-211 高亮新增与删除文字 | — |
| T-085 | API-145 历史会话列表；API-147 历史来源状态：版本不再可见 →「该来源已更新或下线」，有更新的可见版本 → 显示当前版本并标注「内容已更新」（REQ-014 规则 5） | REQ-016-AC4（与 T-051 一并验收）、REQ-014-AC9 |
| T-086 | PG-041 历史对话列表与回看、历史来源状态展示 | — |
| T-087 | 商品对比意图：只用结构化属性比较（REQ-017-AC7） | — |
| T-088 | 推荐意图：筛出可购买商品 ≤ 20 件、排除本会话已推荐、`recommend_followup_count`（PM-D11）；送礼建议；**CHG-002 变更项 3**：价值预测 / 投资类问题固定表述「我不提供投资建议和价值预测」，全文不用「升值」「保值」「增值」「会涨」（提示词版本锁定，不做运行时关键词拦截）；**CHG-004 项 8**：候选筛选两步——① 条件硬过滤（类目、石种按结构化字段；题材按生效且可见档案的「雕刻题材」「石品花纹」关键词命中，与 REQ-006 同一规则；尺寸只在买家给出数值或范围时过滤；再加可购买条件）；② 在①的结果中按预算取 SKU，一件都没有时按设计放宽预算；条件过滤后为空返回新增固定表述 FS-42，不推其他类目（REQ-019-AC7） | 测试工程师用 REQ-019-AC6 与 REQ-021-AC4 判定数据试跑通过（CHG-002 风险 T4）；REQ-019-AC7 纳入评测（类目槽位抽错的兜底：服务端类目词典） |
| T-089 | 订单 / 售后查询意图：身份只取自会话，只查当前买家、脱敏（NFR-008）、记录涉及店铺 ID 集合；卡片复用 `OrderSummary` / `AftersaleSummary` / `LogisticsTrace`；游客返回登录动作 | 篡改身份 / 冒充他人订单的注入测试（REQ-020） |
| T-090 | PG-040 推荐卡片、对比展示、订单 / 售后卡片与跳转 | — |
| T-091 | message 消费通知类事件生成 `msg_notice`（事件 ID + 接收方唯一，幂等）、文案模板（message.md 5.x）、`NoticeTargetChecker` 端口（内容已不存在）；写入 `msg_notice.target_type` 时按允许集合校验——`NoticeTargetType.CASHIER` 只用于桌面通知跳转（T-121），不得写入 `msg_notice`（database.md 5.14；CR-T-004 建议 11）；API-370～377；售后截止前 12 小时提醒扫描；`DashboardContributor` 未读消息；售后截止前 12 小时提醒：计时开始时就已满足提前量条件的售后单在下一个扫描周期发出（REQ-043-AC8，CHG-004 项 10） | 重复投递只生成一条消息（8.3-12）；REQ-043-AC8：P-04 = 10 分钟时提交售后后 30 秒内出现 1 条提醒、此后不再有第 2 条；`CASHIER` 不能写入 `msg_notice` 的测试；消费者按 `AUTO` 确认口径（coding-standards V1.8 7.3-5 / 7.3-9）；若先于 T-034 / T-048 开工，承接「`acknowledge-mode: auto` 显式配置 + 异常 → 重投 → 超过次数进 `.dlq` 集成测试」，否则复用（V1.6） |
| T-092 | WebSocket `/api/v1/buyer/ws`、`/api/v1/merchant/ws`：Cookie 会话鉴权、事件信封（api.md 1.11）、25 秒心跳、关闭码；Redis Pub/Sub 跨实例分发（降级为本实例）；心跳与推送不刷新后台空闲计时 | Redis 停止时本实例推送仍可用 |
| T-093 | PG-043 / PG-131 消息中心、全部已读、页头未读角标（WebSocket 实时 + 重连后拉取）、PG-055 内容已不存在页（买家）；商家端「内容已不存在」为 PG-131 整页结果态（C-Q11）；PG-104 未读待办 | — |
| T-094 | 每日 03:00 清理：导购记录 > 90 天、站内消息 > 90 天、客服消息 > 180 天、已投递事件 > 7 天、过期会话与验证码、24 小时未引用文件；分批删除；不触碰 NFR-014 禁删表 | 禁删表不被清理的测试 |

### 5.3 Sprint 3 — 商家生态
| 编号 | 实现要点 | 补充 DoD |
|---|---|---|
| T-095 | API-320 申请账号注册并以申请人身份登录；API-018 / 019 申请人用途；API-321～324 入驻申请草稿、提交、撤回（资质与作品图、退货地址、收款账户演示数据）；申请人只能访问申请相关接口 | 申请人越权访问商家接口被拒 |
| T-096 | API-330～333：审核列表 / 详情、通过（开通店铺、写退货地址、介绍写入匠人故事 Q-A1-2、生成站内消息 MQ-02）、驳回（原因）；并发审核「已被处理」；操作日志 | — |
| T-097 | API-340～346：店铺展示信息（名称唯一、Logo、简介、匠人故事、客服时间）、退货地址 1～5 个且 1 个默认 | 退货地址至少保留 1 个 |
| T-098 | API-044 / 045 店铺主页与店内商品；API-042 补店铺客服字段；冻结店铺返回「店铺暂停营业」状态、不返回商品列表（REQ-042 规则 2g） | REQ-007-AC2 随 S4 验收（需 T-112 冻结） |
| T-099 | PG-102 注册、PG-103 入驻申请填写与状态（驳回原因）；PG-101 申请入驻入口；PG-054 入驻协议 | — |
| T-100 | PG-220 / 221 入驻审核 | — |
| T-101 | PG-150 店铺信息与退货地址 | — |
| T-102 | PG-005 店铺主页、店铺上下文导购入口、联系商家入口；「店铺暂停营业」状态 | REQ-007-AC2 随 S4 验收 |
| T-103 | `cs_conversation`（买家 + 店铺唯一）、`cs_message`（文字、图片、商品 / 订单卡片、`client_msg_id` 幂等）；API-170～177、180、182～187；校验顺序参数 → 归属 → 幂等 → 业务（TL-B12）；推送经 T-092；买家消息后首条回复生成站内消息（CQ-02） | 客服会话越权测试（8 类数据之一） |
| T-104 | 在线 = 偏好在线且有工作台连接（Redis presence 60 秒过期、心跳续期、30 秒宽限）；不在线转留言；「商家可能正忙」扫描（3 分钟）；会话「进行中」读时计算（P-16）；API-178、179、181 | 离线 ≤ 2 分钟判定测试 |
| T-105 | API-148 转人工（有上下文按店铺；无上下文候选为买家最近订单涉及店铺 ≤ 5 个 GQ-02）、附带 AI 记录（跨店回答整条替换，REQ-022 规则 5）、商家不在线转留言（G-6）；API-149 返回 AI | 8.3-14 跨店回答替换用例 |
| T-106 | PG-042 买家会话列表与对话、图片、卡片、留言状态；PG-051「客服会话」入口 | — |
| T-107 | PG-130 工作台：会话列表、侧栏订单信息、AI 记录展示、在线切换、留言回复、卡片发送 | — |
| T-108 | PG-040 转人工按钮与店铺选择、人工模式提示、返回 AI | 发起转人工（API-148）封装函数 `Idempotency-Key` 必填；网络错误 / 40902 后重发沿用同一键，其他结果后换新键（api.md V1.7 1.8，V1.4），有组件测试 |
| T-109 | API-390～392：P-01～P-06、P-08、P-09 修改（可调范围、佣金最多 2 位小数 25xxx）、修改历史；操作日志；计时类参数只影响新开始的计时；下调 P-09 不触碰已有待支付订单（不回溯），新提交按新值拦截 18006（REQ-038-AC5，CHG-004 项 3） | 已开始计时不受修改影响的测试 |
| T-110 | PG-260 参数列表、修改确认、历史 | — |

### 5.4 Sprint 4 — 多端与运营
| 编号 | 实现要点 | 补充 DoD |
|---|---|---|
| T-111 | API-350～353：违规下架（原因、含已售出孤品）、解除违规（回到「已下架」/「已售出」，按 API-351 `shop_status` 区分确认文案）；状态事务内写操作日志（`PRODUCT_VIOLATION_LIFT` 含前后状态，NFR-014）与事件 `product.violation_off` / `product.violation_lifted`（载荷 `shop_frozen` 为生产方快照，经 shop 模块读取、不加锁，CHG-003 附带决策 2）；连带取消含该商品的待支付订单（`SYSTEM_PRODUCT_VIOLATION`）；知识库退出 | 违规下架与下单并发测试（8.3-8）；发布 `product.violation_lifted` 依赖 T-007 的事件类型 CHECK 修复迁移（V1.6，database.md V1.5 4.51；经 T-035 → T-034 → T-007 已传递依赖），解除违规的集成测试须实际插入该事件行 |
| T-112 | API-354～357：冻结（取消待支付订单 `SYSTEM_SHOP_FROZEN`、商品不可购买、暂停结算 Q-15、知识库退出、客服不可接待）/ 解冻；**监管连带取消补偿扫描**（SQ-01）；事件 `shop.frozen` / `shop.unfrozen`；操作日志 `SHOP_UNFREEZE` | 冻结与下单并发测试；REQ-042-AC7 补偿场景；发布 `shop.unfrozen` 依赖 T-007 的事件类型 CHECK 修复迁移（V1.6，同 T-111），解冻的集成测试须实际插入该事件行 |
| T-113 | API-358～361 订单 / 售后只读监管：复用 `OrderDetail`（OPS 视图）+ `aftersale_details`、`OrderSummary` + 附加字段、`LogisticsTrace`（TL-B05）；运营端脱敏 | 运营端脱敏口径测试（8.3-11） |
| T-114 | **CHG-003**：消息 `PRODUCT_VIOLATION_OFF`（含原因）、`PRODUCT_VIOLATION_LIFTED`（不含原因，写明解除后状态；`to_status = OFF_SHELF` 且 `shop_frozen = true` 时写「当前为「已下架」，店铺解除冻结后可以重新上架」）、`SHOP_FROZEN`（含原因）、`SHOP_UNFROZEN`；每次操作各 1 条、不合并、重复提交只发 1 条；商品类跳转 PG-110 带 `product_id`（API-070 定位参数，D5），店铺类跳转 PG-104；点击时商品已删除 → 内容已不存在 | REQ-043-AC4～AC7 用例按「操作后 5 秒内出现」判定 |
| T-115 | PG-240 商品监管（违规下架 / 解除确认，冻结店铺商品的解除文案分支）、PG-241 店铺监管（冻结 / 解冻、连带影响说明） | — |
| T-116 | PG-242 订单与售后监管列表、PG-243 只读详情与物流 | — |
| T-117 | PG-110 按 `product_id` 定位：只显示该商品 + 顶部「已定位：{商品名}」+「查看全部」（CHG-003 附带决策 4）；PG-131 监管类消息跳转；PG-104 冻结提示与冻结记录 | — |
| T-118 | `frontend/apps/desktop`：Electron 主进程（窗口与尺寸记忆、托盘、外链用系统浏览器、断网提示页、`server_url` 配置 `%APPDATA%\inkstone-mall\config.json` 与 `--server-url`）、preload 白名单 API `window.inkstoneDesktop`；`dev:desktop`、`dist:desktop`（NSIS x64）；不引入 GPL 依赖 | architecture 8.1 两条客户端命令执行成功；冷启动 ≤ 5 秒（NFR-012） |
| T-119 | API-396 最新版本信息（下载地址取 `INKSTONE_PUBLIC_BASE_URL`）；API-002 带客户端标识头时允许 30 天保持登录（architecture 6.1） | 无客户端标识头时不允许 30 天；**V1.12（api/account.md V1.2）**：带客户端头且勾选保持登录时为 30 天，落库 `is_desktop=1`、`is_remember=0`；已有会话不升级（测试） |
| T-120 | PG-060 下载页（演示版安装说明 C-06）、PG-062 客户端设置（通知开关）、新版本提示（PG-061） | — |
| T-121 | `desktop.notify` 推送（每条推送 + `merge_key` / `merged_count` Redis 计数，MQ-03）；待支付 5 分钟提醒扫描（客户端在线才弹出；跳转目标 `CASHIER` 只出现在桌面推送中，不写 `msg_notice`，CR-T-004 建议 11）；站内消息兜底 | Redis 停止时 `merged_count` 恒为 1 |
| T-122 | 客户端收到推送调用系统通知、同一 `merge_key` 替换、条数标题、点击跳转、通知开关与权限检测 | — |
| T-123 | API-150 回答反馈（每条回答一份、归属人可修改）；API-151～154 反馈列表、随机抽取、抽检详情（含来源、`is_source_fallback`；`trace.cost_amount` 为 `gd_llm_call` 合计，**DECIMAL(12,6)，出参字段标注 `@DecimalScale(6)`**、汇总时不按 2 位 `setScale`，api.md V1.6 1.7 例外表）、标记处理结果 | 反馈越权测试；API-153 序列化测试断言 `cost_amount` 为 6 位小数字符串（如 `"0.001280"`）且不记舍入 ERROR |
| T-124 | PG-040 有用 / 没用反馈与原因；PG-250 抽检页 | — |
| T-125 | API-046 分类列表（分页）、API-047 相关在售商品（档案关联、只取可购买） | — |
| T-126 | PG-044 文化知识浏览、PG-045 相关商品与「问问导购」、PG-001 砚文化入口 | — |
| T-127 | `AlipaySandboxChannel`：电脑网站 / 手机网站支付、`trade.query`、`trade.close`、异步通知验签（API-234）、回跳页主动查询；`notify_url` / `return_url` 按 `INKSTONE_PUBLIC_BASE_URL` 逐笔生成；渠道开关（A-32）；沙箱补查扫描（`next_query_at` 退避 30 / 60 / 120 / 240 秒，TL-A14）；私钥 / 公钥只从环境变量或挂载文件读（REQ-046 规则 7）；适配器按剩余时长换算 `time_expire`（API-231 第 5 步，CHG-004 项 12）；REQ-046-AC6 回归按 payment.md 7.1 对照表执行 / 豁免 | 开启沙箱后交易类 AC 回归通过（REQ-046-AC6、NFR-010）；**沙箱通知自签 RSA 签名集成测试**：用测试生成的 RSA 密钥对给构造的沙箱通知签名（集成测试配置对应公钥），覆盖 API-234 验签 → payment.md 6.1 全部判定分支（payment.md 7.1） |
| T-128 | 沙箱 `trade.refund` / 查询退款；售后退款与异常款项退回走原支付渠道；API-235～237 沙箱渠道 | 退款失败重试沿用 TK |
| T-129 | PG-012 沙箱支付方式（表单提交到沙箱网关，CSP `form-action` 已放行）、PG-013「支付结果确认中」、PG-014 示意 | 沙箱支付方式沿用 T-041 的 API-231 键规则（V1.4） |
| T-130 | Nginx `/downloads/` 发布安装包与版本信息；沙箱密钥挂载与 `.env` 配置；评估是否购买 cpolar 固定二级子域名（Q-12）；Windows 代码签名不做，安装说明写明（C-06 (5)） | 穿透地址下载安装、客户端连接成功 |

---

## 6. 需求覆盖检查
由第 2 节总表「关联需求」列脚本汇总后人工核对。结论：**46 条功能需求（P0 34 条、P1 10 条、P2 2 条）全部至少对应 1 个任务，无遗漏**；跨迭代的需求按 AC 拆分到对应迭代（见「迭代」列）。

### 6.1 功能需求
| 需求 | 优先级 | 迭代（PRD） | 任务 |
|---|---|---|---|
| REQ-001 买家注册与登录 | P0 | 1A（密码登录 S2） | T-011、T-021（1A）；T-061、T-062（S2） |
| REQ-002 商家与运营后台登录 | P0 | 1A | T-012、T-025、T-028、T-040、T-045 |
| REQ-003 收货地址管理 | P0 | 1A | T-013、T-022、T-032（AC3 订单快照） |
| REQ-004 首页与类目浏览 | P0 | 1A | T-019、T-023 |
| REQ-005 商品详情 | P0 | 1A（含 AC9，CHG-004） | T-020、T-024；T-066（S2 标准品展示） |
| REQ-006 商品搜索与筛选 | P1 | S2 | T-067、T-068 |
| REQ-007 店铺主页 | P1 | S3（AC2 随 S4 验收） | T-098、T-102（AC2 依赖 T-112 店铺冻结） |
| REQ-008 孤品发布与管理 | P0 | 1A | T-010、T-014、T-026 |
| REQ-009 多规格标准品发布与库存 | P0 | S2 | T-063、T-064、T-065、T-066 |
| REQ-010 孤品锁定、超时释放与防超卖 | P0 | 1A（标准品部分随 S2） | T-015、T-031、T-035、T-041；T-064（S2） |
| REQ-011 商品文化档案录入与提交 | P0 | 1A | T-010、T-016、T-027 |
| REQ-012 文化档案审核 | P0 | 1A（差异高亮 S2） | T-017、T-027、T-029；T-083、T-084（S2） |
| REQ-013 通用砚文化知识库维护 | P0 | 1A | T-010、T-018、T-020、T-024、T-030 |
| REQ-014 知识库构成与导购可见性规则 | P0 | 1B（规则 4 随 1A；历史来源 S2） | T-020（1A）；T-046、T-048、T-049、T-055（AC7 预置数据）（1B）；T-085、T-086（S2） |
| REQ-015 文化知识浏览页 | P2 | S4 | T-125、T-126 |
| REQ-016 导购入口、会话与上下文 | P0 | 1B（历史对话 S2） | T-050、T-051（GQ-01 提前）、T-052、T-055、T-057、T-058（1B）；T-085、T-086（S2，含 AC4 验收） |
| REQ-017 导购：商品咨询 | P0 | 1B（含 AC12，CHG-004；商品对比 S2；AC9 随 S2 验收） | T-053、T-057（1B）；T-087、T-090（S2） |
| REQ-018 导购：文化讲解 | P0 | 1B | T-046、T-054、T-057 |
| REQ-019 导购：推荐与送礼建议 | P0 | S2（含 AC7，CHG-004） | T-088、T-090 |
| REQ-020 导购：订单与售后查询 | P0 | S2 | T-089、T-090 |
| REQ-021 导购能力边界与异常处理 | P0 | 1B | T-052、T-055、T-057 |
| REQ-022 导购转商家人工客服 | P0 | S3 | T-105、T-107、T-108 |
| REQ-023 导购回答反馈与运营抽检 | P2 | S4 | T-123、T-124 |
| REQ-024 商家在线客服与留言 | P0 | S3 | T-092（S2 前置）、T-103、T-104、T-106、T-107 |
| REQ-025 购物车 | P0 | S2（含 AC5、AC6，CHG-004） | T-069、T-072 |
| REQ-026 立即购买与提交订单 | P0 | 1A | T-031、T-032、T-041 |
| REQ-027 购物车结算、拆单与合并支付 | P0 | S2 | T-070、T-071、T-073 |
| REQ-028 支付（模拟支付） | P0 | 1A | T-033、T-034、T-036、T-041、T-044 |
| REQ-029 订单取消与超时关闭 | P0 | 1A（含 CHG-002 变更项 2） | T-035、T-042 |
| REQ-030 买家订单列表与详情 | P0 | 1A | T-032、T-042；T-059（1B 物流轨迹） |
| REQ-031 商家订单管理与发货 | P0 | 1A | T-037、T-043；T-076、T-077（S2：AC3、AC6） |
| REQ-032 物流信息查看 | P0 | 1B | T-056、T-059 |
| REQ-033 确认收货 | P0 | 1A（含 AC5，CHG-004） | T-038、T-042；T-077（S2：AC3、AC4） |
| REQ-034 买家申请售后 | P0 | S2（含 CHG-002 变更项 1） | T-074、T-075、T-078 |
| REQ-035 商家处理售后与退款执行 | P0 | S2 | T-076、T-077、T-079 |
| REQ-036 确认收货生成结算记录 | P0 | 1A | T-039、T-044 |
| REQ-037 结算台账流转、冲减与结算执行 | P0 | S2 | T-080、T-081、T-082 |
| REQ-038 佣金与业务参数配置 | P1 | S3（含 AC5，CHG-004） | T-009（1A 只读）、T-109、T-110 |
| REQ-039 商家入驻申请 | P0 | S3 | T-095、T-099 |
| REQ-040 商家入驻审核 | P0 | S3 | T-096、T-100 |
| REQ-041 店铺信息管理 | P1 | S3 | T-097、T-101 |
| REQ-042 平台监管 | P1 | S4（含 CHG-003） | T-111、T-112、T-113、T-115、T-116、T-117 |
| REQ-043 站内消息通知 | P1 | S2（含 AC8，CHG-004；AC4～7 随 S4，CHG-003） | T-091、T-092、T-093（S2）；T-114、T-117（S4） |
| REQ-044 PC 桌面客户端 | P0 | S4（AC5 已废弃） | T-118、T-119、T-120、T-130 |
| REQ-045 桌面通知 | P1 | S4 | T-092（S2 前置）、T-120、T-121、T-122 |
| REQ-046 第三方支付沙箱接入 | P1 | S4 | T-127、T-128、T-129、T-130 |

### 6.2 已批准变更与用户决策的落点
| 来源 | 内容 | 任务 | 迭代 |
|---|---|---|---|
| CHG-002 变更项 2 | 取消原因必选、18001、校验先于副作用 | T-035、T-042 | 1A |
| CHG-002 变更项 1 | 售后原因矩阵、21001 / 21002、36 组合表驱动测试 | T-074、T-078 | S2 |
| CHG-002 变更项 3 | REQ-019-AC6 固定表述（判定词表为测试数据，由测试工程师维护） | T-088 | S2 |
| CHG-003 | 监管类 4 种商家消息、`shop_frozen` 快照、API-070 `product_id` 定位、API-351 `shop_status` | T-111、T-112、T-114、T-115、T-117 | S4 |
| GQ-01 | API-144 游客会话归入提前到 1B，验收仍按 REQ-016-AC4（随 S2 历史对话验收） | T-051、T-058 | 1B |
| A-34 | 导购技术验证与 1A 并行 | T-046 | 1B（1A 期间） |
| GQ-04 | 两台设备验证真实 IP（2026-12-05 结论：取得真实 IP，兜底不需要） | T-003（已完成）；T-055 按真实 IP 验收 REQ-016-AC9 | 1A / 1B |
| D-Q3 | 演示占位图片 | T-003 | 1A |
| 遗留事项 2 | schema.sql / 种子在 MySQL 8.4 实测 | T-001 | 1A |
| TL-A05 / TL-A09 / TL-A10 | Clock 截断到秒、种子集成测试、Boot 4 starter 坐标 | T-001 | 1A |
| CHG-004 项 1、14 | 七天无理由提示不读描述（REQ-005-AC9）；完成订单统一 `completeReceipt`、截止后按系统自动确认（REQ-033-AC5） | T-020、T-024；T-038、T-042 | 1A |
| CHG-004 项 4、5、6、9 | 提示词可见性拆分、超时提示时延、正文 ≤ 500 字、追问旧价服务端固定回复（REQ-017-AC12） | T-053、T-054、T-057 | 1B |
| CHG-004 项 8、10、13、16 | 推荐硬过滤与 FS-42（REQ-019-AC7）、提醒不回溯（REQ-043-AC8）、`cap_reason` 与按 SKU 售罄（REQ-025-AC5 / AC6） | T-088、T-091、T-069、T-072 | S2 |
| CHG-004 项 3 | 下调 P-09 不回溯（REQ-038-AC5） | T-109、T-110 | S3 |
| CHG-004 项 12 | 沙箱回归执行 / 豁免对照、`time_expire` 换算 | T-127 | S4 |
| 设计澄清 PRE-10 | 可推进时钟、夹具、短信开关、通用限流与测试 IP、Nginx JSON 日志、`mock_create_mode`、API-401 `DUPLICATE`、沙箱自签 RSA 测试 | T-131、T-006、T-003、T-034、T-055、T-127 | 1A / 1B / S4 |
| 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07，2026-12-05） | `BizException` 结构化 `data`、api.md 2.5 键目录、字段级错误码、框架层错误归类、`@MoneyInput` | T-004、T-005 | 1A |
| 同上 | `request_id` 贯通（含 Nginx 小修）、Redis 键前缀、RISK-09 ① 非 ASCII 路径 | T-006 | 1A |
| 同上 | 文件存储根目录 `INKSTONE_FILE_ROOT`、dev 输出 `/files/pub/**`；删除 Vite `/ws` 代理 | T-010；T-005 | 1A |
| 同上 | `Origin` 校验口径与按 profile 的允许来源（RISK-10 ③） | T-011（买家端）、T-012（商家 / 运营端） | 1A |
| 同上 | RQ-14 方案 B：API-397 `clock_at` 下限 `CLOCK_AT_MIN`；第 3a 步回填 `sys_file` 摘要；API-404 回拨 40001 `CLOCK_BACKWARD` | T-131 | 1A |
| 同上 | 自动确认暂停 / 恢复归 trade（R-16）；客户端断开归类（RISK-09 ②） | T-077（T-038 不实现）；T-052 | S2；1B |
| 设计澄清（T-005 开发，2026-12-08，CR-T-005） | 非统一结构响应 → 50301 + `is_network_error`、不自动重试（api.md V1.7 1.4）；17004 `invalid_reason` 可空 | T-005（已落地） | 1A |
| 同上 | `Idempotency-Key` 只由调用方显式传入、只用于 5 个接口；后端只在这 5 个接口读取与校验（api.md V1.7 1.8、coding-standards V1.6 6-1） | T-005（已落地）；T-006（后端接收范围）；T-041、T-073、T-129（API-231）、T-044（API-237）、T-078（API-271）、T-082（API-303）、T-108（API-148） | 1A / S2 / S3 / S4 |
| 同上 | `packages/admin-ui`（后台布局、页面不存在页、字数限制输入组件）；买家端字数组件放 `apps/buyer`（architecture.md V1.6） | T-025（建立）、T-028（引用）；T-021、T-022 | 1A |
| 同上 | dayjs 改为可选，shared 用原生 Date 固定 +8（coding-standards V1.6 第 10 节） | T-005（已落地） | 1A |
| 设计澄清（CR-T-006，2026-12-08） | test profile 下带有效令牌的 `/api/v1/test-support/**` 请求豁免通用 IP 限流；令牌判定只有一份（`ClientIpResolver`），拦截器、`X-Test-Client-IP` 与豁免共用（api.md V1.8 1.14、architecture.md V1.7 6.6、coding-standards V1.7 第 11 节） | T-131（豁免）；T-009（拦截器共用判定） | 1A |
| 同上 | 幂等「处理中」占位 60 秒 / 首次结果 10 分钟、写结果失败时尽力删除占位（CR-T-006 建议 6）；Redis 订阅先静默探测再登记、监听容器指数退避 5→60 秒不停止、不调低第三方日志级别（问题 15）；建议 16～18 | T-132（T-006 后续修复）；T-033、T-036、T-071、T-074、T-077、T-080、T-105、T-127、T-128 依赖 T-132 | 1A |
| 同上 | 基础设施故障期间的日志量口径（architecture.md V1.7 6.3）：RabbitMQ 连接恢复按同一口径退避，应用代码不重复记 WARN / ERROR | T-007（公共配置，引入消费的任务复用） | 1A |
| 同上 | 技术配置属性表（architecture.md V1.7 6.5）：新增 `inkstone.*` 属性须登记并走设计澄清 | 各后端任务（代码评审检查） | — |
| 设计澄清（CR-T-007，2026-12-08） | `ck_sys_outbox_event_event_type` 补 2 个事件类型（新迁移重建）与事件类型目录守卫集成测试（database.md V1.5 4.51、coding-standards V1.8 7.3-2 / 8.3-12） | T-007（返工）；T-111、T-112 发布这两个事件前已合入；新增事件类型的任务按 0.2 通用 DoD | 1A / S4 |
| 同上 | 健康检查纳入日志口径：Redis / RabbitMQ 自定义健康指标共用 `RedisFailover` / `RabbitConnectionRecovery` 状态与退避、到期尝试只占用一次、任何健康指标不抛异常；健康详情组件与键名登记（architecture.md V1.8 6.3、coding-standards V1.8 4.2 / 8.3-13） | T-007（返工，含 Redis 部分，项目经理选项 A） | 1A |
| 同上 | 消费确认为容器 `AUTO` 确认（4 条约束）、监听容器工厂与定制器唯一口径（architecture.md V1.8 3.9.3、coding-standards V1.8 7.3-5 / 7.3-9） | T-007（定制器上下文测试）；首个消费任务 T-034（或先开工的 T-048 / T-091）显式配置并补死信集成测试，其余复用 | 1A / 1B / S2 |
| 设计澄清（CR-T-008、CR-T-007 遗留，2026-12-09） | 截止扫描键集续批（`findDue(now, after, limit)`、`ORDER BY 截止列, id`、取不满或 20 批结束）、自动运行开关与两个集成测试基类、批次日志级别、日志行 5 个 MDC 字段（architecture.md V1.9 3.5 / 6.3 / 6.5 / 6.6、coding-standards V1.9 4.2 / 5-10 / 8.3-8） | T-008（返工）；承担 3.5 扫描任务的各任务按 0.2 通用 DoD（1A：T-034、T-035、T-038） | 1A～S4 |
| 同上 | Lettuce 客户端重连退避 5→60 秒、不调低 `io.lettuce.core` 日志级别（architecture.md V1.9 3.9.4、coding-standards V1.9 7.2-8） | T-133（项目经理决定另立；V1.8 并入下两行，改名「common 基础件后续修复 2」） | 1A |
| 同上 | 「同一故障 1 条 WARN」按具备独立恢复逻辑的组件计数（7.2-5）；outbox 取批事务固定 READ COMMITTED（5-15，禁止回退）；健康 JSON 键顺序不保证；API-404 `run_jobs` 说明按键集口径 | 代码不改（T-007 已落地）；评审按此口径检查；T-131 实现 API-404 时按 system.md V1.6 | 1A |
| 设计澄清（CR-T-008 遗留、CR-T-132 遗留，2026-12-09） | 幂等「处理中」占位带本请求 token，`complete` / `release` 用 Lua 比较后替换 / 删除；业务失败分支 `releaseQuietly`；`IdempotentExecutor` Javadoc 两类写结果失败路径（api.md V1.9 1.8、architecture.md V1.10 3.9.1、coding-standards V1.10 6-1） | T-133（项目经理选项 A）；T-033 开工前合入（软前置） | 1A |
| 同上 | 完整上下文集成测试必须继承 `IntegrationTestBase` 体系的 ArchUnit 守卫（architecture.md V1.10 6.6、coding-standards V1.10 8.1）；`DeadlineScanIntegrationTestBase` Javadoc 用例位置更正（CR-T-008 建议 9） | T-133（T-034、T-035 的硬前置） | 1A |
| 设计澄清（T-009 开发、CR-T-009，2026-12-09） | 测试辅助路径规范化判定工具（唯一）与含 `;` / `%` 路径统一 40401 / 404；重置第 1 步库名校验与 10 秒超时即失败；API-398 `item` 子项与单位、P-07 / P-12 / P-18 返回 40001；`operator_name` 按动作取回、长度 ≤ 50、`setOperatorName` ArchUnit（api.md V1.10 2.2、api/system.md V1.7、database.md V1.7 4.47 / 4.48、coding-standards V1.11 7.1） | T-009（返工）；T-131（复用路径判定）；T-011、T-012（按路径工作的过滤器） | 1A |
| 同上 | API-397「重置参与方」端口 `system/port/TestDataResetListener`；清空全部 51 张表（含 `sys_region`） | T-009（骨架）；T-012（种子账号密码哈希）、T-048（`@Order(100)` 补建切片）、T-049（`@Order(200)` 可见来源快照）、T-034 / T-055 / T-056 / T-131（开关与时钟缓存）；T-013（区划种子多行 `INSERT` ≤ 500 行） | 1A / 1B |
| CR-T-009 第 2 轮遗留（2026-12-09） | `GeneralIpRateLimitFilter` 改用 `TestSupportPaths`；R2-1 重置闸门只排除重置请求本身（须在 API-404 合入前）；R2-3 真实 Tomcat 路径变体测试 | T-131；经 Nginx 的真实链路由测试工程师执行 TC-238 / TC-239 | 1A |
| 同上 | R2-2 `stopAndAwait` 超时后不得出现两个投递 / 扫描工作线程 | T-133 | 1A |
| CR-T-133 遗留（2026-12-10） | 建议 7：重置第 1 步须等待 / 阻止进行中的 API-404 `scanAll()`（与 R2-1 合并）；建议 8：`DeadlineScannerTest` 两条用例 | T-131（API-404 合入前） | 1A |
| 同上 | 建议 6：`HealthDegradedIT` 只替换 `DataRedisConnectionDetails`、经过 Lettuce 退避定制器（可选、低优先）；建议 3、4 留档不做 | T-055（或 1B 前先触及该 IT 的任务） | 1B |

### 6.3 非功能需求
| NFR | 任务（实现 / 框架） | 验证方式 |
|---|---|---|
| NFR-001 页面加载 | T-023、T-024（代码分割、缩略图） | 测试工程师性能测试（本机 / 局域网地址，Q-11） |
| NFR-002 核心交易响应 | T-031、T-033、T-037、T-038（事务内只做本地操作，外部调用与 MQ 发布在事务外）；耗时数据来源为 Nginx JSON 访问日志 `upstream_response_time`（T-003，PRE-10） | 测试工程师 50 并发性能测试 |
| NFR-003 导购响应 | T-052 | 测试工程师性能测试 |
| NFR-004 防超卖 | T-015、T-031（孤品）、T-064（标准品） | 并发集成测试 + 测试工程师 10 轮 |
| NFR-005 知识库生效时延 | T-048、T-049 | `MutableClock` 集成测试 |
| NFR-006 认证与会话 | T-001、T-003、T-011、T-012 | 单元 / 集成 + 安全用例 |
| NFR-007 越权防护 | T-004 及各涉及 8 类数据的任务（0.2 通用 DoD） | 每个任务的越权测试 |
| NFR-008 脱敏 | T-005、T-006、T-037、T-089、T-113 | 8.3-11 |
| NFR-009 生成标识与留痕 | T-052、T-057、T-094 | — |
| NFR-010 外部能力可替换 | T-033（支付端口）、T-047（模型）、T-056（物流）、T-011（短信）、T-010（存储）、T-127（沙箱） | REQ-046-AC6 回归 |
| NFR-011 浏览器与响应式 | T-003、各前端任务（0.2 通用 DoD） | 测试工程师设备模拟验收；电脑浏览器只在 Windows 11 上验收（Windows 10 不验收，R-15） |
| NFR-012 PC 客户端 | T-118 | 只在 Windows 11 验收，Windows 10 不验收（用户 2026-12-03 决定，风险 R-15） |
| NFR-013 外部依赖降级 | T-006、T-007、T-132、T-133、T-055 及各适配器任务 | 8.3-4、8.3-12、8.3-13 |
| NFR-014 备份与留痕 | T-009、T-060、T-094、T-111、T-112 | 备份恢复演练 |
| NFR-015 金额精度 | T-004、T-005、T-006、T-039、T-080 | 8.3-10 |
| NFR-016 下单路径 | T-041 | G-4 |
| NFR-017 汉字支持 | T-005、T-006、T-021、T-025、T-067 | 扩展区汉字用例 |
| NFR-018 时间基准与定时 | T-001（Clock）、T-005、T-008（键集续批，V1.7）及各扫描任务 | 8.3-8（含同一截止时刻 101 条跨批） |
| NFR-019 模型合规 | PRE-01（备案证明）、T-047 | 文档证明 |
| NFR-020 调用预算 | T-047、T-055 | REQ-021-AC12 |

---

## 7. 风险与待确认问题

### 7.1 风险
| # | 风险 | 影响 | 应对 |
|---|---|---|---|
| R-1 | **Sprint 1A 规模大**（48 个任务、79.95 人天，后端 50.0、前端 27.85；用户确认不压缩；V1.2 设计澄清 +1.2；V1.3 CR-T-004 +0.75；V1.4 CR-T-005 前端 +0.75；V1.5 设计澄清 CR-T-006 后端 +0.45；V1.6 设计澄清 CR-T-007 后端 +0.4；V1.7 设计澄清 CR-T-008、CR-T-007 遗留后端 +0.45；V1.8 设计澄清 CR-T-008 遗留、CR-T-132 遗留后端 +0.45；V1.9 设计澄清 T-009 开发、CR-T-009 后端 +1.1；V1.10 CR-T-009 第 2 轮遗留后端 +0.25；V1.11 CR-T-133 遗留后端 +0.1）：PRD 把交易链路、内容后台和全部横切框架都放在 1A | 高：1A 周期长，1B 的 G-1 演示随之后延 | 1A 内分两批；T-012 后两条后端线并行；前端 mock 先行；T-046 / T-047 在 1A 期间并行；每批结束由项目经理复核进度 |
| R-2 | **T-001 处于 2 人天上限**，且是全项目串行瓶颈的起点 | 中：超期直接推迟所有任务 | 已拆出 T-003（部署）、T-004（DTO / 字典 / 错误码）、T-013（行政区划）、T-012（bootstrap 密码）；只引入 T-001 用到的依赖 |
| R-3 | schema.sql / seed.sql 尚未在 MySQL 8.4 上执行过 | 中：DDL 或 CHECK 问题阻塞 T-001 | T-001 首日实测；发现问题走设计澄清由架构师修订，不在开发任务中改表 |
| R-4 | Spring Boot 4.1、mybatis-plus Boot 4 starter、Testcontainers 2.x 兼容性 | 中 | T-001 先跑通最小集成测试；遇到不兼容按 coding-standards 第 10 节走设计澄清，不在业务任务中顺带升级 |
| R-5 | 资金链路复杂（统一支付结果处理、加锁顺序、异常款项退回、取消前确认），集中在 T-033～T-035 | 高：死锁或资金状态不一致 | 必测并发场景写进 DoD；评审从严；预留 1 轮返工时间 |
| R-6 | 大模型输出波动导致 G-2、REQ-019-AC6 / REQ-021-AC4 不稳定（CHG-002 T4） | 高 | T-046 提前试跑；固定表述写进提示词、低温度；版本锁定 |
| R-7 | G-5 (1) 内容准备（≥ 30 条已发布条目、每类 ≥ 2 条）依赖运营，不是开发任务 | 高：1B 演示前不满足则 G-5 不通过、导购来源不足 | PRE-06 列入看板跟踪，1A 结束前开始录入 |
| R-8 | ~~cpolar 取不到真实客户端 IP（GQ-04）~~ | — | **已关闭（V1.2）**：T-003 于 2026-12-05 用两台设备验证取得真实 IP（cpolar 把真实来源追加在 `X-Forwarded-For` 最右侧、伪造无效，CR-T-003 补录；architecture.md V1.4 6.1 / 13.5）；T-055 不设兜底，REQ-016-AC9 经穿透地址验收 |
| R-9 | NFR-019 备案证明、百炼 API Key、Docker Desktop 等前置事项未就绪 | 中：阻塞 T-001 / T-046 | PRE-01～PRE-04 在开工前由项目经理确认 |
| R-10 | Sprint 2 体量也较大（34 个任务、54 人天），售后—结算链路串行长（关键路径累计 35 人天） | 中 | 2-1 / 2-2 分批；T-074 起的售后链优先安排；规划 S2 时按 1A / 1B 实际速度重估 |
| R-11 | ~~设计文档三处说法与本计划任务归属不一致~~（行政区划、真实 IP 验证、演示图片） | — | **已关闭（V1.1）**：架构师在设计澄清 PRE-10 中更正（seed.sql 注释改为 T-013；architecture.md V1.2 起 GQ-04、D-Q3 改为 T-003；database.md V1.2 第 8 节） |
| R-12 | ~~CHG-004 未在 P5 开工前批准~~ | — | **已关闭（V1.1）**：CHG-004 已批准（PRD V1.4），本文件已调整；剩余风险为大模型类 AC 的波动（项 6 正文长度、项 9 旧价复述已改服务端固定回复），见 CHG-004 4.6 TR-1、TR-2，由 T-046 / T-054 评测校准 |
| R-13 | ~~测试工具缺口设计澄清（PRE-10）滞后~~ → **T-131 未在 1A 测试执行前合入** | 中：定时 / 绝对时刻 / 保留期、短信降级、并发 / 性能类用例无法执行，影响 1A 测试准出 | PRE-10 已完成；T-131 不在关键路径上（2.15 人天，V1.11），安排在 1A-1 后半段（T-012、T-010 之后），最晚在 1A-2 结束前合入 |
| R-14 | ~~T-131 工作量可能扩大~~ | — | **已关闭（V1.1）**：设计澄清结论已明确范围（后台空闲超时不新增配置、多实例时钟按 system.md API-404），T-131 定为 1.75 人天；通用 IP 限流归入 T-006（T-006 仍为 2 人天，若开发评估超出，在开发说明中提出并拆分）。**V1.2 补充**：RQ-14 按用户选定的方案 B 由设计澄清解决（API-397 `clock_at` 下限改为 `CLOCK_AT_MIN` = `2026-10-01T00:00:00+08:00`，绝对时刻类用例按 PRD 原日期执行，不再平移 1～3 天），T-131 只改校验常量并补第 3a 步回填与 API-404 回拨错误格式，+0.1 → 1.85；T-006 因请求 ID 贯通、Redis 键前缀与 RISK-09 ① 修复 +0.2 → 2.2（见 R-17） |
| R-15 | **Windows 10 不验收**（用户 2026-12-03 决定）：电脑浏览器（NFR-011）与 Windows 客户端（NFR-012）只在 Windows 11 上验收，而 PRD 写的是「Windows 10 或 11」「Windows 10/11 64 位」 | 中：Windows 10 用户的显示与客户端行为（通知、托盘、安装包）未经验证；与 PRD 字面不一致 | 登记为已知风险；测试报告注明只在 Windows 11 验收；是否通过变更单修改 PRD 的验收口径由项目经理与用户决定 |
| R-16 | ~~设计不一致：自动确认暂停 / 恢复的承担方~~（architecture.md 3.2 写 `FulfillmentAutoConfirmService.pause / resume`，fulfillment.md 第 6 节写「由 aftersale 调用 trade service」） | — | **已关闭（V1.2）**：设计澄清（RISK-07 ①）统一为 trade 的 `TradeOrderService.pauseAutoConfirm / resumeAutoConfirm`，aftersale 在已锁订单事务内直接调用（architecture.md V1.4 3.2、trade.md V1.2 第 6 节、fulfillment.md V1.2 第 6 节、aftersale.md V1.1 1.1）；T-038 不实现暂停 / 恢复，T-077 按此实现 |
| R-17 | 部分任务估算略超单任务 2 人天的粒度上限（T-003、T-042 2.1；T-006、T-011 2.2（V1.2）；T-014 2.25（V1.3）；T-054 2.35；T-004（已完成）、T-088、T-127 2.5；V1.9：T-009 2.5、T-048 / T-049 2.1；V1.10：T-131 2.05；V1.11：T-131 2.15） | 低：单次评审改动量偏大 | T-003、T-042 按原任务执行；T-014 按原任务执行（ArchUnit 规则改造须先于该任务第一个带金额的请求类合入，放在同一分支最省事；也可在同一任务内先单独提交规则改造）；T-006、T-011 按原任务执行（超出部分为设计澄清带来的小改动，与原范围同一代码位置，拆开反而增加评审与依赖）；T-054、T-088、T-127 在「规划下一迭代」细化时评估是否拆分（如 T-127 拆出验签与补查）；**T-009（V1.9）不拆**：增量是已在评审中的同一分支对阻断问题与设计澄清的返工，拆成新任务会让含阻断问题的代码先合入，且新任务仍在关键路径同一位置串行，拆分不缩短工期；第 2 轮评审只复核返工改动；T-048 / T-049 超出 0.1 为重置参与方，按原任务执行；T-131（V1.10 / V1.11）超出部分为同一测试辅助代码位置的评审遗留（重置闸门、API-404 同步扫描与重置第 1 步的等待必须同批合入，拆开反而留下并发窗口），按原任务执行 |
| R-18 | **1A 前端单线负荷**（V1.4）：前端合计 27.85 人天，略超 1A 关键路径 27.75（V1.9 关键路径延至 28.85、V1.12 为 28.95 后不再超出，但余量仅约 1 人天），而前端只有一条开发线 | 中：即使后端按关键路径完成，1A 结束时间也可能由前端决定（尤其 T-041 → T-042 → T-059 这段前端串行链） | 前端在后端瓶颈前段（T-001 → T-012）期间完成可先做的 T-025 admin-ui 脚手架、布局与字数组件（按 mock）；按后端接口就绪顺序排前端任务；1A-1 结束时由项目经理复核前端进度，必要时申请临时增加前端人力或把非 G-1 演示必需的页面（如 T-030、T-045）顺延到 1A 末尾 |
| R-19 | **T-132 / T-133 未在 T-033 开工前合入**（V1.5；V1.8 扩展）：T-033（1A 关键路径）及其余 8 个使用 `IdempotentExecutor` 的任务依赖 T-132；T-133（幂等占位归属）是 T-033 的软前置、T-034 / T-035 的硬前置（集成测试基类守卫须先于真实到期任务） | 中：T-033 / T-034 / T-035 开工受阻，或按旧幂等占位语义实现后返工 | **T-132 已完成**（2026-12-09）。T-133 只依赖已合入的 T-006、0.65 人天，按依赖最早第 7.35 人天完成，距 T-033 最早开工（第 17.25 人天；V1.9 后移到第 18.35 人天）约 9.9 人天余量（V1.9 约 11 人天）；项目经理在 T-012 合入前复核 T-133 进度 |
| R-20 | **T-012 实现前，test 环境 API-397 重置后种子运营 / 商家账号没有密码哈希**（V1.9：重置清空全部表后，密码哈希改由 T-012 的重置参与方在第 5 步写入；T-012 合入前没有参与方） | 中：1A E2E 中商家 / 运营登录用例在重置后失败，测试工程师须重启应用（启动时 bootstrap 补写密码）后再执行，影响用例编排与执行效率 | T-012 DoD 含「重置后可登录」集成测试；T-012 在关键路径上、预计 1A-1 中段合入，在此之前测试编排按「重置 → 重启应用」处理并在测试报告注明；项目经理把此口径同步给测试工程师；T-012 合入后关闭 |

### 7.2 已确认决定（用户 2026-12-03；V1.2 补 2026-12-05 两项）
| # | 原待确认问题 | 决定 | 落实位置 |
|---|---|---|---|
| Q-1 | 计划版本号 | 1A v0.1.0、1B v0.2.0、S2 v0.3.0、S3 v0.4.0、S4 v1.0.0 | 第 1 节 |
| Q-2 | Sprint 1A 是否压缩 | 不压缩，保持 PRD 划分（原 71.5 人天）；另后补 T-131（1.5 人天） | 第 1 节、R-1 |
| Q-3 | 设计文档三处说法不一致 | 以本计划为准，记入风险，待架构师下次设计澄清时同步 | R-11 |
| Q-4 | T-001 / T-002 验收是否排除 `tests/` 与客户端命令 | 排除 | T-001、T-002 DoD |
| Q-5 | T-046 代码是否合入 | 只出验证报告，不合入 develop | 0.1、第 5.1 节 T-046 |
| Q-6 | 人力配置 | 2 条后端 + 1 条前端；1A 按关键路径约 5～6 周（工作日） | 0.1 |
| — | 测试提出的 PRD 歧义 | 合并发起 CHG-004，P5 开工前完成 | PRE-09、R-12 |
| — | 测试工具缺口 | 架构师设计澄清；实现落 T-131 与 T-034 | PRE-10、T-131、T-034、R-13 |
| — | REQ-007-AC2 / REQ-017-AC9 / REQ-014-AC7 | 分别改 S4 验收 / 改 S2 验收 / 由 T-055 预置数据、1B 验收 | 第 1 节说明、T-098、T-102、T-053、T-055、第 6.1 节 |
| — | Windows 10 | 不验收，登记风险 | R-15、第 6.3 节 |
| — | CHG-004（用户 2026-12-03 批准） | 16 项按推荐口径；按第 4.4 节调整估算与关联需求 | V1.1 修订记录、第 1 节、各任务 |
| — | 通用 IP 限流与客户端 IP 解析器归属（PRE-10） | 归入 T-006（架构师推荐 A） | T-006、T-131 |
| — | RQ-14：API-397 `clock_at` 下限晚于部分绝对时刻类 AC（用户 2026-12-05 选定方案 B） | 下限改为 `CLOCK_AT_MIN` = `2026-10-01T00:00:00+08:00`，相关用例按 PRD 原日期执行（设计澄清 system.md V1.3） | T-131、R-14 |
| — | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07）（用户 2026-12-05 确认） | 按 architecture.md V1.4 13.11 落实到 1A 任务；Nginx `request_id` 小修并入 T-006 | V1.2 修订记录、第 6.2 节 |

### 7.3 新的待确认问题
无。
