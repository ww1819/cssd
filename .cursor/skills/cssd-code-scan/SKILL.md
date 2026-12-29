---
name: cssd-code-scan
description: Runs the CSSD read-only convention scan and records findings into docs/问题需求追踪记录.md. Use when the user asks for 代码扫描, convention scan, or a baseline check before more feature work.
---

# CSSD 代码扫描

只读。用户未要求修复时，只登记问题，不改业务代码。

## 步骤

1. 在 `cssd/` 执行 `python tools/scan_conventions.py`。
2. 对脚本标出的 P0/P1，亲自打开对应代码或脚本核对，避免把软删 `deleteById` 误判成物理删除。实体继承 `BaseEntity` 且带 `@TableLogic` 时，`deleteById` 是软删。
3. 把确认的问题写入 `docs/问题需求追踪记录.md` 第 2 章，并在第 7 章留一行。
4. 向用户报告：扫描范围、P0/P1/P2、已核对为安全的项、未连库或未跑浏览器的部分。

## 扫描覆盖

- `docs/sql/pgsql` 与 Flyway 迁移是否同名同内容
- 自增主键、裸 `DELETE FROM`
- 实体是否继承 `BaseEntity`
- 后端是否有测试
- 盘点审核是否先读后写
- 占位菜单、文档端口与迁移版本说明是否过期
