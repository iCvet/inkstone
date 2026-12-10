# 项目看板

> 由项目经理（主会话）维护：阶段、任务、缺陷、变更状态一有变化就更新。`/sdlc-status` 读取本文件生成进度报告。

## 项目信息
| 项目 | 内容 |
|---|---|
| 项目名称 | 砚台文化电商平台（暂名，目录 inkstone-mall） |
| 一句话简介 | 多商家入驻的砚台 / 石质茶海 / 摆件电商平台，网页 + PC 客户端，AI 导购可讲解商品的来历、寓意与文化背景 |
| 当前阶段 | P5 Sprint 1A 开发（进行中） |
| 当前迭代 | Sprint 1A（交易链路 + 内容后台） |
| 当前版本 | — |
| 远程仓库 | https://github.com/iCvet/inkstone（公开；每次推送前需用户确认） |

## 阶段门禁（基线阶段，只做一次）
| 阶段 | 命令 | 状态 | 交付物 | 评审记录 | 通过日期 |
|---|---|---|---|---|---|
| P1 需求分析 | /sdlc-start | 已通过 | docs/01-requirements/PRD.md（V1.4，基线后经 CHG-001～004 修订） | docs/01-requirements/reviews/prd-review-v0.2.md | 2026-11-21 |
| P2 交互设计 | /sdlc-ux | 已通过 | docs/02-ux/ux-spec.md（V1.2）+ pages/ 4 本分册（V1.1～V1.2）+ prototype/（66 页）；经 CHG-002、CHG-003 修订 | docs/02-ux/reviews/ux-review-v0.2.md | 2026-11-25 |
| P3 技术设计 | /sdlc-design | 已通过 | docs/03-design/（V1.0，经 CHG-003 部分升 V1.1；schema.sql、seed.sql） | docs/03-design/reviews/design-review-v0.4.md | 2026-11-28 |
| P4 迭代计划 | /sdlc-plan | 已通过 | docs/04-plan/tasks.md（V1.0，131 个任务 / 203 人天）、docs/06-test/test-cases.md + cases/ 3 分册（V1.0，701 条用例） | 用户确认（2026-12-03） | 2026-12-03 |

## 迭代进度（P5 开发 → P6 测试 → P7 发布，每个迭代循环一次）
| 迭代 | 目标 | 任务进度 | P5 开发 | P6 测试 | P7 发布 | 版本 |
|---|---|---|---|---|---|---|
| Sprint 1A | 交易链路 + 内容后台；验收 G-3、G-4（79.85 人天，tasks.md V1.11） | 11/48 | 进行中 | 未开始 | 未开始 | v0.1.0 |

## 评审与决策记录
| 日期 | 事项 | 结论 | 决策人 | 记录 |
|---|---|---|---|---|
| 2026-11-20 | PRD 待确认问题 Q-01～Q-12 | 茶海 = 石茶盘 + 石雕摆件；孤品不支持七天无理由（下单须勾选确认）；先模拟支付、Sprint 4 接沙箱；首期只加文化知识浏览页；其余采纳推荐 | 用户 | docs/01-requirements/interview-notes.md 第 6 节 |
| 2026-11-20 | 需求评审决策 | Sprint 1 拆为 1A / 1B；PC 客户端只做 Windows；待发货仅退款只允许全额 | 用户 | interview-notes.md 第 7 节 |
| 2026-11-21 | PRD 终审 | 通过，定稿 V1.0（有据题答对率 ≥ 90%；冻结期暂停结算；不验收 macOS 浏览器） | 用户 | docs/01-requirements/reviews/prd-review-v0.2.md |
| 2026-11-21 | CHG-001 变更评审 | 批准：手机浏览器验收改为仅设备模拟，不要求真机；PRD 升为 V1.1 | 用户 | docs/changes/CHG-001.md |
| 2026-11-21 | 交互设计待确认问题 UQ-01～UQ-06 | 全部采纳推荐：金额统一千分位；客服会话加会话列表与个人中心入口；后台首页为欢迎信息 + 待办计数；操作记录在对象详情中展示、不加日志页；店铺冻结只禁写操作；买家本人地址与订单显示完整手机号（导购回答仍脱敏） | 用户 | docs/02-ux/ux-spec.md 第 9 节 |
| 2026-11-24 | 交互设计需求一致性检查及分包待确认问题 | 发货前退款原因收窄（P2 后发起 CHG-002）；标准品单一尺寸；375px 下关闭导购面板不计入 G-1 步数；其余 27 个小问题全部采纳推荐 | 用户 | docs/02-ux/reviews/ux-review-v0.2.md |
| 2026-11-25 | 交互设计终审 | 通过，定稿 ux-spec V1.0 + 4 本分册 V1.0 + 66 页原型；遗留 CHG-002 在 P3 前执行 | 用户 | docs/02-ux/reviews/ux-review-v0.2.md |
| 2026-11-25 | CHG-002 变更评审 | 批准三项；REQ-019-AC6 词表增补「增值」「会涨」「升值潜力」（共 7 个）；「修改后重新申请」带入原因问题不改 PRD，按当前状态校验、页面不预选；PRD 升 V1.2、交互说明升 V1.1 | 用户 | docs/changes/CHG-002.md |
| 2026-11-25 | P3 技术选型 | 四项均由架构师推荐后确认：Java 21 + Spring Boot 4.1 + MyBatis-Plus、MySQL 8.4、Vue 3 + Element Plus、Electron 薄壳客户端；大模型用阿里云百炼（P-18 演示 ¥200 / 月、测试 ¥100 / 月）；支付沙箱用支付宝开放平台；直接引入 Redis 与消息队列；演示 / 测试部署在本机 Docker Compose + 内网穿透；开发机安装 Docker Desktop；会话时长、商品描述结构化存储、备案证明按架构师推荐 | 用户 | docs/03-design/architecture.md |
| 2026-11-26 | P3 架构师待确认问题 Q-10～Q-13 | Redis 直接用 8.x 稳定版（不用即将停止维护的 7.4）；性能类 NFR 在演示机本机 / 局域网地址测量，功能验收与 G-1 演示走穿透地址；先用免费穿透地址，频繁变动影响演示时再买固定二级域名；测试与演示环境一次只运行一套 | 用户 | docs/03-design/architecture.md 第 13 节（待架构师登记） |
| 2026-11-26 | P3 详细设计待确认问题 | 游客导购会话「登录后归入账号」（API-144）提前到 Sprint 1B（历史对话列表仍为 S2）；其余 12 个设计口径（站内消息频率、入驻消息、桌面通知合并、监管补偿扫描、穿透 IP 限流、转人工候选店铺、孤品确认校验顺序、截止后操作、起价口径、入驻介绍去向、实物在手提示）全部采纳推荐 | 用户 | docs/03-design/architecture.md 第 13 节 |
| 2026-11-27 | P3 技术评审待确认问题 | 同源三端风险接受并缓解（登记 RISK-04）；模拟支付截止后按已到期拒绝；解除违规 / 解除冻结给商家发站内消息（PRD 修改并入 CHG-003）；游客会话归入提前到 1B 不改 PRD（P4 任务注明）；导购来源兜底只附 1～2 条并按未引用统计 | 用户 | docs/03-design/reviews/design-review-v0.4.md |
| 2026-11-28 | 技术设计终审 | 通过，定稿 V1.0；种子数据 D-Q1～Q3 按推荐；遗留：CHG-003、DDL 在 T-001 实测、备案证明截图 | 用户 | docs/03-design/reviews/design-review-v0.4.md |
| 2026-11-28 | CHG-003 变更评审 | 批准；冻结期间解除违规消息写「店铺解除冻结后可以重新上架」；NFR-014 补两类关键操作；API-070 加商品定位参数；消息定位时列表只显示该商品；PRD 升 V1.3 | 用户 | docs/changes/CHG-003.md |
| 2026-12-01 | 代码托管 | 开发过程上传到 GitHub 公开仓库 iCvet/inkstone；合并远程初始提交（README）后推送 main、develop；之后每次推送前询问用户 | 用户 | — |
| 2026-12-03 | P4 迭代计划 | 确认：5 个迭代（1A 46 任务 / 73 人天，v0.1.0 … S4 v1.0.0），2 后端 + 1 前端；PRD 歧义合并 CHG-004（P5 前）；测试工具缺口交架构师设计澄清（PRE-10，T-131）；REQ-007-AC2 改 S4、REQ-017-AC9 改 S2、REQ-014-AC7 预置数据；REQ-018 评测由测试 + 产品判定、用户裁决；Windows 10 不验收；T-046 只出报告；TF-Q11 测试前置中调整数据，不改种子 | 用户 / 项目经理 | docs/04-plan/tasks.md 第 7.2 节、docs/06-test/test-cases.md 第 9 节 |
| 2026-12-03 | CHG-004 变更评审 | 批准，16 项全部按推荐口径；项 1 描述原样展示、项 14 截止后确认按系统自动确认、沙箱 9 条故障类豁免由模拟渠道代表；PRD 升 V1.4 | 用户 | docs/changes/CHG-004.md |
| 2026-12-03 | 设计澄清 PRE-10 | 测试工具缺口 8 项落地：API-404 可推进时钟、API-405 短信故障、API-406 限流放宽 + X-Test-Client-IP、NFR-002 取 Nginx 日志等；T-131 1.75 人天；通用 IP 限流归 T-006 | 项目经理 | docs/03-design/api/system.md 第 7 节 |
| 2026-12-04 | T-001 合入 | 代码评审 2 轮通过（一般问题 1～4 合入前修复）；问题 13 顺延 T-004 / T-006；develop 上 verify 全部通过 | 项目经理 | docs/05-dev/reviews/CR-T-001.md |
| 2026-12-05 | T-003 GQ-04 / 穿透验证 | 两台不同网络设备均取到真实 IP；cpolar 追加 X-Forwarded-For，伪造无效；无需兜底配置；T-003 完成 | 用户 / 项目经理 | docs/05-dev/reviews/CR-T-003.md 补录 |
| 2026-12-05 | 设计澄清（CR-T-001～003、RISK-07、RQ-15） | 确认：BizException 结构化 data 等定稿；RQ-14 选方案 B（clock_at 下限放宽，按 PRD 原日期验收）；RQ-15 25409 / 26007 带 data、26006 不带；接受 tasks.md V1.2 估算（1A 75.15、合计 207.4 人天），T-006 / T-011 各 2.2 不拆分 | 用户 | 设计文档 architecture V1.4、api V1.5 等；tasks.md V1.2；test-cases V1.2+ |
| 2026-12-07 | T-004 合入 | 代码评审 2 轮通过（第 1 轮一般问题 4 项合入前修复）；期间 3 次设计澄清（类目枚举下移 common/dict、@MoneyInput 拦截器与顺序、@DecimalScale、@ViewShaped、请求子结构可达性规则落 T-014）；tasks.md V1.3：T-004 2→2.5、T-014 2→2.25，1A 75.9 / 合计 208.15 人天 | 项目经理 | docs/05-dev/reviews/CR-T-004.md |
| 2026-12-08 | T-005 合入 | 代码评审 2 轮通过（一般问题 3 项合入前修复）；设计澄清（T-005 开发）：非统一结构响应按 50301、Idempotency-Key 仅 5 个接口按需传入、后台公共包 admin-ui 由 T-025 建立、dayjs 可选；tasks.md V1.4：T-025 1→2、T-028 1→0.75 并依赖 T-025，1A 76.65 / 合计 208.9 人天；通用 DoD 增加「每个提交都应通过检查」 | 项目经理 | docs/05-dev/reviews/CR-T-005.md |
| 2026-12-08 | T-006 合入 | 代码评审 2 轮通过（严重 1 项：降级期间订阅在 Redis 恢复后收不到推送，已修复）；Nginx 传递并记录 X-Request-Id，test 环境三处 request_id 一致；RISK-09 关闭；遗留：CR-T-006 问题 15（Redis 长时间宕机时监听容器每 5 秒 2 条 ERROR 堆栈）及建议 16～18 待修，建议 19 移交 T-131；3 条待架构师确认（test-support 是否豁免通用 IP 限流、幂等「处理中」占位有效期、4 个技术配置属性名补登 architecture） | 项目经理 | docs/05-dev/reviews/CR-T-006.md |
| 2026-12-08 | 设计澄清（CR-T-006） | 带有效令牌的 test-support 请求豁免通用 IP 限流（T-131 实现）；幂等「处理中」占位 60 秒、首次结果 10 分钟分开；4 个技术配置属性登记 architecture 6.5；Redis 订阅恢复：登记前静默探测、容器指数退避 5→60 秒不停止、不许调低日志级别（容器 ERROR 例外登记 6.3）。architecture V1.7、api.md V1.8、system/trade V1.5、coding-standards V1.7。tasks.md V1.5：新增 T-132（0.3，T-033 等 9 个幂等接口任务依赖它），T-131 1.85→1.9，T-007 1.5→1.6；1A 77.1 / 合计 209.35 人天，关键路径不变；新增 tasks R-19（T-132 为 T-033 硬前置，约 10 人天余量） | 项目经理 | docs/03-design/architecture.md 13.14；docs/04-plan/tasks.md V1.5 |
| 2026-12-08 | T-132 合入 | 代码评审 1 轮通过（无阻断 / 严重 / 一般问题）；Redis 中断时监听容器 ERROR 归零，订阅先探测后登记、容器指数退避；幂等占位 60 秒 / 结果 10 分钟分开；范围外修复 RedisCapabilitiesIT 键 TTL 偶发失败（评审同意）。遗留建议：1 业务失败分支删占位改用 releaseQuietly、2 IdempotentExecutor Javadoc 描述更正（约 0.05 人天，待排）；3 占位是否带请求标识待架构师确认；4 PushRecoveryIT 真实覆盖「探测失败→恢复→登记」移交 T-093 | 项目经理 | docs/05-dev/reviews/CR-T-132.md |
| 2026-12-08 | 设计澄清（CR-T-007） | outbox 事件类型 CHECK 漏 2 个（product.violation_lifted、shop.unfrozen，V0.5 起遗漏）：新增迁移重建约束 + 目录守卫测试，并入 T-007 返工；Redis / RabbitMQ 健康检查纳入 6.3 日志口径（与 RedisFailover / RabbitConnectionRecovery 共用状态、退避期不连接、到期尝试只占用一次），任何健康指标不得抛异常；监听容器改为 AUTO 确认（首个消费任务显式配置并补死信测试）；健康详情键名登记 6.3。database.md V1.5、architecture V1.8、coding-standards V1.8。项目经理调度：Redis 健康指标并入 T-007 返工。tasks.md V1.6：T-007 1.6→2.0；1A 77.5 / 合计 209.75 人天，关键路径不变 | 项目经理 | docs/03-design/architecture.md 13.15；docs/05-dev/reviews/CR-T-007.md |
| 2026-12-08 | T-007 合入 | 代码评审 2 轮通过（第 1 轮严重 1：outbox 健康指标异常外抛致 /actuator/health 500；第 2 轮 R2-1 故障边界误报恢复，合入前已修）；开发自查修复多实例取批间隙锁死锁（取批事务 READ COMMITTED）；新迁移补 outbox 事件类型 CHECK 2 个；Redis / RabbitMQ 健康指标与故障状态共用。待架构师：① Lettuce 重连退避（上限 60 秒，恢复后最长约 60 秒才重连），实现约 0.2 人天另立任务；② 6.3「同一故障只记 1 条 WARN」措辞改为按组件计；③ 登记取批事务用 READ COMMITTED 及原因；④ 健康详情键顺序不保证（可选） | 项目经理 | docs/05-dev/reviews/CR-T-007.md |
| 2026-12-09 | 设计澄清（CR-T-008、CR-T-007 遗留） | 截止扫描自动运行开关 inkstone.scheduler.deadline-scan.auto-startup（集成测试基类关、扫描模板开）；日志行固定输出 [request_id] [client] [account_id] [job] [event_id]；截止扫描改键集续批（避免队首持续失败阻塞后续条目，并入 T-008 返工）；Lettuce 重连退避 5→60 秒（恢复后最长约 1 分钟才重连，可接受）；WARN 按组件计；outbox 取批 READ COMMITTED 登记；健康 JSON 键顺序不保证。architecture V1.9、coding-standards V1.9、database V1.6、system V1.6。项目经理调度：Lettuce 退避另立 T-133（0.2）。tasks.md V1.7：T-008 1→1.25，新增 T-133；1A 77.95 / 合计 210.2 人天，关键路径不变 | 项目经理 | docs/03-design/architecture.md 13.16；docs/05-dev/reviews/CR-T-008.md |
| 2026-12-09 | T-008 合入 | 代码评审 2 轮通过（第 1 轮严重 1：集成测试上下文全部自动扫描，真实到期任务注册后互相抢数据；经设计澄清加自动运行开关并改键集续批）。遗留建议：模板基类 Javadoc 指错 101 条用例位置；「完整上下文集成测试须继承 IntegrationTestBase 体系」加 ArchUnit 守卫 → 登记到 T-035 DoD（待技术负责人下次修订 tasks.md），并请架构师在 coding-standards 8.1 补一句 | 项目经理 | docs/05-dev/reviews/CR-T-008.md |
| 2026-12-09 | 设计澄清（CR-T-008、CR-T-132 遗留） | 完整上下文集成测试须继承 IntegrationTestBase 体系并由 ArchUnit 守卫（须在注册真实到期任务前落地）；幂等占位带请求标识（P+UUID，写结果 / 删除先比较，避免慢请求覆盖或删除后到请求的占位），业务失败分支改 releaseQuietly、Javadoc 更正。coding-standards V1.10、api.md V1.9、trade V1.6、architecture V1.10。项目经理调度：三项并入 T-133（改名「common 基础件后续修复 2」，0.2→0.65），T-133 为 T-034 / T-035 硬前置、T-033 软前置（开工前合入）。tasks.md V1.8：1A 78.4 / 合计 210.65 人天，关键路径不变 | 项目经理 | docs/03-design/architecture.md 13.17；docs/04-plan/tasks.md V1.8 |
| 2026-12-09 | 设计澄清（T-009 开发、CR-T-009） | CR-T-009 第 1 轮阻断：测试辅助令牌过滤器按原始 URI 判定，`;` 路径参数 / % 编码可绕过令牌执行重置。口径：含 ; 或 % 的请求路径全部 profile 统一 404；测试辅助路径按规范化路径段判定，唯一工具共用；重置第 1 步校验库名 inkstone_test、等待投递器 / 扫描器与在途请求各 ≤10 秒否则失败；重置清空全部表（含 sys_region）；API-398 新增 item 子项、P-13 按秒、P-07/P-12/P-18 返回 40001；操作人名称按动作取回、写入限 OperationLogService（ArchUnit）。api.md V1.10、system V1.7、database V1.7、architecture V1.11、coding-standards V1.11。tasks.md V1.9：T-009 1.5→2.5（不拆，R-17），T-012/T-048/T-049 各 +0.1；1A 关键路径 27.75→28.85，1A 79.5 / 合计 211.95 人天；新增 tasks R-20（T-012 合入前 test 重置后需重启应用补写密码）。test-cases V1.4：新增 TC-238、TC-239（705→707）。待架构师（不阻塞）：RQ-16 令牌不符 404 无体与不存在路径 40401 有体可区分；规范化差异写法带正确令牌时的行为 | 项目经理 | docs/05-dev/reviews/CR-T-009.md；docs/03-design/architecture.md 13.18 |
| 2026-12-09 | T-009 合入 | 代码评审 2 轮通过（第 1 轮阻断：测试辅助令牌过滤器可被 ; / % 路径绕过，执行重置清空测试库；已按设计澄清双重防线修复并验证）。第 2 轮遗留登记 tasks.md V1.10：R2-1 重置等待其他测试辅助请求 → T-131（须先于或随 API-404 合入）；GeneralIpRateLimitFilter 改用 TestSupportPaths → T-131；真实 Tomcat 路径变体测试 → T-131，经 Nginx 链路由 TC-238 / TC-239 覆盖；R2-2 stopAndAwait 超时后再启动出现双线程 → T-133。T-131 1.9→2.05、T-133 0.65→0.75；1A 79.75 / 合计 212.2 人天，关键路径 28.85 不变 | 项目经理 | docs/05-dev/reviews/CR-T-009.md |
| 2026-12-10 | T-133 合入 | 代码评审 2 轮通过（第 1 轮结论通过，但一般问题 1「停止超时后再启动、新线程未进入首个周期时 stopAndAwait 误报 true」由项目经理决定本分支修复，采纳建议 2、5）。交付：Lettuce 重连退避 5/10/20/40/60 秒永不停止；幂等占位带 token（Lua 比较后替换 / 删除）；完整上下文集成测试须继承 IntegrationTestBase 的 ArchUnit 守卫；R2-2 投递器 / 扫描器串行锁 + 中断检查，stopAndAwait 以 tryLock 确认无周期在运行。R2-2 采用「中断检查 + 串行锁」而非「拒绝再启动」（避免 T-009 重置第 7 步失败后投递器永不恢复），评审认可。遗留登记 tasks.md V1.11：建议 7（重置不等 API-404 scanAll）、建议 8（补两条用例）→ T-131（2.05→2.15，须先于或随 API-404 合入）；建议 6 HealthDegradedIT → T-055（可选）；建议 3、4 留档。1A 79.85 / 合计 212.3 人天，关键路径 28.85 不变 | 项目经理 | docs/05-dev/reviews/CR-T-133.md |

## 需求变更
| 编号 | 标题 | 状态 | 纳入迭代 / 版本 |
|---|---|---|---|
| CHG-001 | 手机浏览器验收改为仅设备模拟 | 已实施 | PRD V1.1（基线阶段，不涉及迭代） |
| CHG-002 | 发货前退款原因收窄、取消原因改为必选、REQ-019-AC6 措辞修订 | 已批准（PRD V1.2、交互说明 V1.1 已更新） | P4 按 PRD V1.2 纳入：取消原因 Sprint 1A，另两项 Sprint 2 |
| CHG-003 | 商家站内消息补「解除违规、解除冻结」，新增 REQ-043-AC4～AC7 | 已批准（PRD V1.3、交互说明 V1.2、设计 V1.1 已更新） | P4 按 PRD V1.3 纳入 Sprint 4（随 REQ-042） |
| CHG-004 | 测试发现的 PRD 歧义 / 冲突统一澄清（16 项，新增 8 条 AC、修改 8 条） | 已批准（PRD V1.4、交互、设计、任务、用例已更新） | 分布在 1A～S4（1A 仅项 14） |

## 风险与问题
| 编号 | 描述 | 影响 | 应对措施 | 状态 |
|---|---|---|---|---|
| RISK-01 | 孤品不适用七天无理由退货存在法律解释风险（PRD C-06 相关） | 真实运营时可能被认定违规 | 演示期按「购买时显著提示 + 买家勾选确认」执行；真实运营前法务确认 | 跟踪中 |
| RISK-02 | 平台代收货款再结算给商家有「二清」合规风险（PRD C-06） | 真实运营不可直接沿用 | 真实运营前改为持牌支付机构分账（资金模式切换不在 NFR-010 范围内） | 跟踪中 |
| RISK-03 | AI 导购「编造 0 处」验收门槛高，依赖评测集与模型能力 | 可能拖慢 Sprint 1B | 导购技术验证与 Sprint 1A 并行（A-34） | 跟踪中 |
| RISK-04 | 买家端、商家后台、运营后台同源部署（免费穿透单一地址），买家端 XSS 可能借后台登录态调用后台接口（P3 评审 TL-A11） | 后台数据被越权操作 | CSP、各端 Cookie Path 收窄、Nginx 代理白名单；迁移云主机或购买固定域名时拆分子域名 | 跟踪中 |
| RISK-05 | Windows 10 不验收：电脑浏览器与客户端只在 Windows 11 验收，与 PRD「Windows 10/11」不一致 | Win10 兼容问题无法提前发现 | 登记风险；Sprint 4 前如有 Win10 环境再补测；是否走变更修改 PRD 待定 | 跟踪中 |
| RISK-06 | 测试工具缺口（可推进时钟、故障注入、限流放宽等）设计澄清未完成（PRE-10） | 1A 部分用例阻塞、准出受影响 | 设计澄清已完成（2026-12-03），待 T-131 / T-006 / T-003 / T-034 实现 | 跟踪中 |
| RISK-07 | 待下次设计澄清的两处设计矛盾：① 自动确认暂停 / 恢复的承担方（architecture.md 3.2 与 fulfillment.md 第 6 节不一致，tasks R-16，须在 S2 T-077 开工前澄清）；② API-397 clock_at 下限晚于 REQ-030-AC4 / REQ-020-AC5/7/8 的时刻，与 API-404 说明矛盾（RQ-14，用例暂平移 1～3 天） | 实现或验收口径分歧 | 2026-12-05 设计澄清：① 由 trade 承担（`TradeOrderService.pauseAutoConfirm / resumeAutoConfirm`，trade.md V1.2），落到 T-077；② 用户选方案 B，clock_at 下限改为 CLOCK_AT_MIN（2026-10-01），落到 T-131，用例按 PRD 原日期执行（RQ-14 关闭） | 已关闭 |
| RISK-08 | 用户决定不提供 NFR-019 备案截图（PRE-01 跳过，2026-12-04）；百炼 API Key 与 cpolar 账号已具备 | NFR-019 无书面证明，真实运营前需补齐 | 真实运营前由用户补充备案证明；演示期接受 | 跟踪中 |
| RISK-09 | T-001 评审遗留：① 问题 13 仓库路径含非 ASCII 字符时 HealthDegradedIT 失败（测试 tmpdir 指向构建目录），当前路径纯 ASCII 不受影响，顺延 T-004 / T-006 修复；② 客户端断开异常（AsyncRequestNotUsableException）移交 T-052；③ 8 项需设计澄清（版本号更正、dev 缺省口令约定、环境变量补登、字段级错误码取值、BizException 结构化 data（T-004 前）、请求金额类型、40001/40002 与方法不支持口径、CRLF 例外） | 后续任务口径不一 | 2026-12-05：③ 8 项设计澄清已定稿（BizException 结构化 data 等，落到 T-004 / T-006 / T-010）；① 由 T-006 修复（DoD 含中文路径下 verify）；② 已写入 T-052 ；2026-12-08 T-006 合入：① 已修复 HealthDegradedIT（中文路径下单独通过），但任何使用 Mockito 的测试在非 ASCII 路径下仍会失败，「仓库须位于纯 ASCII 路径」约束保留 | 已关闭 |
| RISK-10 | T-002 评审遗留：① 需设计澄清——coding-standards 第 10 节补入 7 个前端开发依赖、登记环境变量 `INKSTONE_DEV_PROXY_TARGET` 与「重新生成前端锁文件需 npm ≥ 11.21」、`/ws` 代理路径是否删除（T-003 开工前定）、T-002 完成定义中「经代理访问 /actuator/health」与设计冲突（按「任一 dev 接口」验收，计划修订时改写）；② npm audit 4 个中危（@vue/test-utils → js-beautify 链，仅开发依赖，不进产物）；③ dev 环境 Origin 允许来源须包含 localhost:5173/5174/5175，转 T-011 / T-012；④ 5 条代码建议（README 命令写法、注释引用、Vite 共用配置无测试、.npmrc 镜像覆盖说明、404 路由注释）留档，后续顺手修 | 后续任务口径不一、联调写操作 40301 | 2026-12-05：① 设计澄清已定稿（依赖、环境变量、npm 版本、删除 `/ws` 代理→T-005），T-002 DoD 措辞已更正；③ Origin 允许来源已写入设计并落到 T-011 / T-012；② npm audit 中危与 ④ 代码建议维持留档 | 跟踪中（仅余 ②④） |
| RISK-11 | T-003 遗留：① ~~3 项 DoD 待用户验证~~ 已于 2026-12-05 补录（CR-T-003）：穿透可用、安全头可见、GQ-04 两台设备均取到真实 IP、cpolar 追加 XFF 且伪造无效；② 需设计澄清——8.1 启动前「先构建」、6.5 补登 9 个环境变量、6.1 / 7.2 备注 `/healthz`、6.3 登记访问日志附加字段与 `request_id`、6.4 或 api.md 2.2 备注网关在应用不可用时返回 50301；③ 写入后续任务：T-006 Redis 键前缀按 3.9.4 实现，T-131 API-397 重置后重新回填 `sys_file` sha256 / size，T-055 无需兜底（GQ-04 已取到真实 IP） | 口径不一 | 2026-12-05：② 设计澄清已定稿（request_id 贯通的 Nginx 小修并入 T-006）；③ 已落到 T-006（Redis 键前缀）、T-131（重置后回填 sha256 / size）、T-055（无需兜底） | 已转任务 |
| RISK-12 | 1A 前端单线负荷：前端合计 27.85 人天，略超 1A 关键路径 27.75 人天，且只有 1 名前端（tasks R-18） | 1A 实际完成时间可能由前端决定 | 后端瓶颈前段期间前端按 mock 先做 admin-ui；按后端接口就绪顺序排前端任务；1A-1 结束时复核前端进度，必要时由用户决定临时增加前端人力或把非 G-1 必需页面（如 T-030、T-045）放到 1A 末尾 | 跟踪中 |

## 版本发布记录
| 版本 | 日期 | 迭代 | 说明 | 标签 |
|---|---|---|---|---|
