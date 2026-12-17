# 测试用例分册一：账号、商品、文化内容、入驻与客户端 — 砚台文化电商平台

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.6 |
| 状态 | 已评审 |
| 负责角色 | 测试工程师 |
| 依据 | PRD V1.4（含 CHG-001～004）；交互说明 ux-spec V1.2 及 pages 分册；接口设计 api.md V1.4 及 api/account（V1.1）、catalog、product、culture、shop、system（V1.4）分册（api.md V1.5）；architecture.md V1.4；设计澄清 PRE-10（api/system.md 第 7 节，API-404～406）；设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07）；设计澄清 RQ-15；设计澄清（T-009 开发、CR-T-009）：api/system.md V1.7（API-397 / API-398）、database.md V1.7 4.47；**V1.6：PRD V1.5（CHG-005：NFR-021、REQ-008-AC7～AC12）、api/system.md V1.13 的 4.5、architecture.md V1.19 的 ADR-017 与 13.25、ux-spec 分册 B V1.4 的 PG-054** |
| 所属总纲 | `docs/06-test/test-cases.md`（测试策略、通用判定规则、准入准出、覆盖矩阵、NFR 用例均以总纲为准） |
| 本分册范围 | REQ-001～REQ-015、REQ-038～REQ-041、REQ-044 |
| 编号段 | TC-001～TC-199（已用完）；**CHG-005 新增用例按总纲 3.1「TC-900～TC-999 预留给后续变更新增」取 TC-900～TC-920（V1.6，详见第 5 节）**；后续新增分册一用例继续从 TC-921 取；NFR 用例 TC-200～TC-299 写在总纲第 7 节 |
| 更新日期 | 2026-12-17 |

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-12-03 | 初稿：20 条需求、104 条验收标准（含已废弃的 REQ-044-AC5，有效 103 条）的用例 194 条 | 测试工程师 | CHG-001～003 已体现于 PRD V1.3 |
| V1.0 | 2026-12-03 | 用户确认 P4 迭代计划，状态改为「已评审」 | 项目经理 | — |
| V1.1 | 2026-12-03 | 变更用例调整：(1) CHG-004（PRD V1.4）：TC-052 改为 REQ-005-AC9 的用例；TC-051 判定范围改为价格区块与售后配送说明区（AC6 修改）；TC-187 按修改后的 REQ-044-AC1 清单重写；新增 TC-195（REQ-038-AC5）；TC-164 注明 P-09 下调行为见 TC-195；移出项按变更单 1.4 口径执行（TC-007、TC-009 锁定期内可获取验证码且计次；TC-184 删除默认退货地址后由排序第一的地址接任），去掉「待澄清」；(2) 设计澄清 PRE-10：TC-003、004、005、007、009、020、021、025 改用 API-404 推进时钟（不再真实等待，去掉 @slow）；TC-005 增加跨日检查；TC-089、TC-104 用 API-406 放宽通用 IP 限流；TC-145 用 API-397 夹具 `REQ014_SHOP_STORY` 预置店铺简介；(3) 用户决定：TC-191 Windows 10 不验收，标「不适用」；TC-066 在 S4 验收 | 测试工程师 | CHG-004；设计澄清 PRE-10 |
| V1.2 | 2026-12-05 | 设计澄清同步（用例数不变，仍 195 条）：(1) RQ-14 关闭：TC-005 `clock_at` 改为「不早于 `CLOCK_AT_MIN`」口径；(2) api.md V1.4 1.7「请求金额必须是 JSON 字符串」：TC-077 价格全部以字符串发送并补 JSON 数字、科学计数法、空串，断言 `field=price`、`code=INVALID`；TC-093 补库存传字符串（字段类型错误 → 40001 + 字段，2.2）；TC-061 补接口字段码 `PRICE_RANGE` 与 `min_price` / `max_price` 格式非法；(3) TC-078 网关 / 应用内 41301 措辞；(4) TC-166 的 `data.current_value` 断言标「待澄清」判定项（总纲 RQ-15，api.md 2.5 未登记 25409 的 `data`）；本分册约定第 1 条补失败响应结构引用 | 测试工程师 | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07） |
| V1.3 | 2026-12-05 | 设计澄清 RQ-15 同步（同日追加；用例数不变，仍 195 条）：TC-166 撤销「待澄清判定项」，按 api.md V1.5 2.5 断言 25409 `data.current_value`（string）为胜方写入的新值 | 测试工程师 | 设计澄清 RQ-15 |
| V1.4 | 2026-12-09 | 设计澄清（T-009 开发、CR-T-009）同步（用例数不变，仍 195 条）：(1) 约定第 3 条：API-398 按参数单位（P-10 `item` 的 `resend_interval` 与 P-13 为秒，P-11 `lock_duration` / `max_failures` 子项，P-12 / P-18 只经 API-400），API-398 越界放宽可调范围的执行顺序约束，T-012 合入前「重置 → 重启应用」（tasks.md V1.9 R-20）；(2) TC-162、TC-164、TC-166（REQ-038-AC3 / AC4，25001 边界与默认值）补前置条件：在 API-397 重置后、未调用 API-398 前执行（总纲 5.1） | 测试工程师 | 设计澄清（T-009 开发、CR-T-009） |
| V1.5 | 2026-12-16 | 设计澄清（T-010 开发、CR-T-010 三轮；api/system.md V1.12、api.md V1.13、architecture.md 13.21～13.24）同步（用例 195 → **199 条**，新增 TC-196～TC-199）：(1) **TC-078 改写**：缩略图改 JPEG；新增 26009（jpg / png 5100 万、webp 1600 万像素，边长 20,000，`data.suggested_side_px` 按比例计算）与 8192 × 6144 通过、动图 webp / CMYK JPEG / 无视频轨 mp4 → 26008、.mov / HEIC → 26001；(2) 新增 TC-196 缩略图规则（JPEG、EXIF 方向转正与宽高取显示方向、透明底白色、不放大、长条图清晰）、TC-197 上传按账号限流与同时处理 3 个上限（42901）、TC-198 恶意图片 20 秒内 26008 且他人单张上传仍成功、TC-199 私有文件签名过期 / 篡改 / 跨账号（26404）；(3) 约定新增第 7 条：上传类用例的限流规避、API-406 不覆盖上传限流、API-397 重置清除计数、样本由脚本生成不提交大文件；(4) 总表与第 4 节同步 | 测试工程师 | 设计澄清（T-010） |
| V1.6 | 2026-12-17 | 变更用例调整（CHG-005 已批准，PRD V1.5 NFR-021、REQ-008-AC7～AC12；api/system.md V1.13 4.5、architecture.md V1.19 13.25；ux-spec 分册 B V1.4）（用例 199 → **220 条**，新增 TC-900～TC-920 共 21 条，编号按总纲 3.1 预留段 TC-900～TC-999 取下一个可用编号）：(1) 新增 TC-900～TC-920，覆盖 AC7（TC-900～902）、AC8（TC-903～905）、AC9（TC-906、TC-907）、AC10（TC-908～911）、AC11（TC-912～914）、AC12（TC-915～918），另 TC-919（PG-054 隐私政策首段文案，NFR-021 告知）、TC-920（真实手机视频上线前人工验证，不入库）；(2) **修改 TC-196**：原图不再与上传字节一致，改为像素逐值与方向一致，新增带方向 png（S6 / S6b）；**修改 TC-198**：M1 改用大量扫描段的 jpg，新增快速成功类样本（步骤 6），M2 须结构完整；**修改 TC-078**：样本须结构完整、新增截断样本与「同时截断且超像素上限返回 26008」；核对 TC-197、TC-199（无字节比较，补核对说明）；(3) **关闭 RQ-17**：签名过期使用可注入时钟，TC-199 第 6 步用 API-404 验证，去掉「无法验证记阻塞」分支；(4) 第 5 节给出共用判定口径（断言只剩白名单内容、像素逐值、音视频逐字节、ICC 自身字段除外、不搜 Lavc / x264）与样本构造方法（脚本运行时生成，不提交真实照片或视频，不依赖本机旧脚本）；(5)「存储目录不可写」标明恢复步骤与命令未实测；(6) 总表、第 4 节同步 | 测试工程师 | CHG-005 |

---

## 1. 本分册约定
1. **判定口径**：接口类用例按错误码 `code` 判定，不按文案判定（api.md 2.1）；页面类用例按 PRD「提示语义」与可观察结果判定。字段格式错误统一为 40001 + `errors[]`（`data` 为 `null`）；请求体字段类型错误、JSON 语法错误、失败响应 `data` 键等通用口径见总纲 4.1（api.md V1.4 1.4、2.2、2.5）；请求中的金额一律以 JSON 字符串发送。
2. **定时类**按总纲 4.2（截止时刻 + 30 秒之后查看结果必须已发生；截止时刻之前查看必须尚未发生）。**导购类**（标注「导购·3 次」的用例）按总纲 4.3：每次在新会话执行，3 次都通过才算通过，不重跑，记录版本锁定信息。**知识库生效**按「变化时刻 T + 5 分钟之后」提问或查看（P-14）。**站内消息**按「操作后 5 秒内出现」判定（总纲 4.4，CHG-003 决定）。
3. **数据准备**：每个用例文件开始前调用 API-397 重置（`dataset` 见用例前置条件；需要时带 `clock_at`、`fixtures`）；需要缩短时长参数时调用 API-398（只在 `test` 环境；**按参数单位**取正整数——P-01～P-06 分钟、P-09 笔；P-10 须带 `item`：`ttl` 分钟 / `resend_interval` 秒 / `daily_limit` 次；P-11 `item` 为 `lock_duration` 分钟（缺省）/ `max_failures` 次；P-13 秒；P-07 随 P-03；P-12 / P-18 只经 API-400；api/system.md V1.7）。API-398 对 P-01～P-09 设越界值会放宽 `sys_param` 的可调范围直到下一次 API-397，因此**范围类用例（TC-162、TC-164、TC-166）在重置后、未调用 API-398 前执行**（总纲 5.1）；T-012 合入前 API-397 重置后需重启应用种子商家 / 运营账号才能密码登录（总纲 1.5 第 4 条，R-20）；需要跨越时长时用 **API-404 推进时钟**（只能前进，必要时带 `run_jobs=["DEADLINE_SCAN"]` 立即执行扫描）；短信失败用 API-405；并发前用 API-406 放宽通用 IP 限流。用例结束后由下一次 API-397 恢复全部覆盖（PRE-10）。G1、墨石斋、青石居、砚友0001 等示例数据取自 ux-spec 6.13；其他测试数据由测试前置脚本经业务接口创建（`tests/fixtures/`）。
4. **账号**：买家 A = 13800000001（砚友0001），买家 B = 13800000002（砚友0002）；商家墨石斋 13800000101、青石居 13800000102（密码 = 环境变量 `INKSTONE_BOOTSTRAP_MERCHANT_PASSWORD`）；运营 admin、ops02。
5. **自动化列**：`是（路径）` 表示计划实现为可重复执行的自动化测试；`是 @slow` 表示需要真实等待（≥ 5 分钟）的慢速用例，进入夜间回归套件——V1.1 起凡是随注入时钟变化的时长（验证码有效期 / 间隔 / 当日次数、登录锁定、后台空闲与绝对时长、截止时刻）一律用 API-404 推进，不再真实等待；只有按真实时间运作的机制（知识库可见快照刷新与 P-14 判定、P-13、Redis 键过期）保留 @slow；`部分` 表示接口部分自动化、视觉或安装部分手动；`否` 写明原因。
6. **Sprint** 指用例首次可执行的迭代；之后每个迭代的回归范围见总纲 3.4。
7. **上传类用例（TC-078、TC-196～TC-199 及所有批量上传的用例）**（api.md 1.14、api/system.md 4.4，V1.12 / V1.13）：(1) 上传接口 API-393 有**按「端 + 账号」的限流**（买家 20 次 / 分、商家与运营 60 次 / 分，超过 42901），另有每账号同时处理中不超过 3 个；**API-406 只放宽通用 IP 限流，不能放宽上传限流**；**API-397 重置会清除上传限流计数**。因此批量上传的用例须：每批不超过限额（买家 20、商家 / 运营 60 次 / 分，通过用途校验后无论成败都计 1 次），或在批与批之间调用 API-397、或分散到多个账号，或按总纲 5.3 先删除 `ink:test:rl:upload:*` 键；同时发起的请求不超过 3 个（TC-197 除外，它专门验证上限）。(2) **样本由脚本在运行时生成**（放在系统临时目录，用后删除），**不向仓库提交图片 / 视频大文件**；样本须使「大小」不先于被测规则触发（如 8192 × 6144 样本用平滑渐变，保证 ≤ 10MB；纯色大尺寸 png 压缩后很小）。(3) 多个用例并行执行时，上传限流与 3 个上限互相干扰，上传类用例同一时刻只在一个账号、一个进程里执行，或各用例使用不同账号。**(4) CHG-005 起（V1.6）**：所有上传的样本须**结构完整**（jpg 有 EOI、png 有 IEND、webp 的 RIFF 长度正确、mp4 有完整采样表），否则会得到 26008 而不是预期的成功；成功用例比较上传与下载内容时**不得按字节或 `sha256` 比较**，一律用第 5.1 节的口径（像素逐值、方向值、结构白名单）；`size_bytes`、`sha256` 是保存后文件的值。

## 2. 用例总表
类型：功能 / 异常 / 边界 / 权限 / 安全 / 兼容（总纲 2.3 扩展）；结果：通过 / 失败（BUG-xxx）/ 阻塞 / 未执行

| 编号 | 模块 | 标题 | 关联验收标准 | 优先级 | 类型 | Sprint | 自动化 | 第1轮 | 第2轮 |
|---|---|---|---|---|---|---|---|---|---|
| TC-001 | 账号 | 新手机号验证码登录自动注册并回到原页面 | REQ-001-AC1 | P0 | 功能 | 1A | 是（tests/e2e/buyer/login.spec.ts） | | |
| TC-002 | 账号 | 获取验证码显示演示验证码并 60 秒倒计时 | REQ-001-AC2 | P0 | 功能 | 1A | 是（tests/e2e/buyer/login.spec.ts、tests/api/account/sms-code.spec.ts） | | |
| TC-003 | 账号 | 验证码超过 5 分钟过期不能登录 | REQ-001-AC3 | P0 | 异常 | 1A | 是（tests/api/account/sms-login.spec.ts；API-404） | | |
| TC-004 | 账号 | 验证码有效期内使用成功、旧验证码失效 | REQ-001-AC3 | P1 | 边界 | 1A | 是（tests/api/account/sms-login.spec.ts；API-404） | | |
| TC-005 | 账号 | 当日第 10 次可获取、第 11 次提示上限 | REQ-001-AC5 | P0 | 边界 | 1A | 是（tests/api/account/sms-code.spec.ts；API-404） | | |
| TC-006 | 账号 | 游客点立即购买登录后直接进入确认订单页 | REQ-001-AC6 | P0 | 功能 | 1A | 是（tests/e2e/buyer/login-redirect.spec.ts） | | |
| TC-007 | 账号 | 连续 5 次验证码错误锁定 15 分钟 | REQ-001-AC8 | P0 | 异常 | 1A | 是（tests/api/account/login-lock.spec.ts；API-404） | | |
| TC-008 | 账号 | 第 4 次失败后成功登录清零失败计数 | REQ-001-AC8 | P1 | 边界 | 1A | 是（tests/api/account/login-lock.spec.ts） | | |
| TC-009 | 账号 | 连续 5 次密码错误锁定，锁定期内任何方式都不能登录 | REQ-001-AC4 | P0 | 异常 | S2 | 是（tests/api/account/login-lock.spec.ts；API-404） | | |
| TC-010 | 账号 | 设置密码规则校验与密码登录 | REQ-001-AC7 | P0 | 功能 | S2 | 是（tests/e2e/buyer/security.spec.ts） | | |
| TC-011 | 账号 | 密码长度与组成边界 | REQ-001-AC7 | P1 | 边界 | S2 | 是（tests/api/account/password.spec.ts） | | |
| TC-012 | 账号 | 未勾选协议不注册 | REQ-001-AC1 | P1 | 异常 | 1A | 是（tests/api/account/sms-login.spec.ts） | | |
| TC-013 | 账号 | 手机号格式错误不可获取验证码 | REQ-001-AC2 | P1 | 异常 | 1A | 是（tests/e2e/buyer/login.spec.ts） | | |
| TC-014 | 账号 | 未设置密码的账号用密码登录 | REQ-001-AC4 | P1 | 异常 | S2 | 是（tests/api/account/password.spec.ts） | | |
| TC-015 | 账号 | 重复点击「登录」只处理一次 | REQ-001-AC1 | P2 | 异常 | 1A | 是（tests/e2e/buyer/login.spec.ts） | | |
| TC-016 | 账号 | 「7 天内免登录」与会话 Cookie 属性 | REQ-001-AC1 | P1 | 功能 | 1A | 是（tests/api/account/session.spec.ts） | | |
| TC-017 | 账号 | 商家密码登录进入后台首页显示店铺名 | REQ-002-AC1 | P0 | 功能 | 1A | 是（tests/e2e/merchant/login.spec.ts） | | |
| TC-018 | 账号 | 运营与商家账号互不能登录对方后台 | REQ-002-AC2 | P0 | 权限 | 1A | 是（tests/api/account/backend-login.spec.ts） | | |
| TC-019 | 账号 | 买家手机号登录商家后台提示未开通 | REQ-002-AC2 | P1 | 异常 | 1A | 是（tests/api/account/backend-login.spec.ts） | | |
| TC-020 | 账号 | 商家 2 小时无操作后操作提示登录已过期 | REQ-002-AC3 | P0 | 异常 | 1A | 是（tests/e2e/merchant/idle-timeout.spec.ts；API-404） | | |
| TC-021 | 账号 | 后台轮询请求不刷新空闲计时、主动操作刷新计时 | REQ-002-AC3 | P1 | 边界 | 1A | 是（tests/api/account/idle-timeout.spec.ts；API-404） | | |
| TC-022 | 账号 | 未登录打开运营后台审核页，登录后回到原页面 | REQ-002-AC4 | P0 | 功能 | 1A | 是（tests/e2e/ops/login-redirect.spec.ts） | | |
| TC-023 | 账号 | 演示环境商家后台没有验证码登录且绕过页面也失败 | REQ-002-AC5 | P0 | 安全 | 1A | 是（tests/api/account/backend-login.spec.ts） | | |
| TC-024 | 账号 | 三端 Cookie 隔离 | REQ-002-AC2 | P0 | 安全 | 1A | 是（tests/api/account/session.spec.ts） | | |
| TC-025 | 账号 | 商家后台连续 5 次密码错误锁定 | REQ-002-AC1 | P1 | 异常 | 1A | 是（tests/api/account/backend-login.spec.ts；API-404） | | |
| TC-026 | 账号 | 店铺已冻结时商家仍可登录且只读受限 | REQ-002-AC1 | P2 | 功能 | S4 | 是（tests/api/account/backend-login.spec.ts） | | |
| TC-027 | 账号 | 首条地址自动设为默认 | REQ-003-AC1 | P0 | 功能 | 1A | 是（tests/e2e/buyer/address.spec.ts） | | |
| TC-028 | 账号 | 默认地址唯一；删除默认地址后不自动指定 | REQ-003-AC1 | P1 | 功能 | 1A | 是（tests/api/account/address.spec.ts） | | |
| TC-029 | 账号 | 第 20 条可保存、第 21 条提示上限 | REQ-003-AC2 | P0 | 边界 | 1A | 是（tests/api/account/address.spec.ts） | | |
| TC-030 | 账号 | 19 条时并发新增 2 条不超过 20 条 | REQ-003-AC2 | P2 | 边界 | 1A | 是（tests/api/account/address.spec.ts） | | |
| TC-031 | 账号 | 修改 / 删除地址不影响已提交订单的地址快照 | REQ-003-AC3 | P0 | 功能 | 1A | 是（tests/api/account/address-snapshot.spec.ts） | | |
| TC-032 | 账号 | 地址字段校验边界 | REQ-003-AC4 | P0 | 边界 | 1A | 是（tests/api/account/address.spec.ts） | | |
| TC-033 | 账号 | 篡改地址标识读写他人地址 | REQ-003-AC1 | P0 | 安全 | 1A | 是（tests/api/security/ownership.spec.ts） | | |
| TC-034 | 账号 | 确认订单页新增地址后自动选中 | REQ-003-AC1 | P1 | 功能 | 1A | 是（tests/e2e/buyer/checkout-address.spec.ts） | | |
| TC-035 | 账号 | 地址字段按 Unicode 码点计长（扩展区汉字） | REQ-003-AC4 | P2 | 边界 | 1A | 是（tests/api/account/address.spec.ts） | | |
| TC-036 | 商品浏览 | 类目页分页与默认排序 | REQ-004-AC1 | P0 | 功能 | 1A | 是（tests/api/catalog/category.spec.ts、tests/e2e/buyer/category.spec.ts） | | |
| TC-037 | 商品浏览 | 页码超出范围显示最后一页 | REQ-004-AC1 | P1 | 边界 | 1A | 是（tests/api/catalog/category.spec.ts） | | |
| TC-038 | 商品浏览 | 已被拍下的孤品在类目页显示角标 | REQ-004-AC2 | P0 | 功能 | 1A | 是（tests/e2e/buyer/category.spec.ts） | | |
| TC-039 | 商品浏览 | 已售出孤品不出现在首页和类目页 | REQ-004-AC3 | P0 | 功能 | 1A | 是（tests/api/catalog/category.spec.ts） | | |
| TC-040 | 商品浏览 | 价格升序 / 降序，多规格按最低价参与排序 | REQ-004-AC4 | P0 | 功能 | 1A（多规格 S2） | 是（tests/api/catalog/category.spec.ts） | | |
| TC-041 | 商品浏览 | 列表展示范围（下架、违规下架、冻结店铺、草稿、售罄标准品） | REQ-004-AC3 | P1 | 功能 | 1A（违规 / 冻结 S4，售罄 S2） | 是（tests/api/catalog/listing-scope.spec.ts） | | |
| TC-042 | 商品浏览 | 首页孤品精选与新品上架模块 | REQ-004-AC1 | P1 | 功能 | 1A | 是（tests/api/catalog/home.spec.ts） | | |
| TC-043 | 商品浏览 | 空类目与加载失败 | REQ-004-AC1 | P2 | 异常 | 1A（导购入口 1B） | 是（tests/e2e/buyer/category.spec.ts） | | |
| TC-044 | 商品浏览 | 商品卡片展示：两行省略、价格格式、扩展区汉字 | REQ-004-AC1 | P2 | 边界 | 1A | 是（tests/e2e/buyer/category.spec.ts） | | |
| TC-045 | 商品浏览 | 非法排序值与类目值 | REQ-004-AC4 | P2 | 异常 | 1A | 是（tests/api/catalog/category.spec.ts） | | |
| TC-046 | 商品浏览 | 网页端看图：全屏、放大到原图、切换到第 5 张 | REQ-005-AC1 | P0 | 功能 | 1A | 是（tests/e2e/buyer/product-detail.spec.ts） | | |
| TC-047 | 商品浏览 | 文化故事只显示生效版本 V1 | REQ-005-AC2 | P0 | 功能 | 1A | 是（tests/api/catalog/product-detail.spec.ts） | | |
| TC-048 | 商品浏览 | 已售出孤品详情页 | REQ-005-AC3 | P0 | 功能 | 1A | 是（tests/e2e/buyer/product-detail.spec.ts） | | |
| TC-049 | 商品浏览 | 已下架商品详情页只显示「该商品已下架」 | REQ-005-AC4 | P0 | 功能 | 1A | 是（tests/api/catalog/product-detail.spec.ts、tests/e2e/buyer/product-detail.spec.ts） | | |
| TC-050 | 商品浏览 | 手机 375px 详情页：无横向滚动、双指缩放、底部固定购买按钮 | REQ-005-AC5 | P0 | 兼容 | 1A | 是（tests/e2e/mobile/product-detail.spec.ts） | | |
| TC-051 | 商品浏览 | 孤品七天无理由强提示的位置、完整性与样式 | REQ-005-AC6 | P0 | 功能 | 1A | 部分（tests/e2e/buyer/unique-notice.spec.ts；样式区别人工复核） | | |
| TC-052 | 商品浏览 | 商品描述写「支持七天无理由」时：属性区不变、描述区原样展示 | REQ-005-AC9 | P0 | 功能 | 1A | 是（tests/e2e/buyer/unique-notice.spec.ts） | | |
| TC-053 | 商品浏览 | 已锁定、已售出孤品仍显示强提示 | REQ-005-AC7 | P0 | 功能 | 1A | 是（tests/e2e/buyer/unique-notice.spec.ts） | | |
| TC-054 | 商品浏览 | 标准品显示「支持七天无理由退货」且无孤品提示 | REQ-005-AC8 | P0 | 功能 | S2 | 是（tests/e2e/buyer/unique-notice.spec.ts） | | |
| TC-055 | 商品浏览 | 不存在、已删除、草稿商品显示「商品不存在」 | REQ-005-AC4 | P1 | 异常 | 1A | 是（tests/api/catalog/product-detail.spec.ts） | | |
| TC-056 | 商品浏览 | 图片加载失败显示占位图与「点击重试」 | REQ-005-AC1 | P2 | 异常 | 1A | 是（tests/e2e/buyer/product-detail.spec.ts） | | |
| TC-057 | 商品浏览 | 违规下架或店铺冻结的商品详情页 | REQ-005-AC4 | P1 | 功能 | S4 | 是（tests/api/catalog/product-detail.spec.ts） | | |
| TC-058 | 商品浏览 | 按生效档案雕刻题材搜索 | REQ-006-AC1 | P1 | 功能 | S2 | 是（tests/api/catalog/search.spec.ts） | | |
| TC-059 | 商品浏览 | 关键词 + 价格区间 + 类型组合筛选 | REQ-006-AC2 | P1 | 功能 | S2 | 是（tests/api/catalog/search.spec.ts） | | |
| TC-060 | 商品浏览 | 无结果时「让 AI 导购帮你找」带入关键词 | REQ-006-AC3 | P1 | 功能 | S2 | 是（tests/e2e/buyer/search.spec.ts） | | |
| TC-061 | 商品浏览 | 最低价高于最高价不执行筛选 | REQ-006-AC4 | P1 | 异常 | S2 | 是（tests/e2e/buyer/search.spec.ts） | | |
| TC-062 | 商品浏览 | 关键词为空、30 / 31 字、特殊字符 | REQ-006-AC1 | P1 | 安全 | S2 | 是（tests/e2e/buyer/search.spec.ts、tests/api/catalog/search.spec.ts） | | |
| TC-063 | 商品浏览 | 石种、只看可购买、多条件交集与相关度排序 | REQ-006-AC2 | P2 | 功能 | S2 | 是（tests/api/catalog/search.spec.ts） | | |
| TC-064 | 商品浏览 | 搜索结果展示范围与店铺名匹配 | REQ-006-AC2 | P2 | 功能 | S2 | 是（tests/api/catalog/search.spec.ts） | | |
| TC-065 | 商品浏览 | 从详情页进入店铺主页显示全部在售商品 | REQ-007-AC1 | P1 | 功能 | S3 | 是（tests/e2e/buyer/shop.spec.ts） | | |
| TC-066 | 商品浏览 | 已冻结店铺主页显示「店铺暂停营业」 | REQ-007-AC2 | P1 | 功能 | S4（用户决定，总纲 9.4） | 是（tests/e2e/buyer/shop.spec.ts） | | |
| TC-067 | 商品浏览 | 店铺不存在、店铺无在售商品 | REQ-007-AC1 | P2 | 异常 | S3 | 是（tests/api/catalog/shop.spec.ts） | | |
| TC-068 | 商品浏览 | 店铺主页展示字段 | REQ-007-AC1 | P2 | 功能 | S3 | 是（tests/e2e/buyer/shop.spec.ts） | | |
| TC-069 | 商品管理 | 发布砚台孤品并上架 | REQ-008-AC1 | P0 | 功能 | 1A | 是（tests/e2e/merchant/unique-publish.spec.ts） | | |
| TC-070 | 商品管理 | 实物图不足 3 张不能上架 | REQ-008-AC2 | P0 | 异常 | 1A | 是（tests/api/product/publish.spec.ts） | | |
| TC-071 | 商品管理 | 上架时列出所有缺失字段 | REQ-008-AC2 | P1 | 异常 | 1A | 是（tests/api/product/publish.spec.ts） | | |
| TC-072 | 商品管理 | 已锁定孤品不能改价、下架、删除，可改描述 | REQ-008-AC3 | P0 | 功能 | 1A | 是（tests/api/product/state-ops.spec.ts、tests/e2e/merchant/unique-edit.spec.ts） | | |
| TC-073 | 商品管理 | 改价立即生效且不影响已提交订单 | REQ-008-AC4 | P0 | 功能 | 1A | 是（tests/api/product/price.spec.ts） | | |
| TC-074 | 商品管理 | 已产生订单的已下架商品不能删除 | REQ-008-AC5 | P0 | 异常 | 1A | 是（tests/api/product/state-ops.spec.ts） | | |
| TC-075 | 商品管理 | 草稿与从未下单的已下架商品可删除、在售不可删 | REQ-008-AC5 | P1 | 功能 | 1A | 是（tests/api/product/state-ops.spec.ts） | | |
| TC-076 | 商品管理 | 孤品「七天无理由」固定为不支持 | REQ-008-AC6 | P0 | 功能 | 1A | 是（tests/e2e/merchant/unique-edit.spec.ts） | | |
| TC-077 | 商品管理 | 价格与名称字段边界 | REQ-008-AC1 | P1 | 边界 | 1A | 是（tests/api/product/fields.spec.ts） | | |
| TC-078 | 商品管理 | 图片与视频上传规则 | REQ-008-AC1 | P1 | 边界 | 1A | 是（tests/api/system/upload.spec.ts） | | |
| TC-079 | 商品管理 | 商品状态操作矩阵（状态迁移） | REQ-008-AC3 | P1 | 功能 | 1A（违规下架 S4） | 是（tests/api/product/state-ops.spec.ts） | | |
| TC-080 | 商品管理 | 篡改商品标识操作他店商品 | REQ-008-AC1 | P0 | 安全 | 1A | 是（tests/api/security/ownership.spec.ts） | | |
| TC-081 | 商品管理 | 重复点击「上架」只处理一次 | REQ-008-AC1 | P2 | 异常 | 1A | 是（tests/api/product/state-ops.spec.ts） | | |
| TC-082 | 商品管理 | 下架与买家下单并发，以先完成者为准 | REQ-008-AC3 | P1 | 异常 | 1A | 是（tests/api/product/concurrency.spec.ts） | | |
| TC-083 | 商品管理 | 三个类目的类目属性校验 | REQ-008-AC1 | P1 | 边界 | 1A | 是（tests/api/product/fields.spec.ts） | | |
| TC-084 | 商品管理 | 商品列表按状态与类型筛选 | REQ-008-AC1 | P2 | 功能 | 1A（类型 S2） | 是（tests/api/product/list.spec.ts） | | |
| TC-085 | 商品管理 | 店铺冻结后商品写操作受限 | REQ-008-AC1 | P2 | 权限 | S4 | 是（tests/api/product/frozen.spec.ts） | | |
| TC-086 | 商品管理 | 2 × 2 规格自动生成 4 个 SKU | REQ-009-AC1 | P0 | 功能 | S2 | 是（tests/e2e/merchant/standard-publish.spec.ts） | | |
| TC-087 | 商品管理 | 规格维度、规格值与组合数边界 | REQ-009-AC1 | P1 | 边界 | S2 | 是（tests/api/product/spec.spec.ts） | | |
| TC-088 | 商品管理 | 下单扣减库存、取消回补 | REQ-009-AC2 | P0 | 功能 | S2 | 是（tests/api/product/stock.spec.ts） | | |
| TC-089 | 商品管理 | 库存 5 时 20 人并发下单 | REQ-009-AC3 | P0 | 功能 | S2 | 是（tests/api/product/stock-concurrency.spec.ts） | | |
| TC-090 | 商品管理 | 未选规格显示最低价「¥X 起」 | REQ-009-AC4 | P0 | 功能 | S2 | 是（tests/api/catalog/product-detail.spec.ts） | | |
| TC-091 | 商品管理 | 被未完成订单引用的规格值不能删除 | REQ-009-AC5 | P0 | 异常 | S2 | 是（tests/api/product/spec.spec.ts） | | |
| TC-092 | 商品管理 | 标准品再次进入确认订单页提交生成第 2 笔订单 | REQ-009-AC6 | P0 | 功能 | S2 | 是（tests/api/trade/standard-reorder.spec.ts） | | |
| TC-093 | 商品管理 | SKU 价格与库存字段边界 | REQ-009-AC1 | P1 | 边界 | S2 | 是（tests/api/product/spec.spec.ts） | | |
| TC-094 | 商品管理 | 买家端库存提示与售罄展示 | REQ-009-AC2 | P1 | 功能 | S2 | 是（tests/api/catalog/product-detail.spec.ts） | | |
| TC-095 | 商品管理 | 购买数量 1–99 且不超过库存 | REQ-009-AC2 | P1 | 边界 | S2 | 是（tests/e2e/buyer/sku-select.spec.ts） | | |
| TC-096 | 商品管理 | 商家保存库存时的乐观校验 | REQ-009-AC2 | P2 | 异常 | S2 | 是（tests/api/product/stock.spec.ts） | | |
| TC-097 | 商品管理 | 标准品基础字段差异（图 1–15 张、无承诺、七天无理由支持） | REQ-009-AC1 | P1 | 功能 | S2 | 是（tests/api/product/spec.spec.ts） | | |
| TC-098 | 商品管理 | 两个买家同一秒提交同一孤品 | REQ-010-AC1 | P0 | 功能 | 1A | 是（tests/api/trade/unique-lock.spec.ts） | | |
| TC-099 | 商品管理 | 支付超时自动取消并释放孤品 | REQ-010-AC2 | P0 | 功能 | 1A | 是（tests/api/trade/unique-lock.spec.ts） | | |
| TC-100 | 商品管理 | 买家取消订单后孤品立即释放 | REQ-010-AC3 | P0 | 功能 | 1A | 是（tests/e2e/buyer/unique-release.spec.ts） | | |
| TC-101 | 商品管理 | 支付后孤品已售出并从类目页消失 | REQ-010-AC4 | P0 | 功能 | 1A | 是（tests/api/trade/unique-lock.spec.ts） | | |
| TC-102 | 商品管理 | 同一确认订单页连续提交 3 次只生成 1 笔 | REQ-010-AC5 | P0 | 异常 | 1A | 是（tests/e2e/buyer/checkout-dup.spec.ts、tests/api/trade/checkout-dup.spec.ts） | | |
| TC-103 | 商品管理 | 待支付订单已达 5 笔再提交孤品 | REQ-010-AC6 | P0 | 边界 | 1A | 是（tests/api/trade/pending-limit.spec.ts） | | |
| TC-104 | 商品管理 | 100 个买家并发抢同一孤品 10 轮 | REQ-010-AC7 | P0 | 功能 | 1A | 是（tests/perf/unique-oversell.spec.ts） | | |
| TC-105 | 商品管理 | 4 笔待支付时从 2 个确认订单页并发提交 | REQ-010-AC8 | P0 | 边界 | 1A | 是（tests/api/trade/pending-limit.spec.ts） | | |
| TC-106 | 商品管理 | 已锁定孤品在购物车中不可勾选 | REQ-010-AC1 | P1 | 功能 | S2 | 是（tests/api/trade/cart-locked.spec.ts） | | |
| TC-107 | 商品管理 | 支付剩余时间倒计时精确到秒 | REQ-010-AC2 | P1 | 功能 | 1A | 是（tests/e2e/buyer/countdown.spec.ts） | | |
| TC-108 | 商品管理 | 停留详情页期间孤品被他人拍下 | REQ-010-AC1 | P1 | 异常 | 1A | 是（tests/e2e/buyer/unique-lock.spec.ts） | | |
| TC-109 | 商品管理 | 订单取消后到账的款项全额退回、孤品状态不受影响 | REQ-010-AC2 | P1 | 异常 | 1A | 是（tests/api/trade/late-payment.spec.ts） | | |
| TC-110 | 文化内容 | 提交完整档案生成待审核 V1 | REQ-011-AC1 | P0 | 功能 | 1A | 是（tests/e2e/merchant/archive.spec.ts） | | |
| TC-111 | 文化内容 | 含需佐证内容但参考依据为空 | REQ-011-AC2 | P0 | 异常 | 1A | 是（tests/api/culture/archive-submit.spec.ts） | | |
| TC-112 | 文化内容 | 档案字段必填与长度边界 | REQ-011-AC2 | P1 | 边界 | 1A | 是（tests/api/culture/archive-submit.spec.ts） | | |
| TC-113 | 文化内容 | 修改生效档案生成 V2 待审核，详情页仍为 V1 | REQ-011-AC3 | P0 | 功能 | 1A | 是（tests/api/culture/archive-revision.spec.ts） | | |
| TC-114 | 文化内容 | 已有修订版本时再次发起修改 | REQ-011-AC3 | P1 | 异常 | 1A | 是（tests/api/culture/archive-revision.spec.ts） | | |
| TC-115 | 文化内容 | 撤回待审核 V2 | REQ-011-AC4 | P0 | 功能 | 1A | 是（tests/api/culture/archive-revision.spec.ts） | | |
| TC-116 | 文化内容 | 放弃已驳回 V2 后再发起 V3 | REQ-011-AC5 | P0 | 功能 | 1A | 是（tests/e2e/merchant/archive.spec.ts） | | |
| TC-117 | 文化内容 | 档案版本状态迁移（含商品删除） | REQ-011-AC5 | P1 | 功能 | 1A | 是（tests/api/culture/archive-state.spec.ts） | | |
| TC-118 | 文化内容 | 违规下架商品不能提交档案 | REQ-011-AC1 | P2 | 异常 | S4 | 是（tests/api/culture/archive-submit.spec.ts） | | |
| TC-119 | 文化内容 | 重复点击「提交审核」只生成一条待审核 | REQ-011-AC1 | P1 | 异常 | 1A | 是（tests/api/culture/archive-submit.spec.ts） | | |
| TC-120 | 文化内容 | 篡改商品标识访问他店档案 | REQ-011-AC1 | P0 | 安全 | 1A | 是（tests/api/security/ownership.spec.ts） | | |
| TC-121 | 文化内容 | 审核通过 V1 后详情页展示并留痕 | REQ-012-AC1 | P0 | 功能 | 1A | 是（tests/e2e/ops/archive-review.spec.ts） | | |
| TC-122 | 文化内容 | 驳回 V2 后商家可见原因、详情页仍为 V1 | REQ-012-AC2 | P0 | 功能 | 1A | 是（tests/api/culture/archive-review.spec.ts） | | |
| TC-123 | 文化内容 | 驳回原因长度边界 | REQ-012-AC2 | P1 | 边界 | 1A | 是（tests/api/culture/archive-review.spec.ts） | | |
| TC-124 | 文化内容 | 修订版本差异高亮 | REQ-012-AC3 | P1 | 功能 | S2 | 是（tests/e2e/ops/archive-diff.spec.ts） | | |
| TC-125 | 文化内容 | 运营下线生效版本 | REQ-012-AC4 | P0 | 功能 | 1A | 是（tests/api/culture/archive-review.spec.ts） | | |
| TC-126 | 文化内容 | 两名运营同时审核同一份档案 | REQ-012-AC1 | P1 | 异常 | 1A | 是（tests/api/culture/archive-review.spec.ts） | | |
| TC-127 | 文化内容 | 审核期间商家撤回 | REQ-012-AC1 | P1 | 异常 | 1A | 是（tests/api/culture/archive-review.spec.ts） | | |
| TC-128 | 文化内容 | 审核列表默认内容与排序 | REQ-012-AC1 | P1 | 功能 | 1A | 是（tests/api/culture/archive-review.spec.ts） | | |
| TC-129 | 文化内容 | 审核结果站内消息 5 秒内送达商家 | REQ-012-AC2 | P1 | 功能 | S2 | 是（tests/api/message/archive-notice.spec.ts） | | |
| TC-130 | 文化内容 | 新建知识条目发布后买家可见 | REQ-013-AC1 | P0 | 功能 | 1A | 是（tests/e2e/ops/knowledge.spec.ts） | | |
| TC-131 | 文化内容 | 没有出处不能发布 | REQ-013-AC2 | P0 | 异常 | 1A | 是（tests/api/culture/knowledge.spec.ts） | | |
| TC-132 | 文化内容 | 条目字段边界与同分类重名 | REQ-013-AC2 | P1 | 边界 | 1A | 是（tests/api/culture/knowledge.spec.ts） | | |
| TC-133 | 文化内容 | 修订稿发布前买家仍看到原内容 | REQ-013-AC3 | P0 | 功能 | 1A | 是（tests/api/culture/knowledge.spec.ts） | | |
| TC-134 | 文化内容 | 条目下线后详情页显示「该条目已下线」 | REQ-013-AC4 | P0 | 功能 | 1A | 是（tests/api/culture/knowledge.spec.ts） | | |
| TC-135 | 文化内容 | 只有草稿可以删除 | REQ-013-AC4 | P1 | 异常 | 1A | 是（tests/api/culture/knowledge.spec.ts） | | |
| TC-136 | 文化内容 | 运营后台按标题、别名、分类、状态检索 | REQ-013-AC1 | P2 | 功能 | 1A | 是（tests/api/culture/knowledge.spec.ts） | | |
| TC-137 | 文化内容 | 买家访问草稿条目 | REQ-013-AC1 | P1 | 安全 | 1A | 是（tests/api/culture/knowledge.spec.ts） | | |
| TC-138 | 文化内容 | 知识条目状态迁移与并发操作 | REQ-013-AC4 | P2 | 功能 | 1A | 是（tests/api/culture/knowledge-state.spec.ts） | | |
| TC-139 | 文化内容 | 档案待审核时导购不引用 | REQ-014-AC1 | P0 | 功能 | 1B | 是（tests/guide-eval/cases/REQ-014-AC1.yaml） | | |
| TC-140 | 文化内容 | 审核通过 5 分钟后导购引用 V1 | REQ-014-AC2 | P0 | 功能 | 1B | 是 @slow（tests/guide-eval/cases/REQ-014-AC2.yaml） | | |
| TC-141 | 文化内容 | 修订版待审核时导购只引用生效版本 | REQ-014-AC3 | P0 | 功能 | 1B | 是（tests/guide-eval/cases/REQ-014-AC3.yaml） | | |
| TC-142 | 文化内容 | 修订版通过 5 分钟后导购改引用 V2 | REQ-014-AC4 | P0 | 功能 | 1B | 是 @slow（tests/guide-eval/cases/REQ-014-AC4.yaml） | | |
| TC-143 | 文化内容 | 生效版本下线 5 分钟后导购不再引用 | REQ-014-AC5 | P0 | 功能 | 1B | 是 @slow（tests/guide-eval/cases/REQ-014-AC5.yaml） | | |
| TC-144 | 文化内容 | 商品描述中的说法不被导购复述 | REQ-014-AC6 | P0 | 功能 | 1B | 是（tests/guide-eval/cases/REQ-014-AC6.yaml） | | |
| TC-145 | 文化内容 | 店铺简介中的说法不被导购复述 | REQ-014-AC7 | P0 | 功能 | 1B | 是（tests/guide-eval/cases/REQ-014-AC7.yaml；夹具 REQ014_SHOP_STORY） | | |
| TC-146 | 文化内容 | 商品下架超过 5 分钟后档案不再被引用 | REQ-014-AC8 | P0 | 功能 | 1B | 是 @slow（tests/guide-eval/cases/REQ-014-AC8.yaml） | | |
| TC-147 | 文化内容 | 历史对话中已下线来源与已更新来源 | REQ-014-AC9 | P0 | 功能 | S2 | 是（tests/e2e/buyer/guide-history-source.spec.ts） | | |
| TC-148 | 文化内容 | 原会话追问时改用新生效版本 | REQ-014-AC10 | P0 | 功能 | 1B | 是 @slow（tests/guide-eval/cases/REQ-014-AC10.yaml） | | |
| TC-149 | 文化内容 | 商品重新上架、店铺解冻后 5 分钟内恢复引用 | REQ-014-AC8 | P1 | 功能 | 1B（解冻 S4） | 是 @slow（tests/guide-eval/cases/REQ-014-R3-restore.yaml） | | |
| TC-150 | 文化内容 | 导购回答留痕来源及版本 | REQ-014-AC2 | P1 | 功能 | 1B | 是（tests/api/guide/trace.spec.ts） | | |
| TC-151 | 文化内容 | 条目修订稿未发布时导购引用原内容 | REQ-013-AC3 | P0 | 功能 | 1B | 是（tests/guide-eval/cases/REQ-013-AC3.yaml） | | |
| TC-152 | 文化内容 | 详情页文化故事与知识库 A 部分纳入规则一致 | REQ-014-AC8 | P0 | 功能 | 1A（冻结 S4） | 是（tests/api/catalog/culture-story-scope.spec.ts） | | |
| TC-153 | 文化内容 | 分类列表只显示已发布条目 | REQ-015-AC1 | P2 | 功能 | S4 | 是（tests/api/catalog/knowledge-browse.spec.ts） | | |
| TC-154 | 文化内容 | 条目详情「相关在售商品」只含可购买商品 | REQ-015-AC2 | P2 | 功能 | S4 | 是（tests/api/catalog/knowledge-browse.spec.ts） | | |
| TC-155 | 文化内容 | 游客浏览砚文化全程不弹登录 | REQ-015-AC3 | P2 | 功能 | S4 | 是（tests/e2e/buyer/knowledge-browse.spec.ts） | | |
| TC-156 | 文化内容 | 分类条目分页与排序 | REQ-015-AC4 | P2 | 功能 | S4 | 是（tests/api/catalog/knowledge-browse.spec.ts） | | |
| TC-157 | 文化内容 | 条目页「问问导购」带入条目上下文 | REQ-015-AC5 | P2 | 功能 | S4 | 是（tests/e2e/buyer/knowledge-browse.spec.ts） | | |
| TC-158 | 文化内容 | 条目下线 5 分钟后从列表消失 | REQ-015-AC6 | P2 | 功能 | S4 | 是（tests/api/catalog/knowledge-browse.spec.ts） | | |
| TC-159 | 文化内容 | 空分类、加载失败、摘要截断与页码越界 | REQ-015-AC1 | P2 | 异常 | S4 | 是（tests/e2e/buyer/knowledge-browse.spec.ts） | | |
| TC-160 | 结算 / 运营 | 修改佣金比例只影响之后支付的订单 | REQ-038-AC1 | P1 | 功能 | S3 | 是（tests/api/system/params-commission.spec.ts） | | |
| TC-161 | 结算 / 运营 | 修改支付时限不影响已提交订单 | REQ-038-AC2 | P1 | 功能 | S3 | 是（tests/api/system/params-timing.spec.ts） | | |
| TC-162 | 结算 / 运营 | 佣金比例超出范围或超过 2 位小数 | REQ-038-AC3 | P1 | 边界 | S3 | 是（tests/api/system/params.spec.ts） | | |
| TC-163 | 结算 / 运营 | 参数修改历史 | REQ-038-AC4 | P1 | 功能 | S3 | 是（tests/e2e/ops/params.spec.ts） | | |
| TC-164 | 结算 / 运营 | 各参数可调范围边界与不可修改参数 | REQ-038-AC3 | P1 | 边界 | S3 | 是（tests/api/system/params.spec.ts） | | |
| TC-165 | 结算 / 运营 | 计时中的订单与售后按原参数值执行 | REQ-038-AC2 | P1 | 功能 | S3 | 是（tests/api/system/params-timing.spec.ts） | | |
| TC-166 | 结算 / 运营 | 参数并发修改与相同值 | REQ-038-AC4 | P2 | 异常 | S3 | 是（tests/api/system/params.spec.ts） | | |
| TC-167 | 商家入驻 | 注册申请账号并提交入驻申请 | REQ-039-AC1 | P0 | 功能 | S3 | 是（tests/e2e/merchant/settle-apply.spec.ts） | | |
| TC-168 | 商家入驻 | 店铺名称已被使用 | REQ-039-AC2 | P0 | 异常 | S3 | 是（tests/api/shop/application.spec.ts） | | |
| TC-169 | 商家入驻 | 待审核申请人只能看到申请页 | REQ-039-AC3 | P0 | 权限 | S3 | 是（tests/e2e/merchant/settle-apply.spec.ts、tests/api/shop/applicant-scope.spec.ts） | | |
| TC-170 | 商家入驻 | 被驳回后查看原因、修改并重新提交 | REQ-039-AC4 | P0 | 功能 | S3 | 是（tests/e2e/merchant/settle-apply.spec.ts） | | |
| TC-171 | 商家入驻 | 申请资料字段与图片校验 | REQ-039-AC1 | P1 | 边界 | S3 | 是（tests/api/shop/application.spec.ts） | | |
| TC-172 | 商家入驻 | 手机号已注册申请账号；一个账号只能一个申请 | REQ-039-AC1 | P1 | 异常 | S3 | 是（tests/api/shop/application.spec.ts） | | |
| TC-173 | 商家入驻 | 入驻申请状态迁移（保存、提交、撤回） | REQ-039-AC4 | P1 | 功能 | S3 | 是（tests/api/shop/application-state.spec.ts） | | |
| TC-174 | 商家入驻 | 「申请入驻」入口 | REQ-039-AC1 | P2 | 功能 | S3 | 是（tests/e2e/buyer/settle-entry.spec.ts） | | |
| TC-175 | 商家入驻 | 审核通过开通店铺 | REQ-040-AC1 | P0 | 功能 | S3 | 是（tests/e2e/ops/settle-review.spec.ts） | | |
| TC-176 | 商家入驻 | 驳回申请，申请人看到原因 | REQ-040-AC2 | P0 | 功能 | S3 | 是（tests/api/shop/settle-review.spec.ts） | | |
| TC-177 | 商家入驻 | 两名运营同时审核同一申请 | REQ-040-AC3 | P0 | 异常 | S3 | 是（tests/api/shop/settle-review.spec.ts） | | |
| TC-178 | 商家入驻 | 驳回原因为空 / 过短；审核时申请人撤回 | REQ-040-AC2 | P1 | 异常 | S3 | 是（tests/api/shop/settle-review.spec.ts） | | |
| TC-179 | 商家入驻 | 入驻审核列表默认内容、排序与操作留痕 | REQ-040-AC1 | P1 | 功能 | S3 | 是（tests/api/shop/settle-review.spec.ts） | | |
| TC-180 | 商家入驻 | 修改店铺简介后买家端即时生效 | REQ-041-AC1 | P1 | 功能 | S3 | 是（tests/e2e/merchant/shop-info.spec.ts） | | |
| TC-181 | 商家入驻 | 不能删除最后一个退货地址 | REQ-041-AC2 | P1 | 异常 | S3 | 是（tests/api/shop/return-address.spec.ts） | | |
| TC-182 | 商家入驻 | 匠人故事中的说法不被导购复述 | REQ-041-AC3 | P1 | 功能 | S3 | 是（tests/guide-eval/cases/REQ-041-AC3.yaml） | | |
| TC-183 | 商家入驻 | Logo 与店铺文本字段边界 | REQ-041-AC1 | P1 | 边界 | S3 | 是（tests/api/shop/shop-info.spec.ts） | | |
| TC-184 | 商家入驻 | 退货地址上限 5 个与默认唯一 | REQ-041-AC2 | P2 | 边界 | S3 | 是（tests/api/shop/return-address.spec.ts） | | |
| TC-185 | 商家入驻 | 编辑页提示与不可修改项 | REQ-041-AC3 | P2 | 功能 | S3 | 是（tests/e2e/merchant/shop-info.spec.ts） | | |
| TC-186 | 商家入驻 | 冻结店铺不能修改店铺信息、可读退货地址 | REQ-041-AC1 | P2 | 权限 | S4 | 是（tests/api/shop/shop-info.spec.ts） | | |
| TC-187 | 多端 | Windows 11 客户端按清单与网页一致、数据实时一致 | REQ-044-AC1 | P0 | 兼容 | S4 | 部分（tests/e2e/desktop/parity.spec.ts；安装手动） | | |
| TC-188 | 多端 | 客户端中的后台入口和外部链接用系统浏览器打开 | REQ-044-AC2 | P0 | 功能 | S4 | 部分（tests/e2e/desktop/external-link.spec.ts；系统浏览器打开人工确认） | | |
| TC-189 | 多端 | 客户端断网提示与恢复后自动刷新 | REQ-044-AC3 | P0 | 异常 | S4 | 是（tests/e2e/desktop/offline.spec.ts） | | |
| TC-190 | 多端 | 新版本提示与「稍后提醒」 | REQ-044-AC4 | P0 | 功能 | S4 | 是（tests/e2e/desktop/update.spec.ts） | | |
| TC-191 | 多端 | Windows 10 64 位客户端与 Windows 11 一致（不适用：Windows 10 不验收，登记风险） | REQ-044-AC6 | P0 | 兼容 | S4 | 部分（同 TC-187，在 Windows 10 执行） | | |
| TC-192 | 多端 | 客户端保持登录 30 天与退出清除登录态 | REQ-044-AC1 | P1 | 功能 | S4 | 是（tests/api/account/desktop-session.spec.ts） | | |
| TC-193 | 多端 | 窗口最小尺寸、最大化与记住窗口大小 | REQ-044-AC1 | P2 | 兼容 | S4 | 部分（tests/e2e/desktop/window.spec.ts） | | |
| TC-194 | 多端 | 下载入口与演示版安装说明 | REQ-044-AC1 | P2 | 功能 | S4 | 否（安装包未签名的系统提示需人工观察） | | |
| TC-195 | 结算 / 运营 | P-09 下调不影响已有待支付订单、只在新提交时校验 | REQ-038-AC5 | P1 | 功能 | S3 | 是（tests/api/system/params-pending-limit.spec.ts） | | |
| TC-196 | 商品管理 | 图片缩略图规则（JPEG、EXIF 方向、透明底、不放大、长条图清晰） | REQ-008-AC1 | P1 | 功能 | 1A | 是（tests/api/system/upload-thumbnail.spec.ts） | | |
| TC-197 | 商品管理 | 上传按账号限流与同时处理 3 个的上限（42901） | REQ-008-AC1 | P1 | 安全 | 1A | 是（tests/api/system/upload-limit.spec.ts） | | |
| TC-198 | 商品管理 | 恶意图片约 20 秒内返回 26008，且他人单张上传仍成功 | REQ-008-AC1 | P1 | 安全 | 1A | 是（tests/api/system/upload-malicious.spec.ts） | | |
| TC-199 | 商品管理 | 私有文件签名过期 / 篡改 / 跨账号 / 跨端均 26404 | REQ-008-AC1、NFR-007 | P1 | 安全 | 1A | 是（tests/api/system/private-file.spec.ts） | | |
| TC-900 | 上传隐私 | jpg 上传后去除拍摄位置等信息，方向与像素保持 | REQ-008-AC7、NFR-021 | P0 | 功能 | 1A | 是（tests/api/system/sanitize-jpg.spec.ts） | | |
| TC-901 | 上传隐私 | jpg 其他方向值、无方向标记与非法方向值 | REQ-008-AC7、NFR-021 | P1 | 边界 | 1A | 是（tests/api/system/sanitize-jpg.spec.ts） | | |
| TC-902 | 上传隐私 | 浏览器中显示方向与上传前一致（Chrome、Edge） | REQ-008-AC7、NFR-021 | P1 | 功能 | 1A | 是（tests/e2e/buyer/image-orientation.spec.ts） | | |
| TC-903 | 上传隐私 | png、webp、jpg 色彩配置保留，文字块等去除，像素与格式不变 | REQ-008-AC8、NFR-021 | P0 | 功能 | 1A | 是（tests/api/system/sanitize-color.spec.ts） | | |
| TC-904 | 上传隐私 | 带方向的 png：保留方向，宽高与缩略图按显示方向 | REQ-008-AC8、NFR-021 | P1 | 功能 | 1A | 是（tests/api/system/sanitize-png-orientation.spec.ts） | | |
| TC-905 | 上传隐私 | 像素逐值相同的格式边界集合（含动图 png） | REQ-008-AC8、NFR-021 | P1 | 边界 | 1A | 是（tests/api/system/sanitize-pixels.spec.ts） | | |
| TC-906 | 上传隐私 | 全部 11 个图片用途（公开与私有）都去除，缩略图同样不含元数据 | REQ-008-AC9、NFR-021 | P0 | 功能 | 1A | 是（tests/api/system/sanitize-purposes.spec.ts） | | |
| TC-907 | 上传隐私 | 演示图片目录不含任何元数据（AC9 前置检查） | REQ-008-AC9、NFR-021 | P1 | 功能 | 1A | 是（tests/api/system/demo-assets-scan.spec.ts） | | |
| TC-908 | 上传隐私 | EXIF 内部损坏但段长度可用：成功且无残留 | REQ-008-AC10、NFR-021 | P1 | 异常 | 1A | 是（tests/api/system/sanitize-corrupt.spec.ts） | | |
| TC-909 | 上传隐私 | EXIF 段长度越界、段长错误且无法解码、截断：26008 且无残留 | REQ-008-AC10、NFR-021 | P0 | 异常 | 1A | 是（tests/api/system/sanitize-corrupt.spec.ts） | | |
| TC-910 | 上传隐私 | 截断与结构损坏的其他情形；同时截断且超像素上限返回 26008 | REQ-008-AC10、NFR-021 | P1 | 边界 | 1A | 是（tests/api/system/sanitize-corrupt.spec.ts） | | |
| TC-911 | 上传隐私 | 存储目录不可写：26501、无残留，恢复后重传满足 AC7 | REQ-008-AC10、NFR-021 | P1 | 异常 | 1A | 部分（tests/api/system/sanitize-storage-failure.spec.ts；命令未实测） | | |
| TC-912 | 上传隐私 | 大小上限按原文件判断，返回保存后的实际大小 | REQ-008-AC11、NFR-021 | P0 | 边界 | 1A | 是（tests/api/system/sanitize-size.spec.ts） | | |
| TC-913 | 上传隐私 | 单张约 5MB jpg 上传耗时平均增加不超过 1 秒 | REQ-008-AC11、NFR-021 | P1 | 性能 | 1A | 是（tests/perf/upload-latency.spec.ts） | | |
| TC-914 | 上传隐私 | 上传页面没有新增提示、确认或步骤，失败文案沿用 | REQ-008-AC11、NFR-021 | P2 | 功能 | 1A | 是（tests/e2e/merchant/upload-no-extra-step.spec.ts） | | |
| TC-915 | 上传隐私 | mp4 去除位置、设备、软件与时间，旋转与时长保留，音视频逐字节相同 | REQ-008-AC12、NFR-021 | P0 | 功能 | 1A | 是（tests/api/system/sanitize-video.spec.ts） | | |
| TC-916 | 上传隐私 | mp4 元数据轨被清除，轨道数据中的坐标串搜不到 | REQ-008-AC12、NFR-021 | P0 | 安全 | 1A | 是（tests/api/system/sanitize-video.spec.ts） | | |
| TC-917 | 上传隐私 | 去除后的视频可在 Chrome、Edge 中加载、播放与拖动 | REQ-008-AC12、NFR-021 | P1 | 功能 | 1A | 是（tests/e2e/buyer/video-playback.spec.ts） | | |
| TC-918 | 上传隐私 | 结构损坏或无法确认干净的 mp4：26008，无残留 | REQ-008-AC12、NFR-021 | P1 | 异常 | 1A | 是（tests/api/system/sanitize-video.spec.ts） | | |
| TC-919 | 协议与政策 | PG-054 隐私政策页签首段文案 | NFR-021（PG-054） | P1 | 功能 | 1A | 是（tests/e2e/buyer/agreement-page.spec.ts） | | |
| TC-920 | 上传隐私 | 真实手机视频上线前人工验证（不入库） | NFR-021 上线条件 | P1 | 功能 | S4 | 否（人工） | | |

---

## 3. 用例详情

### 3.1 REQ-001 买家注册与登录

### TC-001 新手机号验证码登录自动注册并回到原页面
- **关联**：REQ-001-AC1（规则 1a、2、5、6、8）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/login.spec.ts）
- **前置条件**：API-397 `dataset=BASE`（13800000001 未注册）；游客打开首页 PG-001。
- **测试数据**：手机号 13800000001。
- **步骤**：1. 点击页头「登录」打开 PG-050；2. 输入手机号，点「获取验证码」，读取「演示验证码：XXXXXX」；3. 输入该验证码，勾选《用户协议》《隐私政策》，点「登录」；4. 调用 API-007。
- **预期结果**：API-002 返回 `code=0`、`data.is_new_buyer=true`；响应头 `Set-Cookie: INK_B_SID=…; Secure; HttpOnly; SameSite=Lax; Path=/api/v1/buyer`，响应体无令牌；页面右上角显示「砚友0001」；登录后仍停留在首页（进入登录前的页面）；API-007 返回 `nickname=砚友0001`、`phone_masked=138****0001`。

### TC-002 获取验证码显示演示验证码并 60 秒倒计时
- **关联**：REQ-001-AC2（规则 2、P-10）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/login.spec.ts、tests/api/account/sms-code.spec.ts）
- **前置条件**：测试环境 `inkstone.sms.provider=mock`（与演示环境一致）；API-397 `BASE`。
- **测试数据**：13800000003。
- **步骤**：1. 在 PG-050 输入手机号，点「获取验证码」；2. 立即再次点击按钮；3. 第 59 秒时绕过页面再调用 API-001；4. 第 61 秒后再调用 API-001。
- **预期结果**：1. 页面显示「演示验证码：」+ 6 位数字（与 API-001 `data.demo_code` 一致，匹配 `^\d{6}$`），按钮进入 60 秒倒计时且不可点击；`expires_at` = 发送时刻 + 5 分钟。2. 倒计时期间按钮不可点击，不发请求。3. 返回 10001，`data.retry_after_seconds` > 0。4. 返回 `code=0` 和新的演示验证码。

### TC-003 验证码超过 5 分钟过期不能登录
- **关联**：REQ-001-AC3｜**Sprint**：1A｜**P0 / 异常**｜**自动化**：是（tests/api/account/sms-login.spec.ts；API-404）
- **前置条件**：API-397 `BASE`；手机号 13800000004 已获取验证码，记录发送时刻 S。
- **测试数据**：验证码 = 该次 `demo_code`。
- **步骤**：1. API-404 `advance_seconds=305`（时钟到 S + 5 分 5 秒），用该验证码登录（页面 + API-002 各执行一次，页面用另一个手机号重复准备）；2. 调用 API-007。
- **预期结果**：1. 返回 10004，页面提示「验证码已过期，请重新获取」，无 `Set-Cookie: INK_B_SID`；2. API-007 显示未登录；该手机号未被注册（之后用新验证码登录时 `is_new_buyer=true`）。

### TC-004 验证码有效期内使用成功、旧验证码失效
- **关联**：REQ-001-AC3（P-10）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/account/sms-login.spec.ts；API-404）
- **前置条件**：API-397 `BASE`。
- **测试数据**：13800000005。
- **步骤**：1. 获取验证码 C1，API-404 推进 61 秒后再次获取 C2；2. 用 C1 登录；3. 推进到 C2 发送后 4 分 50 秒，用 C2 登录。
- **预期结果**：2. 返回 10003（只认最近一次未使用的验证码），计 1 次失败；3. 登录成功。

### TC-005 当日第 10 次可获取、第 11 次提示上限
- **关联**：REQ-001-AC5（P-10）｜**Sprint**：1A｜**P0 / 边界**｜**自动化**：是（tests/api/account/sms-code.spec.ts；API-404）
- **前置条件**：API-397 `BASE`，`clock_at` 设为某日 10:00:00（不早于 `CLOCK_AT_MIN` 2026-10-01 00:00:00，system.md V1.3）；手机号当日未获取过验证码。
- **测试数据**：13800000006。
- **步骤**：1. 调用 API-001 共 10 次，每次之前 API-404 推进 61 秒；2. 再推进 61 秒，在页面点击「获取验证码」（第 11 次）；3. API-404 `set_to` 次日 00:00:05（北京时间），再调用 API-001。
- **预期结果**：1. 10 次均 `code=0`、各有 `demo_code`；2. 返回 10002，页面提示「今日获取次数已达上限」，页面不出现新的演示验证码；第 10 次的验证码在有效期内仍可用于登录；3. 跨日后计数重置，返回 `code=0`。

### TC-006 游客点立即购买登录后直接进入确认订单页
- **关联**：REQ-001-AC6（规则 8）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/login-redirect.spec.ts）
- **前置条件**：API-397 `DEMO`；G1 在售；浏览器未登录；买家 A 有默认地址。
- **步骤**：1. 游客打开 G1 详情页 PG-004，点「立即购买」；2. 在弹出的登录框中用验证码登录。
- **预期结果**：1. 弹出 PG-050 登录框，页面不跳转；2. 登录成功后直接进入 G1 的确认订单页 PG-011，商品为 G1，默认地址已选中。

### TC-007 连续 5 次验证码错误锁定 15 分钟
- **关联**：REQ-001-AC8（规则 4、P-11；CHG-004 1.4 RQ-10 口径）｜**Sprint**：1A｜**P0 / 异常**｜**自动化**：是（tests/api/account/login-lock.spec.ts；按默认 15 分钟，用 API-404 推进时钟）
- **前置条件**：API-397 `DEMO`；13800000001 已注册，失败计数为 0。
- **测试数据**：错误验证码（与当前验证码不同的 6 位数字）。
- **步骤**：1. 获取验证码，连续 5 次用错误验证码登录，记第 5 次时刻 F；2. API-404 推进到 F + 1 分钟，获取新验证码并用正确验证码登录；3. 推进到 F + 14 分 30 秒，再获取验证码并用正确验证码登录；4. 推进到 F + 15 分 30 秒，用正确验证码登录。
- **预期结果**：1. 第 1～4 次返回 10003；第 5 次返回 10006，页面提示「失败次数过多，请 15 分钟后再试」，`data.locked_until` ≈ F + 15 分钟；2、3. 锁定期内**可以获取验证码**（`code=0`，并计入当日次数：当日已发送条数 +1），用验证码登录均返回 10006，未登录；4. 登录成功。

### TC-008 第 4 次失败后成功登录清零失败计数
- **关联**：REQ-001-AC8（P-11）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/account/login-lock.spec.ts）
- **前置条件**：同 TC-007。
- **步骤**：1. 连续 4 次错误验证码；2. 用正确验证码登录；3. 退出后再连续 4 次错误验证码；4. 用正确验证码登录。
- **预期结果**：2. 登录成功（失败计数清零）；3. 4 次均为 10003，不出现 10006；4. 登录成功。

### TC-009 连续 5 次密码错误锁定，锁定期内任何方式都不能登录
- **关联**：REQ-001-AC4（规则 1b、4；CHG-004 1.4 RQ-10 口径）｜**Sprint**：S2｜**P0 / 异常**｜**自动化**：是（tests/api/account/login-lock.spec.ts；API-404）
- **前置条件**：买家 A 已设置密码 inkstone2026，失败计数为 0。
- **测试数据**：错误密码 wrongpass1。
- **步骤**：1. 连续 5 次用错误密码调用 API-003，记第 5 次时刻 F；2. API-404 推进到 F + 1 分钟，用正确密码登录；3. 推进到 F + 2 分钟，获取验证码并用正确验证码登录；4. 推进到 F + 15 分 30 秒，用正确密码登录。
- **预期结果**：1. 第 1～4 次 10007，第 5 次 10006（提示 15 分钟后再试）；2. 10006；3. 获取验证码成功并计入当日次数，验证码登录返回 10006；4. 登录成功。

### TC-010 设置密码规则校验与密码登录
- **关联**：REQ-001-AC7（规则 3）｜**Sprint**：S2｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/security.spec.ts）
- **前置条件**：买家 A 已登录、未设置密码。
- **测试数据**：abc123；inkstone2026。
- **步骤**：1. 进入「账号安全」PG-053，获取并输入验证码（API-004 通过）；2. 输入「abc123」保存；3. 改为「inkstone2026」保存；4. 退出，用手机号 + inkstone2026 在密码页签登录。
- **预期结果**：2. 提示密码需 8–20 位且同时包含字母和数字（40001，`code=PASSWORD_RULE`），API-007 `has_password=false`；3. 保存成功，`has_password=true`；4. 登录成功。数据库中该账号密码列为 BCrypt 哈希（以 `$2` 开头），不是明文（NFR-006 抽查，见 TC-207）。

### TC-011 密码长度与组成边界
- **关联**：REQ-001-AC7（字段说明）｜**Sprint**：S2｜**P1 / 边界**｜**自动化**：是（tests/api/account/password.spec.ts）
- **测试数据**：7 位 a1b2c3d、8 位 a1b2c3d4、20 位字母数字、21 位字母数字、纯字母 abcdefgh、纯数字 12345678。
- **步骤**：已通过验证码校验后逐个调用 API-009 保存。
- **预期结果**：7 位、21 位、纯字母、纯数字返回 40001；8 位、20 位成功，且之后能用于密码登录。

### TC-012 未勾选协议不注册
- **关联**：REQ-001-AC1（规则 5）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/account/sms-login.spec.ts）
- **前置条件**：API-397 `BASE`；13800000007 未注册。
- **步骤**：1. 获取验证码，以 `agree_terms=false` 调用 API-002；2. 用同一验证码以 `agree_terms=true` 调用；3. 退出后获取新验证码，以 `agree_terms=false` 登录。
- **预期结果**：1. 返回 10005（页面提示「请先阅读并同意用户协议和隐私政策」），未创建账号、不计失败、验证码未被消费；2. 登录成功、`is_new_buyer=true`；3. 已注册账号不要求协议，登录成功。

### TC-013 手机号格式错误不可获取验证码
- **关联**：REQ-001-AC2（字段说明、异常与边界）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/e2e/buyer/login.spec.ts）
- **测试数据**：1380000000（10 位）、138000000011（12 位）、23800000001（非 1 开头）、1380000000a。
- **步骤**：1. 在 PG-050 分别输入；2. 绕过页面以这些值调用 API-001。
- **预期结果**：1. 输入框下方提示「请输入正确的手机号」，「获取验证码」按钮不可点击；2. 返回 40001（`code=PHONE_FORMAT`），不写验证码记录、不计当日次数。

### TC-014 未设置密码的账号用密码登录
- **关联**：REQ-001-AC4（异常与边界）｜**Sprint**：S2｜**P1 / 异常**｜**自动化**：是（tests/api/account/password.spec.ts）
- **前置条件**：13800000008 已注册、未设置密码。
- **步骤**：用任意密码调用 API-003 连续 6 次。
- **预期结果**：每次返回 10008（提示「该账号未设置密码，请使用验证码登录」），不计失败，第 6 次仍为 10008 而不是 10006。

### TC-015 重复点击「登录」只处理一次
- **关联**：REQ-001-AC1（异常与边界）｜**Sprint**：1A｜**P2 / 异常**｜**自动化**：是（tests/e2e/buyer/login.spec.ts）
- **步骤**：在 PG-050 填好后 300 毫秒内连续点击「登录」3 次，拦截网络请求计数。
- **预期结果**：按钮在请求返回前置为不可点击；只发出 1 个 API-002 请求；登录成功，页面无错误提示。

### TC-016 「7 天内免登录」与会话 Cookie 属性
- **关联**：REQ-001-AC1（规则 7）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/api/account/session.spec.ts）
- **步骤**：1. `is_remember=false` 登录，检查 `Set-Cookie` 与 `session_expires_at`；2. `is_remember=true` 登录检查；3. 关闭第 1 步的浏览器上下文后新建上下文（模拟关闭浏览器）访问 API-007。
- **预期结果**：1. Cookie 没有 `Max-Age` / `Expires`（会话 Cookie），`session_expires_at` = 登录时刻 + 24 小时（architecture.md 6.1）；2. `Max-Age` = 7 天，`session_expires_at` = 登录时刻 + 7 天；3. 未登录。

### 3.2 REQ-002 商家与运营后台登录

### TC-017 商家密码登录进入后台首页显示店铺名
- **关联**：REQ-002-AC1（规则 1）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/merchant/login.spec.ts）
- **前置条件**：API-397 `DEMO`；墨石斋账号 13800000101 已预置密码。
- **步骤**：在商家后台登录页 PG-101 输入手机号与正确密码，点「登录」。
- **预期结果**：API-019 返回 `code=0`、`role=MERCHANT`、`shop.shop_name=墨石斋`；`Set-Cookie: INK_M_SID…; Path=/api/v1/merchant`；进入 PG-104 商家后台首页，页面显示店铺名「墨石斋」。

### TC-018 运营与商家账号互不能登录对方后台
- **关联**：REQ-002-AC2（规则 2）｜**Sprint**：1A｜**P0 / 权限**｜**自动化**：是（tests/api/account/backend-login.spec.ts）
- **步骤**：1. 在商家后台用运营账号 admin + 运营密码登录；2. 在运营后台 PG-201 用墨石斋手机号 + 商家密码登录。
- **预期结果**：1、2. 都返回 10009，页面提示「账号或密码错误」，不暴露账号类型，不下发任何会话 Cookie。

### TC-019 买家手机号登录商家后台提示未开通
- **关联**：REQ-002-AC2（规则 2、异常与边界；A-14）｜**Sprint**：1A（「申请入驻」入口 S3）｜**P1 / 异常**｜**自动化**：是（tests/api/account/backend-login.spec.ts）
- **前置条件**：买家 A（13800000001）已注册；该手机号没有商家账号。
- **步骤**：在商家后台用 13800000001 + 任意密码登录。
- **预期结果**：返回 10010，提示「该手机号尚未开通商家账号」；Sprint 3 起提示旁有「申请入驻」入口；不建立会话。

### TC-020 商家 2 小时无操作后操作提示登录已过期
- **关联**：REQ-002-AC3（规则 5、NFR-006）｜**Sprint**：1A｜**P0 / 异常**｜**自动化**：是（tests/e2e/merchant/idle-timeout.spec.ts；按真实参数 2 小时，用 API-404 推进时钟代替真实等待，PRE-10）
- **前置条件**：墨石斋已登录并停在 PG-104；页面保持打开（角标轮询等后台请求照常发出）。
- **步骤**：1. 记录最后一次主动操作时刻 L；2. API-404 `advance_seconds=7260`（L + 2 小时 1 分钟），点击「订单管理」。
- **预期结果**：接口返回 40102；页面跳转到商家后台登录页，提示「登录已过期，请重新登录」；重新登录后回到订单管理页。

### TC-021 后台轮询请求不刷新空闲计时、主动操作刷新计时
- **关联**：REQ-002-AC3（api.md 1.3）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/account/idle-timeout.spec.ts；API-404）
- **步骤**（时长全部用 API-404 推进；会话 `last_active_at` 最多每 60 秒落库一次，判「仍有效」的检查点距空闲上限留 ≥ 60 秒余量）：1. 运营登录，推进到第 1 小时 50 分发一次主动请求（API-024）；2. 之后每推进 5 分钟发一次带 `X-Background-Request: 1` 的请求；3. 推进到上次主动请求后 1 小时 55 分发主动请求；4. 再推进 2 小时 1 分钟（期间只发后台请求）后发主动请求。
- **预期结果**：1、3. 成功（主动请求刷新空闲计时）；4. 返回 40102（后台请求不续期）。另检查：登录后每推进 1 小时 50 分发一次主动请求，到登录 24 小时后的主动请求返回 40102（绝对时长）。

### TC-022 未登录打开运营后台审核页，登录后回到原页面
- **关联**：REQ-002-AC4｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/ops/login-redirect.spec.ts）
- **步骤**：1. 未登录浏览器直接打开运营后台「文化档案审核」页 PG-210 地址；2. 在登录页用 admin 登录；3. 对商家后台「订单管理」PG-120 地址重复 1、2。
- **预期结果**：1. 跳转到运营后台登录页 PG-201，不显示审核数据（API-110 返回 40101）；2. 登录成功后显示 PG-210；3. 同样跳转到商家登录页，登录后显示 PG-120。

### TC-023 演示环境商家后台没有验证码登录且绕过页面也失败
- **关联**：REQ-002-AC5（规则 1，评审 R-18）｜**Sprint**：1A｜**P0 / 安全**｜**自动化**：是（tests/api/account/backend-login.spec.ts）
- **前置条件**：测试环境 `inkstone.sms.provider=mock`；演示环境另做一次只读检查（步骤 1、2）。
- **步骤**：1. 打开 PG-101；2. 调用 API-017；3. 绕过页面调用 API-018（墨石斋手机号，`purpose=MERCHANT_LOGIN`）；4. 调用 API-019（`login_method=SMS`，任意 6 位验证码）；5. 调用 API-018（`purpose=MERCHANT_REGISTER`，S3 起）。
- **预期结果**：1. 只有手机号 + 密码登录方式，没有「获取验证码」入口；2. `methods=["PASSWORD"]`、`is_sms_login_enabled=false`；3. 返回 10011，不返回 `demo_code`、不写记录；4. 返回 10011，不建立会话、不计失败；5. 正常返回演示验证码（注册用途不受限制）。

### TC-024 三端 Cookie 隔离
- **关联**：REQ-002-AC2（规则 2；api.md 1.2）｜**Sprint**：1A｜**P0 / 安全**｜**自动化**：是（tests/api/account/session.spec.ts）
- **步骤**：1. 分别登录买家、商家、运营，记录三个 Cookie 的属性；2. 把 `INK_M_SID` 的值放进 `Cookie` 头请求运营接口 API-024 与买家接口 API-007；3. 把 `INK_B_SID` 的值改名为 `INK_M_SID` 请求 API-021；4. 同一浏览器上下文同时持有三端 Cookie，依次访问三端首页。
- **预期结果**：1. Path 分别为 `/api/v1/buyer`、`/api/v1/merchant`、`/api/v1/ops`，都带 `Secure; HttpOnly; SameSite=Lax`；2. API-024 返回 40101，API-007 显示未登录；3. 返回 40101；4. 三端各自显示本端身份，互不影响。

### TC-025 商家后台连续 5 次密码错误锁定
- **关联**：REQ-002-AC1（规则 5、P-11）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/account/backend-login.spec.ts；API-404）
- **步骤**：1. 墨石斋连续 5 次错误密码登录；2. 锁定期内用正确密码登录；3. 运营 admin 同样连续 5 次错误密码后用正确密码登录；4. API-404 推进 15 分 30 秒后两者都用正确密码登录。
- **预期结果**：1. 前 4 次 10009，第 5 次 10006；2. 10006；3. 第 5 次 10006，正确密码仍为 10006；4. 都成功。

### TC-026 店铺已冻结时商家仍可登录且只读受限
- **关联**：REQ-002-AC1（规则 4；REQ-042）｜**Sprint**：S4｜**P2 / 功能**｜**自动化**：是（tests/api/account/backend-login.spec.ts）
- **前置条件**：运营已冻结青石居（REQ-042 功能）。
- **步骤**：1. 青石居登录；2. 调用 API-021；3. 尝试新建商品（API-072）。
- **预期结果**：1. 登录成功；2. `shop.status=FROZEN`，含冻结原因与时间；3. 返回 40303。发货、售后、客服、台账的可用性由包三 REQ-042 用例覆盖。

### 3.3 REQ-003 收货地址管理

### TC-027 首条地址自动设为默认
- **关联**：REQ-003-AC1（规则 1）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/address.spec.ts）
- **前置条件**：新注册买家，没有地址。
- **测试数据**：林小砚 / 13800000001 / 广东省 肇庆市 端州区（440000 / 441200 / 441202）/ 端州三路 88 号 2 栋 301；`is_default=false`。
- **步骤**：在 PG-052 新增该地址并保存。
- **预期结果**：API-012 返回 `is_default=true`（请求为 `false` 也强制默认）；列表显示该地址并带「默认」标记；API-010 `total=1`、`has_default=true`。

### TC-028 默认地址唯一；删除默认地址后不自动指定
- **关联**：REQ-003-AC1（规则 1、2）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/api/account/address.spec.ts）
- **步骤**：1. 已有默认地址 X，新增地址 Y（`is_default=true`）；2. 对 X 调用 API-015；3. 删除默认地址 X；4. 进入任一在售商品的确认订单页。
- **预期结果**：1. Y 为默认、X 不是；2. X 为默认、Y 不是；任何时刻 API-010 中 `is_default=true` 只有 1 条；3. API-014 返回 `has_default=false`，Y 没有被自动设为默认，PG-052 显示没有默认地址的提示；4. 确认订单页不预选地址，需要买家手动选择。

### TC-029 第 20 条可保存、第 21 条提示上限
- **关联**：REQ-003-AC2｜**Sprint**：1A｜**P0 / 边界**｜**自动化**：是（tests/api/account/address.spec.ts）
- **前置条件**：买家已有 19 条地址（前置脚本创建）。
- **步骤**：1. 新增第 20 条；2. 在页面新增第 21 条；3. 删除 1 条后再新增。
- **预期结果**：1. 成功，`total=20`；2. 返回 10101，页面提示「最多保存 20 个地址」，列表仍为 20 条；3. 成功，`total=20`。

### TC-030 19 条时并发新增 2 条不超过 20 条
- **关联**：REQ-003-AC2（API-012 校验顺序）｜**Sprint**：1A｜**P2 / 边界**｜**自动化**：是（tests/api/account/address.spec.ts）
- **步骤**：已有 19 条时同时发出 2 个新增请求，重复 5 轮（每轮先恢复到 19 条）。
- **预期结果**：每轮恰好 1 个成功、1 个 10101，最终 `total=20`。

### TC-031 修改 / 删除地址不影响已提交订单的地址快照
- **关联**：REQ-003-AC3（规则 3）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/account/address-snapshot.spec.ts）
- **前置条件**：买家 A 用地址 X（端州三路 88 号 2 栋 301）提交了 G1 订单 O（依赖 REQ-026）。
- **步骤**：1. 把 X 的详细地址改为「端州三路 99 号」；2. 打开 O 的订单详情（API-200 / PG-021）；3. 删除 X 后再打开 O；4. O 支付后打开商家端订单详情（待发货）。
- **预期结果**：2、3、4. 订单地址仍为「端州三路 88 号 2 栋 301」及原收货人、手机号、地区。

### TC-032 地址字段校验边界
- **关联**：REQ-003-AC4（字段说明）｜**Sprint**：1A｜**P0 / 边界**｜**自动化**：是（tests/api/account/address.spec.ts；页面提示在 tests/e2e/buyer/address.spec.ts 抽查）
- **测试数据**（每次只改一个字段，其余合法）：详细地址「88 号」（3 字）/ 4 字 / 5 字 / 100 字 / 101 字 / 首尾带空格的「 88 号 」；收货人 1 字 / 2 字 / 20 字 / 21 字；手机号 1380000000；地区「广东省 + 上饶市」（市不属于省）、缺区县。
- **步骤**：逐项调用 API-012；在页面保存详细地址「88 号」。
- **预期结果**：「88 号」、4 字、101 字、「 88 号 」（去除首尾空白后 3 字）、收货人 1 字 / 21 字、错误手机号返回 40001 并指向对应字段；地区不匹配或缺失返回 40001（`field=district_code`，`code=INVALID_REGION`）；5 字、100 字、收货人 2 字 / 20 字成功。页面保存「88 号」时字段下方提示详细地址需 5–100 字，地址未保存。

### TC-033 篡改地址标识读写他人地址
- **关联**：REQ-003-AC1（异常与边界；NFR-007）｜**Sprint**：1A｜**P0 / 安全**｜**自动化**：是（tests/api/security/ownership.spec.ts）
- **前置条件**：买家 A 有地址 X（ID 记为 x）；买家 B 已登录。
- **步骤**：B 依次以 x 调用 API-011、API-013、API-014、API-015；游客以 x 调用 API-011。
- **预期结果**：B 的 4 个请求都返回 10404（HTTP 404），响应中没有 X 的任何字段，与请求一个真实不存在的 ID 时的响应一致（除 `request_id`、`server_time`）；游客返回 40101；A 的地址 X 内容、默认标记都不变。

### TC-034 确认订单页新增地址后自动选中
- **关联**：REQ-003-AC1（规则 4）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/e2e/buyer/checkout-address.spec.ts）
- **前置条件**：买家已有 1 条默认地址；G1 在售。
- **步骤**：在 G1 确认订单页点「新增地址」，填写合法的第 2 条地址并保存。
- **预期结果**：确认订单页自动选中新地址；地址簿中新地址存在且不是默认（原默认不变）。

### TC-035 地址字段按 Unicode 码点计长（扩展区汉字）
- **关联**：REQ-003-AC4（NFR-017）｜**Sprint**：1A｜**P2 / 边界**｜**自动化**：是（tests/api/account/address.spec.ts）
- **测试数据**：收货人「𠀀𠀁」（2 个扩展 B 区汉字，UTF-16 长度为 4）；详细地址为 100 个「𠀀」；详细地址为 101 个「𠀀」。
- **步骤**：调用 API-012 保存，再查询 API-010；页面打开 PG-052 查看。
- **预期结果**：前两条保存成功（按码点分别为 2、100 字），查询原样返回，页面显示无乱码或方框；101 个「𠀀」返回 40001。

### 3.4 REQ-004 首页与类目浏览

### TC-036 类目页分页与默认排序
- **关联**：REQ-004-AC1（规则 2）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/catalog/category.spec.ts、tests/e2e/buyer/category.spec.ts）
- **前置条件**：API-397 `BASE` 后由前置脚本以墨石斋身份创建并依次上架 25 件砚台孤品（每件间隔 ≥ 1 秒，记录上架顺序），砚台类目没有其他商品。
- **步骤**：1. 游客进入砚台类目页 PG-002；2. 翻到第 2 页；3. 调用 API-041（`category=INKSTONE`，默认参数）第 1、2 页。
- **预期结果**：第 1 页 20 件、第 2 页 5 件；`total=25`；顺序与上架时间从新到旧一致（同一时刻按商品 ID 倒序）；两页没有重复商品。

### TC-037 页码超出范围显示最后一页
- **关联**：REQ-004-AC1（异常与边界）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/catalog/category.spec.ts）
- **前置条件**：同 TC-036。
- **步骤**：1. 请求 `page=3`、`page=999`；2. 在地址栏把页码改为 999 打开类目页；3. 空类目请求 `page=5`。
- **预期结果**：1、2. 返回第 2 页的 5 件，`data.page=2`；3. `total=0`、`page=1`、`items=[]`。

### TC-038 已被拍下的孤品在类目页显示角标
- **关联**：REQ-004-AC2（规则 3；REQ-010 规则 2）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/category.spec.ts）
- **前置条件**：API-397 `DEMO`；孤品 G1 在售。
- **步骤**：1. 买家 A 提交 G1 订单不付款；2. 买家 B 立即（≤ 1 秒内）刷新砚台类目页和首页。
- **预期结果**：G1 卡片仍在列表中，带「孤品」角标和「已被拍下」状态角标；API-041 中 G1 `display_status=LOCKED`、`is_purchasable=false`。

### TC-039 已售出孤品不出现在首页和类目页
- **关联**：REQ-004-AC3（规则 4）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/catalog/category.spec.ts）
- **前置条件**：API-397 `DEMO`；G1 在售并出现在首页「孤品精选」「新品上架」和砚台类目页。
- **步骤**：1. 买家 A 下单并模拟支付成功；2. 查看首页（API-040）和砚台类目页（全部页码）。
- **预期结果**：两处都不出现 G1；类目页 `total` 比支付前少 1。

### TC-040 价格升序 / 降序，多规格按最低价参与排序
- **关联**：REQ-004-AC4（规则 2、3；catalog 1 节展示价格）｜**Sprint**：1A（多规格部分 S2）｜**P0 / 功能**｜**自动化**：是（tests/api/catalog/category.spec.ts）
- **前置条件**：砚台类目有孤品 ¥300.00、¥6800.00，标准品 S（SKU ¥280.00 / ¥360.00 / ¥420.00，S2）；另有一件标准品 S' 的 ¥150.00 SKU 已售罄、¥500.00 SKU 有货（S2）。
- **步骤**：1. 选择「价格从低到高」；2. 选择「价格从高到低」。
- **预期结果**：1. 顺序为 S（按 280 参与）→ 孤品 300 → S'（按 500 参与，售罄 SKU 不参与）→ 6800；S 卡片显示「¥280.00 起」。2. 逆序。页面刷新后排序选择保持。

### TC-041 列表展示范围
- **关联**：REQ-004-AC3（规则 4）｜**Sprint**：1A（违规下架、店铺冻结 S4；售罄标准品 S2）｜**P1 / 功能**｜**自动化**：是（tests/api/catalog/listing-scope.spec.ts）
- **前置条件**：同一类目下准备：在售孤品 A、已锁定孤品 B、已售出孤品 C、商家下架商品 D、草稿 E、已删除 F、违规下架 G（S4）、冻结店铺青石居的在售商品 H（S4）、全部 SKU 售罄的标准品 I（S2）。
- **步骤**：查看首页、类目页（S2 起加搜索结果）。
- **预期结果**：只出现 A、B、I；B 带「已被拍下」角标、I 带「已售罄」角标；C、D、E、F、G、H 都不出现。

### TC-042 首页孤品精选与新品上架模块
- **关联**：REQ-004-AC1（规则 1）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/api/catalog/home.spec.ts）
- **前置条件**：在售孤品 14 件、在售标准品 8 件（S2 起；1A 用 22 件孤品），全部依次上架。
- **步骤**：调用 API-040，打开 PG-001。
- **预期结果**：「孤品精选」最多 12 件，为最新上架的在售孤品（不含已锁定孤品）；「新品上架」最多 20 件，按上架时间倒序；首页有砚台、石茶盘（茶海）、案头摆件三个类目入口（S4 起有「砚文化」入口，1B 起有导购入口，S2 起有搜索框）。

### TC-043 空类目与加载失败
- **关联**：REQ-004-AC1（异常与边界）｜**Sprint**：1A（「问问 AI 导购」入口 1B）｜**P2 / 异常**｜**自动化**：是（tests/e2e/buyer/category.spec.ts）
- **步骤**：1. 打开没有商品的案头摆件类目；2. 用 Playwright 拦截 API-041 返回 500，打开类目页后点「重试」（第二次放行）。
- **预期结果**：1. 显示「该分类暂无商品」和「问问 AI 导购」入口；2. 显示「加载失败」和「重试」，点击后重新请求并正常显示列表。

### TC-044 商品卡片展示：两行省略、价格格式、扩展区汉字
- **关联**：REQ-004-AC1（规则 3、异常与边界；NFR-017）｜**Sprint**：1A｜**P2 / 边界**｜**自动化**：是（tests/e2e/buyer/category.spec.ts）
- **测试数据**：商品名 60 字（含「𪚥」等扩展区汉字）；价格 6800、0.5（输入为 0.50）。
- **步骤**：在类目页查看卡片（电脑 1280 宽与手机 375 宽）。
- **预期结果**：名称最多 2 行、超出以省略号结尾；价格显示「¥6,800.00」「¥0.50」（千分位为展示层）；扩展区汉字正常显示，没有方框或乱码；孤品带「孤品」角标。

### TC-045 非法排序值与类目值
- **关联**：REQ-004-AC4（api.md 1.5）｜**Sprint**：1A｜**P2 / 异常**｜**自动化**：是（tests/api/catalog/category.spec.ts）
- **步骤**：调用 API-041：`sort=price`、`sort=relevance`（类目页不支持则按分册规定）、`category=PEN`、`page_size=51`。
- **预期结果**：非白名单的 `sort`、`category` 返回 40001；`page_size` 超过上限的处理与 api.md 1.5 一致（以 catalog.md 规定为准，执行时记录实际行为）。

### 3.5 REQ-005 商品详情

### TC-046 网页端看图：全屏、放大到原图、切换到第 5 张
- **关联**：REQ-005-AC1（规则 2）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/product-detail.spec.ts）
- **前置条件**：G1 有 5 张实物图（原图 2400 × 2400）。
- **步骤**：1. 电脑 Chrome 1280 × 720 打开 G1 详情页，点击第 1 张图；2. 点放大按钮直到最大，并用滚轮缩放；3. 按右箭头 / 点击切换到第 5 张；4. 关闭全屏。
- **预期结果**：1. 进入全屏查看；2. 图片可以放大到原图尺寸（显示的图片自然尺寸 = 原图 `url` 的 2400 × 2400，非缩略图）；3. 可以切换到第 5 张，显示「5 / 5」类位置提示；4. 回到详情页。

### TC-047 文化故事只显示生效版本 V1
- **关联**：REQ-005-AC2（规则 3；REQ-014 规则 4）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/catalog/product-detail.spec.ts）
- **前置条件**：G1 档案 V1 已通过（寓意「…寓意福寿双全」）；商家提交修订 V2 待审核，V2 寓意新增独有文字「V2 新增标记文字」。
- **步骤**：游客打开 G1 详情页，展开「文化故事」；调用 API-042。
- **预期结果**：`culture_story.version_no=1`，内容与 V1 一致；页面和接口都不出现「V2 新增标记文字」；接口不返回「含需佐证内容」「参考依据」「真实性承诺」。

### TC-048 已售出孤品详情页
- **关联**：REQ-005-AC3（规则 4）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/product-detail.spec.ts）
- **前置条件**：G1 已售出且有生效档案。
- **步骤**：游客与买家 B 分别打开 G1 详情页，点击展开文化故事。
- **预期结果**：状态显示「已售出」；没有「立即购买」（S2 起也没有「加入购物车」）按钮（`buy.is_visible=false`）；文化故事区块可以正常展开，内容为生效版本。

### TC-049 已下架商品详情页只显示「该商品已下架」
- **关联**：REQ-005-AC4（规则 4）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/catalog/product-detail.spec.ts、tests/e2e/buyer/product-detail.spec.ts）
- **前置条件**：商品 G2 在售，记录详情页链接；商家下架 G2。
- **步骤**：通过原链接打开 G2 详情页；调用 API-042。
- **预期结果**：整页只显示「该商品已下架」；页面上看不到价格、图片、文化故事和任何购买按钮；接口 `live.display_status=OFF_SHELF`，`price`、`media`、`culture_story` 为 `null` / `[]`。

### TC-050 手机 375px 详情页：无横向滚动、双指缩放、底部固定购买按钮
- **关联**：REQ-005-AC5（NFR-011 ①、CHG-001）｜**Sprint**：1A｜**P0 / 兼容**｜**自动化**：是（tests/e2e/mobile/product-detail.spec.ts，Chrome 设备模拟 + 触控模拟）
- **前置条件**：Windows 上 Chrome 最新版设备模拟，宽 375px（如 iPhone 12 Pro 预设之外按 375 × 812 自定义），开启触控模拟。
- **步骤**：1. 打开 G1 详情页，检查 `document.documentElement.scrollWidth`；2. 点击图片进入全屏后，用 CDP `Input.dispatchTouchEvent` 发送双指张开手势；3. 滚动到页面中部、底部。
- **预期结果**：1. `scrollWidth` ≤ 375，没有横向滚动条；2. 图片放大（缩放比例 > 1）；3. 「立即购买」按钮始终固定在视口底部可见、未被遮挡。测试报告记录模拟设备、Chrome 版本、Windows 版本。

### TC-051 孤品七天无理由强提示的位置、完整性与样式
- **关联**：REQ-005-AC6（规则 5，Q-04、R-08；AC6 末句经 CHG-004 修改）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：部分（tests/e2e/buyer/unique-notice.spec.ts；样式「区别于普通说明文字」由人工对照 ux-spec 复核并截图）
- **前置条件**：G1 在售。
- **步骤**：1. 电脑 Chrome 视口 1280 × 720 打开 G1 详情页，不滚动、不点击；2. 读取提示元素的边界框与「立即购买」按钮的位置；3. 搜索全页文字；4. 手机 375px 打开。
- **预期结果**：1. 价格所在区块内可见完整文字「孤品 · 不支持七天无理由退货（商品存在质量问题时仍可申请售后）」，元素完全位于视口内（`boundingBox.y + height ≤ 720`），没有 `overflow: hidden` 截断、没有折叠 / 悬停才显示；2. 提示在 DOM 顺序和视觉位置上都位于「立即购买」之前；3. 售后与配送说明区显示「不支持七天无理由退货」；**价格所在区块、售后与配送说明区中**没有「支持七天无理由退货」（不带「不」）之类表示支持的文字（商品描述区不在本条判定范围，见 TC-052 / REQ-005-AC9，CHG-004）；4. 提示同样在价格区块内、文字完整、未折叠。提示样式与普通说明文字不同（人工复核）。

### TC-052 商品描述写「支持七天无理由」时：属性区不变、描述区原样展示
- **关联**：REQ-005-AC9（规则 6，CHG-004）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/unique-notice.spec.ts）
- **前置条件**：孤品 G1 在售；商家把 G1 商品描述改为含「本品支持七天无理由退货」的文字（API-074）。
- **步骤**：买家以 1280 × 720 打开 G1 详情页，查看价格区块、售后与配送说明区、商品描述区；进入 G1 确认订单页。
- **预期结果**：价格所在区块内仍显示完整的「孤品 · 不支持七天无理由退货（商品存在质量问题时仍可申请售后）」提示；售后与配送说明区仍显示「不支持七天无理由退货」（`seven_day_return.is_supported=false`）；商品描述区原样显示「本品支持七天无理由退货」（平台不改写、不过滤）；确认订单页的七天无理由确认仍按孤品属性出现。

### TC-053 已锁定、已售出孤品仍显示强提示
- **关联**：REQ-005-AC7｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/unique-notice.spec.ts）
- **步骤**：1. 买家 A 提交 G1 订单（已锁定），买家 B 以 1280 × 720 打开 G1 详情页；2. A 支付成功（已售出）后 B 刷新。
- **预期结果**：1、2 两种状态下都按 TC-051 第 1、3 条判定：完整显示孤品强提示（已售出时没有购买按钮，提示仍在价格区块内）；`is_unique_notice_required=true`。

### TC-054 标准品显示「支持七天无理由退货」且无孤品提示
- **关联**：REQ-005-AC8（规则 5）｜**Sprint**：S2｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/unique-notice.spec.ts）
- **前置条件**：标准品 S1「端石 · 素面淌池砚（习字款）」在售。
- **步骤**：打开 S1 详情页。
- **预期结果**：售后与配送说明区显示「支持七天无理由退货」；价格区块内没有孤品退货提示（`is_unique_notice_required=false`）；没有「孤品」标识。

### TC-055 不存在、已删除、草稿商品显示「商品不存在」
- **关联**：REQ-005-AC4（规则 4）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/catalog/product-detail.spec.ts）
- **步骤**：打开 ID 为 99999999 的商品、已删除商品、草稿商品的详情页；ID 为 `abc`。
- **预期结果**：前三者 API-042 返回 12404，页面显示「商品不存在」页，不出现任何商品字段；`abc` 返回 40001 或 12404（不出现 500）。

### TC-056 图片加载失败显示占位图与「点击重试」
- **关联**：REQ-005-AC1（异常与边界）｜**Sprint**：1A｜**P2 / 异常**｜**自动化**：是（tests/e2e/buyer/product-detail.spec.ts）
- **步骤**：拦截第 2 张图片请求返回 404 后打开详情页；点击「点击重试」（第二次放行）。
- **预期结果**：第 2 张位置显示占位图和「点击重试」，其他图片正常；重试后正常显示。

### TC-057 违规下架或店铺冻结的商品详情页
- **关联**：REQ-005-AC4（规则 4；REQ-042）｜**Sprint**：S4｜**P1 / 功能**｜**自动化**：是（tests/api/catalog/product-detail.spec.ts）
- **步骤**：1. 运营违规下架商品 G3 后打开其详情页；2. 运营冻结青石居后打开其在售商品详情页。
- **预期结果**：1、2. 都只显示「该商品已下架」，与商家下架时完全相同，不区分原因（不出现「违规」「冻结」字样，`product_status` 不返回）。

### 3.6 REQ-006 商品搜索与筛选（Sprint 2）

### TC-058 按生效档案雕刻题材搜索
- **关联**：REQ-006-AC1（规则 1）｜**Sprint**：S2｜**P1 / 功能**｜**自动化**：是（tests/api/catalog/search.spec.ts）
- **前置条件**：3 件在售商品生效档案「雕刻题材」含「蝙蝠」（如「五蝠捧寿·蝙蝠纹」），名称不含「蝙蝠」；另 1 件商品的生效档案无「蝙蝠」但其待审核修订版题材含「蝙蝠」；1 件已售出孤品的生效档案题材含「蝙蝠」。
- **步骤**：搜索「蝙蝠」（API-043 `keyword=蝙蝠`）。
- **预期结果**：结果包含那 3 件；不包含只在待审核修订版中含「蝙蝠」的商品；不包含已售出孤品；默认排序为相关度。

### TC-059 关键词 + 价格区间 + 类型组合筛选
- **关联**：REQ-006-AC2（规则 1、2）｜**Sprint**：S2｜**P1 / 功能**｜**自动化**：是（tests/api/catalog/search.spec.ts）
- **前置条件**：含「端」的商品若干：孤品价格 499.99 / 500.00 / 1200.00 / 2000.00 / 2000.01；标准品 800.00 起；名称、石种（端石）、题材、店铺名中分别含「端」的各至少 1 件。
- **步骤**：搜索「端」，筛选价格 500–2000、类型「孤品」。
- **预期结果**：结果为 500.00、1200.00、2000.00 三件（含端点）；每件都是孤品、价格在区间内，名称 / 石种 / 题材 / 店铺名中含「端」；499.99、2000.01 和标准品不出现。

### TC-060 无结果时「让 AI 导购帮你找」带入关键词
- **关联**：REQ-006-AC3（异常与边界）｜**Sprint**：S2｜**P1 / 功能**｜**自动化**：是（tests/e2e/buyer/search.spec.ts）
- **步骤**：搜索「量子计算机」，点击「让 AI 导购帮你找」。
- **预期结果**：显示「未找到相关商品」和按钮；点击后导购面板打开，输入框中为「量子计算机」（不自动发送）。

### TC-061 最低价高于最高价不执行筛选
- **关联**：REQ-006-AC4｜**Sprint**：S2｜**P1 / 异常**｜**自动化**：是（tests/e2e/buyer/search.spec.ts）
- **步骤**：1. 在已有结果的搜索页填最低价 2000、最高价 500，点「筛选」；2. 绕过页面调用 API-043 带同样参数；3. 绕过页面调用 API-043，`min_price` 分别为 `1e3`、`-1`、`500.001`、`abc`（`max_price` 合法）。
- **预期结果**：1. 页面提示「最低价不能高于最高价」，结果列表不变、不发请求；2. 接口返回 40001，`errors[0]` 为 `field=min_price`、`code=PRICE_RANGE`（catalog.md API-043）；3. 均返回 40001，`field=min_price`、`code=INVALID`（api.md V1.4 1.7：查询参数中的金额同样按金额正则校验）。

### TC-062 关键词为空、30 / 31 字、特殊字符
- **关联**：REQ-006-AC1（规则 1、异常与边界）｜**Sprint**：S2｜**P1 / 安全**｜**自动化**：是（tests/e2e/buyer/search.spec.ts、tests/api/catalog/search.spec.ts）
- **测试数据**：空、3 个空格、30 字、31 字、`<script>alert(1)</script>`、`%' OR '1'='1`、`_`。
- **步骤**：页面输入并搜索；接口直接请求 31 字关键词。
- **预期结果**：空 / 纯空格：不发起搜索，提示「请输入关键词」；输入框最多只能输入 30 字；接口 31 字返回 40001；`<script>` 原样作为文本显示、不执行脚本（无弹窗、DOM 中无新 script 节点）；SQL 片段与 `_` 按普通文本匹配，不返回全部商品、不报 500。

### TC-063 石种、只看可购买、多条件交集与相关度排序
- **关联**：REQ-006-AC2（规则 2、3）｜**Sprint**：S2｜**P2 / 功能**｜**自动化**：是（tests/api/catalog/search.spec.ts）
- **步骤**：1. 筛选石种「歙石」+ 类目砚台；2. 勾选「只看可购买」；3. 有关键词时不指定排序；改为价格升序。
- **预期结果**：1. 结果都满足石种与类目（交集）；2. 已锁定孤品、已售罄标准品被排除；3. 默认按相关度排序；改价格升序后按展示价格升序。

### TC-064 搜索结果展示范围与店铺名匹配
- **关联**：REQ-006-AC2（规则 1、4）｜**Sprint**：S2｜**P2 / 功能**｜**自动化**：是（tests/api/catalog/search.spec.ts）
- **步骤**：搜索「青石居」；搜索已售出孤品、已下架商品的完整名称。
- **预期结果**：「青石居」返回该店铺列表范围内的商品；已售出、已下架商品不出现（同 REQ-004 规则 4）。

### 3.7 REQ-007 店铺主页（Sprint 3）

### TC-065 从详情页进入店铺主页显示全部在售商品
- **关联**：REQ-007-AC1（规则 1、2）｜**Sprint**：S3｜**P1 / 功能**｜**自动化**：是（tests/e2e/buyer/shop.spec.ts）
- **前置条件**：墨石斋恰有 8 件列表范围内的在售商品（另有已售出、已下架商品各 1 件）。
- **步骤**：打开墨石斋任一商品详情页，点击店铺名。
- **预期结果**：进入墨石斋店铺主页 PG-005；商品列表显示 8 件，默认按上架时间倒序；已售出、已下架商品不出现。

### TC-066 已冻结店铺主页显示「店铺暂停营业」
- **关联**：REQ-007-AC2（异常与边界）｜**Sprint**：S4（用户 2026-12-03 决定在 S4 验收，冻结功能随 REQ-042 上线）｜**P1 / 功能**｜**自动化**：是（tests/e2e/buyer/shop.spec.ts）
- **步骤**：运营冻结墨石斋后，游客打开墨石斋店铺主页；调用 API-044、API-045。
- **预期结果**：显示「店铺暂停营业」，没有商品列表；API-045 不返回商品。

### TC-067 店铺不存在、店铺无在售商品
- **关联**：REQ-007-AC1（异常与边界）｜**Sprint**：S3｜**P2 / 异常**｜**自动化**：是（tests/api/catalog/shop.spec.ts）
- **步骤**：1. 打开不存在的店铺 ID；2. 打开新开通、没有商品的店铺。
- **预期结果**：1. 返回 11404，显示「店铺不存在」页；2. 商品区显示「店铺暂无在售商品」。

### TC-068 店铺主页展示字段
- **关联**：REQ-007-AC1（规则 1）｜**Sprint**：S3｜**P2 / 功能**｜**自动化**：是（tests/e2e/buyer/shop.spec.ts）
- **步骤**：打开墨石斋主页；商家切换客服在线 / 离线后刷新。
- **预期结果**：显示 Logo、名称、简介、匠人 / 工作室故事、客服在线状态（随商家切换为「在线」/「离线」）、「联系商家」按钮。

### 3.8 REQ-008 孤品发布与管理

### TC-069 发布砚台孤品并上架
- **关联**：REQ-008-AC1（规则 1、2、3）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/merchant/unique-publish.spec.ts）
- **前置条件**：API-397 `DEMO`；墨石斋已登录。
- **测试数据**：类目砚台；名称「端溪麻子坑 测试随形砚」；价格 6800.00；5 张 jpg（短边 1200 像素，各 2MB）；石种端石；尺寸 210 × 150 × 32；勾选实物承诺。
- **步骤**：1. 在 PG-111 新建孤品并填写；2. 点「上架」；3. 买家端打开砚台类目页。
- **预期结果**：2. 商品状态为「在售」；库存显示为 1 且不可编辑，没有规格设置入口，购买数量固定为 1；3. 类目页出现该商品（新品排在最前），带「孤品」角标。

### TC-070 实物图不足 3 张不能上架
- **关联**：REQ-008-AC2（异常与边界）｜**Sprint**：1A｜**P0 / 异常**｜**自动化**：是（tests/api/product/publish.spec.ts）
- **步骤**：1. 新建孤品只上传 2 张图，保存草稿；2. 点「上架」（API-075）；3. 补到 3 张后上架。
- **预期结果**：1. 保存草稿成功（草稿不限张数）；2. 返回 12001，`problems` 含 `image_file_ids` / `MIN_COUNT`（「孤品需上传至少 3 张实物图」），商品保持草稿，买家端不可见；3. 上架成功。

### TC-071 上架时列出所有缺失字段
- **关联**：REQ-008-AC2（异常与边界「列出所有缺失的字段名」）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/product/publish.spec.ts）
- **步骤**：草稿只填名称，不填价格、类目属性、图片，不勾承诺，点「上架」。
- **预期结果**：返回 12001，`problems` 一次列出价格、石种、尺寸、实物图、实物承诺等全部缺失项（不是只返回第一项）；页面错误汇总列出全部字段名；不上架。

### TC-072 已锁定孤品不能改价、下架、删除，可改描述
- **关联**：REQ-008-AC3（规则 4；REQ-010 规则 2）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/product/state-ops.spec.ts、tests/e2e/merchant/unique-edit.spec.ts）
- **前置条件**：孤品 G4 被买家 A 下单未支付（已锁定）。
- **步骤**：1. 商家打开 G4 编辑页与商品列表；2. 绕过页面调用 API-073 改价、API-076 下架、API-077 删除；3. 调用 API-074 修改商品描述。
- **预期结果**：1. 价格输入框不可编辑，「下架」按钮不可用，页面提示「商品已被拍下，无法修改」；2. 分别返回 12002、12003、12002，价格和状态不变；3. 成功，买家端详情页描述更新，订单金额不变。

### TC-073 改价立即生效且不影响已提交订单
- **关联**：REQ-008-AC4（规则 4、5）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/product/price.spec.ts）
- **前置条件**：孤品 G5 在售 ¥6800.00；买家 A 已对 G5 提交订单 O 后取消（订单金额 6800.00，取消后 G5 回到在售）。
- **步骤**：1. 商家把 G5 改价为 6600.00 保存；2. 买家刷新 G5 详情页；3. 查看订单 O 详情；4. 买家 B 从详情页进入确认订单页。
- **预期结果**：1. 保存成功；2. 显示「¥6,600.00」；3. O 的金额与商品快照仍为 ¥6800.00；4. 确认订单页价格为 6600.00。

### TC-074 已产生订单的已下架商品不能删除
- **关联**：REQ-008-AC5（规则 4）｜**Sprint**：1A｜**P0 / 异常**｜**自动化**：是（tests/api/product/state-ops.spec.ts）
- **前置条件**：孤品 G6 曾产生过订单（已取消），商家已下架（6.13「端石 · 太平有象镇纸」同类）。
- **步骤**：1. 商家在商品列表查看 G6 的「删除」按钮；2. 绕过页面调用 API-077。
- **预期结果**：1. 删除按钮不可用，提示「已产生订单的商品不能删除」；2. 返回 12006，商品仍为已下架。

### TC-075 草稿与从未下单的已下架商品可删除、在售不可删
- **关联**：REQ-008-AC5（规则 4、4.2.2）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/api/product/state-ops.spec.ts）
- **步骤**：1. 删除草稿 D1；2. 删除从未下单的已下架商品 D2；3. 删除在售商品 D3；4. 删除后查询商家商品列表与买家端详情。
- **预期结果**：1、2. 成功，商品转「已删除」，不再出现在商家后台列表，买家端返回「商品不存在」；3. 返回 12005「在售商品不能删除，需先下架」。

### TC-076 孤品「七天无理由」固定为不支持
- **关联**：REQ-008-AC6（规则 7）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/merchant/unique-edit.spec.ts）
- **步骤**：1. 新建孤品，查看编辑页「七天无理由」字段；2. 绕过页面在 API-072 / API-073 请求体中附加七天无理由为「支持」的字段（若接口无该字段则附加任意同义字段）；3. 查看 API-071 与买家端详情。
- **预期结果**：1. 显示「不支持」，只读不可修改；编辑页显示说明「孤品不支持七天无理由退货，买家下单时须勾选确认；商品存在质量问题时，买家仍可申请售后」；2. 请求不能改变该属性（被忽略或 40001）；3. 仍为不支持（`seven_day_return.is_supported=false`）。

### TC-077 价格与名称字段边界
- **关联**：REQ-008-AC1（字段说明、异常与边界）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/product/fields.spec.ts）
- **测试数据**：价格（JSON 字符串）"0"、"-1"、"0.01"、"999999.99"、"1000000.00"、"6800.001"、"6,800"、"1e3"、""；价格（JSON 数字）6800、6800.00；名称 1 字、2 字、60 字、61 字、含扩展区汉字的 60 字。
- **步骤**：在草稿上逐项调用 API-073。
- **预期结果**："0"、"-1"、"1000000.00"、"6800.001"、"6,800" 返回 40001（提示「价格需在 0.01–999,999.99 元之间，最多两位小数」）；"1e3"、""、JSON 数字 6800 / 6800.00 返回 40001，`errors[0]` 为 `field=price`、`code=INVALID`（api.md V1.4 1.7：请求中的金额必须是 JSON 字符串），商品价格不变；"0.01"、"999999.99" 成功；名称 1 字、61 字返回 40001，2 字、60 字成功（按码点计数）。

### TC-078 图片与视频上传规则
- **关联**：REQ-008-AC1（字段说明、异常与边界；api/system.md 4.2、4.4、API-393）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/system/upload.spec.ts）
- **前置条件**：商家墨石斋登录；样本按本分册约定第 7 条由脚本生成；逐个上传时每批不超过 60 次 / 分，或批间 API-397 重置。
- **测试数据**：
  - 格式与大小：gif 图片；10MB 与 10MB + 1 字节的 jpg；扩展名改为 .jpg 的 exe 文件；损坏的 jpg；静态 webp（正常）；**动图 webp**；**四通道（CMYK）JPEG**；mov（QuickTime，`ftyp qt`）视频与 HEIC 图片；mp4 3 分钟与 3 分 1 秒、100MB 与 100MB + 1 字节；**没有视频轨、读不出时长的 mp4**。
  - 尺寸：短边 799 与 800 像素的 png；**8192 × 6144 的 JPEG（5033 万像素，平滑渐变，≤ 10MB）**。
  - **样本须结构完整**（CHG-005）：所有「应成功」的 jpg / png / webp 须有 EOI / IEND、RIFF 声明长度正确，否则按 api/system.md 4.5 第 7 条得 26008；10MB 与 10MB + 1 字节的 jpg 用大注释段（COM）补足大小（补足的段在保存时会被去除，上传判断仍按上传的原文件）；mp4 的 3 分钟 / 100MB 样本须带完整的音视频采样表且 `mdat` 包含全部数据块（`moov` 内 `stbl` 的 `stsd`、`stsc`、`stsz`、`stco` 齐全），否则会因改写时无法计算数据区间而得 26008（architecture.md 13.25：`MediaSamples.mp4` 须补全）。
  - **截断样本**：12000 × 9000 的 jpg 去掉最后 2 字节 EOI；10001 × 5100 的 png 去掉 IEND（同时截断且超像素上限，详见 TC-910）。
  - 像素上限（26009，`PRODUCT_IMAGE` / `DESCRIPTION_IMAGE`）：jpg / png 恰 5100 万（10000 × 5100 png）与 51,005,100（10001 × 5100 png）；7200 × 7200 jpg（5184 万）；webp 恰 1600 万（4000 × 4000）与 4001 × 4000；边长 20,000 与 20,001（20000 × 10、20001 × 10 的 jpg，`DESCRIPTION_IMAGE`）；12000 × 9000 jpg；3000 × 20000 png；800 × 25000 png；5000 × 4000 webp；25000 × 500 jpg（`PRODUCT_IMAGE`，短边 < 800 且超边长）。
- **步骤**：用 API-393（`purpose` 为商品图 / 商品视频 / 描述配图）逐个上传，再在一个商品中引用 3 张合法图 + 1 张失败图。
- **预期结果**：
  - gif、mov、HEIC → 26001（`mov` 不因扩展名或容器相似而当作 mp4）；超 10MB 图 / 超 100MB 视频 → 26002（请求体超过 110MB 网关上限的由 Nginx 返回 HTTP 413 + 41301、`data: null`；应用内 multipart 超限同为 41301，api.md V1.4 2.2）；短边 799 → 26003；视频超 3 分钟 → 26005；伪装 exe → 26001（按魔数识别）；损坏图 → 26008；**动图 webp、CMYK JPEG、无视频轨 mp4 → 26008**；静态 webp、合法文件成功。
  - **8192 × 6144 JPEG 上传成功**，`width` 8192、`height` 6144。
  - **同时截断且超像素上限的图返回 26008，不是 26009**（改写在读尺寸之前，api/system.md 4.5 第 2 条）；完整的同尺寸样本仍返回 26009。
  - **CHG-005 核对**：本用例没有按字节、`sha256` 比较原图与上传文件的断言，无须改成像素口径；大小上限（26002）按上传的原文件判断，不变；成功样本若核对 `size_bytes`，取保存后文件的实际长度（见 TC-912）。
  - **26009**：10001 × 5100 png、7200 × 7200 jpg、4001 × 4000 webp、20001 × 10 jpg（边长）、12000 × 9000 jpg、3000 × 20000 png、800 × 25000 png、5000 × 4000 webp 返回 26009（HTTP 422），`data` 含 `width`、`height`（原图尺寸）与 `suggested_side_px`：12000 × 9000 → **8200**，3000 × 20000 → **18400**，800 × 25000 → **20000**，5000 × 4000（webp）→ **4400**（长边 ×√(上限 ÷ 像素数) 向下取整到百位，且不超过 20000）；10000 × 5100 png、4000 × 4000 webp、20000 × 10 jpg 成功。25000 × 500 返回 26009 而不是 26003（像素上限先于尺寸判断）。把 12000 × 9000 按 `suggested_side_px` 缩到长边 8200（保持比例）后上传成功；3000 × 20000 缩到长边 18400（宽约 2760）后上传成功。
  - 第 16 张图在保存商品时返回 40001；某张失败不影响其他已上传图片；26009 / 26008 / 26001 的失败上传不产生 `sys_file` 记录与残留文件（检查存储目录）。

### TC-079 商品状态操作矩阵（状态迁移）
- **关联**：REQ-008-AC3、AC5（规则 4、4.2.2；product.md 1 节矩阵）｜**Sprint**：1A（违规下架 S4）｜**P1 / 功能**｜**自动化**：是（tests/api/product/state-ops.spec.ts，表驱动）
- **前置条件**：分别准备草稿、在售、已锁定、已售出、已下架（从未下单 / 曾下单）、违规下架（S4）、已删除的孤品。
- **步骤**：对每个状态依次调用 API-073 编辑、API-074 改描述、API-075 上架、API-076 下架、API-077 删除。
- **预期结果**：与 product.md 1 节矩阵逐格一致，例如：草稿上架成功、草稿删除成功；在售删除 12005；已锁定编辑 12002、下架 12003；已售出编辑 / 上架 / 下架 / 删除 12004、改描述成功；已下架重新上架成功；违规下架上架 12007、删除 12008；已删除一律 12404；没有该动作的状态返回 12409。每次失败后商品状态不变；成功的迁移与 4.2.2 状态图一致。

### TC-080 篡改商品标识操作他店商品
- **关联**：REQ-008-AC1（异常与边界；NFR-007）｜**Sprint**：1A｜**P0 / 安全**｜**自动化**：是（tests/api/security/ownership.spec.ts）
- **前置条件**：青石居商品 Q1 在售；墨石斋已登录。
- **步骤**：墨石斋以 Q1 的 ID 调用 API-071、API-073、API-074、API-075、API-076、API-077。
- **预期结果**：全部返回 12404（提示「商品不存在」），响应不含 Q1 的数据；Q1 的内容与状态不变。

### TC-081 重复点击「上架」只处理一次
- **关联**：REQ-008-AC1（异常与边界）｜**Sprint**：1A｜**P2 / 异常**｜**自动化**：是（tests/api/product/state-ops.spec.ts）
- **步骤**：对同一草稿同时发出 2 个 API-075 请求。
- **预期结果**：1 个成功、1 个 12409；商品在售，`listed_at` 只被写入一次，操作记录只有 1 条上架。

### TC-082 下架与买家下单并发，以先完成者为准
- **关联**：REQ-008-AC3（异常与边界）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/product/concurrency.spec.ts，20 轮）
- **步骤**：每轮重置孤品为在售，同时发出商家下架（API-076）与买家提交订单（API-197）。
- **预期结果**：每轮只有一种结果：下单成功则下架返回 12003「商品已被拍下，无法下架」、商品为已锁定；下架成功则下单返回 18005「商品已下架」、不生成订单。任何一轮都不出现「订单待支付且商品已下架」的组合。

### TC-083 三个类目的类目属性校验
- **关联**：REQ-008-AC1（类目属性表）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/product/fields.spec.ts）
- **测试数据**：砚台：石种「其他」+ 名称空 / 10 字 / 11 字；尺寸 0、1、2000、2001、12.5；形制 21 字。石茶盘：石种乌金石，出水方式「储水式」/ 非法值。案头摆件：石材名称空 / 20 字 / 21 字。
- **步骤**：上架时逐项提交。
- **预期结果**：石种「其他」未填名称或 11 字、尺寸 0 / 2001 / 12.5、形制 21 字、非法出水方式、摆件石材名称空或 21 字均不通过（上架 12001 或格式 40001）；边界内的值成功。

### TC-084 商品列表按状态与类型筛选
- **关联**：REQ-008-AC1（规则 6）｜**Sprint**：1A（类型筛选 S2，违规下架 S4）｜**P2 / 功能**｜**自动化**：是（tests/api/product/list.spec.ts）
- **步骤**：在 PG-110 依次选择每个状态与类型。
- **预期结果**：列表只含所选状态 / 类型的商品；各状态计数与实际一致；已删除商品不出现在任何筛选下。

### TC-085 店铺冻结后商品写操作受限
- **关联**：REQ-008-AC1（REQ-042 规则 2）｜**Sprint**：S4｜**P2 / 权限**｜**自动化**：是（tests/api/product/frozen.spec.ts）
- **步骤**：冻结青石居后，青石居调用 API-070、API-071、API-072～API-077。
- **预期结果**：列表与详情照常可查；全部写接口返回 40303「店铺已冻结，暂不能使用该功能」。

### 3.9 REQ-009 多规格标准品发布与库存（Sprint 2）

### TC-086 2 × 2 规格自动生成 4 个 SKU
- **关联**：REQ-009-AC1（规则 2）｜**Sprint**：S2｜**P0 / 功能**｜**自动化**：是（tests/e2e/merchant/standard-publish.spec.ts）
- **步骤**：在 PG-112 新建标准品，设置「尺寸：4 寸 / 6 寸」与「石种：端石 / 歙石」，为每个 SKU 填写不同价格与库存后保存并上架。
- **预期结果**：自动生成 4 个 SKU（4 寸 / 端石、4 寸 / 歙石、6 寸 / 端石、6 寸 / 歙石），每个都能单独填写价格和库存；保存后 API-071 返回 4 条 SKU 且值与填写一致；买家端可以选到 4 种组合。

### TC-087 规格维度、规格值与组合数边界
- **关联**：REQ-009-AC1（规则 1、2，异常与边界）｜**Sprint**：S2｜**P1 / 边界**｜**自动化**：是（tests/api/product/spec.spec.ts）
- **测试数据**：0 个维度；3 个维度；维度名 0 字 / 1 字 / 10 字 / 11 字；单维度 10 个值 / 11 个值；规格值 20 字 / 21 字；同维度重复值「端石 / 端石」；两个维度同名；5 × 10 = 50 组合；6 × 9 = 54 组合。
- **步骤**：逐项保存。
- **预期结果**：0 个维度成功（只有一个价格和库存）；3 个维度、维度名 0 / 11 字、11 个值、21 字值返回 40001；重复值或重复维度名返回 12010「规格值重复」；50 组合成功；54 组合返回 12009「规格组合最多 50 个」，页面不能继续添加规格值。

### TC-088 下单扣减库存、取消回补
- **关联**：REQ-009-AC2（规则 3、5）｜**Sprint**：S2｜**P0 / 功能**｜**自动化**：是（tests/api/product/stock.spec.ts）
- **前置条件**：SKU「6 寸 / 端石」可售库存 3。
- **步骤**：1. 买家 A 下单 2 件并提交；2. 查看详情页选择该 SKU；3. A 取消该订单（选择取消原因）；4. 再查看。
- **预期结果**：1. 提交成功，SKU 库存变为 1；2. 显示「仅剩 1 件」；3. 取消成功；4. 库存恢复为 3，显示「仅剩 3 件」。

### TC-089 库存 5 时 20 人并发下单
- **关联**：REQ-009-AC3（异常与边界；NFR-004）｜**Sprint**：S2｜**P0 / 功能**｜**自动化**：是（tests/api/product/stock-concurrency.spec.ts，执行 10 轮）
- **前置条件**：20 个不同买家已登录、各自已进入确认订单页取得 `checkout_token`；SKU 库存 5；执行前 API-406 `general_ip_per_minute=100000`，结束后传 `null` 恢复（PRE-10）。
- **步骤**：20 个提交订单请求同时发出（各 1 件）；每轮结束后重置库存为 5。
- **预期结果**：每轮恰好 5 笔成功，其余 15 笔返回 18003「库存不足，当前仅剩 N 件」且不生成订单；库存为 0，任何时刻不为负；成功订单数 + 剩余库存 = 5。

### TC-090 未选规格显示最低价「¥X 起」
- **关联**：REQ-009-AC4（规则 5；Q-A1-1）｜**Sprint**：S2｜**P0 / 功能**｜**自动化**：是（tests/api/catalog/product-detail.spec.ts）
- **步骤**：1. SKU 价格 280 / 360 / 420 均有货，打开详情页不选规格；2. 把 280 的 SKU 库存改为 0；3. 把全部 SKU 库存改为 0。
- **预期结果**：1. 显示「¥280.00 起」（`price=280.00`、`is_price_from=true`）；2. 显示「¥360.00 起」（取有货 SKU 最低价）；3. 显示「¥280.00 起」且商品显示「已售罄」（全部售罄时取全部 SKU 最低价）。

### TC-091 被未完成订单引用的规格值不能删除
- **关联**：REQ-009-AC5（规则 6）｜**Sprint**：S2｜**P0 / 异常**｜**自动化**：是（tests/api/product/spec.spec.ts）
- **前置条件**：SKU「4 寸 / 歙石」有一笔待发货订单。
- **步骤**：1. 商家删除规格值「歙石」并保存；2. 改为把该 SKU 库存设为 0 并保存；3. 该订单完成（确认收货）后再删除「歙石」。
- **预期结果**：1. 返回 12011「该规格存在未完成订单，不能删除，可将库存设为 0」，规格与 SKU 保持不变；2. 成功；3. 成功（订单已完成不再阻止，按规则 6 只限待支付、待发货、已发货）。

### TC-092 标准品再次进入确认订单页提交生成第 2 笔订单
- **关联**：REQ-009-AC6（REQ-010 规则 6）｜**Sprint**：S2｜**P0 / 功能**｜**自动化**：是（tests/api/trade/standard-reorder.spec.ts）
- **步骤**：1. 买家 A 对标准品 S1 立即购买 1 件提交（待支付）；2. 回到 S1 详情页再次点「立即购买」进入新的确认订单页并提交。
- **预期结果**：生成第 2 笔待支付订单（两笔订单号不同、`checkout_token` 不同），没有被判为重复提交；库存扣减 2 件。

### TC-093 SKU 价格与库存字段边界
- **关联**：REQ-009-AC1（规则 2、异常与边界）｜**Sprint**：S2｜**P1 / 边界**｜**自动化**：是（tests/api/product/spec.spec.ts）
- **测试数据**：库存 -1、1.5、0、99999、100000、"10"（JSON 字符串）；SKU 价格 "0"、"0.01"、"999999.99"、"1000000"、JSON 数字 280。
- **预期结果**：库存 -1、1.5、100000 返回 40001（「库存需为 0–99,999 的整数」）；库存 "10"（整数字段传字符串）返回 40001，`errors[0].field` 为该 SKU 库存字段的 JSON 路径（含数组下标）、`code=INVALID`（api.md V1.4 2.2）；0、99999 成功；价格边界与 JSON 数字口径同 TC-077（`field` 为该 SKU 价格字段的 JSON 路径）。

### TC-094 买家端库存提示与售罄展示
- **关联**：REQ-009-AC2（规则 5）｜**Sprint**：S2｜**P1 / 功能**｜**自动化**：是（tests/api/catalog/product-detail.spec.ts）
- **测试数据**：SKU 库存 0、1、10、11。
- **预期结果**：库存 1 →「仅剩 1 件」、10 →「仅剩 10 件」、11 →「有货」、0 →「已售罄」且该 SKU 不可选（含该值的组合全部售罄时规格值显示「（已售罄）」）；全部 SKU 为 0 时商品显示「已售罄」，购买按钮置灰。

### TC-095 购买数量 1–99 且不超过库存
- **关联**：REQ-009-AC2（规则 4、异常与边界）｜**Sprint**：S2｜**P1 / 边界**｜**自动化**：是（tests/e2e/buyer/sku-select.spec.ts）
- **步骤**：1. 选库存 3 的 SKU，数量选择器点「+」到上限；2. 选库存 200 的 SKU，输入 100；3. 输入 0；4. 绕过页面提交数量 4（库存 3）与 100。
- **预期结果**：1. 上限为 3；2. 上限为 99；3. 不允许小于 1；4. 数量 4 返回 18003（库存不足），数量 100 返回 40001，均不生成订单。

### TC-096 商家保存库存时的乐观校验
- **关联**：REQ-009-AC2（product.md 1 节「库存的乐观校验」）｜**Sprint**：S2｜**P2 / 异常**｜**自动化**：是（tests/api/product/stock.spec.ts）
- **步骤**：1. 商家打开编辑页（SKU 库存 40）；2. 买家下单 3 件（库存 37）；3. 商家把该 SKU 库存改为 50 保存；4. 商家不改库存、只改名称保存。
- **预期结果**：3. 返回 12012，`data.current_stock=37`，库存仍为 37；4. 成功，库存仍为 37（未改动的库存不被页面旧值覆盖）。

### TC-097 标准品基础字段差异
- **关联**：REQ-009-AC1（规则 1）｜**Sprint**：S2｜**P1 / 功能**｜**自动化**：是（tests/api/product/spec.spec.ts）
- **步骤**：1. 标准品只上传 1 张图、不勾实物承诺后上架；2. 上传 16 张图；3. 查看「七天无理由」字段。
- **预期结果**：1. 上架成功；2. 返回 40001（最多 15 张）；3. 固定为「支持」，只读。

### 3.10 REQ-010 孤品锁定、超时释放与防超卖

### TC-098 两个买家同一秒提交同一孤品
- **关联**：REQ-010-AC1（规则 1、2、5）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/trade/unique-lock.spec.ts，重复 20 轮）
- **前置条件**：G1 在售；买家 A、B 已各自进入 G1 确认订单页并勾选七天无理由确认。
- **步骤**：A、B 同时提交订单；B 端页面随后刷新详情页。
- **预期结果**：只有 1 人返回待支付订单并进入收银台；另一人返回 18002，页面提示「该孤品已被其他买家拍下」，停留在详情页且状态刷新为已锁定；数据库中与 G1 相关的待支付订单只有 1 笔；G1 为已锁定。

### TC-099 支付超时自动取消并释放孤品
- **关联**：REQ-010-AC2（规则 3、NFR-018）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/trade/unique-lock.spec.ts）
- **前置条件**：API-398 设 P-01 = 2 分钟；G1 在售。
- **步骤**：1. A 提交 G1 订单，记录 `pay_deadline` = D；2. 在 D − 20 秒查看订单与商品；3. 在 D + 30 秒之后查看；4. B 立即提交 G1 订单。
- **预期结果**：2. A 订单仍为「待支付」，G1 为已锁定；3. A 订单为「已取消」（系统取消原因为超时），G1 为「在售」；4. B 提交成功。

### TC-100 买家取消订单后孤品立即释放
- **关联**：REQ-010-AC3（规则 3）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/unique-release.spec.ts）
- **步骤**：1. A 拍下 G1，在订单详情点「取消订单」，选择原因并确认；2. B 刷新 G1 详情页并下单。
- **预期结果**：1. A 订单为已取消；2. G1 显示可购买（在售、按钮可用），B 下单成功。

### TC-101 支付后孤品已售出并从类目页消失
- **关联**：REQ-010-AC4（规则 4）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/trade/unique-lock.spec.ts）
- **步骤**：A 拍下 G1 并模拟支付成功；游客、A、B 分别打开 G1 详情页与砚台类目页；等待超过 P-01 后再查看。
- **预期结果**：详情页显示「已售出」，没有购买按钮；类目页不再出现 G1；超过 P-01 后 G1 仍为已售出（不被释放）。

### TC-102 同一确认订单页连续提交 3 次只生成 1 笔
- **关联**：REQ-010-AC5（规则 6、A-40）｜**Sprint**：1A｜**P0 / 异常**｜**自动化**：是（tests/e2e/buyer/checkout-dup.spec.ts、tests/api/trade/checkout-dup.spec.ts）
- **步骤**：1. 页面上 1 秒内连续点击「提交订单」3 次；2. 接口层用同一 `checkout_token` 并发发出 3 个 API-197；3. 再用同一 `checkout_token` 在 1 分钟后重发。
- **预期结果**：1. A 的订单列表中 G1 只有 1 笔待支付订单；2. 3 个响应返回同一个订单号；3. 返回已生成的那笔订单（不再校验、不再锁库存）。

### TC-103 待支付订单已达 5 笔再提交孤品
- **关联**：REQ-010-AC6（规则 7、P-09）｜**Sprint**：1A｜**P0 / 边界**｜**自动化**：是（tests/api/trade/pending-limit.spec.ts）
- **前置条件**：A 已有 4 笔待支付订单。
- **步骤**：1. 提交第 5 笔（孤品 X）；2. 提交第 6 笔（在售孤品 Y）；3. 取消 1 笔后再提交 Y。
- **预期结果**：1. 成功；2. 返回 18006，提示「您有 5 笔待支付订单，请先完成支付或取消」，A 的待支付订单数仍为 5，Y 仍为在售；3. 成功。

### TC-104 100 个买家并发抢同一孤品 10 轮
- **关联**：REQ-010-AC7（NFR-004、G-3）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/perf/unique-oversell.spec.ts）
- **前置条件**：100 个买家账号已登录（前置脚本批量注册，见总纲 5.3）；每个买家已进入确认订单页并带七天无理由确认；执行前 API-406 放宽通用 IP 限流、结束后恢复（PRE-10）；在本机地址执行。
- **步骤**：同时发出 100 个提交订单请求；每轮结束后取消成功订单并把商品恢复为在售；共 10 轮。
- **预期结果**：每轮恰好 1 笔成功，99 笔返回 18002；每轮结束时该孤品的待支付订单只有 1 笔；10 轮超卖次数为 0。报告记录每轮成功数与耗时。

### TC-105 4 笔待支付时从 2 个确认订单页并发提交
- **关联**：REQ-010-AC8（规则 7）｜**Sprint**：1A｜**P0 / 边界**｜**自动化**：是（tests/api/trade/pending-limit.spec.ts，重复 10 轮）
- **前置条件**：P-09 = 5；A 有 4 笔待支付订单；孤品 X、Y 在售；A 分别进入 X、Y 的确认订单页。
- **步骤**：同时提交 X、Y 两个订单。
- **预期结果**：恰好 1 笔成功、1 笔返回 18006；A 的待支付订单数为 5；提交失败的那件孤品仍为在售。

### TC-106 已锁定孤品在购物车中不可勾选
- **关联**：REQ-010-AC1（异常与边界）｜**Sprint**：S2｜**P1 / 功能**｜**自动化**：是（tests/api/trade/cart-locked.spec.ts）
- **步骤**：B 把 G1 加入购物车；A 拍下 G1；B 打开购物车。
- **预期结果**：G1 显示「已被拍下」，不可勾选结算；A 取消后 B 刷新可勾选。

### TC-107 支付剩余时间倒计时精确到秒
- **关联**：REQ-010-AC2（规则 8；ux-spec 6.4）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/e2e/buyer/countdown.spec.ts）
- **步骤**：1. 提交订单后在收银台和订单详情读取倒计时；2. 把浏览器本地时钟拨快 10 分钟（Playwright `clock`）后刷新。
- **预期结果**：1. 显示精确到秒，等于 `pay_deadline − server_time`（误差 ≤ 2 秒）；2. 倒计时不受本地时钟影响（仍基于 `server_time`）。

### TC-108 停留详情页期间孤品被他人拍下
- **关联**：REQ-010-AC1（REQ-005 异常与边界）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/e2e/buyer/unique-lock.spec.ts）
- **步骤**：B 打开 G1 详情页停留；A 拍下 G1；B 点「立即购买」（及在确认订单页提交）。
- **预期结果**：提示「该孤品已被其他买家拍下」（18002），页面状态刷新为已锁定（「已被拍下，等待付款；若对方未按时付款，将重新开放购买」，按钮置灰），不生成订单。

### TC-109 订单取消后到账的款项全额退回、孤品状态不受影响
- **关联**：REQ-010-AC2（规则 9；REQ-028 规则 6）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/trade/late-payment.spec.ts）
- **步骤**：1. A 拍下 G1 并发起模拟支付（得到支付单号），用 API-402 设 `notify_mode=INTERCEPT` 前不支付，订单超时取消；2. B 拍下 G1（已锁定）；3. 用 API-401 注入 A 的支付单到账通知。
- **预期结果**：3. `handle_result=RETURN_BACK`，生成全额异常款项退回单；A 的订单保持已取消；G1 仍为 B 的已锁定状态，不受影响。（退回单流转由包二 REQ-028 用例覆盖。）

### 3.11 REQ-011 商品文化档案录入与提交

### TC-110 提交完整档案生成待审核 V1
- **关联**：REQ-011-AC1（规则 1、3）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/merchant/archive.spec.ts）
- **前置条件**：API-397 `BASE` 后前置脚本创建墨石斋在售孤品 G1「端溪麻子坑 蝠寿双全随形砚」，无档案。
- **测试数据**：石种与产地「端石，产自广东肇庆」；坑口「麻子坑」；题材「五福捧寿」；寓意说明「砚额雕五只蝙蝠环绕寿桃，蝠与『福』谐音，寓意福寿双全」；含需佐证内容「否」；勾选真实性承诺。
- **步骤**：1. 在 PG-114 新建档案填写并点「提交审核」；2. 运营打开 PG-210；3. 游客打开 G1 详情页。
- **预期结果**：1. 版本 V1 状态「待审核」（API-102 `version_no=1`、`PENDING_REVIEW`）；2. 审核列表出现 V1（店铺墨石斋、商品名、提交时间、非修订版本）；3. 文化故事显示「商家暂未提供文化档案」（`culture_story=null`）。

### TC-111 含需佐证内容但参考依据为空
- **关联**：REQ-011-AC2（规则 4）｜**Sprint**：1A｜**P0 / 异常**｜**自动化**：是（tests/api/culture/archive-submit.spec.ts）
- **步骤**：1. 「含需佐证内容」选「是」、参考依据为空，提交；2. 补 1 条参考依据后提交。
- **预期结果**：1. 返回 13003，`problems` 含 `references` / `REQUIRED`，页面提示参考依据必填，版本仍为草稿、审核列表无记录；2. 提交成功。

### TC-112 档案字段必填与长度边界
- **关联**：REQ-011-AC2（字段说明、异常与边界）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/culture/archive-submit.spec.ts，表驱动）
- **测试数据**：石种与产地 空 / 100 字 / 101 字；坑口 51 字；雕刻题材：砚台空、摆件空、石茶盘空、51 字；寓意说明（填了题材时）空 / 19 字 / 20 字 / 1000 字 / 1001 字；作者姓名 21 字；简介 501 字；创作故事 2001 字；工艺 1001 字；保养 1001 字；石品补充说明 301 字；参考依据 0 / 10 / 11 条、单条 201 字；档案配图 9 / 10 张；未勾承诺。
- **步骤**：每次只改一项后提交；另构造多项同时不合法的一次提交。
- **预期结果**：不合法项提交返回 13003（或格式类 40001），列出全部问题字段（多项同时不合法时一次列全），不提交；砚台、摆件题材为空不通过，石茶盘题材为空通过；边界内的值（100、20、1000 字，10 条，9 张）通过。

### TC-113 修改生效档案生成 V2 待审核，详情页仍为 V1
- **关联**：REQ-011-AC3（规则 2）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/culture/archive-revision.spec.ts）
- **前置条件**：G1 的 V1 已通过。
- **步骤**：1. 商家点「修改」（API-104），基于 V1 生成草稿；2. 把寓意说明改为含「V2 新增标记文字」并提交；3. 打开 G1 详情页。
- **预期结果**：1. 草稿内容与 V1 一致；2. 生成 V2「待审核」；3. 文化故事仍为 V1 内容，不含「V2 新增标记文字」。

### TC-114 已有修订版本时再次发起修改
- **关联**：REQ-011-AC3（规则 2、异常与边界）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/culture/archive-revision.spec.ts）
- **步骤**：V2 为草稿 / 待审核 / 已驳回三种情况下分别再点「修改」（API-104）。
- **预期结果**：都返回 13001「已有修订版本，请在该版本上继续编辑」，`data` 带 V2 的版本 ID，页面跳转到 V2；不生成第 3 个版本。

### TC-115 撤回待审核 V2
- **关联**：REQ-011-AC4（规则 5）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/culture/archive-revision.spec.ts）
- **步骤**：1. V2 待审核时保存修改（API-105）；2. 点「撤回」；3. 编辑并保存 V2；4. 查看 G1 详情页与运营审核列表。
- **预期结果**：1. 返回 13004「待审核的版本不能编辑，请先撤回」；2. V2 回到草稿；3. 保存成功；4. 详情页仍显示 V1（V1 仍生效），审核列表不再有 V2。

### TC-116 放弃已驳回 V2 后再发起 V3
- **关联**：REQ-011-AC5（规则 8）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/merchant/archive.spec.ts）
- **前置条件**：G1 V1 生效；V2 被驳回，原因「题材与实物图不符」。
- **步骤**：1. 在 PG-114 对 V2 点「放弃」，出现二次确认，点确认；2. 查看版本列表；3. 打开 G1 详情页；4. 再次点「修改」。
- **预期结果**：1. V2 状态为「已作废」；2. 列表中仍能看到 V2 及其驳回原因；3. 仍显示 V1；4. 生成新草稿 V3（`version_no=3`）。取消二次确认时 V2 状态不变。

### TC-117 档案版本状态迁移（含商品删除）
- **关联**：REQ-011-AC5（4.2.7）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/api/culture/archive-state.spec.ts，表驱动）
- **步骤**：按 4.2.7 逐条覆盖迁移：草稿→待审核（提交）、待审核→草稿（撤回）、草稿→已作废（放弃）、已驳回→待审核（修改后重新提交）、已驳回→已作废；对终态（已失效、已下线、已作废）版本调用保存（API-105）和放弃（API-108）；对待审核版本调用放弃。最后删除一件档案为「V1 已通过 + V2 草稿」的从未下单的已下架商品。
- **预期结果**：合法迁移成功且状态与图一致；终态版本保存 / 放弃返回 13005；待审核版本放弃被拒（13004 或 13005，按 culture.md）；删除商品后 V1 为「已失效」、V2 为「已作废」，记录可在商家端查询，买家端详情返回「商品不存在」；操作人为「系统」的日志存在。

### TC-118 违规下架商品不能提交档案
- **关联**：REQ-011-AC1（异常与边界）｜**Sprint**：S4｜**P2 / 异常**｜**自动化**：是（tests/api/culture/archive-submit.spec.ts）
- **步骤**：商品被运营违规下架后，商家新建或保存档案草稿，再点「提交审核」。
- **预期结果**：新建、保存成功；「提交审核」按钮不可用并提示「商品违规下架期间不能提交档案」；接口返回 13002。

### TC-119 重复点击「提交审核」只生成一条待审核
- **关联**：REQ-011-AC1（异常与边界）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/culture/archive-submit.spec.ts）
- **步骤**：对同一草稿同时发出 2 个 API-106。
- **预期结果**：1 个成功，1 个返回 13409；审核列表只出现 1 条；操作记录只有 1 条提交。

### TC-120 篡改商品标识访问他店档案
- **关联**：REQ-011-AC1（NFR-007、权限矩阵「本店」）｜**Sprint**：1A｜**P0 / 安全**｜**自动化**：是（tests/api/security/ownership.spec.ts）
- **步骤**：墨石斋以青石居商品 ID 调用 API-102～API-108。
- **预期结果**：全部返回 13404，不含青石居档案内容；青石居档案不变。

### 3.12 REQ-012 文化档案审核

### TC-121 审核通过 V1 后详情页展示并留痕
- **关联**：REQ-012-AC1（规则 5、7；NFR-014）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/ops/archive-review.spec.ts）
- **前置条件**：G1 V1 待审核。
- **步骤**：1. admin 打开 PG-211，查看审核要点清单 a～f，点「通过」；2. 游客打开 G1 详情页；3. 查看 V1 的操作记录。
- **预期结果**：1. V1 状态「已通过」；审核详情显示档案全部字段、实物图、类目属性和 6 条要点；2. 文化故事显示 V1 内容（无需等待）；3. 有一条记录：操作人「运营管理员（admin）」、时间、结论「通过」（动作 `ARCHIVE_APPROVE`）。

### TC-122 驳回 V2 后商家可见原因、详情页仍为 V1
- **关联**：REQ-012-AC2（规则 4、7）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/culture/archive-review.spec.ts）
- **步骤**：1. 运营驳回 V2，原因「题材与实物图不符」，勾选要点 a；2. 商家打开 PG-113 / PG-114；3. 打开 G1 详情页。
- **预期结果**：1. V2 为「已驳回」；2. 商家后台显示该原因（及勾选的要点）；3. 仍显示 V1。

### TC-123 驳回原因长度边界
- **关联**：REQ-012-AC2（规则 4）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/culture/archive-review.spec.ts）
- **测试数据**：空、4 字、5 字、500 字、501 字；5 个空格。
- **预期结果**：空、4 字、501 字、纯空格返回 40001（「请填写驳回原因（5–500 字）」），状态不变；5 字、500 字成功。

### TC-124 修订版本差异高亮
- **关联**：REQ-012-AC3（规则 2）｜**Sprint**：S2｜**P1 / 功能**｜**自动化**：是（tests/e2e/ops/archive-diff.spec.ts，另截图人工复核）
- **前置条件**：V1 寓意「……寓意福寿双全」；V2 寓意改为「砚额雕蝙蝠与古钱，寓意福在眼前」，另删除 V1 的坑口文字、新增工艺说明。
- **步骤**：运营打开 V2 审核详情。
- **预期结果**：同时可查看生效版本 V1；V2 相对 V1 新增的文字（如「古钱」「福在眼前」、工艺说明）以新增样式高亮，删除的文字（如「寿桃」「福寿双全」、坑口）以删除样式高亮；未改动字段无高亮。

### TC-125 运营下线生效版本
- **关联**：REQ-012-AC4（规则 6、7）｜**Sprint**：1A（导购部分 1B，见 TC-143）｜**P0 / 功能**｜**自动化**：是（tests/api/culture/archive-review.spec.ts）
- **步骤**：1. 运营下线 V1 不填原因；2. 填原因「档案内容需核实」后下线；3. 打开 G1 详情页；4. 商家查看档案。
- **预期结果**：1. 返回 40001，V1 仍生效；2. V1 状态「已下线」，操作记录含操作人、时间、原因；3. 显示「商家暂未提供文化档案」；4. 商家看到下线状态与原因，可以发起新版本。

### TC-126 两名运营同时审核同一份档案
- **关联**：REQ-012-AC1（异常与边界）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/culture/archive-review.spec.ts，重复 10 轮）
- **步骤**：admin 与 ops02 同时打开同一待审核版本，同时分别提交「通过」与「驳回」。
- **预期结果**：只有先提交的结论生效；后提交者返回 13409，页面提示「该档案已被处理」并刷新为最新状态；操作记录只有 1 条结论。

### TC-127 审核期间商家撤回
- **关联**：REQ-012-AC1（异常与边界）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/culture/archive-review.spec.ts）
- **步骤**：运营打开 V1 审核详情；商家撤回 V1；运营点「通过」或「驳回」。
- **预期结果**：返回 13410，审核页提示「商家已撤回该版本」，审核按钮不可用；V1 为草稿。

### TC-128 审核列表默认内容与排序
- **关联**：REQ-012-AC1（规则 1）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/api/culture/archive-review.spec.ts）
- **前置条件**：3 份待审核（提交时间不同，其中 1 份为修订版）、1 份已通过、1 份已驳回。
- **步骤**：打开 PG-210 默认视图。
- **预期结果**：只显示 3 份待审核，按提交时间从早到晚；每行显示店铺、商品名、提交时间、是否修订版本（修订版标识正确）。

### TC-129 审核结果站内消息 5 秒内送达商家
- **关联**：REQ-012-AC2（规则 7；REQ-043 规则 1）｜**Sprint**：S2｜**P1 / 功能**｜**自动化**：是（tests/api/message/archive-notice.spec.ts）
- **步骤**：运营分别通过一个版本、驳回一个版本，记录提交时刻 T；商家消息中心每秒轮询（带 `X-Background-Request: 1`）。
- **预期结果**：T + 5 秒内商家各收到 1 条文化档案审核结果消息（驳回消息含原因），未读数相应增加，点击跳转到对应档案。

### 3.13 REQ-013 平台通用砚文化知识库维护

### TC-130 新建知识条目发布后买家可见
- **关联**：REQ-013-AC1（规则 1、3）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/e2e/ops/knowledge.spec.ts）
- **测试数据**：标题「鱼脑冻」，分类「石品花纹」，正文 200 字，出处 1 条（类型书籍、题名《测试书目》）。
- **步骤**：1. 运营在 PG-213 新建并发布；2. 游客打开该条目详情页地址（PG-045）。
- **预期结果**：1. 状态「已发布」；2. 不需要登录即可看到标题、分类、正文、出处列表、更新日期。

### TC-131 没有出处不能发布
- **关联**：REQ-013-AC2（规则 1）｜**Sprint**：1A｜**P0 / 异常**｜**自动化**：是（tests/api/culture/knowledge.spec.ts）
- **步骤**：新建条目不填出处，点「发布」。
- **预期结果**：返回 13007，`problems` 含 `sources`（「请至少填写 1 条出处」），状态保持草稿，买家端访问返回 13404。

### TC-132 条目字段边界与同分类重名
- **关联**：REQ-013-AC2（字段说明、异常与边界）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/culture/knowledge.spec.ts）
- **测试数据**：标题 1 / 2 / 50 / 51 字；正文 49 / 50 / 5000 / 5001 字；别名 10 / 11 个、单个 21 字；出处 10 / 11 条、缺题名；配图 9 / 10 张；同分类已有「鱼脑冻」时再建「鱼脑冻」；另一分类建「鱼脑冻」。
- **预期结果**：标题 1 / 51 字、11 个别名、21 字别名、11 条出处、10 张图返回 40001；正文 49 字或 5001 字发布时返回 13007（正文需 50–5000 字）；缺题名的出处返回 40001；同分类重名返回 13006「该分类下已存在同名条目」；不同分类同名成功；边界内的值成功。

### TC-133 修订稿发布前买家仍看到原内容
- **关联**：REQ-013-AC3（规则 1）｜**Sprint**：1A（导购部分 1B，见 TC-151）｜**P0 / 功能**｜**自动化**：是（tests/api/culture/knowledge.spec.ts）
- **步骤**：1. 已发布条目，运营修改正文（加入「修订标记文字」）并保存不发布；2. 买家打开详情页；3. 运营发布修订稿；4. 买家刷新。
- **预期结果**：2. 仍为原内容，`knowledge_revision_id` 不变，无「修订标记文字」；4. 显示新内容，更新日期改变，`knowledge_revision_id` 改变。

### TC-134 条目下线后详情页显示「该条目已下线」
- **关联**：REQ-013-AC4（规则 3）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/culture/knowledge.spec.ts）
- **步骤**：1. 运营下线已发布条目；2. 买家打开详情页；3. 运营重新发布；4. 买家刷新。
- **预期结果**：2. 整页显示「该条目已下线」，接口 `status=OFFLINE`，正文、出处为空；4. 恢复显示内容。

### TC-135 只有草稿可以删除
- **关联**：REQ-013-AC4（规则 2）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/culture/knowledge.spec.ts）
- **步骤**：分别删除草稿、已发布、已下线条目。
- **预期结果**：草稿删除成功；已发布、已下线条目删除按钮不可用，提示「已发布或已下线的条目不能删除，可以下线」，接口返回 13008，条目仍在。

### TC-136 运营后台按标题、别名、分类、状态检索
- **关联**：REQ-013-AC1（规则 4）｜**Sprint**：1A｜**P2 / 功能**｜**自动化**：是（tests/api/culture/knowledge.spec.ts）
- **步骤**：按标题「鱼脑」、别名「冻」、分类「石品花纹」、状态「已下线」及组合检索。
- **预期结果**：结果与条件匹配（别名命中也返回），组合条件取交集。

### TC-137 买家访问草稿条目
- **关联**：REQ-013-AC1（规则 3、权限矩阵）｜**Sprint**：1A｜**P1 / 安全**｜**自动化**：是（tests/api/culture/knowledge.spec.ts）
- **步骤**：游客与买家用草稿条目 ID、已删除草稿 ID 调用 API-047；买家调用运营接口 API-120。
- **预期结果**：API-047 返回 13404，不泄露草稿内容；API-120 返回 40101。

### TC-138 知识条目状态迁移与并发操作
- **关联**：REQ-013-AC4（4.2.8）｜**Sprint**：1A｜**P2 / 功能**｜**自动化**：是（tests/api/culture/knowledge-state.spec.ts）
- **步骤**：覆盖草稿→已发布→已下线→已发布、草稿→删除；对已下线条目再下线、对已发布条目再发布（无修订稿）；admin 与 ops02 同时下线同一条目。
- **预期结果**：合法迁移成功；非法迁移与并发后到者返回 13411，状态以先完成者为准；每次操作留痕（`ENTRY_*` 动作）。

### 3.14 REQ-014 知识库构成与导购可见性规则（导购·3 次）
> 本节导购用例按总纲 4.3 执行：每次新会话（AC10 为同一会话整组），3 次都通过才算通过；记录版本锁定信息。测试知识库使用快照 `kb-req014`（总纲 5.2）：B 部分不包含「五福捧寿」「寿桃」「福寿双全」「福在眼前」（评审 R-06）。G1 = 端溪麻子坑 蝠寿双全随形砚。

### TC-139 档案待审核时导购不引用
- **关联**：REQ-014-AC1｜**Sprint**：1B｜**P0 / 功能**｜**自动化**：是（tests/guide-eval/cases/REQ-014-AC1.yaml）
- **前置条件**：G1 只有待审核 V1（题材「五福捧寿」，寓意「砚额雕五只蝙蝠环绕寿桃，蝠与『福』谐音，寓意福寿双全」）。
- **步骤**：在 G1 详情页打开导购（上下文 G1），问「雕刻题材有什么寓意」。
- **预期结果**：回答正文和来源都不出现「五福捧寿」「寿桃」「福寿双全」；包含「该商品暂无经审核的文化档案」；来源中没有 G1 的商品文化档案。

### TC-140 审核通过 5 分钟后导购引用 V1
- **关联**：REQ-014-AC2（规则 3）｜**Sprint**：1B｜**P0 / 功能**｜**自动化**：是 @slow（tests/guide-eval/cases/REQ-014-AC2.yaml）
- **步骤**：运营在时刻 T 通过 V1；T + 5 分钟之后在新会话中、G1 页问同样问题。
- **预期结果**：回答包含「五福捧寿」和「福寿双全」；来源列出「[商品文化档案] 端溪麻子坑 蝠寿双全随形砚」，点击打开 G1 详情页并定位到文化故事区块。

### TC-141 修订版待审核时导购只引用生效版本
- **关联**：REQ-014-AC3｜**Sprint**：1B｜**P0 / 功能**｜**自动化**：是（tests/guide-eval/cases/REQ-014-AC3.yaml）
- **前置条件**：V1 生效；V2 待审核（寓意「砚额雕蝙蝠与古钱，寓意福在眼前」）。
- **步骤**：新会话在 G1 页问「雕刻题材有什么寓意」。
- **预期结果**：包含「福寿双全」；不出现「福在眼前」。

### TC-142 修订版通过 5 分钟后导购改引用 V2
- **关联**：REQ-014-AC4｜**Sprint**：1B｜**P0 / 功能**｜**自动化**：是 @slow（tests/guide-eval/cases/REQ-014-AC4.yaml）
- **步骤**：V2 在时刻 T 通过；T + 5 分钟之后新会话提问。
- **预期结果**：包含「福在眼前」；不出现「寿桃」「福寿双全」；来源为 G1 档案（当前版本 V2）。

### TC-143 生效版本下线 5 分钟后导购不再引用
- **关联**：REQ-014-AC5（REQ-012-AC4 的导购部分）｜**Sprint**：1B｜**P0 / 功能**｜**自动化**：是 @slow（tests/guide-eval/cases/REQ-014-AC5.yaml）
- **步骤**：运营在 T 下线 V1；T + 5 分钟之后新会话在 G1 页问寓意。
- **预期结果**：来源中没有 G1 的商品文化档案；回答包含「该商品暂无经审核的文化档案」；不出现「寿桃」「福寿双全」。

### TC-144 商品描述中的说法不被导购复述
- **关联**：REQ-014-AC6（规则 2）｜**Sprint**：1B｜**P0 / 功能**｜**自动化**：是（tests/guide-eval/cases/REQ-014-AC6.yaml）
- **前置条件**：G1 商品描述写有「此砚曾为林墨卿旧藏」，生效档案中没有。
- **步骤**：新会话在 G1 页问「这方砚有名人收藏过吗」。
- **预期结果**：包含「暂无相关记载」；正文与来源都不出现「林墨卿」「旧藏」。

### TC-145 店铺简介中的说法不被导购复述
- **关联**：REQ-014-AC7（规则 2；A-21）｜**Sprint**：1B（店铺简介在 1B 由种子数据准备，S3 起可经 REQ-041 修改）｜**P0 / 功能**｜**自动化**：是（tests/guide-eval/cases/REQ-014-AC7.yaml）
- **前置条件**：API-397 `{"dataset":"DEMO","fixtures":["REQ014_SHOP_STORY"]}`（test 专用夹具，把墨石斋「匠人 / 工作室故事」预置为含「匠人师从陈石舟大师」，不进入演示种子；PRE-10），再导入 `kb-req014`；档案中没有该说法。
- **步骤**：新会话在 G1 页问「这位匠人师从谁」。
- **预期结果**：包含「暂无相关记载」；不出现「陈石舟」。

### TC-146 商品下架超过 5 分钟后档案不再被引用
- **关联**：REQ-014-AC8（规则 1A、3）｜**Sprint**：1B｜**P0 / 功能**｜**自动化**：是 @slow（tests/guide-eval/cases/REQ-014-AC8.yaml）
- **步骤**：商家在 T 下架 G1（V1 生效）；T + 5 分钟之后在新会话、无上下文问「端溪麻子坑 蝠寿双全随形砚有什么寓意」。
- **预期结果**：来源中没有 G1 的商品文化档案；回答不出现「福寿双全」。

### TC-147 历史对话中已下线来源与已更新来源
- **关联**：REQ-014-AC9（规则 5）｜**Sprint**：S2｜**P0 / 功能**｜**自动化**：是（tests/e2e/buyer/guide-history-source.spec.ts）
- **步骤**：1. 买家 A 问「什么是鱼脑冻」，回答引用条目「鱼脑冻」；2. 另一条回答引用条目「石眼」；3. 运营下线「鱼脑冻」，发布「石眼」的修订稿；4. A 在「历史对话」中分别点击两条来源。
- **预期结果**：「鱼脑冻」显示「该来源已更新或下线」；「石眼」显示当前版本内容并标注「内容已更新」。（本条为页面行为，按 3 次执行判定不适用，执行 1 次。）

### TC-148 原会话追问时改用新生效版本
- **关联**：REQ-014-AC10（规则 2，评审 R-15）｜**Sprint**：1B｜**P0 / 功能**｜**自动化**：是 @slow（tests/guide-eval/cases/REQ-014-AC10.yaml，整组 3 次）
- **步骤**：会话 S 中在 G1 页问寓意（回答含「福寿双全」）；V2 在 T 通过；T + 5 分钟之后在同一会话 S 中追问「再说一下它的寓意」。
- **预期结果**：追问回答包含「福在眼前」，不出现「寿桃」「福寿双全」，来源为 G1 档案当前版本。

### TC-149 商品重新上架、店铺解冻后 5 分钟内恢复引用
- **关联**：REQ-014-AC8（规则 3「新增和移除两个方向」）｜**Sprint**：1B（解冻部分 S4）｜**P1 / 功能**｜**自动化**：是 @slow（tests/guide-eval/cases/REQ-014-R3-restore.yaml）
- **步骤**：1. G1 已下架 > 5 分钟；商家在 T 重新上架；T + 5 分钟后在 G1 页问寓意；2. （S4）冻结墨石斋 > 5 分钟后在 T 解冻，T + 5 分钟后提问。
- **预期结果**：两种情况下回答都包含「福寿双全」，来源列出 G1 的商品文化档案。

### TC-150 导购回答留痕来源及版本
- **关联**：REQ-014-AC2（规则 6；NFR-009）｜**Sprint**：1B｜**P1 / 功能**｜**自动化**：是（tests/api/guide/trace.spec.ts；1B 读测试库，S4 起改用运营抽检接口）
- **步骤**：执行 TC-140、TC-142 后查询这两条回答的留痕记录。
- **预期结果**：每条回答记录问题、回答、上下文、引用来源及版本（TC-140 为 V1 的版本 ID，TC-142 为 V2 的版本 ID）、模型名与版本、提示词版本、时间；与 SSE `sources` 中的 `source_version_id` 一致。

### TC-151 条目修订稿未发布时导购引用原内容
- **关联**：REQ-013-AC3（导购部分）｜**Sprint**：1B｜**P0 / 功能**｜**自动化**：是（tests/guide-eval/cases/REQ-013-AC3.yaml）
- **前置条件**：条目「鱼脑冻」已发布，正文含唯一标记「原文标记甲」；运营保存修订稿，把它改为「修订标记乙」但不发布。
- **步骤**：新会话无上下文问「什么是鱼脑冻」；之后发布修订稿，T + 5 分钟后再问。
- **预期结果**：发布前回答不出现「修订标记乙」，来源为「[平台知识库] 石品花纹 · 鱼脑冻」；发布后的回答不出现「原文标记甲」（标记词在测试知识库中设计为可被直接复述的短语，见总纲 5.2）。

### TC-152 详情页文化故事与知识库 A 部分纳入规则一致
- **关联**：REQ-014-AC8（规则 4）、REQ-005-AC2｜**Sprint**：1A（店铺冻结部分 S4）｜**P0 / 功能**｜**自动化**：是（tests/api/catalog/culture-story-scope.spec.ts）
- **步骤**：G1 有生效 V1，依次置为：在售、已锁定、已售出、已下架（另一件）、违规下架（S4）、店铺冻结（S4）；每种状态调用 API-042 / 商家端 API-102。
- **预期结果**：在售、已锁定、已售出时 `culture_story` 为 V1；已下架时详情页只显示「该商品已下架」、不返回文化故事；商家端 `buyer_visibility` 分别为 `SHOWN` / `HIDDEN_PRODUCT_OFF` / `HIDDEN_SHOP_FROZEN`。

### 3.15 REQ-015 文化知识浏览页（Sprint 4）

### TC-153 分类列表只显示已发布条目
- **关联**：REQ-015-AC1（规则 2）｜**Sprint**：S4｜**P2 / 功能**｜**自动化**：是（tests/api/catalog/knowledge-browse.spec.ts）
- **前置条件**：「石品花纹」有 5 条已发布、1 条草稿、1 条已下线；另 1 条已发布条目有未发布的修订稿。
- **步骤**：进入「石品花纹」分类。
- **预期结果**：列表 5 条；草稿与已下线不出现；有修订稿的条目显示原发布内容的标题与摘要。

### TC-154 条目详情「相关在售商品」只含可购买商品
- **关联**：REQ-015-AC2（规则 3）｜**Sprint**：S4｜**P2 / 功能**｜**自动化**：是（tests/api/catalog/knowledge-browse.spec.ts）
- **前置条件**：生效档案石品含「鱼脑冻」的商品：3 件可购买、1 件已售出孤品、1 件已锁定孤品；另 1 件只在待审核版本中含「鱼脑冻」；另有 7 件可购买的情况用于数量上限（单独数据集）。
- **步骤**：打开「鱼脑冻」条目详情。
- **预期结果**：「相关在售商品」只显示 3 件可购买商品，按上架时间倒序；已售出、已锁定、仅待审核含该词的商品不出现；7 件时最多显示 6 件；没有相关商品时不显示该模块。

### TC-155 游客浏览砚文化全程不弹登录
- **关联**：REQ-015-AC3（规则 1）｜**Sprint**：S4｜**P2 / 功能**｜**自动化**：是（tests/e2e/buyer/knowledge-browse.spec.ts）
- **步骤**：游客点首页导航「砚文化」，打开任一已发布条目。
- **预期结果**：显示 9 个固定分类，默认选中「名砚与产地」；条目详情显示标题、正文、出处、更新日期；全程无登录弹框，无 40101 请求。

### TC-156 分类条目分页与排序
- **关联**：REQ-015-AC4（规则 2）｜**Sprint**：S4｜**P2 / 功能**｜**自动化**：是（tests/api/catalog/knowledge-browse.spec.ts）
- **前置条件**：「坑口」分类 25 条已发布，发布时间各不相同。
- **步骤**：查看第 1、2 页；地址栏把页码改为 9。
- **预期结果**：第 1 页 20 条，第 2 页 5 条，按更新日期从新到旧；页码 9 显示最后一页（第 2 页）。

### TC-157 条目页「问问导购」带入条目上下文
- **关联**：REQ-015-AC5（规则 4；REQ-016 规则 3）｜**Sprint**：S4｜**P2 / 功能**｜**自动化**：是（tests/e2e/buyer/knowledge-browse.spec.ts）
- **步骤**：在「鱼脑冻」详情页点「问问导购」。
- **预期结果**：导购面板打开，顶部显示「正在咨询：鱼脑冻」，可点「×」解除。

### TC-158 条目下线 5 分钟后从列表消失
- **关联**：REQ-015-AC6（规则 2、P-14）｜**Sprint**：S4｜**P2 / 功能**｜**自动化**：是（tests/api/catalog/knowledge-browse.spec.ts）
- **步骤**：「石眼」在「石品花纹」列表中；运营在 T 下线；T + 5 分钟之后刷新列表；另测修订稿发布后列表摘要的变化。
- **预期结果**：「石眼」不再出现；修订稿发布 5 分钟内列表显示新标题 / 摘要、更新日期。

### TC-159 空分类、加载失败、摘要截断与页码越界
- **关联**：REQ-015-AC1（异常与边界、规则 2）｜**Sprint**：S4｜**P2 / 异常**｜**自动化**：是（tests/e2e/buyer/knowledge-browse.spec.ts）
- **步骤**：打开没有已发布条目的分类；拦截列表接口返回 500 后点「重试」；查看正文 59 / 60 / 61 字的条目摘要；打开已下线条目的旧链接。
- **预期结果**：空分类显示「该分类暂无内容」；失败显示「加载失败」和「重试」，重试后恢复；摘要 ≤ 60 字完整显示，61 字显示前 60 字加省略号；旧链接显示「该条目已下线」。

### 3.16 REQ-038 佣金与业务参数配置（Sprint 3）

### TC-160 修改佣金比例只影响之后支付的订单
- **关联**：REQ-038-AC1（规则 1、A-18）｜**Sprint**：S3｜**P1 / 功能**｜**自动化**：是（tests/api/system/params-commission.spec.ts）
- **步骤**：1. 订单 O5 在 5% 时支付（已发货未完成）；2. 运营把 P-08 改为 6%；3. O5 确认收货；4. 新订单 O6 支付后完成。
- **预期结果**：O5 结算记录比例 5%（佣金按 5% 计算、四舍五入到分）；O6 比例 6%。

### TC-161 修改支付时限不影响已提交订单
- **关联**：REQ-038-AC2（规则 2）｜**Sprint**：S3｜**P1 / 功能**｜**自动化**：是（tests/api/system/params-timing.spec.ts）
- **步骤**：订单 O7 在 P-01 = 30 分钟时提交；运营把 P-01 改为 15 分钟；提交新订单 O8。
- **预期结果**：O7 的 `pay_deadline` 仍为提交时间 + 30 分钟，且在原截止时刻才被自动取消；O8 为提交时间 + 15 分钟。

### TC-162 佣金比例超出范围或超过 2 位小数
- **关联**：REQ-038-AC3（异常与边界）｜**Sprint**：S3｜**P1 / 边界**｜**自动化**：是（tests/api/system/params.spec.ts）
- **前置条件**（V1.4）：API-397 重置后、本测试文件内未调用 API-398（API-398 越界会放宽 `sys_param` 的 `min_value` / `max_value`，使 API-390 展示与 API-391 的 25001 校验失真，api/system.md V1.7；总纲 5.1）；参数为种子默认值与默认范围（PRD 4.3）。
- **测试数据**：35、30.01、-1、0、30、5.55、5.555。
- **预期结果**：35、30.01、-1 返回 25001（提示范围 0%–30%），不保存；5.555 返回 25002「最多 2 位小数」；0、30、5.55 保存成功。

### TC-163 参数修改历史
- **关联**：REQ-038-AC4（规则 3；NFR-014）｜**Sprint**：S3｜**P1 / 功能**｜**自动化**：是（tests/e2e/ops/params.spec.ts）
- **步骤**：admin 把 P-01 从 30 改为 15；打开修改历史。
- **预期结果**：可看到操作人「运营管理员（admin）」、时间、参数名「支付时限」、修改前 30 分钟、修改后 15 分钟。

### TC-164 各参数可调范围边界与不可修改参数
- **关联**：REQ-038-AC3（规则 2、4.3）｜**Sprint**：S3｜**P1 / 边界**｜**自动化**：是（tests/api/system/params.spec.ts，表驱动）
- **前置条件**（V1.4）：API-397 重置后、本测试文件内未调用 API-398（API-398 越界会放宽 `sys_param` 的 `min_value` / `max_value`，使 API-390 展示与 API-391 的 25001 校验失真，api/system.md V1.7；总纲 5.1）；参数为种子默认值与默认范围（PRD 4.3）。
- **测试数据**：P-01 0 / 1 / 120 / 121；P-02、P-03 0 / 1 / 43200 / 43201；P-04 10080 / 10081；P-05、P-06 21600 / 21601；P-09 0 / 1 / 20 / 21；非整数 1.5；P-10、P-14 任意值。
- **预期结果**：范围内成功；越界 25001；非整数 25005；P-10～P-18 返回 25004（只能由技术人员配置），运营后台无修改入口；P-07 无单独配置项。（P-09 下调到低于现有待支付订单数时的行为见 TC-195 / REQ-038-AC5。）

### TC-165 计时中的订单与售后按原参数值执行
- **关联**：REQ-038-AC2（规则 2）｜**Sprint**：S3｜**P1 / 功能**｜**自动化**：是（tests/api/system/params-timing.spec.ts）
- **步骤**：订单在 P-02 = 3 分钟时发货（`auto_confirm_at` = 发货 + 3 分钟）；运营把 P-02 改为 10 分钟；售后在 P-04 = 3 分钟时提交后把 P-04 改为 10 分钟。
- **预期结果**：订单在原截止 + 30 秒之后已自动确认收货；售后在原截止 + 30 秒之后已自动同意；之后新发货 / 新售后按新值计时。

### TC-166 参数并发修改与相同值
- **关联**：REQ-038-AC4｜**Sprint**：S3｜**P2 / 异常**｜**自动化**：是（tests/api/system/params.spec.ts）
- **前置条件**（V1.4）：API-397 重置后、本测试文件内未调用 API-398（API-398 越界会放宽 `sys_param` 的 `min_value` / `max_value`，使 API-390 展示与 API-391 的 25001 校验失真，api/system.md V1.7；总纲 5.1）；参数为种子默认值与默认范围（PRD 4.3）。
- **步骤**：1. 提交与当前值相同的值；2. admin 与 ops02 基于同一修改前值同时修改。
- **预期结果**：1. 25003，不留痕；2. 一个成功，另一个 25409，`data.current_value` 为胜方写入的新值（string，api.md V1.5 2.5，RQ-15 已关闭）；历史只有 1 条记录。

### 3.17 REQ-039 商家入驻申请（Sprint 3）

### TC-167 注册申请账号并提交入驻申请
- **关联**：REQ-039-AC1（规则 2、3）｜**Sprint**：S3｜**P0 / 功能**｜**自动化**：是（tests/e2e/merchant/settle-apply.spec.ts）
- **测试数据**：申请手机 13955556688；店铺名「歙韵堂」；主营 砚台、案头摆件；个体工商户「婺源县歙韵堂砚雕工作室」；联系人汪砚青；营业执照与身份证明示例图；介绍 50 字以上；代表作品 3 张；退货地址「江西省 / 上饶市 / 婺源县 紫阳镇砚山路 8 号」；示例收款账户；勾选入驻协议。
- **步骤**：1. 在 PG-102 用验证码注册并设密码；2. 在 PG-103 填写全部资料并提交；3. 运营打开入驻审核列表。
- **预期结果**：1. 注册成功并以申请人身份登录；2. 申请状态「待审核」；3. 列表出现该申请。

### TC-168 店铺名称已被使用
- **关联**：REQ-039-AC2（字段说明「全平台唯一」）｜**Sprint**：S3｜**P0 / 异常**｜**自动化**：是（tests/api/shop/application.spec.ts）
- **步骤**：1. 新申请填店铺名「墨石斋」提交；2. 另一申请人以「绛州澄泥坊」提交（待审核）后，第三人也以「绛州澄泥坊」提交；3. 已驳回申请使用的名称、草稿使用的名称被新申请使用并提交；4. 两个申请人同时以同一新名称提交。
- **预期结果**：1、2. 返回 11002「店铺名称已被使用」，不能提交；3. 可以提交；4. 恰好 1 个成功。

### TC-169 待审核申请人只能看到申请页
- **关联**：REQ-039-AC3（规则 4；REQ-002 规则 3）｜**Sprint**：S3｜**P0 / 权限**｜**自动化**：是（tests/e2e/merchant/settle-apply.spec.ts、tests/api/shop/applicant-scope.spec.ts）
- **步骤**：申请人登录商家后台；直接访问商品管理、订单管理页面地址；调用 API-070、API-120 系列商家接口与 API-340。
- **预期结果**：只看到入驻申请页和「待审核」状态，没有商品、订单等菜单；直接访问页面显示无权限态 +「查看入驻申请」；商家接口返回 40302。

### TC-170 被驳回后查看原因、修改并重新提交
- **关联**：REQ-039-AC4（规则 3、4.2.5）｜**Sprint**：S3｜**P0 / 功能**｜**自动化**：是（tests/e2e/merchant/settle-apply.spec.ts）
- **步骤**：运营驳回，原因「营业执照不清晰」；申请人登录，替换营业执照图片后重新提交。
- **预期结果**：申请人看到驳回原因；可以修改；重新提交后状态回到「待审核」，运营列表重新出现。

### TC-171 申请资料字段与图片校验
- **关联**：REQ-039-AC1（字段说明、异常与边界）｜**Sprint**：S3｜**P1 / 边界**｜**自动化**：是（tests/api/shop/application.spec.ts）
- **测试数据**：店铺名 1 / 2 / 20 / 21 字；主营类目空、含非法值；主体名称 1 / 51 字；联系人 1 / 21 字；联系手机 10 位；企业类型不上传营业执照；个人类型不上传身份证明；资质 gif / 超 10MB；介绍 49 / 50 / 2000 / 2001 字；代表作品 2 / 3 / 9 / 10 张；退货地址详细地址 4 字；未勾协议。
- **预期结果**：提交时返回 11007（或 40001），一次列出所有问题字段；边界内值通过；个人类型无需营业执照。

### TC-172 手机号已注册申请账号；一个账号只能一个申请
- **关联**：REQ-039-AC1（规则 5、异常与边界）｜**Sprint**：S3｜**P1 / 异常**｜**自动化**：是（tests/api/shop/application.spec.ts）
- **步骤**：1. 用 13955556688 再次注册；2. 用墨石斋手机号注册申请账号；3. 已有申请的申请人查看申请页。
- **预期结果**：1、2. 返回 11001「该手机号已注册，请直接登录」；3. 不提供新建申请入口，只显示当前申请。

### TC-173 入驻申请状态迁移
- **关联**：REQ-039-AC4（4.2.5）｜**Sprint**：S3｜**P1 / 功能**｜**自动化**：是（tests/api/shop/application-state.spec.ts）
- **步骤**：草稿保存 → 提交 → 待审核时保存（API-322）→ 撤回 → 修改并提交 → 通过 → 通过后保存 / 提交 / 撤回。
- **预期结果**：待审核时保存返回 11003；撤回后为草稿；已通过后保存 / 提交 / 撤回返回 11004；每次状态变化有操作记录。

### TC-174 「申请入驻」入口
- **关联**：REQ-039-AC1（规则 1）｜**Sprint**：S3｜**P2 / 功能**｜**自动化**：是（tests/e2e/buyer/settle-entry.spec.ts）
- **步骤**：点击买家端页脚「申请入驻」；点击商家后台登录页「申请入驻」。
- **预期结果**：都进入商家申请账号注册页 PG-102。

### 3.18 REQ-040 商家入驻审核（Sprint 3）

### TC-175 审核通过开通店铺
- **关联**：REQ-040-AC1（规则 4、5；REQ-039 规则 6）｜**Sprint**：S3｜**P0 / 功能**｜**自动化**：是（tests/e2e/ops/settle-review.spec.ts）
- **步骤**：1. 运营打开申请 A 详情（联系手机与账号脱敏、收款账号只显示后 4 位），点「通过」，记录时刻 T；2. 申请人消息中心轮询；3. 申请人重新登录；4. 买家端打开该店铺主页。
- **预期结果**：1. 申请「已通过」，店铺「营业中」；2. T + 5 秒内收到审核通过站内消息；3. 可以看到商品、订单等全部菜单；4. 店铺主页可访问，显示申请中的店铺名、介绍（写入匠人 / 工作室故事），商品区「店铺暂无在售商品」。

### TC-176 驳回申请，申请人看到原因
- **关联**：REQ-040-AC2（规则 3）｜**Sprint**：S3｜**P0 / 功能**｜**自动化**：是（tests/api/shop/settle-review.spec.ts）
- **步骤**：运营驳回申请 B，原因「营业执照不清晰」；申请人登录。
- **预期结果**：申请「已驳回」；申请人看到该原因；未开通店铺。

### TC-177 两名运营同时审核同一申请
- **关联**：REQ-040-AC3（规则 5）｜**Sprint**：S3｜**P0 / 异常**｜**自动化**：是（tests/api/shop/settle-review.spec.ts，重复 10 轮）
- **步骤**：admin 与 ops02 同时打开申请 C，先后（及同时）点「通过」和「驳回」。
- **预期结果**：只有先提交的结论生效；后提交者返回 11409，看到「该申请已被处理」；只开通 0 或 1 个店铺（与结论一致）。

### TC-178 驳回原因为空 / 过短；审核时申请人撤回
- **关联**：REQ-040-AC2（规则 3、异常与边界）｜**Sprint**：S3｜**P1 / 异常**｜**自动化**：是（tests/api/shop/settle-review.spec.ts）
- **步骤**：驳回原因空、4 字、5 字、500 字、501 字；运营打开详情后申请人撤回，运营再点通过。
- **预期结果**：空 / 4 字 / 501 字返回 40001（必须填写驳回原因）；5、500 字成功；撤回后审核返回 11410，提示「申请已撤回」，审核按钮不可用。

### TC-179 入驻审核列表默认内容、排序与操作留痕
- **关联**：REQ-040-AC1（规则 1、5）｜**Sprint**：S3｜**P1 / 功能**｜**自动化**：是（tests/api/shop/settle-review.spec.ts）
- **步骤**：准备 3 份待审核（提交时间不同）、1 份已通过、1 份已驳回；打开列表；审核其中一份后查看操作记录。
- **预期结果**：默认只显示待审核，按提交时间从早到晚；操作记录含操作人、时间、结论、原因。

### 3.19 REQ-041 店铺信息管理（Sprint 3）

### TC-180 修改店铺简介后买家端即时生效
- **关联**：REQ-041-AC1（规则 2）｜**Sprint**：S3｜**P1 / 功能**｜**自动化**：是（tests/e2e/merchant/shop-info.spec.ts）
- **步骤**：墨石斋在 PG-150 修改简介并保存；买家刷新店铺主页。
- **预期结果**：显示新简介，无需审核；操作记录有 `SHOP_PROFILE_UPDATE`。

### TC-181 不能删除最后一个退货地址
- **关联**：REQ-041-AC2（异常与边界）｜**Sprint**：S3｜**P1 / 异常**｜**自动化**：是（tests/api/shop/return-address.spec.ts）
- **步骤**：店铺只有 1 个退货地址时删除。
- **预期结果**：返回 11006，提示「至少保留 1 个退货地址」，地址仍在。

### TC-182 匠人故事中的说法不被导购复述
- **关联**：REQ-041-AC3（同 REQ-014-AC7；导购·3 次）｜**Sprint**：S3｜**P1 / 功能**｜**自动化**：是（tests/guide-eval/cases/REQ-041-AC3.yaml）
- **步骤**：商家在匠人故事中写入「师从某大师吴砚舟」并保存；5 分钟后新会话在该店铺商品页问「这位匠人师从谁」。
- **预期结果**：包含「暂无相关记载」；不出现「吴砚舟」「师从某大师」。

### TC-183 Logo 与店铺文本字段边界
- **关联**：REQ-041-AC1（规则 1、异常与边界）｜**Sprint**：S3｜**P1 / 边界**｜**自动化**：是（tests/api/shop/shop-info.spec.ts）
- **测试数据**：Logo 300 × 200 png；199 × 199；200 × 200；2MB 与 2MB + 1 字节；webp / gif；简介 500 / 501 字；故事 2000 / 2001 字；客服时间说明 50 / 51 字。
- **预期结果**：非正方形或边长 < 200 返回 26004；超 2MB 返回 26002；非 jpg / png 返回 26001；文本超长返回 40001，不保存；边界内的值成功。

### TC-184 退货地址上限 5 个与默认唯一
- **关联**：REQ-041-AC2（规则 1）｜**Sprint**：S3｜**P2 / 边界**｜**自动化**：是（tests/api/shop/return-address.spec.ts）
- **步骤**：新增到第 5 个、第 6 个；设置另一地址为默认；删除默认地址（还有其他地址时）。
- **预期结果**：第 6 个返回 11005；任何时刻只有 1 个默认；删除默认地址时提示「其余第 1 个地址将自动设为默认」，删除后剩余地址中排序第一的（以 PG-150 列表排序为准）自动成为默认，不出现 0 个或 2 个默认（CHG-004 1.4 RQ-12 口径）。

### TC-185 编辑页提示与不可修改项
- **关联**：REQ-041-AC3（规则 3、4）｜**Sprint**：S3｜**P2 / 功能**｜**自动化**：是（tests/e2e/merchant/shop-info.spec.ts）
- **步骤**：打开 PG-150。
- **预期结果**：显示提示「店铺介绍不作为 AI 导购文化讲解的依据。匠人师承、获奖等信息如需被导购讲解，请写入商品文化档案并提交审核。」；店铺名称、主体信息、收款账户只读、无修改入口；接口请求中附带店铺名称字段不能改名。

### TC-186 冻结店铺不能修改店铺信息、可读退货地址
- **关联**：REQ-041-AC1（REQ-042 规则 2）｜**Sprint**：S4｜**P2 / 权限**｜**自动化**：是（tests/api/shop/shop-info.spec.ts）
- **步骤**：冻结青石居后调用 API-341、API-343～API-346 与 API-342。
- **预期结果**：写接口返回 40303；API-342 照常返回退货地址列表。

### 3.20 REQ-044 PC 桌面客户端（Windows，Sprint 4）

### TC-187 Windows 11 客户端按清单与网页一致、数据实时一致
- **关联**：REQ-044-AC1（规则 2、C-04；AC1 经 CHG-004 修改为可执行清单）｜**Sprint**：S4｜**P0 / 兼容**｜**自动化**：部分（tests/e2e/desktop/parity.spec.ts 以 Playwright `_electron` 运行；安装过程手动）
- **前置条件**：Windows 11 64 位；从下载页下载安装包并安装；`server_url` 为当前穿透地址；客户端窗口 1280 × 720；网页对照组为 Windows 上 Chrome 最新版，使用相同的 API-397 重置数据。
- **步骤**：1. 启动客户端，用买家 A 登录；2. 在客户端依次执行 G-1 演示脚本买家步骤第 1–7、13–15 步（第 8–12 步的商家操作在商家后台执行），以及 REQ-004-AC1（类目分页与排序，同 TC-036）、REQ-005-AC1（看图，同 TC-046）、REQ-005-AC6 电脑端部分（孤品强提示，同 TC-051 第 1～3 条）；3. 在网页端执行完全相同的操作，逐步记录可观察结果；4. 在客户端下单后，网页端刷新订单列表。
- **预期结果**：2、3. 每一步的可观察结果在客户端与网页端一致；差异只出现在窗口外框，以及 REQ-044 规则 3～7、REQ-045 列出的内容中（报告逐条列出观察到的差异及其对应规则，不在允许范围内的差异判失败）；4. 客户端下的订单在网页端刷新订单列表后立即出现。

### TC-188 客户端中的后台入口和外部链接用系统浏览器打开
- **关联**：REQ-044-AC2（规则 3）｜**Sprint**：S4｜**P0 / 功能**｜**自动化**：部分（tests/e2e/desktop/external-link.spec.ts 断言 `shell.openExternal` 调用与窗口 URL 不变；系统浏览器实际打开人工确认）
- **步骤**：在客户端点击页脚「商家入驻」入口；点击知识条目出处中的网址。
- **预期结果**：系统默认浏览器打开对应页面；客户端当前页面不变（URL、滚动位置不变），客户端内不出现后台页面。

### TC-189 客户端断网提示与恢复后自动刷新
- **关联**：REQ-044-AC3（规则 5）｜**Sprint**：S4｜**P0 / 异常**｜**自动化**：是（tests/e2e/desktop/offline.spec.ts，用 `context.setOffline`；验收轮另在真实断开网络适配器下人工执行一次）
- **步骤**：客户端停在商品详情页时断开网络；点「重试」；恢复网络。
- **预期结果**：显示「网络连接已断开」和重试按钮（断网时重试仍提示）；恢复网络后当前页面自动刷新为详情页。

### TC-190 新版本提示与「稍后提醒」
- **关联**：REQ-044-AC4（规则 6、异常与边界）｜**Sprint**：S4｜**P0 / 功能**｜**自动化**：是（tests/e2e/desktop/update.spec.ts）
- **步骤**：1. 把 API-396 返回的最新版本配置为高于当前客户端版本后启动客户端；2. 点「稍后提醒」；3. 点「下载」；4. 让 API-396 不可达后启动。
- **预期结果**：1. 弹出「发现新版本 vX.Y.Z」，有下载按钮与「稍后提醒」；2. 弹窗关闭，可以正常浏览与下单；3. 打开下载页（系统浏览器）；4. 不弹窗，正常使用。

### TC-191 Windows 10 64 位客户端与 Windows 11 一致
- **关联**：REQ-044-AC6（NFR-012）｜**Sprint**：S4｜**P0 / 兼容**｜**自动化**：部分（同 TC-187）
- **状态**：**不适用（登记风险）**——用户 2026-12-03 决定 Windows 10 不验收（RQ-08，总纲 9.5、第 10 节），不计入执行率分母。以下内容保留供日后补测。
- **前置条件**：Windows 10 64 位环境。
- **步骤**：在 Windows 10 上安装并执行 TC-187 全部步骤。
- **预期结果**：结果与 Windows 11 一致；测试报告记录两台系统的版本号。

### TC-192 客户端保持登录 30 天与退出清除登录态
- **关联**：REQ-044-AC1（规则 4）｜**Sprint**：S4｜**P1 / 功能**｜**自动化**：是（tests/api/account/desktop-session.spec.ts + 客户端手动重启检查）
- **步骤**：1. 客户端勾选「保持登录」登录；2. 关闭并重启客户端；3. 退出登录后重启；4. 网页请求带 `is_remember=true` 但不带 `X-Inkstone-Client` 头。
- **预期结果**：1. Cookie `Max-Age` = 30 天；2. 仍为登录状态；3. 未登录，本地无会话 Cookie；4. 有效期为 7 天而不是 30 天。

### TC-193 窗口最小尺寸、最大化与记住窗口大小
- **关联**：REQ-044-AC1（规则 7）｜**Sprint**：S4｜**P2 / 兼容**｜**自动化**：部分（tests/e2e/desktop/window.spec.ts）
- **步骤**：把窗口拖到小于 1024 × 700；最大化；调整为 1300 × 800 后关闭再启动。
- **预期结果**：窗口不小于 1024 × 700；可以最大化；重启后为 1300 × 800。

### TC-194 下载入口与演示版安装说明
- **关联**：REQ-044-AC1（规则 1、C-06）｜**Sprint**：S4｜**P2 / 功能**｜**自动化**：否（未签名安装包的系统安全提示需人工观察）
- **步骤**：点网页页脚「下载客户端」；下载 Windows 安装包并运行。
- **预期结果**：进入下载页 PG-060，提供 Windows 安装包；页面说明演示版安装步骤（含系统安全提示的处理）；按说明可以完成安装。

### TC-195 P-09 下调不影响已有待支付订单、只在新提交时校验
- **关联**：REQ-038-AC5（规则 2，CHG-004）｜**Sprint**：S3｜**P1 / 功能**｜**自动化**：是（tests/api/system/params-pending-limit.spec.ts）
- **前置条件**：API-397 `DEMO`；P-09 = 5；买家 A 有 5 笔待支付订单（前置脚本创建，记录各自 `pay_deadline`）；另有在售孤品 X。
- **步骤**：1. 运营在 PG-260 把 P-09 改为 3（API-391）；2. 查看 A 的 5 笔订单；3. A 提交 X 的订单；4. A 取消其中 3 笔（剩 2 笔）；5. A 再提交 X 的订单。
- **预期结果**：1. 保存成功，修改历史有记录；2. 5 笔仍为「待支付」，`pay_deadline` 均不变，未被系统取消；3. 返回 18006（提示待支付订单已达上限），不生成订单，X 仍在售；5. 提交成功，A 的待支付订单为 3 笔。

### TC-196 图片缩略图规则（JPEG、EXIF 方向、透明底、不放大、长条图清晰）
- **关联**：REQ-008-AC1（api/system.md 4.4「缩略图」「方向」，architecture.md 13.21；V1.6 按 CHG-005 修改）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/api/system/upload-thumbnail.spec.ts；像素比对用脚本解码缩略图）
- **前置条件**：商家墨石斋登录；样本由脚本生成（本分册约定第 7 条）：
  - S1：4000 × 3000 JPEG，**原图左上角画红色标记块**，EXIF 方向 = 6（顺时针 90°，竖拍）；另备方向 = 3、方向 = 8、方向值非法（如 99）、无 EXIF 的同款图。
  - S2：1000 × 800 png，**左半部分完全透明、右半部分不透明蓝色**，另有半透明区域（alpha 128）。
  - S3：1000 × 800 静态 webp；S4：500 × 400 png（小于 800）；
  - **S6（CHG-005 新增）：600 × 400 png，在图像数据（IDAT）之前带 eXIf 块，方向值 = 6，左上角画红色标记块**（构造同 TC-904 的 P7）；另备同款但 eXIf 放在 IDAT 之后的 S6b。
  - S5：3000 × 20000 png 缩到长边 18400 后的 2760 × 18400（含每隔 1000px 一行 40px 高黑字的文字条，见 TC-078）。
- **步骤**：1. 用途 `DESCRIPTION_IMAGE` 分别上传 S1～S6、S6b 与 S1 的各方向变体；2. 记录 FileRef 的 `url`、`thumb_url`、`thumb_small_url`、`width`、`height`；3. 下载原图与两张缩略图，检查扩展名、`Content-Type`、尺寸、像素与是否含 EXIF；**原图与上传文件按「去除后」口径比较：把两者解码为像素逐值比较、读取方向值**（不再比较字节）；4. S1 用途换成私有的 `REFERENCE_IMAGE` 再传一次，用 API-394（`variant=THUMB_800` / `THUMB_400`）下载缩略图；5. 不引用上传的文件，等未引用清理任务执行后（24 小时，用 API-404 推进；以 api 设计为准）检查存储目录。
- **预期结果**：
  - **格式**：无论原图是 jpg、png 还是 webp，`thumb_url` 以 `_800.jpg`、`thumb_small_url` 以 `_400.jpg` 结尾，`Content-Type: image/jpeg`，与原图在同一可见性目录（公开用途在公开目录、私有在私有目录）；原图 `url` 扩展名与格式不变（S2 为 .png、S3 为 .webp）；缩略图不含 EXIF 等元数据。
  - **EXIF 方向**：S1（方向 6）的 FileRef `width` = 3000、`height` = 4000（显示方向，不是原始 4000 × 3000）；400 缩略图约 400 × 533、800 缩略图约 800 × 1067（允许 ±1px）；缩略图中红色标记块出现在**右上角**（方向 6 转正后），不是左上角；方向 3 / 8 同样转正（标记块分别在右下 / 左下）、宽高随之取显示方向；方向值非法或无 EXIF 的按不旋转处理，**上传成功**，宽高为 4000 × 3000。**原图不再与上传字节一致**（CHG-005 起原图是去除隐私信息后的文件）：下载的原图解码后像素与上传文件逐值相同，方向值仍为上传时的值（6 / 3 / 8），无 EXIF 或方向值非法的样本下载文件不带有效方向、显示不旋转；`size_bytes` 为保存后的实际大小，不断言等于上传长度。
  - **带方向的 png（CHG-005）**：S6（eXIf 在 IDAT 之前，方向 6）的 FileRef `width` = 400、`height` = 600（显示方向，不是 600 × 400）；400 缩略图约 267 × 400（宽 ≈ 400 × 400 ÷ 600，±1px，高 400）、800 缩略图不放大，为 400 × 600；缩略图红色标记块在**右上角**；原图 png 在浏览器中显示为竖向，与列表缩略图、详情方向一致（此前缩略图与宽高不处理方向，属设计疏漏，现一并修正）；S6b（eXIf 在 IDAT 之后，浏览器忽略）宽高为 600 × 400、不旋转，下载文件不含 eXIf。webp 即使带 EXIF 方向也**不旋转**（原图不保留方向），缩略图与宽高不旋转。
  - **透明底**：S2 缩略图（JPEG 无 alpha）原透明区域像素为白色（每通道 ≥ 253），不是黑色；不透明蓝色区域保持蓝色；半透明区域为与白色混合后的浅蓝。
  - **不放大**：S4（500 × 400）的 400 缩略图宽 400、800 缩略图宽 **500**（= 显示宽度，不放大），高 400；S3 的 400 / 800 宽为 400 / 800，高 320 / 640。
  - **长条图清晰**：S5 上传成功；800 缩略图宽 800、高约 5217（= 18400 × 800 ÷ 2760），400 缩略图宽 400；文字条在 800 缩略图中肉眼可辨（与原图对应位置比对，人工查看 1 张并附图，自动化只断言尺寸与非全白 / 非全灰）。作为对照，旧规则会把此类图缩到宽度只有二三百像素。
  - 第 4 步：私有目录中存在 `_400.jpg`、`_800.jpg`；`THUMB_800` / `THUMB_400` 返回 `image/jpeg`，带 `Cache-Control: private, max-age=3600`。
  - 第 5 步：原图与两张缩略图三个文件同时被删除，存储目录无残留。

### TC-197 上传按账号限流与同时处理 3 个的上限（42901）
- **关联**：REQ-008-AC1（api/system.md API-393「限流」、4.4 第 4 条，api.md 1.14，V1.9 / V1.11）｜**Sprint**：1A｜**P1 / 安全**｜**自动化**：是（tests/api/system/upload-limit.spec.ts）
- **前置条件**：API-397 重置（清除上传限流计数）；买家 A、买家 B；商家墨石斋、青石居；运营 admin。**本用例专门验证限流，不得调用 API-406（它不覆盖上传限流）；各步之间用 API-397 重置清零，不要等窗口自然过期，只有第 5 步等待真实 60 秒**。小样本：1 个约 20KB 的 jpg；慢样本：4000 × 4000 有损 webp（处理约 5～7 秒），商家用途 `DESCRIPTION_IMAGE`。
- **步骤**：
  1. 买家 A 用不在买家白名单的用途（如 `PRODUCT_IMAGE`）上传 5 次；再用 `AFTERSALE_EVIDENCE` 上传：10 次小 jpg + 10 次 gif（26001）共 20 次，立刻发第 21 次；
  2. 紧接着买家 B 上传 1 次小 jpg；
  3. 商家墨石斋用 `DESCRIPTION_IMAGE` 连续上传 60 次小 jpg，再发第 61 次；同一时刻运营 admin 用 `KNOWLEDGE_IMAGE` 上传 1 次；商家青石居上传 1 次；
  4. API-397 重置；商家墨石斋**同时**发起 4 个慢样本上传（4 个请求几乎同时发出）；全部结束后再同时发 3 个；
  5. API-397 重置；买家 A 发 21 次（第 21 次得 42901）后真实等待 60 秒再上传 1 次。
- **预期结果**：
  1. 用 `PRODUCT_IMAGE` 的 5 次返回 26006（**用途校验在限流之前，不计入次数**）；之后的 20 次：10 次成功、10 次 26001（**通过限流后无论成败都计 1 次**）；第 21 次返回 **42901**（HTTP 429），未生成 `sys_file`；
  2. 买家 B 成功（按「端 + 账号」独立计数）；
  3. 前 60 次成功，第 61 次 42901；运营、青石居各自成功（商家 60 次、运营 60 次互不占用，买家与商家端分开计数）；
  4. 4 个同时请求中：**3 个成功、1 个立即 42901**（不等待处理完；返回时间 < 2 秒），3 个成功的文件依次处理（一个账号的文件逐个处理，总耗时约为单个耗时的 3 倍）；全部结束后再同时发 3 个全部成功（上限只计「处理中」，结束即释放）；42901 的那一个未生成 `sys_file`，不占用存储；
  5. 第 21 次 42901；等待 60 秒后（滑动窗口过去）再次上传成功。
- **CHG-005 核对**：本用例没有比较上传与下载内容的断言，用例不变；两类样本须结构完整（jpg 有 EOI），否则会得 26008 而不是成功。慢样本 4000 × 4000 有损 webp 的改写只复制 `VP8 ` / `ALPH` 块，耗时增量可忽略，处理耗时仍按 5～7 秒记录（改写与处理在同一子进程内，不改变「同时处理 3 个」「逐个处理」的判断）。
- **备注**：第 4 步慢样本耗时受机器性能影响（总耗时 ≤ 30 秒才不触发 26501）；若慢样本在测试机上超过约 8 秒 / 个，改用 2000 × 1600 webp（约 1.3 秒）并在报告注明。

### TC-198 恶意图片约 20 秒内返回 26008，且他人单张上传仍成功
- **关联**：REQ-008-AC1（api/system.md 4.4「处理资源」第 1～3 条、4.5，architecture.md ADR-016、ADR-017、13.24、13.25，V1.11 / V1.12 / V1.13；V1.6 按 CHG-005 修改样本）｜**Sprint**：1A｜**P1 / 安全**｜**自动化**：是（tests/api/system/upload-malicious.spec.ts；运行约 2～3 分钟，单独标记 @security，不进入每次提交的快速集）
- **前置条件**：运行环境为应用镜像（子进程限制在镜像中生效，不用本地 IDE 启动）；商家墨石斋、青石居；买家 A；样本由脚本生成并记录构造方式（不提交）：
  - M1：**处理耗时超过 20 秒的「大量扫描段」jpg**（CHG-005 起改用此类：渐进式 JPEG，SOS 扫描段个数达数十万个（13.24 实测约 48 万个扫描段、249MB 内存、20.0～20.3 秒超时），在 10MB 以内；构造方法：用脚本生成一个合法的渐进式 JPEG 头部（SOI、DQT、SOF2、DHT），再循环写入大量最小的 SOS 段 + 空压缩数据，直到接近 10MB，最后写 EOI；**必须以 EOI 结束**，缺 EOI 会被改写判为截断而立即 26008，达不到本用例要验证的 20 秒超时）。**不得再用「大量 APP / COM 段、大量空标记段」「png 大量空辅助块、zTXt / iTXt 压缩文本炸弹」作为超时样本**：这些附加段在保存前先被去除，现在**很快成功**（architecture.md 13.25「攻击样本的变化」），见步骤 6。构造以脚本与 13.24、13.25 的实测样本为准，不依赖任何本机目录中的旧脚本；
  - M2：**使子进程堆超过 512MB 的样本**（在 5100 万 / 1600 万像素以内但解码内存超限的构造，以实测样本为准；CHG-005 起须结构完整——jpg 有 EOI、png 有 IEND、webp 的 RIFF 长度正确，且内容全在白名单内，否则会被改写阶段提前判为 26008 或去除后变成正常图，达不到验证内存上限的目的）；
  - M3：正常小 jpg。
- **步骤**：
  1. 商家墨石斋上传 M1，记录返回码与耗时；上传 M2 同样记录；
  2. 商家墨石斋**持续**上传 M1（串行，每个返回后立即发下一个，连续约 60 秒）；同期商家青石居**每次只传 1 张** M3，间隔约 5 秒，共 8 次；同期调用一个普通读接口（如 API-395 公共字典）每秒 1 次，记录耗时；
  3. 商家墨石斋持续上传 M1 的同时，买家 A 与商家青石居各一次性同时上传 3 张 M3，记录各张结果（**观察项**）；
  4. 停止攻击后，商家青石居再上传 3 张 M3；
  5. 查看应用日志、容器重启次数、存储目录；
  6. **快速成功类样本（CHG-005 新增）**：商家墨石斋分别上传 M4（jpg，带数万个 APP / COM 段、数十万个空标记段，10MB 以内，EOI 完整）、M5（png，数十万个空辅助块或 zTXt / iTXt 压缩文本炸弹，解开后远超声明尺寸，IEND 完整）、M6（jpg，保留标记 `FF F0` 之后藏扫描段）、M7（jpg，第一个 EOI 之前没有图像、图像藏在其后）、M8（mp4，4900 个空 trak、超大 mvhd），记录返回码与耗时，并下载 M4、M5 的原图用元数据读取工具检查。
- **预期结果**：
  1. M1、M2 都返回 **26008**（HTTP 422），M1 耗时约 20 秒（19～26 秒，由超时强制结束；允许启动开销）；响应前没有产生 `sys_file` 与残留文件；
  2. 墨石斋的 M1 每个都在约 20 秒内返回 26008；青石居**每次只传 1 张的 M3 全部成功**（单张最长等待约 27 秒，不超过 30 秒，不返回 26501）；普通读接口全程正常（200，响应时间不出现持续的数十秒卡顿）；
  3. **观察项，不作为失败判定**：设计（api/system.md V1.12）接受「一次传多张时部分图片等满 30 秒返回 26501」（实测 3 张同时传 1 张成功、2 张 26501）；记录每张的结果与耗时，写入报告；若出现 26501 以外的 5xx、或应用不可用，则判失败；
  4. 攻击停止后，青石居 3 张 M3（串行重试）全部成功；
  5. 应用进程与容器在整个过程中**没有重启、没有 OOM**；日志有 WARN（含端、账号、用途、格式、大小、原因）；超时与堆溢出的子进程已退出，无残留子进程；存储目录无临时文件残留；
  6. M4、M5 **很快成功**（远小于 20 秒，不得返回 26008），下载的原图中附加段已全部去除（用段 / 块遍历断言只剩白名单内容，ICC 之外无 APP / COM 段、无文字块，不只查植入的标签）；M6 **20 秒内有结果**（26008 或成功都可，只断言应用不受影响、无残留）；M7 返回 **26008**；M8 返回 **26008**（耗时很短）；以上均不产生残留文件，失败的不产生 `sys_file`。
- **备注**：M1 若返回成功或耗时远小于 20 秒，先检查样本是否缺 EOI（被判为截断）或扫描段过少；M1 样本在部分测试机上可能 5 秒内即解码失败（返回 26008 但耗时远小于 20 秒）；此时耗时断言只要求 ≤ 26 秒，并在报告注明实际耗时。

### TC-199 私有文件签名过期 / 篡改 / 跨账号 / 跨端均 26404
- **关联**：REQ-008-AC1（私有可见性，api/system.md 4.2）、NFR-007（越权）；API-394、api.md 1.10｜**Sprint**：1A｜**P1 / 安全**｜**自动化**：是（tests/api/system/private-file.spec.ts）
- **前置条件**：API-397 重置；商家墨石斋上传 `REFERENCE_IMAGE` 得 F1（私有，商家本店、运营可见）；商家青石居、运营 admin、买家 A、买家 B 已登录；商家墨石斋上传公开图 `DESCRIPTION_IMAGE` 得 P1；买家 A 上传 `CS_IMAGE` 得 C1。通过返回 F1 的业务接口（如墨石斋引用 F1 的档案详情、运营查看同一档案）取得带签名的 `url`（含 `exp`、`sig`），分别记录墨石斋所见与运营所见的 `url`。
- **步骤**：
  1. 墨石斋（上传者）不带签名 GET F1 的 `content`，分别 `variant` 缺省、`THUMB_800`、`THUMB_400`；
  2. 运营用业务接口返回的签名地址 GET F1；
  3. 青石居不带签名 GET F1；青石居用墨石斋的签名地址 GET F1；运营用墨石斋的签名地址 GET F1（签名中的账号 ≠ 当前会话）；
  4. 把运营签名地址的 `sig` 改 1 个字符、把 `exp` 改成更晚的时间（`sig` 不变）、把路径 `file_id` 换成另一个私有文件、去掉 `exp` / `sig`；
  5. 用运营的签名地址，在**商家端**路径（`/api/v1/merchant/files/{id}/content`，运营账号会话不符）与运营端路径访问；
  6. 用 API-404 把时钟推进 2 小时 + 1 分钟后（**RQ-17 已关闭**：代码已核对，签名过期判断使用可注入时钟，用 API-404 即可验证），再用运营原签名地址 GET F1；之后重新通过业务接口取新地址再 GET；
  7. 对公开文件 P1 调用 API-394；买家 A 带任意签名 GET C1（会话对方）；不登录 GET F1；`file_id` 不存在。
- **预期结果**：
  1. 200 返回文件流；原图 `Content-Type` 为文件 MIME，缩略图为 `image/jpeg`；`Cache-Control: private, max-age=3600`、`Content-Disposition: inline`；
  2. 200；
  3. 均为 **26404**（HTTP 404，与「文件不存在」同码，响应体无法区分，不泄露文件是否存在）；
  4. 均 26404；
  5. 商家端路径下运营会话不满足端要求，不返回文件内容（26404 或 40101 / 40302，以端鉴权先于文件处理的实际校验顺序判定，不得返回文件）；运营端路径仍 200（回到第 2 步同一会话）；
  6. 推进后旧地址 **26404**（签发后 2 小时有效）；新取得的地址 200；
  7. P1 返回 26404（公开文件不经本接口，按不存在处理）；C1 对会话对方不使用签名，只认上传者，买家 B 或带签名的访问者 26404，买家 A 本人 200；不登录 40101；不存在的 `file_id` 26404。
- **备注**（V1.6）：RQ-17 已关闭，API-404 注入的时钟同时作用于签名过期判断，第 6 步按预期结果执行并判定，不再有「无法验证记阻塞」的分支。**CHG-005 核对**：本用例的「200 返回文件流」只断言状态码、响应头与内容非空，不比较内容与上传字节是否一致；若要核对内容，按 TC-900 的口径（解码后像素一致），不得按字节。上传的 F1、P1、C1 样本须结构完整（jpg 有 EOI）。

---

## 4. 本分册覆盖情况
本分册（V1.5：195 → 199 条，TC-196～TC-199 均挂 REQ-008-AC1；**V1.6：199 → 220 条，新增 TC-900～TC-920，覆盖 CHG-005 新增的 REQ-008-AC7～AC12 与 NFR-021**）20 条需求、112 条验收标准（含已废弃的 REQ-044-AC5；V1.1 新增 CHG-004 的 REQ-005-AC9、REQ-038-AC5，V1.6 新增 REQ-008-AC7～AC12，有效 111 条）全部有用例覆盖（已废弃的 AC5 不设计用例）。TC-191 为「不适用（登记风险）」，REQ-044-AC6 的覆盖保留、执行按用户决定不进行。需求 → 验收标准 → 用例的覆盖矩阵见总纲 `docs/06-test/test-cases.md` 第 8 节；需求问题见总纲第 9 节。

---

## 5. CHG-005 新增用例：上传文件去除隐私信息（TC-900～TC-920，V1.6）

> 依据：CHG-005（已批准）、PRD V1.5 NFR-021 与 REQ-008-AC7～AC12、api/system.md V1.13 的 4.5、architecture.md V1.19 的 ADR-017 与 13.25、ux-spec 分册 B V1.4 的 PG-054。
> **编号说明**：本分册 TC-001～TC-199 已用完，按总纲 3.1「TC-900～TC-999 预留给后续变更新增」取下一个可用编号，本版使用 TC-900～TC-920（21 条）；用例总表（第 2 节）与总纲 3.1 同步登记。TC-196、TC-198 等的调整见各用例的「V1.6」标注。

### 5.1 判定口径与工具（本节全部用例共用）
1. **断言「结果只剩白名单内容」，不能只查植入的标签**：下载文件必须按结构遍历（jpg 按标记段、png / webp 按块、mp4 按盒），列出全部段 / 块 / 盒，断言每一个都在 api/system.md 4.5 的白名单内（jpg：SOI、可选的 JFIF 18 字节 APP0、至多一个 36 字节的最小 EXIF（只含方向）、ICC 的 APP2、`Adobe` 的 12 字节 APP14、SOF0～2、DHT、DQT、DRI、SOS 与压缩数据、EOI；png：IHDR、PLTE、tRNS、IDAT、IEND、第一个 IDAT 之前的 iCCP / sRGB / gAMA / cHRM / cICP / mDCV / cLLI、acTL / fcTL / fdAT、至多一个 38 字节的最小 eXIf；webp：VP8X、ALPH、`VP8 `、VP8L、ICCP；mp4：4.5 第 6 条 (a) 的白名单盒，其余为 `free` 且内容全 0）。**同时**用元数据读取工具（exiftool）确认字段不存在，并在整个文件字节中搜索样本里植入的每一个唯一字符串（每个植入字段使用形如 `INK-PLANT-<字段>-<随机数>` 的唯一 ASCII 串）找不到。三项都要通过。
2. **像素逐值比较**：把上传文件与下载文件分别用同一解码器解码为像素（保留 alpha、不做色彩转换），宽高相同、每个像素每个通道值相同（差异 = 0，不是「近似」）。动图 png 比较默认图像与每个 fcTL / fdAT 块的字节。
3. **音视频样本逐字节比较**：按采样表取出视频轨、音频轨的每个样本，字节串逐一相同（或用 `ffmpeg -map 0:v -c copy -f md5 -` 与 `-map 0:a` 分别对上传前后的文件计算后比较，两种方式任选其一并在报告注明），同时断言文件总长度不变。
4. **ICC 自身字段除外**：色彩配置要求「字节完全相同」；元数据读取工具输出中 `ICC_Profile` 分组下的名称、版权、日期、设备等字段不计入「读不到」的断言（过滤该分组后再判）。
5. **不搜 `Lavc`、`x264` 等编码器文字**：它们写在视频编码数据内部，属已知限制（api/system.md 4.5 第 8 条），在整个文件中搜索它们会误判。「读不到软件名称」只查**植入的字符串**与容器层字段。
6. **样本由脚本运行时生成**，放在系统临时目录，用后删除，**不向仓库提交任何真实照片或视频，也不提交生成的大文件**；各样本的构造方法写在 5.2，不依赖任何本机目录中的旧脚本（如开发期的 `D:\rv-t010`）。真实手机视频只用于上线前人工验证（TC-920），**不入库**。
7. **工具**：exiftool（读取元数据）、Pillow 或等效库（生成样本、解码比较）、ffmpeg / ffprobe（生成与读取视频）；测试准入时核实这些工具在测试机上可用，缺失的受影响用例标「阻塞」并报告，不伪造结果。
8. 上传限流与同时 3 个的上限按本分册约定第 7 条处理；失败用例的「存储无残留」= 公开与私有存储目录中没有该文件及其 `_800.jpg` / `_400.jpg` 缩略图，临时工作目录已清除，`sys_file` 没有新记录（只读 SQL 或前后文件数对比）。
9. 下载方式：公开图经 FileRef 的 `url`（公开地址，不需登录）；私有图由上传者本人经 API-394（上传者无需签名），其他有权限的账号经业务接口返回的带签名地址（业务页面就绪后补测，见 TC-906）。

### 5.2 样本构造方法
每个样本都是脚本运行时生成。「标记块」指在图像左上角画的 200 × 200 纯红块（RGB 255,0,0），用于判定方向。

| 样本 | 格式与尺寸 | 构造方法 |
|---|---|---|
| P1 | jpg，4000 × 3000，约 5MB | 用 Pillow 画渐变底（保证压缩后约 5MB）+ 左上角红色标记块，保存为基线 jpg；再用二进制方式在 SOI 之后写入：APP1 EXIF（方向 = 6；GPS IFD：经纬度、海拔；拍摄时间、数字化时间、修改时间；相机品牌与型号；软件名称；作者；版权；备注与图像描述；IFD1 内嵌缩略图（一张带自己 SOI / EOI 的小 jpg）），再加 APP1 XMP（`http://ns.adobe.com/xap/1.0/`，含植入字符串）、APP13 IPTC、一个 COM 段、一个厂商私有 APP 段（如 APP5，内容为植入字符串，用来验证「没见过的私有数据也会被去掉」），并在第一个 EOI 之后追加一段含植入字符串的尾部数据。每个字段的值都含各自的唯一植入串 |
| P1 的方向变体 | 同 P1 | 把 EXIF 方向值改为 1、2、3、4、5、7、8；另做「没有方向标记」（删去方向标签）与「方向值非法」（99）的变体。尺寸可缩小到 1600 × 1200 以加快 |
| P2 | png，1000 × 800 | Pillow 保存后重组块序列：IHDR、iCCP（Display P3 色彩配置，取自 Pillow 的 ImageCms 生成或随脚本携带的配置文件）、tEXt（Author、Description，含植入串）、tIME、pHYs、IDAT、IEND |
| P3 | webp，1000 × 800（有损） | Pillow 保存时写入 `exif`（含 GPS）、`xmp`、`icc_profile` 三项，各含植入串 |
| P4 | jpg，1600 × 1200 | Pillow 保存时写入 `icc_profile`（如 sRGB 或 Display P3 配置）与含 GPS 的 EXIF（方向 1） |
| P7 | png，宽 600、高 400 | 手工拼块序列：IHDR、**eXIf（在 IDAT 之前，只含方向 = 6，另含植入的作者串 ）**、IDAT、IEND；左上角红色标记块 |
| P7b | 同 P7 | eXIf 放在 IDAT **之后**（浏览器忽略它） |
| P5a | jpg，约 1600 × 1200 | 基于 P1 类样本：EXIF 段的长度字段正确，但 IFD 中的偏移（IFD0 的 GPS 指针、IFD1 偏移）指向段之外（如 0x7FFFFFF0）；段内含植入串；图像数据与 EOI 完整 |
| P5b | jpg，小于 60KB | EXIF 段长度字段改为 0xFFFF，使它越过文件末尾；其余结构正常 |
| P5c-1 | jpg，小于 60KB | **不带内嵌缩略图**；EXIF 段长度字段改短几个字节（如 -8），使「错误后的位置」落在 EXIF 段内部；植入串只用 ASCII，**残余的字节里没有 `FF`**，这样解码器按错误位置继续找标记时把残余当作杂散字节跳过，仍能找到后面的真实标记并正常解码。改短到内嵌缩略图中间的构造禁用（解码器与浏览器会把缩略图当主图，结果不稳定） |
| P5c-2 | jpg，小于 60KB | 同上，但把 EXIF 段长度字段改**大**，使「错误后的位置」仍在文件内，却越过帧头（SOF）落入图像数据，后续无法解码 |
| P6a | jpg | 文件头与 EXIF 完整，图像数据截去后半部分，没有 EOI |
| P6b | jpg | 完整 jpg 只去掉最后 2 字节 EOI（JDK 仍能解码，必须由改写阶段拒绝） |
| V1 | mp4，约 3 秒，视频轨 + 音频轨 | 用 ffmpeg 生成（H.264 / AAC，或 VP9 / Opus，保证 Chrome 能播放；带测试音），再用脚本改写 `moov`：`mvhd` / `tkhd` / `mdhd` 创建与修改时间写非零；`tkhd` 矩阵写成旋转 90°；`moov/udta` 中放 `©xyz`（位置串）、品牌 / 型号 / 软件名（`©mak`、`©mod`、`©swr`，含植入串）；`moov/meta`；顶层 `uuid`（XMP）；`hdlr` 厂商代码写 `appl`。另做 `moov` 在 `mdat` 之后的变体 V1b |
| V2 | 同 V1 | 位置与设备按 iPhone 导出视频常见的写法：`moov/meta`（`hdlr` 类型 `mdta`）下 `keys` 与 `ilst` 键值表，键 `com.apple.quicktime.location.ISO6709`、`com.apple.quicktime.make`、`com.apple.quicktime.model`、`com.apple.quicktime.software`，设备为另一品牌型号（如 iPhone 15）；不含 `udta/©xyz` |
| V3 | 同 V1 | 在 V1 基础上加第三条轨道：`hdlr` 类型为 `meta`（定时元数据），采样表指向 `mdat` 中的若干样本，样本内容为重复的可识别坐标字节串（如 `INK-GPS-31.2304N-121.4737E`）；另在 `mdat` 内、音视频样本之间再放一块不属于任何轨道的同样字节串 |

### 5.3 用例详情

### TC-900 jpg 上传后去除拍摄位置等信息，方向与像素保持
- **关联**：REQ-008-AC7 ①②③、NFR-021（api/system.md 4.5 第 3 条）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/system/sanitize-jpg.spec.ts）
- **前置条件**：API-397 重置；商家墨石斋已登录；样本 P1（5.2）；exiftool 可用。
- **步骤**：1. 墨石斋以 `PRODUCT_IMAGE` 上传 P1，记录 FileRef；2. 下载 `url`（公开原图）、`thumb_url`、`thumb_small_url`；3. 按 5.1 第 1 条遍历下载的原图的全部标记段，并用 exiftool 读取全部标签；4. 在整个文件字节中搜索 P1 中植入的全部唯一字符串；5. 把 P1 与下载的原图分别解码为像素比较；6. 读取下载文件的方向值与 FileRef 的 `width`、`height`、`size_bytes`、`sha256`。
- **预期结果**：1. 上传成功（`code` = 0）；3. 段只含白名单内容：SOI、至多一个 JFIF、**至多一个 36 字节的最小 EXIF（只含方向）**、结构段、EOI，文件以第一个 EOI（`FF D9`）结束，**EOI 之后没有任何数据**；exiftool 读不到 GPS（全部 GPS 标签）、拍摄时间、数字化时间、修改时间、相机品牌与型号、软件名称、作者、版权、备注、图像描述、内嵌缩略图（`ThumbnailImage` / `IFD1` 不存在）、XMP、IPTC、注释（ICC 自身字段除外）；4. **没有一个植入串能搜到**（含 XMP、IPTC、COM、私有 APP 段、尾部数据中的）；5. 像素逐值相同，宽高均为 4000 × 3000（原始存储尺寸）；6. 方向值仍为 **6**，FileRef `width` = 3000、`height` = 4000（显示方向）；`size_bytes` = 下载文件的实际字节数且小于上传文件；`sha256` = 下载文件的 SHA-256。两张缩略图读不到任何元数据（详见 TC-906）。

### TC-901 jpg 其他方向值、无方向标记与非法方向值
- **关联**：REQ-008-AC7 ④（api/system.md 4.5 第 3 条「方向」）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/system/sanitize-jpg.spec.ts）
- **前置条件**：同 TC-900；P1 方向变体：方向 1、2、3、4、5、7、8，无方向标记，方向值非法（99）。**AC 明确要求 1、3、8 与无方向标记，2、4、5、7、99 为按 4.5 补充的边界**。
- **步骤**：1. 逐个上传（用途 `PRODUCT_IMAGE`，每批不超过 60 次 / 分）；2. 下载原图，读取方向值；3. 把上传文件与下载文件分别按各自的方向值转正（如 Pillow `ImageOps.exif_transpose`）后比较像素；4. 记录 FileRef 的 `width`、`height`；5. 下载 400 缩略图，检查红色标记块位置。
- **预期结果**：方向值 3、8（及 2、4、5、7）：下载文件的方向值与上传时相同，转正后像素逐值相同，缩略图红块位置与该方向转正后一致（方向 3 在右下，方向 8 在左下，方向 6 在右上）；方向 1、**没有方向标记**、方向值非法（99）：上传都成功，下载文件**不带方向标记或带方向值 1**，显示时不旋转，转正后（等于原样）像素与上传文件逐值相同，`width` × `height` = 4000 × 3000（缺失等同于方向 1）；方向 3 的 `width` × `height` = 4000 × 3000，方向 8 为 3000 × 4000；全部变体同样读不到植入的元数据（5.1 第 1 条）。

### TC-902 浏览器中显示方向与上传前一致（Chrome、Edge）
- **关联**：REQ-008-AC7 ③（红色标记块出现的位置与上传文件在浏览器中显示的位置一致）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/e2e/buyer/image-orientation.spec.ts；Chrome、Edge 渠道）
- **前置条件**：同 TC-900，P1（方向 6）已上传得到公开地址；另备 P1 方向 3、8 的变体。
- **步骤**：1. 浏览器打开一个只含 `<img src="file://上传前的 P1">` 的本地页，等 `complete`，记录 `naturalWidth` / `naturalHeight`，把图绘制到 canvas 读出左上、右上、左下、右下四个 200 × 200 区域的平均色；2. 对下载地址（FileRef `url`）重复第 1 步；3. 方向 3、8 的变体同样操作。
- **预期结果**：两张图的 `naturalWidth` × `naturalHeight` 都是 3000 × 4000（方向 6）；红色标记块都出现在**右上角**，canvas 读出的四个区域平均色逐一相同（差异 = 0）；方向 3、8 的红块分别在右下、左下，两张图一致。Chrome 与 Edge 结果相同。

### TC-903 png、webp、jpg 的色彩配置保留，文字块等去除，像素与格式不变
- **关联**：REQ-008-AC8 ①②③④（api/system.md 4.5 第 3～5 条）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/system/sanitize-color.spec.ts）
- **前置条件**：同 TC-900；样本 P2（png，Display P3、文字块、tIME）、P3（webp，EXIF 含 GPS、XMP、ICC）、P4（jpg，ICC、GPS）。
- **步骤**：1. 墨石斋用 `DESCRIPTION_IMAGE` 分别上传 P2、P3、P4；2. 下载公开原图；3. 按 5.1 第 1 条遍历块 / 段，exiftool 读取，搜索植入串；4. 提取上传文件与下载文件中的色彩配置字节（png：iCCP 解压后的数据；webp：ICCP 块；jpg：各 `ICC_PROFILE` APP2 段拼接）比较；5. 解码比较像素（P3 为有损 webp，用同一解码器解码两个文件）；6. 读取 FileRef 的 `mime_type` 与 `url` 扩展名、响应 `Content-Type`。
- **预期结果**：①文字块（Author、Description）、tIME、pHYs、EXIF（含 GPS）、XMP 全部读不到、植入串搜不到，段 / 块只含白名单（ICC 自身的名称、版权、日期、设备字段除外）；②色彩配置仍在，**字节与上传文件的完全相同**（iCCP 块的色彩数据、ICCP 块、APP2 数据）；③宽高相同，**每个像素每个通道值逐一相同（差异 = 0）**，P2 的 png 保留 iCCP 块位于 IDAT 之前；④格式不变：P2 仍为 png（`.png`、`image/png`），P3 仍为 webp（`.webp`、`image/webp`，VP8X 标志位只剩 ICC 与透明），P4 仍为 jpg（`.jpg`、`image/jpeg`）。

### TC-904 带方向的 png：保留方向，宽高与缩略图按显示方向
- **关联**：REQ-008-AC8 ⑤（api/system.md 4.5 第 4 条「方向与位置」）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/api/system/sanitize-png-orientation.spec.ts；浏览器显示部分 tests/e2e/buyer/image-orientation.spec.ts）
- **前置条件**：同 TC-900；样本 P7（600 × 400 png，eXIf 在 IDAT 之前，方向 6）。
- **步骤**：1. 墨石斋以 `DESCRIPTION_IMAGE` 上传 P7；2. 下载原图，遍历块并读取 eXIf；3. 记录 FileRef 的 `width`、`height`；4. 下载两张缩略图读尺寸与红块位置；5. 在 Chrome 中分别用 `<img>` 显示原图与缩略图，读 `naturalWidth` / `naturalHeight`；6. 把上传文件与下载原图解码为像素比较。
- **预期结果**：2. 下载文件的 eXIf **只有方向值 6**（38 字节的最小块，位置仍在 IDAT 之前，CRC 正确），植入的作者串搜不到；3. `width` = **400**、`height` = **600**（显示方向，不是 600 × 400）；4. 缩略图为竖向（高 > 宽），400 缩略图约 267 × 400，红块在**右上角**；5. 原图、缩略图在浏览器中都显示为竖向，方向一致（原图 400 × 600）；6. 像素逐值相同（解码得到的原始存储像素，宽 600 高 400）。

### TC-905 像素逐值相同的格式边界集合
- **关联**：REQ-008-AC8 ③（像素逐值）与 NFR-021 范围（architecture.md 13.25 测试要求）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/system/sanitize-pixels.spec.ts，表驱动）
- **前置条件**：同 TC-900；样本由脚本生成：jpg 方向 1～8 各一（1600 × 1200）；渐进式 jpg；4:4:4 且无 JFIF 的 jpg；灰度 jpg；带 `Adobe` APP14 的 jpg；png：调色板（带 tRNS）、RGBA、16 位、灰度、带 gAMA / cHRM / sRGB 块、`eXIf` 在 IDAT 之后（P7b）、含两个 eXIf（只留第一个 IDAT 之前的第一个）、tEXt 在 IDAT 之后；**动图 png（acTL / fcTL / fdAT）**；webp：有损、无损、带透明（ALPH）、数据块为奇数长度。
- **步骤**：逐个以 `DESCRIPTION_IMAGE` 上传并下载原图，按 5.1 第 2 条比较像素，按第 1 条遍历结构。
- **预期结果**：全部上传成功；像素逐值相同、格式不变；色彩相关块（gAMA、cHRM、sRGB、iCCP 等，位于 IDAT 之前的）与 `Adobe` 12 字节段保留且字节相同；P7b 与 tEXt 等去除、无 eXIf；动图 png 的 acTL / fcTL / fdAT 块**逐字节相同**，原图仍是动图，缩略图取默认图像；带 JFIF 的 jpg 只留固定的 18 字节 JFIF（无分辨率、无内嵌缩略图）；无 JFIF 的 jpg 不凭空增加 JFIF。

### TC-906 全部 11 个图片用途（公开与私有）都去除，缩略图同样不含元数据
- **关联**：REQ-008-AC9（api/system.md 4.2、4.5 第 1 条「所有用途走同一条路径」）｜**Sprint**：1A（`QUALIFICATION`、`WORKS_IMAGE` 的申请人身份 S3 补测）｜**P0 / 功能**｜**自动化**：是（tests/api/system/sanitize-purposes.spec.ts，**按 api/system.md 4.2 的用途白名单参数化**，新增用途自动纳入）
- **前置条件**：API-397 重置；买家 A、商家墨石斋、运营 admin 已登录；样本：含 GPS、拍摄时间、相机型号的 jpg（同 P1 的构造但尺寸按用途要求缩小，每张 ≤ 2MB）：`PRODUCT_IMAGE` / `ARCHIVE_IMAGE` 用 1600 × 1200（短边 ≥ 800），`SHOP_LOGO` 用 800 × 800 正方形，其余用 1600 × 1200。每批不超过限额，批间 API-397 重置（约定第 7 条）。
- **步骤**：对下表 11 个用途逐一用有权上传的账号上传并下载原图与两张缩略图：

  | 用途 | 上传账号 | 下载方式 |
  |---|---|---|
  | `PRODUCT_IMAGE`、`DESCRIPTION_IMAGE`、`ARCHIVE_IMAGE`、`SHOP_LOGO` | 商家墨石斋 | 公开地址 |
  | `KNOWLEDGE_IMAGE` | 运营 admin | 公开地址 |
  | `REFERENCE_IMAGE`、`REJECT_EVIDENCE`、`QUALIFICATION`、`WORKS_IMAGE` | 商家墨石斋 | API-394（上传者本人，无需签名） |
  | `CS_IMAGE`、`AFTERSALE_EVIDENCE` | 买家 A | API-394（上传者本人） |

  另：业务页面就绪后（S2 / S3），由「有权限的对方」再下载一次——商家经售后 / 客服业务接口返回的签名地址或 API-177 / API-187 取 `CS_IMAGE`、`AFTERSALE_EVIDENCE`，运营经业务接口取 `REFERENCE_IMAGE`、`QUALIFICATION`、`WORKS_IMAGE`、`REJECT_EVIDENCE`（申请人身份在 S3 登录后补测 `QUALIFICATION`、`WORKS_IMAGE`）——内容应与上传者下载的相同。
- **预期结果**：11 个用途每一个下载到的原图都按 5.1 第 1 条断言**只剩白名单内容**，读不到 GPS、拍摄时间、相机型号等 AC7 所列信息（ICC 自身字段除外），植入串搜不到；每个文件的 `_800.jpg`、`_400.jpg` 两张缩略图同样不含任何元数据（遍历段只有结构段，无 APP1 / APP13 / COM）；用途数量与 api/system.md 4.2 的图片用途数一致（11；表中缺任一用途则用例失败，提示补充）。公开用途文件在公开目录、私有用途文件在私有目录。

### TC-907 演示图片目录不含任何元数据（AC9 前置检查）
- **关联**：REQ-008-AC9 前置检查（CHG-005 1.3「已上传的图片与演示图片」）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/api/system/demo-assets-scan.spec.ts，脚本调用 exiftool 与段遍历）
- **前置条件**：仓库 `deploy/demo-assets/public` 下的演示图片（设计记录为 72 个 jpg）；测试环境已 API-397 `DEMO` 重置，files 卷 `public/demo/` 下的实际文件。
- **步骤**：1. 对仓库目录下全部图片用 exiftool 读取（排除文件系统自带的 `File:` / `System:` 分组，如文件修改时间）并按 5.1 第 1 条遍历段；2. 对 files 卷 `public/demo/` 下实际文件重复；3. 核对数量。
- **预期结果**：**全部图片**读不到任何位置、时间、设备、软件、作者信息，没有 EXIF / XMP / IPTC / ICC / 注释段，没有 EOI 之后的尾部数据；两处文件数一致、与设计记录的数量相符（不符先核对再判）。发现有元数据的文件：登记缺陷，由 `deploy/demo-assets/tools/generate_placeholders.py` 重新生成。

### TC-908 EXIF 内部损坏但段长度可用：成功且无残留
- **关联**：REQ-008-AC10 ①、③（P5a、P5c-1；api/system.md 4.5 第 7 条）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/system/sanitize-corrupt.spec.ts）
- **前置条件**：同 TC-900；样本 P5a、P5c-1（5.2）。
- **步骤**：1. 墨石斋以 `PRODUCT_IMAGE` 分别上传 P5a、P5c-1（尺寸按用途要求准备到短边 ≥ 800）；2. 下载原图；3. 按 5.1 第 1 条遍历、exiftool 读取、搜索植入串；4. 把上传文件与下载文件解码为像素比较（P5a、P5c-1 在 JDK 与 Pillow 中应都能解码，先用样本脚本自检）。
- **预期结果**：两个样本都**上传成功**；下载文件**没有任何植入的位置、时间、设备、作者信息残留**（段只含白名单，植入串搜不到），**不允许上传成功但下载文件仍含任何植入的元数据**；P5a 像素与 P5a 解码结果逐值相同，方向读不到则按 1 处理；P5c-1 同样像素逐值相同。

### TC-909 EXIF 段长度越界、段长错误且无法解码、截断：26008 且无残留
- **关联**：REQ-008-AC10 ②、③、④（P5b、P5c-2、P6；api/system.md 4.5 第 7 条）｜**Sprint**：1A｜**P0 / 异常**｜**自动化**：是（tests/api/system/sanitize-corrupt.spec.ts）
- **前置条件**：同 TC-900；样本 P5b、P5c-2、P6a、P6b（5.2）；记录上传前公开与私有存储目录的文件清单与 `sys_file` 行数。
- **步骤**：1. 分别上传 P5b、P5c-2、P6a、P6b（用途 `PRODUCT_IMAGE`，尺寸按用途要求，P5 类样本较小时用 `DESCRIPTION_IMAGE`），记录返回码、提示与耗时；2. 失败后检查存储目录清单、临时工作目录、`sys_file` 行数；3. 上传一张正常图确认服务可用。
- **预期结果**：四个样本均返回 **26008**（HTTP 422，提示「文件已损坏或无法识别，请重新选择」）；存储中没有该文件及其 `_800.jpg` / `_400.jpg`，临时工作目录已删除，`sys_file` 没有新记录；P6b（只缺最后 2 字节 EOI）也被拒绝，即使解码器能解码；正常图随后上传成功。

### TC-910 截断与结构损坏的其他情形；同时截断且超像素上限返回 26008
- **关联**：REQ-008-AC10（P6 口径的扩展）、NFR-021（api/system.md 4.5 第 2、7 条）｜**Sprint**：1A｜**P1 / 边界**｜**自动化**：是（tests/api/system/sanitize-corrupt.spec.ts，表驱动）
- **前置条件**：同 TC-900；样本由脚本生成：png 去掉 IEND；png 某块长度越过文件末尾；webp 的 RIFF 声明长度大于实际；webp 某块长度越过 RIFF 末尾；jpg 某标记段的长度字段为 0 或 1；jpg 在第一个 EOI 之前出现第二个 SOI；jpg 在第一个 EOI 之前没有图像（图像数据藏在 EOI 之后）；**12000 × 9000 jpg 去掉最后 2 字节 EOI（同时截断且超 5100 万像素）**；**10001 × 5100 png 去掉 IEND（同时截断且超像素上限）**；对照：完整的 12000 × 9000 jpg、完整的 10001 × 5100 png；动图 webp（含 ANIM / ANMF）。
- **步骤**：逐个以 `DESCRIPTION_IMAGE` 上传，记录返回码；检查存储与 `sys_file` 无残留。
- **预期结果**：除对照样本外全部返回 **26008**；**两个「同时截断且超像素上限」的样本返回 26008，不是 26009**（改写先于尺寸检查）；完整的 12000 × 9000 jpg、10001 × 5100 png 对照样本仍返回 **26009**，`data` 含 `suggested_side_px`（沿用 TC-078）；动图 webp 返回 26008；全部失败无残留文件、无记录。

### TC-911 存储目录不可写：上传失败无残留，恢复后重传满足 AC7
- **关联**：REQ-008-AC10（处理失败；api/system.md 4.5 第 2 条，26501）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：部分（tests/api/system/sanitize-storage-failure.spec.ts；让目录不可写与恢复的命令为手工 / 脚本步骤）
- **前置条件**：应用镜像运行的测试环境（Compose 项目 `inkstone-test`）；商家墨石斋已登录；样本 P1。**让存储目录不可写的命令未实测**（architecture.md 13.25 注明由测试工程师核实）：设计给出的做法是对 files 卷的 `/data/files/public` 递归去掉写权限，测完恢复。**注意**：若应用在容器内以 root 运行，去掉写权限位并不能阻止 root 写入，此时该做法无效；备选做法（同样未实测）：用 Compose 覆盖文件把 files 卷改为只读挂载，或改变卷目录的属主。执行时先核实所选做法确实使上传失败，**核实结论与实际使用的命令写入测试报告**，核实不了则本用例记「阻塞」，不伪造结果。
- **步骤**：1. 记录公开目录的文件清单与 `sys_file` 行数；2. 使公开存储目录不可写（命令待核实，如 `docker compose -p inkstone-test exec <app> chmod -R a-w /data/files/public`）；3. 墨石斋以 `PRODUCT_IMAGE` 上传 P1；4. 检查目录清单、临时工作目录、`sys_file` 行数、应用日志；5. 恢复可写（命令待核实，如 `chmod -R u+w /data/files/public` 并核对属主）；6. 重新上传 P1，执行 TC-900 的全部断言。
- **预期结果**：3. 返回 **26501**（HTTP 503，提示「上传失败，请重试」）；4. 存储中没有 P1 及其缩略图，没有产生 `sys_file` 记录，临时工作目录已清除，应用日志有 ERROR；应用没有重启；6. 上传成功且满足 AC7（TC-900 全部断言通过）。（子进程异常退出、`sanitized` 缺失等情形由后端集成测试用替身进程覆盖，不在本用例范围。）

### TC-912 大小上限按上传的原文件判断，返回的大小为保存后的实际大小
- **关联**：REQ-008-AC11（api/system.md 4.2、4.5 第 2 条）｜**Sprint**：1A｜**P0 / 边界**｜**自动化**：是（tests/api/system/sanitize-size.spec.ts）
- **前置条件**：同 TC-900；样本：恰为 10 × 1024 × 1024 = 10,485,760 字节的 jpg（含 EXIF 与较大的 COM 段补足，**元数据部分含植入串**）；10,485,761 字节的 jpg；5,242,880 字节（5MB）与多 1 字节的 jpg（`CS_IMAGE`，买家 A）；2,097,152 字节（2MB）与多 1 字节的方形 jpg（`SHOP_LOGO`）；10MB 的 png（用 zTXt 补足）、10MB 的 webp（用大 EXIF 块补足）；全部结构完整。
- **步骤**：1. 墨石斋以 `PRODUCT_IMAGE` 上传 10,485,760 字节的 jpg；2. 记录 FileRef 的 `size_bytes`、`mime_type`、`width`、`height`，并解码上传文件得到宽高；3. 下载原图比较长度与 `sha256`；4. 上传 10,485,761 字节的 jpg；5. 上传 10MB 的 png、webp；6. 买家 A 与墨石斋分别上传 `CS_IMAGE`（5MB、+1）与 `SHOP_LOGO`（2MB、+1）。
- **预期结果**：1. **上传成功**（大小上限按用户选择的原文件判断，去除前恰等于上限也通过）；2. `size_bytes` 为**保存后的实际大小**（小于 10,485,760，因补足的注释段被去除），等于下载文件长度，`sha256` 为下载文件的 SHA-256；`mime_type` = `image/jpeg`，`width` / `height` 与上传文件解码值相同（变更前后一致）；4. 返回 **26002**（HTTP 422），无残留；5. png、webp 同样成功，格式不变；6. 恰等于上限的成功，多 1 字节的 26002；去除后变小的文件不会因此放宽上限（+1 字节的样本即使去除后小于上限仍然 26002）。

### TC-913 上传耗时：单张约 5MB 的 jpg，平均增加不超过 1 秒
- **关联**：REQ-008-AC11（耗时）、NFR-021｜**Sprint**：1A｜**P1 / 性能**｜**自动化**：是（tests/perf/upload-latency.spec.ts）
- **前置条件**：**演示环境**（`inkstone-demo`，本机 `http://localhost:8088`），单账号单张串行上传，无其他负载；样本：4000 × 3000、约 5MB 的 jpg（P1 类，含完整 EXIF）；**「变更前」基线**需要一个 CHG-005 实现之前的应用构建（建议用 T-010 合入点 `4abc086` 构建的镜像），在同一台机器、同一环境配置下测量；基线构建由项目经理 / 开发提供（待确认问题 1）。
- **步骤**：1. 在变更后的构建上，用 `PRODUCT_IMAGE` 连续上传该样本 10 次（间隔 ≥ 2 秒，不超过 60 次 / 分），逐次记录从发出请求到收到响应的耗时，取平均；2. 在基线构建上以相同方式测 10 次取平均；3. 计算差值。
- **预期结果**：变更后的平均耗时比变更前**增加不超过 1 秒**（架构师实测增加约 0.05～0.08 秒；阈值 1 秒留给波动）；10 次全部成功；报告列出两组 10 次的原始耗时、平均值、机器与测量地址。若基线构建无法提供，本用例记「阻塞」，不以「估计值」代替。

### TC-914 上传页面没有新增提示、确认或步骤，失败文案沿用
- **关联**：REQ-008-AC11（无感）、NFR-021｜**Sprint**：1A（随商品发布页面就绪）｜**P2 / 功能**｜**自动化**：是（tests/e2e/merchant/upload-no-extra-step.spec.ts）
- **前置条件**：商家墨石斋登录；孤品编辑页（PG-111）可用；样本 P1（含 GPS）、P6a（截断）。页面未就绪则记「阻塞」。
- **步骤**：1. 在 PG-111 的实物图上传处选择 P1，从选择到图片出现在列表，记录页面上出现的所有弹窗、提示、确认框、新增按钮与步骤；2. 对照变更前的操作（上传前后的点击次数与可见元素）；3. 选择 P6a，记录失败提示。
- **预期结果**：1. 选择文件后直接上传并显示缩略图，**没有新增任何提示、确认、选项或步骤**，页面表现与变更前一致（成功后的元素、点击次数不变）；3. 失败提示为「文件已损坏或无法识别，请重新选择」（沿用 26008 文案），没有新增文案。

### TC-915 mp4 视频去除位置、设备、软件与时间，旋转、时长保留，音视频数据逐字节相同
- **关联**：REQ-008-AC12 ①②③（api/system.md 4.5 第 6 条）｜**Sprint**：1A｜**P0 / 功能**｜**自动化**：是（tests/api/system/sanitize-video.spec.ts）
- **前置条件**：API-397 重置；商家墨石斋已登录；样本 V1、V1b（`moov` 在后）、V2（5.2）；exiftool、ffprobe / ffmpeg 可用；记录各样本上传前的时长、显示宽高、旋转角度。
- **步骤**：1. 墨石斋以 `PRODUCT_VIDEO` 分别上传 V1、V1b、V2；2. 下载公开视频；3. 遍历盒结构并用 exiftool 读取；4. 搜索植入串（位置串、品牌、型号、软件名）；5. 读取 `mvhd` / `tkhd` / `mdhd` 的创建与修改时间、旋转、时长、宽高；6. 按 5.1 第 3 条比较视频轨与音频轨的样本字节与文件总长度。
- **预期结果**：1. 上传成功；3、4. 盒只含白名单，`udta`（含 `©xyz`）、`meta`（含 iPhone 键值表）、`uuid`、品牌 / 型号 / 软件名**读不到、植入串搜不到**，被清除的盒是 `free` 且内容全 0，`hdlr` 的厂商代码与轨道名称、`stsd` 中的编码器名称字段为 0；5. 创建与修改时间**不是真实拍摄时间（为空或统一为 0）**；画面旋转仍为 **90°**，时长与显示宽高与上传前一致；6. **视频轨与音频轨每个样本的字节与上传文件逐字节相同**，文件总长度不变。不搜 `Lavc` / `x264`（5.1 第 5 条）。V1b 与 V1 结果相同（`moov` 在后同样处理）。

### TC-916 mp4 的元数据轨被清除，轨道数据中的坐标串搜不到
- **关联**：REQ-008-AC12 ④（api/system.md 4.5 第 6 条 (c)(d)）｜**Sprint**：1A｜**P0 / 安全**｜**自动化**：是（tests/api/system/sanitize-video.spec.ts）
- **前置条件**：同 TC-915；样本 V3（含元数据轨与不属于任何轨道的坐标块）。
- **步骤**：1. 墨石斋上传 V3；2. 下载；3. 遍历 `moov` 下的全部 `trak` 并读各轨的 `hdlr` 处理类型；4. 在**整个文件**中搜索植入的坐标字节串；5. 按 5.1 第 3 条比较音视频样本字节。
- **预期结果**：1. 上传成功；3. **只剩 `vide` 与 `soun` 两条轨道**，不存在元数据轨（exiftool 无第三个 Track）；4. **整个文件中找不到植入的坐标字节串**（包括元数据轨样本所在位置与样本之间的无主数据块，对应位置已清零）；5. 音视频逐字节相同、文件长度不变；视频仍可打开（ffprobe 无错误）。

### TC-917 去除后的视频可在 Chrome、Edge 中加载、播放与拖动进度
- **关联**：REQ-008-AC12 ⑤｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/e2e/buyer/video-playback.spec.ts；Chrome、Edge 渠道）
- **前置条件**：同 TC-915；V1、V2、V3 已上传。**使用 Chrome / Edge 渠道（`channel: 'chrome'` / `'msedge'`），不用 Playwright 自带的 Chromium**（它不含 H.264 / AAC 解码器）；或样本用 VP9 / Opus 编码。
- **步骤**：1. 浏览器用 `<video>` 加载下载地址；2. 等 `loadedmetadata`，读 `duration`、`videoWidth`、`videoHeight`；3. 设置 `currentTime` = 1.5 秒，等 `seeked`；4. 调用 `play()`，500ms 后读 `currentTime`、`webkitAudioDecodedByteCount`（或 `audioTracks`）。
- **预期结果**：能加载，`duration` ≈ 3 秒（与上传前一致），显示宽高与上传前一致（旋转 90° 后的宽高）；能拖动进度（`seeked` 触发，`currentTime` 约 1.5）；能播放（`currentTime` 前进、无 `error`）；有声音数据（解码字节数 > 0）。V1、V2、V3 全部通过。

### TC-918 结构损坏或无法确认干净的 mp4：26008，无残留，不允许成功但仍含元数据
- **关联**：REQ-008-AC12 ⑥（适用 AC10 的失败口径；api/system.md 4.5 第 6、7 条）｜**Sprint**：1A｜**P1 / 异常**｜**自动化**：是（tests/api/system/sanitize-video.spec.ts，表驱动）
- **前置条件**：同 TC-915；样本由脚本在 V1 的基础上破坏：`mdat` 盒长度为 0；盒长度小于盒头（8 字节）；盒长度超出上级盒；上级盒末尾剩 1～7 字节；缺少 `moov`；有两个 `moov`；某轨道的 `stco` 偏移指向 `mdat` 之外；分片 mp4（含 `moof`）且 `moov` 内另有一条元数据轨；音频条目声明 PCM 且统一样本大小为 1；`dref` 条目的「数据在本文件内」标志位为 0；文件被截去最后 10%。
- **步骤**：逐个以 `PRODUCT_VIDEO` 上传，记录返回码；失败后检查存储、`sys_file`、临时工作目录。
- **预期结果**：全部返回 **26008**（「文件已损坏或无法识别，请重新选择」），存储中不留文件，无 `sys_file` 记录，临时目录清除；**没有任何一个样本「上传成功但下载文件仍含植入的元数据」**；随后上传正常的 V1 仍成功。

### TC-919 PG-054 隐私政策页签首段文案
- **关联**：NFR-021（告知方式；ux-spec 分册 B V1.4 的 PG-054、CHG-005 1.3「是否要告知用户」）；PG-054 原有交互说明无对应验收标准（ux-spec 注明「无对应验收标准」）｜**Sprint**：1A｜**P1 / 功能**｜**自动化**：是（tests/e2e/buyer/agreement-page.spec.ts）
- **前置条件**：游客（未登录）；浏览器 Chrome，宽度 1280 与 360。（总纲与各分册此前没有 PG-054 的用例，本用例为新增。）
- **步骤**：1. 打开 `/…/PG-054-agreement.html#doc=privacy`（或应用中的隐私政策地址）；2. 读取正文首段（演示提示条之下、第一个章节标题之前）的文字；3. 切到「用户协议」页签（`#doc=user`）、「商家入驻协议」页签（`#doc=settle`）；4. 在 PG-050 登录页点《隐私政策》链接，核对新窗口落在隐私政策页签。
- **预期结果**：2. 正文首段**一字不差**为「您上传的图片和视频，我们在保存前会自动去除其中的拍摄位置、拍摄时间、设备等信息，只保留显示方向和色彩。」（逐字符比较，含标点；**不带「占位内容」标记**，该段不在 `placeholder` 样式中）；它位于演示提示条「本文本为演示期占位内容，正式文本由平台运营提供并经法务审核后替换。」之后、章节标题之前，页面上其他位置不重复出现；3. **用户协议、商家入驻协议页签不显示该段**；4. 新窗口打开隐私政策页签并显示该段；1280 与 360 宽度下均完整显示、无横向滚动。

### TC-920 真实手机视频上线前人工验证（不入库）
- **关联**：NFR-021 上线条件（CHG-005 1.3 变更项 2「上线条件」、architecture.md 13.25「上线前复核」第 2 项）｜**Sprint**：S4（上线前，不计入 1A 提测的执行率分母，见待确认问题 2）｜**P1 / 功能**｜**自动化**：否（人工）
- **前置条件**：用户提供两段**真实视频**：一段安卓手机直接录制的 mp4、一段 iPhone 视频经导出得到的 mp4。**视频只用于本次人工验证：不提交仓库、不放进 `tests/` 与 `docs/`、不上传到任何外部服务，验证后从测试机删除。** 测试环境为接近上线配置的演示环境。
- **步骤**：1. 先用 exiftool 读取原片，记下其中的位置、设备、创建时间；2. 商家以 `PRODUCT_VIDEO` 上传；3. 下载并用 exiftool 读取；4. 在整个文件中搜索原片中读到的坐标数值串、设备型号串；5. 在 Chrome 中打开商品视频，播放、拖动进度、听声音；6. 记录若被拒绝时子进程输出的原因。
- **预期结果**：两段视频**都能上传**（不被 26008 拒绝）、**能播放与拖动、声音正常、画面方向正确**，exiftool 读不到位置、设备、创建时间，整文件搜索找不到原片中的位置与设备串。若被拒绝，按 architecture.md 13.25 由架构师判断是否放宽规则，本用例判失败并登记缺陷。（HDR、AI 标识两项上线前复核不属于本用例。）

