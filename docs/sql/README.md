# CSSD 迁库脚本

运行迁移以 `backend/cssd-app/src/main/resources/db/migration/` 为准。  
`docs/sql/pgsql/` 必须与上述目录**同名同内容**，供对照和评审，启动时不会直接执行文档目录。

当前版本：**V1～V75**，版本号连续，无缺口。已执行过的脚本禁止改内容；结构变更只追加新版本。

核对：

```powershell
python tools/scan_conventions.py
python tools/check_sql_sync.py
```

本机库 `cssd` 的 Flyway 历史在 `public.flyway_schema_history`。开发库校验失败时，按 `docs/local-dev.md` 清卷重跑，不要改已执行脚本后指望自动重跑。

## 槽位

| 版本 | 职责 |
|------|------|
| V1 | 全量建表，主键 UUID7 `varchar(36)` |
| V2 | 索引 |
| V3 | 登录、字典、系统参数、打印模板种子 |
| V4 | 演示主数据 |
| V5～V75 | 增量结构、隔离字段、业务单据与成本表 |

本系统按 Flyway 版本化增量维护，不把已发布的 V5+ 改写成 SPD 风格的 `R__` 补列槽。

## 版本目录

| 版本 | 文件 | 说明 |
|------|------|------|
| V1 | `V1__cssd_tables.sql` | 全量建表 |
| V2 | `V2__cssd_indexes.sql` | 索引 |
| V3 | `V3__cssd_auth_dict_config.sql` | 登录账号、单号序列、字典、系统参数、打印模板 |
| V4 | `V4__cssd_demo_master.sql` | 闭环演示主数据 |
| V5 | `V5__cssd_campus_org_fields.sql` | 组织机构扩展字段 |
| V6 | `V6__cssd_staff_profile_fields.sql` | 人员档案扩展 |
| V7 | `V7__cssd_campus_org_id.sql` | 院区归属组织机构 |
| V8 | `V8__cssd_area.sql` | 院区独立表 |
| V9 | `V9__cssd_dept_profile_fields.sql` | 科室扩展字段 |
| V10 | `V10__cssd_auth_menu_auth.sql` | 登录账号菜单授权 |
| V11 | `V11__cssd_campus_menu_auth.sql` | 组织机构菜单授权 |
| V12 | `V12__cssd_staff_org_scope.sql` | 人员归属组织机构 |
| V13 | `V13__cssd_warehouse.sql` | 仓库 |
| V14 | `V14__cssd_staff_contact_fields.sql` | 人员联系信息 / 用户类型 |
| V15 | `V15__cssd_staff_user_type_defaults.sql` | 用户类型默认值 |
| V16 | `V16__cssd_auth_password_plain.sql` | 登录账号保留明文密码 |
| V17 | `V17__cssd_auth_dept_warehouse.sql` | 人员科室 / 仓库权限 |
| V18 | `V18__cssd_vendor_mfr_org_profile.sql` | 供应商 / 厂家机构隔离 |
| V19 | `V19__cssd_device_org_profile.sql` | 设备机构隔离 |
| V20 | `V20__cssd_device_maintain_cert.sql` | 设备维保与资质 |
| V21 | `V21__cssd_device_vendor_mfr.sql` | 设备厂家 / 供应商 |
| V22 | `V22__cssd_device_brand_reg.sql` | 设备品牌与注册证 |
| V23 | `V23__cssd_device_card_ext.sql` | 设备资产卡片扩展 |
| V24 | `V24__cssd_unit.sql` | 计量单位 |
| V25 | `V25__cssd_device_operator_id.sql` | 设备操作责任人 |
| V26 | `V26__cssd_vendor_types.sql` | 供应商类型 |
| V27 | `V27__cssd_instrument_org_profile.sql` | 器械档案机构隔离 |
| V28 | `V28__cssd_pack_template_org_profile.sql` | 器械包档案机构隔离 |
| V29 | `V29__cssd_instrument_images_attachments.sql` | 器械图片附件 |
| V30 | `V30__cssd_instrument_profile_ext.sql` | 器械扩展字段 |
| V31 | `V31__cssd_instrument_udi.sql` | 器械 UDI |
| V32 | `V32__cssd_instrument_unit.sql` | 器械计量单位 |
| V33 | `V33__cssd_vendor_profile_ext.sql` | 供应商扩展字段 |
| V34 | `V34__cssd_recycle_keep_latest.sql` | 回收审批演示数据清理 |
| V35 | `V35__cssd_recycle_bill_parties.sql` | 回收单当事人 |
| V36 | `V36__cssd_pack_template_images.sql` | 器械包图片 |
| V37 | `V37__cssd_device_ledger_ext.sql` | 设备台账扩展 |
| V38 | `V38__cssd_biz_org_scope.sql` | 业务单据补 `org_id` |
| V39 | `V39__cssd_device_wash_program.sql` | 清洗设备默认程序 |
| V40 | `V40__cssd_pack_instance_register_fields.sql` | 包装登记扩展字段 |
| V41 | `V41__cssd_ster_method_normal.sql` | 灭菌方式增加常温 |
| V42 | `V42__cssd_ster_load_dates.sql` | 灭菌装载 / 开始时间 |
| V43 | `V43__cssd_ster_load_review.sql` | 监测复核人与时间 |
| V44 | `V44__cssd_pack_instance_isolate.sql` | 库存隔离 |
| V45 | `V45__cssd_ster_load_store.sql` | 复核入库状态 |
| V46 | `V46__cssd_ster_load_count.sql` | 锅次盘点状态 |
| V47 | `V47__cssd_stock_count_bill.sql` | 库存盘点单 |
| V48 | `V48__cssd_stock_count_warehouse.sql` | 盘点单仓库 |
| V49 | `V49__cssd_ster_load_store_warehouse.sql` | 入库仓库 |
| V50 | `V50__cssd_stock_count_item_count_qty.sql` | 盘点数量分列 |
| V51 | `V51__cssd_stock_count_item_counted_flag.sql` | 是否已盘点 |
| V52 | `V52__cssd_stock_count_profit_loss.sql` | 盘点盈亏处理 |
| V53 | `V53__cssd_apply_form_no.sql` | 发放申请单号 |
| V54 | `V54__cssd_apply_warehouse.sql` | 发放申请仓库 |
| V55 | `V55__cssd_apply_urgent_surgery_phone.sql` | 申领加急 / 手术日期 / 电话 |
| V56 | `V56__cssd_apply_source_apply.sql` | 发放引用科室申领单 |
| V57 | `V57__cssd_use_reg_fields.sql` | 使用登记补充字段 |
| V58 | `V58__cssd_use_reg_scanner.sql` | 使用登记扫描人 |
| V59 | `V59__cssd_stock_count_kind.sql` | 仓库 / 科室盘点区分 |
| V60 | `V60__cssd_apply_surgery_cancel.sql` | 手术取消标记 |
| V61 | `V61__cssd_return_apply.sql` | 科室退库申请 |
| V62 | `V62__cssd_return_reason.sql` | 退库原因 |
| V63 | `V63__cssd_return_verify_dest.sql` | 退库核验去向 |
| V64 | `V64__cssd_return_verify_info.sql` | 退库接收与核验信息 |
| V65 | `V65__cssd_adverse_event.sql` | 不良事件 |
| V66 | `V66__cssd_adverse_event_form.sql` | 不良事件表单字段 |
| V67 | `V67__cssd_recall_list_fields.sql` | 召回列表字段 |
| V68 | `V68__cssd_recall_create_form.sql` | 发起召回表单 |
| V69 | `V69__cssd_recall_dispose.sql` | 召回处置 |
| V70 | `V70__cssd_pack_cost.sql` | 包成本测算 |
| V71 | `V71__cssd_dept_charge.sql` | 科室计费明细 |
| V72 | `V72__cssd_workload_bill.sql` | 绩效工作量单 |
| V73 | `V73__cssd_cost_ledger.sql` | 成本核算台账 |
| V74 | `V74__cssd_qc_sample.sql` | 无菌物品质量抽查 |
| V75 | `V75__cssd_pack_return.sql` | 供应中心退包登记 |

新增版本时：先写 Flyway 目录，再复制到 `docs/sql/pgsql/`，并在本表追加一行。
