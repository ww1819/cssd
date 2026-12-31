---
name: cssd-schema-dict
description: Applies CSSD schema changes through Flyway versioned scripts, keeps docs/sql in sync, and seeds dictionaries. Use when adding tables or columns, changing enums or status codes, or writing CSSD SQL.
---

# CSSD 迁库与字典

库表变更必须进 Flyway 版本脚本，并同步文档目录。细则见约定包 §2。

## 双目录

| 职责 | 路径 |
|------|------|
| 运行迁移 | `backend/cssd-app/src/main/resources/db/migration/V{n}__*.sql` |
| 文档对照 | `docs/sql/pgsql/` 同名同内容 |
| 建表 / 索引 / 种子 | `V1` 建表，`V2` 索引，`V3` 字典与参数，`V4` 演示主数据 |
| 后续增量 | 新版本号，禁止改已经执行过的旧脚本内容后指望自动重跑 |

新增脚本后，两边文件名、内容必须一致。已执行版本的 checksum 变了，Flyway 会拒绝启动。

## 字段对齐

增字段同次对齐：迁移脚本、实体字段、Mapper/查询、文档脚本。禁止只改实体不改库。

## 字典与中文

新增状态机、结果码时同一变更写入字典种子；页面显示中文，避免裸码。

## 新表通检

- UUID7 主键（`varchar(36)`），外键字符串。
- 继承审计列与 `is_deleted`；读接口过滤已删。
- 质量记录禁止物理删除。
- 可检索中文主数据按 §5.21 评估拼音简码。
- 业务表带 `org_id`，机构账号只读写本机构。
