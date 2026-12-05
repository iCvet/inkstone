#!/bin/sh
# 演示图片安装（D-Q3，T-003）：由 docker-compose.yml 的一次性服务 demo-assets 在 app 健康（Flyway 迁移与种子已执行）后运行。
#   1. 把 /demo-assets/public/demo 复制到 files 卷的 public/demo/（含 thumb/ 缩略图）；
#   2. 按文件实际内容回填 sys_file 的 sha256 与 size_bytes（种子中为全 0 占位，database.md 8.2）；
#   3. 校验：种子里每个 public/demo/ 存储键都有对应文件且 sha256 已回填，否则以非 0 退出。
# 幂等：每次 docker compose up 都会重新执行，内容未变时 UPDATE 不改变任何行。
# 运行镜像：mysql（需要 mysql 客户端、sha256sum、stat），以 root 运行，复制后把文件属主改为 app 用户（10001）。
set -eu

SRC=/demo-assets/public/demo
DST=/data/files/public/demo
APP_UID=10001

: "${MYSQL_HOST:?}" "${MYSQL_DATABASE:?}" "${MYSQL_USER:?}" "${MYSQL_PWD:?}"
export MYSQL_PWD

mkdir -p "$DST/thumb" /data/files/private
cp -R "$SRC/." "$DST/"
chown -R "$APP_UID:$APP_UID" /data/files/public /data/files/private
find /data/files/public -type d -exec chmod 0755 {} +
find /data/files/public -type f -exec chmod 0644 {} +
chmod 0750 /data/files/private

SQL_FILE=$(mktemp)
for file in "$DST"/*.jpg; do
  name=$(basename "$file")
  sha=$(sha256sum "$file" | cut -d' ' -f1)
  size=$(stat -c %s "$file")
  printf "UPDATE sys_file SET sha256 = '%s', size_bytes = %s WHERE storage_key = 'public/demo/%s' AND (sha256 <> '%s' OR size_bytes <> %s);\n" \
    "$sha" "$size" "$name" "$sha" "$size" >> "$SQL_FILE"
done

mysql -h "$MYSQL_HOST" -u "$MYSQL_USER" "$MYSQL_DATABASE" < "$SQL_FILE"
rm -f "$SQL_FILE"

missing=$(mysql -h "$MYSQL_HOST" -u "$MYSQL_USER" "$MYSQL_DATABASE" -N -B -e \
  "SELECT storage_key FROM sys_file WHERE storage_key LIKE 'public/demo/%' AND sha256 = REPEAT('0', 64)")
total=$(mysql -h "$MYSQL_HOST" -u "$MYSQL_USER" "$MYSQL_DATABASE" -N -B -e \
  "SELECT COUNT(*) FROM sys_file WHERE storage_key LIKE 'public/demo/%'")

if [ -n "$missing" ]; then
  echo "demo-assets: 以下种子图片没有对应文件，sha256 仍为占位值：" >&2
  echo "$missing" >&2
  exit 1
fi
echo "demo-assets: 已安装 $(ls "$DST"/*.jpg | wc -l) 张演示图片，sys_file 中 $total 条 public/demo/ 记录的 sha256 已按实际内容回填"
