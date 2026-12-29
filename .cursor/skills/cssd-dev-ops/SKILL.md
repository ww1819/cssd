---
name: cssd-dev-ops
description: Starts, stops, health-checks, and scans the CSSD local stack. Use when backend or Web is down, after backend changes that need a restart, or when running convention scans.
---

# CSSD 启停与扫描

## 端口与登录

- 后端：`cssd-app`，本机默认 `http://localhost:8081`。健康检查 `GET /api/health`。
- 前端：`frontend`，`http://localhost:5173`；Vite 代理 `/api` 须指向 8081。
- 容器整栈：前端 `http://localhost`，后端映射 `8080`。
- 库：PostgreSQL `cssd` / `cssd` / `cssd`，schema `cssd`。
- 登录：工号 `ADMIN`，密码 `123456`。
- 结构：启动时 Flyway 执行 `classpath:db/migration`。`docs/sql/pgsql/` 须与迁移目录同名同内容。

## 启停

- 依赖：在 `cssd/` 执行 `docker compose up -d postgres`。
- 后端：`scripts/start-backend.ps1`，或 `mvn -f backend/pom.xml -DskipTests spring-boot:run -pl cssd-app -am`。
- 前端：在 `frontend` 先 `npm install`，再 `npm run dev`。
- 改后端后须重启实际改过的进程；禁止对着旧进程验收。
- PostgreSQL 须先可用。

## 扫描

- 只读：`python tools/scan_conventions.py`。
- 缺表缺列：先对 Flyway 版本和两边脚本，再看 ERROR 栈。
- 库存、盘点、隔离：读 `cssd-stock-audit`。
- 写冒烟只落可回滚测试单据；禁止默认清掉医院在用追溯数据。

## 本机注意

- PowerShell 下含中文 SQL 用 UTF8 文件执行，勿在 `-c` 里嵌套乱码。
- 页面打不开或接口 500，先查缺表缺列，再猜业务。
- 细则见 `docs/local-dev.md`。
