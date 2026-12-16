# 演示图片（D-Q3，T-003）

- `public/demo/`：种子 `db/seed/demo/R__demo_02_product.sql` 中 `sys_file` 的 24 张商品图（`pXXX-N.jpg`，1600×1200），`public/demo/thumb/` 为对应的 800px / 400px 宽缩略图（`pXXX-N_800.jpg`、`_400.jpg`，JPEG 质量 0.82，铺白，不放大；见 api/system.md 4.4）。
- 全部为程序生成的占位图（抽象石纹底色 + 「演示占位图」字样），不含第三方作品（C-05：虚构 / 自有版权）。重新生成：`python deploy/demo-assets/tools/generate_placeholders.py`（需要 Pillow）。
- 部署：`docker-compose.yml` 的一次性服务 `demo-assets` 在 app 健康后执行 `install.sh`：复制到 files 卷 `public/demo/`（经 Nginx 以 `/files/pub/demo/...` 访问），并按实际内容回填 `sys_file.sha256` 与 `size_bytes`；种子中仍有占位 sha256 时以非 0 退出。每次 `up` 都会重新执行，幂等。
- 替换为真实示例图时：保持文件名、尺寸 1600×1200 与 JPEG 格式不变（种子中 `width` / `height` / `mime_type` 固定），同时重新生成缩略图。
