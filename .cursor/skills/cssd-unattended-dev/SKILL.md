---
name: cssd-unattended-dev
description: Runs one CSSD unattended development cycle by picking a single ready backlog item and delivering it with the existing convention skills. Use when the user asks for 无人值守, 自动开发, or 领取下一条待开发项.
---

# CSSD 无人值守开发

约定包 §1、`.cursor/rules/requirements-delivery-flow.mdc` 优先。本 Skill 只调度，不改交付顺序。

## 何时触发

仅当用户明确要求无人值守、自动开发或领取下一条待开发项时执行。普通「继续」仍按当前未完成任务续作。

## 固定口径

- 一次只做 **1** 条，做完即停。禁止同一轮再领下一条。
- 不自动 commit、不 push、不合并、不开 PR。
- 不整包导入公开 Skill 合集。

## 领取

1. 读 `docs/问题需求追踪记录.md` 第 4 章。
2. 跳过口径未定或有外部前置的项（待确认、待定、本期不做、真联调、院方、模板、密钥、HIS 真接口、PDA 客户端等）。
3. 口径已定：来源能链到已确认定稿，或摘要已写清可验收范围。
4. 排序：P0 → P1 → P2；同优先级按第 4 章表序。取第一条。
5. 领取前按 `cssd-requirements-review` 再审查。有歧义或需产品拍板：立即停，不改业务代码。
6. 质量拦截、召回、库存类缺陷优先，但未确认修复方案时只报告不改代码。

若没有可领项：报告跳过原因后停止。

## 交付一条

1. 审查通过后，把本条定稿写入追踪记录（若尚未有对应定稿）。
2. 按文档开发。
3. 读 `cssd-delivery-qa` 收口。
4. 改库表读 `cssd-schema-dict`；改 SQL 读 `cssd-sql-optimize`；需启停读 `cssd-dev-ops`；改界面读 `cssd-browser-verify`；改库存读 `cssd-stock-audit`。
5. 回写第 4 章状态与交付说明。

## 停机

做完本条、审查未通过、测例无法修绿、或环境阻塞时停止。向用户报告：领取了哪一条、做了什么、未提交、下一条候选是什么。等待用户再次指示。
