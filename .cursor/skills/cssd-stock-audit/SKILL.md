---
name: cssd-stock-audit
description: Audits CSSD stock, distribution, department inventory, stock count, isolate, and return paths for status and quantity errors. Use when scanning warehouse or department stock logic, or when stock lists disagree with bills.
---

# CSSD 库存与在库审计

只读扫描。用户未确认前不要改过账或隔离代码。

## 何时读

- 用户要求检查库存、盘点、发放、签收、退库或隔离。
- 复核入库、库存查询、盘点、科室二级库、退库、发放有改动。
- 库存数量与包实例状态对不上。

## 扫描清单

1. 发放：未放行、未入库（`need_store=1`）、过期、召回、隔离、监测失败的包不得出库。
2. 状态：包实例状态变更是否先读后写，并发能否重复发放或重复签收。
3. 盘点审核：是否校验已审；更新是否带原状态条件。
4. 盈亏处理：是否可重复执行；盘亏是否隔离且写入操作人。
5. 已审盘点：服务端是否拒绝删除和修改。
6. 科室二级库：签收后才入库；退库是否只允许未使用、未过期、未隔离的包。
7. 一次性批次：禁用或过期后，发放与术前是否拦截。
8. 机构：库存查询是否按 `org_id` 过滤。
9. 数量：打散回收剩余 `qty - packed_qty` 是否在配包、作废时回写。

## 输出

按 P0/P1/P2 列表：现象、代码路径、对库存或追溯的影响。P0 须本会话亲自读过代码。已核对为安全的路径单独列出。
