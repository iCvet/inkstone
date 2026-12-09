-- =====================================================================
-- 砚台文化电商平台（inkstone-mall）数据库 DDL 快照
-- 版本：与 docs/03-design/database.md V1.5 第 4 节一致（51 张表；V0.5 按技术评审 design-review-v0.4
--       修订：pay_notify 去掉 DUPLICATE、pay_payment.next_query_at、pay_refund.channel_refund_no 非空、
--       gd_session.streaming_answer_id / recommend_followup_count、gd_message.is_source_fallback、
--       msg_notice 增加解除违规 / 解除冻结两类消息）
--       V1.5 设计澄清（CR-T-007）：sys_outbox_event 事件类型 CHECK 补 product.violation_lifted、shop.unfrozen
--       （5.19 的 22 个类型；V0.5 起 5.19 已登记、此处漏改）。已合入的基线迁移不改，由新增迁移
--       V{yyyyMMddHHmm}__fix_sys_outbox_event_event_type_check.sql 重建该约束（database.md 9 节）。
-- 方言：MySQL 8.4 LTS（InnoDB，utf8mb4 / utf8mb4_0900_ai_ci，时区 +08:00）
-- 用途：设计评审与一次性建库验证；首个 Flyway 迁移 V{yyyyMMddHHmm}__baseline.sql
--       由后端开发在 T-001 从本文件生成（database.md 第 9 节；V1.2 设计澄清 PRE-10 更正任务归属，DDL 未变）。
-- 用法：mysql -uroot -p --default-character-set=utf8mb4 inkstone_dev < schema.sql
--       （先建库：CREATE DATABASE inkstone_dev CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;）
-- 约定：不建物理外键（database.md 1.5）；枚举 = VARCHAR(32) + CHECK；
--       生成列只用于条件唯一（database.md 4.0 第 5 条），应用不写入。
-- =====================================================================

SET NAMES utf8mb4;
SET time_zone = '+08:00';

-- =====================================================================
-- account（4.1～4.7）
-- =====================================================================

-- 4.1 acc_buyer 买家账号
CREATE TABLE acc_buyer (
  id                    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  phone                 CHAR(11)     NOT NULL COMMENT '手机号；买家账号内唯一（A-14）',
  nickname              VARCHAR(16)  NOT NULL COMMENT '昵称 2–16 字；默认「砚友」+ 手机号后 4 位',
  password_hash         VARCHAR(72)  NULL     COMMENT 'BCrypt 哈希；NULL = 未设置密码',
  agreement_accepted_at DATETIME     NOT NULL COMMENT '同意用户协议与隐私政策的时刻',
  created_at            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（注册时间）',
  updated_at            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_acc_buyer_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='买家账号';

-- 4.2 acc_merchant 商家账号（含入驻申请人）
CREATE TABLE acc_merchant (
  id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  phone         CHAR(11)    NOT NULL COMMENT '手机号；商家账号内唯一',
  password_hash VARCHAR(72) NULL     COMMENT 'BCrypt 哈希；预置账号首次启动由环境变量写入',
  created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_acc_merchant_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商家账号（含入驻申请人）';

-- 4.3 acc_ops 运营账号
CREATE TABLE acc_ops (
  id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  username      VARCHAR(32) NOT NULL COMMENT '账号名，如 admin、ops02',
  password_hash VARCHAR(72) NULL     COMMENT 'BCrypt 哈希；首次启动由 INKSTONE_BOOTSTRAP_OPS_PASSWORD 写入',
  created_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_acc_ops_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='运营账号';

-- 4.4 acc_session 登录会话（数据库为准，Redis 只缓存 ≤ 60 秒）
CREATE TABLE acc_session (
  id                   BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  account_type         VARCHAR(32) NOT NULL COMMENT '账号类型：BUYER / MERCHANT / OPS',
  account_id           BIGINT      NOT NULL COMMENT '账号 ID',
  token_hash           CHAR(64)    NOT NULL COMMENT '会话令牌 SHA-256 摘要（十六进制）',
  login_method         VARCHAR(32) NOT NULL COMMENT '登录方式：SMS / PASSWORD',
  is_remember          TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '买家网页 7 天内免登录',
  is_desktop           TINYINT(1)  NOT NULL DEFAULT 0 COMMENT 'Windows 客户端保持登录（30 天）',
  idle_timeout_minutes SMALLINT    NULL     COMMENT '无操作超时分钟数；后台 120，买家 NULL',
  last_active_at       DATETIME    NOT NULL COMMENT '最后活跃时刻（最多每 60 秒落库一次）',
  expires_at           DATETIME    NOT NULL COMMENT '绝对过期时刻',
  created_at           DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（登录时刻）',
  updated_at           DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_acc_session_token_hash (token_hash),
  KEY idx_acc_session_account_type_account_id (account_type, account_id),
  KEY idx_acc_session_expires_at (expires_at),
  CONSTRAINT ck_acc_session_account_type CHECK (account_type IN ('BUYER','MERCHANT','OPS')),
  CONSTRAINT ck_acc_session_login_method CHECK (login_method IN ('SMS','PASSWORD')),
  CONSTRAINT ck_acc_session_desktop CHECK (is_desktop = 0 OR account_type = 'BUYER')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='登录会话（三端共用）';

-- 4.5 acc_sms_code 短信验证码记录（每次发送成功一行）
CREATE TABLE acc_sms_code (
  id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  phone      CHAR(11)    NOT NULL COMMENT '手机号',
  purpose    VARCHAR(32) NOT NULL COMMENT '用途，见 database.md 5.1',
  code_hash  CHAR(64)    NOT NULL COMMENT '验证码 HMAC-SHA256（十六进制），不存原文',
  expires_at DATETIME    NOT NULL COMMENT '失效时刻 = 发送时刻 + 5 分钟（P-10）',
  used_at    DATETIME    NULL     COMMENT '校验通过并使用的时刻',
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（发送时刻）',
  updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_acc_sms_code_phone_created_at (phone, created_at),
  KEY idx_acc_sms_code_created_at (created_at),
  CONSTRAINT ck_acc_sms_code_purpose CHECK (purpose IN ('BUYER_LOGIN','BUYER_PASSWORD','MERCHANT_LOGIN','MERCHANT_REGISTER','MERCHANT_PASSWORD'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='短信验证码记录';

-- 4.6 acc_login_guard 登录失败锁定（P-11）
CREATE TABLE acc_login_guard (
  id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  account_type   VARCHAR(32) NOT NULL COMMENT '账号类型：BUYER / MERCHANT / OPS',
  login_key      VARCHAR(32) NOT NULL COMMENT '登录标识：手机号或运营账号名',
  fail_count     INT         NOT NULL DEFAULT 0 COMMENT '连续失败次数',
  locked_until   DATETIME    NULL     COMMENT '锁定截止时刻',
  last_failed_at DATETIME    NULL     COMMENT '最近一次失败时刻',
  created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_acc_login_guard_account_type_login_key (account_type, login_key),
  CONSTRAINT ck_acc_login_guard_account_type CHECK (account_type IN ('BUYER','MERCHANT','OPS')),
  CONSTRAINT ck_acc_login_guard_fail_count CHECK (fail_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='登录失败锁定';

-- 4.7 acc_address 收货地址（软删除）
CREATE TABLE acc_address (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  buyer_id         BIGINT       NOT NULL COMMENT '所属买家',
  receiver_name    VARCHAR(20)  NOT NULL COMMENT '收货人 2–20 字',
  receiver_phone   CHAR(11)     NOT NULL COMMENT '收货人手机号',
  province_code    CHAR(6)      NOT NULL COMMENT '省级行政区划代码',
  province_name    VARCHAR(30)  NOT NULL COMMENT '省级名称',
  city_code        CHAR(6)      NOT NULL COMMENT '地级代码',
  city_name        VARCHAR(30)  NOT NULL COMMENT '地级名称',
  district_code    CHAR(6)      NOT NULL COMMENT '县级代码',
  district_name    VARCHAR(30)  NOT NULL COMMENT '县级名称',
  detail           VARCHAR(100) NOT NULL COMMENT '详细地址 5–100 字',
  is_default       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否默认地址',
  default_buyer_id BIGINT GENERATED ALWAYS AS (CASE WHEN is_default = 1 AND deleted_at IS NULL THEN buyer_id END) STORED COMMENT '生成列：每买家最多 1 条默认',
  deleted_at       DATETIME     NULL     COMMENT '软删除时间',
  created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_acc_address_buyer_id (buyer_id),
  UNIQUE KEY uk_acc_address_default_buyer_id (default_buyer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收货地址';

-- =====================================================================
-- shop（4.8～4.10）
-- =====================================================================

-- 4.8 shop_application 入驻申请
CREATE TABLE shop_application (
  id                     BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  merchant_id            BIGINT        NOT NULL COMMENT '申请账号 acc_merchant.id',
  status                 VARCHAR(32)   NOT NULL DEFAULT 'DRAFT' COMMENT '状态，见 5.2',
  shop_name              VARCHAR(20)   NULL     COMMENT '店铺名称 2–20 字',
  pending_shop_name      VARCHAR(20) GENERATED ALWAYS AS (CASE WHEN status = 'PENDING_REVIEW' THEN shop_name END) STORED COMMENT '生成列：待审核申请占用的店铺名',
  main_categories        JSON          NULL     COMMENT '主营类目编码数组',
  entity_type            VARCHAR(32)   NULL     COMMENT '主体类型，见 5.2',
  entity_name            VARCHAR(50)   NULL     COMMENT '主体名称 2–50 字',
  contact_name           VARCHAR(20)   NULL     COMMENT '联系人',
  contact_phone          CHAR(11)      NULL     COMMENT '联系手机',
  qualification_file_ids JSON          NULL     COMMENT '资质证明图片：{"business_license":[file_id],"operator_id":[file_id]}（私有，用途 QUALIFICATION）',
  intro                  VARCHAR(2000) NULL     COMMENT '工作室 / 匠人介绍 50–2000 字',
  works_file_ids         JSON          NULL     COMMENT '代表作品图 ID 数组 3–9 张（私有）',
  return_receiver_name   VARCHAR(20)   NULL     COMMENT '退货地址：收货人',
  return_receiver_phone  CHAR(11)      NULL     COMMENT '退货地址：手机号',
  return_province_code   CHAR(6)       NULL     COMMENT '退货地址：省级代码',
  return_province_name   VARCHAR(30)   NULL     COMMENT '退货地址：省级名称',
  return_city_code       CHAR(6)       NULL     COMMENT '退货地址：地级代码',
  return_city_name       VARCHAR(30)   NULL     COMMENT '退货地址：地级名称',
  return_district_code   CHAR(6)       NULL     COMMENT '退货地址：县级代码',
  return_district_name   VARCHAR(30)   NULL     COMMENT '退货地址：县级名称',
  return_detail          VARCHAR(100)  NULL     COMMENT '退货地址：详细地址',
  payee_name             VARCHAR(50)   NULL     COMMENT '收款户名（演示数据）',
  payee_bank             VARCHAR(50)   NULL     COMMENT '开户行（演示数据）',
  payee_account          VARCHAR(34)   NULL     COMMENT '收款账号（演示数据，接口脱敏）',
  agreement_accepted_at  DATETIME      NULL     COMMENT '勾选入驻协议的时刻',
  submitted_at           DATETIME      NULL     COMMENT '最近一次提交时刻',
  reviewed_at            DATETIME      NULL     COMMENT '最近一次审核时刻',
  reject_reason          VARCHAR(500)  NULL     COMMENT '驳回原因 5–500 字',
  created_at             DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at             DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_shop_application_merchant_id (merchant_id),
  UNIQUE KEY uk_shop_application_pending_shop_name (pending_shop_name),
  KEY idx_shop_application_status_submitted_at (status, submitted_at),
  CONSTRAINT ck_shop_application_status CHECK (status IN ('DRAFT','PENDING_REVIEW','APPROVED','REJECTED')),
  CONSTRAINT ck_shop_application_entity_type CHECK (entity_type IS NULL OR entity_type IN ('INDIVIDUAL','INDIVIDUAL_BUSINESS','ENTERPRISE')),
  CONSTRAINT ck_shop_application_submitted CHECK (status = 'DRAFT' OR (
    shop_name IS NOT NULL AND main_categories IS NOT NULL AND entity_type IS NOT NULL AND entity_name IS NOT NULL
    AND contact_name IS NOT NULL AND contact_phone IS NOT NULL AND qualification_file_ids IS NOT NULL
    AND intro IS NOT NULL AND works_file_ids IS NOT NULL
    AND return_receiver_name IS NOT NULL AND return_receiver_phone IS NOT NULL
    AND return_province_code IS NOT NULL AND return_province_name IS NOT NULL
    AND return_city_code IS NOT NULL AND return_city_name IS NOT NULL
    AND return_district_code IS NOT NULL AND return_district_name IS NOT NULL AND return_detail IS NOT NULL
    AND payee_name IS NOT NULL AND payee_bank IS NOT NULL AND payee_account IS NOT NULL
    AND agreement_accepted_at IS NOT NULL AND submitted_at IS NOT NULL)),
  CONSTRAINT ck_shop_application_reject_reason CHECK (status <> 'REJECTED' OR reject_reason IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='入驻申请';

-- 4.9 shop 店铺
CREATE TABLE shop (
  id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  merchant_id    BIGINT        NOT NULL COMMENT '经营账号 acc_merchant.id',
  application_id BIGINT        NULL     COMMENT '生成本店铺的入驻申请；预置店铺为 NULL',
  name           VARCHAR(20)   NOT NULL COMMENT '店铺名称，全平台唯一',
  logo_file_id   BIGINT        NULL     COMMENT 'Logo 文件 ID',
  intro          VARCHAR(500)  NULL     COMMENT '店铺简介 ≤ 500 字',
  story          VARCHAR(2000) NULL     COMMENT '匠人 / 工作室故事 ≤ 2000 字',
  cs_hours       VARCHAR(50)   NULL     COMMENT '客服在线时间说明',
  status         VARCHAR(32)   NOT NULL DEFAULT 'OPEN' COMMENT '状态，见 5.2',
  frozen_reason  VARCHAR(500)  NULL     COMMENT '冻结原因',
  frozen_at      DATETIME      NULL     COMMENT '冻结时刻',
  cs_online_pref VARCHAR(32)   NOT NULL DEFAULT 'OFFLINE' COMMENT '客服在线偏好，见 5.2',
  created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（开通时间）',
  updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_shop_merchant_id (merchant_id),
  UNIQUE KEY uk_shop_application_id (application_id),
  UNIQUE KEY uk_shop_name (name),
  CONSTRAINT ck_shop_status CHECK (status IN ('OPEN','FROZEN')),
  CONSTRAINT ck_shop_cs_online_pref CHECK (cs_online_pref IN ('ONLINE','OFFLINE')),
  CONSTRAINT ck_shop_frozen CHECK (status <> 'FROZEN' OR (frozen_reason IS NOT NULL AND frozen_at IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='店铺';

-- 4.10 shop_return_address 店铺退货地址（软删除）
CREATE TABLE shop_return_address (
  id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  shop_id         BIGINT       NOT NULL COMMENT '所属店铺',
  receiver_name   VARCHAR(20)  NOT NULL COMMENT '收货人',
  receiver_phone  CHAR(11)     NOT NULL COMMENT '手机号',
  province_code   CHAR(6)      NOT NULL COMMENT '省级代码',
  province_name   VARCHAR(30)  NOT NULL COMMENT '省级名称',
  city_code       CHAR(6)      NOT NULL COMMENT '地级代码',
  city_name       VARCHAR(30)  NOT NULL COMMENT '地级名称',
  district_code   CHAR(6)      NOT NULL COMMENT '县级代码',
  district_name   VARCHAR(30)  NOT NULL COMMENT '县级名称',
  detail          VARCHAR(100) NOT NULL COMMENT '详细地址',
  is_default      TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否默认',
  default_shop_id BIGINT GENERATED ALWAYS AS (CASE WHEN is_default = 1 AND deleted_at IS NULL THEN shop_id END) STORED COMMENT '生成列：每店最多 1 个默认',
  deleted_at      DATETIME     NULL     COMMENT '软删除时间',
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_shop_return_address_shop_id (shop_id),
  UNIQUE KEY uk_shop_return_address_default_shop_id (default_shop_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='店铺退货地址';

-- =====================================================================
-- product（4.11～4.15）
-- =====================================================================

-- 4.11 prd_product 商品
CREATE TABLE prd_product (
  id                     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  shop_id                BIGINT       NOT NULL COMMENT '所属店铺',
  product_type           VARCHAR(32)  NOT NULL COMMENT '商品类型，见 5.3',
  category               VARCHAR(32)  NULL     COMMENT '类目，见 5.3；草稿可空',
  name                   VARCHAR(60)  NULL     COMMENT '商品名称 2–60 字；草稿可空',
  status                 VARCHAR(32)  NOT NULL DEFAULT 'DRAFT' COMMENT '商品状态，见 5.3',
  stone_type             VARCHAR(32)  NULL     COMMENT '石种，见 5.3',
  stone_other_name       VARCHAR(10)  NULL     COMMENT '石种为 OTHER 时的名称',
  material_name          VARCHAR(20)  NULL     COMMENT '案头摆件石材名称',
  length_mm              INT          NULL     COMMENT '尺寸·长（毫米）',
  width_mm               INT          NULL     COMMENT '尺寸·宽（毫米）',
  height_mm              INT          NULL     COMMENT '尺寸·高（毫米）',
  weight_g               INT          NULL     COMMENT '重量（克）；NULL = 未提供',
  shape                  VARCHAR(20)  NULL     COMMENT '形制（砚台）',
  is_box_included        TINYINT(1)   NULL     COMMENT '是否配砚盒；NULL = 未填写',
  drainage_type          VARCHAR(32)  NULL     COMMENT '出水方式（石茶盘），见 5.3',
  is_drain_pipe_included TINYINT(1)   NULL     COMMENT '是否配排水管；NULL = 未填写',
  description            JSON         NULL     COMMENT '商品描述结构化块数组（导购不读取）',
  is_photo_pledged       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '实物拍摄承诺',
  listed_at              DATETIME     NULL     COMMENT '最近一次上架时刻',
  violation_reason       VARCHAR(500) NULL     COMMENT '违规下架原因',
  violation_at           DATETIME     NULL     COMMENT '违规下架时刻',
  is_ever_ordered        TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否产生过订单（接口同名 is_ever_ordered）',
  created_at             DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at             DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_prd_product_shop_id_status (shop_id, status),
  KEY idx_prd_product_category_status_listed_at (category, status, listed_at),
  KEY idx_prd_product_status_listed_at (status, listed_at),
  CONSTRAINT ck_prd_product_product_type CHECK (product_type IN ('UNIQUE','STANDARD')),
  CONSTRAINT ck_prd_product_category CHECK (category IS NULL OR category IN ('INKSTONE','TEA_TRAY','ORNAMENT')),
  CONSTRAINT ck_prd_product_status CHECK (status IN ('DRAFT','ON_SALE','LOCKED','SOLD','OFF_SHELF','VIOLATION_OFF','DELETED')),
  CONSTRAINT ck_prd_product_stone_type CHECK (stone_type IS NULL OR stone_type IN ('DUAN','SHE','TAO','CHENGNI','WUJIN','OTHER')),
  CONSTRAINT ck_prd_product_drainage_type CHECK (drainage_type IS NULL OR drainage_type IN ('STORAGE','DRAIN','NONE')),
  CONSTRAINT ck_prd_product_unique_status CHECK (product_type = 'UNIQUE' OR status NOT IN ('LOCKED','SOLD')),
  CONSTRAINT ck_prd_product_complete CHECK (status IN ('DRAFT','DELETED') OR (name IS NOT NULL AND category IS NOT NULL AND length_mm IS NOT NULL AND width_mm IS NOT NULL AND height_mm IS NOT NULL)),
  CONSTRAINT ck_prd_product_size CHECK ((length_mm IS NULL OR length_mm BETWEEN 1 AND 2000) AND (width_mm IS NULL OR width_mm BETWEEN 1 AND 2000) AND (height_mm IS NULL OR height_mm BETWEEN 1 AND 2000)),
  CONSTRAINT ck_prd_product_weight CHECK (weight_g IS NULL OR weight_g > 0),
  CONSTRAINT ck_prd_product_pledge CHECK (product_type <> 'UNIQUE' OR status IN ('DRAFT','DELETED') OR is_photo_pledged = 1),
  CONSTRAINT ck_prd_product_violation CHECK (status <> 'VIOLATION_OFF' OR (violation_reason IS NOT NULL AND violation_at IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品（孤品 / 标准品）';

-- 4.12 prd_media 商品图片与视频
CREATE TABLE prd_media (
  id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  product_id BIGINT      NOT NULL COMMENT '所属商品',
  media_type VARCHAR(32) NOT NULL COMMENT '媒体类型，见 5.3',
  file_id    BIGINT      NOT NULL COMMENT '文件 ID',
  sort_no    SMALLINT    NOT NULL COMMENT '同类型内顺序，从 1 起；图片最小者为主图',
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_prd_media_product_id_media_type_sort_no (product_id, media_type, sort_no),
  CONSTRAINT ck_prd_media_media_type CHECK (media_type IN ('IMAGE','VIDEO')),
  CONSTRAINT ck_prd_media_sort_no CHECK (sort_no >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品图片与视频';

-- 4.13 prd_spec 规格维度
CREATE TABLE prd_spec (
  id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  product_id BIGINT      NOT NULL COMMENT '所属商品',
  name       VARCHAR(10) NOT NULL COMMENT '维度名 1–10 字',
  sort_no    TINYINT     NOT NULL COMMENT '维度顺序 1 或 2',
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_prd_spec_product_id_sort_no (product_id, sort_no),
  UNIQUE KEY uk_prd_spec_product_id_name (product_id, name),
  CONSTRAINT ck_prd_spec_sort_no CHECK (sort_no IN (1, 2))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='规格维度';

-- 4.14 prd_spec_value 规格值
CREATE TABLE prd_spec_value (
  id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  spec_id    BIGINT      NOT NULL COMMENT '所属维度',
  value_name VARCHAR(20) NOT NULL COMMENT '规格值 1–20 字',
  sort_no    TINYINT     NOT NULL COMMENT '顺序 1–10',
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_prd_spec_value_spec_id_sort_no (spec_id, sort_no),
  UNIQUE KEY uk_prd_spec_value_spec_id_value_name (spec_id, value_name),
  CONSTRAINT ck_prd_spec_value_sort_no CHECK (sort_no BETWEEN 1 AND 10)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='规格值';

-- 4.15 prd_sku SKU
CREATE TABLE prd_sku (
  id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  product_id     BIGINT        NOT NULL COMMENT '所属商品',
  spec_value1_id BIGINT        NULL     COMMENT '第 1 维规格值；无规格为 NULL',
  spec_value2_id BIGINT        NULL     COMMENT '第 2 维规格值',
  spec_key       VARCHAR(40) GENERATED ALWAYS AS (CONCAT(IFNULL(spec_value1_id, 0), '-', IFNULL(spec_value2_id, 0))) STORED NOT NULL COMMENT '生成列：规格组合键',
  price          DECIMAL(12,2) NOT NULL COMMENT '售价（元）',
  stock          INT           NOT NULL DEFAULT 0 COMMENT '可售库存；孤品固定 1 不扣减',
  image_file_id  BIGINT        NULL     COMMENT '规格图文件 ID（标准品选填）',
  created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_prd_sku_product_id_spec_key (product_id, spec_key),
  CONSTRAINT ck_prd_sku_price CHECK (price BETWEEN 0.01 AND 999999.99),
  CONSTRAINT ck_prd_sku_stock CHECK (stock >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='SKU';

-- =====================================================================
-- culture（4.16～4.22）
-- =====================================================================

-- 4.16 cul_archive 文化档案头（每商品一条）
CREATE TABLE cul_archive (
  id                   BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
  product_id           BIGINT   NOT NULL COMMENT '所属商品',
  effective_version_id BIGINT   NULL     COMMENT '当前已通过（生效）版本',
  working_version_id   BIGINT   NULL     COMMENT '草稿 / 待审核 / 已驳回的修订版本',
  created_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_cul_archive_product_id (product_id),
  KEY idx_cul_archive_effective_version_id (effective_version_id),
  KEY idx_cul_archive_working_version_id (working_version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文化档案（头）';

-- 4.17 cul_archive_version 文化档案版本
CREATE TABLE cul_archive_version (
  id                   BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  archive_id           BIGINT        NOT NULL COMMENT '所属档案',
  version_no           INT           NOT NULL COMMENT '版本号，从 1 起',
  base_version_id      BIGINT        NULL     COMMENT '发起修改时所基于的生效版本',
  status               VARCHAR(32)   NOT NULL DEFAULT 'DRAFT' COMMENT '版本状态，见 5.4',
  stone_origin         VARCHAR(100)  NULL     COMMENT '石种与产地',
  pit                  VARCHAR(50)   NULL     COMMENT '坑口',
  pattern_note         VARCHAR(300)  NULL     COMMENT '石品花纹补充说明',
  shape                VARCHAR(50)   NULL     COMMENT '形制',
  carving_theme        VARCHAR(50)   NULL     COMMENT '雕刻题材',
  meaning              VARCHAR(1000) NULL     COMMENT '寓意说明',
  author_name          VARCHAR(20)   NULL     COMMENT '作者 / 匠人姓名',
  author_intro         VARCHAR(500)  NULL     COMMENT '作者简介',
  creation_story       VARCHAR(2000) NULL     COMMENT '创作故事',
  craft_note           VARCHAR(1000) NULL     COMMENT '工艺说明',
  care_note            VARCHAR(1000) NULL     COMMENT '使用与保养',
  is_evidence_involved TINYINT(1)    NULL     COMMENT '含需佐证内容；NULL = 草稿未选',
  image_file_ids       JSON          NULL     COMMENT '档案配图 ID 数组 ≤ 9',
  is_pledged           TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '真实性承诺',
  submitted_at         DATETIME      NULL     COMMENT '最近一次提交时刻',
  reviewed_at          DATETIME      NULL     COMMENT '审核时刻',
  reject_reason        VARCHAR(500)  NULL     COMMENT '驳回原因',
  failed_checkpoints   JSON          NULL     COMMENT '驳回不符要点编码数组，见 5.4',
  offline_reason       VARCHAR(500)  NULL     COMMENT '下线原因',
  offline_at           DATETIME      NULL     COMMENT '下线时刻',
  created_at           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_cul_archive_version_archive_id_version_no (archive_id, version_no),
  KEY idx_cul_archive_version_status_submitted_at (status, submitted_at),
  CONSTRAINT ck_cul_archive_version_status CHECK (status IN ('DRAFT','PENDING_REVIEW','APPROVED','REJECTED','EXPIRED','OFFLINE','VOIDED')),
  CONSTRAINT ck_cul_archive_version_submitted CHECK (status IN ('DRAFT','VOIDED') OR (stone_origin IS NOT NULL AND is_evidence_involved IS NOT NULL AND is_pledged = 1 AND submitted_at IS NOT NULL)),
  CONSTRAINT ck_cul_archive_version_rejected CHECK (status <> 'REJECTED' OR reject_reason IS NOT NULL),
  CONSTRAINT ck_cul_archive_version_offline CHECK (status <> 'OFFLINE' OR (offline_reason IS NOT NULL AND offline_at IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文化档案版本';

-- 4.18 cul_archive_pattern 档案石品花纹
CREATE TABLE cul_archive_pattern (
  id                 BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  archive_version_id BIGINT      NOT NULL COMMENT '所属档案版本',
  sort_no            TINYINT     NOT NULL COMMENT '顺序',
  name               VARCHAR(50) NOT NULL COMMENT '石品花纹名称',
  knowledge_entry_id BIGINT      NULL     COMMENT '关联的石品花纹条目；自行填写为 NULL',
  created_at         DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at         DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_cul_archive_pattern_archive_version_id_name (archive_version_id, name),
  KEY idx_cul_archive_pattern_name (name),
  KEY idx_cul_archive_pattern_knowledge_entry_id (knowledge_entry_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='档案石品花纹';

-- 4.19 cul_archive_reference 档案参考依据
CREATE TABLE cul_archive_reference (
  id                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  archive_version_id BIGINT       NOT NULL COMMENT '所属档案版本',
  sort_no            TINYINT      NOT NULL COMMENT '序号 1–10',
  content            VARCHAR(200) NOT NULL COMMENT '依据内容 ≤ 200 字',
  image_file_ids     JSON         NULL     COMMENT '依据图片 ID 数组（私有）',
  created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_cul_archive_reference_archive_version_id_sort_no (archive_version_id, sort_no),
  CONSTRAINT ck_cul_archive_reference_sort_no CHECK (sort_no BETWEEN 1 AND 10)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='档案参考依据';

-- 4.20 cul_knowledge_entry 通用知识条目（头，软删除仅草稿）
CREATE TABLE cul_knowledge_entry (
  id                    BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  category              VARCHAR(32) NULL     COMMENT '当前分类，见 5.5',
  title                 VARCHAR(50) NULL     COMMENT '当前标题',
  alive_title           VARCHAR(50) GENERATED ALWAYS AS (CASE WHEN deleted_at IS NULL THEN title END) STORED COMMENT '生成列：未删除条目的标题（分类内唯一）',
  status                VARCHAR(32) NOT NULL DEFAULT 'DRAFT' COMMENT '条目状态，见 5.5',
  published_revision_id BIGINT      NULL     COMMENT '当前发布修订',
  draft_revision_id     BIGINT      NULL     COMMENT '草稿 / 修订稿',
  deleted_at            DATETIME    NULL     COMMENT '软删除时间（仅草稿）',
  created_at            DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at            DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_cul_knowledge_entry_category_alive_title (category, alive_title),
  KEY idx_cul_knowledge_entry_status_category (status, category),
  KEY idx_cul_knowledge_entry_published_revision_id (published_revision_id),
  KEY idx_cul_knowledge_entry_draft_revision_id (draft_revision_id),
  CONSTRAINT ck_cul_knowledge_entry_status CHECK (status IN ('DRAFT','PUBLISHED','OFFLINE')),
  CONSTRAINT ck_cul_knowledge_entry_category CHECK (category IS NULL OR category IN ('ORIGIN','PIT','STONE_PATTERN','SHAPE','CARVING_THEME','CRAFT','TEA_TRAY_ORNAMENT','CARE','HISTORY')),
  CONSTRAINT ck_cul_knowledge_entry_published CHECK (status = 'DRAFT' OR (published_revision_id IS NOT NULL AND category IS NOT NULL AND title IS NOT NULL)),
  CONSTRAINT ck_cul_knowledge_entry_deleted CHECK (deleted_at IS NULL OR status = 'DRAFT')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='通用知识条目（头）';

-- 4.21 cul_knowledge_revision 知识条目修订
CREATE TABLE cul_knowledge_revision (
  id                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  knowledge_entry_id BIGINT        NOT NULL COMMENT '所属条目',
  revision_no        INT           NOT NULL COMMENT '修订号，从 1 起',
  status             VARCHAR(32)   NOT NULL DEFAULT 'DRAFT' COMMENT '修订状态，见 5.5',
  category           VARCHAR(32)   NULL     COMMENT '分类',
  title              VARCHAR(50)   NULL     COMMENT '标题 2–50 字',
  aliases            JSON          NULL     COMMENT '别名数组 0–10 个',
  body               VARCHAR(5000) NULL     COMMENT '正文 50–5000 字',
  image_file_ids     JSON          NULL     COMMENT '配图 ID 数组 ≤ 9',
  published_at       DATETIME      NULL     COMMENT '发布时刻（更新日期）',
  created_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_cul_knowledge_revision_knowledge_entry_id_revision_no (knowledge_entry_id, revision_no),
  CONSTRAINT ck_cul_knowledge_revision_status CHECK (status IN ('DRAFT','PUBLISHED','SUPERSEDED')),
  CONSTRAINT ck_cul_knowledge_revision_category CHECK (category IS NULL OR category IN ('ORIGIN','PIT','STONE_PATTERN','SHAPE','CARVING_THEME','CRAFT','TEA_TRAY_ORNAMENT','CARE','HISTORY')),
  CONSTRAINT ck_cul_knowledge_revision_published CHECK (status = 'DRAFT' OR (category IS NOT NULL AND title IS NOT NULL AND body IS NOT NULL AND published_at IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='知识条目修订';

-- 4.22 cul_knowledge_source 知识条目出处
CREATE TABLE cul_knowledge_source (
  id                    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  knowledge_revision_id BIGINT       NOT NULL COMMENT '所属修订',
  sort_no               TINYINT      NOT NULL COMMENT '序号 1–10',
  source_type           VARCHAR(32)  NOT NULL COMMENT '出处类型，见 5.5',
  title                 VARCHAR(200) NOT NULL COMMENT '题名',
  author                VARCHAR(100) NULL     COMMENT '作者',
  publisher             VARCHAR(100) NULL     COMMENT '出版方 / 期刊 / 机构',
  publish_year          SMALLINT     NULL     COMMENT '年份',
  url                   VARCHAR(500) NULL     COMMENT '网址',
  accessed_on           DATE         NULL     COMMENT '访问日期',
  created_at            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_cul_knowledge_source_knowledge_revision_id_sort_no (knowledge_revision_id, sort_no),
  CONSTRAINT ck_cul_knowledge_source_source_type CHECK (source_type IN ('BOOK','PAPER','WEBSITE','MUSEUM','OTHER')),
  CONSTRAINT ck_cul_knowledge_source_sort_no CHECK (sort_no BETWEEN 1 AND 10)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='知识条目出处';

-- =====================================================================
-- knowledge（4.23）
-- =====================================================================

-- 4.23 kb_chunk 知识片段与向量
CREATE TABLE kb_chunk (
  id                BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  source_type       VARCHAR(32) NOT NULL COMMENT '来源类型：ARCHIVE / ENTRY',
  source_id         BIGINT      NOT NULL COMMENT '来源对象：cul_archive.id / cul_knowledge_entry.id',
  source_version_id BIGINT      NOT NULL COMMENT '来源版本：cul_archive_version.id / cul_knowledge_revision.id',
  chunk_no          INT         NOT NULL COMMENT '版本内序号',
  content           TEXT        NOT NULL COMMENT '片段文本',
  embedding         MEDIUMBLOB  NULL     COMMENT '向量（float32 小端序列）',
  embedding_model   VARCHAR(64) NULL     COMMENT '向量模型名',
  embedding_dim     SMALLINT    NULL     COMMENT '向量维度',
  embedding_status  VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '向量状态，见 5.6',
  created_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_kb_chunk_source_type_source_version_id_chunk_no (source_type, source_version_id, chunk_no),
  KEY idx_kb_chunk_source_type_source_id (source_type, source_id),
  KEY idx_kb_chunk_embedding_status_updated_at (embedding_status, updated_at),
  CONSTRAINT ck_kb_chunk_source_type CHECK (source_type IN ('ARCHIVE','ENTRY')),
  CONSTRAINT ck_kb_chunk_embedding_status CHECK (embedding_status IN ('PENDING','READY','FAILED')),
  CONSTRAINT ck_kb_chunk_ready CHECK (embedding_status <> 'READY' OR (embedding IS NOT NULL AND embedding_model IS NOT NULL AND embedding_dim IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='知识片段与向量';

-- =====================================================================
-- guide（4.24～4.28）
-- =====================================================================

-- 4.24 gd_session 导购会话（保留 90 天）
CREATE TABLE gd_session (
  id                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  owner_type         VARCHAR(32)  NOT NULL COMMENT '归属类型：BUYER / GUEST',
  buyer_id           BIGINT       NULL     COMMENT '所属买家',
  guest_key          CHAR(64)     NULL     COMMENT '游客键 SHA-256 摘要',
  claimed_at         DATETIME     NULL     COMMENT '游客会话归入账号的时刻',
  context_type       VARCHAR(32)  NULL     COMMENT '当前上下文类型，见 5.6',
  context_ref        VARCHAR(32)  NULL     COMMENT '上下文标识（ID 字符串或订单号）',
  context_name       VARCHAR(100) NULL     COMMENT '上下文名称快照',
  mode               VARCHAR(32)  NOT NULL DEFAULT 'AI' COMMENT '会话模式：AI / HUMAN',
  cs_conversation_id BIGINT       NULL     COMMENT '转人工后关联的客服会话',
  last_active_at     DATETIME     NOT NULL COMMENT '最后一条消息的时刻',
  streaming_answer_id BIGINT      NULL     COMMENT '正在生成的回答 ID（每会话同时只允许 1 个流；条件更新占位，结束或超时清空）',
  recommend_followup_count TINYINT NOT NULL DEFAULT 0 COMMENT '送礼推荐已追问轮数（≤ 2，REQ-019 规则 2；推荐完成后清零）',
  created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_gd_session_buyer_id_last_active_at (buyer_id, last_active_at),
  KEY idx_gd_session_guest_key (guest_key),
  KEY idx_gd_session_last_active_at (last_active_at),
  KEY idx_gd_session_cs_conversation_id (cs_conversation_id),
  CONSTRAINT ck_gd_session_owner_type CHECK (owner_type IN ('BUYER','GUEST')),
  CONSTRAINT ck_gd_session_owner CHECK ((owner_type = 'BUYER' AND buyer_id IS NOT NULL) OR (owner_type = 'GUEST' AND guest_key IS NOT NULL)),
  CONSTRAINT ck_gd_session_context_type CHECK (context_type IS NULL OR context_type IN ('PRODUCT','SHOP','ORDER','KNOWLEDGE_ENTRY')),
  CONSTRAINT ck_gd_session_context CHECK ((context_type IS NULL AND context_ref IS NULL) OR (context_type IS NOT NULL AND context_ref IS NOT NULL)),
  CONSTRAINT ck_gd_session_mode CHECK (mode IN ('AI','HUMAN')),
  CONSTRAINT ck_gd_session_followup CHECK (recommend_followup_count BETWEEN 0 AND 2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导购会话';

-- 4.25 gd_message 导购消息（提问 / 回答 / 分隔提示；回答行即留痕）
CREATE TABLE gd_message (
  id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  session_id     BIGINT       NOT NULL COMMENT '所属会话',
  role           VARCHAR(32)  NOT NULL COMMENT '角色：USER / ASSISTANT / DIVIDER',
  question_id    BIGINT       NULL     COMMENT '回答对应的提问 ID',
  client_msg_id  CHAR(36)     NULL     COMMENT '提问的客户端消息 ID（会话内唯一）',
  content        TEXT         NOT NULL COMMENT '提问 / 回答正文 / 分隔提示文字',
  divider_type   VARCHAR(32)  NULL     COMMENT '分隔提示类型（api/guide.md）',
  intent         VARCHAR(32)  NULL     COMMENT '意图，见 5.6（记在回答行）',
  boundary_type  VARCHAR(32)  NULL     COMMENT '边界类子编码（api/guide.md 6.6）',
  context_type   VARCHAR(32)  NULL     COMMENT '发送时上下文类型快照',
  context_ref    VARCHAR(32)  NULL     COMMENT '发送时上下文标识快照',
  context_name   VARCHAR(100) NULL     COMMENT '发送时上下文名称快照',
  cards          JSON         NULL     COMMENT '卡片（对象 ID 与展示时快照）',
  actions        JSON         NULL     COMMENT '动作按钮',
  status         VARCHAR(32)  NULL     COMMENT '回答状态，见 5.6',
  error_code     INT          NULL     COMMENT '失败错误码',
  order_shop_ids JSON         NULL     COMMENT '调用过订单 / 售后数据的店铺 ID 数组',
  model_name     VARCHAR(64)  NULL     COMMENT '生成模型名',
  model_version  VARCHAR(64)  NULL     COMMENT '模型版本',
  gen_params     JSON         NULL     COMMENT '生成参数',
  prompt_version VARCHAR(32)  NULL     COMMENT '提示词版本',
  latency_ms     INT          NULL     COMMENT '耗时（毫秒）',
  is_source_fallback TINYINT(1) NOT NULL DEFAULT 0 COMMENT '来源为兜底附加（模型未引用，只附得分最高的 1～2 条；评测与抽检按未引用统计）',
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_gd_message_session_id_id (session_id, id),
  UNIQUE KEY uk_gd_message_session_id_client_msg_id (session_id, client_msg_id),
  KEY idx_gd_message_question_id (question_id),
  KEY idx_gd_message_role_created_at (role, created_at),
  KEY idx_gd_message_status_created_at (status, created_at),
  CONSTRAINT ck_gd_message_role CHECK (role IN ('USER','ASSISTANT','DIVIDER')),
  CONSTRAINT ck_gd_message_status CHECK (status IS NULL OR status IN ('STREAMING','COMPLETED','STOPPED','FAILED')),
  CONSTRAINT ck_gd_message_intent CHECK (intent IS NULL OR intent IN ('PRODUCT_INQUIRY','CULTURE','RECOMMEND','ORDER_QUERY','TRANSFER','BOUNDARY','OUT_OF_SCOPE')),
  CONSTRAINT ck_gd_message_context_type CHECK (context_type IS NULL OR context_type IN ('PRODUCT','SHOP','ORDER','KNOWLEDGE_ENTRY')),
  CONSTRAINT ck_gd_message_divider_type CHECK (divider_type IS NULL OR divider_type IN ('CONTEXT_SWITCHED','CONTEXT_REMOVED','TRANSFERRED','RETURNED_TO_AI')),
  CONSTRAINT ck_gd_message_boundary_type CHECK (boundary_type IS NULL OR boundary_type IN ('PRICE_CHANGE','APPRAISAL','INVESTMENT','ANTIQUE','PRIVACY','IMPROPER_GIFT','INJECTION','ABUSE','NON_CHINESE')),
  CONSTRAINT ck_gd_message_answer CHECK ((role = 'ASSISTANT' AND status IS NOT NULL) OR (role <> 'ASSISTANT' AND status IS NULL)),
  CONSTRAINT ck_gd_message_divider CHECK (role <> 'DIVIDER' OR divider_type IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导购消息';

-- 4.26 gd_message_source 回答引用来源（只追加）
CREATE TABLE gd_message_source (
  id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  message_id        BIGINT       NOT NULL COMMENT '回答 ID',
  sort_no           TINYINT      NOT NULL COMMENT '来源序号',
  source_type       VARCHAR(32)  NOT NULL COMMENT '来源类型：ARCHIVE / ENTRY',
  source_id         BIGINT       NOT NULL COMMENT '来源对象 ID',
  source_version_id BIGINT       NOT NULL COMMENT '引用时的版本 ID',
  title_snapshot    VARCHAR(100) NOT NULL COMMENT '回答时的来源标题',
  created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_gd_message_source_message_id_sort_no (message_id, sort_no),
  KEY idx_gd_message_source_source_type_source_id (source_type, source_id),
  CONSTRAINT ck_gd_message_source_source_type CHECK (source_type IN ('ARCHIVE','ENTRY'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='回答引用来源';

-- 4.27 gd_feedback 导购回答反馈（每条回答一份）
CREATE TABLE gd_feedback (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  message_id   BIGINT       NOT NULL COMMENT '回答 ID',
  rating       VARCHAR(32)  NOT NULL COMMENT '评价：USEFUL / USELESS',
  reason       VARCHAR(32)  NULL     COMMENT '没用的原因，见 5.6',
  comment      VARCHAR(200) NULL     COMMENT '补充说明 ≤ 200 字',
  audit_result VARCHAR(32)  NULL     COMMENT '抽检处理结果，见 5.6；NULL = 未处理',
  audit_note   VARCHAR(200) NULL     COMMENT '处理说明 ≤ 200 字',
  audit_ops_id BIGINT       NULL     COMMENT '处理人（运营账号）',
  audited_at   DATETIME     NULL     COMMENT '处理时刻',
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间（反馈时间）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_gd_feedback_message_id (message_id),
  KEY idx_gd_feedback_updated_at (updated_at),
  KEY idx_gd_feedback_audit_result (audit_result),
  CONSTRAINT ck_gd_feedback_rating CHECK (rating IN ('USEFUL','USELESS')),
  CONSTRAINT ck_gd_feedback_reason CHECK (reason IS NULL OR (rating = 'USELESS' AND reason IN ('INACCURATE','NOT_ANSWERED','UNTRUSTED_SOURCE','OTHER'))),
  CONSTRAINT ck_gd_feedback_audit_result CHECK (audit_result IS NULL OR audit_result IN ('VERIFIED','KB_FIXED','OTHER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导购回答反馈';

-- 4.28 gd_llm_call 大模型调用记录（只追加；成本台账）
CREATE TABLE gd_llm_call (
  id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  message_id    BIGINT        NULL     COMMENT '所属回答；向量生成为 NULL',
  purpose       VARCHAR(32)   NOT NULL COMMENT '用途：INTENT / ANSWER / EMBEDDING',
  model_name    VARCHAR(64)   NOT NULL COMMENT '模型名',
  input_tokens  INT           NOT NULL DEFAULT 0 COMMENT '输入 tokens',
  output_tokens INT           NOT NULL DEFAULT 0 COMMENT '输出 tokens',
  cost_amount   DECIMAL(12,6) NOT NULL DEFAULT 0 COMMENT '费用（元，6 位小数）',
  latency_ms    INT           NULL     COMMENT '调用耗时（毫秒）',
  is_success    TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '是否成功',
  error_type    VARCHAR(64)   NULL     COMMENT '失败类型（排障用）',
  created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（调用时刻）',
  PRIMARY KEY (id),
  KEY idx_gd_llm_call_created_at (created_at),
  KEY idx_gd_llm_call_message_id (message_id),
  CONSTRAINT ck_gd_llm_call_purpose CHECK (purpose IN ('INTENT','ANSWER','EMBEDDING')),
  CONSTRAINT ck_gd_llm_call_tokens CHECK (input_tokens >= 0 AND output_tokens >= 0),
  CONSTRAINT ck_gd_llm_call_cost CHECK (cost_amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='大模型调用记录';

-- =====================================================================
-- cs（4.29～4.30）
-- =====================================================================

-- 4.29 cs_conversation 客服会话（买家 + 店铺唯一）
CREATE TABLE cs_conversation (
  id                    BIGINT     NOT NULL AUTO_INCREMENT COMMENT '主键',
  buyer_id              BIGINT     NOT NULL COMMENT '买家',
  shop_id               BIGINT     NOT NULL COMMENT '店铺',
  current_product_id    BIGINT     NULL     COMMENT '当前咨询的商品',
  last_message_at       DATETIME   NULL     COMMENT '最后一条买家 / 商家 / 转人工消息时刻',
  buyer_unread_count    INT        NOT NULL DEFAULT 0 COMMENT '买家未读数',
  merchant_unread_count INT        NOT NULL DEFAULT 0 COMMENT '商家未读数',
  first_unreplied_at    DATETIME   NULL     COMMENT '商家在线时买家首条未回复消息时刻',
  is_busy_tipped        TINYINT(1) NOT NULL DEFAULT 0 COMMENT '本轮是否已提示商家可能正忙',
  created_at            DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at            DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_cs_conversation_buyer_id_shop_id (buyer_id, shop_id),
  KEY idx_cs_conversation_buyer_id_last_message_at (buyer_id, last_message_at),
  KEY idx_cs_conversation_shop_id_last_message_at (shop_id, last_message_at),
  KEY idx_cs_conversation_is_busy_tipped_first_unreplied_at (is_busy_tipped, first_unreplied_at),
  CONSTRAINT ck_cs_conversation_unread CHECK (buyer_unread_count >= 0 AND merchant_unread_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客服会话';

-- 4.30 cs_message 客服消息（保留 180 天）
CREATE TABLE cs_message (
  id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  conversation_id  BIGINT       NOT NULL COMMENT '所属会话',
  sender_type      VARCHAR(32)  NOT NULL COMMENT '发送方：BUYER / MERCHANT / SYSTEM',
  msg_type         VARCHAR(32)  NOT NULL COMMENT '消息类型，见 5.7',
  content          VARCHAR(500) NULL     COMMENT '文字 ≤ 500 字',
  tip_code         VARCHAR(32)  NULL     COMMENT '系统提示编码（api/cs.md 5.4）',
  file_ids         JSON         NULL     COMMENT '图片 ID 数组 ≤ 3（私有）',
  product_id       BIGINT       NULL     COMMENT '商品卡片的商品',
  order_id         BIGINT       NULL     COMMENT '订单卡片的订单',
  ai_transcript    JSON         NULL     COMMENT '转人工 AI 对话记录快照',
  is_leave_message TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否留言',
  read_at          DATETIME     NULL     COMMENT '接收方已读时刻',
  client_msg_id    CHAR(36)     NULL     COMMENT '客户端消息 ID',
  created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（发送时刻）',
  updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_cs_message_conversation_id_id (conversation_id, id),
  UNIQUE KEY uk_cs_message_conversation_id_sender_type_client_msg_id (conversation_id, sender_type, client_msg_id),
  KEY idx_cs_message_conversation_id_is_leave_message_created_at (conversation_id, is_leave_message, created_at),
  KEY idx_cs_message_created_at (created_at),
  CONSTRAINT ck_cs_message_sender_type CHECK (sender_type IN ('BUYER','MERCHANT','SYSTEM')),
  CONSTRAINT ck_cs_message_msg_type CHECK (msg_type IN ('TEXT','IMAGE','PRODUCT_CARD','ORDER_CARD','AI_TRANSCRIPT','TIP')),
  CONSTRAINT ck_cs_message_tip_code CHECK (tip_code IS NULL OR tip_code IN ('MERCHANT_OFFLINE','MERCHANT_BUSY')),
  CONSTRAINT ck_cs_message_body CHECK (
       (msg_type = 'TEXT' AND content IS NOT NULL)
    OR (msg_type = 'TIP' AND tip_code IS NOT NULL)
    OR (msg_type = 'IMAGE' AND file_ids IS NOT NULL)
    OR (msg_type = 'PRODUCT_CARD' AND product_id IS NOT NULL)
    OR (msg_type = 'ORDER_CARD' AND order_id IS NOT NULL)
    OR (msg_type = 'AI_TRANSCRIPT' AND ai_transcript IS NOT NULL)),
  CONSTRAINT ck_cs_message_system CHECK (msg_type <> 'TIP' OR sender_type = 'SYSTEM')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客服消息与留言';

-- =====================================================================
-- cart（4.31）
-- =====================================================================

-- 4.31 cart_item 购物车项
CREATE TABLE cart_item (
  id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  buyer_id    BIGINT        NOT NULL COMMENT '买家',
  sku_id      BIGINT        NOT NULL COMMENT 'SKU',
  quantity    INT           NOT NULL COMMENT '数量 1–99',
  added_price DECIMAL(12,2) NOT NULL COMMENT '加入时单价',
  created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（加入时间）',
  updated_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_cart_item_buyer_id_sku_id (buyer_id, sku_id),
  KEY idx_cart_item_sku_id (sku_id),
  CONSTRAINT ck_cart_item_quantity CHECK (quantity BETWEEN 1 AND 99),
  CONSTRAINT ck_cart_item_added_price CHECK (added_price > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='购物车项';

-- =====================================================================
-- trade（4.32～4.34）
-- =====================================================================

-- 4.32 trd_checkout 确认订单会话（防重复提交令牌）
CREATE TABLE trd_checkout (
  id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  token        CHAR(43)    NOT NULL COMMENT '确认订单令牌（base64url）',
  buyer_id     BIGINT      NOT NULL COMMENT '买家',
  source       VARCHAR(32) NOT NULL COMMENT '来源：BUY_NOW / CART',
  items        JSON        NOT NULL COMMENT '进入确认页时的商品与价格快照',
  expires_at   DATETIME    NOT NULL COMMENT '令牌有效期截止 = 创建时刻 + P-01',
  status       VARCHAR(32) NOT NULL DEFAULT 'OPEN' COMMENT '状态：OPEN / SUBMITTED',
  submitted_at DATETIME    NULL     COMMENT '提交成功时刻',
  created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_trd_checkout_token (token),
  KEY idx_trd_checkout_buyer_id (buyer_id),
  CONSTRAINT ck_trd_checkout_source CHECK (source IN ('BUY_NOW','CART')),
  CONSTRAINT ck_trd_checkout_status CHECK (status IN ('OPEN','SUBMITTED')),
  CONSTRAINT ck_trd_checkout_submitted CHECK (status <> 'SUBMITTED' OR submitted_at IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='确认订单会话';

-- 4.33 trd_order 订单（交易聚合锁）
CREATE TABLE trd_order (
  id                     BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_no               VARCHAR(20)   NOT NULL COMMENT '订单号（16 位）',
  buyer_id               BIGINT        NOT NULL COMMENT '买家',
  shop_id                BIGINT        NOT NULL COMMENT '店铺',
  checkout_id            BIGINT        NOT NULL COMMENT '来源确认订单会话',
  status                 VARCHAR(32)   NOT NULL DEFAULT 'PENDING_PAYMENT' COMMENT '订单状态，见 5.9',
  goods_amount           DECIMAL(12,2) NOT NULL COMMENT '商品金额',
  freight_amount         DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '运费（首期 0）',
  paid_amount            DECIMAL(12,2) NOT NULL COMMENT '应付 / 实付金额',
  receiver_name          VARCHAR(20)   NOT NULL COMMENT '地址快照：收货人',
  receiver_phone         CHAR(11)      NOT NULL COMMENT '地址快照：手机号',
  receiver_province      VARCHAR(30)   NOT NULL COMMENT '地址快照：省',
  receiver_city          VARCHAR(30)   NOT NULL COMMENT '地址快照：市',
  receiver_district      VARCHAR(30)   NOT NULL COMMENT '地址快照：区县',
  receiver_detail        VARCHAR(100)  NOT NULL COMMENT '地址快照：详细地址',
  buyer_remark           VARCHAR(200)  NULL     COMMENT '买家留言',
  pay_deadline           DATETIME      NOT NULL COMMENT '支付截止 = 提交时刻 + P-01',
  is_pay_reminded        TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '是否已发剩余 5 分钟提醒',
  paid_at                DATETIME      NULL     COMMENT '支付成功时刻',
  payment_id             BIGINT        NULL     COMMENT '付清本订单的支付单',
  commission_rate        DECIMAL(5,2)  NULL     COMMENT '佣金比例快照（%）',
  shipped_at             DATETIME      NULL     COMMENT '发货时刻',
  auto_confirm_at        DATETIME      NULL     COMMENT '自动确认截止 = 发货 + P-02（含顺延）',
  auto_confirm_paused_at DATETIME      NULL     COMMENT '自动确认暂停起点',
  completed_at           DATETIME      NULL     COMMENT '完成时刻',
  complete_method        VARCHAR(32)   NULL     COMMENT '完成方式，见 5.9',
  aftersale_deadline     DATETIME      NULL     COMMENT '售后截止 = 完成 + P-03（= 冻结期满）',
  cancelled_at           DATETIME      NULL     COMMENT '取消时刻',
  cancel_reason          VARCHAR(32)   NULL     COMMENT '取消原因，见 5.9',
  closed_at              DATETIME      NULL     COMMENT '关闭时刻',
  created_at             DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（下单时间）',
  updated_at             DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_trd_order_order_no (order_no),
  KEY idx_trd_order_buyer_id_status_created_at (buyer_id, status, created_at),
  KEY idx_trd_order_shop_id_status_created_at (shop_id, status, created_at),
  KEY idx_trd_order_status_pay_deadline (status, pay_deadline),
  KEY idx_trd_order_status_auto_confirm_at (status, auto_confirm_at),
  KEY idx_trd_order_checkout_id (checkout_id),
  KEY idx_trd_order_payment_id (payment_id),
  KEY idx_trd_order_created_at (created_at),
  CONSTRAINT ck_trd_order_status CHECK (status IN ('PENDING_PAYMENT','PENDING_SHIPMENT','SHIPPED','COMPLETED','CANCELLED','CLOSED')),
  CONSTRAINT ck_trd_order_complete_method CHECK (complete_method IS NULL OR complete_method IN ('BUYER_CONFIRMED','AUTO_CONFIRMED')),
  CONSTRAINT ck_trd_order_cancel_reason CHECK (
       (status = 'CANCELLED' AND cancelled_at IS NOT NULL AND cancel_reason IN ('BUYER_NOT_WANTED','BUYER_WRONG_INFO','BUYER_OTHER','SYSTEM_PAY_TIMEOUT','SYSTEM_PRODUCT_VIOLATION','SYSTEM_SHOP_FROZEN'))
    OR (status <> 'CANCELLED' AND cancel_reason IS NULL)),
  CONSTRAINT ck_trd_order_amounts CHECK (goods_amount > 0 AND freight_amount >= 0 AND paid_amount = goods_amount + freight_amount),
  CONSTRAINT ck_trd_order_commission_rate CHECK (commission_rate IS NULL OR commission_rate BETWEEN 0 AND 30),
  CONSTRAINT ck_trd_order_paid CHECK (status IN ('PENDING_PAYMENT','CANCELLED') OR (paid_at IS NOT NULL AND payment_id IS NOT NULL AND commission_rate IS NOT NULL)),
  CONSTRAINT ck_trd_order_shipped CHECK (status <> 'SHIPPED' OR (shipped_at IS NOT NULL AND auto_confirm_at IS NOT NULL)),
  CONSTRAINT ck_trd_order_completed CHECK (status <> 'COMPLETED' OR (completed_at IS NOT NULL AND complete_method IS NOT NULL AND aftersale_deadline IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单';

-- 4.34 trd_order_item 订单商品快照
CREATE TABLE trd_order_item (
  id                  BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_id            BIGINT        NOT NULL COMMENT '所属订单',
  product_id          BIGINT        NOT NULL COMMENT '商品（历史引用）',
  sku_id              BIGINT        NOT NULL COMMENT 'SKU（历史引用）',
  product_type        VARCHAR(32)   NOT NULL COMMENT '商品类型快照',
  product_name        VARCHAR(60)   NOT NULL COMMENT '商品名称快照',
  main_image_file_id  BIGINT        NOT NULL COMMENT '主图快照',
  spec_text           VARCHAR(50)   NULL     COMMENT '规格文字快照',
  attrs_snapshot      JSON          NOT NULL COMMENT '类目与类目属性快照',
  unit_price          DECIMAL(12,2) NOT NULL COMMENT '成交单价',
  quantity            INT           NOT NULL COMMENT '购买件数',
  item_amount         DECIMAL(12,2) NOT NULL COMMENT '商品实付 = 单价 × 件数',
  is_seven_day_return TINYINT(1)    NOT NULL COMMENT '七天无理由属性快照',
  unique_confirm_text VARCHAR(50)   NULL     COMMENT '孤品七天无理由确认文案',
  unique_confirmed_at DATETIME      NULL     COMMENT '孤品确认时刻',
  refunded_amount     DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '已退款金额',
  refunded_qty        INT           NOT NULL DEFAULT 0 COMMENT '已退款件数（只计发货前退款）',
  created_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_trd_order_item_order_id (order_id),
  KEY idx_trd_order_item_product_id (product_id),
  KEY idx_trd_order_item_sku_id (sku_id),
  CONSTRAINT ck_trd_order_item_product_type CHECK (product_type IN ('UNIQUE','STANDARD')),
  CONSTRAINT ck_trd_order_item_amounts CHECK (unit_price > 0 AND quantity BETWEEN 1 AND 99 AND item_amount = unit_price * quantity
    AND refunded_amount >= 0 AND refunded_amount <= item_amount AND refunded_qty >= 0 AND refunded_qty <= quantity),
  CONSTRAINT ck_trd_order_item_unique_qty CHECK (product_type <> 'UNIQUE' OR quantity = 1),
  CONSTRAINT ck_trd_order_item_unique_confirm CHECK (product_type <> 'UNIQUE' OR (unique_confirm_text IS NOT NULL AND unique_confirmed_at IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单商品快照';

-- =====================================================================
-- payment（4.35～4.39）
-- =====================================================================

-- 4.35 pay_payment 支付单
CREATE TABLE pay_payment (
  id               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  pay_no           VARCHAR(20)   NOT NULL COMMENT '支付单号 ZF…',
  buyer_id         BIGINT        NOT NULL COMMENT '买家',
  channel          VARCHAR(32)   NOT NULL COMMENT '支付渠道，见 5.10',
  amount           DECIMAL(12,2) NOT NULL COMMENT '应付金额',
  status           VARCHAR(32)   NOT NULL DEFAULT 'PENDING' COMMENT '支付单状态，见 5.10',
  channel_trade_no VARCHAR(64)   NULL     COMMENT '渠道交易号',
  paid_at          DATETIME      NULL     COMMENT '支付成功时刻',
  invalid_at       DATETIME      NULL     COMMENT '失效时刻',
  next_query_at    DATETIME      NULL     COMMENT '沙箱补查下次时刻（发起后 30 秒起，退避 30/60/120/240 秒；完成或失效后置 NULL）',
  created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（发起支付时刻）',
  updated_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_pay_payment_pay_no (pay_no),
  KEY idx_pay_payment_buyer_id (buyer_id),
  KEY idx_pay_payment_status_next_query_at (status, next_query_at),
  CONSTRAINT ck_pay_payment_channel CHECK (channel IN ('MOCK','ALIPAY_SANDBOX')),
  CONSTRAINT ck_pay_payment_status CHECK (status IN ('PENDING','PAID','FAILED','INVALID')),
  CONSTRAINT ck_pay_payment_amount CHECK (amount > 0),
  CONSTRAINT ck_pay_payment_paid CHECK (status <> 'PAID' OR (paid_at IS NOT NULL AND channel_trade_no IS NOT NULL)),
  CONSTRAINT ck_pay_payment_invalid CHECK (status <> 'INVALID' OR invalid_at IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='支付单';

-- 4.36 pay_payment_order 支付单关联订单
CREATE TABLE pay_payment_order (
  id         BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  payment_id BIGINT        NOT NULL COMMENT '支付单',
  order_id   BIGINT        NOT NULL COMMENT '订单',
  amount     DECIMAL(12,2) NOT NULL COMMENT '该订单应付金额（快照）',
  created_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_pay_payment_order_payment_id_order_id (payment_id, order_id),
  KEY idx_pay_payment_order_order_id (order_id),
  CONSTRAINT ck_pay_payment_order_amount CHECK (amount > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='支付单关联订单';

-- 4.37 pay_notify 支付通知与到账流水（只追加）
CREATE TABLE pay_notify (
  id               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  channel          VARCHAR(32)   NOT NULL COMMENT '支付渠道',
  channel_trade_no VARCHAR(64)   NOT NULL COMMENT '渠道交易号',
  pay_no           VARCHAR(20)   NOT NULL COMMENT '通知中的商户订单号（原文）',
  payment_id       BIGINT        NULL     COMMENT '解析到的支付单',
  amount           DECIMAL(12,2) NOT NULL COMMENT '到账金额',
  channel_paid_at  DATETIME      NULL     COMMENT '渠道给出的支付时刻',
  handle_result    VARCHAR(32)   NOT NULL COMMENT '处理结果，见 5.10',
  payload          JSON          NULL     COMMENT '验签后的通知参数（去掉签名）',
  created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（收到时刻）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_pay_notify_channel_channel_trade_no (channel, channel_trade_no),
  KEY idx_pay_notify_payment_id (payment_id),
  CONSTRAINT ck_pay_notify_channel CHECK (channel IN ('MOCK','ALIPAY_SANDBOX')),
  CONSTRAINT ck_pay_notify_handle_result CHECK (handle_result IN ('APPLIED','RETURN_BACK')),
  CONSTRAINT ck_pay_notify_amount CHECK (amount > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='支付通知与到账流水';

-- 4.38 pay_return_back 异常款项退回单
CREATE TABLE pay_return_back (
  id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  return_no   VARCHAR(20)   NOT NULL COMMENT '退回单号 TH…',
  payment_id  BIGINT        NOT NULL COMMENT '原支付单',
  notify_id   BIGINT        NOT NULL COMMENT '引起退回的到账通知',
  reason      VARCHAR(32)   NOT NULL COMMENT '退回原因，见 5.10',
  amount      DECIMAL(12,2) NOT NULL COMMENT '退回金额（到账全额）',
  status      VARCHAR(32)   NOT NULL DEFAULT 'RETURNING' COMMENT '状态，见 5.10',
  returned_at DATETIME      NULL     COMMENT '退回成功时刻',
  created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_pay_return_back_return_no (return_no),
  UNIQUE KEY uk_pay_return_back_notify_id (notify_id),
  KEY idx_pay_return_back_payment_id (payment_id),
  KEY idx_pay_return_back_status_updated_at (status, updated_at),
  CONSTRAINT ck_pay_return_back_reason CHECK (reason IN ('ORDER_CANCELLED','PAYMENT_INVALID','DUPLICATE_PAYMENT','AMOUNT_MISMATCH')),
  CONSTRAINT ck_pay_return_back_status CHECK (status IN ('RETURNING','RETURNED','FAILED')),
  CONSTRAINT ck_pay_return_back_amount CHECK (amount > 0),
  CONSTRAINT ck_pay_return_back_returned CHECK (status <> 'RETURNED' OR returned_at IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='异常款项退回单';

-- 4.39 pay_refund 原路退款请求（每次发起一行）
CREATE TABLE pay_refund (
  id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  biz_type          VARCHAR(32)   NOT NULL COMMENT '业务类型：AFTERSALE / RETURN_BACK',
  biz_id            BIGINT        NOT NULL COMMENT '售后单 ID / 退回单 ID',
  attempt_no        INT           NOT NULL COMMENT '同一单据第几次发起，从 1 起',
  payment_id        BIGINT        NOT NULL COMMENT '原支付单',
  channel           VARCHAR(32)   NOT NULL COMMENT '退款渠道（原支付渠道快照）',
  amount            DECIMAL(12,2) NOT NULL COMMENT '退款金额',
  status            VARCHAR(32)   NOT NULL DEFAULT 'PROCESSING' COMMENT '请求状态，见 5.10',
  channel_refund_no VARCHAR(20)   NOT NULL COMMENT '退款请求号 / 渠道退款单号 TK…：插入时生成，同一单据重试沿用首次的号，渠道按此幂等',
  failure_reason    VARCHAR(255)  NULL     COMMENT '失败原因',
  initiator_type    VARCHAR(32)   NOT NULL COMMENT '发起方：SYSTEM / OPS',
  initiator_ops_id  BIGINT        NULL     COMMENT '重新发起的运营账号',
  next_check_at     DATETIME      NULL     COMMENT '补偿检查时刻',
  completed_at      DATETIME      NULL     COMMENT '成功或失败时刻',
  created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（发起时刻）',
  updated_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_pay_refund_biz_type_biz_id_attempt_no (biz_type, biz_id, attempt_no),
  KEY idx_pay_refund_payment_id (payment_id),
  KEY idx_pay_refund_status_next_check_at (status, next_check_at),
  KEY idx_pay_refund_channel_refund_no (channel_refund_no),
  CONSTRAINT ck_pay_refund_biz_type CHECK (biz_type IN ('AFTERSALE','RETURN_BACK')),
  CONSTRAINT ck_pay_refund_channel CHECK (channel IN ('MOCK','ALIPAY_SANDBOX')),
  CONSTRAINT ck_pay_refund_status CHECK (status IN ('PROCESSING','SUCCEEDED','FAILED')),
  CONSTRAINT ck_pay_refund_initiator_type CHECK (initiator_type IN ('SYSTEM','OPS')),
  CONSTRAINT ck_pay_refund_amount CHECK (amount > 0),
  CONSTRAINT ck_pay_refund_attempt_no CHECK (attempt_no >= 1),
  CONSTRAINT ck_pay_refund_ops CHECK (initiator_type <> 'OPS' OR initiator_ops_id IS NOT NULL),
  CONSTRAINT ck_pay_refund_succeeded CHECK (status <> 'SUCCEEDED' OR completed_at IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='原路退款请求';

-- =====================================================================
-- fulfillment（4.40～4.41）
-- =====================================================================

-- 4.40 ful_shipment 发货记录（一个订单一个运单）
CREATE TABLE ful_shipment (
  id                   BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  order_id             BIGINT      NOT NULL COMMENT '订单',
  express_company      VARCHAR(32) NOT NULL COMMENT '快递公司编码，见 5.1',
  express_company_name VARCHAR(20) NULL     COMMENT '选其他时的名称',
  tracking_no          VARCHAR(30) NOT NULL COMMENT '运单号',
  trace_batch          INT         NOT NULL DEFAULT 1 COMMENT '当前轨迹批次',
  last_modified_at     DATETIME    NULL     COMMENT '最近一次修改物流时刻',
  created_at           DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（首次发货时刻）',
  updated_at           DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_ful_shipment_order_id (order_id),
  CONSTRAINT ck_ful_shipment_express_company CHECK (express_company IN ('SF','JD','EMS','ZTO','YTO','YUNDA','STO','JT','OTHER')),
  CONSTRAINT ck_ful_shipment_other_name CHECK (express_company <> 'OTHER' OR express_company_name IS NOT NULL),
  CONSTRAINT ck_ful_shipment_trace_batch CHECK (trace_batch >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='发货记录';

-- 4.41 ful_trace 物流轨迹节点（只追加）
CREATE TABLE ful_trace (
  id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  shipment_id BIGINT       NOT NULL COMMENT '发货记录',
  batch_no    INT          NOT NULL COMMENT '轨迹批次',
  node        VARCHAR(32)  NOT NULL COMMENT '节点编码，见 5.11',
  description VARCHAR(100) NOT NULL COMMENT '节点描述',
  occurred_at DATETIME     NOT NULL COMMENT '节点时刻（模拟时为计划时刻）',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_ful_trace_shipment_id_batch_no_node (shipment_id, batch_no, node),
  CONSTRAINT ck_ful_trace_node CHECK (node IN ('COLLECTED','IN_TRANSIT','ARRIVED_CITY','DELIVERING','SIGNED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='物流轨迹节点';

-- =====================================================================
-- aftersale（4.42）
-- =====================================================================

-- 4.42 as_aftersale 售后单
CREATE TABLE as_aftersale (
  id                          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  aftersale_no                VARCHAR(20)   NOT NULL COMMENT '售后单号 SH…',
  order_id                    BIGINT        NOT NULL COMMENT '订单',
  order_item_id               BIGINT        NOT NULL COMMENT '订单商品',
  buyer_id                    BIGINT        NOT NULL COMMENT '买家（订单冗余）',
  shop_id                     BIGINT        NOT NULL COMMENT '店铺（订单冗余）',
  aftersale_type              VARCHAR(32)   NOT NULL COMMENT '售后类型，见 5.12',
  reason                      VARCHAR(32)   NOT NULL COMMENT '售后原因，见 5.12',
  is_before_shipment          TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '是否发货前退款（受理时订单为待发货）',
  refund_qty                  INT           NULL     COMMENT '退款件数（发货前退款必填）',
  refund_amount               DECIMAL(12,2) NOT NULL COMMENT '申请退款金额',
  description                 VARCHAR(500)  NULL     COMMENT '说明 ≤ 500 字',
  evidence_file_ids           JSON          NULL     COMMENT '凭证图片 ID 数组 ≤ 6',
  status                      VARCHAR(32)   NOT NULL DEFAULT 'PENDING_MERCHANT' COMMENT '售后状态，见 5.12',
  active_order_item_id        BIGINT GENERATED ALWAYS AS (CASE WHEN status IN ('PENDING_MERCHANT','PENDING_RETURN','PENDING_RECEIPT','REFUNDING','REFUND_FAILED') THEN order_item_id END) STORED COMMENT '生成列：进行中售后的订单商品（唯一）',
  handle_deadline             DATETIME      NOT NULL COMMENT '商家处理截止 = 提交 + P-04',
  is_handle_reminded          TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '是否已发截止前 12 小时提醒',
  agreed_at                   DATETIME      NULL     COMMENT '同意时刻',
  return_deadline             DATETIME      NULL     COMMENT '买家寄回截止 = 同意 + P-05',
  return_receiver_name        VARCHAR(20)   NULL     COMMENT '退货地址快照：收货人',
  return_receiver_phone       CHAR(11)      NULL     COMMENT '退货地址快照：手机号',
  return_province             VARCHAR(30)   NULL     COMMENT '退货地址快照：省',
  return_city                 VARCHAR(30)   NULL     COMMENT '退货地址快照：市',
  return_district             VARCHAR(30)   NULL     COMMENT '退货地址快照：区县',
  return_detail               VARCHAR(100)  NULL     COMMENT '退货地址快照：详细地址',
  return_express_company      VARCHAR(32)   NULL     COMMENT '退货快递公司编码',
  return_express_company_name VARCHAR(20)   NULL     COMMENT '退货快递选其他时的名称',
  return_tracking_no          VARCHAR(30)   NULL     COMMENT '退货运单号',
  return_shipped_at           DATETIME      NULL     COMMENT '填写退货物流时刻',
  receive_deadline            DATETIME      NULL     COMMENT '商家收货截止 = 寄回 + P-06',
  received_at                 DATETIME      NULL     COMMENT '确认收到退货时刻',
  reject_type                 VARCHAR(32)   NULL     COMMENT '拒绝类型，见 5.12',
  reject_reason               VARCHAR(500)  NULL     COMMENT '拒绝理由',
  reject_evidence_file_ids    JSON          NULL     COMMENT '拒绝 / 验货凭证',
  rejected_at                 DATETIME      NULL     COMMENT '拒绝时刻',
  original_aftersale_id       BIGINT        NULL     COMMENT '重新申请时的原售后单',
  cancelled_at                DATETIME      NULL     COMMENT '撤销时刻',
  closed_at                   DATETIME      NULL     COMMENT '超时关闭时刻',
  refunded_at                 DATETIME      NULL     COMMENT '退款成功时刻',
  created_at                  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（申请时刻）',
  updated_at                  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_as_aftersale_aftersale_no (aftersale_no),
  UNIQUE KEY uk_as_aftersale_active_order_item_id (active_order_item_id),
  KEY idx_as_aftersale_order_item_id (order_item_id),
  KEY idx_as_aftersale_order_id_status (order_id, status),
  KEY idx_as_aftersale_buyer_id_created_at (buyer_id, created_at),
  KEY idx_as_aftersale_shop_id_status_created_at (shop_id, status, created_at),
  KEY idx_as_aftersale_status_handle_deadline (status, handle_deadline),
  KEY idx_as_aftersale_status_return_deadline (status, return_deadline),
  KEY idx_as_aftersale_status_receive_deadline (status, receive_deadline),
  KEY idx_as_aftersale_original_aftersale_id (original_aftersale_id),
  CONSTRAINT ck_as_aftersale_type CHECK (aftersale_type IN ('REFUND_ONLY','RETURN_REFUND')),
  CONSTRAINT ck_as_aftersale_reason CHECK (reason IN ('SEVEN_DAYS','NOT_AS_DESCRIBED','DAMAGED','MISSING_OR_WRONG','NOT_RECEIVED','OTHER')),
  CONSTRAINT ck_as_aftersale_status CHECK (status IN ('PENDING_MERCHANT','PENDING_RETURN','PENDING_RECEIPT','REFUNDING','REFUND_FAILED','REFUNDED','CANCELLED','CLOSED','REJECTED')),
  CONSTRAINT ck_as_aftersale_return_express_company CHECK (return_express_company IS NULL OR return_express_company IN ('SF','JD','EMS','ZTO','YTO','YUNDA','STO','JT','OTHER')),
  CONSTRAINT ck_as_aftersale_reject_type CHECK (reject_type IS NULL OR reject_type IN ('MERCHANT_REJECT','INSPECTION_FAILED')),
  CONSTRAINT ck_as_aftersale_before_shipment CHECK ((is_before_shipment = 1 AND aftersale_type = 'REFUND_ONLY' AND refund_qty IS NOT NULL AND refund_qty >= 1) OR (is_before_shipment = 0 AND refund_qty IS NULL)),
  CONSTRAINT ck_as_aftersale_refund_amount CHECK (refund_amount > 0),
  CONSTRAINT ck_as_aftersale_pending_return CHECK (status <> 'PENDING_RETURN' OR (return_deadline IS NOT NULL AND return_detail IS NOT NULL)),
  CONSTRAINT ck_as_aftersale_pending_receipt CHECK (status <> 'PENDING_RECEIPT' OR (return_tracking_no IS NOT NULL AND receive_deadline IS NOT NULL)),
  CONSTRAINT ck_as_aftersale_rejected CHECK (status <> 'REJECTED' OR (reject_type IS NOT NULL AND reject_reason IS NOT NULL AND rejected_at IS NOT NULL)),
  CONSTRAINT ck_as_aftersale_return_other CHECK (return_express_company IS NULL OR return_express_company <> 'OTHER' OR return_express_company_name IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='售后单';

-- =====================================================================
-- settlement（4.43～4.45）
-- =====================================================================

-- 4.43 stl_record 结算记录（一个订单一条）
CREATE TABLE stl_record (
  id                         BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  record_no                  VARCHAR(20)   NOT NULL COMMENT '结算记录号 JS…',
  order_id                   BIGINT        NOT NULL COMMENT '订单',
  shop_id                    BIGINT        NOT NULL COMMENT '店铺（订单冗余）',
  paid_amount                DECIMAL(12,2) NOT NULL COMMENT '订单实付快照',
  completion_refunded_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '确认收货时已退款金额',
  settle_base_amount         DECIMAL(12,2) NOT NULL COMMENT '结算基数（当前）',
  commission_rate            DECIMAL(5,2)  NOT NULL COMMENT '佣金比例快照（%）',
  commission_amount          DECIMAL(12,2) NOT NULL COMMENT '佣金',
  merchant_amount            DECIMAL(12,2) NOT NULL COMMENT '商家应得',
  status                     VARCHAR(32)   NOT NULL DEFAULT 'PENDING' COMMENT '结算状态，见 5.13',
  settleable_at              DATETIME      NOT NULL COMMENT '预计可结算时刻 = 订单售后截止',
  made_settleable_at         DATETIME      NULL     COMMENT '实际转可结算时刻',
  batch_id                   BIGINT        NULL     COMMENT '结算批次',
  settled_at                 DATETIME      NULL     COMMENT '结算时刻',
  cancelled_at               DATETIME      NULL     COMMENT '转已取消时刻',
  created_at                 DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（= 订单完成时刻）',
  updated_at                 DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_stl_record_record_no (record_no),
  UNIQUE KEY uk_stl_record_order_id (order_id),
  KEY idx_stl_record_shop_id_status_created_at (shop_id, status, created_at),
  KEY idx_stl_record_status_settleable_at (status, settleable_at),
  KEY idx_stl_record_batch_id (batch_id),
  KEY idx_stl_record_created_at (created_at),
  CONSTRAINT ck_stl_record_status CHECK (status IN ('PENDING','SETTLEABLE','SETTLED','CANCELLED')),
  CONSTRAINT ck_stl_record_rate CHECK (commission_rate BETWEEN 0 AND 30),
  CONSTRAINT ck_stl_record_amounts CHECK (paid_amount > 0
    AND completion_refunded_amount >= 0 AND completion_refunded_amount <= paid_amount
    AND settle_base_amount >= 0 AND settle_base_amount <= paid_amount - completion_refunded_amount
    AND commission_amount >= 0 AND merchant_amount >= 0
    AND commission_amount + merchant_amount = settle_base_amount),
  CONSTRAINT ck_stl_record_settled CHECK (status <> 'SETTLED' OR (batch_id IS NOT NULL AND settled_at IS NOT NULL)),
  CONSTRAINT ck_stl_record_cancelled CHECK (status <> 'CANCELLED' OR (settle_base_amount = 0 AND cancelled_at IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='结算记录';

-- 4.44 stl_adjustment 结算调整明细（只追加）
CREATE TABLE stl_adjustment (
  id                       BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  record_id                BIGINT        NOT NULL COMMENT '结算记录',
  aftersale_id             BIGINT        NOT NULL COMMENT '关联售后单',
  refund_amount            DECIMAL(12,2) NOT NULL COMMENT '退款金额',
  before_base_amount       DECIMAL(12,2) NOT NULL COMMENT '调整前结算基数',
  after_base_amount        DECIMAL(12,2) NOT NULL COMMENT '调整后结算基数',
  before_commission_amount DECIMAL(12,2) NOT NULL COMMENT '调整前佣金',
  after_commission_amount  DECIMAL(12,2) NOT NULL COMMENT '调整后佣金',
  before_merchant_amount   DECIMAL(12,2) NOT NULL COMMENT '调整前商家应得',
  after_merchant_amount    DECIMAL(12,2) NOT NULL COMMENT '调整后商家应得',
  created_at               DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（调整时间）',
  PRIMARY KEY (id),
  KEY idx_stl_adjustment_record_id (record_id),
  UNIQUE KEY uk_stl_adjustment_aftersale_id (aftersale_id),
  CONSTRAINT ck_stl_adjustment_amounts CHECK (refund_amount > 0
    AND after_base_amount = before_base_amount - refund_amount AND after_base_amount >= 0
    AND before_commission_amount + before_merchant_amount = before_base_amount
    AND after_commission_amount + after_merchant_amount = after_base_amount)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='结算调整明细';

-- 4.45 stl_batch 结算批次
CREATE TABLE stl_batch (
  id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  batch_no        VARCHAR(20)   NOT NULL COMMENT '批次号 PC…',
  shop_id         BIGINT        NOT NULL COMMENT '店铺',
  record_count    INT           NOT NULL COMMENT '笔数',
  merchant_amount DECIMAL(12,2) NOT NULL COMMENT '商家应得合计',
  operator_ops_id BIGINT        NOT NULL COMMENT '执行人（运营账号）',
  executed_at     DATETIME      NOT NULL COMMENT '执行时刻',
  created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_stl_batch_batch_no (batch_no),
  KEY idx_stl_batch_shop_id_executed_at (shop_id, executed_at),
  CONSTRAINT ck_stl_batch_record_count CHECK (record_count >= 1),
  CONSTRAINT ck_stl_batch_amount CHECK (merchant_amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='结算批次';

-- =====================================================================
-- message（4.46）
-- =====================================================================

-- 4.46 msg_notice 站内消息（RabbitMQ 消费者写入；保留 90 天）
CREATE TABLE msg_notice (
  id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  event_id      CHAR(36)      NOT NULL COMMENT '来源事件 ID（UUID）',
  receiver_type VARCHAR(32)   NOT NULL COMMENT '接收方类型：BUYER / MERCHANT',
  receiver_id   BIGINT        NOT NULL COMMENT '接收方账号 ID',
  event_type    VARCHAR(32)   NOT NULL COMMENT '站内消息事件编码，见 5.14',
  title         VARCHAR(50)   NOT NULL COMMENT '标题',
  content       VARCHAR(1000) NOT NULL COMMENT '正文',
  target_type   VARCHAR(32)   NULL     COMMENT '跳转目标类型，见 5.14',
  target_ref    VARCHAR(20)   NULL     COMMENT '跳转目标标识（单号或数字 ID）',
  occurred_at   DATETIME      NOT NULL COMMENT '事件发生时刻',
  read_at       DATETIME      NULL     COMMENT '已读时刻；NULL = 未读',
  created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_msg_notice_event_id_receiver_type_receiver_id (event_id, receiver_type, receiver_id),
  KEY idx_msg_notice_receiver_type_receiver_id_occurred_at (receiver_type, receiver_id, occurred_at),
  KEY idx_msg_notice_receiver_type_receiver_id_read_at (receiver_type, receiver_id, read_at),
  KEY idx_msg_notice_created_at (created_at),
  CONSTRAINT ck_msg_notice_receiver_type CHECK (receiver_type IN ('BUYER','MERCHANT')),
  CONSTRAINT ck_msg_notice_event_type CHECK (event_type IN (
    'ORDER_PAID','ORDER_TIMEOUT_CANCELLED','ORDER_SHIPPED','ORDER_AUTO_CONFIRMED',
    'AFTERSALE_AGREED','AFTERSALE_REJECTED','AFTERSALE_REFUNDED','AFTERSALE_REFUND_FAILED','AFTERSALE_CLOSED',
    'RETURN_BACK_DONE','CS_REPLIED',
    'NEW_PAID_ORDER','ORDER_CONFIRMED','NEW_AFTERSALE','AFTERSALE_DEADLINE_REMIND','RETURN_SHIPPED','NEW_LEAVE_MESSAGE',
    'ARCHIVE_REVIEWED','APPLICATION_REVIEWED','PRODUCT_VIOLATION','PRODUCT_VIOLATION_LIFTED','SHOP_FROZEN','SHOP_UNFROZEN','SETTLEMENT_SETTLED')),
  CONSTRAINT ck_msg_notice_target_type CHECK (target_type IS NULL OR target_type IN ('ORDER','AFTERSALE','CS_CONVERSATION','PRODUCT','ARCHIVE','APPLICATION','SETTLEMENT','SHOP'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站内消息';

-- =====================================================================
-- system（4.47～4.51）
-- =====================================================================

-- 4.47 sys_param 业务参数（P-01～P-06、P-08、P-09）
CREATE TABLE sys_param (
  id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  code            VARCHAR(8)    NOT NULL COMMENT '参数编码 P-xx',
  name            VARCHAR(30)   NOT NULL COMMENT '参数名称',
  param_value     DECIMAL(12,2) NOT NULL COMMENT '当前值（时长以分钟计）',
  unit            VARCHAR(8)    NOT NULL COMMENT '单位：分钟 / % / 笔',
  min_value       DECIMAL(12,2) NOT NULL COMMENT '可调下限',
  max_value       DECIMAL(12,2) NOT NULL COMMENT '可调上限',
  value_scale     TINYINT       NOT NULL DEFAULT 0 COMMENT '允许的小数位',
  is_ops_editable TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '运营可否修改',
  created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_param_code (code),
  CONSTRAINT ck_sys_param_range CHECK (min_value <= param_value AND param_value <= max_value),
  CONSTRAINT ck_sys_param_scale CHECK (value_scale IN (0, 2))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='业务参数';

-- 4.48 sys_operation_log 操作日志（只追加；禁止物理删除）
CREATE TABLE sys_operation_log (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  operator_type VARCHAR(32)  NOT NULL COMMENT '操作人类型：BUYER / MERCHANT / OPS / SYSTEM',
  operator_id   BIGINT       NULL     COMMENT '操作人账号 ID；系统为 NULL',
  operator_name VARCHAR(50)  NOT NULL COMMENT '操作人展示名快照（ux-spec 6.17）',
  action        VARCHAR(48)  NOT NULL COMMENT '动作编码，见 5.17',
  target_type   VARCHAR(32)  NOT NULL COMMENT '对象类型，见 5.17',
  target_id     BIGINT       NOT NULL COMMENT '对象 ID',
  reason        VARCHAR(500) NULL     COMMENT '原因',
  before_value  JSON         NULL     COMMENT '修改前的值',
  after_value   JSON         NULL     COMMENT '修改后的值',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（操作时间）',
  PRIMARY KEY (id),
  KEY idx_sys_operation_log_target_type_target_id_created_at (target_type, target_id, created_at),
  CONSTRAINT ck_sys_operation_log_operator_type CHECK (operator_type IN ('BUYER','MERCHANT','OPS','SYSTEM')),
  CONSTRAINT ck_sys_operation_log_target_type CHECK (target_type IN ('ORDER','AFTERSALE','PRODUCT','ARCHIVE','APPLICATION','SETTLEMENT','SHOP','PARAM','KNOWLEDGE_ENTRY','RETURN_BACK','GUIDE_FEEDBACK')),
  CONSTRAINT ck_sys_operation_log_operator CHECK (operator_type = 'SYSTEM' OR operator_id IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志';

-- 4.49 sys_file 文件
CREATE TABLE sys_file (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  storage_key   VARCHAR(255) NOT NULL COMMENT '存储键',
  visibility    VARCHAR(32)  NOT NULL COMMENT '可见性：PUBLIC / PRIVATE',
  purpose       VARCHAR(32)  NOT NULL COMMENT '用途，见 5.15',
  mime_type     VARCHAR(64)  NOT NULL COMMENT 'MIME 类型（魔数识别）',
  size_bytes    BIGINT       NOT NULL COMMENT '字节数',
  width         INT          NULL     COMMENT '图片宽（像素）',
  height        INT          NULL     COMMENT '图片高（像素）',
  duration_sec  INT          NULL     COMMENT '视频时长（秒）',
  sha256        CHAR(64)     NOT NULL COMMENT '内容 SHA-256',
  thumb_key     VARCHAR(255) NULL     COMMENT '缩略图键前缀',
  uploader_type VARCHAR(32)  NOT NULL COMMENT '上传者类型：BUYER / MERCHANT / OPS',
  uploader_id   BIGINT       NOT NULL COMMENT '上传者账号 ID',
  referenced_at DATETIME     NULL     COMMENT '首次被业务对象引用的时刻',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（上传时刻）',
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_file_storage_key (storage_key),
  KEY idx_sys_file_referenced_at_created_at (referenced_at, created_at),
  CONSTRAINT ck_sys_file_visibility CHECK (visibility IN ('PUBLIC','PRIVATE')),
  CONSTRAINT ck_sys_file_purpose CHECK (purpose IN ('PRODUCT_IMAGE','PRODUCT_VIDEO','DESCRIPTION_IMAGE','ARCHIVE_IMAGE','REFERENCE_IMAGE','KNOWLEDGE_IMAGE','SHOP_LOGO','QUALIFICATION','WORKS_IMAGE','AFTERSALE_EVIDENCE','REJECT_EVIDENCE','CS_IMAGE')),
  CONSTRAINT ck_sys_file_uploader_type CHECK (uploader_type IN ('BUYER','MERCHANT','OPS')),
  CONSTRAINT ck_sys_file_size CHECK (size_bytes > 0),
  CONSTRAINT ck_sys_file_visibility_by_purpose CHECK (
       (purpose IN ('REFERENCE_IMAGE','QUALIFICATION','WORKS_IMAGE','AFTERSALE_EVIDENCE','REJECT_EVIDENCE','CS_IMAGE') AND visibility = 'PRIVATE')
    OR (purpose IN ('PRODUCT_IMAGE','PRODUCT_VIDEO','DESCRIPTION_IMAGE','ARCHIVE_IMAGE','KNOWLEDGE_IMAGE','SHOP_LOGO') AND visibility = 'PUBLIC'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件';

-- 4.50 sys_region 行政区划（中国大陆三级，种子数据）
CREATE TABLE sys_region (
  id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  code         CHAR(6)     NOT NULL COMMENT '行政区划代码（GB/T 2260）',
  name         VARCHAR(30) NOT NULL COMMENT '名称',
  parent_code  CHAR(6)     NULL     COMMENT '上级代码；省级为 NULL',
  region_level TINYINT     NOT NULL COMMENT '级别：1 省级 / 2 地级 / 3 县级',
  created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_region_code (code),
  KEY idx_sys_region_parent_code (parent_code),
  CONSTRAINT ck_sys_region_level CHECK (region_level IN (1, 2, 3)),
  CONSTRAINT ck_sys_region_parent CHECK ((region_level = 1 AND parent_code IS NULL) OR (region_level > 1 AND parent_code IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='行政区划';

-- 4.51 sys_outbox_event 事务外发表（ADR-015）
CREATE TABLE sys_outbox_event (
  id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  event_id        CHAR(36)     NOT NULL COMMENT '事件 ID（UUID）',
  event_type      VARCHAR(64)  NOT NULL COMMENT '事件类型 = 路由键，见 5.19',
  aggregate_type  VARCHAR(32)  NOT NULL COMMENT '聚合类型，见 5.19',
  aggregate_id    BIGINT       NOT NULL COMMENT '聚合 ID',
  payload         JSON         NOT NULL COMMENT '载荷',
  occurred_at     DATETIME     NOT NULL COMMENT '事件发生时刻',
  status          VARCHAR(32)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING / SENT',
  attempt_count   INT          NOT NULL DEFAULT 0 COMMENT '已尝试投递次数',
  next_attempt_at DATETIME     NOT NULL COMMENT '下次尝试时刻',
  last_error      VARCHAR(500) NULL     COMMENT '最近一次投递错误',
  sent_at         DATETIME     NULL     COMMENT '发布确认时刻',
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_outbox_event_event_id (event_id),
  KEY idx_sys_outbox_event_status_next_attempt_at (status, next_attempt_at),
  KEY idx_sys_outbox_event_status_sent_at (status, sent_at),
  KEY idx_sys_outbox_event_aggregate_type_aggregate_id (aggregate_type, aggregate_id),
  CONSTRAINT ck_sys_outbox_event_event_type CHECK (event_type IN (
    'order.paid','order.timeout_cancelled','order.shipped','order.confirmed','order.auto_confirmed','order.pay_reminder',
    'aftersale.created','aftersale.status_changed','aftersale.deadline_reminder','aftersale.return_shipped',
    'refund.requested','return_back.returned','cs.leave_message.created','cs.merchant_replied',
    'archive.reviewed','application.reviewed','product.violation_off','shop.frozen',
    'product.violation_lifted','shop.unfrozen','settlement.settled','kb.chunks.created')),
  CONSTRAINT ck_sys_outbox_event_aggregate_type CHECK (aggregate_type IN ('ORDER','AFTERSALE','CS_CONVERSATION','PRODUCT','ARCHIVE','APPLICATION','SETTLEMENT','SHOP','PAYMENT','RETURN_BACK','KB_CHUNK')),
  CONSTRAINT ck_sys_outbox_event_status CHECK (status IN ('PENDING','SENT')),
  CONSTRAINT ck_sys_outbox_event_sent CHECK (status <> 'SENT' OR sent_at IS NOT NULL),
  CONSTRAINT ck_sys_outbox_event_attempt_count CHECK (attempt_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='事务外发表';

-- =====================================================================
-- 共 51 张表（database.md 第 3 节）。种子数据见 docs/03-design/seed.sql。
-- =====================================================================
