-- 由 docs/03-design/seed.sql 按「-- FILE:」标记拆分（database.md 第 8 节）；脚本幂等，可重复执行。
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
