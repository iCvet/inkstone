# 接口分册 G12 · 入驻与店铺（shop）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.1 |
| 状态 | 已评审 |
| 负责角色 | 架构师（接口包 A1） |
| 依据 | api.md V0.4（通用约定、G12 编号段 API-320～349、11xxx 段）、architecture.md V0.4（3.2 依赖方向、3.3 shop 模块、3.7 商家在线）、database.md V0.4（4.8～4.10 shop_application、shop、shop_return_address、5.2 枚举、5.15 文件用途、5.19 `application.reviewed`）、PRD V1.2（REQ-039、REQ-040、REQ-041、REQ-002 规则 3 / 4、REQ-042 规则 2、4.2.5、4.2.6）、交互说明 V1.1（merchant.md PG-102、PG-103、PG-150 / PG-150-L1、ops.md PG-220、PG-221 / PG-221-L1、ux-spec 5.7.8「退货地址」、6.7、6.17）、A3 交接（cs.md「请 A1 配合」：`cs_online_pref` 读写与客服时间说明） |
| 更新日期 | 2026-12-18 |

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿：本组错误码（11xxx）；16 个接口（申请账号注册；入驻申请查看 / 保存 / 提交 / 撤回；入驻审核列表 / 详情 / 通过 / 驳回；店铺信息查看与修改；退货地址列表 / 新增 / 修改 / 删除 / 设默认）；共享结构「入驻申请内容」「退货地址」；商家在线判定的 shop 侧服务 | 架构师 | — |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：操作记录字段统一为 `operation_records`（`OperationRecord`，system.md 4.3）；`SHOP_PROFILE_UPDATE`、`RETURN_ADDRESS_*` 动作编码已补入 database.md 5.17；Q-A1-2（入驻介绍写入店铺故事）用户已确认 | 架构师 | — |
| V0.3 | 2026-11-28 | 处理技术评审 design-review-v0.4：TL-B04（字段与列名同名：申请 `qualification_file_ids`（营业执照与身份证明合并为同名 JSON 列，结构见 4.1，待数据库确认）、`return_receiver_name` 等 9 个 `return_*`、`payee_name` / `payee_bank` / `payee_account`、`agreement_accepted_at`、`reject_reason` / `reviewed_at`；店铺 `story`、`cs_hours`）；TL-B15（主键 `application_id`、`return_address_id`，店铺对象用 ShopBrief，类型只用 JSON 类型名）；TL-B13（申请、退货地址按 ID 找不到继续用 40401，与总纲新口径核对）；TL-B19 核对（11409 / 11410 为 409，无改号）；API-332 补 11002（审核通过插入店铺时名称唯一兜底，database.md 4.8）；TL-B20（依据版本） | 架构师 | design-review-v0.4 |
| V0.4 | 2026-11-28 | 框架定稿后的跟进（design-review-v0.4）：类型写法按 api.md V0.4 1.4 统一为 `object（结构名）` / `array（元素类型）`（TL-B15 跟进） | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-12-18 | 设计澄清（T-012 开发）（**接口、字段、错误码不变**）：API-320 `password` 校验规则补「UTF-8 ≤ 72 字节」（超出 40001 `PASSWORD_RULE`，文案不变；architecture.md V1.22 13.26，由 T-095 实现） | 架构师 | 设计澄清（T-012 开发） |

---

## 1. 本组约定
- **身份**：入驻申请类接口（API-320～API-324）标注「申请人可用」；店铺信息与退货地址接口只对已开通店铺的商家开放，申请人调用返回 40302。一个商家账号（`acc_merchant`）最多一份入驻申请（REQ-039 规则 5），因此申请接口不带 ID，按当前登录账号定位。
- **状态**（4.2.5）：`DRAFT` → `PENDING_REVIEW`（提交）→ `APPROVED` / `REJECTED`（审核）；`PENDING_REVIEW` → `DRAFT`（撤回）；`REJECTED` 修改后重新提交回到 `PENDING_REVIEW`；`APPROVED` 为终态。所有状态变更用条件更新（`WHERE status = 原状态`），两名运营同时审核先提交者生效（REQ-040 规则 5）。
- **店铺名称唯一**（REQ-039 字段、AC2）：提交时检查——已存在的店铺名称，以及其他处于 `PENDING_REVIEW` 的申请占用的名称；草稿与已驳回申请不占用名称。并发提交由数据库唯一约束兜底（database.md 1.5「店铺名称（含待审核申请占用）」，物理实现由数据库包确定）。
- **冻结**（REQ-042 规则 2）：店铺 `FROZEN` 时，店铺信息修改与退货地址的增删改返回 40303；**退货地址列表照常可读**（冻结期间商家仍可处理售后，G10 同意退货退款时需要选择退货地址）。
- **商家在线判定**（cs.md 5.5）：`shop.cs_online_pref` 的读写由 shop 模块 service 提供，在线切换接口在 G06（cs.md）；shop 模块提供 `ShopCsPresenceService.isOnline(shopId)` = 在线偏好 `ONLINE` 且 common 在线登记中存在该店铺的工作台连接，供 catalog（G02 PG-004 / PG-005）与 cs 共同调用，catalog 不依赖 cs（architecture.md 3.2）。客服时间说明字段统一命名 `cs_hours`（REQ-041 规则 1，≤ 50 字，只作展示）。
- **冻结 / 解冻**（REQ-042）由 G13（A3，supervise）发起，shop 模块提供状态变更 service 与 `ShopLifecycleListener`（knowledge 实现），本组不提供冻结接口。
- **与 G14 的内部协作**（message.md「请 A1 配合」）：shop 实现 `DashboardContributor` 中店铺概况与冻结说明（PG-104 欢迎区、冻结说明卡片：店铺名、Logo、状态、`cs_hours`、冻结原因与时间）及运营首页「待审核入驻申请数」（全平台 `PENDING_REVIEW` 申请数）。
- **脱敏**：申请人查看自己的申请返回完整值；运营端返回联系手机与申请账号脱敏、退货地址只到区县、收款账号只显示后 4 位（ux-spec 6.7、PG-221）。
- **操作日志**（6.17）：对象类型 `APPLICATION`（对象标识 = 申请 ID）、`SHOP`。动作：`APPLICATION_SUBMIT`、`APPLICATION_WITHDRAW`、`APPLICATION_APPROVE`、`APPLICATION_REJECT`、`SHOP_PROFILE_UPDATE`、`RETURN_ADDRESS_CREATE` / `_UPDATE` / `_DELETE` / `_SET_DEFAULT`（均已登记于 database.md 5.17）。操作人：审核通过前「申请人（{申请的店铺名}）」，之后「{店铺名}」；运营「运营管理员（{账号}）」。

## 2. 本组错误码（11xxx）
| 错误码 | HTTP | 文案 | `data` 携带 | 使用接口 | 关联 |
|---|---|---|---|---|---|
| 11001 | 422 | 该手机号已注册，请直接登录 | — | API-320 | REQ-039 异常 |
| 11002 | 422 | 店铺名称已被使用 | `{"field": "shop_name"}` | API-323 | REQ-039-AC2 |
| 11003 | 422 | 待审核的申请不能修改，请先撤回 | — | API-322 | REQ-039 规则 3 |
| 11004 | 422 | 申请已通过，店铺已开通 | — | API-322、API-323、API-324 | REQ-039 规则 6（已通过不可再改） |
| 11005 | 422 | 最多保存 5 个退货地址 | `{"max": 5}` | API-343 | REQ-041 规则 1 |
| 11006 | 422 | 至少保留 1 个退货地址 | — | API-345 | REQ-041-AC2 |
| 11007 | 422 | 入驻资料不完整，请按提示修改 | `{"problems": [{"field": "works_file_ids", "code": "MIN_COUNT", "message": "请上传 3–9 张代表作品图"}]}` | API-323 | REQ-039 异常「提交时列出所有问题字段」 |
| 11404 | 404 | 店铺不存在 | — | G02 API-044 / API-045；本组按店铺定位时 | REQ-007 异常 |
| 11409 | 409 | 该申请已被处理 | `{"status": "APPROVED", "reviewed_at": "…"}` | API-324、API-332、API-333 | REQ-040-AC3；申请人撤回时运营已作结论 |
| 11410 | 409 | 申请已撤回 | — | API-332、API-333 | REQ-040 异常「审核时申请人撤回」 |

- 退货地址、入驻申请按 ID 访问不到（他店、不存在）返回通用 40401「请求的内容不存在」（shop 段的 404 位已用于「店铺不存在」，api.md 2.3）。
- 字段格式（店铺名称 2–20 字、介绍 50–2000 字、驳回原因 5–500 字、地区编码等）一律 40001；验证码错误 / 过期沿用 G01 的 10003 / 10004，锁定 10006；文件 26xxx（G15）。
- 11008～11399、11411～11499、11500～11599 预留。

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 关联需求 | 页面 | 迭代 |
|---|---|---|---|---|---|---|---|
| API-320 | POST | `/api/v1/merchant/register` | 商家申请账号注册（并以申请人身份登录） | 无需登录 | REQ-039 规则 1、2、5 | PG-102 | S3 |
| API-321 | GET | `/api/v1/merchant/application` | 查看本人入驻申请 | 申请人可用 | REQ-039 规则 3、4；REQ-040 规则 4 | PG-103 | S3 |
| API-322 | PUT | `/api/v1/merchant/application` | 保存入驻申请草稿 | 申请人可用 | REQ-039 规则 3 | PG-103 | S3 |
| API-323 | POST | `/api/v1/merchant/application/submit` | 提交入驻申请 | 申请人可用 | REQ-039（规则 3、5；AC1、AC2、AC4） | PG-103 | S3 |
| API-324 | POST | `/api/v1/merchant/application/withdraw` | 撤回入驻申请 | 申请人可用 | REQ-039 规则 3 | PG-103 | S3 |
| API-330 | GET | `/api/v1/ops/applications` | 入驻审核列表 | 运营 | REQ-040 规则 1；REQ-039-AC1 | PG-220 | S3 |
| API-331 | GET | `/api/v1/ops/applications/{application_id}` | 入驻审核详情 | 运营 | REQ-040 规则 2、5 | PG-221、PG-221-L1 | S3 |
| API-332 | POST | `/api/v1/ops/applications/{application_id}/approve` | 审核通过（开通店铺） | 运营 | REQ-040（规则 3、4、5；AC1、AC3）、REQ-039 规则 6 | PG-221 | S3 |
| API-333 | POST | `/api/v1/ops/applications/{application_id}/reject` | 驳回 | 运营 | REQ-040（规则 3、5；AC2、AC3） | PG-221 | S3 |
| API-340 | GET | `/api/v1/merchant/shop` | 店铺信息 | 商家（本店） | REQ-041 规则 1～4 | PG-150 | S3 |
| API-341 | PUT | `/api/v1/merchant/shop/profile` | 修改店铺展示信息 | 商家（本店），冻结受限 | REQ-041（规则 1、2；AC1、AC3） | PG-150 | S3 |
| API-342 | GET | `/api/v1/merchant/shop/return-addresses` | 退货地址列表 | 商家（本店，冻结可读） | REQ-041 规则 1；REQ-035 规则 2 | PG-150、PG-123-L1 | S2（列表）/ S3 |
| API-343 | POST | `/api/v1/merchant/shop/return-addresses` | 新增退货地址 | 商家（本店），冻结受限 | REQ-041 规则 1 | PG-150-L1 | S3 |
| API-344 | PUT | `/api/v1/merchant/shop/return-addresses/{return_address_id}` | 修改退货地址 | 商家（本店），冻结受限 | REQ-041 规则 1 | PG-150-L1 | S3 |
| API-345 | DELETE | `/api/v1/merchant/shop/return-addresses/{return_address_id}` | 删除退货地址 | 商家（本店），冻结受限 | REQ-041（规则 1；AC2） | PG-150 | S3 |
| API-346 | POST | `/api/v1/merchant/shop/return-addresses/{return_address_id}/set-default` | 设为默认退货地址 | 商家（本店），冻结受限 | REQ-041 规则 1 | PG-150 | S3 |

API-325～API-329、API-334～API-339、API-347～API-349 预留。

## 4. 共享结构

### 4.1 入驻申请内容 `ApplicationForm`（API-322 请求体；API-321 / API-331 响应中的同名字段）
| 参数 | 类型 | 保存草稿（格式） | 提交时（必填，11007 `problems`） | 说明 |
|---|---|---|---|---|
| `shop_name` | string \| null | 2–20 字 | 必填「请填写店铺名称」；唯一（11002） | 店铺名称 |
| `main_categories` | array（string） | `INKSTONE` / `TEA_TRAY` / `ORNAMENT`，去重 | 至少 1 项「请至少选择 1 个主营类目」 | 主营类目（database.md 5.2） |
| `entity_type` | string \| null | `INDIVIDUAL` / `INDIVIDUAL_BUSINESS` / `ENTERPRISE` | 必选「请选择主体类型」 | 主体类型 |
| `entity_name` | string \| null | 2–50 字 | 必填「请填写主体名称」 | 主体名称 |
| `contact_name` | string \| null | 2–20 字 | 必填「请填写联系人姓名」 | 联系人 |
| `contact_phone` | string \| null | `^1\d{10}$` | 必填「请输入正确的手机号」 | 联系手机 |
| `qualification_file_ids` | object \| null | `{ "business_license": [文件 ID…], "operator_id": [文件 ID…] }`，每组 ≤ 3 张，用途 `QUALIFICATION` | `business_license`：个体工商户、企业 1–3 张「请上传营业执照」，个人可为空；`operator_id`：1–3 张「请上传经营者身份证明」 | 资质证明（与 `shop_application.qualification_file_ids` JSON 列同名；按类别分组存放，见待确认问题） |
| `intro` | string \| null | ≤ 2000 字 | 50–2000 字「工作室 / 匠人介绍需为 50–2000 字」 | 工作室 / 匠人介绍（不作为导购依据） |
| `works_file_ids` | array（integer） | ≤ 9 张，用途 `WORKS_IMAGE` | 3–9 张「请上传 3–9 张代表作品图」 | 代表作品图 |
| `return_receiver_name` / `return_receiver_phone` / `return_province_code` / `return_city_code` / `return_district_code` / `return_detail` | string | 规则同 G01 Address（account.md 4.1 / 4.2）；省 / 市 / 区县名称由服务端按编码写入 `return_*_name` | 全部必填 | 退货地址（与 `shop_application.return_*` 列同名） |
| `payee_name` / `payee_bank` / `payee_account` | string | 户名 ≤ 50 字、开户行 ≤ 50 字、账号 ≤ 34 个字符 | 三项必填「请填写户名 / 开户行 / 账号」 | 收款账户（演示期示例数据，不做真实校验，不打款） |
| `agree_settle_agreement` | boolean | — | 必须为 `true`「请先阅读并同意入驻协议」 | 入驻协议（请求字段；提交时写入 `agreement_accepted_at`，响应返回该时刻） |

### 4.2 退货地址 `ReturnAddress`
字段同 G01 Address（account.md 4.1，主键字段名为 `return_address_id`：`receiver_name`、`receiver_phone`、省 / 市 / 区县编码与名称、`detail`、`is_default`、`updated_at`），校验同 REQ-003。售后单保存同意时确认的退货地址快照（REQ-035、database.md 1.5），之后修改或删除不影响已同意的售后单。G10（A2）同意退货退款时引用本结构并按 `id` 选择。

---

## 5. 接口详情 · 入驻申请（申请人）

### API-320 商家申请账号注册（并以申请人身份登录）
- **方法与路径**：`POST /api/v1/merchant/register`
- **说明**：手机号 + 验证码（G01 API-018，`purpose=MERCHANT_REGISTER`，演示环境同样可用，REQ-002 规则 1 末句）+ 设置密码；注册成功后直接以申请人身份登录（下发 `INK_M_SID`），前端进入 PG-103。商家申请账号与买家账号相互独立，同一手机号可以分别注册（A-14）。
- **关联需求**：REQ-039（规则 1、2、5；AC1）
- **关联页面**：PG-102
- **权限**：无需登录
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `phone` | body | string | 是 | `^1\d{10}$` | 手机号 |
  | `code` | body | string | 是 | `^\d{6}$` | 验证码 |
  | `password` | body | string | 是 | 8–20 位，同时含字母和数字，且 UTF-8 ≤ 72 字节（40001 `PASSWORD_RULE`，C-Q5；字节上限为 BCrypt 只取前 72 字节，文案不变，G01 第 1 节「密码字节上限」） | 密码；「确认密码」只在前端比对 |

- **响应字段**：同 G01 API-021（`role=APPLICANT`，`application=null`）。
- **校验顺序**：格式 → 锁定检查（`MERCHANT` + 手机号，10006）→ 手机号已在 `acc_merchant`（11001，不消费验证码）→ 验证码（10003 / 10004，计入失败次数）→ 写入。
- **幂等**：重复提交的第二个请求返回 11001。
- **副作用**：插入 `acc_merchant`（密码 BCrypt）；验证码标记已使用；插入 `acc_session` 并下发 Cookie。不创建申请记录（首次保存时创建，API-322）。
- **错误码**：40001、10003、10004、10006、11001、42901

### API-321 查看本人入驻申请
- **方法与路径**：`GET /api/v1/merchant/application`
- **关联需求**：REQ-039（规则 3、4；AC3、AC4）；REQ-040（规则 4；AC1、AC2）
- **关联页面**：PG-103
- **权限**：申请人可用（已开通店铺的商家也可查看，`status=APPROVED`，页面显示「您的店铺已开通」）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `application` | object \| null | 尚未保存过为 `null`（前端显示空白草稿） |
  | `application.application_id` | integer | 申请 ID |
  | `application.status` / `status_label` | string | database.md 5.2 |
  | `application.form` | object（ApplicationForm） | 4.1，本人完整值；图片为 FileRef（私有，带签名地址） |
  | `application.saved_at` / `submitted_at` | string \| null | 上次保存 / 提交时刻 |
  | `application.submit_count` | integer | 已提交次数（PG-220「第 N 次提交」同口径；由操作日志 `APPLICATION_SUBMIT` 条数计算，不落库） |
  | `application.reject` | object \| null | 已驳回时 `{ "reject_reason", "reviewed_at", "reviewer_name" }`（前两项与 `shop_application` 列同名，`reviewer_name` 取自操作日志）（REQ-039-AC4「营业执照不清晰」） |
  | `application.approved` | object \| null | 已通过时 `{ "approved_at", "shop_id", "shop_name" }`（「店铺已开通」+「重新登录」） |
  | `application.can_edit` / `can_submit` / `can_withdraw` | boolean | 草稿 / 已驳回可编辑与提交；待审核可撤回 |
  | `application.operation_records` | array（OperationRecord） | 提交、撤回、审核结论与原因（6.17） |

- **错误码**：40101

### API-322 保存入驻申请草稿
- **方法与路径**：`PUT /api/v1/merchant/application`
- **说明**：不校验必填，只校验格式（ux-spec 6.14）；首次保存时创建申请（`DRAFT`）。已驳回申请保存后仍为「已驳回」，修改后经 API-323 重新提交。
- **关联需求**：REQ-039 规则 3
- **关联页面**：PG-103「保存草稿」
- **权限**：申请人可用
- **请求参数**：body 为 ApplicationForm（4.1）
- **响应字段**：同 API-321。
- **校验顺序**：格式 → 文件归属与用途（26007）→ 锁申请行 → 状态：`PENDING_REVIEW` → 11003；`APPROVED` → 11004 → 写入。
- **副作用**：插入或更新 `shop_application`。无事件、无操作日志（只记录提交、撤回、审核）。
- **错误码**：40001、40101、11003、11004、26007

### API-323 提交入驻申请
- **方法与路径**：`POST /api/v1/merchant/application/submit`
- **说明**：前端先 API-322 保存再调本接口。
- **关联需求**：REQ-039（规则 3、5；AC1、AC2、AC4）
- **关联页面**：PG-103「提交审核」
- **权限**：申请人可用
- **请求参数**：无 body
- **响应字段**：同 API-321（`status=PENDING_REVIEW`）。
- **校验顺序**：申请存在（否则 11007，全部字段缺失）→ 锁申请行 → 状态必须为 `DRAFT` / `REJECTED`（`PENDING_REVIEW` → 11409；`APPROVED` → 11004）→ 必填与张数（4.1「提交时」列，**一次返回全部问题** 11007）→ 店铺名称唯一（11002，回显到店铺名称字段）→ 条件更新。不通过时状态不变、不出现在审核列表。
- **幂等**：重复提交的第二个请求返回 11409（已为待审核）。
- **副作用**：申请 → `PENDING_REVIEW`，记录提交时刻、协议勾选时刻、提交次数 +1；店铺名称自此被占用；运营 PG-220 出现该申请（AC1）；操作日志 `APPLICATION_SUBMIT`（操作人「申请人（{店铺名}）」）。无站内消息事件。
- **错误码**：40101、11002、11004、11007、11409

### API-324 撤回入驻申请
- **方法与路径**：`POST /api/v1/merchant/application/withdraw`
- **关联需求**：REQ-039 规则 3；4.2.5
- **关联页面**：PG-103（二次确认后调用）
- **权限**：申请人可用
- **响应字段**：同 API-321（`status=DRAFT`，页面提示「申请已撤回」）。
- **校验顺序**：申请存在 → 条件更新 `WHERE status='PENDING_REVIEW'`；影响 0 行：已通过 → 11004，已驳回 → 11409（运营已先处理，页面刷新）。
- **副作用**：申请 → `DRAFT`，释放店铺名称占用；运营审核详情随后显示「申请已撤回」；操作日志 `APPLICATION_WITHDRAW`。
- **错误码**：40101、11004、11409

## 6. 接口详情 · 入驻审核（运营）

### API-330 入驻审核列表
- **方法与路径**：`GET /api/v1/ops/applications`
- **关联需求**：REQ-040 规则 1；REQ-039-AC1
- **关联页面**：PG-220
- **权限**：运营
- **请求参数**：`tab`（`PENDING_REVIEW` 默认 / `REJECTED` / `APPROVED` / `ALL`；草稿与撤回后的草稿不出现）、`keyword`（≤ 50 字，匹配店铺名称、主体名称）、`entity_type`、`from` / `to`（提交日期，`from ≤ to`）、`page` / `page_size`（默认 20）
- **响应字段**：分页结构，另加 `tab_counts`；`items[]`：`{ "application_id", "shop_name", "entity_type", "entity_name", "main_categories", "contact_name", "contact_phone_masked", "submitted_at", "submit_count", "last_reject_reason_summary"（第 2 次起，原因前 30 字）, "status", "status_label", "reviewed_at" }`。待审核按提交时间**从早到晚**；其他按审核时间倒序。
- **错误码**：40001、40101

### API-331 入驻审核详情
- **方法与路径**：`GET /api/v1/ops/applications/{application_id}`
- **关联需求**：REQ-040（规则 2、5）
- **关联页面**：PG-221、PG-221-L1（资质大图）
- **权限**：运营（从未提交过的草稿返回 40401）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `application_id` / `status` / `status_label` | — | — |
  | `applicant_phone_masked` | string | 申请账号（脱敏） |
  | `submitted_at` / `submit_count` | — | 「第 N 次提交」 |
  | `form` | object（ApplicationForm，运营视图） | `contact_phone` 改为 `contact_phone_masked`；退货地址只返回 `return_receiver_name`、`return_receiver_phone_masked`、`return_province_name` / `return_city_name` / `return_district_name`；收款只返回 `payee_name`、`payee_bank`、`payee_account_last4`；资质与作品图为 FileRef（私有，带签名），按实际张数返回（1–3 张，PM-M18） |
  | `agreement_agreed_at` | string \| null | 入驻协议勾选时刻 |
  | `checkpoints` | array（string） | REQ-040 规则 2 的 4 条要点原文 |
  | `reject` / `approved` | object \| null | 同 API-321；`approved` 附 `shop_id`（「查看店铺主页」「店铺监管」） |
  | `notice` | string \| null | 撤回后为草稿时「申请已撤回」 |
  | `actions` | object | `{ "can_approve", "can_reject", "disabled_reason" }` |
  | `operation_records` | array（OperationRecord） | 提交、撤回、驳回（原因）、重新提交、通过，倒序 |

- **错误码**：40101、40401

### API-332 审核通过（开通店铺）
- **方法与路径**：`POST /api/v1/ops/applications/{application_id}/approve`
- **关联需求**：REQ-040（规则 3、4、5；AC1、AC3）；REQ-039 规则 6；4.2.6
- **关联页面**：PG-221（确认后调用）
- **权限**：运营
- **请求参数**：`application_id`（path）；无 body
- **响应字段**：`{ "application_id", "status": "APPROVED", "approved_at", "shop_id", "shop_name" }`
- **校验顺序**：存在（40401）→ 锁申请行 → 状态：`DRAFT`（申请人已撤回）→ 11410；`APPROVED` / `REJECTED` → 11409（`data` 含先处理的结论与时间）→ 条件更新 `WHERE status='PENDING_REVIEW'`。
- **幂等**：两名运营并发，先提交者生效，后提交者 11409「该申请已被处理」（AC3）。
- **副作用**（同一事务）：申请 → `APPROVED`；插入 `shop`（名称 = 申请店铺名称，`status=OPEN`，`cs_online_pref=OFFLINE`；申请中的「工作室 / 匠人介绍」写入店铺「匠人 / 工作室故事」，Logo、店铺简介、客服时间说明为空待商家填写；主体与收款信息随店铺保存，首期不提供修改入口，REQ-041 规则 3）；插入 `shop_return_address`（申请中的退货地址，默认）；操作日志 `APPLICATION_APPROVE`；发布事件 **`application.reviewed`**（载荷按 message.md 5.6：`application_id`、`merchant_id`、`result=APPROVED`、`shop_id`、`shop_name`、`reviewed_at`；申请人重新登录后在 PG-131 看到站内消息，REQ-040 规则 4）。该账号的 G01 API-021 随即返回 `role=MERCHANT`，全部菜单可用（AC1）；买家端可访问该店铺主页（暂无商品）。
- **错误码**：40101、40401、11002（插入店铺时名称唯一约束兜底，极端并发）、11409、11410

### API-333 驳回
- **方法与路径**：`POST /api/v1/ops/applications/{application_id}/reject`
- **关联需求**：REQ-040（规则 3、5；AC2、AC3）；REQ-039-AC4
- **关联页面**：PG-221（带原因确认弹窗）
- **权限**：运营
- **请求参数**：`reason`（body，string，必填，去首尾空白后 5–500 字；为空或不足 40001「请填写驳回原因（5–500 字）」）
- **请求示例**：`{"reason": "营业执照不清晰"}`
- **响应字段**：`{ "application_id", "status": "REJECTED", "reviewed_at" }`
- **校验顺序**：参数 → 存在 → 锁行 → 状态（11410 / 11409，同 API-332）→ 条件更新。
- **副作用**：申请 → `REJECTED`（非终态，可不限次数修改重新提交），保存原因、审核人与时间；释放店铺名称占用；操作日志 `APPLICATION_REJECT`（原因）；发布事件 **`application.reviewed`**（`result=REJECTED`，`shop_id=null`，其余字段同 API-332）。申请人登录后在 PG-103 状态卡看到驳回原因（申请人没有消息中心，PM-M08）。
- **错误码**：40001、40101、40401、11409、11410

## 7. 接口详情 · 店铺信息与退货地址（商家）

### API-340 店铺信息
- **方法与路径**：`GET /api/v1/merchant/shop`
- **关联需求**：REQ-041（规则 1～4）
- **关联页面**：PG-150
- **权限**：商家（本店）；冻结时可读（页面按冻结显示受限态，冻结原因见 G01 API-021）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `shop_id` / `shop_name` / `status` | — | ShopBrief 字段；店铺名称只读（REQ-041 规则 3） |
  | `entity` | object | `{ "entity_type", "entity_name" }`（只读） |
  | `payee_name` / `payee_bank` / `payee_account_masked` | string | 收款账户（只读，取自开通时的入驻申请，账号脱敏） |
  | `logo` | object（FileRef） \| null | Logo |
  | `intro` | string \| null | 店铺简介（≤ 500 字） |
  | `story` | string \| null | 匠人 / 工作室故事（≤ 2000 字） |
  | `cs_hours` | string \| null | 客服在线时间说明（≤ 50 字） |
  | `guide_notice` | string | 固定提示「店铺介绍不作为 AI 导购文化讲解的依据。匠人师承、获奖等信息如需被导购讲解，请写入商品文化档案并提交审核。」（REQ-041 规则 4） |
  | `return_address_count` | integer | 「已有 N / 5 个」 |

- **错误码**：40101、40302

### API-341 修改店铺展示信息
- **方法与路径**：`PUT /api/v1/merchant/shop/profile`
- **关联需求**：REQ-041（规则 1、2；AC1、AC3）
- **关联页面**：PG-150「保存」
- **权限**：商家（本店），冻结受限
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `logo_file_id` | body | integer \| null | 否 | 用途 `SHOP_LOGO`（上传时已校验 jpg / png、≤ 2MB、正方形边长 ≥ 200px，G15） | Logo；`null` 表示不设置 |
  | `intro` | body | string \| null | 否 | ≤ 500 字 | 店铺简介 |
  | `story` | body | string \| null | 否 | ≤ 2000 字 | 匠人 / 工作室故事 |
  | `cs_hours` | body | string \| null | 否 | ≤ 50 字 | 客服在线时间说明，如「每日 9:00–21:00」 |

- **响应字段**：同 API-340。
- **副作用**：更新 `shop`，即时生效、不需审核（REQ-041 规则 2）；买家端店铺主页下一次请求即显示新内容（AC1）；**不进入知识库**，导购不读取（AC3，REQ-014 规则 2）；操作日志 `SHOP_PROFILE_UPDATE`（说明写修改的字段名）。
- **错误码**：40001、40101、40302、40303、26007

### API-342 退货地址列表
- **方法与路径**：`GET /api/v1/merchant/shop/return-addresses`
- **关联需求**：REQ-041 规则 1；REQ-035 规则 2（同意退货退款时确认退货地址）
- **关联页面**：PG-150、PG-123-L1（G10 同意售后弹层读取本接口）
- **权限**：商家（本店）；**冻结可读**
- **响应字段**：`{ "items": ReturnAddress[]（默认在前，其余按创建时间）, "total", "max": 5 }`；商家查看本店退货地址返回完整手机号与详细地址（本店数据）。
- **错误码**：40101、40302

### API-343 新增退货地址
- **方法与路径**：`POST /api/v1/merchant/shop/return-addresses`
- **关联需求**：REQ-041 规则 1
- **关联页面**：PG-150-L1
- **权限**：商家（本店），冻结受限
- **请求参数**：同 G01 API-012（`receiver_name`、`receiver_phone`、`province_code`、`city_code`、`district_code`、`detail`、`is_default`）
- **响应字段**：新建的 ReturnAddress
- **校验顺序**：格式与地区（40001）→ 锁店铺行后统计未删除地址数，≥ 5 → 11005 → 写入。
- **副作用**：插入 `shop_return_address`；`is_default=true` 时同一事务取消其他默认；操作日志 `RETURN_ADDRESS_CREATE`。
- **错误码**：40001、40101、40302、40303、11005

### API-344 修改退货地址
- **方法与路径**：`PUT /api/v1/merchant/shop/return-addresses/{return_address_id}`
- **关联需求**：REQ-041 规则 1
- **关联页面**：PG-150-L1
- **权限**：商家（本店），冻结受限
- **请求参数**：`return_address_id`（path）+ 同 API-343 的 body（整体更新）。`is_default=false` 用于默认地址时忽略（必须始终有 1 个默认，改默认请对其他地址调用 API-346）。
- **响应字段**：修改后的 ReturnAddress
- **副作用**：更新地址；已同意的售后单使用当时的退货地址快照，不受影响；操作日志 `RETURN_ADDRESS_UPDATE`。
- **错误码**：40001、40101、40302、40303、40401

### API-345 删除退货地址
- **方法与路径**：`DELETE /api/v1/merchant/shop/return-addresses/{return_address_id}`
- **关联需求**：REQ-041（规则 1；AC2）
- **关联页面**：PG-150（危险确认后调用）
- **权限**：商家（本店），冻结受限
- **响应字段**：`{ "deleted": true, "new_default_return_address_id": 12\|null }`
- **校验顺序**：归属（40401）→ 锁店铺行 → 只剩 1 个 → 11006（地址保留，AC2）→ 软删除。
- **副作用**：写 `deleted_at`；删除的是默认地址时，剩余地址中排序第一的自动设为默认（C-Q9）；操作日志 `RETURN_ADDRESS_DELETE`。
- **错误码**：40101、40302、40303、40401、11006

### API-346 设为默认退货地址
- **方法与路径**：`POST /api/v1/merchant/shop/return-addresses/{return_address_id}/set-default`
- **关联需求**：REQ-041 规则 1（1 个默认）
- **关联页面**：PG-150
- **权限**：商家（本店），冻结受限
- **响应字段**：设为默认后的 ReturnAddress；已是默认时直接返回成功
- **副作用**：同一事务取消原默认、设置本地址；操作日志 `RETURN_ADDRESS_SET_DEFAULT`。售后超时自动同意时使用当时的默认退货地址（architecture.md 3.5）。
- **错误码**：40101、40302、40303、40401

---

## 8. 覆盖检查
| 需求 / 验收标准 | 承载接口 |
|---|---|
| REQ-039-AC1（注册、填写、提交、审核列表出现） | API-320、API-322、API-323、API-330 |
| REQ-039-AC2（店铺名称已被使用） | API-323（11002） |
| REQ-039-AC3（申请人只见申请页与「待审核」） | G01 API-021（`role=APPLICANT`）+ API-321；其他商家接口 40302 |
| REQ-039-AC4（看到驳回原因，修改后重新提交回到待审核） | API-321（`reject`）、API-322、API-323 |
| REQ-039 规则 5（一个账号一个申请）、异常「手机号已注册」 | 申请接口不带 ID；API-320（11001） |
| REQ-040-AC1（通过、店铺营业中、重新登录全部菜单、店铺主页可访问） | API-332；G01 API-021；G02 API-044 |
| REQ-040-AC2（驳回原因可见） | API-333、API-321 |
| REQ-040-AC3（并发「该申请已被处理」） | API-332 / API-333（11409） |
| REQ-040 异常（审核时申请人撤回） | API-324、API-331（`notice`）、API-332 / API-333（11410） |
| REQ-041-AC1（简介即时生效） | API-341；买家端 G02 API-044 |
| REQ-041-AC2（至少保留 1 个退货地址） | API-345（11006） |
| REQ-041-AC3（匠人故事不被导购复述） | API-341（不进入知识库）；导购行为由 A3 验收 |
