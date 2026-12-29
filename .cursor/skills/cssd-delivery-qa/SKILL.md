---
name: cssd-delivery-qa
description: Runs CSSD delivery self-check in the required order: CRUD and interaction gap scan, baseline check, then tests including error cases. Use when finishing a feature, fixing a defect, or preparing delivery writeback for the CSSD backend or Web.
---

# CSSD 交付自检

顺序固定，不得跳过测例直接标完成。细则见约定包 §1 / §7，以及追踪记录第 5 章。

## 固定顺序

1. **CRUD / 交互缺口扫描并修补**
   - 后端：列表/详情、创建、更新、删除、校验、权限、软删、机构隔离、关联约束、错误返回；读接口过滤已软删。
   - 前端：操作入口、表单/弹窗、只读与可编边界、按钮显隐、提示、字典/外键中文、与 API 契约一致。
   - 「查看」须真只读；业务单据须齐新增、修改、查看，有明细的还须齐明细增删改。
   - 状态/枚举须中文；科室/器械包/设备/厂家须「编码 名称」。
2. **基线检查**
   - `python tools/scan_conventions.py`。
   - 库表变更须同时写入 `docs/sql/pgsql/` 与 `backend/cssd-app/src/main/resources/db/migration/`，版本号一致。
   - 改库存、盘点、隔离、发放继续读 `cssd-stock-audit`。
3. **补全测例并跑通**
   - 须含异常与错误处理（重复审核、未放行发放、配包人核包同一人、已审删除、越权、跨机构）。
   - 失败修到绿再收口。
   - PowerShell 下 Maven `-Dtest=A,B` 的逗号须加引号。

## 收口

- 改过界面或交互时，继续读 `cssd-browser-verify`。
- 需要启停、健康检查、扫描时，继续读 `cssd-dev-ops`。
- 发现缺口当场修补后再结束。
- 追踪记录状态改为已完成；缺口入 BACKLOG 须点名。
- 用户未要求时不要 commit。无人值守跑完同样不自动提交。
