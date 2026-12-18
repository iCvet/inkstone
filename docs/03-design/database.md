# 数据库设计 — 砚台文化电商平台（暂名，项目目录 inkstone-mall）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.12 |
| 状态 | 已评审 |
| 负责角色 | 架构师 |
| 依据 | PRD V1.5（含 CHG-001～CHG-005）、交互说明 V1.1、概要设计 architecture.md V0.4、接口设计 api.md V0.3、用户 2026-11-25 选型决策、用户 2026-11-26 决策、技术评审记录 reviews/design-review-v0.4.md、设计澄清 PRE-10、设计澄清（CR-T-007）、设计澄清（CR-T-008、CR-T-007 遗留）、设计澄清（T-009 开发）、设计澄清（T-011 开发）、设计澄清（T-010 开发）、设计澄清（T-012 开发） |
| 更新日期 | 2026-12-18 |

> 本文分两部分编写。**第一部分（V0.1～V0.2）**定下：数据库与命名规范、公共字段与类型约定、概念模型、全量表清单、统一枚举与状态字典（含事件类型）、业务编号规则。**第二部分（V0.3，数据库包）**补充第 4 节物理表结构与索引、5.17 操作日志动作、第 7～9 节，并同步编写 `schema.sql`（建表）与 `seed.sql`（种子）；第二部分没有改动第一部分定下的表名、枚举编码和编号格式，需要调整框架的事项另行提出。

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-25 | 第一部分（框架）：命名规范、公共字段、类型约定、反范式与外键约定；4 张领域概念模型；50 张表的清单；统一枚举与状态字典；业务编号规则；第 4、7～9 节留待第二部分 | 架构师 | CHG-002（取消原因、售后原因矩阵、发货前退款标记、P-17 计数口径已体现） |
| V0.2 | 2026-11-25 | 按用户 2026-11-25 选型决策修订（引入 Redis 7.4 与 RabbitMQ 4——V0.3 起按 architecture.md 改为 Redis 8.x，architecture.md 3.9、ADR-003 / 015）：(1) 1.1 写明数据库是业务状态唯一来源、Redis 与 RabbitMQ 不保存权威数据；(2) 新增第 51 张表 `sys_outbox_event`（事务外发表），`msg_notice` 增加事件去重唯一键；`acc_session`、`acc_sms_code`、`acc_login_guard` 仍以数据库为准；(3) 新增 5.19 事件类型字典；(4) 第 6 节发号改为 Redis `INCR` + 唯一约束兜底；(5) P-18 默认值确认（演示 ¥200、测试 ¥100）；(6) 1.3 保留期清理补充已投递事件 | 架构师 | — |
| V0.3 | 2026-11-26 | 第二部分（数据库包）：(1) 补全第 4 节 51 张表的物理结构（字段、主键、唯一约束、CHECK、生成列、索引及其服务的查询、反范式理由），新增 4.0 通用约定与 4.52 扫描任务与索引对照；(2) 补全 5.17 操作日志动作与对象类型；(3) 补全第 7 节需求 → 表映射（读 / 写）、第 8 节初始化数据、第 9 节迁移与演进策略；(4) 同步编写 `schema.sql`（与第 4 节一致的 MySQL 8.4 DDL）与 `seed.sql`（base + demo 种子）。未改动第一部分的表名、枚举编码和编号格式 | 架构师 | CHG-002（`trd_order.cancel_reason` CHECK、`as_aftersale.is_before_shipment` CHECK、P-17 按售后单行数计数已落实） |
| V0.4 | 2026-11-26 | 第二部分一致性收尾（不改表结构）：(1) 表清单第 15、24、27、29、46 行描述按第 4 节更新（`prd_sku.image_file_id` 规格图、`gd_session` 上下文与归入时间、`gd_feedback` 每条回答一份、`cs_conversation.current_product_id`、`msg_notice.occurred_at` / `target_ref`）；1.5 唯一约束表述同步；(2) 1.4 登记 `gd_llm_call.cost_amount` DECIMAL(12,6) 例外；(3) 5.6 登记 `divider_type`、`boundary_type`，5.7 登记 `cs_message.tip_code`；(4) 5.14 登记跳转目标 `target_ref` 口径与桌面通知专用目标 `CASHIER`，写明 MQ-02 / CQ-02 的生成条件；(5) 5.17 补 `ARCHIVE_CREATE`、`ARCHIVE_SAVE`、`ENTRY_SAVE`、`SHOP_PROFILE_UPDATE`、`RETURN_ADDRESS_*`、`AFTERSALE_DEADLINE_REMIND`，并写明分册已对齐的编码；(6) 5.19 `archive.reviewed` 含下线、`application.reviewed` 只在通过时生成消息、`cs.merchant_replied` 生成条件；(7) 第 6 节改正：渠道退款单号 `TK` 不建唯一索引，唯一性由发号器保证；(8) 第 8 节登记 D-Q1～D-Q3「待用户终审确认」与 base 种子全部环境加载的落实位置 | 架构师 | — |
| V0.5 | 2026-11-28 | 处理技术评审意见（design-review-v0.4）：(1) TL-A04：`pay_notify` 去重改为「按序加锁 → 查重 → 判定 → 插入」，`DUPLICATE` 从 5.10 枚举与 CHECK 中删除（重复通知只记日志）；(2) TL-A02：4.0 第 8 条与 4.52 扫描写法改为「无锁取 ID → 逐条独立事务 `FOR UPDATE SKIP LOCKED` 复核」；(3) TL-A05：1.4 时间写明应用 Clock 截断到秒；(4) TL-A07：`pay_refund.channel_refund_no` 插入时生成、非空，模拟与沙箱都以 TK 幂等（4.39、第 6 节）；(5) TL-A14：`pay_payment.next_query_at` 与索引替代按创建时间扫描；(6) TL-B11 / PM-D11 / PM-D03：`gd_session.streaming_answer_id`（每会话单流）、`recommend_followup_count`（送礼追问轮数），`gd_message.is_source_fallback` 与 `(status, created_at)` 索引（STREAMING 超时判定）；(7) PM-D05：5.14 / 5.19 增加 `PRODUCT_VIOLATION_LIFTED`、`SHOP_UNFROZEN` 与事件 `product.violation_lifted`、`shop.unfrozen`；(8) TL-A09：种子改为 `INSERT … ON DUPLICATE KEY UPDATE id = id`，8.1 写明 API-397 重置步骤与种子集成测试；(9) TL-B16：`SETTLEMENT_HOLD` 不写日志、派生显示；(10) A1：`shop_application.qualification_file_ids` 内容改为按资质类型分组的 JSON 对象；(11) TL-B04：接口字段一律与列名同名，`is_ever_ordered` 注释更正，`apply_seq` 不落库 | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-11-28 | CHG-003 联动（已批准，**不改表结构、CHECK 与种子数据**，schema.sql 不变）：5.14 `PRODUCT_VIOLATION_LIFTED` / `SHOP_UNFROZEN` 与 5.19 `product.violation_lifted` / `shop.unfrozen` 备注改为「CHG-003 已批准，PRD V1.3」，`product.violation_lifted` 注明载荷新增 `shop_frozen`（`sys_outbox_event.payload` JSON 字段，不落独立列）；5.17 注明 NFR-014 关键操作「解除违规、解除冻结」对应 `PRODUCT_VIOLATION_LIFT` / `SHOP_UNFREEZE`（已有）；第 7 节 REQ-042 行补两个解除事件、REQ-043 行补监管类消息来源、NFR-014 落点补操作日志动作 | 架构师 | CHG-003 |
| V1.2 | 2026-12-03 | 设计澄清 PRE-10（**不改表结构、CHECK 与种子数据**；schema.sql / seed.sql 只改注释中的任务归属）：(1) 第 8、9 节任务归属与任务计划一致（tasks.md R-11）：种子拆分与 Flyway 基线为 T-001（原写「T-001 / T-002」）、完整行政区划为 T-013（seed.sql 原写 T-002）、演示图片为 T-003（原写 T-001）；(2) 8.1 新增 test 专用夹具层 `db/seed/test-fixtures/`（只由 API-397 `fixtures` 在 test profile 执行，首个 `REQ014_SHOP_STORY`），测试环境重置补时钟与 `clock_at`；8.2 / 8.3 D-Q2 写明可推进时钟即 API-404；(3) 5.10 注明 API-401 响应中的 `DUPLICATE` 不是库表枚举 | 架构师 | 设计澄清 PRE-10 |
| V1.3 | 2026-12-03 | CHG-004 联动（已批准，PRD V1.4；**不改表结构、CHECK 与种子数据**，schema.sql / seed.sql 不变）：(1) 项 6：4.25 `gd_message.gen_params` 写明 JSON 内容含 `temperature`、`max_tokens` 与 `finish_reason`（`length` 时回答仍为 `COMPLETED`、评测按不通过）；(2) 项 16（修正设计缺口）：5.18 购物车「已失效」增加「条目 SKU 可售库存 = 0」（按条目 SKU 判定，新增派生状态行），商品级「已售罄」口径不变；(3) 项 14：5.19 `order.auto_confirmed` 生产模块改为 trade（`TradeOrderService.completeReceipt`，由自动确认扫描或截止后买家点击触发），`order.confirmed` 触发限定为截止时刻之前；5.17 `ORDER_CONFIRM` 注明截止后由买家触发时操作人为系统 | 架构师 | CHG-004 |
| V1.4 | 2026-12-05 | 设计澄清（RISK-07 ②、CR-T-003 偏差 ⑧；**不改表结构、CHECK 与种子数据**，schema.sql / seed.sql 不变）：8.1「测试环境重置」——`clock_at` 下限改为 `2026-10-01T00:00:00+08:00`（允许早于种子最晚时刻），`DEMO` 重置后按实际文件回填 `sys_file` 演示图片的 `sha256` / `size_bytes`；与 api/system.md V1.3 API-397 一致 | 架构师 | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07） |
| V1.5 | 2026-12-08 | 设计澄清（CR-T-007 需转架构师的问题 1；**只改一条 CHECK，不改表结构与种子数据**）：`ck_sys_outbox_event_event_type` 补 `product.violation_lifted`、`shop.unfrozen`，与 5.19 的 22 个事件类型一致。这两个类型在 V0.5（PM-D05）登记到 5.19 时只同步了 `msg_notice` 的 CHECK，漏改本约束；V1.1（CHG-003）写「不改 CHECK」沿用了这一遗漏。4.51「约束与备注」改为「5.19 的 22 个类型」并写明守卫测试；schema.sql 同步。已合入的基线迁移不修改，按第 9 节新增迁移重建该约束（T-007 返工实现） | 架构师 | 设计澄清（CR-T-007）；CHG-003 遗留 |
| V1.6 | 2026-12-09 | 设计澄清（CR-T-008 问题 6、CR-T-007 遗留；**不改表结构、索引、CHECK 与种子数据**，schema.sql 不变）：(1) 4.51 登记投递器取批事务固定 READ COMMITTED 及原因（避免多实例范围 `FOR UPDATE` 间隙锁死锁），禁止回退；(2) 4.52 扫描查询写法改为 `ORDER BY 截止列, id` + 键集续批，说明现有「状态 + 截止列」索引隐含主键次序、无需新增索引 | 架构师 | 设计澄清（CR-T-008）、设计澄清（CR-T-007 遗留） |
| V1.7 | 2026-12-09 | 设计澄清（T-009 开发；**不改表结构、索引、CHECK 与种子数据**，schema.sql / seed.sql 不变）：(1) 8.1「测试环境重置」改为清空**全部 51 张表（含禁删表与 `sys_region`）**、只保留 `flyway_schema_history`，`sys_region` 随 base 种子恢复（原写「除 `sys_region` 外」，与 api/system.md API-397 第 2 步矛盾，按实现与接口统一）；原 ①～⑥ 编号清单删去，步骤与各步承接任务以 api/system.md V1.7 API-397 为唯一来源，写明密码哈希重写由 T-012、知识片段补建由 T-048、可见快照由 T-049 经 `TestDataResetListener` 实现；并要求 T-013 的完整行政区划种子用多行 `INSERT`；(2) 4.47 登记 API-398 越界时同步放宽 `min_value` / `max_value`（仅测试库）；5.16 登记 P-07 不可单独覆盖、P-10～P-18 编码不实现字典接口的理由；(3) 4.48 `operator_name` 写明展示名快照的取回规则（「申请人」按动作判定，不按名称文字），不加列；(4) 5.17 写明「每个动作只属于一个对象类型」，`target_type` 由动作决定；(5) 补充（CR-T-009 第 1 轮）：4.48 写明快照最长 39 字、`Operator` 构造按 ≤ 50 码点校验、写入只经工厂（ArchUnit）；8.1 写明重置前校验库名 `inkstone_test` | 架构师 | 设计澄清（T-009 开发） |
| V1.8 | 2026-12-15 | 设计澄清（T-011 开发；**不改表结构、索引、CHECK 与种子数据**，schema.sql / seed.sql 不变）：4.5 写明 `code_hash` 的计算输入与密钥口径（architecture.md V1.12 6.5）；校验查询改为「该手机号 + 用途最近一次发送的一条，取出后再判断已用与过期」，原写「最近一条未使用、未过期」会使新码用掉后更早的旧码重新可用 | 架构师 | 设计澄清（T-011 开发） |
| V1.9 | 2026-12-16 | 设计澄清（T-010 开发）（**不改表结构、索引、CHECK 与种子数据**，schema.sql / seed.sql 不变）：4.49 缩略图文件名后缀由 `.webp` 改为 `.jpg`（用户 2026-12-16 确认），`thumb_key` 仍只存前缀；`width` / `height` 写明按显示方向（EXIF 方向、视频旋转之后） | 架构师 | 设计澄清（T-010 开发） |
| V1.10 | 2026-12-17 | CHG-005 联动（已批准，PRD V1.5 NFR-021；**不改表结构、CHECK 与种子数据**，schema.sql / seed.sql 不变，无迁移）：4.49 `size_bytes`、`sha256`、`width` / `height` 说明改为保存后的文件（去除隐私信息之后，png 按 eXIf 方向），补存量与 NFR-021 的口径；第 7 节补 NFR-021 落点 | 架构师 | CHG-005 |
| V1.11 | 2026-12-18 | 设计澄清（T-012 开发）（**不改表结构、索引、排序规则、CHECK 与种子数据**，schema.sql / seed.sql 不变，无迁移）：4.3 写明运营账号名在应用层精确比对；4.6 写明 `login_key` 按不区分大小写与重音的唯一键共用计数，为期望行为（architecture.md V1.22 13.26） | 架构师 | 设计澄清（T-012 开发） |
| V1.12 | 2026-12-18 | 设计澄清（T-014 开发）（**不改表结构、索引、CHECK 与种子数据**，schema.sql / seed.sql 不变，无迁移）：(1) 5.17 PRODUCT 组补商家动作 `PRODUCT_CREATE`、`PRODUCT_LIST`、`PRODUCT_DELIST`、`PRODUCT_DELETE`、`PRODUCT_PRICE_UPDATE` 及前后值口径，写明运营监管页只展示违规下架 / 解除违规两类；(2) 4.15 写明孤品草稿未填价格时没有 SKU、非草稿孤品恰有 1 条；T-014 返工后补（不再升号）：`PRODUCT_PRICE_UPDATE` 含义列改为「改价（非草稿商品…）」，动作名称为括号前的「改价」 | 架构师 | 设计澄清（T-014 开发） |

---

## 1. 概述

### 1.1 数据库
- **类型与版本**：MySQL 8.4 LTS（本地开发允许 8.4 及以上，含本机 9.1）；存储引擎 InnoDB。
- **字符集 / 排序规则**：`utf8mb4` / `utf8mb4_0900_ai_ci`（全库、全表统一）。utf8mb4 支持 Unicode 扩展区汉字（NFR-017）；`VARCHAR(n)` 的 n 按字符（码点）计，与业务「字数」一致。
- **时区**：服务器 `default-time-zone='+08:00'`；JDBC 连接 `connectionTimeZone=Asia/Shanghai&forceConnectionTimeZoneToSession=true`；所有时间按北京时间存储（NFR-018）。
- **库名**：`inkstone_dev`（本地）、`inkstone_test`（集成测试 / 测试环境）、`inkstone`（演示环境）。
- **迁移工具**：Flyway（`backend/src/main/resources/db/migration`）。
- **与 Redis / RabbitMQ 的关系**（architecture.md 3.9）：MySQL 是**业务状态的唯一来源**。Redis 只放可丢失、可从数据库重建的数据（会话缓存、参数缓存、限流计数、幂等键、发号、在线状态），RabbitMQ 只承载已提交事务的异步副作用，事件先写入本库 `sys_outbox_event` 再投递。因此本库的表结构不得依赖 Redis 或 MQ 中的数据才能保持正确；Redis 清空或 MQ 消息丢失后，业务数据仍然完整、一致。

### 1.2 命名规范
| 对象 | 规则 | 示例 |
|---|---|---|
| 表名 | snake_case，**单数**；`模块前缀_实体`；模块主实体与前缀同名时直接用前缀 | `trd_order`、`pay_payment`、`shop`、`cart_item` |
| 模块前缀 | acc 账号、shop 店铺、prd 商品、cul 文化内容、kb 知识库、gd 导购、cs 客服、cart 购物车、trd 交易、pay 支付、ful 履约、as 售后、stl 结算、msg 消息、sys 系统 | — |
| 字段名 | snake_case；不用 MySQL 保留字；同一含义全库同名 | `buyer_id`、`shop_id`、`paid_at` |
| 主键 | `id`，`BIGINT` 自增 | — |
| 逻辑外键 | `{被引用表去前缀的实体名}_id` | `order_id`、`order_item_id`、`archive_version_id` |
| 时间字段 | 时刻用 `_at` 结尾（`paid_at`、`pay_deadline` 例外：截止时刻统一用 `_deadline` 结尾） | `shipped_at`、`handle_deadline` |
| 布尔字段 | `is_` 开头，`TINYINT(1)`，0 / 1 | `is_default`、`is_before_shipment` |
| 金额字段 | `_amount` 结尾 | `paid_amount`、`refund_amount` |
| 比例字段 | `_rate` 结尾，百分数 | `commission_rate`（5.00 表示 5%） |
| 状态 / 枚举字段 | `status` 或 `{含义}_type` / `{含义}_reason` | `status`、`product_type`、`cancel_reason` |
| 业务编号 | `{对象}_no` | `order_no`、`pay_no`、`aftersale_no` |
| 普通索引 | `idx_{表}_{字段}[_{字段}]` | `idx_trd_order_status_pay_deadline` |
| 唯一索引 | `uk_{表}_{字段}[_{字段}]` | `uk_trd_order_order_no` |
| CHECK 约束 | `ck_{表}_{含义}` | `ck_trd_order_cancel_reason` |

### 1.3 公共字段
| 字段 | 类型 | 说明 | 适用 |
|---|---|---|---|
| `id` | `BIGINT NOT NULL AUTO_INCREMENT` | 主键 | 全部表 |
| `created_at` | `DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP` | 创建时间；应用层用注入的 Clock 显式赋值，默认值只作兜底 | 全部表 |
| `updated_at` | `DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` | 更新时间 | 全部表（只追加不修改的日志类表可省略，须在表说明中写明） |
| `deleted_at` | `DATETIME NULL` | 软删除时间；NULL 表示未删除 | 只用于允许删除、又需要保留痕迹的表：`acc_address`、`shop_return_address`、`cul_knowledge_entry`（仅草稿可删）、`cart_item` 不用（直接物理删除） |

- **禁止物理删除的表**（NFR-014）：`trd_order`、`trd_order_item`、`pay_payment`、`pay_payment_order`、`pay_notify`、`pay_return_back`、`pay_refund`、`as_aftersale`、`stl_record`、`stl_adjustment`、`stl_batch`、`sys_operation_log`、`cul_archive_version`（含审核结论）、`shop_application`。应用不提供删除路径，迁移脚本也不得删除这些表的数据。
- **按保留期清理的表**（物理删除）：`gd_session` / `gd_message` / `gd_message_source` / `gd_feedback` 保留 90 天（NFR-009）；`msg_notice` 90 天（REQ-043）；`cs_message` 180 天（NFR-014）；`sys_operation_log` 至少 180 天（首期不清理）；`acc_sms_code`、过期 `acc_session` 7 天后清理；`sys_outbox_event` 中「已投递」的事件 7 天后清理（「待投递」的不清理）。
- 商品「已删除」、文化档案「已作废」等是**业务状态**，不是软删除，记录保留。

### 1.4 类型约定
| 类别 | 约定 |
|---|---|
| 金额 | `DECIMAL(12,2)`，单位元（NFR-015）；Java 用 `BigDecimal`；接口以字符串 `"6800.00"` 传输；汇总值在查询中计算，不落库 |
| 比例 | `DECIMAL(5,2)`，百分数（`5.00` = 5%）；佣金 = 结算基数 × 比例 ÷ 100，`HALF_UP` 四舍五入到分 |
| 金额例外 | `gd_llm_call.cost_amount` 用 `DECIMAL(12,6)`：单次模型调用费用常低于 0.01 元，按 2 位小数会归零，导致 P-18 预算累计失真；该列只用于预算统计与抽检展示，不参与交易与结算金额（展示时四舍五入到 4 位） |
| 时间 | `DATETIME`（精确到秒），北京时间；只表示日期的用 `DATE`。**应用注入的 `Clock` 截断到秒**（`Clock.tick(…, Duration.ofSeconds(1))`），写入值与截止判定都是整秒，避免 `DATETIME(0)` 对毫秒四舍五入进位造成边界不稳（TL-A05） |
| 截止时刻 | 计时开始时按当时参数值计算并写入（如 `pay_deadline = 提交时刻 + P-01`），参数修改不影响已写入的截止时刻（REQ-038 规则 2） |
| 枚举 / 状态 | `VARCHAR(32)` 存英文大写编码（第 5 节），配 `CHECK (col IN (...))`；Java 用枚举类（`code` + `label`），接口传编码，展示文字由前端按字典映射 |
| 布尔 | `TINYINT(1) NOT NULL DEFAULT 0` |
| 短文本 | `VARCHAR(n)`，n 取 PRD 字数上限（如商品名称 2–60 字 → `VARCHAR(60)`）；下限在应用层校验 |
| 长文本 | ≤ 5000 字用 `VARCHAR(5000)`；更长或结构化内容用 `TEXT` / `JSON` |
| 手机号 | `CHAR(11)`；存完整号码，脱敏在展示层处理（NFR-008） |
| 业务编号 | `VARCHAR(20)`（订单号 16 位、带前缀的 18 位） |
| 文件引用 | 存 `sys_file.id`；多图按第 1.5 节约定 |
| 向量 | `MEDIUMBLOB`（float32 小端序列），另存维度与模型名 |
| 密码 / 令牌 | 密码存 BCrypt 哈希 `VARCHAR(72)`；会话令牌只存 SHA-256 摘要 `CHAR(64)` |

### 1.5 范式、反范式与外键约定
- **默认第三范式**。以下反范式是有意为之，第二部分须在对应表的「约束与备注」中写明理由：
  1. **快照字段**：订单商品快照（名称、主图、规格文字、类目属性、单价、七天无理由属性）、订单地址快照、售后单的退货地址快照、结算记录的金额与比例快照——业务要求「之后的修改不影响已有记录」（REQ-003 规则 3、REQ-008 规则 5、REQ-036）。
  2. **随父对象整体读写、从不单独查询的图片 ID 列表**用 `JSON` 数组存在父行：档案配图、参考依据图片、知识条目配图、入驻资质与代表作品图、售后凭证、拒绝凭证、客服消息图片。商品图片与视频要单独排序、取主图供列表使用，**单独成表** `prd_media`。
  3. **冗余计数 / 累计列**：`trd_order_item.refunded_amount`、`refunded_qty`（退款成功时在订单锁内累加，供发货件数、售后金额上限与订单关闭判定使用）。P-17 售后次数**不冗余计数**，取该订单商品下的售后单行数（含已撤销、已拒绝；CHG-002 要点 1-4）。
  4. **头表指针**：`cul_archive.effective_version_id` / `working_version_id`、`cul_knowledge_entry.published_revision_id` / `draft_revision_id`，用于表达「同一商品最多 1 个生效版本 + 1 个修订版本」并加速查询。
- **不建物理外键**：逻辑外键列一律建索引，由服务层在事务内保证引用有效。理由：(a) 热点行（孤品、SKU）的条件更新与订单插入并发时，外键校验会追加共享锁、增加锁等待与死锁概率（NFR-004）；(b) 保留期清理类表（导购、消息）需要独立删除。ER 图中的关系即逻辑外键。
- **用唯一约束承载业务唯一性**（第二部分落实）：手机号（每类账号内）、店铺名称（含待审核申请占用，REQ-039）、各业务编号、结算记录 `order_id`、确认订单令牌、支付通知「渠道 + 渠道交易号」、同一分类下知识条目标题、导购 / 客服消息 `client_msg_id`（会话内）、导购反馈「每条回答一份」（`gd_feedback.message_id` 唯一）、买家—店铺客服会话、事务外发表 `event_id`、站内消息「事件 ID + 接收方类型 + 接收方 ID」（消费幂等，architecture.md 3.9.2）。
- **用 CHECK 承载必须成立的不变量**（示例）：订单为「已取消」时 `cancel_reason` 不为空（CHG-002 要点 2-1）；售后发货前退款时类型必须是「仅退款」；金额 ≥ 0；SKU 库存 ≥ 0。

### 1.6 数据字典的写法（第二部分遵守）
- 每个枚举字段在第 5 节登记：`表.字段 | 编码 | 中文名 | 说明`；第 4 节字段说明只写「见数据字典 5.x」，不重复列值。
- 编码一经发布不改名、不复用；新增值追加在末尾，并在修订记录中注明。
- 只用于展示、可由其他字段推出的状态（如「已售罄」「售后中」）登记在 5.18「派生状态」，**不落库**。
- 同一业务概念在多张表出现时编码相同（如快递公司编码用于发货与退货物流）。

---

## 2. 概念模型（ER 图）
> 只画实体、主键与关键逻辑外键；完整字段见第 4 节（第二部分）。

### 2.1 账号、店铺与商品
```mermaid
erDiagram
    acc_buyer ||--o{ acc_address : "拥有"
    acc_buyer ||--o{ cart_item : "加入"
    acc_merchant ||--o| shop_application : "提交（一个账号一个申请）"
    acc_merchant ||--o| shop : "开通后经营"
    shop_application ||--o| shop : "审核通过生成"
    shop ||--o{ shop_return_address : "退货地址 1-5"
    shop ||--o{ prd_product : "发布"
    prd_product ||--o{ prd_media : "图片与视频"
    prd_product ||--o{ prd_spec : "规格维度 0-2"
    prd_spec ||--o{ prd_spec_value : "规格值"
    prd_product ||--|{ prd_sku : "SKU（孤品 1 条）"
    prd_sku ||--o{ cart_item : "被加入"
    acc_buyer {
        bigint id PK
    }
    acc_merchant {
        bigint id PK
    }
    shop {
        bigint id PK
        bigint merchant_id FK
    }
    prd_product {
        bigint id PK
        bigint shop_id FK
    }
    prd_sku {
        bigint id PK
        bigint product_id FK
    }
```

### 2.2 文化内容与知识库
```mermaid
erDiagram
    prd_product ||--o| cul_archive : "一份档案"
    cul_archive ||--|{ cul_archive_version : "按版本"
    cul_archive_version ||--o{ cul_archive_pattern : "石品花纹"
    cul_archive_version ||--o{ cul_archive_reference : "参考依据"
    cul_knowledge_entry ||--o{ cul_archive_pattern : "被引用（可选）"
    cul_knowledge_entry ||--|{ cul_knowledge_revision : "内容修订"
    cul_knowledge_revision ||--|{ cul_knowledge_source : "出处 1-10"
    cul_archive_version ||--o{ kb_chunk : "切片"
    cul_knowledge_revision ||--o{ kb_chunk : "切片"
    cul_archive {
        bigint id PK
        bigint product_id FK
        bigint effective_version_id FK
        bigint working_version_id FK
    }
    cul_archive_version {
        bigint id PK
        bigint archive_id FK
        int version_no
    }
    cul_knowledge_entry {
        bigint id PK
        bigint published_revision_id FK
        bigint draft_revision_id FK
    }
    kb_chunk {
        bigint id PK
        varchar source_type
        bigint source_version_id
    }
```

### 2.3 交易、支付、履约、售后与结算
```mermaid
erDiagram
    acc_buyer ||--o{ trd_checkout : "进入确认订单页"
    trd_checkout ||--o{ trd_order : "提交生成（按店铺拆单）"
    shop ||--o{ trd_order : "收单"
    trd_order ||--|{ trd_order_item : "商品快照"
    trd_order ||--o{ pay_payment_order : "关联"
    pay_payment ||--|{ pay_payment_order : "覆盖 1-N 个订单"
    pay_payment ||--o{ pay_notify : "到账通知"
    pay_payment ||--o{ pay_return_back : "异常款项退回"
    trd_order ||--o| ful_shipment : "发货"
    ful_shipment ||--o{ ful_trace : "轨迹节点"
    trd_order_item ||--o{ as_aftersale : "售后（累计 ≤ P-17）"
    as_aftersale ||--o| as_aftersale : "重新申请关联原单"
    as_aftersale ||--o{ pay_refund : "原路退款请求"
    pay_return_back ||--o{ pay_refund : "原路退回请求"
    trd_order ||--o| stl_record : "完成时生成"
    stl_record ||--o{ stl_adjustment : "冲减明细"
    stl_batch ||--o{ stl_record : "结算批次"
    trd_order {
        bigint id PK
        varchar order_no UK
        bigint checkout_id FK
    }
    pay_payment {
        bigint id PK
        varchar pay_no UK
    }
    as_aftersale {
        bigint id PK
        varchar aftersale_no UK
        bigint order_item_id FK
    }
    stl_record {
        bigint id PK
        varchar record_no UK
        bigint order_id UK
    }
```

### 2.4 导购、客服、消息与系统
```mermaid
erDiagram
    acc_buyer ||--o{ gd_session : "拥有（游客按游客键）"
    gd_session ||--|{ gd_message : "问答"
    gd_message ||--o{ gd_message_source : "引用来源及版本"
    gd_message ||--o{ gd_feedback : "反馈"
    gd_message ||--o{ gd_llm_call : "模型调用与费用"
    acc_buyer ||--o{ cs_conversation : "每店铺一个会话"
    shop ||--o{ cs_conversation : "接待"
    cs_conversation ||--o{ cs_message : "消息与留言"
    gd_session }o--o| cs_conversation : "转人工"
    msg_notice }o--|| acc_buyer : "接收（或商家）"
    sys_file }o--o{ prd_media : "被引用"
    sys_param ||--o{ sys_operation_log : "修改留痕"
    gd_session {
        bigint id PK
        bigint buyer_id FK
        varchar guest_key
    }
    gd_message {
        bigint id PK
        bigint session_id FK
    }
    cs_conversation {
        bigint id PK
        bigint buyer_id FK
        bigint shop_id FK
    }
    msg_notice {
        bigint id PK
        varchar event_id
        varchar receiver_type
        bigint receiver_id
    }
    sys_outbox_event ||--o{ msg_notice : "投递后由消费者生成"
    sys_outbox_event {
        bigint id PK
        varchar event_id UK
        varchar event_type
        varchar status
    }
```

---

## 3. 表清单
共 **51 张表**。「预估量」按 PRD 第 7 章演示级规模。

| # | 表名 | 中文名 | 所属模块 | 主要关联 REQ | 说明 | 预估量 |
|---|---|---|---|---|---|---|
| 1 | `acc_buyer` | 买家账号 | account | REQ-001、REQ-016 | 手机号唯一；昵称；密码哈希（可空，Sprint 2 起可设置）；协议同意时间 | ≤ 500 |
| 2 | `acc_merchant` | 商家账号（含入驻申请人） | account | REQ-002、REQ-039 | 手机号唯一（与买家账号独立，A-14）；密码哈希；审核通过前即「申请人」 | ≤ 50 |
| 3 | `acc_ops` | 运营账号 | account | REQ-002 | 账号名 + 密码哈希；预置，首期单一角色（A-25） | ≤ 5 |
| 4 | `acc_session` | 登录会话 | account | REQ-001、REQ-002、REQ-044、NFR-006 | 三端共用一张表，`account_type` 区分；令牌摘要、最后活跃时刻（最多每 60 秒落库一次）、过期时刻、是否客户端保持登录；**数据库为准**，Redis 只缓存会话行 ≤ 60 秒 | ≤ 数千 |
| 5 | `acc_sms_code` | 短信验证码记录 | account | REQ-001、REQ-002、REQ-039 | 每次发送一行：手机号、用途、验证码哈希、过期时刻、是否已使用；60 秒间隔与当日次数按行判定（P-10），不放 Redis | 7 天滚动 |
| 6 | `acc_login_guard` | 登录失败锁定 | account | REQ-001、REQ-002 | 按「账号类型 + 登录标识」记录连续失败次数与锁定截止时刻（P-11）；未注册手机号同样适用 | ≤ 数千 |
| 7 | `acc_address` | 收货地址 | account | REQ-003 | 每买家 ≤ 20 条、最多 1 条默认；地区存省 / 市 / 区县编码与名称；软删除 | ≤ 1 万 |
| 8 | `shop_application` | 入驻申请 | shop | REQ-039、REQ-040 | 一个申请账号一条；全部入驻字段、资质与作品图 JSON、退货地址、收款账户（演示数据）、状态、驳回原因 | ≤ 50 |
| 9 | `shop` | 店铺 | shop | REQ-007、REQ-039～REQ-042 | 名称唯一、Logo、简介、匠人故事、客服时间说明、状态（营业中 / 已冻结）、冻结原因、客服在线偏好 | 10–30 |
| 10 | `shop_return_address` | 店铺退货地址 | shop | REQ-035、REQ-041 | 每店 1–5 个、1 个默认；软删除 | ≤ 150 |
| 11 | `prd_product` | 商品 | product | REQ-004～REQ-010、REQ-042 | 类型、类目、名称、状态、类目属性列（石种、尺寸、重量、形制、出水方式等）、描述（结构化块 JSON）、上架时间、实物承诺、违规下架原因、是否产生过订单 | ≤ 1000 |
| 12 | `prd_media` | 商品图片与视频 | product | REQ-005、REQ-008、REQ-009 | 商品 ID、媒体类型、文件 ID、排序；首张图为主图 | ≤ 1.5 万 |
| 13 | `prd_spec` | 规格维度 | product | REQ-009 | 每商品 0–2 个维度，维度名 1–10 字 | ≤ 2000 |
| 14 | `prd_spec_value` | 规格值 | product | REQ-009 | 每维度 1–10 个值，值 1–20 字，可选规格图 | ≤ 2 万 |
| 15 | `prd_sku` | SKU | product | REQ-009、REQ-010、REQ-025、REQ-026 | 规格值组合、价格、可售库存、规格图（`image_file_id`，标准品选填）；孤品固定 1 条（库存 1） | ≤ 5 万 |
| 16 | `cul_archive` | 文化档案（头） | culture | REQ-011、REQ-012、REQ-014 | 每商品一条；指向生效版本与修订版本 | ≤ 1000 |
| 17 | `cul_archive_version` | 文化档案版本 | culture | REQ-011、REQ-012、REQ-014、REQ-018 | 版本号、全部档案字段、配图 JSON、承诺、状态、提交 / 审核时间、驳回原因与不符要点、下线原因 | ≤ 5000 |
| 18 | `cul_archive_pattern` | 档案石品花纹 | culture | REQ-011 | 版本 ID、名称、可选关联的「石品花纹」条目 ID | ≤ 1 万 |
| 19 | `cul_archive_reference` | 档案参考依据 | culture | REQ-011、REQ-012 | 版本 ID、序号、内容（≤ 200 字）、图片 JSON；1–10 条 | ≤ 1 万 |
| 20 | `cul_knowledge_entry` | 通用知识条目（头） | culture | REQ-013、REQ-014、REQ-015 | 分类、当前标题、状态（草稿 / 已发布 / 已下线）、指向当前发布修订与草稿修订；软删除（仅草稿） | 100–300 |
| 21 | `cul_knowledge_revision` | 知识条目修订 | culture | REQ-013、REQ-014、REQ-018 | 版本号、标题、分类、别名 JSON、正文、配图 JSON、修订状态、发布时间 | ≤ 1500 |
| 22 | `cul_knowledge_source` | 知识条目出处 | culture | REQ-013、REQ-018 | 修订 ID、序号、出处类型、题名、作者、出版方、年份、网址、访问日期 | ≤ 5000 |
| 23 | `kb_chunk` | 知识片段与向量 | knowledge | REQ-014、REQ-018、REQ-019 | 来源类型（档案版本 / 条目修订）、来源对象与版本 ID、片段序号、片段文本、向量、向量模型与维度、向量状态 | ≤ 1 万 |
| 24 | `gd_session` | 导购会话 | guide | REQ-016、REQ-020、REQ-022 | 归属（买家 ID 或游客键）、当前上下文（类型、标识、名称快照）、模式（AI / 人工）、关联客服会话、游客会话归入时间（API-144，Sprint 1B）、最后活跃时间 | ≤ 2 万 |
| 25 | `gd_message` | 导购消息 | guide | REQ-016～REQ-023、NFR-009 | 角色、内容、意图、上下文快照、卡片 JSON、动作按钮 JSON、状态、错误码、涉及店铺 ID 集合、模型 / 版本 / 参数 / 提示词版本、tokens、费用、耗时、`client_msg_id` | ≤ 10 万 |
| 26 | `gd_message_source` | 回答引用来源 | guide | REQ-014、REQ-018、NFR-009 | 回答 ID、序号、来源类型、来源对象 ID、版本 ID、标题快照 | ≤ 20 万 |
| 27 | `gd_feedback` | 导购回答反馈 | guide | REQ-023 | 回答 ID（**每条回答一份**，由会话归属人提交、可修改）、有用 / 没用、原因、说明、抽检处理结果、处理说明与处理人 | ≤ 1 万 |
| 28 | `gd_llm_call` | 大模型调用记录 | guide | NFR-020、REQ-021 | 用途（意图 / 生成 / 向量）、模型、输入输出 tokens、费用、耗时、结果；按月汇总费用判断 P-18 | ≤ 30 万 |
| 29 | `cs_conversation` | 客服会话 | cs | REQ-024、REQ-022 | 买家 + 店铺唯一；当前咨询的商品（`current_product_id`）、最后消息时间、双方未读数、首条未回复时刻、「商家可能正忙」是否已提示 | ≤ 5000 |
| 30 | `cs_message` | 客服消息 | cs | REQ-024、REQ-022 | 发送方、消息类型、文字、图片 JSON、卡片引用、AI 记录（JSON 快照）、是否留言、已读时刻、`client_msg_id` | ≤ 10 万 |
| 31 | `cart_item` | 购物车项 | cart | REQ-025 | 买家 ID、SKU ID（买家内唯一）、数量、加入时价格 | ≤ 2.5 万 |
| 32 | `trd_checkout` | 确认订单会话 | trade | REQ-010 规则 6、REQ-026、REQ-027 | 令牌（唯一）、买家、来源（立即购买 / 购物车）、商品与价格快照 JSON、有效期（= P-01）、状态（未提交 / 已提交） | ≤ 2 万 |
| 33 | `trd_order` | 订单 | trade | REQ-026～REQ-033、REQ-036 | 订单号、买家、店铺、确认订单会话、状态、金额、地址快照、买家留言、支付截止、支付时间与支付单、佣金比例快照、发货 / 完成 / 取消 / 关闭时间、完成方式、取消原因、自动确认时刻与暂停时刻、售后截止时刻、提醒标记 | ≤ 5000 |
| 34 | `trd_order_item` | 订单商品快照 | trade | REQ-008 规则 5、REQ-026、REQ-030、REQ-034 | 商品 / SKU、商品类型、名称、主图、规格文字、类目属性快照、单价、数量、金额、七天无理由属性、孤品确认文案与时间、已退款金额与件数 | ≤ 1 万 |
| 35 | `pay_payment` | 支付单 | payment | REQ-027、REQ-028、REQ-046 | 支付单号、买家、渠道、应付金额、状态（待支付 / 已支付 / 支付失败 / 已失效）、渠道交易号、支付时间、失效时间 | ≈ 订单数 × 1.5 |
| 36 | `pay_payment_order` | 支付单关联订单 | payment | REQ-027、REQ-028 | 支付单 ID、订单 ID、该订单金额 | ≈ 支付单数 |
| 37 | `pay_notify` | 支付通知与到账流水 | payment | REQ-028 规则 4、6～8 | 渠道、渠道交易号（与渠道联合唯一）、支付单号、到账金额、到账时间、处理结果（入账 / 重复 / 转退回）、报文摘要 | ≈ 订单数 |
| 38 | `pay_return_back` | 异常款项退回单 | payment | REQ-028 规则 6、11、REQ-046 | 退回单号 TH、支付单、通知、退回原因、金额、状态、退回时间、渠道退款单号 | 少量 |
| 39 | `pay_refund` | 原路退款请求 | payment | REQ-035 规则 6、7、REQ-028 规则 11、REQ-046 规则 5 | 业务类型（售后退款 / 异常退回）与业务 ID、原支付单与渠道、金额、请求状态、渠道退款单号 TK、失败原因、发起方（系统 / 运营）、请求与完成时间；每次发起一行 | ≤ 2000 |
| 40 | `ful_shipment` | 发货记录 | fulfillment | REQ-031、REQ-032 | 订单 ID（唯一）、快递公司编码、「其他」时的名称、运单号、发货时间、最近修改时间 | ≈ 订单数 |
| 41 | `ful_trace` | 物流轨迹节点 | fulfillment | REQ-032 | 发货 ID、轨迹批次（改单号后递增）、节点编码、描述、发生时刻（模拟时为计划时刻） | ≈ 订单数 × 5 |
| 42 | `as_aftersale` | 售后单 | aftersale | REQ-034、REQ-035 | 售后单号、订单与订单商品、买家、店铺、类型、原因、是否发货前退款、退款件数与金额、说明、凭证 JSON、状态、各阶段截止时刻、退货地址快照、退货物流、拒绝类型 / 理由 / 凭证、原售后单 ID、撤销 / 关闭 / 退款时间、提醒标记 | ≤ 1000 |
| 43 | `stl_record` | 结算记录 | settlement | REQ-036、REQ-037 | 结算记录号、订单 ID（唯一）、店铺、实付、完成时已退款、结算基数、佣金比例、佣金、商家应得、状态、预计可结算时刻、批次 ID、转可结算 / 结算 / 取消时间 | ≈ 已完成订单数 |
| 44 | `stl_adjustment` | 结算调整明细 | settlement | REQ-037 规则 3 | 结算记录、关联售后单、退款金额、调整前后的基数 / 佣金 / 应得、调整时间 | 少量 |
| 45 | `stl_batch` | 结算批次 | settlement | REQ-037 规则 4 | 批次号 PC、店铺、笔数、商家应得合计、操作人、执行时间（演示期未实际打款） | 少量 |
| 46 | `msg_notice` | 站内消息 | message | REQ-043、REQ-045 | 来源事件 ID（与接收方联合唯一，消费幂等）、接收方类型与 ID、事件类型、标题、正文、跳转目标类型与标识（`target_ref` 字符串）、事件发生时间（`occurred_at`）、已读时刻；由 RabbitMQ 通知消费者写入 | ≤ 5 万 |
| 47 | `sys_param` | 业务参数 | system | REQ-038、第 4.3 节 | 参数编码（P-01…）、值、单位、可调范围、是否运营可改 | 18 |
| 48 | `sys_operation_log` | 操作日志 | system | NFR-014、REQ-012/037/038/040/042 | 操作人类型 / ID / 名称快照、动作、对象类型与 ID、原因、修改前后值 JSON、时间；只追加 | ≤ 10 万 |
| 49 | `sys_file` | 文件 | system | REQ-008/009/011/013/024/034/039/041 | 存储键、公开 / 私有、用途、MIME、大小、宽高、时长、SHA-256、缩略图键、上传者 | ≤ 3 万 |
| 50 | `sys_region` | 行政区划 | system | REQ-003、REQ-039 | 编码、名称、上级编码、级别（省 / 市 / 区县）；中国大陆，种子数据 | ≈ 3500 |
| 51 | `sys_outbox_event` | 事务外发表 | system（common/event 使用） | REQ-043、REQ-045、REQ-035、REQ-028、REQ-014；NFR-013 | 事件 ID（UUID，唯一）、事件类型（5.19）、聚合类型与 ID、载荷 JSON、状态（待投递 / 已投递）、尝试次数、下次尝试时刻、最后错误、投递时间；与业务数据同一事务写入，投递器按「状态 + 下次尝试时刻」扫描 | ≤ 数万（7 天滚动） |

按模块统计：account 7、shop 3、product 5、culture 7、knowledge 1、guide 5、cs 2、cart 1、trade 3、payment 5、fulfillment 2、aftersale 1、settlement 3、message 1、system 5（含 `sys_outbox_event`）；supervise 没有自有表（使用商品、店铺上的违规 / 冻结字段与操作日志）。

---

## 4. 表结构
> 按第 3 节顺序逐表列出。完整 DDL 见 `schema.sql`（与本节逐字段一致）。

### 4.0 通用约定（适用于本节全部表）
1. **公共字段不再逐表重复**：除注明「只追加」的表外，每张表都有 `id`、`created_at`、`updated_at`，类型与默认值见 1.3。只追加的表（`gd_message_source`、`gd_llm_call`、`pay_notify`、`ful_trace`、`stl_adjustment`、`sys_operation_log`）不设 `updated_at`。主键一律 `PRIMARY KEY (id)`，下文不再列出。
2. **表选项**：`ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci`，每张表与每个字段都带中文 `COMMENT`。
3. **字段表写法**：「可空」为「是 / 否」；「默认」为「—」时表示没有默认值、由应用在插入时赋值；「键」列：UK 唯一索引成员、IDX 普通索引成员、GEN 生成列。
4. **枚举列**：`VARCHAR(32)` + `CHECK (col IN (...))`，约束名 `ck_{表}_{字段}`，取值见第 5 节（可空的枚举列允许 NULL）。**布尔列** `TINYINT(1) NOT NULL DEFAULT 0`，不另加 CHECK；只有「未填写」与「否」必须区分的选填属性（`prd_product.is_box_included`、`is_drain_pipe_included`，`cul_archive_version.is_evidence_involved`）允许 NULL。
5. **生成列**（`GENERATED ALWAYS AS (...) STORED`）只用于把「条件唯一」落到唯一索引上，应用不写入（MyBatis-Plus 实体对应字段设 `insertStrategy = NEVER, updateStrategy = NEVER`，或不映射）。共 6 个：`acc_address.default_buyer_id`、`shop_return_address.default_shop_id`、`shop_application.pending_shop_name`、`prd_sku.spec_key`、`cul_knowledge_entry.alive_title`、`as_aftersale.active_order_item_id`。
6. **时间命名**：由业务参数算出、由扫描器判定的业务截止时刻用 `_deadline`；沿用 architecture.md 3.5 已引用的 `auto_confirm_at`、`settleable_at`（语义同截止时刻）；技术性有效期用 `expires_at`（会话、验证码），登录锁定用 `locked_until`。截止判定一律「`now >= 截止时刻` 即到期」（NFR-018）。
7. **逻辑外键必有索引**：每个逻辑外键列都是某个索引（含唯一索引）的最左列，或紧随等值条件列之后。例外只有两类，逐表注明：(a) 只用于展示、从不作为查询条件的操作人列（`audit_ops_id`、`initiator_ops_id`、`operator_ops_id`、`uploader_id`）；(b) 只在父对象范围内随父对象一起读取的列（如 `prd_sku.spec_value1_id`、`cul_archive_version.base_version_id`）。
8. **扫描器查询写法**（architecture.md 3.5、coding-standards.md 5-10，TL-A02）：先**无锁**取 ID（`WHERE status = ? AND {截止列} <= ? ORDER BY {截止列} LIMIT 100`），再逐条在独立短事务中 `FOR UPDATE SKIP LOCKED` 复核加锁；每个任务都有「状态 + 截止列」复合索引，对照见 4.52。
9. **金额 CHECK**：金额列一律 `>= 0`；单价、应付、退款等业务上必须为正的列 `> 0` 或按 PRD 范围；派生关系可在单行内表达的（如 `paid_amount = goods_amount + freight_amount`）用 CHECK 固定。
10. **字符串比较**：`utf8mb4_0900_ai_ci` 不区分大小写与全半角，唯一约束（店铺名、条目标题、规格名与规格值）按此判重，口径与 PRD「重复」一致或更严。
11. **长度**：`VARCHAR(n)` 的 n 取 PRD 字数上限（按码点计，NFR-017）；PRD 的下限（如昵称 ≥ 2 字）在应用层校验，不写 CHECK。手机号格式、运单号格式等正则规则同样在应用层校验。
12. **接口字段与列名同名**（TL-B04）：接口字段一律与本文列名同名（如 `cs_hours`、`buyer_remark`、`invalid_at`、`failure_reason`、`settle_base_amount`、`completion_refunded_amount`、`made_settleable_at`、`reject_reason`、`is_photo_pledged`、`is_ever_ordered`）；只在接口中出现的派生值不落库（如售后「第几次申请」`apply_seq` = 同一 `order_item_id` 下按 `created_at` 的序号，查询时计数得出）。

---

### 4.1 `acc_buyer`（买家账号 · account）
说明：买家账号。手机号 + 验证码首次登录即注册（REQ-001）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| phone | CHAR(11) | 否 | — | UK | 手机号；买家账号内唯一（与商家账号独立，A-14） |
| nickname | VARCHAR(16) | 否 | — | | 昵称 2–16 字；注册时默认「砚友」+ 手机号后 4 位（REQ-001 规则 6） |
| password_hash | VARCHAR(72) | 是 | NULL | | BCrypt 哈希；NULL = 未设置密码，只能验证码登录（Sprint 2 起可设置） |
| agreement_accepted_at | DATETIME | 否 | — | | 注册时勾选同意《用户协议》《隐私政策》的时刻（REQ-001 规则 5） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_acc_buyer_phone | phone | 唯一 | 登录 / 注册按手机号查找；承载「手机号唯一」 |

约束与备注：
- `created_at` 即注册时间。
- 提交订单事务先 `SELECT … FROM acc_buyer WHERE id = ? FOR UPDATE` 锁本行，再统计待支付订单数（P-09，architecture.md 3.8），本行即买家维度的串行化锁。
- PRD 第 7 章列出的「状态」没有任何需求使用（首期无禁用买家功能），不设列。

### 4.2 `acc_merchant`（商家账号 · account）
说明：商家账号，含入驻申请人（审核通过前即「申请人」）。Sprint 1–2 为预置账号，Sprint 3 起由「申请账号注册」创建（REQ-039 规则 2）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| phone | CHAR(11) | 否 | — | UK | 手机号；商家账号内唯一 |
| password_hash | VARCHAR(72) | 是 | NULL | | BCrypt 哈希。申请账号注册时设置；预置账号为 NULL，首次启动时由环境变量 `INKSTONE_BOOTSTRAP_MERCHANT_PASSWORD` 写入；NULL 时不能密码登录 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_acc_merchant_phone | phone | 唯一 | 商家登录、申请账号注册判重（「该手机号已注册，请直接登录」） |

约束与备注：
- 账号与店铺、申请的关系分别由 `shop.merchant_id`、`shop_application.merchant_id`（均唯一）表达，本表不存反向指针。
- 「申请人 / 商家」身份由是否存在 `shop` 行判定，不设状态列。

### 4.3 `acc_ops`（运营账号 · account）
说明：运营账号，预置，首期单一角色（A-25）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| username | VARCHAR(32) | 否 | — | UK | 账号名，如 `admin`、`ops02` |
| password_hash | VARCHAR(72) | 是 | NULL | | BCrypt 哈希；种子为 NULL，首次启动时由 `INKSTONE_BOOTSTRAP_OPS_PASSWORD` 写入；NULL 时不能登录；找回由技术人员重置 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_acc_ops_username | username | 唯一 | 运营登录 |

约束与备注：
- 操作记录中的展示名「运营管理员（{username}）」在写日志时渲染并快照到 `sys_operation_log.operator_name`。
- 账号名比对（V1.11 设计澄清 T-012）：列沿用库默认排序规则 `utf8mb4_0900_ai_ci`，按 `username` 查询会不区分大小写与重音地命中（`ADMIN`、`ádmin` 都查到 `admin`）；登录时应用层必须再与查到的 `username` 逐字符精确比对，不一致按账号不存在处理（api/account.md API-022）。唯一约束不区分大小写，同时防止建出只差大小写的易混账号。

### 4.4 `acc_session`（登录会话 · account）
说明：三端共用的服务端会话，**数据库为准**；Redis 只缓存会话行 ≤ 60 秒（architecture.md 6.1、ADR-006）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| account_type | VARCHAR(32) | 否 | — | IDX | 账号类型，5.1 中的 `BUYER` / `MERCHANT` / `OPS`（不含 `SYSTEM`） |
| account_id | BIGINT | 否 | — | IDX | 对应账号表的 ID |
| token_hash | CHAR(64) | 否 | — | UK | 会话令牌的 SHA-256 摘要（十六进制）；令牌原文只在 Cookie 中 |
| login_method | VARCHAR(32) | 否 | — | | 登录方式，5.1 |
| is_remember | TINYINT(1) | 否 | 0 | | 买家网页勾选「7 天内免登录」 |
| is_desktop | TINYINT(1) | 否 | 0 | | Windows 客户端「保持登录」（请求带客户端标识头时才允许，30 天，REQ-044 规则 4） |
| idle_timeout_minutes | SMALLINT | 是 | NULL | | 无操作超时（分钟）：后台为 120；买家为 NULL（不按空闲失效） |
| last_active_at | DATETIME | 否 | — | | 最后活跃时刻；后台只按用户主动请求刷新（`X-Background-Request` 不刷新），最多每 60 秒落库一次 |
| expires_at | DATETIME | 否 | — | IDX | 绝对过期时刻：买家 24 小时 / 7 天 / 30 天；后台 24 小时（Q-08） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_acc_session_token_hash | token_hash | 唯一 | 每个请求按 Cookie 令牌摘要查会话（缓存未命中时） |
| idx_acc_session_account_type_account_id | account_type, account_id | 普通 | 按账号查会话（逻辑外键） |
| idx_acc_session_expires_at | expires_at | 普通 | 每日清理：`expires_at < 当前 − 7 天` |

约束与备注：
- CHECK：`ck_acc_session_account_type`、`ck_acc_session_login_method`、`ck_acc_session_desktop`（`is_desktop = 0 OR account_type = 'BUYER'`）。
- 有效判定：`now < expires_at AND (idle_timeout_minutes IS NULL OR now < last_active_at + idle_timeout_minutes)`；因活跃时刻最多 60 秒落库一次，空闲判定的误差 ≤ 60 秒，与 REQ-002 规则 5「2 小时无操作」的验收粒度相容。
- 退出登录：物理删除本行并删除缓存（同一请求内），不设「已注销」状态。

### 4.5 `acc_sms_code`（短信验证码记录 · account）
说明：每次**发送成功**一行；60 秒间隔与当日次数（P-10）按行判定，不放 Redis。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| phone | CHAR(11) | 否 | — | IDX | 手机号 |
| purpose | VARCHAR(32) | 否 | — | | 用途，5.1 |
| code_hash | CHAR(64) | 否 | — | | 验证码的 HMAC-SHA256（十六进制），手机号与用途一并计入；密钥为可选配置 `inkstone.sms.code-hash-secret`，未配置时每次启动随机生成（architecture.md 6.5）；不存原文 |
| expires_at | DATETIME | 否 | — | | 失效时刻 = 发送时刻 + 5 分钟（P-10） |
| used_at | DATETIME | 是 | NULL | | 校验通过并使用的时刻；用过即失效 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| idx_acc_sms_code_phone_created_at | phone, created_at | 普通 | (1) 60 秒间隔：该手机号最近一条；(2) 当日次数：`phone = ? AND created_at >= 当日 00:00`（按手机号合计，不分用途）；(3) 校验：该手机号 + 用途最近一次发送的一条（`ORDER BY created_at DESC, id DESC LIMIT 1`，**不以已使用、过期作查询条件**） |
| idx_acc_sms_code_created_at | created_at | 普通 | 每日清理 7 天前的记录 |

约束与备注：
- CHECK：`ck_acc_sms_code_purpose`。
- 发送失败不插入行，因此「不计当日次数」（REQ-001 异常表）。同一手机号的并发获取最坏可能多发一条，不影响正确性。
- 校验只认 (3) 取出的一条：不存在、`used_at` 非空或不匹配为「错误」，匹配但已到 `expires_at` 为「过期」；更早的记录不再参与校验。标记已用以 `used_at IS NULL` 为条件更新，影响 0 行按「错误」处理（V1.8）。
- 验证码校验失败计入 `acc_login_guard`（登录用途），本表不计失败次数。

### 4.6 `acc_login_guard`（登录失败锁定 · account）
说明：按「账号类型 + 登录标识」记录连续失败次数与锁定截止（P-11：连续 5 次，锁 15 分钟）；未注册的手机号同样记录。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| account_type | VARCHAR(32) | 否 | — | UK | `BUYER` / `MERCHANT` / `OPS` |
| login_key | VARCHAR(32) | 否 | — | UK | 登录标识：买家、商家为手机号，运营为账号名 |
| fail_count | INT | 否 | 0 | | 连续失败次数（验证码错误、密码错误都计入）；登录成功清零；锁定到期后的首次失败从 1 重新计 |
| locked_until | DATETIME | 是 | NULL | | 锁定截止；第 5 次失败时 = 当时 + 15 分钟；`now < locked_until` 期间任何方式都不能登录 |
| last_failed_at | DATETIME | 是 | NULL | | 最近一次失败时刻 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_acc_login_guard_account_type_login_key | account_type, login_key | 唯一 | 登录前检查锁定、失败后累加 |

约束与备注：CHECK `ck_acc_login_guard_account_type`、`ck_acc_login_guard_fail_count`（`>= 0`）。登录处理在事务内 `SELECT … FOR UPDATE` 本行（不存在则插入，唯一键兜底并发插入），保证并发失败计数准确（REQ-001-AC4 / AC8）。
- 运营账号名的计数口径（V1.11 设计澄清 T-012）：`login_key` 存去首尾空白后的原样输入，唯一键沿用 `utf8mb4_0900_ai_ci`（不区分大小写与重音），因此 `ADMIN`、`admin`、`ádmin` 落在同一行计数与锁定。这是期望行为——不能靠变换大小写绕过 P-11 锁定；输错大小写同样计入该账号的失败次数。行内保存的是首次失败时的写法，不影响判定。买家、商家的标识为纯数字手机号，不受影响。

### 4.7 `acc_address`（收货地址 · account）
说明：买家地址簿；软删除。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| buyer_id | BIGINT | 否 | — | IDX | 所属买家 |
| receiver_name | VARCHAR(20) | 否 | — | | 收货人 2–20 字 |
| receiver_phone | CHAR(11) | 否 | — | | 收货人手机号 |
| province_code | CHAR(6) | 否 | — | | 省级行政区划代码（`sys_region.code`） |
| province_name | VARCHAR(30) | 否 | — | | 省级名称 |
| city_code | CHAR(6) | 否 | — | | 地级代码 |
| city_name | VARCHAR(30) | 否 | — | | 地级名称 |
| district_code | CHAR(6) | 否 | — | | 县级代码 |
| district_name | VARCHAR(30) | 否 | — | | 县级名称 |
| detail | VARCHAR(100) | 否 | — | | 详细地址 5–100 字 |
| is_default | TINYINT(1) | 否 | 0 | | 是否默认地址 |
| default_buyer_id | BIGINT | 是 | （生成） | GEN、UK | `CASE WHEN is_default = 1 AND deleted_at IS NULL THEN buyer_id END` |
| deleted_at | DATETIME | 是 | NULL | | 软删除时间 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| idx_acc_address_buyer_id | buyer_id | 普通 | 地址簿列表、20 条上限计数（`buyer_id = ? AND deleted_at IS NULL`）；归属校验 |
| uk_acc_address_default_buyer_id | default_buyer_id | 唯一 | 承载「每个买家同一时刻最多 1 条默认地址」（REQ-003 规则 1） |

约束与备注：
- **反范式**：地区名称与代码一起保存。理由：行政区划数据更新（撤县设区等）后，已保存地址的显示不变；订单另存地址快照（REQ-003 规则 3）。
- 20 条上限：新增事务先锁买家行再计数。切换默认地址：同一事务内先把原默认置 0，再把新地址置 1。
- 删除默认地址后不自动指定新默认（REQ-003 规则 2）：软删除后生成列变为 NULL，自然释放唯一键。

### 4.8 `shop_application`（入驻申请 · shop）
说明：一个申请账号一条申请（REQ-039 规则 5）；草稿可不完整，提交时校验全部必填（ux-spec 6.14）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| merchant_id | BIGINT | 否 | — | UK | 申请账号（`acc_merchant.id`） |
| status | VARCHAR(32) | 否 | 'DRAFT' | IDX | 5.2 |
| shop_name | VARCHAR(20) | 是 | NULL | | 店铺名称 2–20 字 |
| pending_shop_name | VARCHAR(20) | 是 | （生成） | GEN、UK | `CASE WHEN status = 'PENDING_REVIEW' THEN shop_name END`：待审核申请占用名称 |
| main_categories | JSON | 是 | NULL | | 主营类目编码数组（5.3 `category`），≥ 1 项 |
| entity_type | VARCHAR(32) | 是 | NULL | | 主体类型，5.2 |
| entity_name | VARCHAR(50) | 是 | NULL | | 主体名称 2–50 字 |
| contact_name | VARCHAR(20) | 是 | NULL | | 联系人 2–20 字 |
| contact_phone | CHAR(11) | 是 | NULL | | 联系手机 |
| qualification_file_ids | JSON | 是 | NULL | | 资质证明图片：JSON 对象 `{"business_license": [file_id…], "operator_id": [file_id…]}`（营业执照，个体工商户与企业必填；经营者身份证明，全部主体必填；`sys_file` 用途 `QUALIFICATION`，私有；api/shop.md 4.1，design-review-v0.4 A1 修订） |
| intro | VARCHAR(2000) | 是 | NULL | | 工作室 / 匠人介绍 50–2000 字 |
| works_file_ids | JSON | 是 | NULL | | 代表作品图 ID 数组 3–9 张（`WORKS_IMAGE`，私有） |
| return_receiver_name | VARCHAR(20) | 是 | NULL | | 退货地址：收货人 |
| return_receiver_phone | CHAR(11) | 是 | NULL | | 退货地址：手机号 |
| return_province_code | CHAR(6) | 是 | NULL | | 退货地址：省级代码 |
| return_province_name | VARCHAR(30) | 是 | NULL | | 省级名称 |
| return_city_code | CHAR(6) | 是 | NULL | | 地级代码 |
| return_city_name | VARCHAR(30) | 是 | NULL | | 地级名称 |
| return_district_code | CHAR(6) | 是 | NULL | | 县级代码 |
| return_district_name | VARCHAR(30) | 是 | NULL | | 县级名称 |
| return_detail | VARCHAR(100) | 是 | NULL | | 详细地址 5–100 字 |
| payee_name | VARCHAR(50) | 是 | NULL | | 收款户名（演示数据，不校验、不打款） |
| payee_bank | VARCHAR(50) | 是 | NULL | | 开户行 |
| payee_account | VARCHAR(34) | 是 | NULL | | 收款账号；接口只返回脱敏值（api.md 1.13） |
| agreement_accepted_at | DATETIME | 是 | NULL | | 勾选入驻协议的时刻 |
| submitted_at | DATETIME | 是 | NULL | IDX | 最近一次提交时刻 |
| reviewed_at | DATETIME | 是 | NULL | | 最近一次审核时刻 |
| reject_reason | VARCHAR(500) | 是 | NULL | | 驳回原因 5–500 字；重新提交后保留，下次审核覆盖 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_shop_application_merchant_id | merchant_id | 唯一 | 申请人登录后取本人申请；承载「一个账号一个申请」 |
| uk_shop_application_pending_shop_name | pending_shop_name | 唯一 | 承载「待审核申请之间店铺名不重复」 |
| idx_shop_application_status_submitted_at | status, submitted_at | 普通 | 运营审核列表：默认 `status = 'PENDING_REVIEW'` 按提交时间升序（REQ-040 规则 1） |

约束与备注：
- CHECK：`ck_shop_application_status`、`ck_shop_application_entity_type`；`ck_shop_application_submitted`：`status = 'DRAFT'` 或全部必填列非空（店铺名、类目、主体、联系人、资质、介绍、作品、退货地址 9 列、收款 3 列、协议时间、提交时间）；`ck_shop_application_reject_reason`：`status <> 'REJECTED' OR reject_reason IS NOT NULL`。
- **店铺名占用规则**（REQ-039「含其他待审核申请」）：名称不得等于任一 `shop.name`，也不得等于其他待审核申请的名称。后者由 `pending_shop_name` 唯一键承载；前者在提交时由应用检查，审核通过插入 `shop` 时再由 `uk_shop_name` 兜底（极端并发下审核通过会失败并返回「店铺名称已被使用」）。草稿、已驳回的申请不占用名称。
- 审核通过（同一事务）：申请 → `APPROVED`；插入 `shop`（`application_id` 指回本行，`story` 取本行 `intro`）；按本行退货地址插入 1 条默认 `shop_return_address`。审核人、结论与原因写 `sys_operation_log`（`APPLICATION_APPROVE` / `APPLICATION_REJECT`）。
- 撤回回到 `DRAFT`；运营此时提交审核结论，条件更新影响 0 行，返回「申请已撤回」类错误码（REQ-040 异常表）。
- 收款账户只保存在本表（店铺首期不能修改收款账户，REQ-041 规则 3；演示期不打款）；预置店铺没有申请行。

### 4.9 `shop`（店铺 · shop）
说明：店铺，只有营业中 / 已冻结两种状态（4.2.6）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| merchant_id | BIGINT | 否 | — | UK | 经营账号（`acc_merchant.id`），每个账号一个店铺（A-05） |
| application_id | BIGINT | 是 | NULL | UK | 生成本店铺的入驻申请；预置店铺为 NULL |
| name | VARCHAR(20) | 否 | — | UK | 店铺名称，全平台唯一；首期不可修改（REQ-041 规则 3） |
| logo_file_id | BIGINT | 是 | NULL | | Logo（`SHOP_LOGO`） |
| intro | VARCHAR(500) | 是 | NULL | | 店铺简介 ≤ 500 字（不属于知识库，A-21） |
| story | VARCHAR(2000) | 是 | NULL | | 匠人 / 工作室故事 ≤ 2000 字；入驻通过时以申请的「工作室 / 匠人介绍」初始化 |
| cs_hours | VARCHAR(50) | 是 | NULL | | 客服在线时间说明（只作展示） |
| status | VARCHAR(32) | 否 | 'OPEN' | | 5.2 |
| frozen_reason | VARCHAR(500) | 是 | NULL | | 冻结原因 5–500 字；解冻后清空（原因留在操作日志） |
| frozen_at | DATETIME | 是 | NULL | | 冻结时刻；解冻后清空 |
| cs_online_pref | VARCHAR(32) | 否 | 'OFFLINE' | | 客服在线偏好，5.2；实际在线还要求有工作台连接（architecture.md 3.7） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_shop_merchant_id | merchant_id | 唯一 | 商家登录后取本店铺 |
| uk_shop_application_id | application_id | 唯一 | 申请 → 店铺（多个 NULL 不冲突） |
| uk_shop_name | name | 唯一 | 店铺名唯一；搜索按店铺名匹配（店铺 ≤ 30，`LIKE` 全表） |

约束与备注：CHECK `ck_shop_status`、`ck_shop_cs_online_pref`、`ck_shop_frozen`（`status <> 'FROZEN' OR (frozen_reason IS NOT NULL AND frozen_at IS NOT NULL)`）。冻结的影响（REQ-042 规则 2）由各查询的 `shop.status = 'OPEN'` 条件实现，不改商品状态，解冻即恢复。

### 4.10 `shop_return_address`（店铺退货地址 · shop）
说明：每店 1–5 个、1 个默认；软删除。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| shop_id | BIGINT | 否 | — | IDX | 所属店铺 |
| receiver_name | VARCHAR(20) | 否 | — | | 收货人 |
| receiver_phone | CHAR(11) | 否 | — | | 手机号 |
| province_code / province_name | CHAR(6) / VARCHAR(30) | 否 | — | | 省级代码 / 名称 |
| city_code / city_name | CHAR(6) / VARCHAR(30) | 否 | — | | 地级代码 / 名称 |
| district_code / district_name | CHAR(6) / VARCHAR(30) | 否 | — | | 县级代码 / 名称 |
| detail | VARCHAR(100) | 否 | — | | 详细地址 |
| is_default | TINYINT(1) | 否 | 0 | | 是否默认 |
| default_shop_id | BIGINT | 是 | （生成） | GEN、UK | `CASE WHEN is_default = 1 AND deleted_at IS NULL THEN shop_id END` |
| deleted_at | DATETIME | 是 | NULL | | 软删除时间 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| idx_shop_return_address_shop_id | shop_id | 普通 | 店铺退货地址列表、上限 5 个与「至少保留 1 个」的计数 |
| uk_shop_return_address_default_shop_id | default_shop_id | 唯一 | 承载「每店最多 1 个默认退货地址」；P-04 到期自动同意时取默认地址 |

约束与备注：增删在锁店铺行后计数（REQ-041 规则 1、异常表）。售后单在同意退货时保存退货地址快照（`as_aftersale.return_*`），之后修改或删除地址不影响已有售后单。地区名称冗余理由同 4.7。

### 4.11 `prd_product`（商品 · product）
说明：孤品与标准品共用；价格与库存在 `prd_sku`（孤品固定 1 条 SKU）。草稿可不完整（REQ-008「保存草稿时不限制」）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| shop_id | BIGINT | 否 | — | IDX | 所属店铺 |
| product_type | VARCHAR(32) | 否 | — | | 5.3；创建后不可修改 |
| category | VARCHAR(32) | 是 | NULL | IDX | 类目，5.3；草稿可空，上架时必填 |
| name | VARCHAR(60) | 是 | NULL | | 商品名称 2–60 字；草稿可空 |
| status | VARCHAR(32) | 否 | 'DRAFT' | IDX | 5.3 |
| stone_type | VARCHAR(32) | 是 | NULL | | 石种（砚台、石茶盘必填；案头摆件不用），5.3 |
| stone_other_name | VARCHAR(10) | 是 | NULL | | 石种为 `OTHER` 时的名称 ≤ 10 字 |
| material_name | VARCHAR(20) | 是 | NULL | | 案头摆件的「石材名称」≤ 20 字 |
| length_mm | INT | 是 | NULL | | 尺寸·长（毫米，1–2000；上架必填） |
| width_mm | INT | 是 | NULL | | 尺寸·宽 |
| height_mm | INT | 是 | NULL | | 尺寸·高 |
| weight_g | INT | 是 | NULL | | 重量（克，选填；NULL = 商家未提供，REQ-017-AC5） |
| shape | VARCHAR(20) | 是 | NULL | | 形制（砚台选填）≤ 20 字 |
| is_box_included | TINYINT(1) | 是 | NULL | | 是否配砚盒（砚台选填；NULL = 未填写） |
| drainage_type | VARCHAR(32) | 是 | NULL | | 出水方式（石茶盘选填），5.3 |
| is_drain_pipe_included | TINYINT(1) | 是 | NULL | | 是否配排水管（石茶盘选填；NULL = 未填写） |
| description | JSON | 是 | NULL | | 商品描述：结构化块数组 `[{"type":"TEXT","text":"…"},{"type":"IMAGE","file_id":1}]`；文字合计 ≤ 5000 字、图片 ≤ 20 张（`DESCRIPTION_IMAGE`）；**导购不读取** |
| is_photo_pledged | TINYINT(1) | 否 | 0 | | 「图片均为该件商品实物拍摄」承诺（孤品上架时必须为 1，REQ-008 规则 2） |
| listed_at | DATETIME | 是 | NULL | IDX | 最近一次上架时刻；列表「上架时间」排序 |
| violation_reason | VARCHAR(500) | 是 | NULL | | 违规下架原因 5–500 字；解除违规后清空（留在操作日志） |
| violation_at | DATETIME | 是 | NULL | | 违规下架时刻；解除后清空 |
| is_ever_ordered | TINYINT(1) | 否 | 0 | | 是否产生过订单：提交订单事务内置 1，不回退；「已下架」商品只有为 0 时可删除（REQ-008 规则 4）。接口字段同名 `is_ever_ordered`（TL-B04：接口字段一律与列名同名） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| idx_prd_product_shop_id_status | shop_id, status | 普通 | 商家商品列表（按状态筛选）；店铺主页商品；违规 / 冻结监管列表按店铺 |
| idx_prd_product_category_status_listed_at | category, status, listed_at | 普通 | 类目页：`category = ? AND status IN ('ON_SALE','LOCKED')` 按上架时间倒序（REQ-004 规则 2、4） |
| idx_prd_product_status_listed_at | status, listed_at | 普通 | 首页「孤品精选」「新品上架」；搜索与推荐的候选集；知识库可见快照加载（`status IN ('ON_SALE','LOCKED','SOLD')`） |

约束与备注：
- CHECK：`ck_prd_product_product_type`、`ck_prd_product_category`、`ck_prd_product_status`、`ck_prd_product_stone_type`、`ck_prd_product_drainage_type`；`ck_prd_product_unique_status`（`LOCKED`、`SOLD` 只用于孤品）；`ck_prd_product_complete`（`status IN ('DRAFT','DELETED')` 或名称、类目、长宽高均非空）；`ck_prd_product_size`（长宽高为 NULL 或 1–2000）；`ck_prd_product_weight`（NULL 或 > 0）；`ck_prd_product_pledge`（孤品非草稿 / 已删除时 `is_photo_pledged = 1`）；`ck_prd_product_violation`（`VIOLATION_OFF` 时原因与时刻非空）。
- **不冗余最低价**：列表价格、价格排序与价格区间筛选用 `(SELECT MIN(price) FROM prd_sku WHERE product_id = p.id)` 子查询（别名 `min_price`，coding-standards.md 5-2 的排序白名单）；商品 ≤ 1000、SKU ≤ 5 万，读库即可（architecture.md 6.2）。「已售罄」同理由 SKU 库存推出（5.18）。
- **七天无理由**由 `product_type` 推出（REQ-008 规则 7），不另设列；订单商品快照中保存。
- 孤品锁定 / 售出 / 释放都是本表条件更新（`WHERE id = ? AND status = ?`，coding-standards.md 5-3）。
- 搜索（REQ-006）：名称、石种、生效档案「雕刻题材」、店铺名 `LIKE '%kw%'` + 加权排序，不建全文索引（architecture.md 6.2）。

### 4.12 `prd_media`（商品图片与视频 · product）
说明：每商品实物图 1–15 张（孤品 3–15）、视频 0–1 个；保存商品时整组删除后重插（同一事务）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| product_id | BIGINT | 否 | — | UK | 所属商品 |
| media_type | VARCHAR(32) | 否 | — | UK | 5.3 |
| file_id | BIGINT | 否 | — | | `sys_file.id`（`PRODUCT_IMAGE` / `PRODUCT_VIDEO`） |
| sort_no | SMALLINT | 否 | — | UK | 同一商品同一媒体类型内从 1 起；`IMAGE` 中最小者为主图 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_prd_media_product_id_media_type_sort_no | product_id, media_type, sort_no | 唯一 | 详情轮播按序读取；列表取主图（`media_type = 'IMAGE' ORDER BY sort_no LIMIT 1`）；顺序不重复 |

约束与备注：CHECK `ck_prd_media_media_type`、`ck_prd_media_sort_no`（≥ 1）。删除媒体行不删除文件：订单快照仍引用主图文件（见 4.49）。

### 4.13 `prd_spec`（规格维度 · product）
| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| product_id | BIGINT | 否 | — | UK | 所属商品（标准品） |
| name | VARCHAR(10) | 否 | — | UK | 维度名 1–10 字，如「尺寸」「石种」 |
| sort_no | TINYINT | 否 | — | UK | 维度顺序 1 或 2 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_prd_spec_product_id_sort_no | product_id, sort_no | 唯一 | 按商品读维度；每商品最多 2 维 |
| uk_prd_spec_product_id_name | product_id, name | 唯一 | 承载「维度名不重复」（REQ-009 异常表） |

约束与备注：CHECK `ck_prd_spec_sort_no`（`IN (1, 2)`）。孤品没有规格行。

### 4.14 `prd_spec_value`（规格值 · product）
| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| spec_id | BIGINT | 否 | — | UK | 所属维度 |
| value_name | VARCHAR(20) | 否 | — | UK | 规格值 1–20 字，如「6 寸（200×133×25 毫米）」 |
| sort_no | TINYINT | 否 | — | UK | 顺序 1–10 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_prd_spec_value_spec_id_sort_no | spec_id, sort_no | 唯一 | 按维度读规格值 |
| uk_prd_spec_value_spec_id_value_name | spec_id, value_name | 唯一 | 承载「规格值不重复」 |

约束与备注：CHECK `ck_prd_spec_value_sort_no`（1–10）。规格图按 PRD REQ-009 规则 2 与 PG-112 放在 SKU 上（`prd_sku.image_file_id`），本表不存图片。有待支付 / 待发货 / 已发货订单引用的规格值不能删除（经 `trd_order_item.sku_id` 检查，REQ-009 规则 6）。

### 4.15 `prd_sku`（SKU · product）
| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| product_id | BIGINT | 否 | — | UK | 所属商品 |
| spec_value1_id | BIGINT | 是 | NULL | | 第 1 维规格值；无规格（孤品、0 维标准品）为 NULL |
| spec_value2_id | BIGINT | 是 | NULL | | 第 2 维规格值 |
| spec_key | VARCHAR(40) | 否 | （生成） | GEN、UK | `CONCAT(IFNULL(spec_value1_id,0), '-', IFNULL(spec_value2_id,0))` |
| price | DECIMAL(12,2) | 否 | — | | 售价 0.01–999,999.99；孤品即商品价格 |
| stock | INT | 否 | 0 | | 可售库存：标准品按件条件扣减 / 回补；**孤品固定 1，不参与扣减**（锁定用商品状态表达） |
| image_file_id | BIGINT | 是 | NULL | | 规格图（标准品选填，`PRODUCT_IMAGE`） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_prd_sku_product_id_spec_key | product_id, spec_key | 唯一 | 按商品读全部 SKU（详情、最低价、售罄判定）；承载「规格组合不重复」 |

约束与备注：
- CHECK：`ck_prd_sku_price`（0.01–999999.99）、`ck_prd_sku_stock`（`stock >= 0`，NFR-004 兜底）。库存上限 99,999 只在商家输入时校验：发货前退款回补可能使库存超过该值，不写进 CHECK。
- 扣减：`UPDATE prd_sku SET stock = stock - ? WHERE id = ? AND stock >= ?`；回补：`stock = stock + ?`。
- `spec_value1_id` / `spec_value2_id` 只随商品读取，不单独建索引（4.0 第 7 条例外 b）。
- SKU 可以物理删除（被待支付 / 待发货 / 已发货订单引用时禁止，REQ-009 规则 6）；`trd_order_item.sku_id` 是历史引用，订单展示一律用快照。
- **孤品的 SKU**（V1.12，设计澄清（T-014 开发））：价格存于孤品唯一的 SKU，`price` 非空，因此**草稿未填价格时没有 SKU**，首次填价格时插入（`stock = 1`），草稿清空价格时删除（草稿从未上架，不会被订单引用）；非草稿孤品（上架必须有价格）**始终恰有 1 条**，已下架 / 违规下架保存时不允许清空价格（api/product.md V1.2 1 节），下游（catalog、trade 锁定）可按此假设读取。

### 4.16 `cul_archive`（文化档案头 · culture）
说明：每商品一条（标准品各 SKU 共用）；用两个指针表达「最多 1 个生效版本 + 1 个修订版本」（1.5 第 4 条）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| product_id | BIGINT | 否 | — | UK | 所属商品 |
| effective_version_id | BIGINT | 是 | NULL | IDX | 当前「已通过」版本；没有生效档案为 NULL |
| working_version_id | BIGINT | 是 | NULL | IDX | 处于草稿 / 待审核 / 已驳回的版本（最多 1 个）；没有为 NULL |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_cul_archive_product_id | product_id | 唯一 | 详情页「文化故事」、商家档案页按商品取档案；承载「每商品一份档案」 |
| idx_cul_archive_effective_version_id | effective_version_id | 普通 | 版本 → 档案反查（审核通过时替换生效版本、来源解析） |
| idx_cul_archive_working_version_id | working_version_id | 普通 | 同上（修订版本） |

约束与备注：
- **反范式（头表指针）**：指针可由版本状态推出，保留理由是把「同一商品最多 1 个生效 + 1 个修订」变成单行字段，并让详情页、搜索、知识库可见快照一次关联取到生效版本。指针与版本状态在同一事务内一起修改，并先锁本行（`SELECT … FOR UPDATE`）。
- 已有修订版本时再发起修改返回该版本（REQ-011 异常表）：`working_version_id IS NOT NULL` 即判定。
- 新版本号 = 该档案 `MAX(version_no) + 1`，在锁本行后分配。

### 4.17 `cul_archive_version`（文化档案版本 · culture）
说明：档案的全部字段按版本保存；草稿可不完整，提交审核时校验（REQ-011）。待审核起内容不可再改。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| archive_id | BIGINT | 否 | — | UK | 所属档案 |
| version_no | INT | 否 | — | UK | 版本号，从 1 起（展示「V1」） |
| base_version_id | BIGINT | 是 | NULL | | 发起修改时所基于的生效版本；首个版本为 NULL。用于审核列表「是否为修订版本」与差异对比（REQ-012 规则 1、2） |
| status | VARCHAR(32) | 否 | 'DRAFT' | IDX | 5.4 |
| stone_origin | VARCHAR(100) | 是 | NULL | | 石种与产地（提交时必填） |
| pit | VARCHAR(50) | 是 | NULL | | 坑口 |
| pattern_note | VARCHAR(300) | 是 | NULL | | 石品花纹补充说明（花纹名称见 4.18） |
| shape | VARCHAR(50) | 是 | NULL | | 形制 |
| carving_theme | VARCHAR(50) | 是 | NULL | | 雕刻题材（砚台、摆件提交时必填）；搜索匹配本列（只匹配生效版本，REQ-006 规则 1） |
| meaning | VARCHAR(1000) | 是 | NULL | | 寓意说明 20–1000 字（填写题材时必填） |
| author_name | VARCHAR(20) | 是 | NULL | | 作者 / 匠人姓名 |
| author_intro | VARCHAR(500) | 是 | NULL | | 作者简介 |
| creation_story | VARCHAR(2000) | 是 | NULL | | 创作故事 |
| craft_note | VARCHAR(1000) | 是 | NULL | | 工艺说明 |
| care_note | VARCHAR(1000) | 是 | NULL | | 使用与保养 |
| is_evidence_involved | TINYINT(1) | 是 | NULL | | 含需佐证内容（是 / 否，提交时必填；NULL = 草稿未选） |
| image_file_ids | JSON | 是 | NULL | | 档案配图 ID 数组 ≤ 9（`ARCHIVE_IMAGE`） |
| is_pledged | TINYINT(1) | 否 | 0 | | 真实性承诺（提交时必须为 1） |
| submitted_at | DATETIME | 是 | NULL | IDX | 最近一次提交时刻 |
| reviewed_at | DATETIME | 是 | NULL | | 审核时刻 |
| reject_reason | VARCHAR(500) | 是 | NULL | | 驳回原因 5–500 字 |
| failed_checkpoints | JSON | 是 | NULL | | 驳回时勾选的不符要点编码数组（5.4） |
| offline_reason | VARCHAR(500) | 是 | NULL | | 运营下线原因 |
| offline_at | DATETIME | 是 | NULL | | 下线时刻 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_cul_archive_version_archive_id_version_no | archive_id, version_no | 唯一 | 商家查看本商品全部版本（REQ-011 规则 6）；版本号不重复 |
| idx_cul_archive_version_status_submitted_at | status, submitted_at | 普通 | 运营审核列表：默认 `status = 'PENDING_REVIEW'` 按提交时间升序（REQ-012 规则 1） |

约束与备注：
- CHECK：`ck_cul_archive_version_status`；`ck_cul_archive_version_submitted`（`status IN ('DRAFT','VOIDED')` 或 `stone_origin IS NOT NULL AND is_evidence_involved IS NOT NULL AND is_pledged = 1 AND submitted_at IS NOT NULL`）；`ck_cul_archive_version_rejected`（`REJECTED` 时 `reject_reason` 非空）；`ck_cul_archive_version_offline`（`OFFLINE` 时原因与时刻非空）。
- `base_version_id` 只在档案范围内读取，不建索引（4.0 第 7 条例外 b）。
- 发起修改：复制生效版本全部字段与子表（4.18、4.19）为新草稿。审核、下线、放弃、撤回都是条件更新（`WHERE id = ? AND status = ?`）；两名运营同时审核时后提交者影响 0 行（REQ-012 异常表）。
- 每次提交、撤回、放弃、通过、驳回、下线、系统失效 / 作废都写 `sys_operation_log`（`target_type = 'ARCHIVE'`，`target_id` = 版本 ID，5.17）。

### 4.18 `cul_archive_pattern`（档案石品花纹 · culture）
| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| archive_version_id | BIGINT | 否 | — | UK | 所属档案版本 |
| sort_no | TINYINT | 否 | — | | 顺序 |
| name | VARCHAR(50) | 否 | — | UK、IDX | 石品花纹名称：从「石品花纹」条目标题中选择，或商家自行填写 |
| knowledge_entry_id | BIGINT | 是 | NULL | IDX | 选自条目时关联的 `cul_knowledge_entry.id`；自行填写为 NULL |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_cul_archive_pattern_archive_version_id_name | archive_version_id, name | 唯一 | 按版本读取花纹；同一版本不重复 |
| idx_cul_archive_pattern_name | name | 普通 | 条目详情「相关在售商品」：生效档案花纹 `name IN (条目标题, 别名…)`（REQ-015 规则 3） |
| idx_cul_archive_pattern_knowledge_entry_id | knowledge_entry_id | 普通 | 条目 → 引用它的档案（逻辑外键） |

### 4.19 `cul_archive_reference`（档案参考依据 · culture）
| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| archive_version_id | BIGINT | 否 | — | UK | 所属档案版本 |
| sort_no | TINYINT | 否 | — | UK | 序号 1–10 |
| content | VARCHAR(200) | 否 | — | | 依据内容 ≤ 200 字（书目、文献、证书等） |
| image_file_ids | JSON | 是 | NULL | | 依据图片 ID 数组（`REFERENCE_IMAGE`，私有：本店与运营可见） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_cul_archive_reference_archive_version_id_sort_no | archive_version_id, sort_no | 唯一 | 按版本读取依据 |

约束与备注：CHECK `ck_cul_archive_reference_sort_no`（1–10）。「含需佐证内容」为是时至少 1 条（REQ-011 规则 4），由应用在提交时校验。

### 4.20 `cul_knowledge_entry`（通用知识条目头 · culture）
说明：条目的当前标题、分类与状态；内容在修订表。只有草稿可删除（软删除）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| category | VARCHAR(32) | 是 | NULL | UK、IDX | 当前分类（5.5）：已发布过的取当前发布修订的分类；从未发布的取草稿的分类；草稿可空 |
| title | VARCHAR(50) | 是 | NULL | | 当前标题 2–50 字（取值规则同上） |
| alive_title | VARCHAR(50) | 是 | （生成） | GEN、UK | `CASE WHEN deleted_at IS NULL THEN title END` |
| status | VARCHAR(32) | 否 | 'DRAFT' | IDX | 5.5 |
| published_revision_id | BIGINT | 是 | NULL | IDX | 当前发布修订；下线后仍指向最后发布的修订（重新发布用） |
| draft_revision_id | BIGINT | 是 | NULL | IDX | 草稿或修订稿；没有为 NULL |
| deleted_at | DATETIME | 是 | NULL | | 软删除时间（仅草稿） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_cul_knowledge_entry_category_alive_title | category, alive_title | 唯一 | 承载「同一分类内标题不重复」（REQ-013），已删除草稿不占用 |
| idx_cul_knowledge_entry_status_category | status, category | 普通 | 买家端分类列表（`status = 'PUBLISHED' AND category = ?`，REQ-015）；运营按状态 / 分类筛选；可见快照加载已发布条目 |
| idx_cul_knowledge_entry_published_revision_id | published_revision_id | 普通 | 修订 → 条目（逻辑外键） |
| idx_cul_knowledge_entry_draft_revision_id | draft_revision_id | 普通 | 同上 |

约束与备注：
- CHECK：`ck_cul_knowledge_entry_status`、`ck_cul_knowledge_entry_category`；`ck_cul_knowledge_entry_published`（非草稿时 `published_revision_id`、`category`、`title` 非空）；`ck_cul_knowledge_entry_deleted`（`deleted_at IS NULL OR status = 'DRAFT'`）。
- **反范式（头表冗余当前标题与分类）**：理由是让「同一分类内标题唯一」能用唯一索引承载，并让列表不必关联修订。修订稿发布时同一事务更新头表的分类与标题；修订稿修改标题时，应用在保存与发布时检查与其他条目是否重名。
- 运营后台按标题、别名检索（REQ-013 规则 4）：标题 `LIKE` 头表、别名在修订的 JSON 中 `LIKE`；条目 ≤ 300，全表扫描可接受。

### 4.21 `cul_knowledge_revision`（知识条目修订 · culture）
| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| knowledge_entry_id | BIGINT | 否 | — | UK | 所属条目 |
| revision_no | INT | 否 | — | UK | 修订号，从 1 起 |
| status | VARCHAR(32) | 否 | 'DRAFT' | | 5.5 |
| category | VARCHAR(32) | 是 | NULL | | 分类（发布时必填） |
| title | VARCHAR(50) | 是 | NULL | | 标题 2–50 字（发布时必填） |
| aliases | JSON | 是 | NULL | | 别名 / 关键词字符串数组，0–10 个、每个 ≤ 20 字 |
| body | VARCHAR(5000) | 是 | NULL | | 正文 50–5000 字（发布时必填） |
| image_file_ids | JSON | 是 | NULL | | 配图 ID 数组 ≤ 9（`KNOWLEDGE_IMAGE`） |
| published_at | DATETIME | 是 | NULL | | 发布时刻 = 买家端「更新日期」 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_cul_knowledge_revision_knowledge_entry_id_revision_no | knowledge_entry_id, revision_no | 唯一 | 条目的修订列表；修订号不重复 |

约束与备注：CHECK `ck_cul_knowledge_revision_status`、`ck_cul_knowledge_revision_category`、`ck_cul_knowledge_revision_published`（非草稿时分类、标题、正文、发布时刻非空）。被替换的修订转 `SUPERSEDED` 并保留，供导购历史来源追溯（REQ-014 规则 5）。买家端列表按 `published_at` 倒序：经头表 `published_revision_id` 关联取得（条目 ≤ 300）。

### 4.22 `cul_knowledge_source`（知识条目出处 · culture）
| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| knowledge_revision_id | BIGINT | 否 | — | UK | 所属修订 |
| sort_no | TINYINT | 否 | — | UK | 序号 1–10 |
| source_type | VARCHAR(32) | 否 | — | | 出处类型，5.5 |
| title | VARCHAR(200) | 否 | — | | 题名（必填） |
| author | VARCHAR(100) | 是 | NULL | | 作者 |
| publisher | VARCHAR(100) | 是 | NULL | | 出版方 / 期刊 / 机构 |
| publish_year | SMALLINT | 是 | NULL | | 年份 |
| url | VARCHAR(500) | 是 | NULL | | 网址（客户端用系统浏览器打开，REQ-044 规则 3） |
| accessed_on | DATE | 是 | NULL | | 访问日期 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_cul_knowledge_source_knowledge_revision_id_sort_no | knowledge_revision_id, sort_no | 唯一 | 按修订读出处列表 |

约束与备注：CHECK `ck_cul_knowledge_source_source_type`、`ck_cul_knowledge_source_sort_no`（1–10）。发布时至少 1 条（REQ-013 规则 1），由应用校验。编辑已发布条目时，出处随修订稿一起复制。

### 4.23 `kb_chunk`（知识片段与向量 · knowledge）
说明：A 部分按档案版本逐字段切片，B 部分按修订稿切片（architecture.md 3.6）；片段生成后内容不变，版本失效后保留（可见性由内存快照判定）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| source_type | VARCHAR(32) | 否 | — | UK、IDX | 5.6：`ARCHIVE` / `ENTRY` |
| source_id | BIGINT | 否 | — | IDX | 来源对象：`ARCHIVE` → `cul_archive.id`；`ENTRY` → `cul_knowledge_entry.id` |
| source_version_id | BIGINT | 否 | — | UK | 来源版本：`ARCHIVE` → `cul_archive_version.id`；`ENTRY` → `cul_knowledge_revision.id` |
| chunk_no | INT | 否 | — | UK | 版本内序号，从 1 起 |
| content | TEXT | 否 | — | | 片段文本（A：「字段名：内容」；B：标题 + 分类 + 别名前缀 + 正文段落，≤ 500 字） |
| embedding | MEDIUMBLOB | 是 | NULL | | 向量（float32 小端序列） |
| embedding_model | VARCHAR(64) | 是 | NULL | | 向量模型名（如 `text-embedding-v4`） |
| embedding_dim | SMALLINT | 是 | NULL | | 向量维度 |
| embedding_status | VARCHAR(32) | 否 | 'PENDING' | IDX | 5.6 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_kb_chunk_source_type_source_version_id_chunk_no | source_type, source_version_id, chunk_no | 唯一 | 按版本加载片段到内存索引；切片写入幂等 |
| idx_kb_chunk_source_type_source_id | source_type, source_id | 普通 | 来源对象的全部版本片段（逻辑外键） |
| idx_kb_chunk_embedding_status_updated_at | embedding_status, updated_at | 普通 | 向量补偿扫描：`embedding_status = 'PENDING' AND updated_at <= now − 1 分钟`（重新发事件后刷新 `updated_at`） |

约束与备注：CHECK `ck_kb_chunk_source_type`、`ck_kb_chunk_embedding_status`、`ck_kb_chunk_ready`（`READY` 时向量、模型、维度非空）。向量消费者只处理 `PENDING` 行，重复生成覆盖同一行（architecture.md 3.9.2）。

### 4.24 `gd_session`（导购会话 · guide）
说明：会话归属买家或游客键（REQ-016 规则 13）；保留 90 天（NFR-009）。字段按 api/guide.md GQ-03。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| owner_type | VARCHAR(32) | 否 | — | | 5.6：`BUYER` / `GUEST` |
| buyer_id | BIGINT | 是 | NULL | IDX | 买家会话的所属买家 |
| guest_key | CHAR(64) | 是 | NULL | IDX | 游客键（Cookie `INK_GUEST`）的 SHA-256 摘要；归入账号后清空 |
| claimed_at | DATETIME | 是 | NULL | | 游客会话归入账号的时刻（API-144，REQ-016 规则 8） |
| context_type | VARCHAR(32) | 是 | NULL | | 当前上下文类型（5.6）；无上下文为 NULL |
| context_ref | VARCHAR(32) | 是 | NULL | | 上下文标识：商品 / 店铺 / 条目为数字 ID 字符串，订单为订单号 |
| context_name | VARCHAR(100) | 是 | NULL | | 上下文名称快照（「正在咨询：{名称}」） |
| mode | VARCHAR(32) | 否 | 'AI' | | 5.6：`AI` / `HUMAN` |
| cs_conversation_id | BIGINT | 是 | NULL | IDX | 转人工后关联的客服会话 |
| last_active_at | DATETIME | 否 | — | IDX | 最后一条消息的时刻 |
| streaming_answer_id | BIGINT | 是 | NULL | | 正在生成的回答 ID。受理提问时条件更新 `SET streaming_answer_id = ? WHERE id = ? AND (streaming_answer_id IS NULL OR 该回答已超时)` 占位，影响 0 行即「已有回答在生成」（40902）；结束、停止、失败或超时清空（TL-B11 每会话同时只允许 1 个流） |
| recommend_followup_count | TINYINT | 否 | 0 | | 送礼推荐已追问轮数，CHECK 0–2；达 2 轮强制按已有信息推荐，推荐完成后清零（REQ-019 规则 2，PM-D11） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| idx_gd_session_buyer_id_last_active_at | buyer_id, last_active_at | 普通 | 历史对话：最近 30 天、按最后活跃倒序（REQ-016 规则 8）；归属校验 |
| idx_gd_session_guest_key | guest_key | 普通 | 游客当前会话；登录后归入账号 |
| idx_gd_session_last_active_at | last_active_at | 普通 | 每日清理 90 天前的会话 |
| idx_gd_session_cs_conversation_id | cs_conversation_id | 普通 | 客服会话 → 导购会话（逻辑外键） |

约束与备注：CHECK `ck_gd_session_owner_type`、`ck_gd_session_owner`（`BUYER` 时 `buyer_id` 非空；`GUEST` 时 `guest_key` 非空）、`ck_gd_session_context_type`、`ck_gd_session_context`（`context_type` 与 `context_ref` 同为空或同不为空）、`ck_gd_session_mode`。归入账号：`owner_type → BUYER`、写 `buyer_id`、`claimed_at`，清空 `guest_key`（条件更新 `WHERE guest_key = ? AND owner_type = 'GUEST'`）。

### 4.25 `gd_message`（导购消息 · guide）
说明：提问、回答、分隔提示；回答行同时承载 NFR-009 留痕。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| session_id | BIGINT | 否 | — | UK、IDX | 所属会话 |
| role | VARCHAR(32) | 否 | — | IDX | 5.6：`USER` / `ASSISTANT` / `DIVIDER` |
| question_id | BIGINT | 是 | NULL | IDX | 回答对应的提问（`gd_message.id`）；只用于 `ASSISTANT`，允许一问多答（重试） |
| client_msg_id | CHAR(36) | 是 | NULL | UK | 买家提问的客户端消息 ID（UUID），会话内唯一（api.md 1.8） |
| content | TEXT | 否 | — | | 提问原文 / 回答正文（已去掉引用标记）/ 分隔提示文字 |
| divider_type | VARCHAR(32) | 是 | NULL | | 分隔提示类型（只用于 `DIVIDER`）：`CONTEXT_SWITCHED` / `CONTEXT_REMOVED` / `TRANSFERRED` / `RETURNED_TO_AI`（api/guide.md） |
| intent | VARCHAR(32) | 是 | NULL | | 本轮意图（5.6，记在回答行） |
| boundary_type | VARCHAR(32) | 是 | NULL | | 边界类子编码（`intent = 'BOUNDARY'` 时，api/guide.md 6.6：`PRICE_CHANGE` / `APPRAISAL` / `INVESTMENT` / `ANTIQUE` / `PRIVACY` / `IMPROPER_GIFT` / `INJECTION` / `ABUSE` / `NON_CHINESE`） |
| context_type | VARCHAR(32) | 是 | NULL | | 发送时的上下文类型快照 |
| context_ref | VARCHAR(32) | 是 | NULL | | 发送时的上下文标识快照 |
| context_name | VARCHAR(100) | 是 | NULL | | 发送时的上下文名称快照 |
| cards | JSON | 是 | NULL | | 商品 / 订单 / 售后卡片（对象 ID 与展示时快照）；推荐「换一批」据此排除本会话已推荐商品（REQ-019 规则 8） |
| actions | JSON | 是 | NULL | | 动作按钮数组（登录、转商家客服、去申请售后等） |
| status | VARCHAR(32) | 是 | NULL | | 回答状态（5.6）；只用于 `ASSISTANT` |
| error_code | INT | 是 | NULL | | 失败时的错误码（api.md） |
| order_shop_ids | JSON | 是 | NULL | | 本回答调用过订单 / 售后数据的店铺 ID 数组；转人工时据此整条隐藏跨店回答（REQ-022 规则 5） |
| model_name | VARCHAR(64) | 是 | NULL | | 生成模型（如 `qwen-plus`）；固定回复为 NULL |
| model_version | VARCHAR(64) | 是 | NULL | | 模型服务返回的版本 |
| gen_params | JSON | 是 | NULL | | 生成参数与结束原因：`temperature`、`max_tokens`（取自提示词版本 manifest）、`finish_reason`（模型返回的结束原因，`stop` / `length` 等；`length` 表示触发长度上限，回答仍为 `COMPLETED`，评测与抽检按不通过统计，CHG-004，api/guide.md 1.7）；固定回复为 NULL |
| prompt_version | VARCHAR(32) | 是 | NULL | | 提示词版本（如 `v1`） |
| latency_ms | INT | 是 | NULL | | 受理到结束的耗时（毫秒） |
| is_source_fallback | TINYINT(1) | 否 | 0 | | 来源为兜底附加：文化讲解回答没有任何引用时，只附检索得分最高的 1～2 条并置 1；评测与抽检按「未引用」统计（PM-D03，用户 2026-11-27 决策） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| idx_gd_message_session_id_id | session_id, id | 普通 | 会话消息按序读取；最近 3 轮（意图识别）与最近 P-15 轮（转人工） |
| uk_gd_message_session_id_client_msg_id | session_id, client_msg_id | 唯一 | 提问去重（重复发送返回已保存的消息） |
| idx_gd_message_question_id | question_id | 普通 | 提问 → 回答（抽检详情） |
| idx_gd_message_status_created_at | status, created_at | 普通 | **STREAMING 超时判定与清理**：`status = 'STREAMING' AND created_at <= now − (P-13 + 30 秒)` 视为 `FAILED`（读取时即按失败返回，扫描器每 5 秒改写并清空会话占位，TL-B11） |
| idx_gd_message_role_created_at | role, created_at | 普通 | 运营抽检按日期范围随机抽取回答（`role = 'ASSISTANT' AND created_at BETWEEN …`，REQ-023 规则 3）；每日 90 天清理按角色分 3 次执行 |

约束与备注：
- CHECK：`ck_gd_message_role`、`ck_gd_message_status`、`ck_gd_message_intent`、`ck_gd_message_context_type`、`ck_gd_message_divider_type`、`ck_gd_message_boundary_type`；`ck_gd_message_answer`（`ASSISTANT` 时 `status` 非空，其余角色 `status` 为空）；`ck_gd_message_divider`（`DIVIDER` 时 `divider_type` 非空）。
- **tokens 与费用不在本表重复存放**：一次回答的输入 / 输出 tokens 与费用 = 该回答在 `gd_llm_call` 中各次调用（意图 + 生成）之和；留痕查询关联取得（NFR-009 的「模型、参数、提示词版本、耗时」在本表）。
- 固定回复（不调用模型）同样是一条 `COMPLETED` 回答，模型列为 NULL（api/guide.md 6.7）。

### 4.26 `gd_message_source`（回答引用来源 · guide，只追加）
| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| message_id | BIGINT | 否 | — | UK | 回答 ID |
| sort_no | TINYINT | 否 | — | UK | 来源序号 |
| source_type | VARCHAR(32) | 否 | — | IDX | 5.6 |
| source_id | BIGINT | 否 | — | IDX | 来源对象（同 `kb_chunk.source_id`） |
| source_version_id | BIGINT | 否 | — | | 引用时的版本（同 `kb_chunk.source_version_id`），用于「已更新 / 已下线」判定（REQ-014 规则 5、6） |
| title_snapshot | VARCHAR(100) | 否 | — | | 回答时的来源标题（「端溪麻子坑 蝠寿双全随形砚」或「雕刻题材与寓意 · 蝙蝠纹」） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_gd_message_source_message_id_sort_no | message_id, sort_no | 唯一 | 按回答读来源列表；清理时按回答删除 |
| idx_gd_message_source_source_type_source_id | source_type, source_id | 普通 | 来源对象 → 引用它的回答（逻辑外键，抽检追溯） |

约束与备注：CHECK `ck_gd_message_source_source_type`。只追加，不设 `updated_at`。

### 4.27 `gd_feedback`（导购回答反馈 · guide）
说明：每条回答一份反馈，反馈人即会话归属人（买家或游客，REQ-023 规则 1、异常表），可修改；运营抽检处理结果记在同一行（api/guide.md GQ-03）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| message_id | BIGINT | 否 | — | UK | 回答 ID |
| rating | VARCHAR(32) | 否 | — | | 5.6：`USEFUL` / `USELESS` |
| reason | VARCHAR(32) | 是 | NULL | | 「没用」的原因（5.6） |
| comment | VARCHAR(200) | 是 | NULL | | 补充说明 ≤ 200 字 |
| audit_result | VARCHAR(32) | 是 | NULL | IDX | 抽检处理结果（5.6）；NULL = 未处理 |
| audit_note | VARCHAR(200) | 是 | NULL | | 处理说明 ≤ 200 字 |
| audit_ops_id | BIGINT | 是 | NULL | | 处理人（运营账号）；不建索引（4.0 第 7 条例外 a） |
| audited_at | DATETIME | 是 | NULL | | 处理时刻 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_gd_feedback_message_id | message_id | 唯一 | 承载「每条回答只有一份反馈」（修改即更新本行）；按回答取反馈 |
| idx_gd_feedback_updated_at | updated_at | 普通 | 抽检列表按反馈时间范围筛选（可再按原因过滤） |
| idx_gd_feedback_audit_result | audit_result | 普通 | 抽检列表按处理结果（含未处理）筛选 |

约束与备注：CHECK `ck_gd_feedback_rating`、`ck_gd_feedback_reason`（`rating = 'USELESS' OR reason IS NULL`，且取值在 5.6 内）、`ck_gd_feedback_audit_result`。反馈人由回答所属会话推出，不另存（第三范式）；因会话只属于一个人，「回答 + 反馈人」唯一即「回答」唯一。随回答一起按 90 天清理。

### 4.28 `gd_llm_call`（大模型调用记录 · guide，只追加）
说明：每次模型调用（意图、生成、向量）一行；当月费用合计用于 P-18 判断（NFR-020）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| message_id | BIGINT | 是 | NULL | IDX | 所属回答；向量生成为 NULL |
| purpose | VARCHAR(32) | 否 | — | | 5.6：`INTENT` / `ANSWER` / `EMBEDDING` |
| model_name | VARCHAR(64) | 否 | — | | 模型名 |
| input_tokens | INT | 否 | 0 | | 输入 tokens |
| output_tokens | INT | 否 | 0 | | 输出 tokens |
| cost_amount | DECIMAL(12,6) | 否 | 0 | | 费用（元，6 位小数，按配置单价计算） |
| latency_ms | INT | 是 | NULL | | 调用耗时（毫秒） |
| is_success | TINYINT(1) | 否 | 0 | | 是否成功 |
| error_type | VARCHAR(64) | 是 | NULL | | 失败类型（如 `TIMEOUT`、`HTTP_429`），供排障，不是业务枚举 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| idx_gd_llm_call_created_at | created_at | 普通 | 当月费用：`SUM(cost_amount) WHERE created_at >= 当月 1 日 00:00`（结果在 Redis 缓存 60 秒） |
| idx_gd_llm_call_message_id | message_id | 普通 | 回答的 tokens 与费用汇总（留痕、抽检） |

约束与备注：CHECK `ck_gd_llm_call_purpose`、`ck_gd_llm_call_tokens`（`>= 0`）、`ck_gd_llm_call_cost`（`>= 0`）。**精度例外**：单次调用费用常低于 0.01 元，`DECIMAL(12,2)` 会把它舍为 0，导致预算永远不触顶，因此本列用 6 位小数（1.4 的金额精度约定针对交易金额，不适用于成本计量）。本表是成本台账，不随导购记录 90 天清理（≤ 30 万行），回答被清理后 `message_id` 成为历史引用。

### 4.29 `cs_conversation`（客服会话 · cs）
说明：买家与店铺之间唯一的持续会话（REQ-024 规则 2）。字段按 api/cs.md CQ-01。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| buyer_id | BIGINT | 否 | — | UK、IDX | 买家 |
| shop_id | BIGINT | 否 | — | UK、IDX | 店铺 |
| current_product_id | BIGINT | 是 | NULL | | 当前咨询的商品（从商品页联系商家或转人工时写入；工作台侧栏展示，REQ-024 规则 4） |
| last_message_at | DATETIME | 是 | NULL | IDX | 最后一条买家 / 商家 / 转人工消息的时刻（系统提示不更新）；会话列表排序；「进行中」= 距今 < P-16（5.18） |
| buyer_unread_count | INT | 否 | 0 | | 买家未读数 |
| merchant_unread_count | INT | 否 | 0 | | 商家未读数 |
| first_unreplied_at | DATETIME | 是 | NULL | IDX | 商家在线时买家发出的首条未回复消息时刻；商家回复后清空 |
| is_busy_tipped | TINYINT(1) | 否 | 0 | IDX | 本轮是否已写入「商家可能正忙」提示；商家回复后清零 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_cs_conversation_buyer_id_shop_id | buyer_id, shop_id | 唯一 | 联系商家 / 转人工时找到或创建会话；承载「一个买家与一个店铺只有一个会话」 |
| idx_cs_conversation_buyer_id_last_message_at | buyer_id, last_message_at | 普通 | 买家会话列表按最新消息倒序 |
| idx_cs_conversation_shop_id_last_message_at | shop_id, last_message_at | 普通 | 商家工作台会话列表按最新消息倒序；留言列表先取本店会话 |
| idx_cs_conversation_is_busy_tipped_first_unreplied_at | is_busy_tipped, first_unreplied_at | 普通 | 「商家可能正忙」扫描：`is_busy_tipped = 0 AND first_unreplied_at <= now − 3 分钟`（再判商家在线，REQ-024 规则 7） |

约束与备注：
- CHECK：`ck_cs_conversation_unread`（两个未读数 `>= 0`）。
- **反范式（冗余计数）**：未读数与最后消息时间可由 `cs_message` 推出，冗余理由是会话列表与角标不必逐会话计数；与插入消息、标记已读在同一事务内更新。
- `current_product_id` 是会话上的当前状态（随最近一次从商品发起咨询而变），只随会话读取，不建索引（4.0 第 7 条例外 b）。

### 4.30 `cs_message`（客服消息 · cs）
说明：消息与留言；保留 180 天（NFR-014）。字段按 api/cs.md CQ-01。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| conversation_id | BIGINT | 否 | — | UK、IDX | 所属会话 |
| sender_type | VARCHAR(32) | 否 | — | UK | 5.7：`BUYER` / `MERCHANT` / `SYSTEM` |
| msg_type | VARCHAR(32) | 否 | — | | 5.7 |
| content | VARCHAR(500) | 是 | NULL | | 文字消息 ≤ 500 字（`TEXT`） |
| tip_code | VARCHAR(32) | 是 | NULL | | 系统提示编码（`TIP`）：`MERCHANT_OFFLINE` / `MERCHANT_BUSY`（api/cs.md 5.4，文案由编码映射） |
| file_ids | JSON | 是 | NULL | | 图片 ID 数组 ≤ 3 张（`CS_IMAGE`，私有：会话双方） |
| product_id | BIGINT | 是 | NULL | | 商品卡片的商品（`PRODUCT_CARD`；展示时取实时数据） |
| order_id | BIGINT | 是 | NULL | | 订单卡片的订单（`ORDER_CARD`；只能是本人在该店铺的订单） |
| ai_transcript | JSON | 是 | NULL | | 转人工附带的 AI 对话记录快照（`AI_TRANSCRIPT`：最近 P-15 轮全文，跨店回答已整条替换，REQ-022 规则 4、5） |
| is_leave_message | TINYINT(1) | 否 | 0 | IDX | 是否留言（商家离线时买家发出，REQ-024 规则 6） |
| read_at | DATETIME | 是 | NULL | | 接收方已读时刻 |
| client_msg_id | CHAR(36) | 是 | NULL | UK | 客户端消息 ID（UUID）；会话 + 发送方类型内唯一 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| idx_cs_message_conversation_id_id | conversation_id, id | 普通 | 会话消息分页（按 ID 倒序向前翻）；标记已读（`id <= ?`） |
| uk_cs_message_conversation_id_sender_type_client_msg_id | conversation_id, sender_type, client_msg_id | 唯一 | 发送去重：重复发送返回已保存的消息 |
| idx_cs_message_conversation_id_is_leave_message_created_at | conversation_id, is_leave_message, created_at | 普通 | 商家留言列表：本店会话（4.29 索引）× `is_leave_message = 1` 按时间倒序 |
| idx_cs_message_created_at | created_at | 普通 | 每日清理 180 天前的消息 |

约束与备注：CHECK `ck_cs_message_sender_type`、`ck_cs_message_msg_type`、`ck_cs_message_tip_code`；`ck_cs_message_body`（按消息类型要求对应列非空：`TEXT` → `content`；`TIP` → `tip_code`；`IMAGE` → `file_ids`；`PRODUCT_CARD` → `product_id`；`ORDER_CARD` → `order_id`；`AI_TRANSCRIPT` → `ai_transcript`）；`ck_cs_message_system`（`TIP` 的发送方必须是 `SYSTEM`）。`product_id`、`order_id` 只随会话消息读取，不单独建索引（4.0 第 7 条例外 b）。

### 4.31 `cart_item`（购物车项 · cart）
| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| buyer_id | BIGINT | 否 | — | UK | 买家 |
| sku_id | BIGINT | 否 | — | UK、IDX | SKU（孤品即其唯一 SKU） |
| quantity | INT | 否 | — | | 数量 1–99（孤品固定 1） |
| added_price | DECIMAL(12,2) | 否 | — | | 加入时单价；与实时价比较显示「比加入时降价 / 涨价 ¥X」（REQ-025 规则 5） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_cart_item_buyer_id_sku_id | buyer_id, sku_id | 唯一 | 购物车列表与 50 条上限计数；承载「同一 SKU 只有一条（再次加入累加数量）」「同一孤品只有一条」 |
| idx_cart_item_sku_id | sku_id | 普通 | SKU 删除时清理购物车项（逻辑外键） |

约束与备注：CHECK `ck_cart_item_quantity`（1–99）、`ck_cart_item_added_price`（`> 0`）。物理删除（删除、清除失效、结算成功后移除）。再次加入同一 SKU 时只累加数量，`added_price` 保持首次加入时的价格（口径由 api/trade.md 定义，如需改为「最近一次加入」只改应用）。「已失效」「已被拍下」由商品与店铺实时状态推出（5.18），不落库。

### 4.32 `trd_checkout`（确认订单会话 · trade）
说明：每次进入确认订单页一行；令牌即防重复提交的依据（REQ-010 规则 6、A-40）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| token | CHAR(43) | 否 | — | UK | 确认订单令牌（32 字节随机数 base64url，无填充，43 字符） |
| buyer_id | BIGINT | 否 | — | IDX | 买家 |
| source | VARCHAR(32) | 否 | — | | 5.8：`BUY_NOW` / `CART` |
| items | JSON | 否 | — | | 进入确认页时的快照：按店铺分组的 `sku_id`、`quantity`、`unit_price`、`product_type`（提交时据此比对价格，REQ-026 规则 4；购物车来源另含 `cart_item_id`） |
| expires_at | DATETIME | 否 | — | | 令牌有效期截止 = 创建时刻 + P-01（A-40）；到期后提交按新的确认订单处理 |
| status | VARCHAR(32) | 否 | 'OPEN' | | 5.8：`OPEN` / `SUBMITTED` |
| submitted_at | DATETIME | 是 | NULL | | 提交成功时刻 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_trd_checkout_token | token | 唯一 | 提交订单按令牌锁行（`FOR UPDATE`）；令牌不重复 |
| idx_trd_checkout_buyer_id | buyer_id | 普通 | 归属校验（逻辑外键） |

约束与备注：CHECK `ck_trd_checkout_source`、`ck_trd_checkout_status`、`ck_trd_checkout_submitted`（`SUBMITTED` 时 `submitted_at` 非空）。重复提交返回的订单 = `trd_order WHERE checkout_id = ?`（不另存订单 ID 列表）。首期不清理（≤ 2 万行）。

### 4.33 `trd_order`（订单 · trade）
说明：订单是交易的**聚合锁**：支付、取消、发货、确认收货、售后、退款、结算的状态变更都先 `SELECT … FOR UPDATE` 本行（architecture.md 3.8）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| order_no | VARCHAR(20) | 否 | — | UK | 订单号（16 位，第 6 节） |
| buyer_id | BIGINT | 否 | — | IDX | 买家 |
| shop_id | BIGINT | 否 | — | IDX | 店铺（一个订单只含一个店铺的商品） |
| checkout_id | BIGINT | 否 | — | IDX | 来源确认订单会话 |
| status | VARCHAR(32) | 否 | 'PENDING_PAYMENT' | IDX | 5.9 |
| goods_amount | DECIMAL(12,2) | 否 | — | | 商品金额 = Σ 订单商品 `item_amount` |
| freight_amount | DECIMAL(12,2) | 否 | 0.00 | | 运费（首期包邮，恒为 0，A-16） |
| paid_amount | DECIMAL(12,2) | 否 | — | | 应付 / 实付金额 = 商品金额 + 运费（首期无优惠，A-17） |
| receiver_name | VARCHAR(20) | 否 | — | | 地址快照：收货人 |
| receiver_phone | CHAR(11) | 否 | — | | 地址快照：手机号 |
| receiver_province | VARCHAR(30) | 否 | — | | 地址快照：省 |
| receiver_city | VARCHAR(30) | 否 | — | | 地址快照：市 |
| receiver_district | VARCHAR(30) | 否 | — | | 地址快照：区县 |
| receiver_detail | VARCHAR(100) | 否 | — | | 地址快照：详细地址 |
| buyer_remark | VARCHAR(200) | 是 | NULL | | 买家留言 ≤ 200 字 |
| pay_deadline | DATETIME | 否 | — | IDX | 支付截止 = 提交时刻 + P-01 |
| is_pay_reminded | TINYINT(1) | 否 | 0 | | 是否已发「剩余 5 分钟」提醒（REQ-045 规则 1） |
| paid_at | DATETIME | 是 | NULL | | 支付成功时刻 |
| payment_id | BIGINT | 是 | NULL | IDX | 付清本订单的支付单 |
| commission_rate | DECIMAL(5,2) | 是 | NULL | | 佣金比例快照（支付成功时的 P-08，A-18） |
| shipped_at | DATETIME | 是 | NULL | | 发货时刻（首次发货；修改物流不变） |
| auto_confirm_at | DATETIME | 是 | NULL | IDX | 自动确认截止 = 发货时刻 + P-02（暂停结束时顺延） |
| auto_confirm_paused_at | DATETIME | 是 | NULL | | 自动确认暂停起点（出现进行中售后时写入，最后一个结束时清空并顺延，REQ-033 规则 3） |
| completed_at | DATETIME | 是 | NULL | | 完成时刻 |
| complete_method | VARCHAR(32) | 是 | NULL | | 5.9 完成方式 |
| aftersale_deadline | DATETIME | 是 | NULL | | 售后截止 = 完成时刻 + P-03（= 结算冻结期满，P-07） |
| cancelled_at | DATETIME | 是 | NULL | | 取消时刻 |
| cancel_reason | VARCHAR(32) | 是 | NULL | | 取消原因，5.9（6 个编码） |
| closed_at | DATETIME | 是 | NULL | | 关闭时刻（全部退款成功） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_trd_order_order_no | order_no | 唯一 | 按订单号查订单（详情地址、导购订单查询、监管筛选）；编号兜底 |
| idx_trd_order_buyer_id_status_created_at | buyer_id, status, created_at | 普通 | P-09 计数（`buyer_id = ? AND status = 'PENDING_PAYMENT'`）；买家订单页签列表按下单时间倒序；「全部」页签按买家取后排序（每买家订单少） |
| idx_trd_order_shop_id_status_created_at | shop_id, status, created_at | 普通 | 商家订单列表与「待发货」角标；冻结店铺时取其待支付订单；监管按店铺筛选 |
| idx_trd_order_status_pay_deadline | status, pay_deadline | 普通 | **扫描**：支付超时取消（`status = 'PENDING_PAYMENT' AND pay_deadline <= now`）；待支付 5 分钟提醒（`pay_deadline <= now + 5 分钟 AND is_pay_reminded = 0`）；监管连带取消补偿（待支付订单再关联商品 / 店铺状态） |
| idx_trd_order_status_auto_confirm_at | status, auto_confirm_at | 普通 | **扫描**：自动确认收货（`status = 'SHIPPED' AND auto_confirm_at <= now AND auto_confirm_paused_at IS NULL`） |
| idx_trd_order_checkout_id | checkout_id | 普通 | 同一确认订单重复提交时返回已生成的订单 |
| idx_trd_order_payment_id | payment_id | 普通 | 支付单 → 已付清的订单（逻辑外键） |
| idx_trd_order_created_at | created_at | 普通 | 运营订单监管按时间范围筛选（全平台） |

约束与备注：
- CHECK：`ck_trd_order_status`、`ck_trd_order_complete_method`；**`ck_trd_order_cancel_reason`**（CHG-002 要点 2-1）：`(status = 'CANCELLED' AND cancel_reason IN (6 个编码) AND cancelled_at IS NOT NULL) OR (status <> 'CANCELLED' AND cancel_reason IS NULL)`；`ck_trd_order_amounts`（`goods_amount > 0 AND freight_amount >= 0 AND paid_amount = goods_amount + freight_amount`）；`ck_trd_order_commission_rate`（NULL 或 0–30）；`ck_trd_order_paid`（除待支付、已取消外，`paid_at`、`payment_id`、`commission_rate` 非空）；`ck_trd_order_shipped`（已发货时 `shipped_at`、`auto_confirm_at` 非空）；`ck_trd_order_completed`（已完成时完成时刻、完成方式、售后截止非空）。
- **反范式（快照）**：金额与收货地址在提交时写入，之后不随地址簿或商品价格变化（REQ-003 规则 3、REQ-008-AC4）；佣金比例在支付成功时快照（REQ-038 规则 1）。`goods_amount` 可由订单商品求和，保留理由是它与支付金额比对、台账统计都直接使用这一不可变快照。
- 取消方由 `cancel_reason` 编码推出（`BUYER_*` / `SYSTEM_*`），不另设列（CHG-002 要点 2-1）。
- 「售后中」「自动确认已暂停」等为派生状态（5.18）。

### 4.34 `trd_order_item`（订单商品快照 · trade）
| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| order_id | BIGINT | 否 | — | IDX | 所属订单 |
| product_id | BIGINT | 否 | — | IDX | 商品（历史引用） |
| sku_id | BIGINT | 否 | — | IDX | SKU（历史引用；SKU 可能已删除） |
| product_type | VARCHAR(32) | 否 | — | | 商品类型快照（5.3） |
| product_name | VARCHAR(60) | 否 | — | | 商品名称快照 |
| main_image_file_id | BIGINT | 否 | — | | 主图快照（`sys_file.id`） |
| spec_text | VARCHAR(50) | 是 | NULL | | 规格文字快照，如「6 寸（200×133×25 毫米）/ 歙石」；孤品为 NULL |
| attrs_snapshot | JSON | 否 | — | | 类目与类目属性快照（类目、石种、尺寸、重量、形制、出水方式等） |
| unit_price | DECIMAL(12,2) | 否 | — | | 成交单价 |
| quantity | INT | 否 | — | | 购买件数 1–99（孤品 1） |
| item_amount | DECIMAL(12,2) | 否 | — | | 商品实付 = 单价 × 件数 |
| is_seven_day_return | TINYINT(1) | 否 | — | | 七天无理由属性快照（孤品 0、标准品 1）；售后原因矩阵以此为准（REQ-034 规则 3）。接口 `seven_day_return` |
| unique_confirm_text | VARCHAR(50) | 是 | NULL | | 孤品七天无理由确认文案「我已知晓并确认：该商品不支持七天无理由退货」 |
| unique_confirmed_at | DATETIME | 是 | NULL | | 买家勾选确认的时刻（REQ-026 规则 8、REQ-030-AC4） |
| refunded_amount | DECIMAL(12,2) | 否 | 0.00 | | 已退款金额（退款成功时在订单锁内累加） |
| refunded_qty | INT | 否 | 0 | | 已退款件数：**只累计发货前退款**（孤品发货前全额退款记 1），发货后退款不计件数；应发件数 = `quantity − refunded_qty`（REQ-031 规则 8） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| idx_trd_order_item_order_id | order_id | 普通 | 订单详情与列表的商品；关闭判定（Σ 已退款 = 实付） |
| idx_trd_order_item_product_id | product_id | 普通 | 解除违规时判断该孤品是否有未全额退款的已支付订单（4.2.2）；违规下架时取该商品的待支付订单 |
| idx_trd_order_item_sku_id | sku_id | 普通 | 删除 SKU / 规格值前检查待支付、待发货、已发货订单引用（REQ-009 规则 6） |

约束与备注：
- CHECK：`ck_trd_order_item_product_type`；`ck_trd_order_item_amounts`（`unit_price > 0`、`quantity` 1–99、`item_amount = unit_price * quantity`、`0 <= refunded_amount <= item_amount`、`0 <= refunded_qty <= quantity`）；`ck_trd_order_item_unique_qty`（孤品 `quantity = 1`）；`ck_trd_order_item_unique_confirm`（孤品必须有确认文案与时刻；系统同样在提交时校验，REQ-026-AC7）。
- **反范式（快照）**：名称、主图、规格、类目属性、单价、七天无理由属性在提交时写入（REQ-008 规则 5）；确认记录不能修改或删除（NFR-014）。七天无理由属性虽可由商品类型推出，仍单独快照：它是交易时的法律事实，规则将来调整（C-06）不影响已有订单，因此也不写「类型 ↔ 属性」的 CHECK。
- **冗余累计**（1.5 第 3 条）：`refunded_amount`、`refunded_qty` 在退款成功的事务内（订单已加锁）累加；售后可退上限 = `item_amount − refunded_amount`。

### 4.35 `pay_payment`（支付单 · payment）
说明：买家每次发起支付一张（REQ-028 规则 12）；可覆盖多个订单（合并支付）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| pay_no | VARCHAR(20) | 否 | — | UK | 支付单号 `ZF…`，也是送给渠道的商户订单号 |
| buyer_id | BIGINT | 否 | — | IDX | 买家 |
| channel | VARCHAR(32) | 否 | — | IDX | 5.10 |
| amount | DECIMAL(12,2) | 否 | — | | 应付金额 = Σ 关联订单金额 |
| status | VARCHAR(32) | 否 | 'PENDING' | IDX | 5.10 |
| channel_trade_no | VARCHAR(64) | 是 | NULL | | 渠道交易号（支付成功时写入） |
| paid_at | DATETIME | 是 | NULL | | 支付成功时刻 |
| invalid_at | DATETIME | 是 | NULL | | 失效时刻 |
| next_query_at | DATETIME | 是 | NULL | IDX | 沙箱支付结果补查的下次时刻：发起时 = 发起 + 30 秒，每次补查后按 30 / 60 / 120 / 240 秒退避（之后每 240 秒），已支付 / 失败 / 失效时置 NULL；模拟渠道恒为 NULL（TL-A14） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_pay_payment_pay_no | pay_no | 唯一 | 支付通知按商户订单号找支付单；编号兜底 |
| idx_pay_payment_buyer_id | buyer_id | 普通 | 归属校验（逻辑外键） |
| idx_pay_payment_status_next_query_at | status, next_query_at | 普通 | **扫描**：沙箱支付结果补查（`status = 'PENDING' AND next_query_at <= now`，再关联订单未到期，REQ-046 规则 3） |

约束与备注：CHECK `ck_pay_payment_channel`、`ck_pay_payment_status`、`ck_pay_payment_amount`（`> 0`）、`ck_pay_payment_paid`（已支付时 `paid_at`、`channel_trade_no` 非空）、`ck_pay_payment_invalid`（已失效时 `invalid_at` 非空）。「一个订单同一时刻最多一个有效（`PENDING`）支付单」在订单锁内由应用保证（发起新支付单前把旧的置 `INVALID`），数据库无法用单表唯一约束表达（状态在支付单、关联在 4.36）。

### 4.36 `pay_payment_order`（支付单关联订单 · payment）
| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| payment_id | BIGINT | 否 | — | UK | 支付单 |
| order_id | BIGINT | 否 | — | UK、IDX | 订单 |
| amount | DECIMAL(12,2) | 否 | — | | 该订单的应付金额（快照） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_pay_payment_order_payment_id_order_id | payment_id, order_id | 唯一 | 支付单 → 订单（通知处理按 ID 升序锁订单） |
| idx_pay_payment_order_order_id | order_id | 普通 | 订单 → 支付单（找有效支付单并置失效；订单详情的异常款项退回） |

约束与备注：CHECK `ck_pay_payment_order_amount`（`> 0`）。

### 4.37 `pay_notify`（支付通知与到账流水 · payment，只追加）
说明：每条验签通过的支付成功通知（含模拟支付、主动查询到的结果）一行；`APPLIED` 行即「支付流水」（REQ-028-AC4）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| channel | VARCHAR(32) | 否 | — | UK | 5.10 |
| channel_trade_no | VARCHAR(64) | 否 | — | UK | 渠道交易号；模拟渠道按支付单确定性生成（同一支付单重复模拟成功即重复通知） |
| pay_no | VARCHAR(20) | 否 | — | | 通知中的商户订单号（原文） |
| payment_id | BIGINT | 是 | NULL | IDX | 解析到的支付单；商户订单号不存在时为 NULL |
| amount | DECIMAL(12,2) | 否 | — | | 到账金额 |
| channel_paid_at | DATETIME | 是 | NULL | | 渠道给出的支付时刻 |
| handle_result | VARCHAR(32) | 否 | — | | 5.10：`APPLIED` / `RETURN_BACK`（重复通知不落库，见约束与备注） |
| payload | JSON | 是 | NULL | | 验签后的通知参数（去掉签名字段，不含密钥） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_pay_notify_channel_channel_trade_no | channel, channel_trade_no | 唯一 | 承载「同一笔到账只处理一次」：重复通知插入冲突即按重复处理（REQ-028 规则 7） |
| idx_pay_notify_payment_id | payment_id | 普通 | 支付单的支付流水（订单详情、退款按原渠道） |

约束与备注：CHECK `ck_pay_notify_channel`、`ck_pay_notify_handle_result`、`ck_pay_notify_amount`（`> 0`）。**处理流程**（TL-A04，与 architecture.md 5.1、api/payment.md 6.1 一致）：验签 → 无锁读 `pay_payment` 与 `pay_payment_order` 取订单 ID → 事务内按全局加锁顺序锁订单（ID 升序）→ 锁支付单 → **查重**（`channel + channel_trade_no` 已有行即为重复通知：不插入、只记 INFO 日志并返回成功应答）→ 判定 → 按判定结果插入一行（`APPLIED` 或 `RETURN_BACK`）。唯一索引兜底极端并发：插入冲突时回滚并按重复通知处理。因此 `handle_result` 只有两个值，本表只追加。

### 4.38 `pay_return_back`（异常款项退回单 · payment）
说明：不应入账的到账全额原路退回（REQ-028 规则 6，4.2.9）。关联订单经支付单的 `pay_payment_order` 推得，不另存。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| return_no | VARCHAR(20) | 否 | — | UK | 退回单号 `TH…` |
| payment_id | BIGINT | 否 | — | IDX | 原支付单（退回走其渠道） |
| notify_id | BIGINT | 否 | — | UK | 引起退回的到账通知 |
| reason | VARCHAR(32) | 否 | — | | 5.10 |
| amount | DECIMAL(12,2) | 否 | — | | 退回金额 = 该笔到账全额 |
| status | VARCHAR(32) | 否 | 'RETURNING' | IDX | 5.10 |
| returned_at | DATETIME | 是 | NULL | | 退回成功时刻 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_pay_return_back_return_no | return_no | 唯一 | 按退回单号查询；编号兜底 |
| uk_pay_return_back_notify_id | notify_id | 唯一 | 承载「一笔到账最多一张退回单」（重复处理幂等） |
| idx_pay_return_back_payment_id | payment_id | 普通 | 订单详情的退回状态（订单 → 支付单 → 退回单） |
| idx_pay_return_back_status_updated_at | status, updated_at | 普通 | 运营「退款异常」列表（`FAILED`）；**扫描**：退款补偿（`RETURNING` 且没有处理中的退款请求） |

约束与备注：CHECK `ck_pay_return_back_reason`、`ck_pay_return_back_status`、`ck_pay_return_back_amount`（`> 0`）、`ck_pay_return_back_returned`（已退回时 `returned_at` 非空）。渠道退款单号见成功的 `pay_refund` 行，不在本表重复存放。不计入平台代收、不影响结算（REQ-028 规则 14）。

### 4.39 `pay_refund`（原路退款请求 · payment）
说明：售后退款与异常款项退回的**每一次发起**一行（首次由系统、重试由运营）；业务单据状态以售后单 / 退回单为准。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| biz_type | VARCHAR(32) | 否 | — | UK | 5.10：`AFTERSALE` / `RETURN_BACK` |
| biz_id | BIGINT | 否 | — | UK | 售后单 ID / 退回单 ID |
| attempt_no | INT | 否 | — | UK | 同一单据的第几次发起，从 1 起（重试次数 = 行数 − 1） |
| payment_id | BIGINT | 否 | — | IDX | 原支付单 |
| channel | VARCHAR(32) | 否 | — | | 退款渠道 = 原支付单渠道快照（关闭沙箱后仍走沙箱，REQ-046 规则 6） |
| amount | DECIMAL(12,2) | 否 | — | | 退款金额 |
| status | VARCHAR(32) | 否 | 'PROCESSING' | IDX | 5.10 |
| channel_refund_no | VARCHAR(20) | 否 | — | IDX | 退款请求号即渠道退款单号 `TK…`：**插入首次请求时生成**，同一单据的重试沿用首次的号；模拟渠道与沙箱都以 TK 作为幂等键（TL-A07，第 6 节） |
| failure_reason | VARCHAR(255) | 是 | NULL | | 失败原因（渠道返回，运营列表展示） |
| initiator_type | VARCHAR(32) | 否 | — | | 5.10：`SYSTEM` / `OPS` |
| initiator_ops_id | BIGINT | 是 | NULL | | 重新发起的运营账号（不建索引，4.0 第 7 条例外 a）；接口字段 `operator_id` |
| next_check_at | DATETIME | 是 | NULL | IDX | 补偿检查时刻：发起时 = 当时 + 1 分钟；每次补偿后顺延；完成后置 NULL |
| completed_at | DATETIME | 是 | NULL | | 成功或失败的时刻 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_pay_refund_biz_type_biz_id_attempt_no | biz_type, biz_id, attempt_no | 唯一 | 单据的退款记录列表（三端退款记录、首次失败时间与重试次数）；防止同一单据并发重复发起 |
| idx_pay_refund_payment_id | payment_id | 普通 | 支付单 → 退款（逻辑外键） |
| idx_pay_refund_status_next_check_at | status, next_check_at | 普通 | **扫描**：退款补偿（`status = 'PROCESSING' AND next_check_at <= now`，重发事件或主动查询退款结果） |
| idx_pay_refund_channel_refund_no | channel_refund_no | 普通 | 按退款单号查询（三端「退款单号」、渠道对账） |

约束与备注：
- CHECK：`ck_pay_refund_biz_type`、`ck_pay_refund_channel`、`ck_pay_refund_status`、`ck_pay_refund_initiator_type`、`ck_pay_refund_amount`（`> 0`）、`ck_pay_refund_attempt_no`（`>= 1`）、`ck_pay_refund_ops`（`OPS` 发起时 `initiator_ops_id` 非空）、`ck_pay_refund_succeeded`（成功时 `channel_refund_no`、`completed_at` 非空）。
- 退款消费者只处理 `PROCESSING` 行，结果用条件更新 `WHERE id = ? AND status = 'PROCESSING'` 落库（3.9.2 消费幂等）。
- **`channel_refund_no` 不建唯一索引**：重试沿用首次的退款请求号（模拟与沙箱相同），同一单据的多行共享一个 TK；唯一性由发号器保证（第 6 节），数据库层的防重落在 `(biz_type, biz_id, attempt_no)`。
- api/payment.md 提出的补偿索引 `(status, requested_at)` 以本表 `(status, next_check_at)` 实现：发起时刻即 `created_at`，`next_check_at` 避免同一请求每 5 秒被重复查询。

### 4.40 `ful_shipment`（发货记录 · fulfillment）
说明：一个订单一个运单（REQ-031 规则 5）；`created_at` 即首次发货时刻（与 `trd_order.shipped_at` 相同，以订单为准）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| order_id | BIGINT | 否 | — | UK | 订单 |
| express_company | VARCHAR(32) | 否 | — | | 快递公司编码（5.1） |
| express_company_name | VARCHAR(20) | 是 | NULL | | 选「其他」时填写的名称 |
| tracking_no | VARCHAR(30) | 否 | — | | 运单号 6–30 位字母或数字 |
| trace_batch | INT | 否 | 1 | | 当前轨迹批次；修改运单号后 +1 并重新生成轨迹（REQ-032 规则 4） |
| last_modified_at | DATETIME | 是 | NULL | | 最近一次修改物流信息的时刻 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_ful_shipment_order_id | order_id | 唯一 | 订单详情的物流信息；承载「一个订单一个运单」与重复发货防护 |

约束与备注：CHECK `ck_ful_shipment_express_company`、`ck_ful_shipment_other_name`（`OTHER` 时名称非空）、`ck_ful_shipment_trace_batch`（`>= 1`）。修改物流留痕写 `sys_operation_log`（`SHIPMENT_UPDATE`，修改前后的快递公司与运单号），不重置 P-02（REQ-031 规则 6）。

### 4.41 `ful_trace`（物流轨迹节点 · fulfillment，只追加）
说明：模拟物流在发货时按节点间隔预生成 5 个节点（计划时刻），查询只返回 `occurred_at <= now` 的节点（architecture.md 3.4）；接入真实服务后作为缓存。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| shipment_id | BIGINT | 否 | — | UK | 发货记录 |
| batch_no | INT | 否 | — | UK | 轨迹批次（对应 `ful_shipment.trace_batch`） |
| node | VARCHAR(32) | 否 | — | UK | 节点编码（5.11） |
| description | VARCHAR(100) | 否 | — | | 节点描述 |
| occurred_at | DATETIME | 否 | — | | 节点时刻（模拟时为计划时刻） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_ful_trace_shipment_id_batch_no_node | shipment_id, batch_no, node | 唯一 | 当前批次轨迹：`shipment_id = ? AND batch_no = ? AND occurred_at <= now` 倒序（≤ 5 行，内存排序）；生成幂等 |

约束与备注：CHECK `ck_ful_trace_node`。旧批次保留不删。「已签收」节点不改变订单状态（REQ-032 规则 3）。

### 4.42 `as_aftersale`（售后单 · aftersale）
说明：每次申请（含被拒绝后修改重新申请）一张；退款请求见 4.39（`biz_type = 'AFTERSALE'`）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| aftersale_no | VARCHAR(20) | 否 | — | UK | 售后单号 `SH…` |
| order_id | BIGINT | 否 | — | IDX | 订单 |
| order_item_id | BIGINT | 否 | — | IDX | 订单商品 |
| buyer_id | BIGINT | 否 | — | IDX | 买家（订单的冗余，不变） |
| shop_id | BIGINT | 否 | — | IDX | 店铺（订单的冗余，不变） |
| aftersale_type | VARCHAR(32) | 否 | — | | 5.12 |
| reason | VARCHAR(32) | 否 | — | | 5.12；可选范围由原因矩阵纯函数决定，不入库（CHG-002 要点 1-1） |
| is_before_shipment | TINYINT(1) | 否 | 0 | | 受理时订单为「待发货」即 1；只能全额、P-04 到期自动同意、退款后回补库存都按此标记执行，**不从原因推断**（CHG-002 要点 1-4） |
| refund_qty | INT | 是 | NULL | | 退款件数：发货前退款必填（孤品 1，标准品 1 到「购买件数 − 已退款件数」）；发货后为 NULL |
| refund_amount | DECIMAL(12,2) | 否 | — | | 申请退款金额：发货前 = 单价 × 件数（系统计算）；发货后 0.01 至「商品实付 − 已退款」 |
| description | VARCHAR(500) | 是 | NULL | | 说明 ≤ 500 字 |
| evidence_file_ids | JSON | 是 | NULL | | 凭证图片 ID 数组 ≤ 6（`AFTERSALE_EVIDENCE`） |
| status | VARCHAR(32) | 否 | 'PENDING_MERCHANT' | IDX | 5.12 |
| active_order_item_id | BIGINT | 是 | （生成） | GEN、UK | `CASE WHEN status IN (进行中 5 个状态) THEN order_item_id END` |
| handle_deadline | DATETIME | 否 | — | IDX | 商家处理截止 = 提交时刻 + P-04 |
| is_handle_reminded | TINYINT(1) | 否 | 0 | | 是否已发「截止前 12 小时」提醒 |
| agreed_at | DATETIME | 是 | NULL | | 同意时刻（商家或系统自动） |
| return_deadline | DATETIME | 是 | NULL | IDX | 买家寄回截止 = 同意时刻 + P-05（退货退款） |
| return_receiver_name | VARCHAR(20) | 是 | NULL | | 退货地址快照：收货人 |
| return_receiver_phone | CHAR(11) | 是 | NULL | | 退货地址快照：手机号 |
| return_province | VARCHAR(30) | 是 | NULL | | 退货地址快照：省 |
| return_city | VARCHAR(30) | 是 | NULL | | 退货地址快照：市 |
| return_district | VARCHAR(30) | 是 | NULL | | 退货地址快照：区县 |
| return_detail | VARCHAR(100) | 是 | NULL | | 退货地址快照：详细地址 |
| return_express_company | VARCHAR(32) | 是 | NULL | | 退货快递公司编码（5.1） |
| return_express_company_name | VARCHAR(20) | 是 | NULL | | 选「其他」时的名称 |
| return_tracking_no | VARCHAR(30) | 是 | NULL | | 退货运单号 |
| return_shipped_at | DATETIME | 是 | NULL | | 买家填写退货物流的时刻 |
| receive_deadline | DATETIME | 是 | NULL | IDX | 商家收货截止 = 寄回时刻 + P-06 |
| received_at | DATETIME | 是 | NULL | | 商家确认收到退货时刻（含系统自动确认） |
| reject_type | VARCHAR(32) | 是 | NULL | | 5.12 拒绝类型 |
| reject_reason | VARCHAR(500) | 是 | NULL | | 拒绝理由 5–500 字 |
| reject_evidence_file_ids | JSON | 是 | NULL | | 拒绝 / 验货凭证（`REJECT_EVIDENCE`；验货不通过 ≥ 1 张） |
| rejected_at | DATETIME | 是 | NULL | | 拒绝时刻 |
| original_aftersale_id | BIGINT | 是 | NULL | IDX | 「修改后重新申请」时的原售后单 |
| cancelled_at | DATETIME | 是 | NULL | | 买家撤销时刻 |
| closed_at | DATETIME | 是 | NULL | | 超时关闭时刻 |
| refunded_at | DATETIME | 是 | NULL | | 退款成功时刻 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_as_aftersale_aftersale_no | aftersale_no | 唯一 | 按售后单号查询；编号兜底 |
| uk_as_aftersale_active_order_item_id | active_order_item_id | 唯一 | 承载「每个订单商品同一时刻最多 1 个进行中售后」（REQ-034 规则 6），并发申请时第二个插入失败 |
| idx_as_aftersale_order_item_id | order_item_id | 普通 | P-17 计数（`COUNT(*) WHERE order_item_id = ?`，含已撤销、已拒绝） |
| idx_as_aftersale_order_id_status | order_id, status | 普通 | 订单详情的售后记录；「订单是否有进行中售后」（禁止发货、暂停自动确认、阻止转可结算） |
| idx_as_aftersale_buyer_id_created_at | buyer_id, created_at | 普通 | 买家「售后」页签按申请时间倒序 |
| idx_as_aftersale_shop_id_status_created_at | shop_id, status, created_at | 普通 | 商家售后列表（按状态、时间筛选）；监管按店铺筛选 |
| idx_as_aftersale_status_handle_deadline | status, handle_deadline | 普通 | **扫描**：售后自动同意（`status = 'PENDING_MERCHANT' AND handle_deadline <= now`）；截止前 12 小时提醒（`handle_deadline <= now + 12 小时 AND is_handle_reminded = 0`）；退款补偿（`status = 'REFUNDING'` 前缀） |
| idx_as_aftersale_status_return_deadline | status, return_deadline | 普通 | **扫描**：退货寄回超时关闭（`status = 'PENDING_RETURN' AND return_deadline <= now`） |
| idx_as_aftersale_status_receive_deadline | status, receive_deadline | 普通 | **扫描**：商家收货超时自动确认（`status = 'PENDING_RECEIPT' AND receive_deadline <= now`） |
| idx_as_aftersale_original_aftersale_id | original_aftersale_id | 普通 | 原单 → 重新申请（逻辑外键） |

约束与备注：
- CHECK：`ck_as_aftersale_type`、`ck_as_aftersale_reason`、`ck_as_aftersale_status`、`ck_as_aftersale_return_express_company`、`ck_as_aftersale_reject_type`；**`ck_as_aftersale_before_shipment`**（1.5 示例不变量）：`(is_before_shipment = 1 AND aftersale_type = 'REFUND_ONLY' AND refund_qty >= 1) OR (is_before_shipment = 0 AND refund_qty IS NULL)`；`ck_as_aftersale_refund_amount`（`> 0`）；`ck_as_aftersale_pending_return`（待买家退货时寄回截止与退货地址非空）；`ck_as_aftersale_pending_receipt`（待商家收货时退货运单与收货截止非空）；`ck_as_aftersale_rejected`（已拒绝时拒绝类型、理由、时刻非空）；`ck_as_aftersale_return_other`（退货快递为 `OTHER` 时名称非空）。
- **P-17 不冗余计数**（1.5 第 3 条、CHG-002 要点 1-4）：申请事务先锁订单，再 `COUNT(*)`；任何校验不通过都不插入行，自然「不计入」。
- **反范式**：`buyer_id`、`shop_id` 复制自订单（不会变化），用于归属条件与列表索引，避免每次关联订单；退货地址在同意时快照（4.10）。
- 退款成功联动（architecture.md 5.4）在同一事务内：本行 → `REFUNDED`；`trd_order_item.refunded_amount += refund_amount`，发货前退款再 `refunded_qty += refund_qty`；按 `is_before_shipment` 回补库存或改孤品状态；冲减结算（4.44）。
- 3 个截止列都在计时开始时按当时参数写入，参数修改不影响已写入的值（REQ-038 规则 2）。

### 4.43 `stl_record`（结算记录 · settlement）
说明：订单完成时在同一事务生成，一个订单一条（REQ-036）；`created_at` = 订单完成时刻（ux-spec 5.7.9）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| record_no | VARCHAR(20) | 否 | — | UK | 结算记录号 `JS…`（时刻 = 订单完成时刻） |
| order_id | BIGINT | 否 | — | UK | 订单 |
| shop_id | BIGINT | 否 | — | IDX | 店铺（订单的冗余） |
| paid_amount | DECIMAL(12,2) | 否 | — | | 订单实付快照 |
| completion_refunded_amount | DECIMAL(12,2) | 否 | 0.00 | | 确认收货时已退款金额（发货前退款等） |
| settle_base_amount | DECIMAL(12,2) | 否 | — | | 结算基数：生成时 = 实付 − 完成时已退款；冲减后为当前值 |
| commission_rate | DECIMAL(5,2) | 否 | — | | 佣金比例（订单支付成功时的快照） |
| commission_amount | DECIMAL(12,2) | 否 | — | | 佣金 = 基数 × 比例 ÷ 100，HALF_UP 到分 |
| merchant_amount | DECIMAL(12,2) | 否 | — | | 商家应得 = 基数 − 佣金 |
| status | VARCHAR(32) | 否 | 'PENDING' | IDX | 5.13 |
| settleable_at | DATETIME | 否 | — | IDX | 预计可结算时刻 = 订单 `aftersale_deadline`（完成时刻 + 完成时的 P-03） |
| made_settleable_at | DATETIME | 是 | NULL | | 实际转为可结算的时刻 |
| batch_id | BIGINT | 是 | NULL | IDX | 结算批次 |
| settled_at | DATETIME | 是 | NULL | | 结算时刻 |
| cancelled_at | DATETIME | 是 | NULL | | 冲减为 0 转已取消的时刻 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_stl_record_record_no | record_no | 唯一 | 按记录号查询；编号兜底 |
| uk_stl_record_order_id | order_id | 唯一 | 承载「一个订单只生成一条」，手动与自动确认并发时第二次插入失败（REQ-036-AC3） |
| idx_stl_record_shop_id_status_created_at | shop_id, status, created_at | 普通 | 商家台账（本店，按状态汇总）；运营台账按店铺 / 状态 / 生成时间筛选与 `SUM` 汇总；按店铺批量结算取可结算记录 |
| idx_stl_record_status_settleable_at | status, settleable_at | 普通 | **扫描**：转可结算（`status = 'PENDING' AND settleable_at <= now`，再判订单无进行中售后，REQ-037 规则 2） |
| idx_stl_record_batch_id | batch_id | 普通 | 批次明细 |
| idx_stl_record_created_at | created_at | 普通 | 运营台账不选店铺时按生成时间范围筛选与汇总 |

约束与备注：
- CHECK：`ck_stl_record_status`、`ck_stl_record_rate`（0–30）；`ck_stl_record_amounts`（`paid_amount > 0`；`0 <= completion_refunded_amount <= paid_amount`；`0 <= settle_base_amount <= paid_amount − completion_refunded_amount`；佣金、应得 `>= 0`；`commission_amount + merchant_amount = settle_base_amount`）；`ck_stl_record_settled`（已结算时批次与时刻非空）；`ck_stl_record_cancelled`（已取消时基数为 0 且时刻非空）。
- **反范式（金额与比例快照）**：实付、比例、基数、佣金、应得都落库，理由是台账要求「之后的修改不影响已有记录」且「任意筛选下汇总 = 明细之和」（REQ-036 规则 6、NFR-015），汇总一律对这些列 `SUM`。`settleable_at` 复制自订单售后截止，作为扫描列。
- 冲减只在 `PENDING` 时发生（可结算后不会再有退款，4.2.4），每次冲减写一条 `stl_adjustment`。

### 4.44 `stl_adjustment`（结算调整明细 · settlement，只追加）
| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| record_id | BIGINT | 否 | — | IDX | 结算记录 |
| aftersale_id | BIGINT | 否 | — | UK | 关联售后单 |
| refund_amount | DECIMAL(12,2) | 否 | — | | 退款金额 |
| before_base_amount | DECIMAL(12,2) | 否 | — | | 调整前结算基数 |
| after_base_amount | DECIMAL(12,2) | 否 | — | | 调整后结算基数 |
| before_commission_amount | DECIMAL(12,2) | 否 | — | | 调整前佣金 |
| after_commission_amount | DECIMAL(12,2) | 否 | — | | 调整后佣金 |
| before_merchant_amount | DECIMAL(12,2) | 否 | — | | 调整前商家应得 |
| after_merchant_amount | DECIMAL(12,2) | 否 | — | | 调整后商家应得 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| idx_stl_adjustment_record_id | record_id | 普通 | 记录详情的调整明细 |
| uk_stl_adjustment_aftersale_id | aftersale_id | 唯一 | 承载「一张售后单的退款只冲减一次」（退款结果重复处理幂等） |

约束与备注：CHECK `ck_stl_adjustment_amounts`（`refund_amount > 0`；`after_base_amount = before_base_amount − refund_amount >= 0`；前后各自 `佣金 + 应得 = 基数`）。`created_at` 即调整时间。

### 4.45 `stl_batch`（结算批次 · settlement）
说明：一次执行结算按店铺各生成一个批次（REQ-037 规则 4）；演示期未实际打款（页面固定标注）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| batch_no | VARCHAR(20) | 否 | — | UK | 批次号 `PC…` |
| shop_id | BIGINT | 否 | — | IDX | 店铺 |
| record_count | INT | 否 | — | | 笔数 |
| merchant_amount | DECIMAL(12,2) | 否 | — | | 商家应得合计 |
| operator_ops_id | BIGINT | 否 | — | | 执行人（运营账号；不建索引，4.0 第 7 条例外 a） |
| executed_at | DATETIME | 否 | — | | 执行时刻 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_stl_batch_batch_no | batch_no | 唯一 | 按批次号查询；编号兜底 |
| idx_stl_batch_shop_id_executed_at | shop_id, executed_at | 普通 | 商家 / 运营查看店铺的批次列表 |

约束与备注：CHECK `ck_stl_batch_record_count`（`>= 1`）、`ck_stl_batch_amount`（`>= 0`）。**反范式**：笔数与合计可由记录求和，保留理由是批次是执行时的结算凭证快照（记录结算后不可再变，两者恒等）。执行：同一事务内对所选记录条件更新 `WHERE status = 'SETTLEABLE'`，以实际影响的记录生成批次；店铺冻结时拒绝（REQ-042 规则 2f）；两名运营并发时后者影响 0 行（REQ-037 异常表）。

### 4.46 `msg_notice`（站内消息 · message）
说明：由 RabbitMQ 通知消费者按事务外发表事件生成（architecture.md 3.9）；保留 90 天（REQ-043 规则 2）。字段按 api/message.md MQ-01。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| event_id | CHAR(36) | 否 | — | UK | 来源事件 ID（`sys_outbox_event.event_id`，UUID） |
| receiver_type | VARCHAR(32) | 否 | — | UK、IDX | 5.14：`BUYER` / `MERCHANT` |
| receiver_id | BIGINT | 否 | — | UK、IDX | `BUYER` → `acc_buyer.id`；`MERCHANT` → `acc_merchant.id`（含申请人） |
| event_type | VARCHAR(32) | 否 | — | | 站内消息事件编码（5.14） |
| title | VARCHAR(50) | 否 | — | | 标题（按 api/message.md 模板渲染） |
| content | VARCHAR(1000) | 否 | — | | 正文（含违规下架 / 冻结原因，原因最长 500 字） |
| target_type | VARCHAR(32) | 是 | NULL | | 跳转目标类型（5.14） |
| target_ref | VARCHAR(20) | 是 | NULL | | 跳转目标标识：订单号 / 售后单号 / 结算记录号或数字 ID |
| occurred_at | DATETIME | 否 | — | IDX | 事件发生时刻（列表排序与展示；与插入时刻可能因投递延迟不同） |
| read_at | DATETIME | 是 | NULL | IDX | 已读时刻；NULL = 未读 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_msg_notice_event_id_receiver_type_receiver_id | event_id, receiver_type, receiver_id | 唯一 | **消费幂等**：重复投递插入冲突即忽略（architecture.md 3.9.2） |
| idx_msg_notice_receiver_type_receiver_id_occurred_at | receiver_type, receiver_id, occurred_at | 普通 | 消息中心列表按事件时间倒序 |
| idx_msg_notice_receiver_type_receiver_id_read_at | receiver_type, receiver_id, read_at | 普通 | 未读数（`read_at IS NULL`，角标 99+）；「全部已读」批量更新 |
| idx_msg_notice_created_at | created_at | 普通 | 每日清理 90 天前的消息 |

约束与备注：CHECK `ck_msg_notice_receiver_type`、`ck_msg_notice_event_type`（5.14 的 22 个编码）、`ck_msg_notice_target_type`。只用于桌面通知的事件（`order.pay_reminder`）不生成本表记录（5.19）。运营后台没有站内消息。

### 4.47 `sys_param`（业务参数 · system）
说明：只存运营可改的业务参数（5.16）：P-01～P-06、P-08、P-09 共 8 行；P-07 随 P-03，P-10～P-18 为技术配置（`application-*.yml`）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| code | VARCHAR(8) | 否 | — | UK | 参数编码（`P-01`…） |
| name | VARCHAR(30) | 否 | — | | 参数名称（如「支付时限」） |
| param_value | DECIMAL(12,2) | 否 | — | | 当前值（时长类以分钟计，P-08 为百分数，P-09 为笔数） |
| unit | VARCHAR(8) | 否 | — | | 单位：分钟 / % / 笔 |
| min_value | DECIMAL(12,2) | 否 | — | | 可调下限 |
| max_value | DECIMAL(12,2) | 否 | — | | 可调上限 |
| value_scale | TINYINT | 否 | 0 | | 允许的小数位（P-08 为 2，其余 0） |
| is_ops_editable | TINYINT(1) | 否 | 0 | | 运营可否修改（Sprint 3 起为 1） |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_sys_param_code | code | 唯一 | 按编码读参数（Redis 缓存未命中时）；参数配置页 |

约束与备注：CHECK `ck_sys_param_range`（`min_value <= param_value AND param_value <= max_value`）、`ck_sys_param_scale`（`value_scale IN (0, 2)`）。修改历史写 `sys_operation_log`（`PARAM_UPDATE`，`target_type = 'PARAM'`，`target_id = sys_param.id`，前后值 JSON 含参数编码，REQ-038 规则 3）。修改只影响之后新开始的计时：截止时刻在计时开始时写入业务表（1.4）。**测试环境例外**（V1.7，设计澄清（T-009 开发））：test profile 的 API-398 不受可调范围限制，值越界时同一 `UPDATE` 内把 `min_value` / `max_value` 放宽到包含该值以满足 `ck_sys_param_range`，不写操作日志；API-397 重置随 base 种子恢复原范围。

### 4.48 `sys_operation_log`（操作日志 · system，只追加）
说明：关键操作留痕（NFR-014），在对象详情页「操作记录」区块展示（ux-spec 6.17）；保留 ≥ 180 天，首期不清理。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| operator_type | VARCHAR(32) | 否 | — | | 5.1：`BUYER` / `MERCHANT` / `OPS` / `SYSTEM` |
| operator_id | BIGINT | 是 | NULL | | 操作人账号 ID；`SYSTEM` 为 NULL |
| operator_name | VARCHAR(50) | 否 | — | | 按 ux-spec 6.17 渲染后的展示名快照：「买家（砚友0001）」「申请人（歙韵堂）」「墨石斋」「运营管理员（admin）」「系统」。最长 39 字（「运营管理员（」6 + 账号 32 + 「）」1；买家 19、申请人 25、商家 20），不会截断；`Operator` 构造时仍按码点校验 ≤ 50（防御，超长即 `IllegalArgumentException`）。**写入只经 `Operator` 静态工厂与 `OperationLogWriter`**，`OperationLog.setOperatorName` 只允许 `OperationLogService` 调用（ArchUnit，coding-standards.md V1.11 7.1「操作日志」）——取回规则依赖这一点。**取回名称本身**（`OperationRecord.operator_name`，V1.7 设计澄清（T-009 开发））：`BUYER` / `OPS` 去掉**恰好一层**固定前缀「买家（」/「运营管理员（」与末尾「）」（写入时必定带这一层，名称中含同样字样也不影响）；`MERCHANT` 仅当 `action` 为 `APPLICATION_SUBMIT` / `APPLICATION_WITHDRAW` 时去掉一层「申请人（…）」，其余原样即店铺名；`SYSTEM` 为空。不按名称文字猜测身份，因此不单独加名称列 |
| action | VARCHAR(48) | 否 | — | | 动作编码（5.17） |
| target_type | VARCHAR(32) | 否 | — | IDX | 对象类型（5.17） |
| target_id | BIGINT | 否 | — | IDX | 对象 ID（各对象表的 `id`；参数为 `sys_param.id`） |
| reason | VARCHAR(500) | 是 | NULL | | 原因（驳回、下线、违规下架、冻结等） |
| before_value | JSON | 是 | NULL | | 修改前的值（如参数旧值、原快递公司与运单号） |
| after_value | JSON | 是 | NULL | | 修改后的值 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| idx_sys_operation_log_target_type_target_id_created_at | target_type, target_id, created_at | 普通 | 对象详情页「操作记录」按时间倒序；参数修改历史（`target_type = 'PARAM'`） |

约束与备注：CHECK `ck_sys_operation_log_operator_type`、`ck_sys_operation_log_target_type`、`ck_sys_operation_log_operator`（非 `SYSTEM` 时 `operator_id` 非空）。`action` 不加 CHECK：动作清单在接口分册陆续定稿，以 5.17 为登记处，一致性核对后如需可追加 CHECK。与业务操作同一事务写入；禁止物理删除（1.3）。

### 4.49 `sys_file`（文件 · system）
说明：上传文件的元数据；公开 / 私有分目录（ADR-011）。保存的文件已去除隐私信息（NFR-021，api/system.md 4.5）；本表不记录被去除的拍摄时间、位置、设备等内容，也不另存原始文件（V1.10）。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| storage_key | VARCHAR(255) | 否 | — | UK | 存储键（随机文件名，含公开 / 私有目录前缀） |
| visibility | VARCHAR(32) | 否 | — | | 5.15 |
| purpose | VARCHAR(32) | 否 | — | | 5.15 |
| mime_type | VARCHAR(64) | 否 | — | | 按文件头魔数识别的类型 |
| size_bytes | BIGINT | 否 | — | | 字节数，**保存后的文件**（去除隐私信息之后，V1.10） |
| width | INT | 是 | NULL | | 图片 / 视频宽（像素，按显示方向，V1.9；png 按图像数据之前的 eXIf 方向，V1.10） |
| height | INT | 是 | NULL | | 图片 / 视频高（同上） |
| duration_sec | INT | 是 | NULL | | 视频时长（秒） |
| sha256 | CHAR(64) | 否 | — | | 内容摘要（完整性校验），**保存后的文件**；与用户手中的原文件不同，不能用于与原文件比对（V1.10） |
| thumb_key | VARCHAR(255) | 是 | NULL | | 缩略图键前缀：400px / 800px 两张按 `{thumb_key}_400.jpg`、`{thumb_key}_800.jpg` 存放（JPEG，用户 2026-12-16 确认；api/system.md V1.8 4.4）；视频为 NULL |
| uploader_type | VARCHAR(32) | 否 | — | | `BUYER` / `MERCHANT` / `OPS` |
| uploader_id | BIGINT | 否 | — | | 上传者账号 ID（不建索引，4.0 第 7 条例外 a：只用于取文件后比对归属） |
| referenced_at | DATETIME | 是 | NULL | IDX | 首次被业务对象引用的时刻；NULL = 尚未引用 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_sys_file_storage_key | storage_key | 唯一 | 按存储键定位；存储键不重复 |
| idx_sys_file_referenced_at_created_at | referenced_at, created_at | 普通 | 每日清理：`referenced_at IS NULL AND created_at < now − 24 小时`（api.md 1.10） |

约束与备注：CHECK `ck_sys_file_visibility`、`ck_sys_file_purpose`、`ck_sys_file_uploader_type`、`ck_sys_file_size`（`> 0`）、`ck_sys_file_visibility_by_purpose`（6 种私有用途必须 `PRIVATE`，其余 `PUBLIC`，与 5.15 一致）。业务对象保存时在同一事务把所引用文件的 `referenced_at` 置为当时（只置一次，不回退）：被引用过的文件不再清理，订单快照中的主图因此始终可用。可见性可由用途推出，单独落列的理由是它决定存储目录与下载路径，CHECK 保证两者一致。

**存量**（V1.10，CHG-005）：不做迁移与清洗。演示图片（`public/demo/`）经扫描不含元数据。开发 / 测试环境若手工上传过真实照片：测试重置（API-397）只清表、不删磁盘文件，须手动清空存储目录中 `public/demo/` 以外的内容。

### 4.50 `sys_region`（行政区划 · system）
说明：中国大陆省 / 地 / 县三级（GB/T 2260 六位代码），种子数据；进程内缓存。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| code | CHAR(6) | 否 | — | UK | 行政区划代码 |
| name | VARCHAR(30) | 否 | — | | 名称 |
| parent_code | CHAR(6) | 是 | NULL | IDX | 上级代码；省级为 NULL |
| region_level | TINYINT | 否 | — | | 级别：1 省级、2 地级、3 县级 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_sys_region_code | code | 唯一 | 地址保存时校验代码 |
| idx_sys_region_parent_code | parent_code | 普通 | 三级联动选择：按上级取下级 |

约束与备注：CHECK `ck_sys_region_level`（`IN (1,2,3)`）、`ck_sys_region_parent`（省级无上级、其余有上级）。级别用数字而非枚举编码，是行政区划标准本身的层级。

### 4.51 `sys_outbox_event`（事务外发表 · system）
说明：业务事务内经 `EventPublisher` 插入，提交后由投递器发布到 RabbitMQ（ADR-015）；「已投递」7 天后清理，「待投递」不清理。

| 字段 | 类型 | 可空 | 默认 | 键 | 说明 |
|---|---|---|---|---|---|
| event_id | CHAR(36) | 否 | — | UK | 事件 ID（UUID），即消息信封的 `event_id` |
| event_type | VARCHAR(64) | 否 | — | | 事件类型 = 路由键（5.19） |
| aggregate_type | VARCHAR(32) | 否 | — | IDX | 聚合类型（5.19） |
| aggregate_id | BIGINT | 否 | — | IDX | 聚合 ID |
| payload | JSON | 否 | — | | 载荷（只放标识与渲染所需的少量快照，不放完整手机号与地址） |
| occurred_at | DATETIME | 否 | — | | 事件发生时刻（业务时钟） |
| status | VARCHAR(32) | 否 | 'PENDING' | IDX | 5.19：`PENDING` / `SENT` |
| attempt_count | INT | 否 | 0 | | 已尝试投递次数 |
| next_attempt_at | DATETIME | 否 | — | IDX | 下次尝试时刻：插入时 = 发生时刻；失败后指数退避（1 秒起，上限 5 分钟） |
| last_error | VARCHAR(500) | 是 | NULL | | 最近一次投递错误 |
| sent_at | DATETIME | 是 | NULL | IDX | 收到发布确认的时刻 |

索引：

| 索引名 | 字段 | 类型 | 服务的查询 |
|---|---|---|---|
| uk_sys_outbox_event_event_id | event_id | 唯一 | 事件 ID 唯一；按事件 ID 排查 |
| idx_sys_outbox_event_status_next_attempt_at | status, next_attempt_at | 普通 | **投递扫描**（每 1 秒）：`status = 'PENDING' AND next_attempt_at <= now ORDER BY next_attempt_at LIMIT 100 FOR UPDATE SKIP LOCKED`；健康详情的积压数与最早事件 |
| idx_sys_outbox_event_status_sent_at | status, sent_at | 普通 | 每日清理：`status = 'SENT' AND sent_at < now − 7 天` |
| idx_sys_outbox_event_aggregate_type_aggregate_id | aggregate_type, aggregate_id | 普通 | 按聚合排查事件（如某订单发过哪些事件） |

约束与备注：CHECK `ck_sys_outbox_event_event_type`（5.19 的 **22** 个类型；V1.5 补 `product.violation_lifted`、`shop.unfrozen`，由迁移 `V{yyyyMMddHHmm}__fix_sys_outbox_event_event_type_check.sql` 重建，T-007）、`ck_sys_outbox_event_aggregate_type`、`ck_sys_outbox_event_status`、`ck_sys_outbox_event_sent`（`SENT` 时 `sent_at` 非空）、`ck_sys_outbox_event_attempt_count`（`>= 0`）。标记已投递用条件更新 `WHERE id = ? AND status = 'PENDING'`，多实例重复发布只会造成至少一次投递（消费者幂等）。
- **取批事务隔离级别**（V1.6，CR-T-007 第 2 轮重点核对 2）：投递器取批（`… FOR UPDATE SKIP LOCKED` + 推后 `next_attempt_at` 租约）的短事务固定用 **READ COMMITTED**。原因：REPEATABLE READ 下对 `idx_sys_outbox_event_status_next_attempt_at` 的范围加锁读会加 next-key / 间隙锁，而推后租约要在同一索引的新位置插入条目（插入意向锁），多实例并发取批时互等对方的间隙锁而死锁；READ COMMITTED 不加间隙锁、不满足条件的行评估后即释放锁，加锁读读最新已提交版本，配合 `SKIP LOCKED` 与租约推后各实例取到的批仍互不相交。只作用于取批事务，`markSent` / `markFailed` 与业务事务保持默认 REPEATABLE READ；不得以统一隔离级别为由回退（coding-standards.md 5-15）。依赖 `binlog_format=ROW`（MySQL 8.4 默认）。这是本库唯一的范围 `FOR UPDATE`；4.52 的扫描任务按主键逐条加锁，不受影响。
- **目录与约束一致的守卫**（V1.5）：`EventType` 的每个值都必须能插入本表（集成测试，真实 MySQL 执行全部迁移后逐个插入），`EventAggregateType` 同理；新增事件类型时 5.19、`EventType`、本 CHECK（新迁移）三处同时改，守卫测试保证不漏。

### 4.52 扫描任务与索引对照（汇总）
architecture.md 3.5 的每个扫描任务都有「状态 + 截止列」复合索引。查询写法（TL-A02；V1.6 键集续批）：① **无锁**取到期 ID：`SELECT id, 截止列 … ORDER BY 截止列, id LIMIT 100`，续批追加 `AND (截止列 > ? OR (截止列 = ? AND id > ?))`（上一批末行；没有合适截止列的任务只按 `id` 排序、续批 `id > ?`，coding-standards.md 5-10）——下表各索引为「状态（+ 标志）+ 截止列」，InnoDB 二级索引叶子隐含主键，等值前缀下按 `截止列, id` 有序，**不需要新增索引**，也不产生额外排序；② 每个 ID 在**独立短事务**中 `SELECT … WHERE id = ? AND status = ? AND 截止列 <= ? FOR UPDATE SKIP LOCKED` 复核并加锁（取不到即被他人处理，跳过；需要锁订单时按全局加锁顺序）；③ 需要外部调用的（取消前向通道确认、退款、补查）在事务外调用，再开短事务复核落库。

| 任务（周期） | 查询条件 | 索引 |
|---|---|---|
| 支付超时取消（5 秒） | `trd_order.status = 'PENDING_PAYMENT' AND pay_deadline <= now` | `idx_trd_order_status_pay_deadline` |
| 待支付 5 分钟提醒（5 秒） | 同上状态，`pay_deadline <= now + 5 分钟 AND is_pay_reminded = 0` | `idx_trd_order_status_pay_deadline` |
| 监管连带取消补偿（5 秒，api/supervise.md SQ-01 如采纳） | 待支付订单中商品已违规下架或店铺已冻结 | `idx_trd_order_status_pay_deadline` 取待支付订单 + `idx_trd_order_item_order_id` |
| 自动确认收货（5 秒） | `trd_order.status = 'SHIPPED' AND auto_confirm_at <= now AND auto_confirm_paused_at IS NULL` | `idx_trd_order_status_auto_confirm_at` |
| 售后自动同意（5 秒） | `as_aftersale.status = 'PENDING_MERCHANT' AND handle_deadline <= now` | `idx_as_aftersale_status_handle_deadline` |
| 售后截止前 12 小时提醒（5 秒） | 同上状态，`handle_deadline <= now + 12 小时 AND is_handle_reminded = 0` | `idx_as_aftersale_status_handle_deadline` |
| 退货寄回超时关闭（5 秒） | `as_aftersale.status = 'PENDING_RETURN' AND return_deadline <= now` | `idx_as_aftersale_status_return_deadline` |
| 商家收货超时确认（5 秒） | `as_aftersale.status = 'PENDING_RECEIPT' AND receive_deadline <= now` | `idx_as_aftersale_status_receive_deadline` |
| 退款补偿（5 秒） | (1) `pay_refund.status = 'PROCESSING' AND next_check_at <= now`；(2) `as_aftersale.status = 'REFUNDING'` / `pay_return_back.status = 'RETURNING'` 且没有处理中的退款请求 | `idx_pay_refund_status_next_check_at`；`idx_as_aftersale_status_handle_deadline`（状态前缀）、`idx_pay_return_back_status_updated_at` + `uk_pay_refund_biz_type_biz_id_attempt_no` |
| 转可结算（5 秒） | `stl_record.status = 'PENDING' AND settleable_at <= now`，且订单无进行中售后 | `idx_stl_record_status_settleable_at` + `idx_as_aftersale_order_id_status` |
| 沙箱支付结果补查（5 秒） | `pay_payment.status = 'PENDING' AND next_query_at <= now`，订单未到期 | `idx_pay_payment_status_next_query_at` |
| 导购回答超时清理（5 秒） | `gd_message.status = 'STREAMING' AND created_at <= now − (P-13 + 30 秒)` | `idx_gd_message_status_created_at` |
| 监管连带取消补偿（5 秒） | `trd_order.status = 'PENDING_PAYMENT'` 且含违规下架商品或店铺已冻结（与 `prd_product` / `shop` 关联，量小） | `idx_trd_order_status_pay_deadline` |
| 「商家可能正忙」（5 秒） | `cs_conversation.is_busy_tipped = 0 AND first_unreplied_at <= now − 3 分钟`，商家在线 | `idx_cs_conversation_is_busy_tipped_first_unreplied_at` |
| 向量补偿（5 秒） | `kb_chunk.embedding_status = 'PENDING' AND updated_at <= now − 1 分钟` | `idx_kb_chunk_embedding_status_updated_at` |
| 事务外发表投递（1 秒） | `sys_outbox_event.status = 'PENDING' AND next_attempt_at <= now`；租约方式：短事务 `FOR UPDATE SKIP LOCKED` 取批并把 `next_attempt_at` 设为 now + 30 秒后提交，事务外发布，确认后条件更新 `status = 'SENT'`（TL-A06） | `idx_sys_outbox_event_status_next_attempt_at` |
| 数据保留清理（每日 03:00） | 导购：`gd_message.created_at`（按角色）、`gd_session.last_active_at` < 90 天，来源与反馈随回答删除；`msg_notice.created_at` < 90 天；`cs_message.created_at` < 180 天；`sys_outbox_event` 已投递 > 7 天；`acc_session.expires_at`、`acc_sms_code.created_at` < 7 天；`sys_file` 24 小时未引用 | `idx_gd_message_role_created_at`、`idx_gd_session_last_active_at`、`uk_gd_message_source_message_id_sort_no`、`uk_gd_feedback_message_id`、`idx_msg_notice_created_at`、`idx_cs_message_created_at`、`idx_sys_outbox_event_status_sent_at`、`idx_acc_session_expires_at`、`idx_acc_sms_code_created_at`、`idx_sys_file_referenced_at_created_at` |

清理任务分批删除（每批 ≤ 1000 行、逐批提交），避免长事务；禁删表（1.3）不在清理范围内。

---

## 5. 数据字典（统一枚举与状态字典）
> 状态编码与中文名与 PRD 4.2 状态图、ux-spec 5.7 完全一致。接口、前端、测试一律使用本节编码。

### 5.1 通用
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `acc_session.account_type`、`sys_operation_log.operator_type` 等 | `BUYER` | 买家 | 操作记录写法「买家（{昵称}）」 |
| 同上 | `MERCHANT` | 商家 | 审核通过前写「申请人（{申请的店铺名}）」，之后写「{店铺名}」 |
| 同上 | `OPS` | 运营 | 「运营管理员（{账号}）」 |
| 同上 | `SYSTEM` | 系统 | 只用于操作日志的操作人（定时与自动处理） |
| `acc_sms_code.purpose` | `BUYER_LOGIN` / `BUYER_PASSWORD` / `MERCHANT_LOGIN` / `MERCHANT_REGISTER` / `MERCHANT_PASSWORD` | 买家登录 / 买家设置或重置密码 / 商家登录 / 商家申请账号注册 / 商家重置密码 | P-10 当日次数按手机号合计 |
| `acc_session.login_method` | `SMS` / `PASSWORD` | 验证码登录 / 密码登录 | — |
| 快递公司（`ful_shipment.express_company`、`as_aftersale.return_express_company`） | `SF` / `JD` / `EMS` / `ZTO` / `YTO` / `YUNDA` / `STO` / `JT` / `OTHER` | 顺丰速运 / 京东物流 / 中国邮政 EMS / 中通 / 圆通 / 韵达 / 申通 / 极兔 / 其他 | 选 `OTHER` 时另存名称（REQ-031 规则 3） |

### 5.2 店铺与入驻
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `shop.status` | `OPEN` | 营业中 | 4.2.6 |
| | `FROZEN` | 已冻结 | 买家端显示「店铺暂停营业」；无终态 |
| `shop.cs_online_pref` | `ONLINE` / `OFFLINE` | 在线 / 离线 | 商家在工作台的切换；实际在线还要求工作台连接存在（architecture.md 3.7） |
| `shop_application.status` | `DRAFT` | 草稿 | 4.2.5；撤回后回到草稿（页面提示「申请已撤回」） |
| | `PENDING_REVIEW` | 待审核 | |
| | `APPROVED` | 已通过 | 终态，生成店铺 |
| | `REJECTED` | 已驳回 | 非终态，可修改后重新提交 |
| `shop_application.entity_type` | `INDIVIDUAL` / `INDIVIDUAL_BUSINESS` / `ENTERPRISE` | 个人 / 个体工商户 / 企业 | Q-10 |
| `shop_application.main_categories`（JSON 数组） | 同 5.3 `category` | — | 主营类目，多选 ≥ 1 |

### 5.3 商品
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `prd_product.product_type` | `UNIQUE` | 孤品 | 七天无理由固定「不支持」 |
| | `STANDARD` | 标准品 | 七天无理由固定「支持」 |
| `prd_product.category` | `INKSTONE` / `TEA_TRAY` / `ORNAMENT` | 砚台 / 石茶盘（茶海）/ 案头摆件 | 固定三类（A-22） |
| `prd_product.status` | `DRAFT` | 草稿 | 4.2.2 |
| | `ON_SALE` | 在售 | |
| | `LOCKED` | 已锁定 | 仅孤品；买家端显示「已被拍下」 |
| | `SOLD` | 已售出 | 仅孤品 |
| | `OFF_SHELF` | 已下架 | |
| | `VIOLATION_OFF` | 违规下架 | 运营操作，商家不能自行上架 |
| | `DELETED` | 已删除 | 终态，记录保留 |
| `prd_product.stone_type` | `DUAN` / `SHE` / `TAO` / `CHENGNI` / `WUJIN` / `OTHER` | 端石 / 歙石 / 洮河石 / 澄泥 / 乌金石 / 其他 | 砚台可选 DUAN、SHE、TAO、CHENGNI、OTHER；石茶盘可选 WUJIN、DUAN、SHE、OTHER；案头摆件不用此字段（填「石材名称」）；`OTHER` 时另存名称（≤ 10 字）。搜索筛选（REQ-006）使用同一编码 |
| `prd_product.drainage_type` | `STORAGE` / `DRAIN` / `NONE` | 储水式 / 排水式 / 无 | 仅石茶盘 |
| `prd_media.media_type` | `IMAGE` / `VIDEO` | 图片 / 视频 | 视频 0–1 个 |

### 5.4 文化档案
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `cul_archive_version.status` | `DRAFT` | 草稿 | 4.2.7 |
| | `PENDING_REVIEW` | 待审核 | 不可编辑，需先撤回 |
| | `APPROVED` | 已通过 | 即生效版本，同一商品最多 1 个 |
| | `REJECTED` | 已驳回 | 非终态 |
| | `EXPIRED` | 已失效 | 终态：新版本通过或商品删除 |
| | `OFFLINE` | 已下线 | 终态：运营下线 |
| | `VOIDED` | 已作废 | 终态：商家放弃或商品删除 |
| `cul_archive_version.failed_checkpoints`（JSON 数组） | `A_CONSISTENT` / `B_EVIDENCE` / `C_NO_EXAGGERATION` / `D_NO_ANTIQUE` / `E_NO_INSTRUCTION_OR_ADS` / `F_LEGAL` | 内容与实物图、类目属性一致 / 典故人物获奖附可核验依据 / 无夸大或投资性宣传 / 无暗示文物古董 / 无指令性文字推广联系方式外链 / 无违法违规 | 驳回时可勾选的不符要点（REQ-012 规则 3 a–f） |

### 5.5 通用知识条目
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `cul_knowledge_entry.status` | `DRAFT` | 草稿 | 4.2.8；只有草稿可删除（软删除） |
| | `PUBLISHED` | 已发布 | |
| | `OFFLINE` | 已下线 | 可重新发布 |
| `cul_knowledge_revision.status` | `DRAFT` | 草稿 / 修订稿 | 编辑已发布条目时生成，原内容继续生效 |
| | `PUBLISHED` | 当前发布 | 每条目最多 1 个 |
| | `SUPERSEDED` | 已被替换 | 新修订发布后，旧发布内容转此状态（来源追溯用） |
| `category`（条目与修订） | `ORIGIN` / `PIT` / `STONE_PATTERN` / `SHAPE` / `CARVING_THEME` / `CRAFT` / `TEA_TRAY_ORNAMENT` / `CARE` / `HISTORY` | 名砚与产地 / 坑口 / 石品花纹 / 形制 / 雕刻题材与寓意 / 制作工艺 / 石茶盘与摆件 / 使用与保养 / 历史与典故 | 固定 9 类，顺序即展示顺序（REQ-013） |
| `cul_knowledge_source.source_type` | `BOOK` / `PAPER` / `WEBSITE` / `MUSEUM` / `OTHER` | 书籍 / 论文 / 官方或机构网站 / 博物馆资料 / 其他 | — |

### 5.6 知识库与导购
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `kb_chunk.source_type`、`gd_message_source.source_type` | `ARCHIVE` | 商品文化档案 | 来源展示「[商品文化档案] 商品名称」 |
| | `ENTRY` | 平台知识库 | 来源展示「[平台知识库] 分类 · 条目标题」 |
| `kb_chunk.embedding_status` | `PENDING` / `READY` / `FAILED` | 待生成 / 已生成 / 生成失败 | 失败时只参与关键词检索 |
| `gd_session.owner_type` | `BUYER` / `GUEST` | 买家 / 游客 | 游客按游客键（浏览器会话）归属 |
| `gd_session.mode` | `AI` / `HUMAN` | AI 导购中 / 已转人工 | 人工期间 AI 不自动回复（REQ-022 规则 7） |
| 上下文类型（`gd_session.context_type`、`gd_message.context_type`） | `PRODUCT` / `SHOP` / `ORDER` / `KNOWLEDGE_ENTRY` | 商品 / 店铺 / 订单 / 知识条目 | 无上下文为 NULL（REQ-016 规则 3） |
| `gd_message.role` | `USER` / `ASSISTANT` / `DIVIDER` | 买家提问 / 导购回答 / 分隔提示 | 分隔提示如「已切换到：{名称}」「已转接 {店铺名} 客服」 |
| `gd_message.status` | `STREAMING` / `COMPLETED` / `STOPPED` / `FAILED` | 生成中 / 已完成 / 已停止 / 失败 | 只用于回答 |
| `gd_message.intent` | `PRODUCT_INQUIRY` / `CULTURE` / `RECOMMEND` / `ORDER_QUERY` / `TRANSFER` / `BOUNDARY` / `OUT_OF_SCOPE` | 商品咨询 / 文化讲解 / 推荐与送礼 / 订单与售后查询 / 转人工 / 边界类 / 无关问题 | 边界类细分（改价、鉴定估价、文物、隐私、不正当送礼、注入、辱骂、非中文）由导购接口包在 `guide.md` 定义子编码 |
| `gd_feedback.rating` | `USEFUL` / `USELESS` | 有用 / 没用 | 每条回答每个反馈人一次，可修改 |
| `gd_feedback.reason` | `INACCURATE` / `NOT_ANSWERED` / `UNTRUSTED_SOURCE` / `OTHER` | 内容不准确 / 没有回答我的问题 / 来源不可信 / 其他 | 只在「没用」时 |
| `gd_feedback.audit_result` | `VERIFIED` / `KB_FIXED` / `OTHER` | 核实无误 / 已修正知识库 / 其他 | 运营抽检处理结果 |
| `gd_llm_call.purpose` | `INTENT` / `ANSWER` / `EMBEDDING` | 意图识别 / 回答生成 / 向量生成 | 全部计入当月费用（P-18） |
| `gd_message.divider_type` | `CONTEXT_SWITCHED` / `CONTEXT_REMOVED` / `TRANSFERRED` / `RETURNED_TO_AI` | 已切换上下文 / 上下文已解除 / 已转接商家客服 / 已返回 AI 导购 | 只用于 `role = DIVIDER`（api/guide.md 1.2、6.2） |
| `gd_message.boundary_type` | `PRICE_CHANGE` / `APPRAISAL` / `INVESTMENT` / `ANTIQUE` / `PRIVACY` / `IMPROPER_GIFT` / `INJECTION` / `ABUSE` / `NON_CHINESE` | 改价优惠 / 鉴定估价 / 升值投资（D7）/ 古砚文物 / 他人隐私 / 不正当送礼 / 提示注入 / 辱骂骚扰 / 非中文 | 只在 `intent = BOUNDARY` 时记录，用于留痕与抽检（api/guide.md 6.6） |

### 5.7 客服
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `cs_message.sender_type` | `BUYER` / `MERCHANT` / `SYSTEM` | 买家 / 商家 / 系统 | 系统提示如「商家可能正忙…」「商家暂不在线，您的消息将作为留言…」 |
| `cs_message.msg_type` | `TEXT` / `IMAGE` / `PRODUCT_CARD` / `ORDER_CARD` / `AI_TRANSCRIPT` / `TIP` | 文字 / 图片 / 商品卡片 / 订单卡片 / AI 对话记录 / 系统提示 | `AI_TRANSCRIPT` 为转人工时附带的最近 P-15 轮记录快照（跨店回答已替换为「[其他店铺订单信息已隐藏]」） |
| `cs_message.tip_code` | `MERCHANT_OFFLINE` / `MERCHANT_BUSY` | 商家暂不在线（留言提示）/ 商家可能正忙 | 只用于 `msg_type = TIP`；文案由编码映射（api/cs.md 5.4）；`MERCHANT_BUSY` 只给买家看 |

### 5.8 购物车与确认订单
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `trd_checkout.source` | `BUY_NOW` / `CART` | 立即购买 / 购物车结算 | — |
| `trd_checkout.status` | `OPEN` / `SUBMITTED` | 未提交 / 已提交 | 已提交后重复提交直接返回已生成的订单（REQ-010 规则 6） |

### 5.9 订单
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `trd_order.status` | `PENDING_PAYMENT` | 待支付 | 4.2.1 |
| | `PENDING_SHIPMENT` | 待发货 | |
| | `SHIPPED` | 已发货 | |
| | `COMPLETED` | 已完成 | 售后期内仍可能转为已关闭 |
| | `CANCELLED` | 已取消 | 终态 |
| | `CLOSED` | 已关闭 | 终态：订单内全部商品退款成功 |
| `trd_order.complete_method` | `BUYER_CONFIRMED` / `AUTO_CONFIRMED` | 买家确认 / 系统自动确认 | REQ-033 |
| `trd_order.cancel_reason` | 见下表 | — | 订单为 `CANCELLED` 时必填（CHECK 兜底）；取消方由编码推出，不另设列（CHG-002 要点 2-1） |

**取消原因与三端展示**（ux-spec 5.7.1；库里只存编码，展示文字由前端映射）：

| 编码 | 触发 | 买家端 PG-020 / PG-021 | 商家端 / 运营端 | 操作记录操作人 | 迭代 |
|---|---|---|---|---|---|
| `BUYER_NOT_WANTED` | 买家取消 | 不想买了 | 买家取消 · 不想买了 | 买家（{昵称}） | 1A |
| `BUYER_WRONG_INFO` | 买家取消 | 信息填错了 | 买家取消 · 信息填错了 | 买家（{昵称}） | 1A |
| `BUYER_OTHER` | 买家取消 | 其他 | 买家取消 · 其他 | 买家（{昵称}） | 1A |
| `SYSTEM_PAY_TIMEOUT` | P-01 到期 | 超时未支付 | 系统取消 · 超时未支付 | 系统 | 1A |
| `SYSTEM_PRODUCT_VIOLATION` | 商品违规下架 | 商品已下架 | 系统取消 · 商品违规下架 | 系统 | S4 |
| `SYSTEM_SHOP_FROZEN` | 店铺冻结 | 商品已下架 | 系统取消 · 店铺冻结 | 系统 | S4 |

买家取消接口只接受前 3 个编码（服务端白名单，REQ-029-AC6 / AC7）；后 3 个只由系统内部调用传入。

### 5.10 支付、异常款项退回与退款
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `pay_payment.channel`、`pay_refund.channel` | `MOCK` | 模拟支付 | 收银台显示「模拟支付」 |
| | `ALIPAY_SANDBOX` | 支付宝（沙箱） | 显示「{机构名}（沙箱）」= 「支付宝（沙箱）」（Sprint 4） |
| `pay_payment.status` | `PENDING` | 待支付 | 即「有效支付单」；一个订单同一时刻最多一个（REQ-028 规则 12） |
| | `PAID` | 已支付 | |
| | `FAILED` | 支付失败 | 终态；重试生成新支付单 |
| | `INVALID` | 已失效 | 终态：被新支付单替代、订单取消、合并支付中某订单取消；已在通道侧关闭 |
| `pay_notify.handle_result` | `APPLIED` / `RETURN_BACK` | 已入账 / 转异常款项退回 | REQ-028 规则 4、6；重复通知（规则 7）不落库，只记日志（TL-A04）。测试辅助 API-401 响应中的 `DUPLICATE` 只是接口取值，不入库（PRE-10） |
| `pay_return_back.reason` | `ORDER_CANCELLED` / `PAYMENT_INVALID` / `DUPLICATE_PAYMENT` / `AMOUNT_MISMATCH` | 订单已取消后到账 / 支付单已失效后到账 / 重复付款 / 金额不一致 | 买家端文案见 ux-spec 5.7.3 |
| `pay_return_back.status` | `RETURNING` | 退回中 | 4.2.9；买家端「正在原路退回」 |
| | `RETURNED` | 已退回 | 终态；买家端「已原路退回」 |
| | `FAILED` | 退回失败 | 进入运营「退款异常」列表；买家端仍显示「正在原路退回」 |
| `pay_refund.biz_type` | `AFTERSALE` / `RETURN_BACK` | 售后退款 / 异常款项退回 | 运营「退款异常」列表按此区分类型（REQ-035 规则 7） |
| `pay_refund.status` | `PROCESSING` / `SUCCEEDED` / `FAILED` | 处理中 / 成功 / 失败 | 每次发起一行；业务单据状态以售后单 / 退回单为准 |
| `pay_refund.initiator_type` | `SYSTEM` / `OPS` | 系统 / 运营 | 运营重新发起记操作人（NFR-014） |

### 5.11 履约
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `ful_trace.node` | `COLLECTED` / `IN_TRANSIT` / `ARRIVED_CITY` / `DELIVERING` / `SIGNED` | 已揽收 / 运输中 / 到达目的城市 / 派送中 / 已签收 | 买家端倒序展示；「已签收」不改变订单状态（REQ-032） |

### 5.12 售后
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `as_aftersale.aftersale_type` | `REFUND_ONLY` / `RETURN_REFUND` | 仅退款 / 退货退款 | 不支持换货 |
| `as_aftersale.status` | `PENDING_MERCHANT` | 待商家处理 | 4.2.3；进行中 |
| | `PENDING_RETURN` | 待买家退货 | 进行中 |
| | `PENDING_RECEIPT` | 待商家收货 | 进行中 |
| | `REFUNDING` | 退款中 | 进行中 |
| | `REFUND_FAILED` | 退款异常 | 进行中；买家端说明「退款暂未成功，平台正在处理，无需您操作」 |
| | `REFUNDED` | 已退款 | 终态 |
| | `CANCELLED` | 已撤销 | 终态；计入 P-17 |
| | `CLOSED` | 已关闭 | 终态：超过 P-05 未寄回 |
| | `REJECTED` | 已拒绝 | 终态；重新申请生成新售后单；计入 P-17 |
| `as_aftersale.reason` | `SEVEN_DAYS` / `NOT_AS_DESCRIBED` / `DAMAGED` / `MISSING_OR_WRONG` / `NOT_RECEIVED` / `OTHER` | 七天无理由 / 商品与描述不符 / 商品破损或瑕疵 / 少件或错发 / 未收到货 / 其他 | 可选范围见下表；`NOT_AS_DESCRIBED`、`DAMAGED`、`MISSING_OR_WRONG` 须 ≥ 1 张凭证 |
| `as_aftersale.is_before_shipment` | 1 / 0 | 发货前退款 / 否 | 受理时订单为「待发货」即为 1；**只能全额、P-04 到期自动同意、退款后回补库存都按此标记执行，不从原因推断**（CHG-002 要点 1-4） |
| `as_aftersale.reject_type` | `MERCHANT_REJECT` / `INSPECTION_FAILED` | 拒绝申请 / 验货不通过 | 验货不通过须 ≥ 1 张凭证 |

**售后可选原因矩阵**（CHG-002 要点 1-1；固定业务规则，写成代码中的集中常量与纯函数，不入库、不可配置）：

| 受理时订单状态 | 孤品（`UNIQUE`） | 标准品（`STANDARD`） |
|---|---|---|
| `PENDING_SHIPMENT`（发货前退款，只能仅退款） | `OTHER` | `SEVEN_DAYS`、`OTHER` |
| `SHIPPED`；`COMPLETED` 且受理时刻早于售后截止时刻 | `NOT_AS_DESCRIBED`、`DAMAGED`、`MISSING_OR_WRONG`、`NOT_RECEIVED` | 全部 6 项 |
| 其他状态（含已完成但已过售后截止） | 不能申请 | 不能申请 |

**进行中售后集合**：`PENDING_MERCHANT`、`PENDING_RETURN`、`PENDING_RECEIPT`、`REFUNDING`、`REFUND_FAILED`。用于：禁止发货（仅退款时）、暂停自动确认、阻止转可结算、同一订单商品同一时刻最多 1 个。

### 5.13 结算
| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `stl_record.status` | `PENDING` | 待结算 | 4.2.4；期间发生退款即冲减 |
| | `SETTLEABLE` | 可结算 | 冻结期满且无进行中售后 |
| | `SETTLED` | 已结算 | 终态；演示期仅记账 |
| | `CANCELLED` | 已取消 | 终态：结算基数冲减为 0 |

### 5.14 站内消息与桌面通知
| 表.字段 | 编码 | 中文名 | 接收方 | 跳转目标 |
|---|---|---|---|---|
| `msg_notice.event_type` | `ORDER_PAID` | 支付成功 | 买家 | 订单详情 |
| | `ORDER_TIMEOUT_CANCELLED` | 订单超时取消 | 买家 | 订单详情 |
| | `ORDER_SHIPPED` | 商家已发货 | 买家 | 订单详情 |
| | `ORDER_AUTO_CONFIRMED` | 系统自动确认收货 | 买家 | 订单详情 |
| | `AFTERSALE_AGREED` / `AFTERSALE_REJECTED` / `AFTERSALE_REFUNDED` / `AFTERSALE_REFUND_FAILED` / `AFTERSALE_CLOSED` | 售后已同意 / 售后被拒绝 / 退款成功 / 退款异常 / 售后已关闭 | 买家 | 售后详情 |
| | `RETURN_BACK_DONE` | 异常支付已原路退回 | 买家 | 订单详情 |
| | `CS_REPLIED` | 商家回复了客服消息或留言（S3）；连续多条回复只在买家消息之后的**第一条**回复生成（CQ-02，用户 2026-11-26 确认） | 买家 | 客服会话 |
| | `NEW_PAID_ORDER` | 新的已支付订单 | 商家 | 订单详情 |
| | `ORDER_CONFIRMED` | 买家确认收货 | 商家 | 订单详情 |
| | `NEW_AFTERSALE` | 新的售后申请 | 商家 | 售后详情 |
| | `AFTERSALE_DEADLINE_REMIND` | 售后处理截止前 12 小时提醒 | 商家 | 售后详情 |
| | `RETURN_SHIPPED` | 买家已寄回退货 | 商家 | 售后详情 |
| | `NEW_LEAVE_MESSAGE` | 新留言（S3） | 商家 | 客服工作台 |
| | `ARCHIVE_REVIEWED` | 文化档案审核结果 | 商家 | 档案编辑与版本 |
| | `APPLICATION_REVIEWED` | 入驻审核结果（S3）；**只在审核通过时生成**，驳回结果在 PG-103 显示（MQ-02，用户 2026-11-26 确认） | 商家（申请人） | 入驻申请 / 首页 |
| | `PRODUCT_VIOLATION` / `SHOP_FROZEN` | 商品被违规下架 / 店铺已被冻结（S4） | 商家 | 商品管理 / 首页 |
| | `PRODUCT_VIOLATION_LIFTED` / `SHOP_UNFROZEN` | 商品已解除违规 / 店铺已解除冻结（S4；PM-D05，用户 2026-11-27 决策；CHG-003 已批准，PRD V1.3 REQ-043 规则 1、AC4～AC7） | 商家 | 商品管理（`PRODUCT`）/ 首页（`SHOP`） |
| | `SETTLEMENT_SETTLED` | 结算记录已结算 | 商家 | 结算记录详情 |
| `msg_notice.receiver_type` | `BUYER` / `MERCHANT` | 买家 / 商家 | — | 运营后台没有站内消息 |
| `msg_notice.target_type` | `ORDER` / `AFTERSALE` / `CS_CONVERSATION` / `PRODUCT` / `ARCHIVE` / `APPLICATION` / `SETTLEMENT` / `SHOP` | — | — | 目标已不存在时买家端跳 PG-055。`target_ref`：订单号 / 售后单号 / 客服会话 ID / 商品 ID（`ARCHIVE` 也用**商品 ID**，落点 PG-114）/ 结算记录号 / 店铺 ID / 申请 ID（api/message.md 5.3） |
| 桌面通知专用跳转目标（不进 `msg_notice`） | `CASHIER` | 收银台 | 买家 | `target_ref` 为订单号，用于 `PAY_REMINDER`（api/message.md 5.3） |
| 桌面通知类别（只在客户端本地设置，不落库） | `CS_REPLY` / `ORDER_SHIPPED` / `AFTERSALE_CHANGED` / `PAY_REMINDER` | 客服回复 / 订单已发货 / 售后状态变化 / 待支付剩余 5 分钟 | 买家 | 对应页面（REQ-045 规则 1、3） |

### 5.15 文件
| 表.字段 | 编码 | 中文名 | 可见性 | 规则来源 |
|---|---|---|---|---|
| `sys_file.purpose` | `PRODUCT_IMAGE` | 商品实物图 / 规格图 | 公开 | REQ-008、REQ-009（jpg / png / webp，≤ 10MB，短边 ≥ 800px） |
| | `PRODUCT_VIDEO` | 商品视频 | 公开 | REQ-008（mp4，≤ 100MB，≤ 3 分钟） |
| | `DESCRIPTION_IMAGE` | 商品描述配图 | 公开 | REQ-008（≤ 20 张） |
| | `ARCHIVE_IMAGE` | 档案配图 | 公开 | REQ-011（≤ 9 张，规格同实物图） |
| | `REFERENCE_IMAGE` | 档案参考依据图片 | 私有（商家本店、运营） | REQ-011 |
| | `KNOWLEDGE_IMAGE` | 知识条目配图 | 公开 | REQ-013 |
| | `SHOP_LOGO` | 店铺 Logo | 公开 | REQ-041（jpg / png，≤ 2MB，正方形，边长 ≥ 200px） |
| | `QUALIFICATION` | 入驻资质 | 私有（申请人本人、运营） | REQ-039（jpg / png，≤ 10MB） |
| | `WORKS_IMAGE` | 代表作品图 | 私有（申请人本人、运营） | REQ-039（3–9 张） |
| | `AFTERSALE_EVIDENCE` | 售后凭证 | 私有（买家本人、本店、运营） | REQ-034（jpg / png，≤ 10MB，≤ 6 张） |
| | `REJECT_EVIDENCE` | 商家拒绝 / 验货凭证 | 私有（同上） | REQ-035 |
| | `CS_IMAGE` | 客服图片 | 私有（会话双方） | REQ-024（jpg / png，≤ 5MB，每次 ≤ 3 张） |
| `sys_file.visibility` | `PUBLIC` / `PRIVATE` | 公开 / 私有 | — | architecture.md ADR-011 |

### 5.16 业务参数（`sys_param.code`）
| 编码 | 名称 | 默认值 | 单位 | 运营可改（S3 起） | 存放 |
|---|---|---|---|---|---|
| `P-01` | 支付时限 | 30 | 分钟 | 是 | `sys_param` |
| `P-02` | 自动确认收货 | 14400（10 天） | 分钟 | 是 | `sys_param` |
| `P-03` | 售后申请期限（= P-07） | 10080（7 天） | 分钟 | 是 | `sys_param` |
| `P-04` | 商家处理售后时限 | 2880（48 小时） | 分钟 | 是 | `sys_param` |
| `P-05` | 买家寄回时限 | 10080（7 天） | 分钟 | 是 | `sys_param` |
| `P-06` | 商家确认收货时限 | 14400（10 天） | 分钟 | 是 | `sys_param` |
| `P-08` | 佣金比例 | 5.00 | % | 是 | `sys_param` |
| `P-09` | 待支付订单上限 | 5 | 笔 | 是 | `sys_param` |
| `P-10`～`P-18` | 验证码、登录锁定、导购限流、导购超时、知识库时延、转人工轮数、客服会话结束、售后次数上限、大模型月度预算 | 见 PRD 4.3；P-18 演示环境 200 元 / 月、测试环境 100 元 / 月（用户 2026-11-25 确认） | — | 否 | 技术配置（`application-*.yml`），只读展示 |

时长类参数统一以**分钟**存储，测试和演示环境可设到分钟级（C-07）；P-02、P-03、P-05、P-06 的最小值 1 分钟。

- **P-07** 没有独立取值，读 P-03；test profile 的运行时覆盖（API-398）对 P-07 返回 40001，覆盖 P-03 即同时作用于 P-07（V1.7）。
- **P-10～P-18 的编码**只用于运营后台只读展示与 API-398 / API-400，不入库、不进公共字典（API-395），因此代码中的技术参数编码枚举（`TechParamCode`）**不实现 `DictEnum`**：`DictEnum` 约定「编码即接口与数据库中的取值」，并由守卫测试按本节字典表核对，P-10～P-18 在本表只有一行汇总、无逐项字典行（V1.7）。配置属性名见 architecture.md 6.5「技术配置属性」。

### 5.17 操作日志动作（`sys_operation_log.action`，V0.3 补全）
按「对象_动作」命名。操作人类型与展示名写法见 5.1 与 ux-spec 6.17；「系统」动作的操作人为 `SYSTEM`。下表汇总了 V0.3 时已落盘接口分册（account、catalog、product、system、trade、payment、guide、cs、supervise、message）中使用的编码，其余分册新增动作时追加到对应对象组末尾，由一致性核对统一登记。**每个动作只属于一个对象类型**（下方动作表「对象」列）：写日志时 `target_type` 由动作决定，调用方不另传（代码中动作枚举持有该映射，V1.7 设计澄清（T-009 开发））；新增动作必须指定所属对象。

**对象类型**（`sys_operation_log.target_type`，`target_id` 为对象表 `id`）：

| 编码 | 对象 | `target_id` 指向 |
|---|---|---|
| `ORDER` | 订单（含物流） | `trd_order.id` |
| `AFTERSALE` | 售后单（含其退款） | `as_aftersale.id` |
| `PRODUCT` | 商品 | `prd_product.id` |
| `ARCHIVE` | 文化档案版本 | `cul_archive_version.id` |
| `APPLICATION` | 入驻申请 | `shop_application.id` |
| `SETTLEMENT` | 结算记录 | `stl_record.id` |
| `SHOP` | 店铺 | `shop.id` |
| `PARAM` | 业务参数 | `sys_param.id`（前后值 JSON 中含参数编码） |
| `KNOWLEDGE_ENTRY` | 通用知识条目 | `cul_knowledge_entry.id` |
| `RETURN_BACK` | 异常款项退回单 | `pay_return_back.id` |
| `GUIDE_FEEDBACK` | 导购回答反馈（抽检处理） | `gd_feedback.id`（V0.3 新增，api/guide.md） |

**动作**：

| 对象 | 动作编码 | 含义 | 操作人 |
|---|---|---|---|
| ORDER | `ORDER_CREATE` | 提交订单 | 买家 |
| | `ORDER_PAY` | 支付成功（含取消前确认已付款） | 系统 |
| | `ORDER_CANCEL` | 买家取消（原因写 `reason`） | 买家 |
| | `ORDER_TIMEOUT_CANCEL` | 超时未支付取消 | 系统 |
| | `ORDER_SYSTEM_CANCEL` | 商品违规下架 / 店铺冻结连带取消 | 系统 |
| | `ORDER_CONFIRM` | 确认收货（买家确认或系统自动确认，前后值含完成方式；截止时刻起由买家点击触发、按系统自动确认完成的，操作人为系统，说明「截止后由买家操作触发」，CHG-004） | 买家 / 系统 |
| | `SHIPMENT_CREATE` | 发货 | 商家 |
| | `SHIPMENT_UPDATE` | 修改物流信息（前后值：快递公司、运单号） | 商家 |
| AFTERSALE | `AFTERSALE_APPLY` | 提交申请 | 买家 |
| | `AFTERSALE_CANCEL` | 买家撤销 | 买家 |
| | `AFTERSALE_AGREE` | 商家同意（退货退款含退货地址） | 商家 |
| | `AFTERSALE_AUTO_AGREE` | P-04 到期自动同意 | 系统 |
| | `AFTERSALE_REJECT` | 拒绝申请（理由） | 商家 |
| | `AFTERSALE_RETURN_SHIP` | 买家填写退货物流 | 买家 |
| | `AFTERSALE_RECEIVE` | 确认收到退货 | 商家 |
| | `AFTERSALE_AUTO_RECEIVE` | P-06 到期自动确认收货 | 系统 |
| | `AFTERSALE_INSPECTION_REJECT` | 验货不通过（理由、凭证） | 商家 |
| | `AFTERSALE_CLOSE` | P-05 到期未寄回自动关闭 | 系统 |
| | `AFTERSALE_DEADLINE_REMIND` | 处理截止前 12 小时已提醒商家 | 系统 |
| | `REFUND_SUCCEEDED` | 退款成功（前后值含渠道退款单号） | 系统 |
| | `REFUND_FAILED` | 退款失败（失败原因） | 系统 |
| | `REFUND_RETRY` | 运营重新发起退款 | 运营 |
| RETURN_BACK | `RETURN_BACK_CREATE` | 生成异常款项退回单 | 系统 |
| | `RETURN_BACK_SUCCEEDED` | 退回成功 | 系统 |
| | `RETURN_BACK_FAILED` | 退回失败 | 系统 |
| | `RETURN_BACK_RETRY` | 运营重新发起退回 | 运营 |
| PRODUCT | `PRODUCT_VIOLATION_OFF` | 违规下架（原因） | 运营 |
| | `PRODUCT_VIOLATION_LIFT` | 解除违规（前后值含回到的状态；NFR-014 关键操作「解除违规」，CHG-003） | 运营 |
| | `PRODUCT_CREATE` | 新建商品（API-072；后值 `{"status": "DRAFT"}`）（V1.12） | 商家 |
| | `PRODUCT_LIST` | 上架（API-075；前后值为状态，如 `DRAFT` → `ON_SALE`）（V1.12） | 商家 |
| | `PRODUCT_DELIST` | 下架（API-076；`ON_SALE` → `OFF_SHELF`）（V1.12） | 商家 |
| | `PRODUCT_DELETE` | 删除（API-077；前值为删除前状态，后值 `DELETED`）（V1.12） | 商家 |
| | `PRODUCT_PRICE_UPDATE` | 改价（非草稿商品，API-073，价格实际变化时；孤品前后值 `{"price": "6800.00"}`；标准品（S2）为变化的 SKU 列表 `{"skus": [{"sku_id", "price"}]}`）（V1.12） | 商家 |
| SHOP | `SHOP_FREEZE` | 冻结（原因） | 运营 |
| | `SHOP_UNFREEZE` | 解除冻结（NFR-014 关键操作「解除冻结」，CHG-003） | 运营 |
| | `SHOP_PROFILE_UPDATE` | 修改店铺信息（Logo、简介、匠人故事、客服时间说明；前后值） | 商家 |
| | `RETURN_ADDRESS_CREATE` / `RETURN_ADDRESS_UPDATE` / `RETURN_ADDRESS_DELETE` / `RETURN_ADDRESS_SET_DEFAULT` | 退货地址新增 / 修改 / 删除 / 设为默认（`target_type = SHOP`，前后值含地址 ID） | 商家 |
| ARCHIVE | `ARCHIVE_CREATE` | 新建档案 / 基于生效版本发起修改（生成草稿） | 商家 |
| | `ARCHIVE_SAVE` | 保存草稿 | 商家 |
| | `ARCHIVE_SUBMIT` | 提交审核 | 商家 |
| | `ARCHIVE_WITHDRAW` | 撤回 | 商家 |
| | `ARCHIVE_ABANDON` | 放弃版本（→ 已作废） | 商家 |
| | `ARCHIVE_APPROVE` | 审核通过 | 运营 |
| | `ARCHIVE_REJECT` | 驳回（原因、不符要点） | 运营 |
| | `ARCHIVE_OFFLINE` | 下线（原因） | 运营 |
| | `ARCHIVE_EXPIRE` | 新版本通过或商品删除 → 已失效 | 系统 |
| | `ARCHIVE_VOID` | 商品删除 → 已作废 | 系统 |
| KNOWLEDGE_ENTRY | `ENTRY_CREATE` | 新建 | 运营 |
| | `ENTRY_SAVE` | 保存草稿 / 修订稿 | 运营 |
| | `ENTRY_PUBLISH` | 首次发布 | 运营 |
| | `ENTRY_REVISION_PUBLISH` | 修订稿发布 | 运营 |
| | `ENTRY_OFFLINE` | 下线 | 运营 |
| | `ENTRY_REPUBLISH` | 重新发布 | 运营 |
| | `ENTRY_DELETE` | 删除草稿 | 运营 |
| APPLICATION | `APPLICATION_SUBMIT` | 提交（含驳回后重新提交） | 申请人 |
| | `APPLICATION_WITHDRAW` | 撤回 | 申请人 |
| | `APPLICATION_APPROVE` | 审核通过 | 运营 |
| | `APPLICATION_REJECT` | 驳回（原因） | 运营 |
| SETTLEMENT | `SETTLEMENT_CREATE` | 订单完成生成记录 | 系统 |
| | `SETTLEMENT_ADJUST` | 退款冲减（前后金额，关联售后单） | 系统 |
| | ~~`SETTLEMENT_HOLD`~~ | **不写日志**（TL-B16）：「冻结期满 · 保持待结算」由 `settleable_at` 与状态派生显示（api/settlement.md），编码保留不复用 | — |
| | `SETTLEMENT_SETTLEABLE` | 转为可结算 | 系统 |
| | `SETTLEMENT_CANCEL` | 冲减为 0 转已取消 | 系统 |
| | `SETTLEMENT_EXECUTE` | 执行结算（批次号） | 运营 |
| PARAM | `PARAM_UPDATE` | 修改参数（前后值） | 运营 |
| GUIDE_FEEDBACK | `GUIDE_FEEDBACK_AUDIT` | 抽检标记处理结果 | 运营 |

- PRODUCT 组商家动作（V1.12，设计澄清（T-014 开发））：只记状态变化与非草稿改价——状态变化便于核对「下架 / 下单谁先完成」、退货转下架后谁重新上架，价格是交易条件（REQ-008-AC4）；其他字段编辑、仅改描述、草稿改价不记（没有留痕要求，避免大字段前后值）。由买家下单 / 支付 / 取消引起的锁定、释放、售出不在此记，由订单日志体现。运营监管的商品详情（api/supervise.md `operation_records`）只取 `PRODUCT_VIOLATION_OFF` / `PRODUCT_VIOLATION_LIFT` 两类。
- 2026-11-26 一致性核对：各分册已对齐本表编码——发货用 `SHIPMENT_CREATE`（不用 `ORDER_SHIP`）、自动确认收货用 `ORDER_CONFIRM` + 操作人系统、验货不通过用 `AFTERSALE_INSPECTION_REJECT`、超时关闭用 `AFTERSALE_CLOSE`、修订稿发布用 `ENTRY_REVISION_PUBLISH`。接口中的操作记录统一为 `OperationRecord`（api/system.md 4.3）。

### 5.18 派生状态（不落库）
| 名称 | 判定 | 用于 |
|---|---|---|
| 已被拍下 | 孤品 `status = LOCKED` 的买家端显示 | PG-002、PG-004、PG-010 |
| 已售罄（商品级） | 标准品全部 SKU 可售库存 = 0（且商品在售） | 列表角标、详情、购物车失效 |
| 已售罄（购物车条目，CHG-004） | 商品在售，但购物车条目对应的 SKU 可售库存 = 0（按条目 SKU 判定，与同商品其他 SKU 无关，REQ-025 规则 5、AC6） | PG-010「已失效 · 已售罄」 |
| 购物车「已失效」 | 商品已售出 / 已下架 / 违规下架 / 已删除 / 已售罄（商品级），或店铺已冻结，或条目 SKU 可售库存 = 0（CHG-004；归类见 api/trade.md 4.6） | PG-010 |
| 订单「售后中」 | 订单存在进行中售后 | PG-020「已完成 · 售后中」 |
| 自动确认已暂停 | `auto_confirm_paused_at` 不为空 | PG-021 |
| 结算「待结算（进行中售后）」 | `stl_record.status = PENDING` 且冻结期已满且订单有进行中售后 | PG-230 / PG-140 |
| 店铺暂停营业 | `shop.status = FROZEN` 的买家端显示 | PG-005 |
| 客服会话进行中 | 最后一条消息时间 > 当前 − P-16 | PG-042 / PG-130 |
| 商家在线 | 在线偏好为 `ONLINE` 且存在工作台连接 | PG-005、PG-042 |

### 5.19 事件类型（`sys_outbox_event.event_type`，即 RabbitMQ 路由键）
命名 `{聚合}.{事件}`，小写、下划线分词。业务事务内经 `EventPublisher` 写入事务外发表，提交后投递到交换机 `inkstone.events`（architecture.md 3.9）。载荷只放标识与渲染所需的少量快照（不放完整手机号与地址）；通知类事件的载荷字段与文案模板由接口包 A3 在 `api/message.md` 定义，`refund.requested` 的载荷由 A2 在 `api/payment.md` 定义。

| 事件类型 | 生产模块 | 触发 | 消费方（队列） | 生成的站内消息（5.14）/ 推送 |
|---|---|---|---|---|
| `order.paid` | payment | 支付成功 | message（`inkstone.notice`） | 买家 `ORDER_PAID`；商家 `NEW_PAID_ORDER` |
| `order.timeout_cancelled` | trade | P-01 到期系统取消 | message | 买家 `ORDER_TIMEOUT_CANCELLED` |
| `order.shipped` | fulfillment | 商家发货 | message | 买家 `ORDER_SHIPPED`；桌面通知 `ORDER_SHIPPED` |
| `order.confirmed` | trade | 买家在自动确认截止时刻之前确认收货 | message | 商家 `ORDER_CONFIRMED` |
| `order.auto_confirmed` | trade（CHG-004 起由 `TradeOrderService.completeReceipt` 发布；原为 fulfillment） | 按「系统自动确认」完成：P-02 到期扫描（fulfillment 调用），或截止时刻起买家点击确认收货（API-202，REQ-033 规则 2、AC5） | message | 买家 `ORDER_AUTO_CONFIRMED` |
| `order.pay_reminder` | trade | 待支付剩余 5 分钟 | message | 仅桌面通知 `PAY_REMINDER`（不生成站内消息） |
| `aftersale.created` | aftersale | 买家提交售后申请 | message | 商家 `NEW_AFTERSALE` |
| `aftersale.status_changed` | aftersale | 同意、拒绝、退款成功、退款异常、关闭（含系统自动处理） | message | 买家 `AFTERSALE_AGREED` / `AFTERSALE_REJECTED` / `AFTERSALE_REFUNDED` / `AFTERSALE_REFUND_FAILED` / `AFTERSALE_CLOSED`；桌面通知 `AFTERSALE_CHANGED` |
| `aftersale.deadline_reminder` | aftersale | 商家处理截止前 12 小时 | message | 商家 `AFTERSALE_DEADLINE_REMIND` |
| `aftersale.return_shipped` | aftersale | 买家填写退货物流 | message | 商家 `RETURN_SHIPPED` |
| `refund.requested` | aftersale、payment | 售后进入退款中；异常款项退回单生成；运营重新发起退款 / 退回 | payment（`inkstone.refund`） | — （执行原路退款） |
| `return_back.returned` | payment | 异常款项原路退回成功 | message | 买家 `RETURN_BACK_DONE` |
| `cs.leave_message.created` | cs | 商家离线时买家发出留言 | message | 商家 `NEW_LEAVE_MESSAGE` |
| `cs.merchant_replied` | cs | 商家回复了客服消息或留言（每条回复发布，载荷标明是否为买家消息之后的第一条） | message | 第一条回复生成买家 `CS_REPLIED`（CQ-02）；每条都推桌面通知 `CS_REPLY`，带合并键与 1 分钟内条数（MQ-03） |
| `archive.reviewed` | culture | 文化档案审核通过 / 驳回 / 运营下线（载荷 `result`：`APPROVED` / `REJECTED` / `OFFLINE`） | message | 商家 `ARCHIVE_REVIEWED` |
| `application.reviewed` | shop | 入驻审核通过 / 驳回 | message | 仅审核通过时生成商家（申请人）`APPLICATION_REVIEWED`（MQ-02）；驳回不生成消息 |
| `product.violation_off` | supervise | 商品被违规下架 | message | 商家 `PRODUCT_VIOLATION` |
| `shop.frozen` | supervise | 店铺被冻结 | message | 商家 `SHOP_FROZEN` |
| `product.violation_lifted` | supervise | 运营解除违规（PM-D05；CHG-003 已批准，PRD V1.3）；载荷含 `to_status` 与 `shop_frozen`（解除时刻店铺是否冻结，CHG-003，见 api/message.md 5.5） | message | 商家 `PRODUCT_VIOLATION_LIFTED`（按 `to_status` / `shop_frozen` 分 3 个文案分支） |
| `shop.unfrozen` | supervise | 运营解除冻结（PM-D05；CHG-003 已批准，PRD V1.3） | message | 商家 `SHOP_UNFROZEN` |
| `settlement.settled` | settlement | 执行结算 | message | 商家 `SETTLEMENT_SETTLED` |
| `kb.chunks.created` | knowledge | 新片段待生成向量 | knowledge（`inkstone.kb-embedding`） | — （后端内部事件，不进接口文档） |

| 表.字段 | 编码 | 中文名 | 说明 |
|---|---|---|---|
| `sys_outbox_event.status` | `PENDING` | 待投递 | 新写入或投递失败待重试 |
| | `SENT` | 已投递 | 收到 RabbitMQ 发布确认；7 天后清理 |
| `sys_outbox_event.aggregate_type` | 同 5.14 `target_type`，另加 `PAYMENT`、`RETURN_BACK`、`KB_CHUNK` | — | 用于排查与按聚合检索 |
- 新增事件类型时追加到本表末尾，并写明生产模块、消费方与站内消息映射；不复用、不改名。

---

## 6. 业务编号规则
采纳 ux-spec 6.13.2 的原型格式为正式规则：**前缀 + 16 位数字**，16 位 = 14 位时刻（`yyyyMMddHHmmss`，北京时间）+ 2 位序号（01–99）；订单号没有前缀。序号按「前缀 + 秒」在全平台递增，由 Redis `INCR` 发放（键 5 秒过期，多实例不重号；Redis 不可用时降级为进程内计数），同一秒用尽时等到下一秒再发（architecture.md ADR-014）；订单号、`ZF`、`SH`、`JS`、`PC`、`TH` 所在列建唯一索引兜底，冲突时换下一个序号重试。**渠道退款单号 `TK` 例外**：重试沿用首次的退款请求号，同一单据的多次发起共享一个 TK，因此 `pay_refund.channel_refund_no` 只建普通索引，唯一性由发号器保证（4.39）。

| 对象 | 前缀 | 时刻取值 | 存放 | 示例 |
|---|---|---|---|---|
| 订单号 | （无） | 提交订单时刻；拆单时同一时刻连续序号 | `trd_order.order_no` | `2026112114351201` |
| 支付单号 | `ZF` | 发起支付时刻 | `pay_payment.pay_no` | `ZF2026112114353901` |
| 售后单号 | `SH` | 提交申请时刻 | `as_aftersale.aftersale_no` | `SH2026112509300001` |
| 结算记录号 | `JS` | 生成时刻 = 订单完成时刻 | `stl_record.record_no` | `JS2026112114523001` |
| 结算批次号 | `PC` | 执行结算时刻；同一次执行按店铺生成多个批次时序号递增 | `stl_batch.batch_no` | `PC2026113010000001` |
| 异常款项退回单号 | `TH` | 生成时刻 | `pay_return_back.return_no` | `TH2026111509300001` |
| 渠道退款单号 | `TK` | **首次发起退款 / 退回、插入 `pay_refund` 时刻**（模拟与沙箱统一，作为退款请求号传给渠道，重试沿用同一号；TL-A07）。ux-spec 6.13 示例中 TK 时刻 = 退款成功时刻，模拟渠道立即成功时两者相同 | `pay_refund.channel_refund_no` | `TK2026112910053501` |
| 文化档案版本号 | `V` | 每商品从 1 递增 | `cul_archive_version.version_no`（存整数，展示「V1」） | V1 |
| 知识条目修订号 | — | 每条目从 1 递增 | `cul_knowledge_revision.revision_no` | 1 |
| 确认订单令牌 | — | 32 字节随机数（base64url） | `trd_checkout.token` | — |

---

## 7. 需求 → 表映射
> 「写」= 该需求的操作会插入或更新的表；「读」= 只读取的表。`sys_operation_log`、`sys_outbox_event` 只在该需求的关键操作要求留痕或发事件时列出。46 条功能需求全部有表承载，无空行。

| 需求 | 写 | 读 |
|---|---|---|
| REQ-001 买家注册与登录 | `acc_buyer`、`acc_sms_code`、`acc_login_guard`、`acc_session` | — |
| REQ-002 商家与运营后台登录 | `acc_session`、`acc_login_guard`、`acc_sms_code`（非演示环境的商家验证码） | `acc_merchant`、`acc_ops`、`shop`、`shop_application` |
| REQ-003 收货地址管理 | `acc_address` | `sys_region`、`acc_buyer`（锁行计数） |
| REQ-004 首页与类目浏览 | — | `prd_product`、`prd_sku`、`prd_media`、`shop` |
| REQ-005 商品详情 | — | `prd_product`、`prd_media`、`prd_spec`、`prd_spec_value`、`prd_sku`、`shop`、`cul_archive`、`cul_archive_version`、`cul_archive_pattern`、`sys_file` |
| REQ-006 搜索与筛选 | — | `prd_product`、`prd_sku`、`shop`、`cul_archive`、`cul_archive_version` |
| REQ-007 店铺主页 | — | `shop`、`prd_product`、`prd_sku`、`prd_media` |
| REQ-008 孤品发布与管理 | `prd_product`、`prd_sku`、`prd_media`、`sys_file`（引用标记） | `shop`、`trd_order_item`（是否可删除由 `is_ever_ordered` 判定） |
| REQ-009 多规格标准品 | `prd_product`、`prd_spec`、`prd_spec_value`、`prd_sku`、`prd_media`、`sys_file`、`cart_item`（删除 SKU 时清理） | `trd_order_item`、`trd_order`（未完成订单引用检查） |
| REQ-010 孤品锁定与防超卖 | `prd_product`（条件更新锁定 / 释放）、`prd_sku`、`trd_checkout`、`trd_order` | `acc_buyer`（锁行）、`sys_param`（P-01、P-09） |
| REQ-011 文化档案录入与提交 | `cul_archive`、`cul_archive_version`、`cul_archive_pattern`、`cul_archive_reference`、`sys_file`、`sys_operation_log` | `prd_product`、`cul_knowledge_entry`（石品花纹条目） |
| REQ-012 文化档案审核 | `cul_archive_version`、`cul_archive`、`kb_chunk`、`sys_operation_log`、`sys_outbox_event`（`archive.reviewed`、`kb.chunks.created`） | `prd_product`、`prd_media`、`shop`、`cul_archive_pattern`、`cul_archive_reference` |
| REQ-013 通用知识库维护 | `cul_knowledge_entry`、`cul_knowledge_revision`、`cul_knowledge_source`、`kb_chunk`、`sys_file`、`sys_operation_log`、`sys_outbox_event`（`kb.chunks.created`） | — |
| REQ-014 知识库与可见性 | `kb_chunk`（向量）、`gd_llm_call`（向量调用） | `cul_archive`、`cul_archive_version`、`cul_knowledge_entry`、`cul_knowledge_revision`、`cul_knowledge_source`、`prd_product`、`shop`、`gd_message_source`（历史来源） |
| REQ-015 文化知识浏览页 | — | `cul_knowledge_entry`、`cul_knowledge_revision`、`cul_knowledge_source`、`cul_archive_pattern`、`cul_archive`、`cul_archive_version`、`prd_product`、`prd_sku` |
| REQ-016 导购入口、会话与上下文 | `gd_session`、`gd_message`、`gd_llm_call` | `prd_product`、`shop`、`trd_order`、`cul_knowledge_entry` |
| REQ-017 商品咨询 | `gd_message`、`gd_llm_call` | `prd_product`、`prd_sku`、`prd_spec`、`prd_spec_value`、`prd_media`、`shop` |
| REQ-018 文化讲解 | `gd_message`、`gd_message_source`、`gd_llm_call` | `kb_chunk`、`cul_*`（经可见快照）、`prd_product` |
| REQ-019 推荐与送礼 | `gd_message`、`gd_message_source`、`gd_llm_call` | `prd_product`、`prd_sku`、`shop`、`cul_archive_version`、`kb_chunk` |
| REQ-020 订单与售后查询 | `gd_message`、`gd_llm_call` | `trd_order`、`trd_order_item`、`ful_shipment`、`ful_trace`、`as_aftersale`、`pay_refund` |
| REQ-021 能力边界与异常 | `gd_message`、`gd_llm_call` | `gd_llm_call`（当月费用 P-18） |
| REQ-022 转人工 | `gd_session`（模式、关联会话）、`gd_message`（分隔提示）、`cs_conversation`、`cs_message`（`AI_TRANSCRIPT`、卡片）、`sys_outbox_event` | `gd_message`（最近 P-15 轮、`order_shop_ids`）、`trd_order`、`shop` |
| REQ-023 反馈与抽检 | `gd_feedback`、`sys_operation_log` | `gd_message`、`gd_message_source`、`gd_session`、`gd_llm_call` |
| REQ-024 在线客服与留言 | `cs_conversation`、`cs_message`、`shop`（在线偏好）、`sys_file`、`sys_outbox_event`（`cs.leave_message.created`、`cs.merchant_replied`） | `acc_buyer`、`prd_product`、`trd_order`、`trd_order_item` |
| REQ-025 购物车 | `cart_item` | `prd_sku`、`prd_product`、`prd_media`、`shop` |
| REQ-026 立即购买与提交订单 | `trd_checkout`、`trd_order`、`trd_order_item`、`prd_product`、`prd_sku`、`sys_operation_log` | `acc_address`、`acc_buyer`、`sys_param`、`prd_media` |
| REQ-027 拆单与合并支付 | `trd_checkout`、`trd_order`、`trd_order_item`、`cart_item`（移除）、`pay_payment`、`pay_payment_order` | `cart_item`、`prd_sku`、`prd_product` |
| REQ-028 模拟支付 | `pay_payment`、`pay_payment_order`、`pay_notify`、`pay_return_back`、`pay_refund`、`trd_order`、`prd_product`（已售出）、`sys_operation_log`、`sys_outbox_event`（`order.paid`、`refund.requested`、`return_back.returned`） | `sys_param`（P-08 快照） |
| REQ-029 取消与超时关闭 | `trd_order`、`prd_product`、`prd_sku`、`pay_payment`（置失效）、`sys_operation_log`、`sys_outbox_event`（`order.timeout_cancelled`、`order.pay_reminder`） | `pay_payment_order` |
| REQ-030 买家订单列表与详情 | — | `trd_order`、`trd_order_item`、`shop`、`pay_payment`、`ful_shipment`、`ful_trace`、`as_aftersale`、`pay_return_back`、`pay_refund` |
| REQ-031 商家订单与发货 | `ful_shipment`、`ful_trace`、`trd_order`、`sys_operation_log`、`sys_outbox_event`（`order.shipped`） | `trd_order_item`、`as_aftersale` |
| REQ-032 物流信息 | `ful_trace`（模拟生成 / 缓存）、`ful_shipment`（批次） | `ful_shipment`、`ful_trace` |
| REQ-033 确认收货 | `trd_order`、`stl_record`、`sys_operation_log`、`sys_outbox_event`（`order.confirmed`、`order.auto_confirmed`） | `as_aftersale`、`sys_param`（P-03） |
| REQ-034 申请售后 | `as_aftersale`、`trd_order`（暂停自动确认）、`sys_file`、`sys_operation_log`、`sys_outbox_event`（`aftersale.created`） | `trd_order`、`trd_order_item`、`stl_record`、`sys_param`（P-04） |
| REQ-035 处理售后与退款 | `as_aftersale`、`pay_refund`、`trd_order_item`、`trd_order`、`prd_product`、`prd_sku`、`stl_record`、`stl_adjustment`、`sys_operation_log`、`sys_outbox_event`（`aftersale.status_changed`、`aftersale.deadline_reminder`、`aftersale.return_shipped`、`refund.requested`） | `shop_return_address`、`pay_payment`、`sys_param`（P-05、P-06） |
| REQ-036 生成结算记录 | `stl_record`、`sys_operation_log` | `trd_order`、`trd_order_item` |
| REQ-037 结算流转与执行 | `stl_record`、`stl_adjustment`、`stl_batch`、`sys_operation_log`、`sys_outbox_event`（`settlement.settled`） | `as_aftersale`、`shop`、`trd_order`、`pay_refund` |
| REQ-038 佣金与参数配置 | `sys_param`、`sys_operation_log` | — |
| REQ-039 入驻申请 | `acc_merchant`、`acc_sms_code`、`shop_application`、`sys_file`、`sys_operation_log` | `shop`（店名占用）、`sys_region` |
| REQ-040 入驻审核 | `shop_application`、`shop`、`shop_return_address`、`sys_operation_log`、`sys_outbox_event`（`application.reviewed`） | `sys_file` |
| REQ-041 店铺信息管理 | `shop`、`shop_return_address`、`sys_file` | `sys_region` |
| REQ-042 平台监管 | `prd_product`、`shop`、`trd_order`（连带取消）、`pay_payment`、`sys_operation_log`、`sys_outbox_event`（`product.violation_off`、`product.violation_lifted`、`shop.frozen`、`shop.unfrozen`，CHG-003） | `trd_order`、`trd_order_item`、`as_aftersale`、`ful_shipment`、`stl_record` |
| REQ-043 站内消息 | `msg_notice` | `sys_outbox_event`（经 RabbitMQ 消费；监管类 4 种商家消息的事件由 supervise 发布，CHG-003） |
| REQ-044 PC 客户端 | `acc_session`（`is_desktop`） | — |
| REQ-045 桌面通知 | `sys_outbox_event`（`order.pay_reminder` 等）、`trd_order`（`is_pay_reminded`） | `msg_notice`（兜底查看） |
| REQ-046 支付沙箱 | `pay_payment`、`pay_notify`、`pay_refund`、`pay_return_back` | `pay_payment`（补查扫描） |

非功能需求的主要落点：NFR-004 → `prd_product` 条件更新、`ck_prd_sku_stock`；NFR-007 → 8 类数据的归属列（`buyer_id` / `shop_id` / 会话归属）均在索引前缀；NFR-009 → `gd_message`、`gd_message_source`；NFR-014 → 禁删表（1.3）与 `sys_operation_log`（关键操作动作编码见 5.17，含 PRD V1.3 补列的解除违规 `PRODUCT_VIOLATION_LIFT`、解除冻结 `SHOP_UNFREEZE`，CHG-003）；NFR-015 → `DECIMAL(12,2)` 与金额 CHECK；NFR-017 → `utf8mb4`；NFR-018 → 截止列 + 4.52 扫描索引；NFR-020 → `gd_llm_call`；NFR-021 → `sys_file` 只保存去除隐私信息后的文件（4.49，V1.10）。

## 8. 初始化数据
种子 SQL 汇总在 `docs/03-design/seed.sql`（评审与验证用），T-001 时按下表拆到 `backend/src/main/resources/db/seed/` 下。

### 8.1 分层与加载方式
| 层 | 目录与文件 | 内容 | 加载环境 |
|---|---|---|---|
| base | `db/seed/base/R__base_01_param.sql` | 业务参数 8 行（5.16 默认值） | 全部环境 |
| base | `db/seed/base/R__base_02_region.sql` | 行政区划：中国大陆省 / 地 / 县三级（约 3,200 行） | 全部环境 |
| base | `db/seed/base/R__base_03_ops.sql` | 运营账号 `admin`、`ops02`（`password_hash` 为 NULL） | 全部环境 |
| demo | `db/seed/demo/R__demo_01_merchant_shop.sql` | 商家账号、墨石斋 / 青石居、退货地址 | demo、test、dev |
| demo | `db/seed/demo/R__demo_02_product.sql` | 演示商品、SKU、规格、图片元数据 | demo、test、dev |
| demo | `db/seed/demo/R__demo_03_archive.sql` | 演示商品的生效文化档案（V1 已通过） | demo、test、dev |
| demo | `db/seed/demo/R__demo_04_knowledge.sql` | 通用知识条目占位（已发布，待运营核实） | demo、test、dev |
| test 夹具（PRE-10） | `db/seed/test-fixtures/<夹具名>.sql` | test 专用、按需执行的少量数据调整（夹具清单见 api/system.md API-397；首个 `REQ014_SHOP_STORY`：墨石斋店铺故事含「匠人师从陈石舟大师」，REQ-014-AC7，T-055） | **不由 Flyway 加载**；只由 API-397 `fixtures` 在 test profile 执行 |

- **Flyway 可重复迁移（`R__`）**：在全部版本迁移之后执行，文件内容变化才重新执行；脚本一律幂等（`INSERT … ON DUPLICATE KEY UPDATE id = id` + 固定主键 / 唯一键；不用 `INSERT IGNORE`，因为它会把 CHECK 违规也静默跳过，TL-A09），**重复执行不覆盖运营已修改的数据**（如参数值、店铺简介）。
- **种子集成测试**（TL-A09）：集成测试在空库执行全部迁移与 base + demo 种子，断言每张种子表的行数与关键行（G1 在售、¥6,800.00、生效档案 V1），保证种子与 CHECK 一致。
- **测试环境重置**（system.md API-397，仅 test；**步骤与承接任务以 api/system.md API-397 为唯一来源**，本条只记与数据有关的口径，V1.7 设计澄清（T-009 开发）改写）：先校验当前库名为 `inkstone_test`（不符即失败、不做任何改动，CR-T-009 问题 7），再对**全部 51 张表（含禁删表与 `sys_region`）**执行 `TRUNCATE`，只保留 `flyway_schema_history`（全库无外键，顺序不限）；再执行 base（参数恢复默认值、行政区划、运营账号）与（`DEMO` 时）demo 种子——`sys_region` 是只读基础数据，随 base 种子整表恢复比维护排除名单更简单、也保证与种子一致。**T-013 的完整行政区划种子（约 3,500 行）须写成多行 `INSERT`（每条语句 ≤ 500 行）**，使重置耗时保持在秒级。之后：种子账号密码哈希按 bootstrap 规则重写（T-012）、知识片段补建（T-048）与可见来源快照重建（T-049），均经 `system/port/TestDataResetListener` 在 API-397 第 5 步执行；删除本环境 Redis 键（`ink:test:*`，含时钟 `ink:test:clock` 与模拟开关）；清空 `/inkstone-test` 虚拟主机的队列。重置期间拒绝其他请求（返回 50301）。请求带 `fixtures` 时在种子之后执行夹具，带 `clock_at` 时把时钟设为该时刻（V1.4 设计澄清 RISK-07 ②：下限 `2026-10-01T00:00:00+08:00`，允许早于种子最晚时刻；此时少量种子行的时刻晚于时钟，种子不含截止时刻与交易数据，不影响业务判定）。`DEMO` 重置在种子之后按实际文件重新回填 `sys_file` 演示图片行的 `sha256` / `size_bytes`（种子中为占位值，V1.4，CR-T-003 偏差 ⑧）。
- **base 必须在所有环境加载**：应用启动依赖 `sys_param`（`spring.flyway.locations` 默认包含 `classpath:db/migration,classpath:db/seed/base`，dev / test / demo profile 再追加 `classpath:db/seed/demo`；已落实到 architecture.md 8.1）。
- **密码不入库、不入文档**：运营与预置商家的 `password_hash` 种子为 NULL；应用在 demo / test / dev 启动时，若环境变量 `INKSTONE_BOOTSTRAP_OPS_PASSWORD`、`INKSTONE_BOOTSTRAP_MERCHANT_PASSWORD` 存在，则只对 `password_hash IS NULL` 的种子账号写入 BCrypt 哈希（已有密码不覆盖）。
- **不预置买家**：演示前由演示者用手机号验证码注册（演示验证码直接显示，不计步），既满足 G-1「买家已登录、有默认地址」，也不与 REQ-001-AC1「13800000001 未注册」冲突。
- **不预置 `kb_chunk`**：切片与向量由应用生成；种子直接插入的已通过档案与已发布条目需要应用提供「补建切片」能力（启动时对没有切片的可见来源补建；已登记于 architecture.md 3.5）。
- **图片文件**：种子只插入 `sys_file` 元数据（存储键 `public/demo/...`），对应的示例图片文件（C-05：虚构 / 自有版权示例图）由运维在 **T-003** 放入 `deploy/demo-assets/` 并在部署时复制到 files 卷（V1.2 归属更正，原写 T-001）。

### 8.2 种子内容与覆盖的场景
| 数据 | 内容（取自 ux-spec 6.13） | 覆盖 |
|---|---|---|
| 业务参数 | P-01 30、P-02 14400、P-03 10080、P-04 2880、P-05 10080、P-06 14400（分钟）、P-08 5.00（%）、P-09 5（笔）；范围按 PRD 4.3 | REQ-038；所有计时 |
| 运营账号 | `admin`、`ops02` | REQ-002；并发审核演示（REQ-012 / 040 异常表） |
| 商家与店铺 | 墨石斋（13800000101，客服时间每日 9:00–21:00，退货地址 2 个：宋城一路 12 号（默认）、金渡镇砚坑路 3 号）；青石居（13800000102，退货地址 1 个） | REQ-002-AC1；A-24；ux-spec 5.7.8 |
| 孤品（在售） | 墨石斋：G1 端溪麻子坑 蝠寿双全随形砚 ¥6,800.00、端溪老坑 · 蕉叶白随形砚 ¥3,680.00、端溪坑仔岩 · 青花荷叶砚 ¥12,800.00、端石 · 松鹤延年山子 ¥2,980.00、端石 · 卧牛镇纸 ¥1,680.00、端石 · 远山笔山 ¥580.00；青石居：乌金石 · 云龙随形茶盘 ¥4,600.00 | **G-1 演示前准备**（G1 在售、¥6,800.00、生效档案含坑口 / 石品 / 题材「五福捧寿」）；REQ-004 孤品精选 |
| 标准品 | 墨石斋：端石 · 素面淌池砚（习字款）6 寸 ¥168.00（库存 38）/ 8 寸 ¥238.00（15）；青石居：歙石 · 金星罗纹门字砚 4 寸 / 歙石 ¥280.00、6 寸 / 歙石 ¥360.00（仅剩 3）、端石两规格已售罄；乌金石 · 荷塘清趣储水茶盘 600×400 无底座 ¥1,280.00 / 鸡翅木底座 ¥1,580.00 | REQ-009（「¥X 起」「仅剩 N 件」「已售罄」规格）；REQ-025 |
| 文化档案 | 上述 10 件商品各 1 个已通过的 V1（G1 按 PRD 示例：端石，产自广东肇庆；坑口麻子坑；石品鱼脑冻、石眼；题材五福捧寿；寓意说明「砚额雕五只蝙蝠环绕寿桃，蝠与『福』谐音，寓意福寿双全」），审核时刻按 6.13.4 故事线（2026-11-20 17:05:00） | **G-5 (1)**：在售孤品 100% 有生效档案；在售标准品 3/3 有生效档案（≥ 80%） |
| 通用知识条目 | 9 条已发布占位：名砚与产地 · 端砚、歙砚；坑口 · 麻子坑；石品花纹 · 鱼脑冻、蕉叶白、石眼；形制 · 随形砚；雕刻题材与寓意 · 蝙蝠纹；石茶盘与摆件 · 乌金石茶盘。正文只复述 PRD 术语表与第 8 章 R-01～R-07 已列的要点，出处为对应的 R-xx 网址 | 导购 G-1 第 1～2 步的来源示例；**不满足** G-5 (1) 的「≥ 30 条、每类 ≥ 2 条」——这是运营的内容准备工作（REQ-013 规则 5），种子不代替运营核实 |

- G1 的商品描述、重量（不填，REQ-017-AC5）、G1 之外其他测试专用数据（G2 歙石、G7 档案与类目冲突、G8 注入文本、店铺简介注入等）**不放种子**：由测试工程师在 `tests/fixtures` 或测试知识库快照中准备（architecture.md 3.6 `tests/guide-eval/kb-snapshots`），避免演示数据带有测试用的异常内容。业务接口尚未提供、无法经接口准备的（如 1B 时的店铺简介，API-341 为 S3）用 test 夹具（8.1，PRE-10）。
- **6.13 故事线快照（S-A、S-B、S-C）不做成 SQL 种子**（D-Q2，按推荐执行，**待用户终审确认**，architecture.md 13.6）：快照含订单、支付、售后、退款、结算、批次等大量派生字段（如冲减后的基数、自动确认暂停顺延），手写 SQL 容易与业务规则不一致；建议测试工程师在 P4 用 `test` profile 的测试辅助接口与可推进时钟（API-404，配合 API-397 `clock_at` 从故事线起点日期开始；PRE-10 补齐）按 6.13.4 故事线重放生成，结果与 6.13.6 汇总表核对。

### 8.3 待用户终审确认的种子事项（2026-11-26）
| 编号 | 事项 | 当前执行方式（按推荐） |
|---|---|---|
| D-Q1 | 9 条通用知识条目占位 | 以「已发布」放入 `R__demo_04_knowledge.sql`，正文只复述 PRD 已列要点，并在条目备注中注明「待运营核实出处」；≥ 30 条的内容基线仍是运营的内容准备工作（REQ-013 规则 5） |
| D-Q2 | 6.13 故事线快照（S-A、S-B、S-C） | 不做成 SQL 种子；由测试工程师在 P4 / P6 用测试辅助接口（system.md API-397～API-406，可推进时钟为 API-404）重放生成 |
| D-Q3 | 演示图片 | 种子只插 `sys_file` 元数据；T-003 准备占位示例图（虚构 / 自有版权，C-05）放入 `deploy/demo-assets/`（V1.2 归属更正，原写 T-001） |

## 9. 迁移与演进策略
- **工具与位置**：Flyway（随应用启动执行，也可 `.\mvnw.cmd -Pdev flyway:migrate`），版本迁移在 `backend/src/main/resources/db/migration`，种子在 `db/seed/{base,demo}`（第 8 节）。
- **基线**：T-001 由后端开发把本目录 `schema.sql` 原样复制为 `V202612010900__baseline.sql`（时间取实际提交时刻），去掉文件头的 `SET` 语句之外不做改动；之后 `schema.sql` 与第 4 节随每个改表迁移同步更新（coding-standards.md 5-14，走设计澄清）。
- **命名**：`V{yyyyMMddHHmm}__{英文短描述}.sql`（如 `V202612101530__add_xxx_to_trd_order.sql`）；一个任务可有多个文件；同一时刻冲突时顺延一分钟。
- **不可变**：已合入 develop 的迁移脚本不修改，修正一律新增脚本；种子 `R__` 脚本可修改（修改后在下次迁移时重新执行，脚本本身保持幂等）。
- **演进规则**：
  - 加列：新列可空或带默认值，先发布能读写新列的应用，再在后续迁移补 NOT NULL / CHECK；
  - 新增枚举值：同一迁移内 `ALTER TABLE … DROP CHECK …; ADD CONSTRAINT … CHECK (…)`，并在第 5 节末尾追加编码与修订记录（1.6）；
  - 删除或改名列、改表名：首期禁止（要用时先走设计澄清或变更单，按「加新列 → 双写 → 迁移数据 → 删旧列」分多个迁移完成）；
  - 禁删表（1.3）的数据迁移只能 `INSERT` / `UPDATE`，不得 `DELETE`。
- **回滚**：不写自动回滚脚本。演示 / 测试环境回滚 = 停应用 → 用 `deploy/scripts/restore.ps1` 恢复迁移前的备份（每日 02:00 自动备份；发布前手动备份一次）→ 部署上一版本镜像。开发环境可直接删库重建（`flyway clean` 只在 dev profile 允许）。
- **验证**：每个迁移在 Testcontainers MySQL 8.4 上随集成测试执行（`.\mvnw.cmd verify`）；演示环境升级前在 test 环境先执行一遍。
- **数据量与性能**：全部表为演示级规模（第 3 节预估量），不分区、不分表；保留期清理按 4.52 分批删除。若迁移到云主机（architecture.md 7.5），用备份恢复，不需要迁移脚本改动。
