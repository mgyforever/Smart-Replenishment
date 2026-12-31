#!/usr/bin/env bash
# Smart-Replenishment · 建库 + 按 F1 → F6 顺序执行 schema/seed（可重复执行；幂等由各 sql 文件自己保证）
# 用法（Git Bash / WSL，在仓库根目录或任意处）：bash scripts/db/init.sh
# 环境变量：DB_HOST=127.0.0.1  DB_PORT=3306  DB_USER=root  DB_PASSWORD=123456  DB_NAME=canting
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
SQL_DIR="$ROOT/sql"

DB_HOST="${DB_HOST:-127.0.0.1}"
DB_PORT="${DB_PORT:-3306}"
DB_USER="${DB_USER:-root}"
DB_PASSWORD="${DB_PASSWORD:-123456}"
DB_NAME="${DB_NAME:-canting}"

if ! command -v mysql >/dev/null 2>&1; then
  echo "[init] 找不到 mysql 客户端，请先安装 MySQL 8 客户端并加入 PATH" >&2
  exit 1
fi

export MYSQL_PWD="$DB_PASSWORD"
MYSQL=(mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" --default-character-set=utf8mb4)

echo "[init] 建库（如不存在）：$DB_NAME @ $DB_HOST:$DB_PORT"
"${MYSQL[@]}" -e "CREATE DATABASE IF NOT EXISTS \`${DB_NAME}\` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;"

for i in 1 2 3 4 5 6; do
  for kind in schema seed; do
    f="$SQL_DIR/f${i}_${kind}.sql"
    if [[ -f "$f" ]]; then
      echo "[init] f${i}_${kind}.sql"
      "${MYSQL[@]}" "$DB_NAME" < "$f"
    else
      echo "[init] 跳过（文件不存在）：f${i}_${kind}.sql"
    fi
  done
done

echo "[init] 完成：库 $DB_NAME 已初始化（可重复执行）"
