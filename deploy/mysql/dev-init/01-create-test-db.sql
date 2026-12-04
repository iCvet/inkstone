-- 本地开发容器首次初始化时执行：建集成测试 / 测试用库 inkstone_test 并授权给应用账号
-- （inkstone_dev 由 MYSQL_DATABASE 创建；architecture.md 8.1）
CREATE DATABASE IF NOT EXISTS inkstone_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
GRANT ALL PRIVILEGES ON inkstone_test.* TO 'inkstone'@'%';
