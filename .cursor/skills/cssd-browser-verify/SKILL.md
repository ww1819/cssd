---
name: cssd-browser-verify
description: Verifies CSSD Web UI changes in the browser end to end, including login, menu navigation, view-only dialogs, and lists. Use when implementing or fixing Web layout, routing, forms, lists, or rendered data.
---

# CSSD 浏览器验收

改了 Web 的界面、布局、路由、状态或展示数据后，须在浏览器按真实用户路径走通，再宣布完成。单张截图不算验收。

## 准备

- Web：`http://localhost:5173/`。本机后端：`http://localhost:8081`。
- 登录：工号 `ADMIN`，密码 `123456`。核包须换 `OP002`，且不得与配包人相同。
- 路由是 hash：登录页为 `/#/login`。
- 视口建议 1600×900。结束后清设备指标并 unlock。
- 用侧栏菜单或 SPA 路由进入深层页。

## 操作

1. 走通本次改动的主路径：打开、填写、提交、再打开核对。
2. 核对其它读取同一状态的页面。
3. 覆盖空态、错误态、查看态。查看态不得留下新增、修改、删除及明细写入口。
4. 状态须中文；科室/器械包/设备/厂家须「编码 名称」。
5. 验收默认只读业务数据；写操作须用可回滚的测试单据。机构账号不得看到其他机构数据。

## 本系统交互

- Element Plus 下拉若 `browser_click` 被拦截，改 DOM click。
- 菜单是侧栏加悬停分组，不要只靠地址栏猜路径。

## 无法用浏览器时

用测试、curl 或渲染脚本做最接近的替代，并说明未能在浏览器核到的部分。
