---
name: cssd-requirements-review
description: Reviews CSSD requirements before coding, clarifies ambiguity, writes confirmed specs into docs/问题需求追踪记录.md, and dual-writes reusable conventions. Use when the user asks to add, change, introduce, or evaluate a feature, workflow, skill, or convention, or when a request is still unconfirmed.
---

# CSSD 需求审查

约定包 §1 与 `.cursor/rules/requirements-delivery-flow.mdc` 优先。本 Skill 只写审查步骤，不改交付顺序。

## 何时先停

有风险、歧义、漏洞或与现有架构冲突时，先提醒并澄清，**不要直接开发**。质量拦截、条码、放行、召回、库存隔离相关需求须对照 `docs/xdzs-requirements.md` 第 1 章。

## 步骤

1. 判断需求是否合理、可落地。
2. 主需求本身 OK、但常连带相邻能力时，主动提醒衍生项；确认后再写入文档或第 4 章待开发池。
3. 适合固化为约定时，确认后写入 `docs/reusable-engineering-conventions.md`。
4. 同一思路可提升其他模块时，先提示范围；确认后再批量修补。
5. 用户确认后，把定稿写入 `docs/问题需求追踪记录.md` 对应章节，规则回写 `docs/xdzs-requirements.md`，再开发。
6. 合理但暂缓的需求记入第 4 章，编号 `BACKLOG-{模块}-{序号}`。

## 禁止

- 未确认就改业务代码。
- 用外部工作流替换「审查 → 文档 → 开发 → 自检」。
- 整包导入公开 Skill 合集。
- 按客户方案书的界面、标签尺寸、模块名实现。
- 无人值守领取时绕过本审查。口径不清就停。

## 咨询类请求

只问方案或可行性、且未要求改系统时：答复结论即可，不写文档、不改代码。
