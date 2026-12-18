# 接口分册 G01 · 账号与地址（account）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.3 |
| 状态 | 已评审 |
| 负责角色 | 架构师（接口包 A1） |
| 依据 | api.md V0.4（通用约定、错误码规则、G01 编号段 API-001～039）、architecture.md V0.4（6.1 认证与会话、ADR-006）、database.md V0.4（4.1～4.7 acc_*、4.50 sys_region、acc_* 表清单、5.1 枚举、6 编号）、PRD V1.2（REQ-001、REQ-002、REQ-003、REQ-039 规则 2 / 4、REQ-044 规则 4、第 3 章权限矩阵、P-10 / P-11）、交互说明 V1.1（PG-050～PG-054、PG-011-L1 / L2、PG-101、PG-201、ux-spec 6.7 / 6.9 / 6.14）、设计澄清（T-011 开发）、设计澄清（T-012 开发） |
| 更新日期 | 2026-12-18 |

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿（含与 A3 的交接：退出清除 `INK_GUEST`、登录后由前端调用 G05 API-144 归入游客会话；客服时间字段统一为 `service_hours_text`）：本组错误码（10xxx）；24 个接口（买家验证码 / 密码登录、密码设置与重置、当前买家、昵称、收货地址、行政区划；商家登录方式、验证码、登录、退出、当前身份；运营登录、退出、当前身份）；共享结构「收货地址对象」「行政区划节点」 | 架构师 | — |
| V0.2 | 2026-11-28 | 处理技术评审 design-review-v0.4：TL-B18（API-001 忘记密码对未注册手机号直接返回 10012、不发短信）；TL-B04（字段与列名同名：`is_remember`（原 `keep_login` / `is_keep_login`）、`username`（原运营 `account`）、`region_level`、`cs_hours`（原 `service_hours_text`））；TL-B15（主键写 `<资源>_id`：`buyer_id`、`address_id`、`application_id`；店铺对象用 `ShopBrief`；类型只用 JSON 类型名）；TL-B19 / TL-B13 核对（无改号）；TL-B20（依据版本） | 架构师 | design-review-v0.4 |
| V0.3 | 2026-11-28 | 框架定稿后的跟进（design-review-v0.4）：三端会话 Cookie 与 `INK_GUEST` 的 Path 收窄为本端接口前缀（买家 `/api/v1/buyer`、商家 `/api/v1/merchant`、运营 `/api/v1/ops`，api.md V0.4 1.2 / 1.3，TL-A11）；类型写法按 api.md V0.4 1.4 统一为 `object（结构名）` / `array（元素类型）`（TL-B15 跟进） | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-12-05 | 设计澄清（CR-T-001 澄清 5；接口契约与用户可见文案不变）：10001 文案占位符由 `{seconds}` 改名为 `{retry_after_seconds}`，与 `data` 键同名（api.md V1.4 1.4「文案占位符名 = `data` 键名」、2.5） | 架构师 | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07） |
| V1.2 | 2026-12-15 | 设计澄清（T-011 开发；**接口、字段、错误码不变**）：(1) 第 1 节与 API-002 统一验证码匹配规则为「只认最近一次发送的一条」，更正 API-002 原写的「最近一次未使用」；(2) 10006 的 `minutes` 写明向上取整、至少为 1；(3) API-008 登记昵称含换行 / 控制字符的字段码与文案；(4) 写明分期行为：T-061 前 `BUYER_PASSWORD` 返回 40001，T-119 前客户端标识头不生效；(5) API-002 写明客户端保持登录落库 `is_desktop=1`、`is_remember=0`（与 API-007 示例、database.md 4.4 一致） | 架构师 | 设计澄清（T-011 开发） |
| V1.3 | 2026-12-18 | 设计澄清（T-012 开发）（**接口数量、字段、错误码不变**）：(1) 第 1 节新增「密码字节上限」：设置密码在现有规则外校验 UTF-8 ≤ 72 字节（40001 `PASSWORD_RULE`，API-005、API-009 → T-061），登录时超过 72 字节按不匹配记失败（API-003、API-019、API-022）；(2) API-021 `application` 写明分期（T-095 前恒为 `null`）及 `APPLICANT` 时仍可能为 `null`；(3) API-022 写明运营账号名去首尾空白后区分大小写精确比对、失败计数按不区分大小写的登录标识共用（architecture.md V1.22 13.26） | 架构师 | 设计澄清（T-012 开发） |

---

## 1. 本组约定
- **会话**：登录成功以 `Set-Cookie` 下发 `INK_B_SID` / `INK_M_SID` / `INK_O_SID`（api.md 1.3），Cookie 属性 `Secure; HttpOnly; SameSite=Lax`，**Path 收窄到本端接口前缀**：`INK_B_SID` → `Path=/api/v1/buyer`、`INK_M_SID` → `Path=/api/v1/merchant`、`INK_O_SID` → `Path=/api/v1/ops`（api.md 1.2）；退出时以相同 Path 发送 `Max-Age=0` 清除，响应体不含令牌。会话以 `acc_session` 为准（令牌只存 SHA-256 摘要），Redis 缓存会话行 ≤ 60 秒；退出时删库、删缓存、清 Cookie（architecture.md 6.1）。
- **有效期**（Q-08 已确认）：

  | 端 | 请求条件 | 有效期 | Cookie |
  |---|---|---|---|
  | 买家网页 | `is_remember=false` | 绝对 24 小时 | 会话 Cookie |
  | 买家网页 | `is_remember=true` | 绝对 7 天 | 持久 Cookie 7 天 |
  | 买家 Windows 客户端 | `is_remember=true` 且请求头 `X-Inkstone-Client: desktop/<版本>` | 绝对 30 天（T-119 上线前按上一行 7 天处理，见 API-002） | 持久 Cookie 30 天 |
  | 商家 / 运营后台 | — | 2 小时无操作失效；绝对 24 小时 | 会话 Cookie |
- **验证码**（P-10）：6 位数字；有效期 5 分钟；同一手机号 60 秒内只能发送 1 次；同一手机号每天（北京时间自然日）最多 10 次，**按手机号合计所有用途**（database.md 5.1）；以 `acc_sms_code` 记录为准，不放 Redis。只认该手机号 + 用途下**最近一次发送的一条**（不论是否已使用）：没有发送过、已使用或不匹配 → 10003；匹配但已过期 → 10004。更早的验证码一律按 10003 处理，最近一条用掉后也不会重新可用。登录成功后该验证码标记已使用。本规则适用于本组与 G12 全部校验验证码的接口。短信发送失败（`SmsPort` 异常）不计入当日次数（REQ-001 异常与边界）。
- **演示验证码**：`inkstone.sms.provider=mock` 时，发送接口在 `data.demo_code` 返回验证码供页面显示「演示验证码：XXXXXX」；真实短信环境该字段恒为 `null`。
- **登录失败锁定**（P-11）：按「账号类型 + 登录标识（手机号或运营账号名）」在 `acc_login_guard` 计数；验证码错误、密码错误、账号不存在都计 1 次失败；连续 5 次失败即锁定 15 分钟，**第 5 次失败的响应直接返回 10006**；`minutes` = 距 `locked_until` 的剩余时间向上取整到分钟，至少为 1（锁定当次等于锁定时长）；锁定期间该标识用任何方式登录都返回 10006（REQ-001-AC4 / AC8）；登录成功清零。未注册的手机号同样计数与锁定（database.md 表 6）。
- **游客键 `INK_GUEST`**：会话 Cookie（`Secure; HttpOnly; SameSite=Lax; Path=/api/v1/buyer`），由 common 鉴权拦截器在买家端请求缺少该 Cookie 时下发，只用于游客导购会话归属与限流（guide.md）。登录成功后前端统一调用 G05 API-144 归入游客会话（该接口删除 `INK_GUEST`）；退出登录（API-006）同样清除 `INK_GUEST`。
- **与 G14 的内部协作**（message.md「请 A1 配合」）：account 实现 `DashboardContributor` 中的账号显示字段（商家首页脱敏账号 `phone_masked`、运营首页显示名「运营管理员（{账号}）」）。
- **三端隔离**（REQ-002 规则 2）：三类账号分表、分 Cookie、分路径前缀。商家登录接口只查 `acc_merchant`，运营登录接口只查 `acc_ops`；用运营账号名登录商家后台、用商家手机号登录运营后台，都返回 10009「账号或密码错误」，不暴露账号类型。
- **手机号脱敏**：本组「当前身份」类接口中的本人登录手机号一律返回脱敏值 `phone_masked`（`138****0001`，ux-spec 6.7「账号标识」）；收货地址中的手机号对本人完整返回（UQ-06）。
- **长度**：全部按 Unicode 码点、去除首尾空白后校验（api.md 1.9、NFR-017）。
- **密码字节上限**（V1.3 设计澄清 T-012，architecture.md 6.1）：BCrypt 只取前 72 字节。**设置密码**（API-005、API-009，及 G12 API-320）在「8–20 位且同时含字母和数字」之外再要求 UTF-8 编码 ≤ 72 字节，超出返回 40001 `PASSWORD_RULE`（文案不变）。**登录**（API-003、API-019、API-022）的长度上限不变，收到超过 72 字节的密码不调用 BCrypt，直接按「密码不匹配」处理（记 1 次失败，返回 10007 / 10009，第 5 次 10006）。

## 2. 本组错误码（10xxx）
| 错误码 | HTTP | 文案（统一文案，`{}` 为变量） | `data` 携带 | 使用接口 | 关联 |
|---|---|---|---|---|---|
| 10001 | 422 | 获取验证码太频繁，请 {retry_after_seconds} 秒后再试 | `{"retry_after_seconds": 42}` | API-001、API-018 | P-10 |
| 10002 | 422 | 今日获取次数已达上限 | — | API-001、API-018 | REQ-001-AC5 |
| 10003 | 422 | 验证码错误 | — | API-002、API-004、API-005、API-009、API-019 | REQ-001 异常 |
| 10004 | 422 | 验证码已过期，请重新获取 | — | 同上 | REQ-001-AC3 |
| 10005 | 422 | 请先阅读并同意用户协议和隐私政策 | — | API-002 | REQ-001 规则 5 |
| 10006 | 422 | 失败次数过多，请 {minutes} 分钟后再试 | `{"locked_until": "2026-11-21T14:50:12+08:00", "minutes": 15}` | API-002、API-003、API-004、API-005、API-019、API-022 | REQ-001-AC4 / AC8、P-11 |
| 10007 | 422 | 手机号或密码错误 | — | API-003 | REQ-001 |
| 10008 | 422 | 该账号未设置密码，请使用验证码登录 | — | API-003 | REQ-001 异常（S2） |
| 10009 | 422 | 账号或密码错误 | — | API-019、API-022 | REQ-002-AC2 |
| 10010 | 422 | 该手机号尚未开通商家账号 | — | API-019 | REQ-002 异常（S3 起前端附「申请入驻」） |
| 10011 | 422 | 当前环境不支持验证码登录 | — | API-018（用途 `MERCHANT_LOGIN`）、API-019（`login_method=SMS`） | REQ-002 规则 1、REQ-002-AC5 |
| 10012 | 422 | 该手机号尚未注册，请使用验证码登录 | — | API-001（`BUYER_PASSWORD` 未登录）、API-004、API-005（重置密码） | REQ-001 规则 3、TL-B18 |
| 10101 | 422 | 最多保存 20 个地址 | `{"max": 20}` | API-012 | REQ-003-AC2 |
| 10404 | 404 | 地址不存在 | — | API-011、API-013、API-014、API-015 | REQ-003 异常、NFR-007 |
| 10501 | 503 | 验证码发送失败，请稍后重试 | — | API-001、API-018 | REQ-001 异常、NFR-013 |

- 字段格式错误（手机号格式、昵称长度、密码规则、地区编码等）一律 40001 + `errors[]`，`code` 取值见各接口「校验规则」列（如 `PHONE_FORMAT`、`LENGTH`、`PASSWORD_RULE`、`INVALID_REGION`、`REQUIRED`、`INVALID_ENUM`）。
- 10013～10100、10102～10399、10405～10499、10502～10599 预留。

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 关联需求 | 页面 | 迭代 |
|---|---|---|---|---|---|---|---|
| API-001 | POST | `/api/v1/buyer/auth/sms-codes` | 买家获取短信验证码 | 游客可用 | REQ-001 | PG-050、PG-053 | 1A（`BUYER_PASSWORD` S2） |
| API-002 | POST | `/api/v1/buyer/auth/sms-login` | 买家验证码登录（未注册自动注册） | 游客可用 | REQ-001、REQ-044 | PG-050 | 1A（30 天 S4） |
| API-003 | POST | `/api/v1/buyer/auth/password-login` | 买家密码登录 | 游客可用 | REQ-001 | PG-050 | S2 |
| API-004 | POST | `/api/v1/buyer/auth/sms-codes/verify` | 校验验证码（设置 / 修改 / 重置密码第 1 步） | 游客可用 | REQ-001 规则 3 | PG-053 | S2 |
| API-005 | POST | `/api/v1/buyer/auth/password-reset` | 重置密码（忘记密码） | 游客可用 | REQ-001 规则 3 | PG-053 | S2 |
| API-006 | POST | `/api/v1/buyer/auth/logout` | 买家退出登录 | 游客可用 | REQ-001、REQ-016 规则 9、REQ-044 规则 4 | PG-051、PG-062 | 1A |
| API-007 | GET | `/api/v1/buyer/account/me` | 当前买家（含登录态） | 游客可用 | REQ-001、REQ-044 | 全部买家端页头、PG-051、PG-053、PG-062 | 1A |
| API-008 | PATCH | `/api/v1/buyer/account/profile` | 修改昵称 | 买家 | REQ-001 规则 6 | PG-051 | 1A |
| API-009 | PUT | `/api/v1/buyer/account/password` | 设置 / 修改密码 | 买家 | REQ-001 规则 3 | PG-053 | S2 |
| API-010 | GET | `/api/v1/buyer/addresses` | 收货地址列表 | 买家（本人） | REQ-003 | PG-052、PG-011-L1 | 1A |
| API-011 | GET | `/api/v1/buyer/addresses/{address_id}` | 收货地址详情 | 买家（本人） | REQ-003 | PG-052-L1 | 1A |
| API-012 | POST | `/api/v1/buyer/addresses` | 新增收货地址 | 买家 | REQ-003 规则 1、4 | PG-052-L1、PG-011-L2 | 1A |
| API-013 | PUT | `/api/v1/buyer/addresses/{address_id}` | 修改收货地址 | 买家（本人） | REQ-003 | PG-052-L1 | 1A |
| API-014 | DELETE | `/api/v1/buyer/addresses/{address_id}` | 删除收货地址 | 买家（本人） | REQ-003 规则 2、3 | PG-052 | 1A |
| API-015 | POST | `/api/v1/buyer/addresses/{address_id}/set-default` | 设为默认地址 | 买家（本人） | REQ-003 规则 1 | PG-052 | 1A |
| API-016 | GET | `/api/v1/common/regions` | 行政区划（按上级逐级加载） | 任意端，无需登录 | REQ-003、REQ-039、REQ-041 | PG-052-L1、PG-011-L2、PG-103、PG-150-L1 | 1A |
| API-017 | GET | `/api/v1/merchant/auth/login-options` | 商家后台可用登录方式 | 无需登录 | REQ-002 规则 1 | PG-101 | 1A |
| API-018 | POST | `/api/v1/merchant/auth/sms-codes` | 商家 / 申请人获取短信验证码 | 无需登录 | REQ-002、REQ-039 规则 2 | PG-101、PG-102 | 1A（注册用途 S3） |
| API-019 | POST | `/api/v1/merchant/auth/login` | 商家 / 申请人登录 | 无需登录 | REQ-002、REQ-039 规则 4 | PG-101 | 1A（申请人 S3） |
| API-020 | POST | `/api/v1/merchant/auth/logout` | 商家退出登录 | 商家 / 申请人 | REQ-002 | 商家后台顶栏、PG-103 | 1A |
| API-021 | GET | `/api/v1/merchant/auth/me` | 当前商家身份（含店铺与冻结状态） | 商家 / 申请人可用 | REQ-002 规则 3、4、REQ-039 规则 4、REQ-042 规则 2 | 商家后台外壳、PG-104、PG-103 | 1A |
| API-022 | POST | `/api/v1/ops/auth/login` | 运营登录 | 无需登录 | REQ-002 | PG-201 | 1A |
| API-023 | POST | `/api/v1/ops/auth/logout` | 运营退出登录 | 运营 | REQ-002 | 运营后台顶栏 | 1A |
| API-024 | GET | `/api/v1/ops/auth/me` | 当前运营身份 | 运营 | REQ-002 | 运营后台外壳、PG-202 | 1A |

API-025～API-039 预留。

## 4. 共享结构（供其他分组引用）

### 4.1 收货地址对象 `Address`
A2 的确认订单（PG-011 地址选择、订单地址快照）直接引用本结构；订单地址快照的字段名与本结构一致（去掉 `address_id`、`is_default`）。

| 字段 | 类型 | 说明 |
|---|---|---|
| `address_id` | integer | 地址 ID（`acc_address.id`） |
| `receiver_name` | string | 收货人，2–20 字 |
| `receiver_phone` | string | 收货人手机号，本人场景完整返回（11 位） |
| `province_code` / `province_name` | string | 省级编码与名称（`sys_region`） |
| `city_code` / `city_name` | string | 市级编码与名称 |
| `district_code` / `district_name` | string | 区县编码与名称 |
| `detail` | string | 详细地址，5–100 字 |
| `is_default` | boolean | 是否默认地址 |
| `updated_at` | string | 最后修改时刻 |

脱敏版本（商家非发货场景、运营端、导购回答）由引用方返回 `receiver_phone_masked` 与「省 市 区县」三段名称，不返回 `detail`（api.md 1.13）。

### 4.2 行政区划节点 `Region`
| 字段 | 类型 | 说明 |
|---|---|---|
| `code` | string | 行政区划编码（6 位） |
| `name` | string | 名称 |
| `region_level` | integer | 级别：1 省级、2 地级、3 县级（`sys_region.region_level`） |
| `has_children` | boolean | 是否还有下级（区县为 `false`） |

服务端校验地区三段编码时：`province_code` 必须是省级、`city_code` 的上级必须是该省、`district_code` 的上级必须是该市；不满足返回 40001（`field=district_code`，`code=INVALID_REGION`，「请选择所在地区」）。名称以 `sys_region` 为准，请求中不传名称。G12 的入驻退货地址、店铺退货地址同样按本规则校验。

---

## 5. 接口详情

### API-001 买家获取短信验证码
- **方法与路径**：`POST /api/v1/buyer/auth/sms-codes`
- **说明**：向手机号发送 6 位验证码；演示环境在响应中返回演示验证码。
- **关联需求**：REQ-001（规则 1、2、3；AC2、AC5）；P-10
- **关联页面**：PG-050、PG-053
- **权限**：游客可用（已登录买家也可调用）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `phone` | body | string | 条件必填 | `^1\d{10}$`（`PHONE_FORMAT`） | `purpose=BUYER_LOGIN` 时必填；`purpose=BUYER_PASSWORD` 且已登录时**忽略该参数**，取当前买家的登录手机号；`BUYER_PASSWORD` 且未登录（忘记密码）时必填；该手机号未注册买家账号时直接返回 10012，**不发送短信、不计次数**（TL-B18） |
  | `purpose` | body | string | 是 | 白名单 `BUYER_LOGIN`、`BUYER_PASSWORD`（database.md 5.1） | 用途。`BUYER_PASSWORD` 随 T-061（S2）加入白名单，此前传入返回 40001（`INVALID_ENUM`） |

- **请求示例**：`{"phone": "13800000001", "purpose": "BUYER_LOGIN"}`
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `resend_after_seconds` | integer | 距可再次获取的秒数，固定 60（前端倒计时） |
  | `expires_at` | string | 本验证码过期时刻（发送时刻 + 5 分钟） |
  | `demo_code` | string \| null | 演示验证码；仅 `inkstone.sms.provider=mock` 时返回 6 位数字，否则 `null` |
  | `phone_masked` | string | 实际发送到的手机号（脱敏），供已登录买家的设置 / 修改密码页面显示 |

- **响应示例**：
  ```json
  {"code": 0, "message": "ok", "data": {"resend_after_seconds": 60, "expires_at": "2026-11-21T14:39:12+08:00", "demo_code": "482913", "phone_masked": "138****0001"}, "request_id": "…", "server_time": "2026-11-21T14:34:12+08:00"}
  ```
- **校验顺序**：参数与用途白名单 → `purpose=BUYER_PASSWORD` 且未登录时手机号必须已注册（否则 10012，不发送、不写记录）→ 60 秒间隔（同手机号任意用途最近一次发送时刻，10001）→ 当日次数（同手机号当日已成功发送条数 ≥ 10，10002）→ 调用 `SmsPort.sendVerifyCode`（事务外）→ 写入 `acc_sms_code`（验证码只存哈希）。发送失败返回 10501，**不写记录、不计次数**。
- **幂等**：不做幂等键；60 秒间隔即防重。
- **副作用**：插入 `acc_sms_code` 一行；无事件、无操作日志。
- **错误码**：40001、10001、10002、10012、10501、42901

### API-002 买家验证码登录（未注册自动注册）
- **方法与路径**：`POST /api/v1/buyer/auth/sms-login`
- **说明**：手机号 + 验证码登录；手机号未注册时验证通过后自动注册（默认昵称「砚友」+ 手机号后 4 位）并登录。
- **关联需求**：REQ-001（规则 1a、4、5、6、7、9；AC1、AC3、AC6、AC8）；REQ-044 规则 4
- **关联页面**：PG-050
- **权限**：游客可用
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `phone` | body | string | 是 | `^1\d{10}$` | 手机号 |
  | `code` | body | string | 是 | `^\d{6}$` | 验证码 |
  | `agree_terms` | body | boolean | 是 | — | 是否勾选《用户协议》《隐私政策》；**仅手机号未注册时要求为 `true`** |
  | `is_remember` | body | boolean | 否 | 默认 `false` | 网页「7 天内免登录」/ 客户端「保持登录」（与 `acc_session.is_remember` 同名；带客户端标识头时落库为 `is_desktop=1`、`is_remember=0`，T-119 起） |
  | `X-Inkstone-Client` | header | string | 否 | `desktop/<版本>` | 带此头且 `is_remember=true` 时有效期 30 天。**T-119（S4）上线前忽略此头**：一律按网页 7 天处理，`is_remember=1`、`is_desktop=0`；上线后已有会话不升级 |

- **请求示例**：`{"phone": "13800000001", "code": "482913", "agree_terms": true, "is_remember": false}`
- **响应字段**：同 API-007 的 `buyer` 对象，另加：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `is_new_buyer` | boolean | 本次是否自动注册 |
  | `session_expires_at` | string | 会话绝对过期时刻 |

- **响应示例**：
  ```json
  {"code": 0, "message": "ok", "data": {"buyer": {"buyer_id": 1, "nickname": "砚友0001", "phone_masked": "138****0001", "has_password": false}, "is_new_buyer": true, "session_expires_at": "2026-11-22T14:35:00+08:00"}, "request_id": "…", "server_time": "2026-11-21T14:35:00+08:00"}
  ```
  响应头：`Set-Cookie: INK_B_SID=…; Secure; HttpOnly; SameSite=Lax; Path=/api/v1/buyer`（`is_remember=true` 时带 `Max-Age`）
- **校验顺序**：参数格式 → 锁定检查（`BUYER` + 手机号处于锁定 → 10006）→ 取该手机号最近一次发送的 `BUYER_LOGIN` 验证码（第 1 节）：不存在、已使用或不匹配 → 记 1 次失败，返回 10003（本次为第 5 次失败时改为 10006）；匹配但已过期 → 记 1 次失败，返回 10004（第 5 次时 10006）→ 手机号未注册且 `agree_terms≠true` → 10005（不记失败、不消费验证码）→ 写入。任何一步失败都不创建账号、不建会话。
- **幂等**：验证码一次性使用；重复点击的第二个请求因验证码已使用返回 10003，前端以按钮防重复为主（ux-spec 6.6）。
- **副作用**：验证码标记已使用；未注册时插入 `acc_buyer`（昵称「砚友{后 4 位}」、协议同意时刻）；清零 `acc_login_guard`；插入 `acc_session`（`account_type=BUYER`、`login_method=SMS`、是否客户端保持登录）并下发 Cookie。游客导购会话归入账号（REQ-001 规则 9、REQ-016 规则 8）**不在本接口内完成**：前端在登录成功的统一回调中调用 G05 API-144（`POST /api/v1/buyer/guide/sessions/claim`），由其把 `INK_GUEST` 下的会话改为该买家所有并删除 `INK_GUEST`（guide.md API-144）；本接口不读写导购数据，保持 account 不依赖上层模块。无事件、无操作日志。
- **错误码**：40001、10003、10004、10005、10006、42901

### API-003 买家密码登录（S2）
- **方法与路径**：`POST /api/v1/buyer/auth/password-login`
- **关联需求**：REQ-001（规则 1b、4、7；AC4、AC7）
- **关联页面**：PG-050（密码页签）
- **权限**：游客可用
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `phone` | body | string | 是 | `^1\d{10}$` | 手机号 |
  | `password` | body | string | 是 | 1–64 个字符（只做非空与上限，不按密码规则拦截） | 密码 |
  | `is_remember` | body | boolean | 否 | 默认 `false` | 同 API-002 |
  | `X-Inkstone-Client` | header | string | 否 | — | 同 API-002 |

- **响应字段**：同 API-002（`is_new_buyer` 恒为 `false`）。
- **校验顺序**：参数格式 → 锁定检查（10006）→ 手机号未注册 → 记 1 次失败，10007 → 已注册但未设置密码 → 10008（不记失败）→ BCrypt 比对失败 → 记 1 次失败，10007（第 5 次 10006）→ 建会话。
- **幂等**：无副作用重复（每次成功各建一个会话，旧会话照常有效直到过期）。
- **副作用**：清零失败计数；插入 `acc_session`（`login_method=PASSWORD`）；下发 Cookie。登录成功后前端同样调用 G05 API-144 归入游客导购会话（同 API-002）。
- **错误码**：40001、10006、10007、10008、42901

### API-004 校验验证码（设置 / 修改 / 重置密码第 1 步，S2）
- **方法与路径**：`POST /api/v1/buyer/auth/sms-codes/verify`
- **说明**：PG-053 第 1 步「下一步」只校验验证码是否正确且未过期，**不消费验证码**；第 2 步（API-005 / API-009）提交时再次校验并消费。
- **关联需求**：REQ-001 规则 3、AC7
- **关联页面**：PG-053
- **权限**：游客可用
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `phone` | body | string | 条件必填 | `^1\d{10}$` | 未登录（重置）时必填；已登录时忽略，取本人手机号 |
  | `code` | body | string | 是 | `^\d{6}$` | 用途固定为 `BUYER_PASSWORD` |

- **响应字段**：`{ "valid": true, "expires_at": "…" }`（`expires_at` 为该验证码的过期时刻，前端据此提醒在过期前完成第 2 步）
- **校验顺序**：参数 → 锁定检查（10006）→ 未登录且手机号未注册 → 10012 → 验证码不匹配 / 已过期 → 记 1 次失败（同登录失败计数，防止经重置流程暴力猜码），10003 / 10004（第 5 次 10006）。
- **幂等**：只读校验，可重复调用。
- **副作用**：仅失败计数。
- **错误码**：40001、10003、10004、10006、10012

### API-005 重置密码（忘记密码，S2）
- **方法与路径**：`POST /api/v1/buyer/auth/password-reset`
- **关联需求**：REQ-001 规则 3
- **关联页面**：PG-053（`#view=reset`）
- **权限**：游客可用
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `phone` | body | string | 是 | `^1\d{10}$` | 手机号 |
  | `code` | body | string | 是 | `^\d{6}$` | `BUYER_PASSWORD` 验证码 |
  | `new_password` | body | string | 是 | 8–20 位，同时含字母和数字，且 UTF-8 ≤ 72 字节（`PASSWORD_RULE`，「密码需 8–20 位，且同时包含字母和数字」；字节上限见第 1 节） | 新密码；「确认新密码」只在前端比对 |

- **响应字段**：`{ "reset": true }`；**不自动登录**（页面引导「去登录」）。
- **校验顺序**：参数（含密码规则）→ 锁定检查 → 手机号未注册（10012）→ 验证码（10003 / 10004，记失败）→ 写入。
- **幂等**：验证码一次性；重复提交第二次返回 10003。
- **副作用**：验证码标记已使用；更新 `acc_buyer` 密码哈希（BCrypt cost 12）；**使该买家的其他会话全部失效**（删除 `acc_session` 与缓存）；清零失败计数。
- **错误码**：40001、10003、10004、10006、10012

### API-006 买家退出登录
- **方法与路径**：`POST /api/v1/buyer/auth/logout`
- **关联需求**：REQ-001；REQ-016 规则 9；REQ-044 规则 4
- **关联页面**：PG-051、PG-062
- **权限**：游客可用（未登录调用也返回成功）
- **请求参数**：无
- **响应字段**：`{ "logged_out": true }`；响应头同时清除 `INK_B_SID` 与游客导购标识 `INK_GUEST`（均 `Path=/api/v1/buyer; Max-Age=0`）。
- **幂等**：天然幂等。
- **副作用**：删除当前 `acc_session` 行与 Redis 缓存；清除 `INK_GUEST`，退出后的下一次买家端请求由 common 拦截器下发新的游客键，导购回到游客状态的新会话，退出前的对话仍保留在账号下（REQ-016 规则 9、guide.md 1 节）。导购面板清空由前端完成；客户端本地保持登录态随 Cookie 清除。
- **错误码**：无业务错误码

### API-007 当前买家（含登录态）
- **方法与路径**：`GET /api/v1/buyer/account/me`
- **说明**：页面加载时获取登录态；未登录不报错，返回 `is_logged_in=false`。
- **关联需求**：REQ-001（规则 6、8）；REQ-044 规则 4
- **关联页面**：全部买家端页头、PG-051、PG-053、PG-062
- **权限**：游客可用
- **请求参数**：无（建议带 `X-Background-Request: 1` 以外的普通请求；买家端无空闲超时）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `is_logged_in` | boolean | 是否已登录 |
  | `buyer` | object \| null | 未登录为 `null` |
  | `buyer.buyer_id` | integer | 买家 ID |
  | `buyer.nickname` | string | 昵称 |
  | `buyer.phone_masked` | string | 登录手机号（脱敏） |
  | `buyer.has_password` | boolean | 是否已设置密码（PG-051「登录密码：未设置 / 已设置」） |
  | `session` | object \| null | 未登录为 `null` |
  | `session.expires_at` | string | 会话绝对过期时刻（PG-062「{日期} 前免登录」） |
  | `session.is_remember` | boolean | 是否勾选了网页 7 天免登录（`acc_session.is_remember`） |
  | `session.is_desktop` | boolean | 是否为客户端保持登录会话 |

- **响应示例**：
  ```json
  {"code": 0, "message": "ok", "data": {"is_logged_in": true, "buyer": {"buyer_id": 1, "nickname": "砚友0001", "phone_masked": "138****0001", "has_password": false}, "session": {"expires_at": "2026-12-21T14:35:00+08:00", "is_remember": false, "is_desktop": true}}, "request_id": "…", "server_time": "2026-11-21T14:40:00+08:00"}
  ```
- **副作用**：无。
- **错误码**：无（会话过期按未登录返回）

> PG-051「我的订单」各状态计数由 G07（A2）提供，「消息中心」未读数由 G14（A3）提供，地址数由 API-010 的 `total` 提供，本接口不聚合。

### API-008 修改昵称
- **方法与路径**：`PATCH /api/v1/buyer/account/profile`
- **关联需求**：REQ-001 规则 6
- **关联页面**：PG-051
- **权限**：买家
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `nickname` | body | string | 是 | 去首尾空白后 2–16 字（码点，`LENGTH`，「昵称需 2–16 个字」）；去首尾空白后仍含换行或控制字符（Unicode 类别 Cc、Zl、Zp）时 `INVALID`，「昵称不能包含换行或控制字符」 | 新昵称；不要求唯一 |

- **响应字段**：同 API-007 的 `buyer` 对象。
- **副作用**：更新 `acc_buyer.nickname`。之后的操作记录写法「买家（{新昵称}）」；已写入的操作日志保留当时的名称快照（database.md 表 48）。
- **错误码**：40001、40101

### API-009 设置 / 修改密码（S2）
- **方法与路径**：`PUT /api/v1/buyer/account/password`
- **说明**：设置与修改都必须先通过验证码校验（REQ-001 规则 3）；验证码发到本人登录手机号（API-001，`purpose=BUYER_PASSWORD`）。
- **关联需求**：REQ-001 规则 3、AC7
- **关联页面**：PG-053
- **权限**：买家
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `code` | body | string | 是 | `^\d{6}$` | 验证码 |
  | `new_password` | body | string | 是 | 8–20 位，同时含字母和数字，且 UTF-8 ≤ 72 字节（`PASSWORD_RULE`；字节上限见第 1 节） | 例：`abc123` 返回 40001；`inkstone2026` 通过（AC7） |

- **响应字段**：`{ "has_password": true, "action": "SET" }`（`SET` 首次设置 / `CHANGE` 修改，供完成卡片显示「密码设置成功 / 密码已修改」）
- **校验顺序**：参数（含密码规则）→ 锁定检查 → 验证码（10003 / 10004，记失败）→ 写入。
- **副作用**：验证码标记已使用；更新密码哈希；**使本人其他会话失效，保留当前会话**。
- **错误码**：40001、40101、10003、10004、10006

### API-010 收货地址列表
- **方法与路径**：`GET /api/v1/buyer/addresses`
- **关联需求**：REQ-003（规则 1、2）
- **关联页面**：PG-052、PG-011-L1
- **权限**：买家（只返回本人未删除的地址）
- **请求参数**：无（最多 20 条，不分页）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `items` | array（Address） | 4.1 结构；默认地址在前，其余按创建时间倒序 |
  | `total` | integer | 地址数（PG-052「已保存 n / 20 个」） |
  | `max` | integer | 固定 20 |
  | `has_default` | boolean | 是否有默认地址（`false` 时 PG-052 显示「当前没有默认地址…」警示条，REQ-003 规则 2） |

- **响应示例**：
  ```json
  {"code": 0, "message": "ok", "data": {"items": [{"address_id": 11, "receiver_name": "林小砚", "receiver_phone": "13800000001", "province_code": "440000", "province_name": "广东省", "city_code": "441200", "city_name": "肇庆市", "district_code": "441202", "district_name": "端州区", "detail": "端州三路 88 号 2 栋 301", "is_default": true, "updated_at": "2026-11-18T10:00:00+08:00"}, {"address_id": 12, "receiver_name": "林小砚", "receiver_phone": "13800000001", "province_code": "360000", "province_name": "江西省", "city_code": "361100", "city_name": "上饶市", "district_code": "361130", "district_name": "婺源县", "detail": "紫阳镇文公北路 16 号", "is_default": false, "updated_at": "2026-11-18T10:05:00+08:00"}], "total": 2, "max": 20, "has_default": true}, "request_id": "…", "server_time": "…"}
  ```
- **副作用**：无。
- **错误码**：40101

### API-011 收货地址详情
- **方法与路径**：`GET /api/v1/buyer/addresses/{address_id}`
- **关联需求**：REQ-003
- **关联页面**：PG-052-L1（编辑回填）
- **权限**：买家（本人）；他人地址或已删除地址返回 10404，不含任何数据（REQ-003 异常、NFR-007）
- **请求参数**：`address_id`（path，integer，必填）
- **响应字段**：Address（4.1）
- **错误码**：40101、10404

### API-012 新增收货地址
- **方法与路径**：`POST /api/v1/buyer/addresses`
- **关联需求**：REQ-003（规则 1、4；AC1、AC2、AC4）
- **关联页面**：PG-052-L1、PG-011-L2（保存后由前端自动选中返回的地址，REQ-003 规则 4）
- **权限**：买家
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `receiver_name` | body | string | 是 | 2–20 字（「收货人需 2–20 字」） | 收货人 |
  | `receiver_phone` | body | string | 是 | `^1\d{10}$`（「请输入正确的手机号」） | 手机号 |
  | `province_code` | body | string | 是 | 4.2 三级联动校验 | 省 |
  | `city_code` | body | string | 是 | 同上 | 市 |
  | `district_code` | body | string | 是 | 同上（`INVALID_REGION`，「请选择所在地区」） | 区县 |
  | `detail` | body | string | 是 | 5–100 字（「详细地址需 5–100 字」，AC4） | 详细地址 |
  | `is_default` | body | boolean | 否 | 默认 `false` | 设为默认；**买家当前没有任何地址时强制为默认** |

- **请求示例**：`{"receiver_name": "林小砚", "receiver_phone": "13800000001", "province_code": "440000", "city_code": "441200", "district_code": "441202", "detail": "端州三路 88 号 2 栋 301", "is_default": false}`
- **响应字段**：新建的 Address（4.1）
- **校验顺序**：字段格式 → 地区编码校验 → 事务内锁买家行（`SELECT … FOR UPDATE`）后统计未删除地址数，≥ 20 → 10101（并发新增同样不超过 20）→ 写入。
- **幂等**：不做幂等键；前端按钮防重复。
- **副作用**：插入 `acc_address`；第一条或 `is_default=true` 时，同一事务内取消其他地址的默认标记（同一时刻最多 1 条默认）。
- **错误码**：40001、40101、10101

### API-013 修改收货地址
- **方法与路径**：`PUT /api/v1/buyer/addresses/{address_id}`
- **关联需求**：REQ-003（规则 3；AC3）
- **关联页面**：PG-052-L1
- **权限**：买家（本人）
- **请求参数**：`address_id`（path）+ 与 API-012 相同的 body 字段（整体更新）。`is_default=false` 用于把默认地址改为非默认时允许（之后没有默认地址，REQ-003 规则 2）。
- **响应字段**：修改后的 Address
- **校验顺序**：字段格式 → 归属（10404）→ 写入。
- **副作用**：更新 `acc_address`；已提交订单的地址快照不受影响（REQ-003-AC3，订单保存快照）。
- **错误码**：40001、40101、10404

### API-014 删除收货地址
- **方法与路径**：`DELETE /api/v1/buyer/addresses/{address_id}`
- **关联需求**：REQ-003（规则 2、3）
- **关联页面**：PG-052（二次确认后调用）
- **权限**：买家（本人）
- **请求参数**：`address_id`（path）
- **响应字段**：`{ "deleted": true, "has_default": false }`（`has_default` 为删除后是否仍有默认地址）
- **幂等**：已删除的地址再次删除返回 10404。
- **副作用**：软删除（写 `deleted_at`）；删除默认地址后**不自动指定新的默认地址**（REQ-003 规则 2）；订单快照不受影响。
- **错误码**：40101、10404

### API-015 设为默认地址
- **方法与路径**：`POST /api/v1/buyer/addresses/{address_id}/set-default`
- **关联需求**：REQ-003 规则 1
- **关联页面**：PG-052
- **权限**：买家（本人）
- **请求参数**：`address_id`（path）；无 body
- **响应字段**：设为默认后的 Address
- **幂等**：已是默认时直接返回成功。
- **副作用**：同一事务内取消本人其他地址的默认标记、设置本地址为默认。
- **错误码**：40101、10404

### API-016 行政区划（按上级逐级加载）
- **方法与路径**：`GET /api/v1/common/regions`
- **关联需求**：REQ-003（所在地区）、REQ-039（退货地址）、REQ-041（退货地址）
- **关联页面**：PG-052-L1、PG-011-L2、PG-103、PG-150-L1
- **权限**：任意端，无需登录
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `parent_code` | query | string | 否 | 6 位数字；不存在返回空列表 | 不传返回全部省级；传省返回其市；传市返回其区县 |

- **响应字段**：`{ "items": Region[] }`（4.2），按编码升序。
- **响应示例**：`{"code": 0, "message": "ok", "data": {"items": [{"code": "441202", "name": "端州区", "region_level": 3, "has_children": false}, {"code": "441203", "name": "鼎湖区", "region_level": 3, "has_children": false}]}, …}`
- **缓存**：服务端进程内缓存（静态字典，architecture.md 6.2）；响应带 `Cache-Control: public, max-age=86400`。
- **错误码**：无业务错误码

### API-017 商家后台可用登录方式
- **方法与路径**：`GET /api/v1/merchant/auth/login-options`
- **说明**：演示环境（`inkstone.sms.provider=mock`）只允许手机号 + 密码，页面据此隐藏验证码页签（REQ-002 规则 1、AC5）。
- **关联需求**：REQ-002 规则 1
- **关联页面**：PG-101
- **权限**：无需登录
- **响应字段**：`{ "methods": ["PASSWORD"], "is_sms_login_enabled": false }`（真实短信环境为 `["PASSWORD", "SMS"]`、`true`）
- **错误码**：无

### API-018 商家 / 申请人获取短信验证码
- **方法与路径**：`POST /api/v1/merchant/auth/sms-codes`
- **关联需求**：REQ-002 规则 1；REQ-039 规则 2（申请账号注册）
- **关联页面**：PG-101（仅真实短信环境）、PG-102
- **权限**：无需登录
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `phone` | body | string | 是 | `^1\d{10}$` | 手机号 |
  | `purpose` | body | string | 是 | 白名单 `MERCHANT_LOGIN`、`MERCHANT_REGISTER`（`MERCHANT_PASSWORD` 首期无入口，不在白名单） | 用途 |

- **响应字段**：同 API-001（`phone_masked` 为传入手机号脱敏）。
- **校验顺序**：参数 → `purpose=MERCHANT_LOGIN` 且短信为模拟实现 → 10011（不发送、不计次数；`MERCHANT_REGISTER` 不受此限，REQ-002 规则 1 末句）→ 60 秒间隔（10001）→ 当日次数（10002）→ 发送（10501）→ 写记录。
- **副作用**：插入 `acc_sms_code`。
- **错误码**：40001、10001、10002、10011、10501、42901

### API-019 商家 / 申请人登录
- **方法与路径**：`POST /api/v1/merchant/auth/login`
- **说明**：入驻审核通过的商家与尚未通过的申请人共用（同一张 `acc_merchant`）；登录后身份由 API-021 的 `role` 区分。
- **关联需求**：REQ-002（规则 1、2、3、4、5；AC1、AC2、AC5）；REQ-039 规则 4
- **关联页面**：PG-101
- **权限**：无需登录
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `login_method` | body | string | 是 | 白名单 `PASSWORD`、`SMS` | 登录方式 |
  | `phone` | body | string | 是 | 1–32 个字符；**不按手机号格式拦截**（运营账号名也要统一返回 10009，PG-101 表单校验） | 手机号 |
  | `password` | body | string | `PASSWORD` 时必填 | 1–64 个字符（超过 72 字节按不匹配，见第 1 节） | 密码 |
  | `code` | body | string | `SMS` 时必填 | `^\d{6}$` | 验证码（`MERCHANT_LOGIN`） |

- **响应字段**：同 API-021。响应头 `Set-Cookie: INK_M_SID=…; Secure; HttpOnly; SameSite=Lax; Path=/api/v1/merchant`。
- **响应示例**：
  ```json
  {"code": 0, "message": "ok", "data": {"role": "MERCHANT", "merchant_id": 101, "phone_masked": "138****0101", "shop": {"shop_id": 1, "shop_name": "墨石斋", "status": "OPEN", "logo_url": "/files/pub/2026/11/a1b2.png", "cs_hours": "每日 9:00–21:00", "frozen_reason": null, "frozen_at": null}, "application": null}, "request_id": "…", "server_time": "…"}
  ```
- **校验顺序**：参数 → `login_method=SMS` 且短信为模拟实现 → 10011（REQ-002-AC5，不计失败）→ 锁定检查（`MERCHANT` + 登录标识，10006）→ 标识不是 11 位手机号格式 → 记失败，10009 → 手机号不在 `acc_merchant` → 记失败，10010（REQ-002 异常「用买家账号登录商家后台」）→ 密码 / 验证码不匹配 → 记失败，10009（密码）/ 10003、10004（验证码）；第 5 次失败一律返回 10006 → 建会话。
- **幂等**：无。
- **副作用**：清零失败计数；插入 `acc_session`（`account_type=MERCHANT`）；下发 `INK_M_SID`。**店铺已冻结照常登录**（REQ-002 规则 4）。
- **错误码**：40001、10003、10004、10006、10009、10010、10011、42901

### API-020 商家退出登录
- **方法与路径**：`POST /api/v1/merchant/auth/logout`
- **关联需求**：REQ-002
- **关联页面**：商家后台顶栏「退出」、PG-103「重新登录」
- **权限**：商家 / 申请人（未登录调用也返回成功）
- **响应字段**：`{ "logged_out": true }`；以 `Path=/api/v1/merchant; Max-Age=0` 清除 `INK_M_SID`。
- **副作用**：删除会话与缓存。
- **错误码**：无

### API-021 当前商家身份（含店铺与冻结状态）
- **方法与路径**：`GET /api/v1/merchant/auth/me`
- **说明**：商家后台外壳加载时调用，决定菜单形态（商家 / 申请人）、顶栏店铺名与状态、冻结提示条（ux-spec 6.10、merchant.md 0.2）。
- **关联需求**：REQ-002（规则 3、4；AC1）；REQ-039 规则 4；REQ-040-AC1；REQ-042 规则 2
- **关联页面**：商家后台外壳（全部页面）、PG-104、PG-103
- **权限**：商家 / 申请人可用（标注「申请人可用」）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `role` | string | `MERCHANT`（已开通店铺）/ `APPLICANT`（入驻申请尚未通过） |
  | `merchant_id` | integer | 账号 ID |
  | `phone_masked` | string | 登录手机号（脱敏，顶栏） |
  | `shop` | object \| null | ShopBrief 扩展（含状态、客服时间、冻结信息）；申请人为 `null` |
  | `shop.shop_id` / `shop.shop_name` / `shop.logo_url` | integer / string / string | ShopBrief 三个字段（api.md 1.4）；店铺名称 REQ-002-AC1「墨石斋」 |
  | `shop.status` | string | `OPEN` / `FROZEN`（database.md 5.2） |
    | `shop.cs_hours` | string \| null | 客服时间说明（`shop.cs_hours`） |
  | `shop.frozen_reason` / `shop.frozen_at` | string \| null | 冻结原因与冻结时刻（只在 `FROZEN` 时有值；冻结提示条「店铺已冻结（原因：…）」） |
  | `application` | object \| null | 申请人且已有申请记录时返回：`{ "application_id", "status", "shop_name" }`（状态见 database.md 5.2；详情走 G12）。`MERCHANT` 恒为 `null`；`APPLICANT` 注册后尚未首次保存申请（API-322 才创建记录）时也为 `null`，前端按「尚未填写申请」处理。**分期**：T-012（1A）恒为 `null`，由 T-095（S3）经 `MerchantShopReader` 扩展接入（architecture.md 13.26） |

- **错误码**：40101、40102

### API-022 运营登录
- **方法与路径**：`POST /api/v1/ops/auth/login`
- **关联需求**：REQ-002（规则 1、2、5；AC2、AC4）
- **关联页面**：PG-201
- **权限**：无需登录
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `username` | body | string | 是 | 1–32 个字符 | 运营账号名（如 `admin`，`acc_ops.username`）；去首尾空白后**区分大小写**精确比对 |
  | `password` | body | string | 是 | 1–32 个字符（超过 72 字节按不匹配，见第 1 节） | 密码 |

- **响应字段**：同 API-024。响应头 `Set-Cookie: INK_O_SID=…; Secure; HttpOnly; SameSite=Lax; Path=/api/v1/ops`。
- **校验顺序**：参数 → 锁定检查（`OPS` + `username`，10006）→ 账号不存在或密码不匹配（含用商家手机号登录）→ 记失败，10009（第 5 次 10006）→ 建会话。
- **账号名比对与失败计数**（V1.3 设计澄清 T-012）：`username` 去首尾空白后与 `acc_ops.username` **逐字符精确比对**（区分大小写与重音）；库表排序规则 `utf8mb4_0900_ai_ci` 下 SQL 会把 `ADMIN`、`ádmin` 查成 `admin`，应用层比对不一致按「账号不存在」记失败、返回 10009。失败计数的登录标识同样受该排序规则影响，`ADMIN` 与 `admin` **共用一行计数与锁定**——这是期望行为（不能靠变换大小写绕过锁定），输错大小写也计入该账号的失败次数（database.md 4.6）。
- **副作用**：清零失败计数；插入 `acc_session`（`account_type=OPS`）。运营后台不提供注册、找回、验证码登录（REQ-002 规则 1）；运营初始密码由部署环境变量写入（database.md 第 8 节）。
- **错误码**：40001、10006、10009、42901

### API-023 运营退出登录
- **方法与路径**：`POST /api/v1/ops/auth/logout`
- **关联需求**：REQ-002
- **关联页面**：运营后台顶栏「退出」
- **权限**：运营（未登录调用也返回成功）
- **响应字段**：`{ "logged_out": true }`；以 `Path=/api/v1/ops; Max-Age=0` 清除 `INK_O_SID`。
- **错误码**：无

### API-024 当前运营身份
- **方法与路径**：`GET /api/v1/ops/auth/me`
- **关联需求**：REQ-002
- **关联页面**：运营后台外壳、PG-202
- **权限**：运营
- **响应字段**：`{ "ops_id": 1, "username": "admin", "display_name": "运营管理员（admin）" }`（`display_name` 即操作记录写法，ux-spec 6.17）
- **错误码**：40101、40102

---

## 6. 覆盖检查
| 需求 / 验收标准 | 承载接口 |
|---|---|
| REQ-001-AC1（注册登录、昵称「砚友0001」） | API-001、API-002、API-007 |
| REQ-001-AC2 / AC5（演示验证码、60 秒、每日 10 次） | API-001（`demo_code`、10001、10002） |
| REQ-001-AC3（验证码过期） | API-002（10004） |
| REQ-001-AC4 / AC8（连续 5 次失败锁定 15 分钟） | API-002、API-003（10006） |
| REQ-001-AC6（登录后继续原操作） | API-002 + 前端回调（ux-spec 6.9） |
| REQ-001-AC7（密码规则） | API-004、API-009（40001 `PASSWORD_RULE`） |
| REQ-002-AC1～AC5 | API-017、API-019、API-021、API-022；AC3 过期见 api.md 1.3（40102） |
| REQ-003-AC1～AC4 | API-010～API-015、API-016 |
| REQ-039 规则 2 / 4（申请账号验证码、申请人身份） | API-018（`MERCHANT_REGISTER`）、API-019、API-021（`role=APPLICANT`）；注册本身见 G12 |
| REQ-044 规则 4（保持登录 30 天、退出清除） | API-002 / API-003（`is_remember` + 客户端头）、API-006、API-007 |
| PG-054 协议与政策文本 | 演示期为前端静态占位文本（随前端发布），不经接口 |
