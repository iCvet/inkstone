-- 由 docs/03-design/seed.sql 按「-- FILE:」标记拆分（database.md 第 8 节）；脚本幂等，可重复执行。
-- =====================================================================
-- FILE: db/seed/base/R__base_03_ops.sql  运营账号占位（全部环境；密码由环境变量写入）
-- =====================================================================
INSERT INTO acc_ops (id, username, password_hash) VALUES
  (1, 'admin', NULL),
  (2, 'ops02', NULL)
  ON DUPLICATE KEY UPDATE id = id;
