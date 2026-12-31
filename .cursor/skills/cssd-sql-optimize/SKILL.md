---
name: cssd-sql-optimize
description: Optimizes CSSD PostgreSQL queries with a measure-first EXPLAIN workflow, covering N+1 reads, list joins, and index changes through Flyway scripts. Use when tuning SQL, reading EXPLAIN plans, fixing slow APIs, or adding indexes.
---

# CSSD SQL 优化

先测量再改写。约定包与 `cssd-schema-dict` 优先。借鉴公开 PostgreSQL 优化流程，但不整包导入外部 Skill。

## 步骤

1. **定位**：确认慢在哪条 SQL、调用次数和总耗时。循环里的单条查询优先于单次大 SQL。
2. **取证**：只读语句用 `EXPLAIN (ANALYZE, BUFFERS)`。写语句只用 `EXPLAIN`，或放在会回滚的事务里。
3. **诊断**：看 Seq Scan、行数估计偏差、Nested Loop 放大、磁盘排序、以及 Java 侧按 ID 逐条查询。
4. **改写**：优先消除 N+1、让条件可走索引、列表先分页再对本页补名称。一次只改一类问题。
5. **索引**：有计划证据后再加。写入新的 Flyway 版本，并同步 `docs/sql/pgsql/`。
6. **复核**：重跑计划或接口耗时。测例须覆盖正常路径和空集合。

## 本库约束

- 库：PostgreSQL，schema `cssd`。读接口过滤已软删，并带机构范围。
- 含中文 SQL 用 UTF8 文件执行。
- 禁止未看计划就加索引。
- 库存、盘点、隔离相关 SQL 改写须同时满足库存过账约定。
