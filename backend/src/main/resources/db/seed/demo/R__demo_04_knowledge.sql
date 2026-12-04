-- 由 docs/03-design/seed.sql 按「-- FILE:」标记拆分（database.md 第 8 节）；脚本幂等，可重复执行。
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
