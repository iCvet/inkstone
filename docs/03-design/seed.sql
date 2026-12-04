-- =====================================================================
-- 砚台文化电商平台 种子数据（与 database.md V1.0 第 8 节一致；V0.5 按 design-review-v0.4 TL-A09 改写法）
-- 依赖：先执行 schema.sql。全部语句幂等（INSERT … ON DUPLICATE KEY UPDATE id = id + 固定主键 / 唯一键）：
--       只在主键 / 唯一键冲突时跳过，CHECK 违规照常报错（不像 INSERT IGNORE 静默跳过）；
--       重复执行不覆盖运营已修改的数据。
-- T-001 时按「-- FILE:」标记拆分到 backend/src/main/resources/db/seed/ 下（任务归属按 database.md V1.2，设计澄清 PRE-10）
-- 的 Flyway 可重复迁移（R__*.sql）。
-- 安全：不含任何密码；运营与预置商家的 password_hash 为 NULL，由应用启动时读取
--       INKSTONE_BOOTSTRAP_OPS_PASSWORD / INKSTONE_BOOTSTRAP_MERCHANT_PASSWORD 写入哈希。
-- 数据全部为虚构示例（C-05），取自 ux-spec 6.13。
-- =====================================================================

SET NAMES utf8mb4;
SET time_zone = '+08:00';

-- =====================================================================
-- FILE: db/seed/base/R__base_01_param.sql  业务参数（全部环境）
-- 时长类以分钟计；P-07 随 P-03；P-10～P-18 为技术配置，不入库
-- =====================================================================
INSERT INTO sys_param (id, code, name, param_value, unit, min_value, max_value, value_scale, is_ops_editable) VALUES
  (1, 'P-01', '支付时限',           30,    '分钟', 1, 120,   0, 1),
  (2, 'P-02', '自动确认收货',       14400, '分钟', 1, 43200, 0, 1),
  (3, 'P-03', '售后申请期限',       10080, '分钟', 1, 43200, 0, 1),
  (4, 'P-04', '商家处理售后时限',   2880,  '分钟', 1, 10080, 0, 1),
  (5, 'P-05', '买家寄回时限',       10080, '分钟', 1, 21600, 0, 1),
  (6, 'P-06', '商家确认收货时限',   14400, '分钟', 1, 21600, 0, 1),
  (7, 'P-08', '佣金比例',           5.00,  '%',    0, 30,    2, 1),
  (8, 'P-09', '待支付订单上限',     5,     '笔',   1, 20,    0, 1)
  ON DUPLICATE KEY UPDATE id = id;

-- =====================================================================
-- FILE: db/seed/base/R__base_02_region.sql  行政区划（全部环境）
-- 本文件只给出 31 个省级行政区与示例数据用到的地级、县级；
-- 完整三级数据（约 3,200 行）由后端在 T-013 按民政部最新《县级以上行政区划代码》生成到该文件（原写 T-002，PRE-10 更正）。
-- =====================================================================
INSERT INTO sys_region (code, name, parent_code, region_level) VALUES
  ('110000', '北京市', NULL, 1), ('120000', '天津市', NULL, 1), ('130000', '河北省', NULL, 1),
  ('140000', '山西省', NULL, 1), ('150000', '内蒙古自治区', NULL, 1), ('210000', '辽宁省', NULL, 1),
  ('220000', '吉林省', NULL, 1), ('230000', '黑龙江省', NULL, 1), ('310000', '上海市', NULL, 1),
  ('320000', '江苏省', NULL, 1), ('330000', '浙江省', NULL, 1), ('340000', '安徽省', NULL, 1),
  ('350000', '福建省', NULL, 1), ('360000', '江西省', NULL, 1), ('370000', '山东省', NULL, 1),
  ('410000', '河南省', NULL, 1), ('420000', '湖北省', NULL, 1), ('430000', '湖南省', NULL, 1),
  ('440000', '广东省', NULL, 1), ('450000', '广西壮族自治区', NULL, 1), ('460000', '海南省', NULL, 1),
  ('500000', '重庆市', NULL, 1), ('510000', '四川省', NULL, 1), ('520000', '贵州省', NULL, 1),
  ('530000', '云南省', NULL, 1), ('540000', '西藏自治区', NULL, 1), ('610000', '陕西省', NULL, 1),
  ('620000', '甘肃省', NULL, 1), ('630000', '青海省', NULL, 1), ('640000', '宁夏回族自治区', NULL, 1),
  ('650000', '新疆维吾尔自治区', NULL, 1)
  ON DUPLICATE KEY UPDATE id = id;
INSERT INTO sys_region (code, name, parent_code, region_level) VALUES
  ('441200', '肇庆市', '440000', 2), ('441202', '端州区', '441200', 3), ('441204', '高要区', '441200', 3),
  ('361100', '上饶市', '360000', 2), ('361130', '婺源县', '361100', 3),
  ('330100', '杭州市', '330000', 2), ('330106', '西湖区', '330100', 3)
  ON DUPLICATE KEY UPDATE id = id;

-- =====================================================================
-- FILE: db/seed/base/R__base_03_ops.sql  运营账号占位（全部环境；密码由环境变量写入）
-- =====================================================================
INSERT INTO acc_ops (id, username, password_hash) VALUES
  (1, 'admin', NULL),
  (2, 'ops02', NULL)
  ON DUPLICATE KEY UPDATE id = id;

-- =====================================================================
-- FILE: db/seed/demo/R__demo_01_merchant_shop.sql  预置商家与店铺（A-24）
-- =====================================================================
INSERT INTO acc_merchant (id, phone, password_hash) VALUES
  (1, '13800000101', NULL),
  (2, '13800000102', NULL)
  ON DUPLICATE KEY UPDATE id = id;

INSERT INTO shop (id, merchant_id, application_id, name, logo_file_id, intro, story, cs_hours, status, cs_online_pref) VALUES
  (1, 1, NULL, '墨石斋', NULL,
   '肇庆端州的砚雕工作室，主要制作端石孤品砚、案头摆件和习字砚。',
   '墨石斋由匠人梁砚生主理，工作室位于肇庆端州，日常以手工雕刻为主，每件孤品都单独拍摄实物照片。',
   '每日 9:00–21:00', 'OPEN', 'OFFLINE'),
  (2, 2, NULL, '青石居', NULL,
   '婺源的文房工作室，制作歙石砚台与乌金石茶盘。',
   '青石居由程青禾创办，产品以批量供应的入门砚和石茶盘为主，也有少量孤品茶盘。',
   '每日 9:00–18:00', 'OPEN', 'OFFLINE')
  ON DUPLICATE KEY UPDATE id = id;

INSERT INTO shop_return_address (id, shop_id, receiver_name, receiver_phone, province_code, province_name, city_code, city_name, district_code, district_name, detail, is_default) VALUES
  (1, 1, '梁砚生', '13800000101', '440000', '广东省', '441200', '肇庆市', '441202', '端州区', '宋城一路 12 号 墨石斋工作室', 1),
  (2, 1, '梁砚生', '13800000101', '440000', '广东省', '441200', '肇庆市', '441204', '高要区', '金渡镇砚坑路 3 号 墨石斋仓库', 0),
  (3, 2, '程青禾', '13800000102', '360000', '江西省', '361100', '上饶市', '361130', '婺源县', '紫阳镇文博路 6 号 青石居仓库', 1)
  ON DUPLICATE KEY UPDATE id = id;

-- =====================================================================
-- FILE: db/seed/demo/R__demo_02_product.sql  演示商品（G-1 演示前准备、REQ-004 / 009）
-- 图片文件元数据：示例图片放在 deploy/demo-assets/，部署时复制到 files 卷的 public/demo/；
-- sha256 为占位（全 0），部署脚本复制图片后按实际内容更新。
-- =====================================================================
INSERT INTO sys_file (id, storage_key, visibility, purpose, mime_type, size_bytes, width, height, duration_sec, sha256, thumb_key, uploader_type, uploader_id, referenced_at) VALUES
  ( 1, 'public/demo/p101-1.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p101-1', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  ( 2, 'public/demo/p101-2.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p101-2', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  ( 3, 'public/demo/p101-3.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p101-3', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  ( 4, 'public/demo/p102-1.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p102-1', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  ( 5, 'public/demo/p102-2.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p102-2', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  ( 6, 'public/demo/p102-3.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p102-3', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  ( 7, 'public/demo/p103-1.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p103-1', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  ( 8, 'public/demo/p103-2.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p103-2', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  ( 9, 'public/demo/p103-3.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p103-3', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  (10, 'public/demo/p104-1.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p104-1', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  (11, 'public/demo/p104-2.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p104-2', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  (12, 'public/demo/p104-3.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p104-3', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  (13, 'public/demo/p105-1.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p105-1', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  (14, 'public/demo/p105-2.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p105-2', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  (15, 'public/demo/p105-3.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p105-3', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  (16, 'public/demo/p106-1.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p106-1', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  (17, 'public/demo/p106-2.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p106-2', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  (18, 'public/demo/p106-3.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p106-3', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  (19, 'public/demo/p107-1.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p107-1', 'MERCHANT', 1, '2026-11-18 10:00:00'),
  (20, 'public/demo/p201-1.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p201-1', 'MERCHANT', 2, '2026-11-18 10:00:00'),
  (21, 'public/demo/p202-1.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p202-1', 'MERCHANT', 2, '2026-11-18 10:00:00'),
  (22, 'public/demo/p203-1.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p203-1', 'MERCHANT', 2, '2026-11-18 10:00:00'),
  (23, 'public/demo/p203-2.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p203-2', 'MERCHANT', 2, '2026-11-18 10:00:00'),
  (24, 'public/demo/p203-3.jpg', 'PUBLIC', 'PRODUCT_IMAGE', 'image/jpeg', 600000, 1600, 1200, NULL, REPEAT('0', 64), 'public/demo/thumb/p203-3', 'MERCHANT', 2, '2026-11-18 10:00:00')
  ON DUPLICATE KEY UPDATE id = id;

-- 商品：101～107 墨石斋，201～203 青石居；全部在售
-- G1 不填重量（REQ-017-AC5「商家未提供」）；商品描述不放种子（测试用描述由测试数据准备）
INSERT INTO prd_product (id, shop_id, product_type, category, name, status, stone_type, stone_other_name, material_name,
  length_mm, width_mm, height_mm, weight_g, shape, is_box_included, drainage_type, is_drain_pipe_included, description, is_photo_pledged, listed_at, is_ever_ordered) VALUES
  (101, 1, 'UNIQUE',   'INKSTONE', '端溪麻子坑 蝠寿双全随形砚',        'ON_SALE', 'DUAN',  NULL, NULL,   220, 150, 35,  NULL, '随形', NULL, NULL, NULL, NULL, 1, '2026-11-20 17:10:00', 0),
  (102, 1, 'UNIQUE',   'INKSTONE', '端溪老坑 · 蕉叶白随形砚',          'ON_SALE', 'DUAN',  NULL, NULL,   180, 120, 30,  950,  '随形', 1,    NULL, NULL, NULL, 1, '2026-11-18 10:00:00', 0),
  (103, 1, 'UNIQUE',   'INKSTONE', '端溪坑仔岩 · 青花荷叶砚',          'ON_SALE', 'DUAN',  NULL, NULL,   240, 170, 40,  1850, '荷叶', 1,    NULL, NULL, NULL, 1, '2026-11-18 10:05:00', 0),
  (104, 1, 'UNIQUE',   'ORNAMENT', '端石 · 松鹤延年山子',              'ON_SALE', NULL,    NULL, '端石', 260, 90,  180, 2600, NULL,   NULL, NULL, NULL, NULL, 1, '2026-11-18 10:10:00', 0),
  (105, 1, 'UNIQUE',   'ORNAMENT', '端石 · 卧牛镇纸',                  'ON_SALE', NULL,    NULL, '端石', 120, 45,  40,  420,  NULL,   NULL, NULL, NULL, NULL, 1, '2026-11-18 10:15:00', 0),
  (106, 1, 'UNIQUE',   'ORNAMENT', '端石 · 远山笔山',                  'ON_SALE', NULL,    NULL, '端石', 150, 30,  55,  260,  NULL,   NULL, NULL, NULL, NULL, 1, '2026-11-18 10:20:00', 0),
  (107, 1, 'STANDARD', 'INKSTONE', '端石 · 素面淌池砚（习字款）',      'ON_SALE', 'DUAN',  NULL, NULL,   267, 178, 30,  NULL, '淌池', 0,    NULL, NULL, NULL, 0, '2026-11-18 10:25:00', 0),
  (201, 2, 'STANDARD', 'INKSTONE', '歙石 · 金星罗纹门字砚',            'ON_SALE', 'SHE',   NULL, NULL,   200, 133, 25,  NULL, '门字', 0,    NULL, NULL, NULL, 0, '2026-11-18 11:00:00', 0),
  (202, 2, 'STANDARD', 'TEA_TRAY', '乌金石 · 荷塘清趣储水茶盘 600×400', 'ON_SALE', 'WUJIN', NULL, NULL,   600, 400, 40,  NULL, NULL,   NULL, 'STORAGE', NULL, NULL, 0, '2026-11-18 11:05:00', 0),
  (203, 2, 'UNIQUE',   'TEA_TRAY', '乌金石 · 云龙随形茶盘',            'ON_SALE', 'WUJIN', NULL, NULL,   560, 380, 45,  NULL, NULL,   NULL, NULL, NULL, NULL, 1, '2026-11-18 11:10:00', 0)
  ON DUPLICATE KEY UPDATE id = id;

INSERT INTO prd_media (product_id, media_type, file_id, sort_no) VALUES
  (101, 'IMAGE', 1, 1), (101, 'IMAGE', 2, 2), (101, 'IMAGE', 3, 3),
  (102, 'IMAGE', 4, 1), (102, 'IMAGE', 5, 2), (102, 'IMAGE', 6, 3),
  (103, 'IMAGE', 7, 1), (103, 'IMAGE', 8, 2), (103, 'IMAGE', 9, 3),
  (104, 'IMAGE', 10, 1), (104, 'IMAGE', 11, 2), (104, 'IMAGE', 12, 3),
  (105, 'IMAGE', 13, 1), (105, 'IMAGE', 14, 2), (105, 'IMAGE', 15, 3),
  (106, 'IMAGE', 16, 1), (106, 'IMAGE', 17, 2), (106, 'IMAGE', 18, 3),
  (107, 'IMAGE', 19, 1),
  (201, 'IMAGE', 20, 1),
  (202, 'IMAGE', 21, 1),
  (203, 'IMAGE', 22, 1), (203, 'IMAGE', 23, 2), (203, 'IMAGE', 24, 3)
  ON DUPLICATE KEY UPDATE id = id;

-- 规格：107 尺寸 2 值；201 尺寸 × 石种 2 × 2；202 底座 2 值（ux-spec 6.13.3 规格值写法）
INSERT INTO prd_spec (id, product_id, name, sort_no) VALUES
  (1, 107, '尺寸', 1),
  (2, 201, '尺寸', 1),
  (3, 201, '石种', 2),
  (4, 202, '底座', 1)
  ON DUPLICATE KEY UPDATE id = id;
INSERT INTO prd_spec_value (id, spec_id, value_name, sort_no) VALUES
  (11, 1, '6 寸（200×133×25 毫米）', 1),
  (12, 1, '8 寸（267×178×30 毫米）', 2),
  (21, 2, '4 寸（133×90×20 毫米）', 1),
  (22, 2, '6 寸（200×133×25 毫米）', 2),
  (31, 3, '歙石', 1),
  (32, 3, '端石', 2),
  (41, 4, '无底座', 1),
  (42, 4, '鸡翅木底座', 2)
  ON DUPLICATE KEY UPDATE id = id;

-- SKU：孤品各 1 条（库存固定 1）；标准品按规格组合
INSERT INTO prd_sku (id, product_id, spec_value1_id, spec_value2_id, price, stock, image_file_id) VALUES
  (1001, 101, NULL, NULL,  6800.00, 1, NULL),
  (1002, 102, NULL, NULL,  3680.00, 1, NULL),
  (1003, 103, NULL, NULL, 12800.00, 1, NULL),
  (1004, 104, NULL, NULL,  2980.00, 1, NULL),
  (1005, 105, NULL, NULL,  1680.00, 1, NULL),
  (1006, 106, NULL, NULL,   580.00, 1, NULL),
  (1010, 203, NULL, NULL,  4600.00, 1, NULL),
  (1101, 107, 11,   NULL,   168.00, 38, NULL),
  (1102, 107, 12,   NULL,   238.00, 15, NULL),
  (1201, 201, 21,   31,     280.00, 20, NULL),
  (1202, 201, 22,   31,     360.00, 3,  NULL),
  (1203, 201, 21,   32,     320.00, 0,  NULL),
  (1204, 201, 22,   32,     420.00, 0,  NULL),
  (1301, 202, 41,   NULL,  1280.00, 8,  NULL),
  (1302, 202, 42,   NULL,  1580.00, 5,  NULL)
  ON DUPLICATE KEY UPDATE id = id;

-- =====================================================================
-- FILE: db/seed/demo/R__demo_03_archive.sql  生效文化档案（G-5 (1)）
-- 档案内容为虚构商家的示例文字；G1 按 PRD REQ-014 / 018 示例与 ux-spec 6.13.4 时刻
-- =====================================================================
INSERT INTO cul_archive (id, product_id, effective_version_id, working_version_id) VALUES
  (1, 101, 1, NULL), (2, 102, 2, NULL), (3, 103, 3, NULL), (4, 104, 4, NULL), (5, 105, 5, NULL),
  (6, 106, 6, NULL), (7, 107, 7, NULL), (8, 201, 8, NULL), (9, 202, 9, NULL), (10, 203, 10, NULL)
  ON DUPLICATE KEY UPDATE id = id;

INSERT INTO cul_archive_version (id, archive_id, version_no, base_version_id, status, stone_origin, pit, pattern_note, shape, carving_theme, meaning,
  author_name, author_intro, creation_story, craft_note, care_note, is_evidence_involved, image_file_ids, is_pledged, submitted_at, reviewed_at) VALUES
  (1, 1, 1, NULL, 'APPROVED', '端石，产自广东肇庆', '麻子坑', '砚堂可见鱼脑冻，砚额右侧有一颗石眼。', '随形', '五福捧寿',
   '砚额雕五只蝙蝠环绕寿桃，蝠与「福」谐音，寓意福寿双全。',
   '梁砚生', '墨石斋主理匠人，从事端砚雕刻。', '选料时保留石材的天然轮廓，依石形雕成随形砚，砚额留出石眼的位置。',
   '手工雕刻，砚堂细磨，表面上蜡。', '用后以清水洗净墨汁，自然阴干，避免暴晒。', 0, NULL, 1, '2026-11-20 09:15:22', '2026-11-20 17:05:00'),
  (2, 2, 1, NULL, 'APPROVED', '端石，产自广东肇庆', '老坑', '砚堂有一片蕉叶白。', '随形', '流云',
   '砚边浅刻流云纹，取行云流水、文思通畅之意。',
   '梁砚生', NULL, NULL, '手工雕刻，砚堂细磨。', '用后清洗，阴干。', 0, NULL, 1, '2026-11-17 10:00:00', '2026-11-17 16:00:00'),
  (3, 3, 1, NULL, 'APPROVED', '端石，产自广东肇庆', '坑仔岩', '砚面有青花。', '荷叶', '荷叶',
   '砚形取荷叶舒展之姿，荷与「和」谐音，寓意和美。',
   '梁砚生', NULL, NULL, '手工雕刻，荷叶边缘细修。', '用后清洗，阴干。', 0, NULL, 1, '2026-11-17 10:05:00', '2026-11-17 16:05:00'),
  (4, 4, 1, NULL, 'APPROVED', '端石，产自广东肇庆', NULL, NULL, NULL, '松鹤延年',
   '山子雕苍松与仙鹤，松鹤常用来祝颂长寿，适合为长辈祝寿时陈设。',
   '梁砚生', NULL, NULL, '圆雕与浮雕结合。', '用软布拂尘，避免磕碰。', 0, NULL, 1, '2026-11-17 10:10:00', '2026-11-17 16:10:00'),
  (5, 5, 1, NULL, 'APPROVED', '端石，产自广东肇庆', NULL, NULL, NULL, '卧牛',
   '镇纸雕一头卧牛，取踏实勤恳之意，适合压纸或案头陈设。',
   '梁砚生', NULL, NULL, '圆雕，表面打磨。', '用软布拂尘。', 0, NULL, 1, '2026-11-17 10:15:00', '2026-11-17 16:15:00'),
  (6, 6, 1, NULL, 'APPROVED', '端石，产自广东肇庆', NULL, NULL, NULL, '远山',
   '笔山依石形雕出连绵远山，可以搁笔，也可以作案头清供。',
   '梁砚生', NULL, NULL, '依形雕刻，表面打磨。', '用软布拂尘。', 0, NULL, 1, '2026-11-17 10:20:00', '2026-11-17 16:20:00'),
  (7, 7, 1, NULL, 'APPROVED', '端石，产自广东肇庆', NULL, NULL, '淌池', '素面',
   '素面不加雕饰，砚池为淌池式，便于初学者研墨练字。',
   NULL, NULL, NULL, '机器开坯，手工细磨。', '用后清洗，阴干。', 0, NULL, 1, '2026-11-17 10:25:00', '2026-11-17 16:25:00'),
  (8, 8, 1, NULL, 'APPROVED', '歙石，产自江西婺源', NULL, '石面有金星与罗纹。', '门字', '素面',
   '门字砚形制规整，素面不加雕饰，突出石材天然的金星与罗纹。',
   NULL, NULL, NULL, '机器开坯，手工细磨。', '用后清洗，阴干。', 0, NULL, 1, '2026-11-17 11:00:00', '2026-11-17 16:30:00'),
  (9, 9, 1, NULL, 'APPROVED', '乌金石', NULL, NULL, NULL, '荷塘清趣',
   '盘面浅浮雕荷叶与游鱼，鱼与「余」谐音，寓意年年有余。',
   NULL, NULL, NULL, '浅浮雕，盘面打磨。', '用后清水冲洗，软布擦干。', 0, NULL, 1, '2026-11-17 11:05:00', '2026-11-17 16:35:00'),
  (10, 10, 1, NULL, 'APPROVED', '乌金石', NULL, NULL, NULL, '云龙',
   '盘边随石形雕出云纹与龙纹，整体保留石材的自然轮廓。',
   '程青禾', NULL, NULL, '随形雕刻，盘面打磨。', '用后清水冲洗，软布擦干。', 0, NULL, 1, '2026-11-17 11:10:00', '2026-11-17 16:40:00')
  ON DUPLICATE KEY UPDATE id = id;

-- 石品花纹：选自条目的关联 knowledge_entry_id（条目见下一段）
INSERT INTO cul_archive_pattern (archive_version_id, sort_no, name, knowledge_entry_id) VALUES
  (1, 1, '鱼脑冻', 4), (1, 2, '石眼', 6),
  (2, 1, '蕉叶白', 5),
  (3, 1, '青花', NULL),
  (8, 1, '金星', NULL), (8, 2, '罗纹', NULL)
  ON DUPLICATE KEY UPDATE id = id;

-- =====================================================================
-- FILE: db/seed/demo/R__demo_04_knowledge.sql  通用知识条目占位（已发布）
-- 正文只复述 PRD 术语表与第 8 章 R-01～R-07 已列的要点；正式内容须由运营按 REQ-013
-- 核实出处后修订。G-5 (1) 的 ≥ 30 条、每类 ≥ 2 条由运营录入（REQ-013 规则 5）。
-- =====================================================================
INSERT INTO cul_knowledge_entry (id, category, title, status, published_revision_id, draft_revision_id) VALUES
  (1, 'ORIGIN',            '端砚',       'PUBLISHED', 1, NULL),
  (2, 'ORIGIN',            '歙砚',       'PUBLISHED', 2, NULL),
  (3, 'PIT',               '麻子坑',     'PUBLISHED', 3, NULL),
  (4, 'STONE_PATTERN',     '鱼脑冻',     'PUBLISHED', 4, NULL),
  (5, 'STONE_PATTERN',     '蕉叶白',     'PUBLISHED', 5, NULL),
  (6, 'STONE_PATTERN',     '石眼',       'PUBLISHED', 6, NULL),
  (7, 'SHAPE',             '随形砚',     'PUBLISHED', 7, NULL),
  (8, 'CARVING_THEME',     '蝙蝠纹',     'PUBLISHED', 8, NULL),
  (9, 'TEA_TRAY_ORNAMENT', '乌金石茶盘', 'PUBLISHED', 9, NULL)
  ON DUPLICATE KEY UPDATE id = id;

INSERT INTO cul_knowledge_revision (id, knowledge_entry_id, revision_no, status, category, title, aliases, body, image_file_ids, published_at) VALUES
  (1, 1, 1, 'PUBLISHED', 'ORIGIN', '端砚', JSON_ARRAY('端溪砚'),
   '端砚是四大名砚之一，产于广东肇庆端溪一带。端石常见的石品有鱼脑冻、蕉叶白、青花、火捺、石眼等。端砚制作技艺于 2006 年入选第一批国家级非物质文化遗产名录。', NULL, '2026-11-19 10:00:00'),
  (2, 2, 1, 'PUBLISHED', 'ORIGIN', '歙砚', NULL,
   '歙砚是四大名砚之一，石料产于江西婺源一带，古属歙州。歙石按纹理分为罗纹、眉纹、金星、金晕、鱼子五大类。歙砚制作技艺于 2006 年入选第一批国家级非物质文化遗产名录。', NULL, '2026-11-19 10:00:00'),
  (3, 3, 1, 'PUBLISHED', 'PIT', '麻子坑', NULL,
   '麻子坑是端砚的名坑之一，与老坑、坑仔岩并称端砚三大名坑。据 2015 年的报道，三大名坑自 2000 年起停止开采，现均已封坑。', NULL, '2026-11-19 10:00:00'),
  (4, 4, 1, 'PUBLISHED', 'STONE_PATTERN', '鱼脑冻', JSON_ARRAY('鱼脑'),
   '鱼脑冻是端石的石品名称之一，与蕉叶白、青花、火捺、石眼等同为端石常见的石品。相关研究认为，端石石品纹彩的差异与矿物组分有关。', NULL, '2026-11-19 10:00:00'),
  (5, 5, 1, 'PUBLISHED', 'STONE_PATTERN', '蕉叶白', NULL,
   '蕉叶白是端砚的石品名称之一，端砚常见的石品还有青花、石眼等。相关研究认为，端石石品纹彩的差异与矿物组分有关。', NULL, '2026-11-19 10:00:00'),
  (6, 6, 1, 'PUBLISHED', 'STONE_PATTERN', '石眼', NULL,
   '石眼是端石中形状像眼睛的圆形或椭圆形色晕结核，被视为难得的石品。端石常见的石品还有鱼脑冻、蕉叶白、青花、火捺等。', NULL, '2026-11-19 10:00:00'),
  (7, 7, 1, 'PUBLISHED', 'SHAPE', '随形砚', NULL,
   '砚的外形样式统称形制。随形砚是顺着石材天然形状略加修整而成的砚。常见的砚式还有门字砚、淌池砚，以及荷叶、琴式等仿古式。', NULL, '2026-11-19 10:00:00'),
  (8, 8, 1, 'PUBLISHED', 'CARVING_THEME', '蝙蝠纹', JSON_ARRAY('蝙蝠', '蝠'),
   '蝙蝠的「蝠」与「福」谐音，蝙蝠纹是应用最广的吉祥题材之一。传统纹样常用谐音和象征表达寓意，例如鱼谐音「余」、鹿谐音「禄」、竹表示「平安」。', NULL, '2026-11-19 10:00:00'),
  (9, 9, 1, 'PUBLISHED', 'TEA_TRAY_ORNAMENT', '乌金石茶盘', NULL,
   '乌金石茶盘是用乌金石雕成的石质茶盘。石质茶盘质地稳定，不易沾茶垢，厚重；石盘排水顺畅，但较重，不易搬动。茶盘的出水方式分为储水式和排水式。', NULL, '2026-11-19 10:00:00')
  ON DUPLICATE KEY UPDATE id = id;

INSERT INTO cul_knowledge_source (knowledge_revision_id, sort_no, source_type, title, author, publisher, publish_year, url, accessed_on) VALUES
  (1, 1, 'WEBSITE', '巧夺天工（十）', NULL, '中国非物质文化遗产网', NULL, 'https://www.ihchina.cn/project_details/10751.html', '2026-11-20'),
  (1, 2, 'WEBSITE', '四大名砚', NULL, '我们的中国故事', NULL, 'https://www.ourchinastory.com/cn/11988', '2026-11-20'),
  (2, 1, 'WEBSITE', '巧夺天工（十）', NULL, '中国非物质文化遗产网', NULL, 'https://www.ihchina.cn/project_details/10751.html', '2026-11-20'),
  (2, 2, 'WEBSITE', '四大名砚', NULL, '我们的中国故事', NULL, 'https://www.ourchinastory.com/cn/11988', '2026-11-20'),
  (3, 1, 'PAPER',   '端砚石品与矿层相关研究', NULL, 'SciEngine', NULL, 'https://www.sciengine.com/doi/pdf/50F99FB0EB3D4191B6A01A7AA98BDCAC', '2026-11-20'),
  (3, 2, 'WEBSITE', '端砚名坑封坑相关报道（2015-09-23）', NULL, '澎湃新闻', 2015, 'https://www.thepaper.cn/newsDetail_forward_1378225', '2026-11-20'),
  (4, 1, 'PAPER',   '端砚石品与矿层相关研究', NULL, 'SciEngine', NULL, 'https://www.sciengine.com/doi/pdf/50F99FB0EB3D4191B6A01A7AA98BDCAC', '2026-11-20'),
  (5, 1, 'WEBSITE', '四大名砚', NULL, '我们的中国故事', NULL, 'https://www.ourchinastory.com/cn/11988', '2026-11-20'),
  (5, 2, 'PAPER',   '端砚石品与矿层相关研究', NULL, 'SciEngine', NULL, 'https://www.sciengine.com/doi/pdf/50F99FB0EB3D4191B6A01A7AA98BDCAC', '2026-11-20'),
  (6, 1, 'PAPER',   '端砚石品与矿层相关研究', NULL, 'SciEngine', NULL, 'https://www.sciengine.com/doi/pdf/50F99FB0EB3D4191B6A01A7AA98BDCAC', '2026-11-20'),
  (7, 1, 'WEBSITE', '端砚制式审美变迁', NULL, '今日头条', NULL, 'https://www.toutiao.com/zixun/7530880330899933247', '2026-11-20'),
  (7, 2, 'WEBSITE', '砚式介绍', NULL, '搜狐', NULL, 'https://www.sohu.com/a/604546390_493897', '2026-11-20'),
  (8, 1, 'WEBSITE', '故宫「六百年鉴赏」系列（转载）', NULL, '搜狐', NULL, 'https://www.sohu.com/a/375642191_260616', '2026-11-20'),
  (9, 1, 'WEBSITE', '乌金石茶盘', NULL, '买购网', NULL, 'https://m.maigoo.com/goomai/245366.html', '2026-11-20')
  ON DUPLICATE KEY UPDATE id = id;
