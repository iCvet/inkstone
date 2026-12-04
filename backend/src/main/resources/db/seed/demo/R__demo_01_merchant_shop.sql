-- 由 docs/03-design/seed.sql 按「-- FILE:」标记拆分（database.md 第 8 节）；脚本幂等，可重复执行。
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
