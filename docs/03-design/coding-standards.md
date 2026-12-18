# 编码规范 — 砚台文化电商平台（Java 21 + Spring Boot 4.1 + MyBatis-Plus + MySQL 8.4 + Redis 8 + RabbitMQ 4 / Vue 3 + TypeScript + Vite / Electron）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.14 |
| 状态 | 已评审 |
| 负责角色 | 架构师 |
| 依据 | 设计澄清（T-014 开发）与代码评审 CR-T-014 第 1 轮问题 3：api.md 1.5 / V1.15 1.9、api/product.md V1.2、architecture.md V1.23 13.27；CHG-005 联动：PRD V1.5、api/system.md V1.13 4.5、architecture.md V1.19 ADR-017；设计澄清（T-009 开发 / CR-T-009 第 1 轮意见 4、问题 1）：代码评审记录 docs/05-dev/reviews/CR-T-009.md、api.md V1.10 2.2、api/system.md V1.7 第 1 节、database.md V1.7 4.48；设计澄清（CR-T-008 遗留、CR-T-132 遗留）：代码评审记录 docs/05-dev/reviews/CR-T-008.md 第 2 轮问题 10、CR-T-132.md 第 1 轮建议 1～3、api.md V1.9、architecture.md V1.10；设计澄清（CR-T-008、CR-T-007 遗留）：代码评审记录 docs/05-dev/reviews/CR-T-008.md 第 1 轮、CR-T-007.md 第 2 轮与补充复核、architecture.md V1.9、database.md V1.6；设计澄清（CR-T-007）：代码评审记录 docs/05-dev/reviews/CR-T-007.md 第 1 轮、architecture.md V1.8、database.md V1.5；设计澄清（CR-T-006）：代码评审记录 docs/05-dev/reviews/CR-T-006.md、api.md V1.8、architecture.md V1.7；设计澄清（T-005 开发）：api.md V1.7、architecture.md V1.6；设计澄清（CR-T-004 建议 14）；设计澄清（CR-T-004）：代码评审记录 docs/05-dev/reviews/CR-T-004.md 第 1 轮、api.md V1.6；设计澄清（T-004 开发）：architecture.md V1.5；设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07）：architecture.md V1.4、api.md V1.4；CHG-004 联动：PRD V1.4、architecture.md V1.3、api/guide.md V1.2、api/trade.md V1.1；原依据：概要设计 architecture.md V0.5、数据库设计 database.md V0.5、接口设计 api.md V0.4、技术评审记录 reviews/design-review-v0.4.md、变更单 CHG-002 第 4.1 节、用户 2026-11-25 选型决策 |
| 更新日期 | 2026-12-18 |

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-25 | 初稿：通用原则（含 CHG-002 的 3 条通用规则）、命名、前后端分层职责与模块依赖、异常与日志、数据库访问与事务、接口实现、业务规则实现约定、测试规范（含 CHG-002 36 种组合表驱动测试）、质量工具与命令、依赖管理、安全编码清单 | 架构师 | CHG-002（要点 0-1、1-5、2-3、3-1） |
| V0.2 | 2026-11-25 | 按用户 2026-11-25 选型决策修订（引入 Redis 7.4 与 RabbitMQ 4）：通用原则增加第 8 条「数据库为准」；命名增加消费者、事件类型、RabbitMQ 对象、Redis 键；分层增加 consumer 入口与「业务模块不直接使用 RedisTemplate / RabbitTemplate」；5.6 可靠副作用改为事务外发表；第 7 节拆为 7.1 业务规则、新增 7.2 Redis 使用规范、7.3 消息与事件规范；测试增加 Testcontainers Redis / RabbitMQ 与事件、降级必测场景；依赖与安全清单同步 | 架构师 | — |
| V0.3 | 2026-11-26 | 按用户 2026-11-26 决策（Q-10）把 Redis 版本由 7.4 改为 8.x：标题、8.1 集成测试容器、第 10 节依赖清单中的 Redis 镜像；其余规范不变 | 架构师 | — |
| V0.4 | 2026-11-28 | 处理技术评审意见（design-review-v0.4）：5-3 标准品扣减带商品在售与价格条件（TL-A08、PM-D07）；5-4 全局加锁顺序与支付结果处理顺序（TL-A01 / B01）；5-10 扫描写法改为无锁取 ID + 逐条 SKIP LOCKED（TL-A02）；5-11 / 6-9 Clock 截断到秒（TL-A05）；5-15 outbox 租约投递（TL-A06）；2 节接口字段与列名同名（TL-B04）；3.1 common 鉴权经 `SessionResolver` 端口（TL-A13）；6-1 幂等占位可前置（TL-B09）；8.3 补并发与种子必测场景；第 10 节依赖按 Spring Boot 4 / Testcontainers 2 的实际坐标更正（TL-A10）；TL-A15 过期表述更正 | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-12-03 | CHG-004 联动（已批准，PRD V1.4）：7.1「导购提示词」行改为按 `manifest.yaml` 标注 private / public、固定表述只在 public 文件 `fixed-statements.yaml`、private 文件用占位键，并要求 `PromptManifestTest`（项 4）；新增「完成订单」行：只能经 `TradeOrderService.completeReceipt`（项 14）；新增「导购计时与长度」行：P-13 整体计时器、正文 500 字目标、`max_tokens` 只作保护、`finish_reason` 留痕（项 5、6）；8.3 第 8 条补 API-202 截止判断的 4 个集成测试（项 14），第 14 条补导购整体计时、追问旧价固定回复、推荐条件硬过滤、FS-42 的单元测试（项 5、8、9） | 架构师 | CHG-004 |
| V1.2 | 2026-12-05 | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07）：(1) 4.1 新增 4.1.1 `BizException` 结构化 `data` 定稿（`of(...).with(key, value)`、`invalidField(s)`、`ErrorCode` 声明 `data` 键、`FieldErrorItem` 移到 `common/error`、序列化与前端读取方式），替代按位置传参；(2) 6-8 请求金额以 `BigDecimal` + `@MoneyInput` 接收（只接受 JSON 字符串）；(3) 第 9 节登记 `*.cmd` / `*.bat` 保留 CRLF 的例外；(4) 第 10 节补入 7 个前端开发依赖与 `.npmrc` 约定，Redis 测试镜像改为锁定标签；(5) 第 11 节登记 dev 缺省口令例外、按 profile 的允许来源与受信转发头 | 架构师 | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07） |
| V1.3 | 2026-12-07 | 设计澄清（T-004 开发）：3.1 domain 行与「模块依赖方向」段补跨模块共用枚举的放置规则——默认放所属模块 `domain`，最下层使用方低于所属模块时下移到 `common/dict`（目前只有 `ProductCategory`，architecture.md V1.5 3.2）；common 行补「只放纯枚举，不带业务规则」 | 架构师 | 设计澄清（T-004 开发） |
| V1.4 | 2026-12-07 | 设计澄清（CR-T-004 第 1 轮待确认 1、3、4 与问题 2～4、9、12）：(1) 6-8 改写——查询金额由 `common/web` 的 `MoneyInputQueryInterceptor` 按原始字符串校验（不用格式化器，Spring 转换失败会回退 `CustomNumberEditor`），查询金额**只能用显式 `@RequestParam`** 接收，带 `@MoneyInput` 字段的类只能作 `@RequestBody`；拦截器顺序常量 `InterceptorOrders`（认证 100 → 查询金额 200），未登录带非法金额得 40101；对应 ArchUnit 规则；(2) 6-8 新增出参小数位：默认 2 位，例外字段用 `@DecimalScale(n)`（目前只有 `cost_amount`，6 位），默认规则遇到会改变数值的舍入时 HALF_UP 输出并记 ERROR，不报错；非金额小数不用 `BigDecimal`；(3) 新增 6-13「响应 DTO 的视图字段与三态」：视图外 Java `null` + `NON_NULL` 不输出、视图内可空字段 `Optional`，只经按视图 / 场景的静态工厂构造，标注 `@ViewShaped` 并由 ArchUnit 约束；(4) 新增 6-14 请求 DTO 字段一律包装类型；(5) 4.2 / 第 11 节：含完整手机号或地址的 record 必须覆盖 `toString()`；(6) 8.4 新增「以设计文档为期望的守卫测试」必须解析文档（限定 `database.md`、`api.md`、`api/*.md`），不得手抄 | 架构师 | 设计澄清（CR-T-004） |
| V1.5 | 2026-12-07 | 设计澄清（CR-T-004 建议 14）：6-8 请求体子结构的金额约束——子结构优先写成请求类的嵌套类，需要跨请求复用时写成顶层 `XxxInput`；ArchUnit 规则 (b) 改为「从请求类出发**按字段类型可达**（含集合 / 数组元素与泛型实参）的所有项目内类型，其 `BigDecimal` 字段必须带 `@MoneyInput`」，并禁止请求中出现以金额为元素的容器（`List<BigDecimal>` 等）；规则 (d) 同步覆盖可达子结构；第 2 节 DTO 命名补 `Input`；规则改造归属 T-014（首个带金额请求体的后端任务） | 架构师 | 设计澄清（CR-T-004 建议 14） |
| V1.6 | 2026-12-08 | 设计澄清（T-005 开发）：(1) 3.2 新增 `packages/admin-ui`（商家后台与运营后台共用的 Element Plus 组件与后台布局，含码点计数的字数限制输入组件），写明 shared / admin-ui / 各应用 components 的放置规则；(2) 3.2 新增「前端请求约定」：`Idempotency-Key` 只由调用方显式传入、非统一结构响应按 50301 + `is_network_error`、写操作不自动重试（api.md V1.7 1.4、1.8）；(3) 6-1 补后端 `Idempotency-Key` 只在 5 个声明接口读取与校验、其他接口忽略，不得用全局过滤器 / 拦截器校验；(4) 第 10 节前端依赖中 dayjs 改为可选——shared 的北京时间格式化用原生 `Date` + 固定 +8 实现，应用层确有需要时再引入（CR-T-005 建议） | 架构师 | 设计澄清（T-005 开发） |
| V1.7 | 2026-12-08 | 设计澄清（CR-T-006）：(1) 6-1 新增幂等执行的有效期与失败处理——「处理中」占位 60 秒、首次结果 10 分钟（只在占位仍存在时写入），业务成功后结果序列化或写入失败时尽力删除占位，并列出必测场景（api.md V1.8 1.8）；(2) 7.2 第 5 条补「周期性重试与探测失败不记 WARN / ERROR」，新增第 7 条 Pub/Sub 订阅登记与恢复（先静默探测再登记、监听容器指数退避 5→60 秒不限次数、不得调低第三方日志级别，architecture.md V1.7 3.9.4）；(3) 第 11 节补：测试辅助令牌只读 `inkstone.test-support.token`，判定只有一份 | 架构师 | 设计澄清（CR-T-006） |
| V1.8 | 2026-12-08 | 设计澄清（CR-T-007）：(1) 4.2 新增「健康指标」规则——不得向健康端点抛出异常；Redis / RabbitMQ 健康指标共用故障状态与退避、退避期内不连接、自身不记 WARN / ERROR（architecture.md V1.8 6.3）；(2) 7.3-5 确认时机明确为容器 `AUTO` 确认并写明约束，新增 7.3-9 监听容器工厂与定制器唯一口径（architecture.md V1.8 3.9.3）；(3) 7.3-2 补「新增事件类型同时新增迁移重建 CHECK」，8.3-12 补事件类型目录守卫测试，8.3-13 补健康检查必测场景 | 架构师 | 设计澄清（CR-T-007） |
| V1.9 | 2026-12-09 | 设计澄清（CR-T-008、CR-T-007 遗留）：(1) 4.2 MDC 改为 5 个固定字段与行格式（architecture.md V1.9 6.3），扫描批次结果有落库才记 INFO；(2) 5-10 取 ID 统一 `ORDER BY 截止列, id` 并改为键集续批、结束条件「取不满或 20 批」，`DeadlineJob` 契约随之调整；自动运行开关 `inkstone.scheduler.deadline-scan.auto-startup`；(3) 5-15 登记取批事务 READ COMMITTED 及原因，禁止回退；(4) 7.2-5 日志量按「具备独立恢复逻辑的组件」计数，新增 7.2-8 Lettuce 重连退避 5→60 秒；(5) 8.3-8 补扫描器续批与开关必测场景 | 架构师 | 设计澄清（CR-T-008）、设计澄清（CR-T-007 遗留） |
| V1.10 | 2026-12-09 | 设计澄清（CR-T-008 遗留、CR-T-132 遗留）：(1) 8.1 新增「完整上下文集成测试的基类」——启动完整应用上下文的集成测试必须继承 `IntegrationTestBase` 体系，不得另写 `@SpringBootTest`，由单独的 ArchUnit 测试类（`ImportOption.OnlyIncludeTests`）守卫；第 9 节 ArchUnit 行同步（CR-T-008 第 2 轮问题 10）；(2) 6-1 幂等占位改为**带本请求标识**：占位值 `P` + UUID，写首次结果与删除占位用 Lua 比较后替换 / 比较后删除，只作用于本请求自己的占位（api.md V1.9 1.8，CR-T-132 建议 3）；业务失败分支删除占位改用 `releaseQuietly`，不让 Redis 命令错误盖掉业务错误码（建议 1）；写结果失败两类路径的 Javadoc 口径（建议 2）；补必测场景 | 架构师 | 设计澄清（CR-T-008 遗留、CR-T-132 遗留） |
| V1.11 | 2026-12-09 | 设计澄清（T-009 开发 / CR-T-009 第 1 轮）：(1) 7.1 新增「操作日志」行：操作人只经 `Operator` 工厂、写入只经 `OperationLogWriter`，ArchUnit 限制 `OperationLog.setOperatorName` 只由 `OperationLogService` 调用；(2) 7.1 新增「按路径工作的过滤器」行：不得用原始 `getRequestURI()` 做前缀判断，测试辅助路径用 `common/web` 唯一判定工具（api/system.md V1.7 第 1 节），含 `;` / `%` 的路径已由最早的过滤器拒绝（api.md V1.10 2.2）；(3) 测试工具表 ArchUnit 行同步 | 架构师 | 设计澄清（T-009 开发）、CR-T-009 |
| V1.12 | 2026-12-16 | 设计澄清（CR-T-010 第 2 轮）：第 11 节上传文件一条补充——图片与视频解析库只能在 `com.inkstone.system.media` 包（子进程内运行）中使用，由 ArchUnit 检查（architecture.md ADR-016） | 架构师 | 设计澄清（CR-T-010 第 2 轮） |
| V1.13 | 2026-12-17 | CHG-005 联动（已批准，PRD V1.5 NFR-021）：第 11 节新增「上传内容只保存去除隐私信息后的文件」；8.3 新增第 15 条必测场景 | 架构师 | CHG-005 |
| V1.14 | 2026-12-18 | 设计澄清（T-014 开发）：(1) 5-9 分页改为「`PageQuery` + 同条件计数 + `clampTo` + `LIMIT / OFFSET`」，不使用 MyBatis-Plus 分页插件（其越界处理回到第 1 页，与 api.md 1.5「返回最后一页」不符，且需另加 jsqlparser 依赖）；(2) 6-2 枚举白名单允许请求体字段直接声明为 Java 枚举（满足 4 个前提），写明不在白名单内的子集（如列表状态不含 `DELETED`）仍用 `String` + 显式转换；**同日按代码评审 CR-T-014 第 1 轮问题 3 补充（不再升号）**：(3) 新增 6-15「商家端店铺拦截器」——`@RequiresShop` / `ShopAccess` / 端口 `MerchantShopResolver`，拦截器顺序常量增 `MERCHANT_SHOP = 150`，service 不再自行查询当前商家店铺；6-8 拦截器顺序同步；**T-014 返工后补登（不再升号）**：(4) 6-15 `ShopAccess` 增加 `shopName`（操作日志商家展示名）；(5) 6-8 (b) 沿父类链展开，可达字段类型为接口 / 抽象类判违规（CR-T-014 问题 7） | 架构师 | 设计澄清（T-014 开发）、CR-T-014 |

---

## 1. 通用原则
1. **可读性优先**：代码给人读；一个方法只做一件事，超过 60 行先考虑拆分。
2. **注释只写「为什么」**，不写「做了什么」；引用规则来源时写需求编号，如 `// REQ-034 规则 3：发货前退款孤品只能选「其他」`。
3. **满足需求的最简单实现**：不为不存在的需求预留扩展点；需要扩展时走设计澄清。
4. **规则集中**：同一条业务规则只在一处实现（domain 的纯函数或常量），页面、接口、定时任务都调用它。
5. 以下三条是**硬性规则**（CHG-002 要点 0-1），代码评审逐条检查：
   - **R1 枚举类入参一律在服务端做白名单校验**，不信任页面上的选项。
   - **R2 业务校验先于一切副作用**（外部调用、加锁、库存、计数、消息、推送）；校验不通过时不得留下任何副作用。
   - **R3 用户看到的错误提示由错误码映射到统一文案**；测试按错误码判定，不按文案字面判定。
6. **身份只取自登录态**：任何接口、任何导购逻辑都不采信请求体或对话中的用户标识（NFR-007、REQ-021 规则 2）。
7. **时间只取自注入的 `Clock`**，金额只用 `BigDecimal`，长度只按 Unicode 码点（第 7 节）。
8. **数据库是业务状态的唯一来源**：一致性只靠数据库事务、行锁、条件更新、唯一约束；Redis 只做缓存、限流、共享计数与易失广播，RabbitMQ 只承载已提交事务的异步副作用。任何功能都不得因为 Redis 或 RabbitMQ 不可用而写出错误数据（architecture.md 3.9）。

---

## 2. 命名规范
| 对象 | 规则 | 示例 |
|---|---|---|
| Java 包 | 全小写，`com.inkstone.<模块>.<层>` | `com.inkstone.trade.service` |
| 实体类 | 表名去掉模块前缀后的 PascalCase | `trd_order` → `Order`；`as_aftersale` → `Aftersale`；`shop` → `Shop` |
| 枚举类 | 业务名 + 含义，值为 database.md 第 5 节编码 | `OrderStatus.PENDING_PAYMENT`、`AftersaleReason.SEVEN_DAYS` |
| Controller | `{端}{资源}Controller`，端为 Buyer / Merchant / Ops / Callback | `BuyerOrderController`、`OpsSettlementController`、`PaymentCallbackController` |
| Service | `{资源}{用例}Service`，按用例拆分，不做万能 Service | `OrderSubmitService`、`OrderCancelService`、`AftersaleApplyService` |
| 监听端口 | `{对象}{事件}Listener` / `{对象}Guard`，放在下层模块的 `port/` | `OrderLifecycleListener`、`OrderPaymentGuard` |
| Mapper | `{实体}Mapper`；XML 放 `resources/mapper/<模块>/` | `OrderMapper`、`mapper/trade/OrderMapper.xml` |
| DTO | 请求 `{动作}{资源}Request`（请求体子结构优先为其嵌套类，复用时顶层 `{资源}Input`，6-8），响应 `{资源}{视图}Response` | `CancelOrderRequest`、`CreateOrderRequest.Item`、`SkuInput`、`OrderDetailResponse` |
| 方法 | 小驼峰，动词开头；查询 `get/find/list/count`，状态变更用业务动词 | `cancelByBuyer`、`markPaid`、`listSettleable` |
| 变量 / 字段 | 小驼峰；布尔用 `is/has/can` 前缀并用包装类型 `Boolean`（映射 `is_` 列） | `isDefault`、`hasActiveAftersale` |
| 常量 | `UPPER_SNAKE_CASE` | `MAX_ADDRESS_COUNT = 20` |
| 错误码 | `ErrorCode` 枚举常量 = 模块 + 含义，值见 api.md 第 2 节 | `TRADE_CANCEL_REASON_REQUIRED(18001)` |
| 测试类 | 单元 `XxxTest`，集成 `XxxIT`，架构 `XxxArchTest` | `AftersaleReasonPolicyTest`、`OrderSubmitConcurrencyIT` |
| MQ 消费者 | `{处理内容}Consumer`，放模块的 `consumer/` 目录 | `NoticeEventConsumer`、`RefundRequestedConsumer` |
| 事件类型 | `{聚合}.{事件}`，小写下划线，值见 database.md 5.19；Java 常量放 `common/event/EventTypes` | `order.paid`、`aftersale.status_changed` |
| RabbitMQ 对象 | 交换机 / 队列 `inkstone.<名称>`，死信 `inkstone.<队列>.dlq` | `inkstone.events`、`inkstone.notice` |
| Redis 键 | `ink:{env}:{模块}:{用途}:{标识}`，常量集中在 `common/redis/RedisKeys` | `ink:demo:guide:rl:user:123` |
| 测试方法 | 英文小驼峰描述行为 + `@DisplayName` 写中文并带验收编号 | `@DisplayName("REQ-029-AC7 原因不在白名单时不取消、不调用通道")` |
| 前端文件 / 目录 | 目录 kebab-case；Vue 组件 PascalCase；页面组件以 `Page` 结尾 | `pages/order/OrderDetailPage.vue`、`components/OrderCard.vue` |
| 前端路由 | 路由 `name` 用 PascalCase，`meta.pageId` 写 PG 编号 | `{ name: 'OrderDetail', meta: { pageId: 'PG-021' } }` |
| 组合式函数 / Store | `useXxx`；Pinia store 文件名为业务名 | `useCountdown.ts`、`stores/cart.ts` → `useCartStore` |
| 前端接口函数 | 动词 + 资源，放 `packages/shared/src/api/<分组>.ts` | `cancelOrder()`、`listOrders()` |
| TS 类型 | PascalCase；**接口类型字段保持 snake_case**，与契约一致，不做命名转换 | `interface OrderDetail { order_no: string; pay_deadline: string }` |
| CSS 类名 | kebab-case；状态类 `is-xxx` | `.order-card`、`.is-red` |
| 数据库对象 | 见 database.md 1.2 | — |
| 接口路径 | 见 api.md 1.1 | — |
| 接口字段 | **与数据库列名同名**（TL-B04，以库为准）；只在接口出现的派生值写清计算方法、不落库 | `cs_hours`、`buyer_remark`、`settle_base_amount`、`is_ever_ordered` |
| 资源主键 | 响应中写 `<资源>_id`；店铺对象统一为 `ShopBrief`（api.md 1.4） | `order_id`、`shop: {shop_id, shop_name}` |
| Git 分支与提交 | 见 CLAUDE.md「Git 规范」 | `feature/T-012-order-cancel` |

---

## 3. 分层职责

### 3.1 后端
| 层 | 职责 | 可以 | 不可以 |
|---|---|---|---|
| controller | 接收请求、格式校验、取当前身份、调用 service、组装响应 | Bean Validation 注解；调用**本模块** service；返回统一响应 | 写业务规则；访问 mapper；开事务；调用其他模块；捕获异常吞掉 |
| consumer | RabbitMQ 消费入口：解析消息信封、调用本模块 service、处理成功后确认 | 调用**本模块** service；日志记录 `event_id` | 写业务规则；访问 mapper；吞掉异常后照常确认（失败必须抛出以便重投 / 进死信） |
| service | 用例编排与事务边界；业务校验；调用 domain 规则；读写本模块 mapper；调用下层模块 service 与 integration 端口 | `@Transactional`；条件更新与行锁；在事务内经 `EventPublisher` 发布事件；经 `common/redis` 接口使用缓存、限流、幂等键；调用下层模块 service | 调用上层模块（只能通过下层定义的监听端口反向通知）；直接使用其他模块的 mapper 或实体写库；在持有行锁的事务里调用外部服务 |
| domain | 实体、枚举、状态转换表、纯规则函数（原因矩阵、佣金计算、截止时刻计算、可申请判定） | 纯 Java；被单元测试直接覆盖 | 依赖 Spring、mapper、integration；读系统时间（时间由参数传入） |
| mapper | 数据访问（MyBatis-Plus + XML） | 参数化 SQL；条件更新返回影响行数 | 业务判断；`${}` 拼接用户输入 |
| dto | 请求 / 响应对象 | 校验注解、脱敏注解 | 暴露实体内部字段（密码哈希、令牌摘要等） |
| integration | 外部能力端口与适配器 | HTTP 调用、验签、报文转换、超时与重试 | 业务规则；访问业务表 |
| scheduler | 定时触发扫描任务 | 调用各模块 service 的到期处理方法 | 写业务逻辑 |
| common | 横切工具（鉴权拦截器经 common 定义的 `SessionResolver` 端口查询会话，由 account 实现，TL-A13）；`common/dict` 放 `DictEnum`、白名单转换与跨模块共用的固定枚举（只放纯枚举、不带业务规则；目前只有 `ProductCategory`）；`common/event`（事务外发表与投递）、`common/redis`（Redis 能力接口与降级实现）是业务代码使用 RabbitMQ 与 Redis 的**唯一入口** | 被所有层使用 | 依赖任何业务模块 |

**模块依赖方向**（architecture.md 3.2）：`guide → cs → supervise → settlement → aftersale → fulfillment → payment → trade → cart → catalog → knowledge → culture → product → shop → account → message → system → integration / common`，只允许左侧调用右侧；下层需要通知上层时由下层定义监听端口、上层实现。**枚举放置**：枚举放所属模块的 `domain`；若某个下层模块也要使用（例如 shop 的入驻主营类目要用商品类目），把该枚举下移到 `common/dict` 并由架构师在 architecture.md 3.2 登记，不在下层复制同值枚举、不用裸字符串绕过白名单（V1.3）。**只读查询例外**：列表、搜索、台账汇总、监管筛选可以在本模块 mapper XML 中 JOIN 下层模块的表（只读）；写操作与业务判定必须经所属模块 service（代码评审检查）。**业务模块不得直接注入 `RedisTemplate`、`StringRedisTemplate`、`RabbitTemplate`**，只能使用 `common/redis` 与 `common/event` 的接口。以上分层与依赖规则由 `backend/src/test/java/com/inkstone/architecture/` 下的 ArchUnit 测试强制执行，违反即构建失败。

### 3.2 前端
| 层 | 职责 | 可以 | 不可以 |
|---|---|---|---|
| pages | 路由级页面：取数、组合组件、处理页面四态（ux-spec 6.12） | 调用 shared 的 api 函数与 store | 写业务资格判定（以接口返回的 `can_xxx` / `xxx_disabled_reason` 为准）；硬编码错误文案 |
| components | 展示与交互组件，通过 props / emits 通信 | 调用 composables | 直接调用接口 |
| composables | 可复用逻辑：倒计时（基于 `server_time`）、上传、SSE、码点计数、防重复点击 | 调用 shared 工具 | 持有全局状态 |
| stores（Pinia） | 跨页面状态：当前用户、购物车角标、导购面板、未读数 | 调用 api | 缓存需要实时性的数据（价格、库存、订单状态） |
| packages/shared | 接口客户端、类型、错误码映射、枚举中文名、金额 / 时间 / 脱敏格式化、WS / SSE 客户端 | 被三个应用与 desktop 引用 | 依赖任何应用或 UI 组件库 |
| packages/admin-ui（V1.6） | 商家后台与运营后台共用的 Element Plus 组件：后台布局（顶栏 + 左侧菜单 + 面包屑）、通用「页面不存在」页、后台基础样式、**字数限制输入组件**（按 Unicode 码点计数并显示「已输入 / 上限」，替代 Element Plus `show-word-limit` 的 UTF-16 计数，NFR-017）；以后 merchant 与 ops 都要用的后台组件放这里 | 依赖 shared、vue、element-plus；被 merchant、ops 引用 | 被 buyer 或 desktop 引用；依赖任何应用；调用具体业务接口、写业务规则（只通过 props / emits 通信） |
| apps/desktop | Electron 主进程与预加载脚本 | 窗口、托盘、通知、外链、本地设置 | 业务逻辑；向页面暴露 Node 能力（只通过白名单 API） |


**放置规则**（V1.6）：与 UI 无关的逻辑（码点计数函数、格式化、错误码、接口客户端）放 `packages/shared`，三端共用；依赖 Element Plus 的后台组件放 `packages/admin-ui`；只有一个应用使用的组件放该应用的 `src/components`。买家端不用 Element Plus（自建响应式组件），其字数计数组件放 `apps/buyer/src/components`，计数调用 shared 的码点计数函数。同一组件在 merchant 与 ops 中出现第二份拷贝视为代码评审问题。

**前端请求约定**（V1.6，api.md V1.7）：
1. 所有接口调用经 shared 的 `createApiClient`；页面不直接用 `fetch` / `axios`。
2. `Idempotency-Key` 只由调用方显式传入，且只用于 api.md 1.8 登记的 5 个接口（API-148 / 231 / 237 / 271 / 303），这 5 个接口的封装函数把键作为必填参数；其他请求不带该头。键的生成与沿用规则见 api.md 1.8。
3. 拿不到统一结构的响应（断网、代理 / 穿透返回的 HTML 等）按 50301 抛 `ApiError`（`is_network_error = true`，`http_status` 为实际状态，未到达服务端为 0）；主动取消原样抛出、页面忽略（api.md 1.4）。
4. 写操作与读操作都不自动重试；失败时恢复按钮、保留输入（ux-spec 6.6），由用户再次提交。

---

## 4. 异常处理与日志

### 4.1 异常
- 业务拒绝统一抛 `BizException`；`ErrorCode` 枚举持有错误码、HTTP 状态、文案模板与 `data` 键集合，是文案与键名的唯一来源（R3）。结构见 4.1.1（V1.2 定稿，替代原 `BizException(ErrorCode, Object... args)` 按位置传参的写法）。
- 参数格式错误由 Bean Validation 产生，全局处理器转为 40001 + `errors[]`；service 中发现的字段级问题（如售后原因不在 6 项枚举内）用 `BizException.invalidField(...)` 抛出，同样得到 40001 + `errors[]`。框架异常的归类见 api.md 2.2「框架层错误的归类」。
- 外部能力失败（超时、不可用、验签失败）由适配器抛 `ExternalServiceException`，service 转为本模块 `MM5xx` 码；**不向用户暴露外部报文**。
- 全局异常处理器（`common/web`）：业务异常 → 对应码；未预期异常 → 50000，记录 ERROR 日志与完整堆栈，响应不含堆栈和内部信息。
- 禁止：捕获后吞掉（`catch (Exception e) {}`）；用异常做正常流程控制；在 controller 里 try-catch 业务异常。
- 条件更新影响 0 行时，抛本模块「已被处理 / 状态已变化」码（`MM409` 或 `MM410～499`），不要静默成功。

#### 4.1.1 `BizException` 与结构化 `data`（V1.2 定稿，CR-T-001 澄清 5；T-004 实现）
**Java 结构**（`common/error`，均不依赖 `common/web`）：

```java
// 字段级错误（api.md 1.4）。由 common/web 的 ApiResponse.FieldErrorItem 迁移到此处，ApiResponse.errors 改用本类型
public record FieldErrorItem(String field, String code, String message) {}

public enum ErrorCode {
    // 构造参数：码、HTTP 状态、文案模板、data 键（文案中的 {占位符} 必须全部列入；无 data 的码不写）
    TRADE_STOCK_INSUFFICIENT(18003, HttpStatus.UNPROCESSABLE_CONTENT, "库存不足，当前仅剩 {available} 件", "available"),
    TRADE_ORDER_COMPLETED(18413, HttpStatus.CONFLICT, "订单已完成", "complete_method"),
    TRADE_ORDER_ITEMS_INVALID(18011, HttpStatus.UNPROCESSABLE_CONTENT, "部分商品无法下单，本次未生成任何订单", "problem_items"),
    ...;
    ErrorCode(int code, HttpStatus httpStatus, String messageTemplate, String... dataKeys) { ... }
    public Set<String> getDataKeys() { ... }      // 不可变，按声明顺序
}

public class BizException extends RuntimeException {
    private final ErrorCode errorCode;
    private final Map<String, Object> data = new LinkedHashMap<>();   // 允许 null 值；保持放入顺序
    private final List<FieldErrorItem> fieldErrors;                  // 只在 PARAM_INVALID 时非空

    public BizException(ErrorCode errorCode)                        // 无 data
    public static BizException of(ErrorCode errorCode)              // 同上，便于链式
    public BizException with(String key, Object value)              // 放入一个 data 键，返回 this
    public static BizException invalidField(String field, String code, String message)   // 40001，单字段
    public static BizException invalidFields(List<FieldErrorItem> errors)                // 40001，多字段
    public ErrorCode getErrorCode()
    public Map<String, Object> getData()                            // 只读视图；无 data 时为空 Map
    public List<FieldErrorItem> getFieldErrors()                    // 非 40001 时为空 List
    @Override public String getMessage()                            // 用 data 中同名键渲染文案模板（每次调用时渲染）
}
```

**用法**：

```java
throw BizException.of(ErrorCode.TRADE_STOCK_INSUFFICIENT).with("available", available);
throw BizException.of(ErrorCode.TRADE_ORDER_COMPLETED).with("complete_method", order.getCompleteMethod());
throw BizException.of(ErrorCode.TRADE_ORDER_ITEMS_INVALID).with("problem_items", problems); // List<ProblemItem>（record）
throw BizException.invalidField("reason", "REQUIRED", "请选择售后原因");                       // api.md 2.4
```

**规则**：
1. **键名**：snake_case 字面量，与 api.md 2.5 逐字一致（Map 的键不经过 Jackson 命名策略转换，必须直接写 snake_case）；文案占位符名 = 键名，文案中的变量同时出现在 `data` 中。
2. **值类型**：`String`、`Integer` / `Long`、`Boolean`、`BigDecimal`（只用于金额，序列化为 2 位小数字符串）、`OffsetDateTime`（序列化为 `+08:00`）、枚举（序列化为编码，即常量名）、以上类型的 `List`、以及字段为上述类型的 `record`（经全局 snake_case 命名策略序列化，如 `ProblemItem(Long skuId, String problem, Integer available, BigDecimal currentPrice)` → `{sku_id, problem, available, current_price}`）。不放实体、`Map` 嵌套、令牌、完整手机号与地址。
3. **文案渲染**：`BigDecimal` 按 2 位小数（与 JSON 一致，如 `6900.00`），`OffsetDateTime` 按 `yyyy-MM-dd HH:mm:ss`，其余 `String.valueOf`；未提供的占位符原样保留。
4. **一致性校验**：`ErrorCode` 的单元测试（T-004）断言：码不重复、码段与模块归属一致（api.md 2.3）、每个文案占位符都在 `getDataKeys()` 中、各码的键集合与 api.md 2.5 一致。运行时全局异常处理器发现 `data` 的键不在 `getDataKeys()` 中或缺少占位符键时，**记 ERROR 日志但照常返回该业务码**（不把 422 变成 50000）；业务测试对带 `data` 的码断言键与值（8.3-1）。
5. **序列化到响应**（`GlobalExceptionHandler`）：`code` / HTTP 状态 / `message` 取自 `ErrorCode` 与 `getMessage()`；`data` = `getData()` 为空时 `null`，否则原样作为 JSON 对象；`errors` = `getFieldErrors()`（仅 40001，否则不输出该字段）。40001 一律 `data: null`。
6. **前端读取**（T-005，`packages/shared`）：请求封装把失败响应抛成 `ApiError { code, message, data, errors, request_id }`；`errors/` 中按 api.md 2.5 定义 `ErrorDataMap`（码 → `data` 的 TS 类型），提供 `getErrorMessage(code, data)`：用本地同名占位符模板与 `data` 渲染，缺模板或缺键时退回服务端 `message`。页面按码读取字段（如 `err.code === 18413 && err.data?.complete_method === 'AUTO_CONFIRMED'` → 提示「订单已自动确认收货」并刷新）；未列入 2.5 的码不读 `data`；`errors[]` 只按 `field` 回显 `message`，不依赖 `errors[].code`。

### 4.2 日志
| 级别 | 用于 |
|---|---|
| ERROR | 未预期异常；外部调用最终失败；数据不一致（如通知金额异常已转退回仍要报警） |
| WARN | 可疑但已处理的情况：越权尝试（返回不存在）、验签失败、限流触发、预算触顶、重复通知 |
| INFO | 关键状态变更（订单号 + 原状态 → 新状态）、扫描任务批次结果（本次有落库时；只有跳过 / 失败时记 DEBUG，V1.9）、外部调用摘要（渠道、单号、耗时、结果码） |
| DEBUG | 仅 dev profile：SQL、请求参数摘要 |
- 用 SLF4J 占位符（`log.info("order {} cancelled, reason={}", orderNo, reason)`），不拼字符串。
- 每行自动带 5 个 MDC 字段，顺序固定为 `[request_id] [client] [account_id] [job] [event_id]`，缺失显示 `-`（`logback-spring.xml` 的 `LOG_PATTERN` 以 architecture.md 6.3「日志行格式」为准，V1.9）：`request_id` 与 `client` 由 `RequestIdFilter`、`account_id` 由认证拦截器设置；扫描任务设置 `job=<任务名>`（批次结果日志也须在 `job` 仍设置时记录）；消费者处理一条消息期间设置 `event_id`。设置 MDC 的代码必须在 `finally` 中移除自己设置的键。新增 MDC 字段只能追加在末尾，走设计澄清。
- **禁止写入日志**：密码与密码哈希、会话令牌、验证码、API Key、支付宝私钥与报文签名、完整手机号（必须脱敏为 `138****0001`）、完整收货地址、身份证与收款账户信息、导购提问与回答全文（这些按 NFR-009 存数据库，不进应用日志）。
- 审计留痕（NFR-014）写 `sys_operation_log`，不靠应用日志。
- **健康指标**（V1.8，architecture.md 6.3，CR-T-007）：每个自定义 `HealthIndicator` 的 `health()` 必须捕获 `RuntimeException`，返回非 UP 状态并带 `error` 明细（异常类名与消息，不含堆栈），**不得把异常抛到健康端点**（会使整个 `/actuator/health` 变成 500）；不继承 `AbstractHealthIndicator`（每次失败记 WARN）；健康指标自身不记 WARN / ERROR（至多 DEBUG）。Redis / RabbitMQ 健康指标与业务访问共用 `RedisFailover` / `RabbitConnectionRecovery`：退避期内直接报告不可用、不发起连接，探测成败报告给状态对象，由它统一记首次 WARN 与恢复 INFO。健康详情的组件名与键名以 architecture.md 6.3「监控」为准，只增不改。
- **含完整手机号或详细地址的 record / 类**（如 `ReceiverInfo`、`Address`）必须覆盖 `toString()`，只输出脱敏手机号与省市区，防止被整体打印进日志（V1.4，CR-T-004 建议 9）。

---

## 5. 数据库访问与事务
1. **SQL 写法**：简单单表 CRUD 用 MyBatis-Plus Lambda 条件构造器；多表、汇总、监管筛选、搜索写 XML。XML 中列出字段名，不用 `SELECT *`。
2. **参数化**：一律 `#{}`；`${}` 只允许用于排序字段，且值必须来自代码内白名单映射（如 `sort=price_asc` → `min_price ASC`）。
3. **状态变更必须是条件更新**并检查影响行数：
   ```java
   int n = orderMapper.updateStatus(orderId, OrderStatus.PENDING_PAYMENT, OrderStatus.CANCELLED, ...);
   if (n == 0) throw new BizException(ErrorCode.TRADE_ORDER_STATUS_CHANGED);
   ```
   库存扣减**同时校验商品在售与价格**（TL-A08、PM-D07）：
   ```sql
   UPDATE prd_sku s JOIN prd_product p ON p.id = s.product_id
      SET s.stock = s.stock - #{qty}
    WHERE s.id = #{skuId} AND s.stock >= #{qty} AND s.price = #{expectedPrice} AND p.status = 'ON_SALE'
   ```
   孤品锁定：`UPDATE prd_product SET status = 'LOCKED' WHERE id = #{id} AND status = 'ON_SALE'`，并在同一事务复核其唯一 SKU 价格 = 期望价格。影响 0 行时再查一次以区分「库存不足 / 价格已变化 / 已下架」返回对应码。禁止「先查后改」不带条件。
4. **全局加锁顺序**（TL-A01 / B01，全部模块必须遵守）：**确认订单令牌 → 买家 → 订单（ID 升序）→ 支付单（ID 升序）→ 售后单 → 结算记录 → 商品 / SKU（ID 升序）**。一个事务只能按此顺序向后加锁，不得回头锁前面的对象；需要的对象未知时先**无锁**读出 ID 再按序加锁。影响订单及其售后 / 结算的写操作都先锁订单行（订单聚合锁）。
   - **支付结果统一处理**（通知、模拟结果、主动查询、取消前确认已付款）：先无锁读 `pay_payment` 与 `pay_payment_order` 取订单 ID → 事务内按 ID 升序锁订单 → 锁支付单 → 复核支付单与订单状态 → 查重 / 判定 / 落库（database.md 4.37）。
   - **发起支付、取消、超时取消**：锁订单 → 锁支付单（使旧支付单失效）→ 释放库存。
   - **确认收货与申请售后**：都先锁订单，锁内复核「无进行中售后 / 订单仍为已发货或在售后期内」，二者串行。
5. **事务边界**：`@Transactional(rollbackFor = Exception.class)` 只加在 service 的 public 方法上；事务内只做本地数据库操作；外部调用（支付通道、大模型、文件存储）放在事务之外，调用后再开短事务复核状态并落库。
6. **事务后副作用**：需要可靠完成的副作用（站内消息、桌面通知事件、退款执行、向量生成）一律在**业务事务内**调用 `EventPublisher.publish(...)` 写事务外发表，由投递器经 RabbitMQ 送达消费者（7.3）；禁止在事务提交后直接调用 RabbitMQ 或外部服务来完成这类副作用。只要求「尽力而为」的易失通知（WebSocket 推送、知识库刷新广播）用 `@TransactionalEventListener(phase = AFTER_COMMIT)` 经 Redis Pub/Sub 发出。退款与向量另有扫描补偿任务兜底（architecture.md 3.5）。
7. **监听端口在事务内同步调用**：如订单完成时生成结算记录、退款成功时冲减结算，与主操作同一事务。
8. **禁止循环内查询**：批量场景用 `IN` 一次查询再在内存组装；列表接口检查 N+1。
9. **分页**（V1.14 改，设计澄清（T-014 开发））：统一用公共 `PageQuery`，**不使用 MyBatis-Plus 分页插件**（插件越界时回到第 1 页，api.md 1.5 要求返回最后一页，本来就要先计数；且需另加 jsqlparser 依赖）。写法：① 与列表**同一筛选条件**计数（同一个 `Wrapper` 构造方法或 mapper XML 中同一个 `<sql>` 片段，不复制条件）；② `total = 0` 直接返回空页；③ `page = query.clampTo(total)`；④ 列表查询带确定的排序（末位加 `id` 保证稳定）与 `LIMIT #{pageSize} OFFSET #{offset}`；⑤ 用 `common/web/PageResult` 返回实际 `page`。计数与列表不在同一快照，并发增删导致的轻微不一致可以接受。`page_size` 上限 50；大表列表必须命中索引（评审时说明用到的索引）。
10. **扫描任务查询**（TL-A02；V1.9 键集续批，CR-T-008 问题 6）：① 无锁取到期 ID，**按「截止列, id」升序、键集续批**（第一批不带续批条件；之后每批从上一批末行之后取，不论上一批是否有落库）：
   ```sql
   SELECT id, xxx_deadline AS sort_at
     FROM t
    WHERE status = ? AND xxx_deadline <= ?
      AND (xxx_deadline > #{after.sortAt} OR (xxx_deadline = #{after.sortAt} AND id > #{after.id}))  -- 仅续批时
    ORDER BY xxx_deadline, id
    LIMIT 100
   ```
   「状态 + 截止列」复合索引的叶子按主键次序隐含 `id`，`ORDER BY xxx_deadline, id` 不产生额外排序；续批条件写成展开的 `OR` 形式，不写行构造器 `(a, b) > (?, ?)`（避免依赖优化器对行比较的范围优化）。没有合适时间列的任务（如按状态取的补偿）只按 `id` 排序，`sort_at` 返回 `null`，续批条件为 `id > ?`。`DeadlineJob` 契约相应为 `List<DueItem> findDue(LocalDateTime now, DueItem after, int limit)`（`DueItem(long id, LocalDateTime sortAt)`，`after == null` 表示第一批），由 `DeadlineScanner` 传入上一批末行；任务不得自行记忆游标。扫描器对单个任务的一次运行在**某批不足 100 条**或**满 20 批**时结束；同一 ID 在一次运行中只处理一次。周期自动运行受 `inkstone.scheduler.deadline-scan.auto-startup`（缺省 `true`）控制，只在集成测试基类中设置（architecture.md 3.5、6.5、6.6）；② 每个 ID 在**独立短事务**中按全局加锁顺序加锁，被加锁对象用 `… WHERE id = ? AND status = ? AND xxx_deadline <= ? FOR UPDATE SKIP LOCKED` 复核，取不到即已被他人处理，跳过；③ 需要外部调用的任务（取消前向通道确认、退款、补查）先在事务外调用，再开短事务复核落库。禁止「一个事务锁住整批再逐条处理」。
11. **时间字段**：由应用用 `Clock` 显式赋值（MyBatis-Plus `MetaObjectHandler` 填充 `created_at` / `updated_at`）；禁止在 SQL 中用 `NOW()` 参与业务判定（测试无法控制时间）。注入的 `Clock` **截断到秒**（`Clock.tick(Clock.system(ZoneId.of("Asia/Shanghai")), Duration.ofSeconds(1))`，测试用可推进的整秒时钟），所有写库时刻与截止判定都是整秒，避免 `DATETIME(0)` 对毫秒四舍五入进位（TL-A05）。
12. **JSON 列**：用 MyBatis-Plus `JacksonTypeHandler` 映射为强类型对象，不在业务代码里手工解析字符串。
13. **禁止物理删除**的表（database.md 1.3）不写 `DELETE` 语句；允许删除的表按其约定（软删除 `deleted_at` 或保留期清理）。
14. **迁移脚本**：Flyway `V{yyyyMMddHHmm}__{英文短描述}.sql`；已合入 develop 的脚本不得修改，修正一律新建脚本；每个改表的迁移同步更新 `docs/03-design/schema.sql` 与 database.md（走设计澄清）；DDL 必须带字段注释与 CHECK / 唯一约束。
15. **事务外发表投递**（TL-A06）：投递器用租约方式——短事务 `SELECT … WHERE status = 'PENDING' AND next_attempt_at <= ? LIMIT 100 FOR UPDATE SKIP LOCKED`，把 `next_attempt_at` 设为 now + 30 秒（租约）后提交；**事务外**发布并等待发布确认；成功后 `UPDATE … SET status = 'SENT' WHERE id = ? AND status = 'PENDING'`，失败则按退避更新 `next_attempt_at`。租约到期仍未确认的事件会被再次投递，消费者必须幂等（7.3）。
   - **取批事务的隔离级别固定为 READ COMMITTED**（V1.9 登记，CR-T-007 第 2 轮重点核对 2；database.md 4.51）：在默认 REPEATABLE READ 下，范围 `FOR UPDATE` 扫描 `(status, next_attempt_at)` 会加 next-key / 间隙锁，而推后租约要在同一索引的新位置插入条目（插入意向锁），多实例并发取批时互相等待对方的间隙锁，造成死锁。READ COMMITTED 不加间隙锁，不满足条件的行评估后即释放；加锁读总是读最新已提交版本，配合 `SKIP LOCKED` 与租约推后，各实例取到的批**仍互不相交**。只有取批事务使用（单独的 `TransactionTemplate`，`ISOLATION_READ_COMMITTED`，不改动注入的公共 `TransactionTemplate`），业务事务与 `markSent` / `markFailed` 保持默认 REPEATABLE READ。**禁止**以「统一隔离级别」为由回退；已有单元测试断言该事务定义的隔离级别。本项目中只有这一处范围 `FOR UPDATE`；新增范围加锁读必须走设计澄清并说明锁范围（扫描任务按第 10 条用主键逐条加锁，不受影响）。前提：MySQL `binlog_format=ROW`（8.4 默认，部署配置不得改为 `STATEMENT`）。

---

## 6. 接口实现
1. **校验顺序**（R2，api.md 1.9）：认证与端 → 参数格式与枚举白名单 → 归属 → 状态与业务规则（按分册列出的顺序）→ 幂等 → 外部调用 → 写入与副作用。`Idempotency-Key` 占位不是副作用，**可以前置**到归属校验之后、业务校验之前（TL-B09），业务校验失败时删除占位。归属校验先无锁查询，通过后再按全局加锁顺序加锁复核。
   - **`Idempotency-Key` 的接收范围**（V1.6，api.md V1.7 1.8）：只在 API-148 / 231 / 237 / 271 / 303 的处理中读取与校验该头（经 `common/redis` 的 `IdempotencyStore`，T-006）；其他接口忽略该头——不读取、不校验、不占位、不返回 40001。**禁止**用全局过滤器 / 拦截器对所有写操作校验或占位该头；使用方式（显式 `@RequestHeader` 或方法级注解）由 T-006 定，但必须只作用于上述接口。
   - **有效期与失败处理**（V1.7，api.md V1.8 1.8，CR-T-006 问题 6）：`IdempotencyStore` 的「处理中」占位 **60 秒**、首次结果 **10 分钟**（两个常量，不再共用一个 `TTL`）；`complete` 只在**本请求自己的**占位仍存在时写入（V1.10，见下条）。`IdempotentExecutor` 在业务成功之后：结果**序列化放进 `try`**，失败时先 `release` 再抛出（→ 50000）；`complete` 抛出异常时尽力 `release` 并吞掉异常、照常返回业务结果（`release` 也失败只记 WARN，由 60 秒过期兜底）。必测：序列化失败 → 占位被删除；`complete` 失败 → 返回业务结果且占位被删除；占位 TTL ≤ 60 秒、结果 TTL ≤ 600 秒（集成测试读 Redis TTL）。
   - **占位只属于本请求**（V1.10，api.md V1.9 1.8，CR-T-132 建议 3）：`RedisIdempotencyStore` 的「处理中」占位值为 `P` + 本请求标识（`claim` 内生成的随机 UUID，经 `Claim` 返回，只有 `ACQUIRED` 带标识）；接口改为 `complete(key, token, resultJson)`、`release(key, token)`，Redis 实现各用一段 Lua：**值等于 `P` + token 才**替换为 `D` + 首次结果（`PX` 10 分钟）/ 才 `DEL`，否则什么也不做；不再使用 `SET XX` 与无条件 `DEL`。效果：首个请求超过 60 秒、同键已被后来的请求重新占位时，首个请求完成**不写入**首次结果（与「占位已过期」同一口径）、失败也**不删除**后来请求的占位。降级实现（`SkippingIdempotencyStore`）忽略 token；`IdempotentExecutor.execute(...)` 的签名与对外行为不变，调用方无需改动。不新增日志（超过 60 秒的请求已由网关 50301 与访问日志体现）。
   - **业务失败分支**（V1.10，CR-T-132 建议 1）：`action` 抛出任何异常后删除占位也经 `releaseQuietly`——删除失败只记 WARN，**原异常照常抛出**，不得被 Redis 命令错误盖成 50000（trade.md 1.2.1「业务校验失败返回该错误码」）。
   - **写结果失败的两类路径**（V1.10，CR-T-132 建议 2，`IdempotentExecutor` Javadoc 按此写）：Redis 中断时 `store` 已由故障切换转为跳过实现，`complete` / `release` **静默不写、不删、不抛异常**；故障切换不吸收的异常（如命令执行错误）→ 记 WARN、尽力删除本请求的占位、照常返回业务结果。两种情况下占位都由 60 秒过期兜底，之后同键重发按新请求执行。
   - **必测**（V1.10）：真实 Redis 集成测试——A 占位并使其过期（沿用 `placeholderAndResultTtls` 的 50 毫秒写法）→ B 占位 → A `complete` 后键仍是 B 的占位、B 随后 `complete` 成功写入首次结果；A `release` 后 B 的占位仍在；占位值以 `P` 开头且两次 `claim` 的 token 不同。单元测试——业务异常且删除占位抛异常 → 抛出的仍是原业务异常（错误码不变）、记 1 条 WARN；已有的序列化失败 / `complete` 失败用例改为断言删除的是本请求 token。
   - 例 1（REQ-029，CHG-002 要点 2-3）：买家取消订单时，取消原因校验必须在加锁、向支付通道确认、关闭支付单、释放库存之前完成；原因无效返回 18001。
   - 例 2（REQ-034，CHG-002 要点 1-3）：售后原因校验排在凭证、金额、件数校验之前；原因不在可选范围时「先按订单状态分支」：待发货 → 21002，已发货 / 已完成的孤品 → 21001。
2. **枚举白名单**（R1）：枚举入参用 `String` 接收后由 `XxxEnum.fromCode()` 严格转换（未知值抛参数错误），或在 service 用明确的允许集合校验（如买家取消原因只允许 `BUYER_NOT_WANTED` / `BUYER_WRONG_INFO` / `BUYER_OTHER`）；不要依赖 Jackson 对未知值的默认行为。
   - **请求体与查询参数直接声明为 Java 枚举**（V1.14，设计澄清（T-014 开发））：允许，前提是 ① 常量名与 database.md 第 5 节编码完全一致，接口可接受的值恰好是该枚举的全部常量；② 不加 `@JsonCreator` 宽松转换、`@JsonEnumDefaultValue`，全局不开启 `READ_UNKNOWN_ENUM_VALUES_AS_NULL` / `ACCEPT_CASE_INSENSITIVE_ENUMS`，保持 `application.yml` 的 `fail-on-numbers-for-enums: true`；③ 未知值、小写、数字由 `GlobalExceptionHandler` 转为 40001 `INVALID_ENUM`（带 JSON 路径）；④ 首个使用的模块（product，T-014）带一条接口测试覆盖未知值、小写与数字三种输入。可接受值只是枚举子集时（如 API-070 `status` 不接受 `DELETED`）不满足 ①，仍用 `String` + 显式白名单转换（`DictEnums.find` + 允许集合）。
3. **页面与服务端同一份规则**：可选项、可用按钮由服务端计算后返回（如售后可选类型与原因由 domain 中的同一个纯函数计算，提交校验也调用它，CHG-002 要点 1-2），前端只渲染。
4. **归属**：查询带 `buyer_id` / `shop_id` 条件，查不到抛本模块 `MM404`；不要先查出来再比较归属（避免时序差异泄露存在性）。
5. **统一响应**：controller 返回业务对象，由统一响应包装器包成 `{code, message, data, request_id, server_time}`；不在 controller 手工拼。
6. **错误码**（R3）：只抛 `ErrorCode` 中已登记的码；新增码先在对应分册的错误码表登记（api.md 2.3 的模块段）。前端用 shared 包的 `getErrorMessage(code, data)` 显示，服务端 `message` 作为兜底。
7. **分页**：入参 `page`、`page_size` 用公共 `PageQuery`；越界页返回最后一页（api.md 1.5）。
8. **金额**（V1.2 定稿，CR-T-001 澄清 6；V1.4 按 CR-T-004 改写查询参数与出参部分）
   - **请求体**：请求 DTO 的金额字段**声明为 `BigDecimal`** 并标注 `@MoneyInput`（`common/money`）：反序列化只接受 JSON **字符串**且匹配 `^\d{1,10}(\.\d{1,2})?$`，JSON 数字、科学计数法、负号、空串、超过 2 位小数都按字段格式错误返回 40001（`code=INVALID`，`field` 为 JSON 路径，api.md 1.7）。范围用 `@DecimalMin` / `@DecimalMax` 或分册专用码校验。**不使用** `String` 接收后在 service 手工转换。`@MoneyInput` 只作用于标注的字段，不改变全局 `BigDecimal` 反序列化（事件载荷、JSON 列不受影响）。
   - **查询参数**：由 `common/web` 的 `MoneyInputQueryInterceptor`（`HandlerInterceptor`）在参数绑定前按**原始字符串**用同一正则校验，不符合 → 40001（`field` 为参数名，`code=INVALID`），通过后再由默认绑定转为 `BigDecimal`。**不用** Converter / Formatter：Spring 的 `TypeConverterDelegate` 在转换服务失败后会回退默认的 `CustomNumberEditor`，`"1e3"`、`"-1"` 会被接受。由此带来两条硬性写法：
     1. 查询金额**只能**以 `@RequestParam("snake_case 名") @MoneyInput BigDecimal xxx` 接收（显式写 `@RequestParam` 与参数名）；**不支持** `@ModelAttribute` 查询对象中的金额字段，也不支持省略 `@RequestParam`。查询参数多的接口（如 API-043 搜索）可以用查询对象接收其他参数，金额参数仍单独用 `@RequestParam`。
     2. 带 `@MoneyInput` 字段的类（`..dto..` 中以 `Request` 结尾的类及其嵌套类）只能作为 `@RequestBody` 参数。
     3. **请求体子结构**（V1.5，CR-T-004 建议 14）：请求体中的对象与对象数组（如提交订单的商品行、标准品的 SKU 列表）**优先写成请求类的嵌套 record**（`CreateOrderRequest.Item`）；需要被多个请求复用时写成本模块 `dto` 下的顶层 record，类名以 `Input` 结尾（`SkuInput`）。请求体**不复用响应结构**（`*Brief`、`*Info`、`FileRef` 等）。金额不得作为容器元素出现（不写 `List<BigDecimal>`、`Map<…, BigDecimal>`、`BigDecimal[]`，`@MoneyInput` 不作用于容器元素），需要时包成带 `@MoneyInput` 字段的子结构。
   - **拦截器顺序**（api.md 1.9「认证与端 → 参数格式」）：`common/web` 定义顺序常量 `InterceptorOrders`：`AUTH = 100`（common/security 的鉴权拦截器，T-011 注册）、`MERCHANT_SHOP = 150`（商家端店铺拦截器，6-15，T-014 注册）、`MONEY_INPUT_QUERY = 200`（本拦截器）；注册时必须 `.order(...)` 使用常量。未登录请求带非法金额查询参数 → **40101**（不是 40001）。servlet 过滤器（`RequestIdFilter`、通用 IP 限流、`Origin` 校验）天然早于所有拦截器，不受此常量约束。请求体金额在参数解析阶段校验，晚于全部拦截器，无需额外处理。
   - **ArchUnit 规则**（`InkstoneArchitectureRules`）：(a) 名称以 `Amount` / `Price` 结尾的字段只能是 `BigDecimal`（原规则）；(b)（V1.5 改为可达性规则）以 `..dto..` 中类名以 `Request` 或 `Input` 结尾的类为起点，沿字段类型**递归**展开（含嵌套类、`List` / `Set` / `Map` 值等泛型实参、数组元素，只展开 `com.inkstone..` 下的类型，枚举与 `java.*` 类型为终点），所有可达类型中的 `BigDecimal` 字段必须带 `@MoneyInput`，且可达类型中不得有元素类型为 `BigDecimal` 的容器或数组字段；违规信息写出完整可达路径（如 `CreateSkuRequest.skus[] → SkuInput.price`）。**展开范围补充**（V1.14，设计澄清（T-014 开发）、CR-T-014 问题 7）：每个可达类型的字段沿**父类链**一并展开（不只 `getDeclaredFields()`）；可达字段（含泛型实参、数组元素）的类型若为 `com.inkstone..` 下的**接口或抽象类**，直接判违规——多态子结构的实现类无法沿字段到达，金额约束会被绕开，请求体不用多态（需要时按 6-8 第 3 条写成具体的嵌套 record 或 `XxxInput`）；夹具补「父类带未标注金额字段」与「字段类型为接口 / 抽象类」两种违规；(c) controller 方法中带 `@MoneyInput` 的参数必须同时带 `@RequestParam`，类型为 `BigDecimal` 的参数必须带 `@MoneyInput`；(d) controller 方法参数的类型若声明了 `@MoneyInput` 字段、或按 (b) 的方式可达带 `@MoneyInput` 字段的类型，该参数必须带 `@RequestBody`；`@RequestBody` 参数的类型必须以 `Request` 结尾（使其成为 (b) 的起点，不能绕开）。每条规则有违规 / 合规夹具自检；(b) 的夹具至少覆盖：顶层 `Input` 子结构漏标、`List<子结构>` 中漏标、两层嵌套漏标、`List<BigDecimal>`、子结构互相引用（递归须去重不死循环）。**规则 (b)、(d) 的 V1.5 改造由 T-014 完成**（首个带金额请求体的后端任务；在该任务出现第一个带金额的请求类之前合入）；T-014 之前的任务不新增带金额的请求类。
   - **出参小数位**（api.md 1.7）：`BigDecimal` 在本项目只表示**金额与比例**，全局 Jackson 输出为 2 位小数字符串。例外字段在字段上标注 `@DecimalScale(n)`（`common/money`，全局序列化器按属性读取，输出 n 位小数字符串）；例外清单登记在 api.md 1.7，目前只有 `cost_amount`（`gd_llm_call.cost_amount` DECIMAL(12,6) 及 API 中由其汇总的费用，`@DecimalScale(6)`）。默认 2 位的字段遇到**舍入会改变数值**的值（如 `16.666`）时：按 HALF_UP 输出 2 位、**记 ERROR**（含字段名与类名，不中断响应）——这说明计算处漏了 `setScale`，按缺陷修复；`6800.0000` 这类只有末尾 0 的值不记日志。非金额小数（模型温度、相似度得分等）用 `double`，不用 `BigDecimal`。
9. **时间**：出参 `OffsetDateTime`（+08:00）；截止判定统一调用 `common/time` 的 `Deadlines.isExpired(deadline, now)`（`now >= deadline` 即到期，`now` 取自截断到秒的 `Clock`）。截止时刻之后的人工操作按已到期返回对应码（如 19410「支付时间已到」、21013 / 21014、18409），自动处理以扫描器为准。
10. **脱敏**：响应字段用脱敏注解（如 `@Masked(PHONE)`）并由组装层按端与订单状态决定是否脱敏（api.md 1.13）；禁止在前端做脱敏。
11. **幂等**：按 api.md 1.8；创建类接口在分册写明幂等依据。
12. **游客接口**：买家端接口默认需要登录，游客可用的接口显式加 `@GuestAllowed`，代码评审核对与 PRD 第 3 章权限矩阵一致。
13. **响应 DTO 的视图字段与三态**（V1.4，CR-T-004）：同一结构按视图（买家 / 商家 / 运营，trade.md 1.2.2）或场景（如 `ShopBrief` 是否带 Logo）取舍字段时，统一用下面的写法，不按视图拆 record，也不用 `@JsonView`：
    - **视图外字段**：`@JsonInclude(NON_NULL)`，该视图中为 Java `null`，序列化时不输出；
    - **视图内可空字段**（在某些视图中出现、且出现时值可以为 JSON `null`，如 `ShopBrief.logo_url`、`OrderDetail.settlement`、`RefundRecord.failure_reason`、`ArchiveContent.is_evidence_involved`）：类型为 `Optional<T>` + `@JsonInclude(NON_NULL)`：Java `null` = 不输出，`Optional.empty()` = 输出 `null`；
    - 其余字段不加 `NON_NULL`，为空时输出 `null`（api.md 1.4「可空字段返回 null，不省略」）。
    - 这类 record 标注 `@ViewShaped`（`common/web`），**只经本类的静态工厂构造**（`of(OrderView view, …)`、`forBuyer(...)`、`withLogo(...)` 等）；工厂参数用普通可空类型，由工厂决定 `null` / `Optional`。ArchUnit 规则：业务模块 `..dto..` 中带 `@JsonInclude(NON_NULL)` 组件的类必须标注 `@ViewShaped`（`common/web` 的 `ApiResponse.errors`、`CursorPage` 等框架结构不属此类）；`@ViewShaped` 类的构造器只能由本类（及其嵌套类）调用；`Optional` 类型的 record 组件 / 字段只允许出现在 `@ViewShaped` 类中且必须带 `@JsonInclude(NON_NULL)`。每个视图至少一条序列化测试断言字段集合。
14. **请求 DTO 字段类型**（V1.4，CR-T-004 建议 12）：请求 DTO（含查询对象）的数值与布尔字段一律用包装类型（`Integer`、`Long`、`Boolean`），必填加 `@NotNull`；不用基本类型（Jackson 3 对基本类型的 `null` 报类型错误，会得到 40001 `INVALID` 而非 `REQUIRED`）。
15. **商家端店铺拦截器**（V1.14，设计澄清（T-014 开发）、CR-T-014 问题 3；api.md V1.15 1.9 第 1 步）：
   - **用法**：需要店铺的商家端接口（商品、档案、订单、售后、客服、结算、店铺信息等，入驻申请与申请人可用的上传用途除外）在控制器类或方法上标注 `@RequiresShop`（读，申请人 40302）或 `@RequiresShop(writable = true)`（写，另加冻结 40303；方法注解覆盖类注解），并以参数 `ShopAccess shop` 接收当前店铺（`shopId`、`shopName`、`frozen`），传给 service。
   - **组成**（均在 `common/security`，与 `SessionResolver` 同一「下层定义、上层实现」模式，architecture.md 3.2）：注解 `RequiresShop`；结果 `ShopAccess`（record：`shopId`、`shopName`、`frozen`；`shopName` 供操作日志商家展示名 `Operator.merchant(...)` 使用，避免 service 为此再查店铺，T-014 返工补登）；只读端口 `MerchantShopResolver.findByMerchant(long accountId): Optional<ShopAccess>`，由 shop 实现（`shop/service`，查 `shop` 表一行）；拦截器 `MerchantShopInterceptor`，以 `InterceptorOrders.MERCHANT_SHOP = 150` 注册（认证 100 之后、查询金额 200 之前），只处理带注解的处理器方法，结果放入请求属性；`ShopAccess` 参数解析器取不到请求属性时抛 `IllegalStateException`（漏标注解在测试中即暴露）。
   - **判定**：会话账号须为商家（鉴权已按端前缀保证，否则视为程序错误）；没有 `shop` 行 → 40302（与 API-021 `role` 同一口径，database.md 4.2）；`writable` 且 `FROZEN` → 40303。拦截器读店铺不在业务事务内；与运营冻结并发时以拦截器读到的状态为准（店铺不在全局加锁顺序中）。
   - **禁止**：service / controller 再自行查询「当前商家的店铺」来判定 40302 / 40303（product 的 `MerchantShopGate` 由此取消）；业务事务内在加锁读之前读店铺。
   - **必测**（首个使用的 T-014 负责拦截器本身）：未登录 → 40101（先于 40302）；申请人 + 格式错误的请求体 → 40302；冻结店铺 + 格式错误的请求体 → 40303；冻结店铺读接口 → 200；未标注的接口不受影响；漏标注解时参数解析器报错。后续模块只测本模块接口的 40302 / 40303 各一例。

---

## 7. 业务规则实现约定

### 7.1 业务规则
| 主题 | 约定 |
|---|---|
| 状态机 | 每个状态字段在 domain 有一张「允许的转换」表（与 PRD 4.2 一致），service 变更状态前调用 `XxxStatus.canTransit(from, to)`；单元测试覆盖全部允许与不允许的转换 |
| 截止时刻 | 计时开始时按当时参数值算出截止时刻写库；读参数用 `ParamService`（带缓存）；参数修改不回写已有截止时刻 |
| 金额 | 只用 `BigDecimal`，构造用字符串（`new BigDecimal("6800.00")`）；比较用 `compareTo`；佣金 `base.multiply(rate).divide(HUNDRED, 2, RoundingMode.HALF_UP)`；禁止 `double` / `float` 表示金额（ArchUnit 检查金额字段类型） |
| 汇总 | 台账汇总用 SQL `SUM` 在同一筛选条件下计算，不在内存累加分页结果（NFR-015） |
| 长度 | 字数校验用 `common/text` 的码点长度（`str.codePointCount(0, str.length())`）；前端用 shared 的码点计数，不直接用 `maxlength`（它按 UTF-16 计，扩展区汉字算 2） |
| 编号 | 业务编号只能通过 `BizNoGenerator` 生成（database.md 第 6 节）；结算记录号用订单完成时刻作时间基准 |
| 七天无理由 | 只看商品类型 / 订单快照中的属性，不读商品描述（REQ-005 规则 6、REQ-017 规则 9） |
| 售后原因矩阵 | `AftersaleReasonPolicy.allowedReasons(orderStatus, productType)` 纯函数 + 集中常量，不入库、不可配置（CHG-002 要点 1-1）；发货前退款的行为一律看 `is_before_shipment` 标记，不从原因推断 |
| P-17 计数 | 取该订单商品下的售后单行数；校验不通过时不插入行，自然不计入（CHG-002 要点 1-4） |
| 外部能力 | 业务代码只依赖 `integration` 的端口接口；不得出现 `if (channel == ALIPAY)` 式分支（渠道差异在适配器内） |
| 导购提示词 | 放 `resources/prompts/guide/v{n}/`；任何修改（含 `manifest.yaml` 的 `generation` 参数）都新建版本目录并更新配置中的版本号（5.5 通用判定规则第 2 项的版本锁定）。目录内每个文件都在 `manifest.yaml` 中标注 `visibility: private / public`（api/guide.md 1.8，CHG-004）：行为规则、角色设定、数据块格式、内部标记名、意图识别提示为 `private`；固定表述（FS-01～FS-42）原文**只**写在 public 文件 `fixed-statements.yaml`，private 文件与 Java 代码只以编号 / 占位键（`{{FS-03}}`）引用，不得内联原文。`PromptManifestTest` 必须通过（文件与清单一致、占位键可解析、private 文件不含任一固定表述中连续 20 字） |
| 导购计时与长度 | P-13 用一个从 `accepted` 起的服务端整体计时器判定超时，到时取消编排、发 `error` 并立即 flush；`ChatModelPort` 调用的读超时取「剩余时间 + 2 秒」与配置上限的较小者，不得短于剩余时间；P-13 用真实时间，不用注入的测试 `Clock`。正文长度只靠提示词（目标 500 字）控制，`max_tokens` 只作保护；模型返回的 `finish_reason` 必须写入 `gd_message.gen_params`；不在运行时按字数截断（api/guide.md 1.5、1.7，CHG-004） |
| 操作日志 | 操作人只经 `common/audit` 的 `Operator` 静态工厂构造（展示名按 ux-spec 6.17 生成，构造时按码点校验 ≤ 50），写入只经 `OperationLogWriter.write(OperationLogEntry)`；`OperationLog.setOperatorName` 只允许 `system.service.OperationLogService` 调用（**ArchUnit**，V1.11）。`operator_name` 的取回依赖快照格式受控（database.md 4.48） |
| 按路径工作的过滤器 | 判定「请求属于哪类路径」时不得对原始 `getRequestURI()` 做字符串前缀比较；用与路由匹配一致的规范化路径（去路径参数、解码）按路径段比较。测试辅助路径只用 `common/web` 的唯一判定工具（api/system.md 第 1 节）。含 `;` 或 `%` 的请求路径由 `RequestIdFilter` 之后最早的过滤器统一按 40401 / 404 拒绝（api.md 2.2，V1.11） |
| 完成订单 | 「已发货 → 已完成」只能经 `TradeOrderService.completeReceipt(orderId, method)`（api/trade.md 第 6 节，CHG-004）；其他代码（含 fulfillment 扫描器、测试辅助）不得直接更新 `trd_order.status = 'COMPLETED'`，ArchUnit / 代码评审检查。完成方式由该方法按 `Clock.now() >= auto_confirm_at` 决定，调用方不得自行推断 |
| 导购数据 | 商家 / 买家文本、知识库内容只进入带分隔符的数据块；来源与卡片只能由服务端按引用编号组装，模型输出的编号不在数据块内的一律丢弃；**不做运行时关键词拦截或替换**（CHG-002 要点 3-1）；判定词表只存在于 `tests/guide-eval` |
| 推送与消息 | 可靠副作用经事务外发表；易失推送在事务提交后经 Redis Pub/Sub；事件类型、站内消息事件编码、推送 type 用 database.md 5.19 / 5.14、api.md 1.11 中的值 |

### 7.2 Redis 使用规范
1. **只放可丢失、可重建的数据**：会话缓存（≤ 60 秒）、参数缓存、限流计数、幂等键、发号、在线状态、Pub/Sub 广播、桌面通知合并、预算汇总缓存。不得把只存在于 Redis 的数据当作业务事实（例如不能用 Redis 计数代替数据库中的待支付订单数、库存或 P-17 次数）。
2. **每个键都设过期时间**；键名用 `RedisKeys` 常量生成，格式 `ink:{env}:{模块}:{用途}:{标识}`。
3. **原子性用 Lua 脚本**（滑动窗口限流、幂等占位）；禁止 `KEYS`；不在业务请求路径上用 `SCAN` 大范围遍历。
4. **不用 Redis 分布式锁**保护业务一致性；并发控制只用数据库（第 5 节）。
5. **每项能力都要有降级实现**：`common/redis` 中的接口（`RateLimiter`、`IdempotencyStore`、`BizNoGenerator`、`PresenceRegistry`、`PushBroadcaster`、`SessionCache` 等）各有 Redis 实现与进程内实现；连接失败时自动切换并记录 WARN。新增 Redis 用法必须同时提供降级实现与对应测试。**每个具备独立恢复逻辑的组件**对同一次故障只在进入降级（或首次失败）时记 1 条 WARN、恢复时记 1 条 INFO（V1.9 澄清：当前为 `RedisFailover`、`RedisPushBroadcaster`，RabbitMQ 侧为 `RabbitConnectionRecovery`；总量有界、不随故障时长增长，新增此类组件须补登 architecture.md 6.3 清单）；周期性重试与探测失败不记 WARN / ERROR（至多 DEBUG，architecture.md 6.3）。
6. **缓存一致性**：先写数据库，事务提交后删除缓存键（不在事务中写缓存）；读缓存未命中时查库回填。
7. **Pub/Sub 订阅**（V1.7，architecture.md 3.9.4，CR-T-006 问题 1 / 15）：订阅先登记本地分发器，再由后台线程登记到 `RedisMessageListenerContainer`；待登记频道每次重试**先静默探测**（`PING`，失败只记 DEBUG），探测失败不调用 `addMessageListener`；容器 `setRecoveryBackoff` 设为指数退避（初始 5 秒、倍数 2、最大间隔 60 秒、不限次数与总时长）。**禁止**调低 `org.springframework.data.redis` 相关 logger 的级别或用过滤器丢弃其日志。必测：探测失败期间不调用 `addMessageListener`（单元测试，替身计数）；容器退避序列为 5、10、20、40、60、60… 且永不返回 `STOP`；Redis 恢复后经 Redis 发布的消息只收到一次（已有 PushRecoveryIT）。
8. **Lettuce 客户端重连退避**（V1.9，architecture.md 3.9.4，CR-T-007 上报 ①）：在 `common/redis` 的配置类中用 `ClientResourcesBuilderCustomizer` 把 `reconnectDelay` 设为指数退避（5、10、20、40、60、60… 秒，上限 60 秒，永不停止；`Delay.exponential` 无法精确得到时写自定义 `Delay`）；不自建 `ClientResources` 或连接工厂；`ClientOptions.autoReconnect` 保持 `true`。**禁止**调低 `io.lettuce.core` 相关 logger 的级别或过滤其日志。必测：`Delay` 序列单元测试（前 6 次与第 100 次）；`RedisDownIT` 断言 `ConnectionWatchdog` WARN 条数 ≤ ⌈停机秒数 / 60⌉ + 4。

### 7.3 消息与事件规范（RabbitMQ）
1. **发布只经事务外发表**：在业务事务内调用 `EventPublisher.publish(eventType, aggregateType, aggregateId, payload)`；不得在业务代码中直接发送 RabbitMQ 消息。事务回滚则事件不存在。
2. **事件类型**只能使用 database.md 5.19 登记的值；新增事件先在 5.19 登记（走设计澄清），并在同一任务内同步 `EventType` 与新增迁移重建 `ck_sys_outbox_event_event_type`（三处缺一即被 8.3-12 的守卫测试发现）。
3. **载荷最小化**：只放标识与渲染所需的少量快照；不放完整手机号、地址、令牌；载荷类定义为不可变 record，字段 snake_case 序列化。
4. **消费者必须幂等**（至少一次投递）：按业务唯一键（如 `msg_notice` 的「事件 ID + 接收方」）或条件更新（如只处理「处理中」的退款请求）实现；不设通用消费记录表。
5. **确认时机**（V1.8 澄清）：监听容器用 Spring AMQP **`AUTO` 确认**（不用 `MANUAL`，不手写 `basicAck` / `basicNack`）：监听方法调用的业务事务在方法返回前提交，返回后容器 `ack`；处理失败抛出异常，容器 `nack` 并重新入队，超过 `delivery-limit` 进入死信队列；可预期的「业务已处理」情况（如退款请求已不是处理中、站内消息唯一键冲突）正常返回即确认，不抛异常。**禁止**：容器事务（`channel-transacted`）、容器内存重试（`listener.simple.retry.enabled=true`）、`default-requeue-rejected=false`。第一个引入消费的任务在 `application.yml` 显式写 `spring.rabbitmq.listener.simple.acknowledge-mode: auto`，并补「异常 → 重投 → 超过次数进入 `.dlq`」集成测试（architecture.md 3.9.3）。
6. **不依赖消息顺序**：消费者每次以数据库当前状态为准作判断。
7. 消费者里调用外部服务（支付通道、大模型）时，遵守「外部调用不放在持有行锁的事务内」（第 5 节第 5 条）。
8. 交换机、队列、绑定由应用以 `Declarables` 声明，名称常量集中在 `common/event`；不手工在管理界面创建。
9. **监听容器**（V1.8，CR-T-007 问题 4）：消费者一律 `@RabbitListener` + Spring Boot 自动配置的 `simple` 监听容器工厂；全应用只有 `common/config/AmqpConfig` 一个 `ContainerCustomizer<SimpleMessageListenerContainer>`（恢复退避 5→60 秒），需要其他容器定制时并入该 Bean；不自定义 `rabbitListenerContainerFactory`、不改 `spring.rabbitmq.listener.type`（任一情况都会让 Boot 静默不应用该定制器）。

---

## 8. 测试规范

### 8.1 框架与目录
| 范围 | 框架 | 目录 | 负责 |
|---|---|---|---|
| 后端单元测试 | JUnit Jupiter（随 Boot）、Mockito 5、AssertJ | `backend/src/test/java/com/inkstone/<模块>/`，类名 `XxxTest` | 后端开发 |
| 后端集成测试 | Spring Boot Test + Testcontainers（MySQL 8.4、Redis 8、RabbitMQ 4）；数据库可用 `-Dinkstone.it.db=local` 改用本机 `inkstone_test` 库（architecture.md 附录 8.2） | 同上，类名 `XxxIT`（Maven Failsafe 在 `verify` 阶段运行） | 后端开发 |
| 架构测试 | ArchUnit | `backend/src/test/java/com/inkstone/architecture/` | 架构师定义，后端维护 |
| 前端单元 / 组件测试 | Vitest + @vue/test-utils | 与源码同目录 `*.spec.ts` | 前端开发 |
| 接口 / E2E / 性能 / 导购评测 | Playwright（TypeScript）；导购评测见 architecture.md 3.6 | `tests/api`、`tests/e2e`、`tests/perf`、`tests/guide-eval` | 测试工程师 |

**完整上下文集成测试的基类**（V1.10，CR-T-008 第 2 轮问题 10，architecture.md V1.10 6.6）：启动完整应用上下文的集成测试**必须继承 `support/IntegrationTestBase` 体系**（`IntegrationTestBase` 或其子类 `DeadlineScanIntegrationTestBase`），不得另写 `@SpringBootTest` 自建上下文——否则截止扫描开关保持缺省 `true`，该上下文按系统时钟周期扫描、抢先处理其他测试的数据，症状是别的测试随机失败。不启动 Spring 上下文、直接构造组件的集成测试（如 `PushRecoveryIT`）和 `@WebMvcTest` 等切片测试不受此限。**ArchUnit 守卫**：
- `architecture/` 下**单独一个测试类**（如 `IntegrationTestBaseArchTest`），导入 `com.inkstone` 的测试类（`ImportOption.OnlyIncludeTests`）；不得改动现有 `ArchitectureArchTest` 的 `DoNotIncludeTests`。
- 规则：被 `@SpringBootTest` 标注的类——**直接标注、经元注解（自定义组合注解）标注、或经继承得到**（`@SpringBootTest` 是 `@Inherited`，需沿父类链检查）——必须是 `IntegrationTestBase` 本身或其子类（`isAssignableTo(IntegrationTestBase.class)`）。
- 排除：`com.inkstone.architecture.fixture..` 下的样例；切片测试（`@WebMvcTest`、`@JsonTest` 等，它们不以 `@SpringBootTest` 为元注解，按上述判定本来就不命中；若实现方式会把它们算入，须显式排除）。
- 夹具自检：`fixture` 下一个另写 `@SpringBootTest` 的违规样例（单独导入断言规则失败）与一个继承 `IntegrationTestBase` 的合规样例；违规信息写出类名与「改为继承 `IntegrationTestBase` 或 `DeadlineScanIntegrationTestBase`」。

### 8.2 覆盖率目标（JaCoCo / Vitest v8）
| 范围 | 行覆盖 | 分支覆盖 |
|---|---|---|
| 后端整体 | ≥ 70% | — |
| `trade`、`payment`、`aftersale`、`settlement` 的 domain 与 service，`product` 的库存相关 service，`knowledge` 的可见性与检索 | ≥ 85% | ≥ 75% |
| 前端 `packages/shared`（格式化、错误码映射、码点计数、倒计时） | ≥ 80% | — |
`.\mvnw.cmd verify` 执行 JaCoCo 检查，低于阈值构建失败。覆盖率是底线，不能代替下面的必测场景。

### 8.3 必须测试的场景
1. **验收标准主流程**：每个实现的 AC 至少一条测试，`@DisplayName` 带 AC 编号。
2. **权限与归属**（NFR-007）：8 类数据（地址、购物车、订单、支付、售后、结算、客服会话、导购会话）的读和写，篡改标识时返回 `MM404` 且对方数据不变；三端账号互不通用（REQ-002-AC2）。
3. **参数校验与枚举白名单**（R1）：缺失、空值、超长（含扩展区汉字计数）、非法枚举、越界金额。
4. **关键异常分支**：外部能力失败的降级（NFR-013）；并发冲突返回「已被处理」码。
5. **CHG-002 要点 1-5 售后原因矩阵（表驱动，36 种组合）**：3 种可申请的订单状态（待发货、已发货、已完成且在售后期内）× 2 种商品类型 × 6 个原因，每种组合断言「允许」或「拒绝 + 对应错误码（21001 / 21002）」；拒绝时还断言售后单数量与 P-17 计数不变、未暂停自动确认、未通知商家。另加：非枚举原因 → 40001；截止时刻当刻提交 → 已超过售后期。
6. **CHG-002 要点 2-3 取消原因**：缺失、空值、系统原因编码、任意字符串都返回 18001，且**支付通道端口未被调用、库存不变、订单仍为待支付**（Mockito `verifyNoInteractions`）。
7. **防超卖（NFR-004）**：集成测试 `@Tag("concurrency")`：同一孤品 100 个不同买家并发下单恰好 1 笔成功；标准品库存 N、200 个并发各买 1 件，成功数 = N 且库存不为负；各 10 轮。
8. **定时与截止时刻（NFR-018）**：截止时刻前 1 秒操作有效、截止时刻当刻起按到期处理；扫描任务在推进时钟后 ≤ 30 秒内完成处理；手动与自动并发只生效一次（如确认收货只生成一条结算记录）。
   - **扫描器框架**（V1.9，T-008）：队首 ≥ 100 条持续失败（或 `SKIPPED`）时，其后的到期条目在**同一次** `scanAll()` 中被处理（键集续批）；续批传入的 `after` 等于上一批末行；同一 ID 一次运行只调用一次 `process`；某批不足 100 条即结束、满 20 批即结束；只有跳过 / 失败时不记 INFO。到期任务实现的集成测试须覆盖「同一截止时刻多条、跨批边界」不重不漏（如 101 条同一截止时刻）。开关：普通集成测试上下文 `isRunning() == false` 且 `scanAll()` 可用，`DeadlineScanIntegrationTestBase` 上下文 `isRunning() == true`。
   - **并发与死锁**（TL-A01 / B01、TL-B02）：集成测试 `@Tag("concurrency")` 至少覆盖：**超时取消与支付通知并发**（结果只能是「已支付」或「已取消 + 异常款项退回」，无死锁）；**确认收货（含自动确认）与申请售后并发**（不能出现「已完成但售后单在完成后才提交且未暂停计时」等不一致）；发起新支付与支付通知并发；冻结 / 违规下架与下单并发。
   - **截止后确认收货**（CHG-004，T-038 DoD，`@Tag("concurrency")`，时钟注入）：截止前 1 秒手动 → `BUYER_CONFIRMED`、发 `order.confirmed`；截止时刻手动 → `AUTO_CONFIRMED`、发 `order.auto_confirmed`、不发 `order.confirmed`、日志操作人为系统；扫描先完成 → 18413 且 `data.complete_method = AUTO_CONFIRMED`；手动与扫描并发 → 只完成一次、结算记录 1 条。
   - **种子**（TL-A09）：空库执行全部迁移与 base + demo 种子不报错，种子表行数与关键行断言通过。
9. **支付通知**：重复通知只处理一次（不落库、只记日志，database.md 4.37）；订单已取消后到账、支付单失效后到账、重复付款、金额不一致都生成异常款项退回单且订单状态不变（REQ-028 规则 6～8）；取消前确认三种结果（已付 / 未付 / 确认失败）。
10. **金额**：佣金四舍五入（333.33 × 5% = 16.67，应得 316.66，REQ-036 规则 3）；冲减后重算；汇总 = 明细之和。
11. **脱敏**：各端各场景手机号与地址的显示口径（api.md 1.13）。
12. **事件与消息**：业务事务回滚时事务外发表中没有事件；提交后事件被投递且只标记一次「已投递」；同一事件重复投递给消费者时只产生一次效果（站内消息只一条、退款只调用一次渠道）；RabbitMQ 停止时业务提交照常成功、事件保持「待投递」，恢复后补投；**事件类型目录守卫**（V1.8）：`EventType`、`EventAggregateType` 的每个值都能插入 `sys_outbox_event`（真实 MySQL 执行全部迁移后的集成测试）。
13. **Redis 降级**：Redis 停止时登录态校验、下单、限流（降级为进程内）、发号、幂等兜底都能工作，且不产生重复订单或重复编号。**健康检查**（V1.8）：依赖不可用时 `health()` 不抛异常、状态非 UP、包装后为 `DEGRADED`、整体仍 `UP`；退避期内健康检查不发起连接 / 命令（替身计数）；Redis / RabbitMQ 停机期间反复请求 `/actuator/health`，应用对该故障仍只记 1 条 WARN、恢复 1 条 INFO，且没有 Boot 健康指标的 WARN（日志捕获断言覆盖全部 logger，不只投递线程）。
14. **导购（用 `FakeChatModel`，不测模型质量）**：引用编号 → 来源列表与版本；数据块外的编号被丢弃；文化讲解无引用时附上提供的来源；检索失败不调用模型；限流三级与预算触顶；P-13 超时（`FakeChatModel` 挂起时第 30 秒发 `error`、不早于 30 秒，意图识别耗时计入同一计时器；明确失败时立即发 `error`，CHG-004）；追问旧价 `mentioned_price` ≠ 当前价时为固定回复 FS-41 + 卡片且未调用生成模型；推荐候选条件硬过滤（类目 / 石种 / 雕刻题材 / 尺寸）后只放宽预算，条件过滤为空返回 FS-42、全站无可购买返回 FS-26；`finish_reason` 写入 `gen_params`；游客订单类问题不调模型并返回登录动作；转人工 AI 记录中跨店回答整条替换（REQ-022 规则 5）。
15. **上传文件去除隐私信息**（V1.13，NFR-021，REQ-008-AC7～AC12）：按 architecture.md 13.25「测试要求」分层覆盖；断言以「改写后的文件只含白名单内容」为准，不能只断言植入的某几个标签消失；像素与音视频数据须逐值 / 逐字节比较。

### 8.4 测试数据
- 每个测试自行构造数据（`support/` 下的测试数据工厂 / builder），测试之间不共享状态、不依赖执行顺序；集成测试每个测试类使用独立的数据或在测试后清理。
- 时间用固定 `Clock`（`support/MutableClock`），不 `Thread.sleep` 等真实时间。
- 外部能力用 Fake / Mock 适配器：模拟支付可编排成功、失败、晚到、重复、金额不一致；模拟退款可配置失败；`FakeChatModel` 按脚本返回。
- 单元测试中 `EventPublisher` 用内存替身，断言发布了哪些事件类型与载荷；Redis 能力用进程内实现。集成测试直接查询 `sys_outbox_event` 断言事件。
- 测试中出现的手机号、姓名、地址一律使用 ux-spec 6.13 的虚构数据（C-05）。
- **以设计文档为期望的守卫测试**（V1.4，CR-T-004 问题 4 / 建议 5）：错误码目录、2.5 `data` 键、枚举编码与中文名、公共字典类型等，期望值必须在测试运行时**解析设计文档**得到（如 `ErrorCodeTest` 解析 api.md 2.5 表的码与 `` `snake_case` `` 键），不得在测试里手抄副本；解析范围限定为 `docs/03-design/database.md`、`api.md`、`api/*.md`（不含 `reviews/`），解析失败或解析结果为空时测试失败。

---

## 9. 代码质量工具
| 工具 | 用途 | 配置文件 | 命令 |
|---|---|---|---|
| Spotless + palantir-java-format | Java 格式化（含 import 排序、去除未用 import） | `backend/pom.xml` | 检查 `.\mvnw.cmd spotless:check`；修复 `.\mvnw.cmd spotless:apply` |
| javac `-Xlint:all` | 编译告警 | `backend/pom.xml` | 随 `.\mvnw.cmd compile`；新增告警须在评审中说明 |
| ArchUnit | 分层、模块依赖方向、金额字段类型、禁止 `java.util.Date`；`OperationLog.setOperatorName` 只由 `OperationLogService` 调用（V1.11）；完整上下文集成测试必须继承 `IntegrationTestBase` 体系（8.1，V1.10，导入测试类的单独规则类） | `backend/src/test/java/com/inkstone/architecture/` | 随 `.\mvnw.cmd test` |
| JaCoCo | 覆盖率与阈值 | `backend/pom.xml` | `.\mvnw.cmd verify` |
| ESLint 9（flat config）+ eslint-plugin-vue + typescript-eslint | 前端 lint | `frontend/eslint.config.js` | `cd frontend; npm run lint`（修复 `npm run lint -- --fix`） |
| Prettier 3 | 前端格式化 | `frontend/.prettierrc` | `npm run format:check`（修复 `npm run format`） |
| vue-tsc | 类型检查 | `frontend/tsconfig.base.json` 与各应用 `tsconfig.json` | `npm run typecheck` |
| EditorConfig / .gitattributes | UTF-8、LF 换行（Windows 开发机统一 LF）、Java 4 空格、TS / Vue 2 空格；**例外：`*.cmd`、`*.bat` 保留 CRLF**（cmd.exe 按 LF 解析标签 / `goto` 可能出错，如 `mvnw.cmd`；V1.2 登记，CR-T-001） | `.editorconfig`（`[*.{cmd,bat}] end_of_line = crlf`）、`.gitattributes`（`* text=auto eol=lf`；`*.cmd text eol=crlf`、`*.bat text eol=crlf`） | 编辑器自动生效 |
提交前至少运行：后端 `spotless:check` + `test`；前端 `lint` + `typecheck` + `test`。代码评审以这些命令全部通过为前提。

---

## 10. 依赖管理
- 后端版本由 Spring Boot BOM 统一管理；BOM 之外的依赖在 `pom.xml` 的 `<properties>` 中集中声明版本。允许的主要依赖（坐标按 Spring Boot 4 的模块化 starter 写，T-001 以 Boot 4.1 官方 starter 列表核对，TL-A10）：`spring-boot-starter-webmvc`（Boot 4 中原 `starter-web` 的新名）、`spring-boot-starter-websocket`、`spring-boot-starter-validation`、`spring-boot-starter-jdbc`、`spring-boot-starter-actuator`、`spring-boot-starter-data-redis`（Lettuce）、`spring-boot-starter-amqp`、`spring-boot-starter-flyway`（Boot 4 起 Flyway 自动配置需要该 starter）+ `flyway-mysql`、mybatis-plus-spring-boot4-starter、mysql-connector-j、spring-security-crypto、caffeine、springdoc-openapi、alipay-sdk-java（Sprint 4）、thumbnailator、imageio-webp、isoparser、Lombok（只用 `@Getter/@Setter/@RequiredArgsConstructor/@Builder/@Slf4j`）；测试：`spring-boot-starter-test`（另按需 `spring-boot-starter-webmvc-test` 等 Boot 4 测试 starter）、Testcontainers 2.x（坐标为 `org.testcontainers:testcontainers-mysql`、`testcontainers-rabbitmq`、`testcontainers-junit-jupiter`；Redis 用通用容器 `redis:8.12.0-alpine`，与 Compose 锁定同一标签，实际锁定值见 architecture.md 2.1.1）、archunit-junit5。Maven 插件：`flyway-maven-plugin`（插件依赖 `flyway-mysql` 与 `mysql-connector-j`，连接参数从 `dev` profile 的 `INKSTONE_DB_URL` / `INKSTONE_DB_USERNAME` / `INKSTONE_DB_PASSWORD` 读取，缺省 `jdbc:mysql://127.0.0.1:3307/inkstone_dev`）、spotless-maven-plugin、jacoco-maven-plugin、maven-failsafe-plugin。
- 前端：vue、vue-router、pinia、@vueuse/core、element-plus（仅 merchant / ops）、dayjs（**可选**；`packages/shared` 的北京时间格式化用原生 `Date` + 固定 +8 小时偏移实现（中国 1991 年后无夏令时），应用层确有需要时再引入，V1.6，CR-T-005）；开发：vite、@vitejs/plugin-vue、typescript、vue-tsc、vitest、@vitest/coverage-v8（Vitest v8 覆盖率，8.2）、@vue/test-utils、jsdom（锁 `~28.1.x`，组件测试 DOM 环境，保证与 Node 22.12 兼容）、eslint、@eslint/js（ESLint 9 flat 推荐规则）、typescript-eslint、eslint-plugin-vue、eslint-config-prettier（关闭与 Prettier 冲突的规则）、prettier、@types/node（锁 `~22.x`，与运行时 Node 22 主版本一致，只供 `vite.base.ts` 等 Node 侧配置的类型检查）（V1.2 补登 CR-T-002 的 7 个开发依赖，均为 MIT）；desktop：electron、electron-builder、electron-store。`frontend/.npmrc` 固定官方源（`registry=https://registry.npmjs.org/`）与 `engine-strict=true`；需要镜像时用环境变量 `npm_config_registry` 临时覆盖，锁文件中的 `resolved` 不变；重新生成锁文件需 npm ≥ 11.21（architecture.md 2.1）。
- **新增依赖**须在任务的开发说明中写明理由（解决什么问题、为什么不用已有依赖、许可证），由代码评审把关；Windows 客户端不引入 GPL 许可证的依赖。
- 禁止 SNAPSHOT 依赖；`package-lock.json` 必须提交，安装一律 `npm ci`；不在代码中动态下载执行脚本。
- 大版本升级（Spring Boot、Vue、Vite、Electron）走设计澄清，不在业务任务中顺带升级。

---

## 11. 安全编码清单
- [ ] 所有外部输入都经过校验；**枚举入参服务端白名单校验**（R1）
- [ ] **业务校验先于一切副作用**，校验失败不留下任何副作用（R2）
- [ ] 错误提示由错误码映射统一文案，测试按错误码判定（R3）
- [ ] 使用参数化查询；`${}` 只用于白名单映射的排序字段
- [ ] 每个接口都有认证与授权检查（含数据归属校验）；越权返回该资源的「不存在」码，不泄露存在性（NFR-007）
- [ ] 身份只取自登录态，不采信请求体或对话中的用户标识
- [ ] 密钥只从环境变量 / 挂载文件读取，不写进代码、配置样例与日志；`.env`、`application-local.yml` 不提交。**唯一例外**（V1.2，CR-T-001）：本机开发依赖容器的缺省口令可以写在 `application-dev.yml`、`pom.xml` 的 dev profile 与 `deploy/docker-compose.dev.yml` 中，条件是只在 dev 专用文件、对应端口只绑定 `127.0.0.1`、可被环境变量 / `application-local.yml` 覆盖；test / demo 配置不得有任何口令缺省值（缺失即启动失败），种子账号密码与 API Key 在 dev 也不设缺省（architecture.md 6.5）
- [ ] 密码使用 BCrypt 加盐哈希；会话令牌只存摘要；Cookie 为 `Secure; HttpOnly; SameSite=Lax`
- [ ] 错误响应不暴露堆栈、SQL 与外部报文
- [ ] 日志不含密码、令牌、验证码、密钥、完整手机号与地址（第 4.2 节）；含这些字段的 record 覆盖 `toString()`
- [ ] 手机号与地址按端与场景在服务端脱敏（NFR-008）
- [ ] 上传文件按魔数识别类型并限制大小 / 尺寸；私有文件只能经鉴权接口下载
- [ ] 上传的图片与视频只在子进程中解析（architecture.md ADR-016，V1.12）：`javax.imageio`、`com.twelvemonkeys`、`net.coobird.thumbnailator`、`org.mp4parser` 只允许 `com.inkstone.system.media` 包使用（**ArchUnit**）；该包不依赖 Spring、mapper 与 integration；启动子进程的代码在 `system.service`，只引用入口类的类名，主进程的其他代码不得调用该包（测试除外）
- [ ] **用户上传的内容只能经 `FileUploadService` 保存，且只保存子进程改写后的 `sanitized`**（V1.13，NFR-021，architecture.md ADR-017）：任何分支都不得把上传的原始文件写入 `StoragePort`；改写按白名单复制，不得改成「查找并删除」，白名单增加一项须先改 api/system.md 4.5；被去除的内容（位置、设备等）不写日志
- [ ] 写操作只接受 JSON（或 multipart 上传）并校验 `Origin`（CSRF）
- [ ] 支付通知验签通过才处理；金额与支付单比对后才入账
- [ ] 导购：外部文本只进数据块；没有写操作能力；不输出系统提示；订单数据只按登录买家查询
- [ ] 前端不使用 `v-html` 渲染任何商家、买家或模型产生的内容（商品描述按结构化块渲染）
- [ ] Electron：`contextIsolation: true`、`nodeIntegration: false`、`sandbox: true`；预加载只暴露白名单 API；主窗口只允许导航到本站域名；`shell.openExternal` 只接受 http / https 链接
- [ ] 测试辅助接口只在 `test` profile 注册；令牌只读配置项 `inkstone.test-support.token`（← `INKSTONE_TEST_SUPPORT_TOKEN`，只写在 `application-test.yml`），拦截器、`X-Test-Client-IP` 与通用限流豁免共用同一个常量时间比较的判定，不另读环境变量（api/system.md 第 1 节）
- [ ] Redis、RabbitMQ 启用密码认证，按环境隔离（虚拟主机 / 键前缀）；演示 / 测试环境不把 MySQL、Redis、RabbitMQ 端口映射到本机，RabbitMQ 管理界面只绑定 127.0.0.1
- [ ] 消息载荷与 Redis 中不存放密码、令牌、完整手机号与地址
- [ ] 对外只经 cpolar 隧道暴露 Nginx；允许来源（`Origin`）按 profile 配置：test / demo 只含 `INKSTONE_PUBLIC_BASE_URL` 与本机 `localhost:8088`，dev 只含 `localhost:5173～5175` 与 `localhost:8080`（architecture.md 6.1、api.md 1.3）；应用只信任 Nginx 设置的 `X-Real-IP`、`X-Forwarded-Proto`、`X-Request-Id`
- [ ] 可靠副作用只经事务外发表发布；消费者幂等

---

## 12. 提交规范
见 CLAUDE.md「Git 规范」：Conventional Commits（`<type>(<scope>): <描述> [T-xxx]`），scope 用模块名（如 `trade`、`guide`、`buyer-web`、`desktop`）；业务代码只通过代码评审通过的 feature / bugfix 分支以 `--no-ff` 合入 develop；禁止提交密钥与 `.env`、禁止 `--force` 推送、禁止跳过 hooks。
