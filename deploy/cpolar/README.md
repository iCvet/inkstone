# cpolar 隧道配置说明（architecture.md 6.1、7.4；T-003）

演示 / 测试环境对外只经 cpolar 隧道暴露本机 Nginx（`localhost:8088`）。cpolar 云端终止 HTTPS，经隧道转发到本机 Nginx（HTTP），Nginx 再向应用传 `X-Forwarded-Proto: https` 与 `X-Real-IP`。

> 隧道创建、账号与令牌（authtoken）由**演示机所有者本人**在 cpolar 管理界面操作，本仓库不保存任何 cpolar 账号信息，也不提交 `%USERPROFILE%\.cpolar\cpolar.yml`。

## 1. 隧道参数

| 项目 | 取值 | 说明 |
|---|---|---|
| 隧道名称 | `inkstone`（任意） | demo 与 test 共用一条隧道：同一时刻只运行其中一套环境（Q-13） |
| 协议 | `http` | cpolar 自动提供 `https://` 公网地址 |
| 本地地址 | `localhost:8088`（或 `127.0.0.1:8088`） | 与 `deploy/.env.<环境>` 中 `INKSTONE_HTTP_PORT` 一致 |
| 域名类型 | 随机域名（免费套餐） | Q-12：地址变化频繁影响演示时，再购买固定二级子域名 |
| 地区 | 按账号可选的最近地区 | — |
| Host 头 | 保持默认（不改写） | Nginx 不按 Host 区分站点；重定向只写路径（`absolute_redirect off`） |

隧道一律在管理界面创建，不手工编辑 cpolar 配置文件（其中含账号令牌，不入库）。

## 2. 创建步骤（管理界面）
1. 浏览器打开 `http://localhost:9200`，用 cpolar 账号登录。
2. 「隧道管理 → 创建隧道」：名称 `inkstone`，协议 `http`，本地地址 `8088`，域名类型「随机域名」，地区按默认，点击「创建」。
3. 「状态 → 在线隧道列表」中复制 `https://xxxx.cpolar.top` 地址（只用 https 那一条）。
4. 把地址写入 `deploy/.env.demo`（或 `.env.test`）的 `INKSTONE_PUBLIC_BASE_URL`，然后只重建 app：
   ```powershell
   docker compose -p inkstone-demo --env-file deploy/.env.demo -f deploy/docker-compose.yml up -d app
   ```
5. 浏览器访问 `https://xxxx.cpolar.top/`、`/merchant/`、`/ops/`，三端首页可打开。

## 3. 穿透地址变化时的处理（architecture.md 7.4）
cpolar 免费随机地址会不定期变化（服务重启、24 小时左右重新分配等）。发现地址变化后：
1. 在 `http://localhost:9200`「在线隧道列表」取得新地址。
2. 修改 `deploy/.env.<环境>` 的 `INKSTONE_PUBLIC_BASE_URL`，执行 `docker compose -p <项目名> --env-file deploy/.env.<环境> -f deploy/docker-compose.yml up -d app`（只重建 app，约 30 秒；Nginx、数据库不受影响）。
3. 支付宝沙箱无需改控制台配置：`notify_url` / `return_url` 随每笔支付由应用按新地址生成；变化前已发起、尚未通知的沙箱支付由「沙箱支付结果补查」任务补齐。
4. Windows 客户端：修改 `%APPDATA%\inkstone-mall\config.json` 的 `server_url`，或用快捷方式参数 `--server-url=<新地址>` 启动。
5. 会话 Cookie 绑定旧域名，三端（含客户端 30 天保持登录）都需要重新登录。
6. 通知演示 / 测试参与人新地址。

## 4. 真实 IP（TL-A12、GQ-04）
- cpolar 本地客户端连接 `localhost:8088` 时，Nginx 容器看到的对端是 Docker 网关地址（实测 `172.19.0.1`，属于 `set_real_ip_from 172.16.0.0/12`）。
- 公网请求经 cpolar 转发时，cpolar 预期在 `X-Forwarded-For` 末尾追加访问者公网 IP；Nginx `real_ip_recursive on` 取最右侧不受信地址作为客户端 IP，写入访问日志 `client_ip` 并以 `X-Real-IP` 传给应用（客户端自带的 `X-Forwarded-For` 被清空，不传给应用）。
- 是否真的追加、追加的是否为访问者公网 IP，需要两台不同网络的设备实测（GQ-04），并**必须**做伪造验证（外部设备带 `X-Forwarded-For: 1.2.3.4` 访问，日志 `client_ip` 不得等于 `1.2.3.4`），步骤见 `docs/07-release/deployment.md` 第 10 节。
- 取不到真实 IP（但伪造无效）时：在 test / demo 配置中把每 IP 导购上限设为与全站一致，REQ-016-AC9 改在本机 / 局域网验收。
- **cpolar 不追加 XFF，或原样转发客户端 XFF**（伪造值被采信）时：删除 `deploy/nginx/conf.d/inkstone.conf` 中的 `real_ip_header X-Forwarded-For;`（或改为 cpolar 实际携带真实来源、且经实测不可伪造的头），使 `client_ip` 退化为 Docker 网关地址，再按上一条兜底；改动须经补充代码评审。
- 从演示机本机发出的请求与 cpolar 来源相同（都是 Docker 网关），其 `X-Forwarded-For` 会被采信；本机为受信环境，可以接受。「伪造 `X-Forwarded-For` 不能绕过限流」类用例（TC-235）必须经穿透地址执行。

## 5. 限制
演示机关机、休眠或断网即不可访问；免费隧道带宽受限、地址可能被重新分配、共享域名可能被风控。性能测量（NFR-001～003）不走穿透地址，在 `http://localhost:8088` 或局域网地址测量（Q-11）。
