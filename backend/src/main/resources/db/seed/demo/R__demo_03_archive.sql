-- 由 docs/03-design/seed.sql 按「-- FILE:」标记拆分（database.md 第 8 节）；脚本幂等，可重复执行。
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
