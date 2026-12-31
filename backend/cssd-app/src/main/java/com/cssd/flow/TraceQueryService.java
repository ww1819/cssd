package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdApplyBill;
import com.cssd.infra.entity.CssdDistBill;
import com.cssd.infra.entity.CssdMonitor;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPackInstanceItem;
import com.cssd.infra.entity.CssdPrintLog;
import com.cssd.infra.entity.CssdRecall;
import com.cssd.infra.entity.CssdRecycleBill;
import com.cssd.infra.entity.CssdSterLoad;
import com.cssd.infra.entity.CssdUseCheck;
import com.cssd.infra.entity.CssdUseCheckItem;
import com.cssd.infra.entity.CssdWashBatch;
import com.cssd.infra.mapper.CssdApplyBillMapper;
import com.cssd.infra.mapper.CssdDistBillMapper;
import com.cssd.infra.mapper.CssdMonitorMapper;
import com.cssd.infra.mapper.CssdPackInstanceItemMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackTemplateMapper;
import com.cssd.infra.mapper.CssdPrintLogMapper;
import com.cssd.infra.mapper.CssdRecallMapper;
import com.cssd.infra.mapper.CssdRecycleBillMapper;
import com.cssd.infra.mapper.CssdSterLoadMapper;
import com.cssd.infra.mapper.CssdUseCheckItemMapper;
import com.cssd.infra.mapper.CssdUseCheckMapper;
import com.cssd.infra.mapper.CssdWashBatchMapper;
import com.cssd.security.OrgScope;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class TraceQueryService {
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final CssdPackInstanceMapper instanceMapper;
    private final CssdPackInstanceItemMapper itemMapper;
    private final CssdRecycleBillMapper recycleBillMapper;
    private final CssdWashBatchMapper washBatchMapper;
    private final CssdSterLoadMapper loadMapper;
    private final CssdMonitorMapper monitorMapper;
    private final CssdApplyBillMapper applyBillMapper;
    private final CssdDistBillMapper distBillMapper;
    private final CssdUseCheckMapper useCheckMapper;
    private final CssdUseCheckItemMapper useCheckItemMapper;
    private final CssdRecallMapper recallMapper;
    private final CssdPackTemplateMapper templateMapper;
    private final CssdPrintLogMapper printLogMapper;
    private final OrgScope orgScope;

    public TraceQueryService(CssdPackInstanceMapper instanceMapper, CssdPackInstanceItemMapper itemMapper,
                             CssdRecycleBillMapper recycleBillMapper, CssdWashBatchMapper washBatchMapper,
                             CssdSterLoadMapper loadMapper, CssdMonitorMapper monitorMapper,
                             CssdApplyBillMapper applyBillMapper, CssdDistBillMapper distBillMapper,
                             CssdUseCheckMapper useCheckMapper, CssdUseCheckItemMapper useCheckItemMapper,
                             CssdRecallMapper recallMapper, CssdPackTemplateMapper templateMapper,
                             CssdPrintLogMapper printLogMapper, OrgScope orgScope) {
        this.instanceMapper = instanceMapper;
        this.itemMapper = itemMapper;
        this.recycleBillMapper = recycleBillMapper;
        this.washBatchMapper = washBatchMapper;
        this.loadMapper = loadMapper;
        this.monitorMapper = monitorMapper;
        this.applyBillMapper = applyBillMapper;
        this.distBillMapper = distBillMapper;
        this.useCheckMapper = useCheckMapper;
        this.useCheckItemMapper = useCheckItemMapper;
        this.recallMapper = recallMapper;
        this.templateMapper = templateMapper;
        this.printLogMapper = printLogMapper;
        this.orgScope = orgScope;
    }

    public Map<String, Object> byCode(String code) {
        return byCode(code, null);
    }

    public Map<String, Object> byCode(String code, String loadId) {
        String q = code == null ? "" : code.trim();
        if (q.isEmpty()) {
            throw new BizException("请输入包唯一码 / RFID / 灭菌批次号");
        }
        List<CssdPackInstance> loadMatches = List.of();
        CssdPackInstance inst = findFirst(scopedInstance()
                .eq(CssdPackInstance::getBarcode, q)
                .orderByDesc(CssdPackInstance::getCreatedAt));
        if (inst == null) {
            inst = findFirst(scopedInstance()
                    .eq(CssdPackInstance::getRfidUid, q)
                    .orderByDesc(CssdPackInstance::getCreatedAt));
        }
        if (inst == null) {
            loadMatches = instanceMapper.selectList(scopedInstance()
                    .eq(CssdPackInstance::getSterLoadNo, q)
                    .orderByAsc(CssdPackInstance::getBarcode));
            if (!loadMatches.isEmpty()) {
                inst = loadMatches.get(0);
            }
        }
        if (inst == null) {
            CssdSterLoad load = findFirstLoad(scopedLoad()
                    .eq(CssdSterLoad::getLoadNo, q)
                    .orderByDesc(CssdSterLoad::getCreatedAt));
            if (load != null) {
                loadMatches = instanceMapper.selectList(scopedInstance()
                        .eq(CssdPackInstance::getSterLoadId, load.getId())
                        .orderByAsc(CssdPackInstance::getBarcode));
                if (!loadMatches.isEmpty()) {
                    inst = loadMatches.get(0);
                }
            }
        }
        if (inst == null) {
            throw new BizException("未找到该包唯一码 / RFID / 灭菌批次号对应实例");
        }
        orgScope.requireAccess(inst.getOrgId());
        return assemble(inst, loadId, loadMatches);
    }

    private Map<String, Object> assemble(CssdPackInstance inst, String loadId, List<CssdPackInstance> loadMatches) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("instance", inst);
        List<CssdPackInstanceItem> items = itemMapper.selectList(new LambdaQueryWrapper<CssdPackInstanceItem>()
                .eq(CssdPackInstanceItem::getInstanceId, inst.getId())
                .orderByAsc(CssdPackInstanceItem::getLineNo));
        data.put("items", items);
        CssdRecycleBill recycle = null;
        if (inst.getRecycleBillId() != null) {
            recycle = recycleBillMapper.selectById(inst.getRecycleBillId());
            if (recycle != null) orgScope.requireAccess(recycle.getOrgId());
        }
        data.put("recycle", recycle);
        CssdWashBatch wash = null;
        if (inst.getWashBatchId() != null) {
            wash = washBatchMapper.selectById(inst.getWashBatchId());
            if (wash != null) orgScope.requireAccess(wash.getOrgId());
        }
        data.put("wash", wash);
        String sterLoadId = (loadId != null && !loadId.isBlank()) ? loadId : inst.getSterLoadId();
        CssdSterLoad load = null;
        List<CssdMonitor> monitors = List.of();
        if (sterLoadId != null) {
            load = loadMapper.selectById(sterLoadId);
            if (load != null) {
                orgScope.requireAccess(load.getOrgId());
            }
            data.put("sterLoad", load);
            monitors = monitorMapper.selectList(new LambdaQueryWrapper<CssdMonitor>()
                    .eq(CssdMonitor::getLoadId, sterLoadId));
            data.put("monitors", monitors);
            data.put("sameLoad", instanceMapper.selectList(scopedInstance()
                    .eq(CssdPackInstance::getSterLoadId, sterLoadId)
                    .orderByAsc(CssdPackInstance::getBarcode)));
        }
        CssdApplyBill apply = null;
        if (inst.getApplyBillId() != null) {
            apply = applyBillMapper.selectById(inst.getApplyBillId());
            if (apply != null) orgScope.requireAccess(apply.getOrgId());
        }
        data.put("apply", apply);
        CssdDistBill dist = null;
        if (inst.getDistBillId() != null) {
            dist = distBillMapper.selectById(inst.getDistBillId());
            if (dist != null) orgScope.requireAccess(dist.getOrgId());
        }
        data.put("dist", dist);
        List<CssdUseCheck> useChecks = loadUseChecks(inst.getId());
        data.put("useChecks", useChecks);
        CssdUseCheck useCheck = useChecks.isEmpty() ? null : useChecks.get(0);

        long printCount = printLogMapper.selectCount(new LambdaQueryWrapper<CssdPrintLog>()
                .eq(CssdPrintLog::getInstanceId, inst.getId()));

        List<Map<String, Object>> steps = buildSteps(inst, recycle, wash, load, dist, useCheck, monitors);
        Map<String, Object> header = buildHeader(inst, monitors);
        data.put("header", header);
        data.put("steps", steps);
        data.put("nodeDetails", buildNodeDetails(inst, recycle, wash, load, dist, apply, useCheck, monitors));
        data.put("itemRows", buildItemRows(items, inst, header));
        data.put("related", buildRelated(inst, recycle, wash, load, dist, apply, useCheck, monitors, printCount, steps));
        data.put("currentNodeKey", currentNodeKey(steps));
        if (loadMatches != null && loadMatches.size() > 1) {
            List<Map<String, Object>> matches = new ArrayList<>();
            for (CssdPackInstance row : loadMatches) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", row.getId());
                m.put("barcode", row.getBarcode());
                m.put("templateName", row.getTemplateName());
                m.put("statusLabel", statusLabel(row.getStatus()));
                matches.add(m);
            }
            data.put("loadMatches", matches);
        }
        return data;
    }

    private List<CssdUseCheck> loadUseChecks(String instanceId) {
        List<CssdUseCheckItem> lines = useCheckItemMapper.selectList(new LambdaQueryWrapper<CssdUseCheckItem>()
                .eq(CssdUseCheckItem::getInstanceId, instanceId));
        if (lines.isEmpty()) return List.of();
        Set<String> ids = new LinkedHashSet<>();
        for (CssdUseCheckItem line : lines) {
            if (line.getCheckId() != null && !line.getCheckId().isBlank()) ids.add(line.getCheckId());
        }
        if (ids.isEmpty()) return List.of();
        return useCheckMapper.selectList(new LambdaQueryWrapper<CssdUseCheck>()
                .in(CssdUseCheck::getId, ids)
                .orderByDesc(CssdUseCheck::getCheckedAt));
    }

    private Map<String, Object> buildHeader(CssdPackInstance inst, List<CssdMonitor> monitors) {
        boolean abnormal = isAbnormal(inst, monitors);
        Map<String, Object> h = new LinkedHashMap<>();
        h.put("barcode", nvl(inst.getBarcode()));
        h.put("rfidUid", nvl(inst.getRfidUid()));
        h.put("templateName", nvl(inst.getTemplateName()));
        h.put("packCategory", nvl(inst.getPackCategory()));
        h.put("packCategoryLabel", packCategoryLabel(inst.getPackCategory()));
        h.put("sterLoadNo", nvl(inst.getSterLoadNo()));
        h.put("expireDate", inst.getExpireDate() == null ? "—" : inst.getExpireDate().format(D));
        h.put("status", nvl(inst.getStatus()));
        h.put("statusLabel", statusLabel(inst.getStatus()));
        h.put("traceOk", !abnormal);
        h.put("traceLabel", abnormal ? "追溯异常" : "追溯正常");
        return h;
    }

    private List<Map<String, Object>> buildItemRows(List<CssdPackInstanceItem> items, CssdPackInstance inst,
                                                    Map<String, Object> header) {
        String itemStatus = Boolean.TRUE.equals(header.get("traceOk")) ? "正常" : "异常";
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CssdPackInstanceItem item : items) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("instrumentCode", nvl(item.getInstrumentCode()));
            row.put("instrumentName", nvl(item.getInstrumentName()));
            row.put("spec", firstNonBlank(item.getSpec(), item.getModel()));
            row.put("qty", item.getActualQty() != null ? item.getActualQty() : (item.getQty() == null ? 0 : item.getQty()));
            row.put("traceStatus", itemStatus);
            rows.add(row);
        }
        return rows;
    }

    private Map<String, Object> buildRelated(CssdPackInstance inst, CssdRecycleBill recycle, CssdWashBatch wash,
                                             CssdSterLoad load, CssdDistBill dist, CssdApplyBill apply,
                                             CssdUseCheck useCheck, List<CssdMonitor> monitors,
                                             long printCount, List<Map<String, Object>> steps) {
        List<Map<String, String>> deviceRows = new ArrayList<>();
        addRelatedRow(deviceRows, "清洗设备", deviceText(
                wash == null ? null : wash.getDeviceName(),
                wash == null ? null : firstNonBlank(wash.getDeviceNo(), wash.getDeviceCode())));
        addRelatedRow(deviceRows, "灭菌设备", deviceText(
                load == null ? inst.getDeviceName() : firstNonBlank(load.getDeviceName(), inst.getDeviceName()),
                load == null ? inst.getDeviceNo() : firstNonBlank(load.getDeviceNo(), inst.getDeviceNo())));
        List<Map<String, String>> staffRows = new ArrayList<>();
        addRelatedRow(staffRows, "回收人员", recycle == null ? null : firstNonBlank(recycle.getRecycStaffName(), recycle.getReceiverName()));
        addRelatedRow(staffRows, "清洗人员", wash == null ? null : wash.getOperatorName());
        addRelatedRow(staffRows, "配包人员", inst.getPackerName());
        addRelatedRow(staffRows, "核包人员", firstNonBlank(inst.getCheckerName(), inst.getReviewerName()));
        addRelatedRow(staffRows, "灭菌人员", load == null ? null : load.getOperatorName());
        addRelatedRow(staffRows, "复核人员", load == null ? inst.getReleaseStaffName() : firstNonBlank(load.getReviewStaffName(), inst.getReleaseStaffName()));
        addRelatedRow(staffRows, "入库人员", firstNonBlank(inst.getStoreStaffName(), load == null ? null : load.getStoreStaffName()));
        addRelatedRow(staffRows, "发放人员", dist == null ? null : dist.getDistStaffName());
        addRelatedRow(staffRows, "签收人员", dist == null ? null : dist.getReceiverName());
        addRelatedRow(staffRows, "使用核查", useCheck == null ? null : useCheck.getCheckerName());
        List<Map<String, String>> qualityRows = new ArrayList<>();
        if (wash != null) addRelatedRow(qualityRows, "清洗检测", resultLabel(wash.getCheckResult()), toneOf(wash.getCheckResult()));
        if (inst.getPackResult() != null) addRelatedRow(qualityRows, "包装结果", resultLabel(inst.getPackResult()), toneOf(inst.getPackResult()));
        if (load != null) {
            addRelatedRow(qualityRows, "物理监测", physLabel(load), toneOf(physLabel(load)));
            addRelatedRow(qualityRows, "化学监测", resultLabel(firstNonBlank(load.getChemResult(), chemFromMonitors(monitors))),
                    toneOf(firstNonBlank(load.getChemResult(), chemFromMonitors(monitors))));
            addRelatedRow(qualityRows, "生物监测", resultLabel(firstNonBlank(load.getBioResult(), bioFromMonitors(monitors))),
                    toneOf(firstNonBlank(load.getBioResult(), bioFromMonitors(monitors))));
        } else {
            for (CssdMonitor m : monitors) {
                addRelatedRow(qualityRows, monitorKindLabel(m.getMonitorKind()), resultLabel(m.getResultCode()), toneOf(m.getResultCode()));
            }
        }
        int doneCount = 0;
        String currentStep = "—";
        for (Map<String, Object> step : steps) {
            if (Boolean.TRUE.equals(step.get("done"))) doneCount++;
            if (Boolean.TRUE.equals(step.get("current"))) currentStep = String.valueOf(step.get("title"));
        }
        List<Map<String, String>> auditRows = new ArrayList<>();
        addRelatedRow(auditRows, "当前节点", currentStep);
        addRelatedRow(auditRows, "已完成节点", doneCount + " / " + steps.size());
        addRelatedRow(auditRows, "当前状态", statusLabel(inst.getStatus()));
        addRelatedRow(auditRows, "打印记录", printCount + " 次");
        if (apply != null) addRelatedRow(auditRows, "申领科室", apply.getDeptName());
        if (useCheck != null || !isBlank(inst.getPatientName())) {
            addRelatedRow(auditRows, "使用患者", firstNonBlank(useCheck == null ? null : useCheck.getPatientName(), inst.getPatientName()));
        }

        List<Map<String, Object>> groups = new ArrayList<>();
        groups.add(relatedGroup("设备信息", deviceRows));
        groups.add(relatedGroup("操作人员", staffRows));
        groups.add(relatedGroup("质量记录", qualityRows));
        groups.add(relatedGroup("过程记录", auditRows));

        Map<String, Object> related = new LinkedHashMap<>();
        related.put("groups", groups);
        related.put("devices", joinRelated(deviceRows));
        related.put("staffs", joinRelated(staffRows));
        related.put("quality", joinRelated(qualityRows));
        related.put("audit", joinRelated(auditRows));
        related.put("patient", useCheck == null ? nvl(inst.getPatientName()) : firstNonBlank(useCheck.getPatientName(), inst.getPatientName()));
        related.put("applyDept", apply == null ? nvl(inst.getLocDeptName()) : nvl(apply.getDeptName()));
        return related;
    }

    private Map<String, Object> relatedGroup(String title, List<Map<String, String>> rows) {
        Map<String, Object> g = new LinkedHashMap<>();
        g.put("title", title);
        g.put("rows", rows.isEmpty() ? List.of(relatedRow("说明", "暂无记录", "")) : rows);
        return g;
    }

    private void addRelatedRow(List<Map<String, String>> rows, String label, String value) {
        addRelatedRow(rows, label, value, "");
    }

    private void addRelatedRow(List<Map<String, String>> rows, String label, String value, String tone) {
        if (isBlank(value) || "—".equals(value)) return;
        rows.add(relatedRow(label, value, tone));
    }

    private Map<String, String> relatedRow(String label, String value, String tone) {
        Map<String, String> row = new LinkedHashMap<>();
        row.put("label", label);
        row.put("value", isBlank(value) ? "—" : value);
        row.put("tone", tone == null ? "" : tone);
        return row;
    }

    private String joinRelated(List<Map<String, String>> rows) {
        if (rows == null || rows.isEmpty()) return "—";
        List<String> parts = new ArrayList<>();
        for (Map<String, String> row : rows) {
            parts.add(row.get("label") + "：" + row.get("value"));
        }
        return String.join("；", parts);
    }

    private String deviceText(String name, String no) {
        if (isBlank(name) && isBlank(no)) return "";
        if (isBlank(no) || nvl(name).contains(no)) return firstNonBlank(name, no);
        if (isBlank(name)) return no;
        return name + "（" + no + "）";
    }

    private String toneOf(String result) {
        String label = resultLabel(result);
        if ("合格".equals(label)) return "pass";
        if ("不合格".equals(label)) return "fail";
        return "";
    }

    private List<Map<String, Object>> buildSteps(CssdPackInstance inst, CssdRecycleBill recycle, CssdWashBatch wash,
                                                 CssdSterLoad load, CssdDistBill dist, CssdUseCheck useCheck,
                                                 List<CssdMonitor> monitors) {
        String status = nvl(inst.getStatus());
        boolean recycled = recycle != null || inst.getRecycleBillId() != null;
        boolean washed = wash != null || inst.getWashBatchId() != null || statusIn(status, "washed", "checked", "in_ster", "ster_done", "released", "stored", "distributed", "received", "pre_checked", "used");
        boolean packed = inst.getPackedAt() != null || inst.getCheckedAt() != null || statusIn(status, "checked", "in_ster", "ster_done", "released", "stored", "distributed", "received", "pre_checked", "used", "packed");
        boolean loaded = load != null && (load.getLoadedAt() != null || load.getStartedAt() != null) || inst.getSterLoadId() != null;
        boolean sterilized = inst.getSterilizedAt() != null || (load != null && load.getFinishedAt() != null)
                || statusIn(status, "ster_done", "released", "stored", "distributed", "received", "pre_checked", "used", "ster_failed");
        boolean reviewed = (load != null && (load.getReviewedAt() != null || "reviewed".equals(load.getReviewStatus()) || "released".equals(load.getReleaseStatus())))
                || inst.getReleasedAt() != null
                || statusIn(status, "released", "stored", "distributed", "received", "pre_checked", "used");
        boolean stored = inst.getStoredAt() != null || statusIn(status, "stored", "distributed", "received", "pre_checked", "used");
        boolean issued = dist != null || inst.getDistBillId() != null || statusIn(status, "distributed", "received", "pre_checked", "used");
        boolean received = (dist != null && dist.getReceivedAt() != null) || statusIn(status, "received", "pre_checked", "used");
        boolean used = useCheck != null || statusIn(status, "pre_checked", "used");

        boolean sterWarn = "ster_failed".equals(status) || hasFailMonitor(monitors)
                || (load != null && (isFail(load.getBdResult()) || isFail(load.getPcdResult()) || isFail(load.getChemResult()) || isFail(load.getBioResult())));
        boolean packWarn = "fail".equalsIgnoreCase(nvl(inst.getPackResult()));
        boolean isolate = inst.getIsolateFlag() != null && inst.getIsolateFlag() == 1;
        boolean recalled = "recalled".equals(status);
        boolean expired = inst.getExpireDate() != null && inst.getExpireDate().isBefore(LocalDate.now())
                && statusIn(status, "released", "stored", "distributed", "received");

        List<Map<String, Object>> steps = new ArrayList<>();
        steps.add(step("recycle", "回收", recycled, false, 0,
                fmt(recycle == null ? null : recycle.getRecycAt()),
                recycle == null ? null : firstNonBlank(recycle.getRecycStaffName(), recycle.getReceiverName())));
        steps.add(step("wash", "清洗消毒", washed, wash != null && isFail(wash.getCheckResult()), 0,
                fmt(wash == null ? null : firstTime(wash.getFinishedAt(), wash.getCheckedAt(), wash.getStartedAt())),
                wash == null ? null : wash.getOperatorName()));
        steps.add(step("pack", "检查包装", packed, packWarn, packWarn ? 1 : 0,
                fmt(firstTime(inst.getCheckedAt(), inst.getPackedAt())),
                firstNonBlank(inst.getCheckerName(), inst.getPackerName())));
        steps.add(step("load", "灭菌装载", loaded, false, 0,
                fmt(load == null ? null : firstTime(load.getLoadedAt(), load.getStartedAt())),
                load == null ? null : load.getOperatorName()));
        steps.add(step("ster", "灭菌处理", sterilized, sterWarn, sterWarn ? Math.max(1, failCount(load, monitors)) : 0,
                fmt(firstTime(inst.getSterilizedAt(), load == null ? null : load.getFinishedAt(), load == null ? null : load.getSterStartedAt())),
                load == null ? null : load.getOperatorName()));
        steps.add(step("review", "冷却复核", reviewed, sterWarn && reviewed, 0,
                fmt(load == null ? inst.getReleasedAt() : firstTime(load.getReviewedAt(), load.getReleasedAt(), inst.getReleasedAt())),
                load == null ? inst.getReleaseStaffName() : firstNonBlank(load.getReviewStaffName(), inst.getReleaseStaffName())));
        steps.add(step("store", "无菌库存", stored, isolate || expired, (isolate ? 1 : 0) + (expired ? 1 : 0),
                fmt(inst.getStoredAt()),
                inst.getStoreStaffName()));
        steps.add(step("dist", "申领发放", issued, recalled, recalled ? 1 : 0,
                fmt(dist == null ? null : dist.getDistAt()),
                dist == null ? null : dist.getDistStaffName()));
        steps.add(step("receive", "科室签收", received, false, 0,
                fmt(dist == null ? null : dist.getReceivedAt()),
                dist == null ? null : dist.getReceiverName()));
        steps.add(step("use", "手术使用", used, false, 0,
                fmt(useCheck == null ? null : useCheck.getCheckedAt()),
                useCheck == null ? inst.getSurgeonName() : firstNonBlank(useCheck.getCheckerName(), useCheck.getSurgeonName(), inst.getSurgeonName())));
        markCurrent(steps);
        return steps;
    }

    private Map<String, Map<String, Object>> buildNodeDetails(CssdPackInstance inst, CssdRecycleBill recycle, CssdWashBatch wash,
                                                             CssdSterLoad load, CssdDistBill dist, CssdApplyBill apply,
                                                             CssdUseCheck useCheck, List<CssdMonitor> monitors) {
        Map<String, Map<String, Object>> details = new LinkedHashMap<>();
        details.put("recycle", node("回收节点明细", List.of(
                field("回收单号", recycle == null ? inst.getRecycleBillNo() : recycle.getBillNo()),
                field("来源科室", recycle == null ? inst.getOwnerDeptName() : recycle.getDeptName()),
                field("回收时间", fmt(recycle == null ? null : recycle.getRecycAt())),
                field("回收人员", recycle == null ? null : firstNonBlank(recycle.getRecycStaffName(), recycle.getReceiverName()))
        ), List.of()));
        details.put("wash", node("清洗消毒节点明细", List.of(
                field("清洗批次", wash == null ? inst.getWashBatchNo() : wash.getBatchNo()),
                field("清洗设备", wash == null ? null : firstNonBlank(wash.getDeviceName(), wash.getDeviceNo())),
                field("清洗程序", wash == null ? null : firstNonBlank(wash.getProgramName(), wash.getWashMode())),
                field("开始时间", fmt(wash == null ? null : wash.getStartedAt())),
                field("清洗检测", wash == null ? null : resultLabel(wash.getCheckResult())),
                field("操作人员", wash == null ? null : wash.getOperatorName())
        ), List.of()));
        details.put("pack", node("检查包装节点明细", List.of(
                field("配包人员", inst.getPackerName()),
                field("配包时间", fmt(inst.getPackedAt())),
                field("核包人员", firstNonBlank(inst.getCheckerName(), inst.getReviewerName())),
                field("核包时间", fmt(inst.getCheckedAt())),
                field("包装结果", resultLabel(inst.getPackResult()))
        ), List.of()));
        details.put("load", node("灭菌装载节点明细", List.of(
                field("灭菌批次", inst.getSterLoadNo()),
                field("灭菌器编号", firstNonBlank(inst.getDeviceNo(), load == null ? null : load.getDeviceNo())),
                field("装载时间", fmt(load == null ? null : firstTime(load.getLoadedAt(), load.getStartedAt()))),
                field("操作人员", load == null ? null : load.getOperatorName())
        ), List.of()));
        details.put("ster", node("灭菌处理节点明细", List.of(
                field("灭菌器编号", firstNonBlank(inst.getDeviceNo(), load == null ? null : load.getDeviceNo())),
                field("灭菌程序", firstNonBlank(inst.getProgramName(), load == null ? null : load.getProgramName())),
                field("开始时间", fmt(firstTime(load == null ? null : load.getSterStartedAt(), inst.getSterilizedAt()))),
                field("物理监测", physLabel(load)),
                field("化学监测", load == null ? chemFromMonitors(monitors) : resultLabel(firstNonBlank(load.getChemResult(), chemFromMonitors(monitors)))),
                field("操作人员", load == null ? null : load.getOperatorName())
        ), List.of(
                action("curve", "查看灭菌曲线"),
                action("report", "查看监测报告")
        )));
        details.put("review", node("冷却复核节点明细", List.of(
                field("复核人员", load == null ? inst.getReleaseStaffName() : firstNonBlank(load.getReviewStaffName(), inst.getReleaseStaffName())),
                field("复核时间", fmt(load == null ? inst.getReleasedAt() : firstTime(load.getReviewedAt(), load.getReleasedAt()))),
                field("放行状态", load == null ? statusLabel(inst.getStatus()) : releaseLabel(load.getReleaseStatus())),
                field("生物监测", load == null ? bioFromMonitors(monitors) : resultLabel(firstNonBlank(load.getBioResult(), bioFromMonitors(monitors))))
        ), List.of(
                action("report", "查看监测报告")
        )));
        details.put("store", node("无菌库存节点明细", List.of(
                field("入库时间", fmt(inst.getStoredAt())),
                field("入库仓库", firstNonBlank(inst.getWarehouseName(), load == null ? null : load.getWarehouseName())),
                field("入库人员", firstNonBlank(inst.getStoreStaffName(), load == null ? null : load.getStoreStaffName())),
                field("当前科室", inst.getLocDeptName()),
                field("隔离状态", inst.getIsolateFlag() != null && inst.getIsolateFlag() == 1 ? "已隔离" : "未隔离")
        ), List.of()));
        details.put("dist", node("申领发放节点明细", List.of(
                field("申领科室", apply == null ? inst.getLocDeptName() : apply.getDeptName()),
                field("申领单号", firstNonBlank(inst.getApplyBillNo(), apply == null ? null : apply.getBillNo())),
                field("发放单号", firstNonBlank(inst.getDistBillNo(), dist == null ? null : dist.getBillNo())),
                field("发放人员", dist == null ? null : dist.getDistStaffName()),
                field("发放时间", fmt(dist == null ? null : dist.getDistAt()))
        ), List.of()));
        details.put("receive", node("科室签收节点明细", List.of(
                field("签收人员", dist == null ? null : dist.getReceiverName()),
                field("签收时间", fmt(dist == null ? null : dist.getReceivedAt())),
                field("签收地点", dist == null ? inst.getLocDeptName() : firstNonBlank(dist.getReceivePlace(), dist.getDeptName()))
        ), List.of()));
        details.put("use", node("手术使用节点明细", List.of(
                field("患者姓名", firstNonBlank(useCheck == null ? null : useCheck.getPatientName(), inst.getPatientName())),
                field("住院号", firstNonBlank(useCheck == null ? null : useCheck.getPatientNo(), inst.getPatientNo())),
                field("床号", firstNonBlank(useCheck == null ? null : useCheck.getBedNo(), inst.getBedNo())),
                field("术者", firstNonBlank(useCheck == null ? null : useCheck.getSurgeonName(), inst.getSurgeonName())),
                field("手术名称", firstNonBlank(useCheck == null ? null : useCheck.getSurgeryName(), inst.getSurgeryName())),
                field("核查人员", useCheck == null ? null : useCheck.getCheckerName()),
                field("核查时间", fmt(useCheck == null ? null : useCheck.getCheckedAt()))
        ), List.of()));
        return details;
    }

    public Map<String, Object> alerts() {
        LocalDate today = LocalDate.now();
        LocalDate warn = today.plusDays(7);
        Map<String, Object> m = new HashMap<>();
        m.put("expiring", instanceMapper.selectList(scopedInstance()
                .le(CssdPackInstance::getExpireDate, warn)
                .ge(CssdPackInstance::getExpireDate, today)
                .in(CssdPackInstance::getStatus, List.of("released", "stored", "distributed", "received"))));
        m.put("expired", instanceMapper.selectList(scopedInstance()
                .lt(CssdPackInstance::getExpireDate, today)
                .in(CssdPackInstance::getStatus, List.of("released", "stored", "distributed", "received"))));
        m.put("unrecycled", instanceMapper.selectList(scopedInstance()
                .in(CssdPackInstance::getStatus, List.of("distributed", "received", "pre_checked", "used"))));
        LambdaQueryWrapper<CssdRecall> recallQ = new LambdaQueryWrapper<CssdRecall>()
                .orderByDesc(CssdRecall::getCreatedAt).last("limit 50");
        String orgId = orgScope.currentOrgId();
        if (orgId != null) recallQ.eq(CssdRecall::getOrgId, orgId);
        m.put("recalls", recallMapper.selectList(recallQ));
        m.put("lowStock", templateMapper.selectList(null));
        return m;
    }

    private LambdaQueryWrapper<CssdPackInstance> scopedInstance() {
        LambdaQueryWrapper<CssdPackInstance> w = new LambdaQueryWrapper<>();
        String orgId = orgScope.currentOrgId();
        if (orgId != null) w.eq(CssdPackInstance::getOrgId, orgId);
        return w;
    }

    private LambdaQueryWrapper<CssdSterLoad> scopedLoad() {
        LambdaQueryWrapper<CssdSterLoad> w = new LambdaQueryWrapper<>();
        String orgId = orgScope.currentOrgId();
        if (orgId != null) w.eq(CssdSterLoad::getOrgId, orgId);
        return w;
    }

    private CssdPackInstance findFirst(LambdaQueryWrapper<CssdPackInstance> w) {
        w.last("limit 1");
        return instanceMapper.selectOne(w);
    }

    private CssdSterLoad findFirstLoad(LambdaQueryWrapper<CssdSterLoad> w) {
        w.last("limit 1");
        return loadMapper.selectOne(w);
    }

    private boolean isAbnormal(CssdPackInstance inst, List<CssdMonitor> monitors) {
        if (inst.getIsolateFlag() != null && inst.getIsolateFlag() == 1) return true;
        if (statusIn(nvl(inst.getStatus()), "ster_failed", "recalled", "expired")) return true;
        if (inst.getExpireDate() != null && inst.getExpireDate().isBefore(LocalDate.now())
                && statusIn(nvl(inst.getStatus()), "released", "stored", "distributed", "received")) return true;
        return hasFailMonitor(monitors);
    }

    private Map<String, Object> step(String key, String title, boolean done, boolean warn, int badge,
                                     String time, String staff) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("key", key);
        s.put("title", title);
        s.put("done", done);
        s.put("warn", warn);
        s.put("badge", badge);
        s.put("current", false);
        s.put("time", isBlank(time) ? "" : time);
        s.put("staff", isBlank(staff) ? "" : staff);
        return s;
    }

    private void markCurrent(List<Map<String, Object>> steps) {
        int current = -1;
        for (int i = 0; i < steps.size(); i++) {
            if (Boolean.TRUE.equals(steps.get(i).get("done"))) current = i;
        }
        if (current < 0) current = 0;
        steps.get(current).put("current", true);
    }

    private String currentNodeKey(List<Map<String, Object>> steps) {
        for (int i = steps.size() - 1; i >= 0; i--) {
            if (Boolean.TRUE.equals(steps.get(i).get("current"))) {
                return String.valueOf(steps.get(i).get("key"));
            }
        }
        return "ster";
    }

    private Map<String, Object> node(String title, List<Map<String, String>> fields, List<Map<String, String>> actions) {
        Map<String, Object> n = new LinkedHashMap<>();
        n.put("title", title);
        n.put("fields", fields);
        n.put("actions", actions);
        return n;
    }

    private Map<String, String> field(String label, String value) {
        Map<String, String> f = new LinkedHashMap<>();
        f.put("label", label);
        f.put("value", isBlank(value) ? "—" : value);
        return f;
    }

    private Map<String, String> action(String key, String label) {
        Map<String, String> a = new LinkedHashMap<>();
        a.put("key", key);
        a.put("label", label);
        return a;
    }

    private String statusLabel(String status) {
        return switch (nvl(status)) {
            case "packed" -> "已配包";
            case "washed" -> "已清洗";
            case "checked" -> "已核包";
            case "in_ster" -> "灭菌中";
            case "ster_done" -> "灭菌完成";
            case "released" -> "已放行";
            case "stored" -> "已入库";
            case "distributed" -> "已发放";
            case "received" -> "科室已签收";
            case "pre_checked" -> "术前已核";
            case "used" -> "已使用";
            case "vendor_taken" -> "已归还";
            case "ster_failed" -> "灭菌不合格";
            case "recalled" -> "已召回";
            case "expired" -> "已过期";
            default -> isBlank(status) ? "—" : status;
        };
    }

    private String packCategoryLabel(String v) {
        return switch (nvl(v)) {
            case "cssd_set" -> "常规器械包";
            case "or_set" -> "手术室包";
            case "loan" -> "寄消包";
            case "external" -> "外来器械包";
            default -> isBlank(v) ? "—" : v;
        };
    }

    private String resultLabel(String v) {
        if (isBlank(v)) return "待结果";
        String s = v.trim().toLowerCase();
        if (s.equals("pass") || s.equals("合格") || s.equals("ok") || s.equals("success")) return "合格";
        if (s.equals("fail") || s.equals("不合格") || s.equals("ng")) return "不合格";
        if (s.equals("pending") || s.equals("待监测")) return "待结果";
        return v;
    }

    private String physLabel(CssdSterLoad load) {
        if (load == null) return "待结果";
        String bd = resultLabel(load.getBdResult());
        String pcd = resultLabel(load.getPcdResult());
        if ("不合格".equals(bd) || "不合格".equals(pcd)) return "不合格";
        if ("合格".equals(bd) || "合格".equals(pcd)) return "合格";
        if (!isBlank(load.getBdResult()) || !isBlank(load.getPcdResult())) return firstNonBlank(load.getBdResult(), load.getPcdResult());
        return "待结果";
    }

    private String chemFromMonitors(List<CssdMonitor> monitors) {
        return monitorResult(monitors, "chem");
    }

    private String bioFromMonitors(List<CssdMonitor> monitors) {
        return monitorResult(monitors, "bio");
    }

    private String monitorResult(List<CssdMonitor> monitors, String kind) {
        for (CssdMonitor m : monitors) {
            if (m.getMonitorKind() != null && m.getMonitorKind().toLowerCase().contains(kind)) {
                return resultLabel(m.getResultCode());
            }
        }
        return "待结果";
    }

    private String monitorKindLabel(String kind) {
        String s = nvl(kind).toLowerCase();
        if (s.contains("bio") || s.contains("生物")) return "生物监测";
        if (s.contains("chem") || s.contains("化学")) return "化学监测";
        if (s.contains("bd") || s.contains("pcd") || s.contains("phys") || s.contains("物理")) return "物理监测";
        return isBlank(kind) ? "监测" : kind;
    }

    private String releaseLabel(String v) {
        if ("released".equals(v)) return "已放行";
        if ("rejected".equals(v) || "fail".equals(v)) return "未放行";
        return isBlank(v) ? "—" : v;
    }

    private boolean hasFailMonitor(List<CssdMonitor> monitors) {
        for (CssdMonitor m : monitors) {
            if (isFail(m.getResultCode())) return true;
        }
        return false;
    }

    private int failCount(CssdSterLoad load, List<CssdMonitor> monitors) {
        int n = 0;
        if (load != null) {
            if (isFail(load.getBdResult())) n++;
            if (isFail(load.getPcdResult())) n++;
            if (isFail(load.getChemResult())) n++;
            if (isFail(load.getBioResult())) n++;
        }
        for (CssdMonitor m : monitors) {
            if (isFail(m.getResultCode())) n++;
        }
        return n;
    }

    private boolean isFail(String v) {
        if (isBlank(v)) return false;
        String s = v.trim().toLowerCase();
        return s.equals("fail") || s.equals("不合格") || s.equals("ng");
    }

    private boolean statusIn(String status, String... vals) {
        for (String v : vals) {
            if (v.equals(status)) return true;
        }
        return false;
    }

    private String fmt(OffsetDateTime t) {
        return t == null ? "" : t.format(DT);
    }

    private OffsetDateTime firstTime(OffsetDateTime... times) {
        for (OffsetDateTime t : times) {
            if (t != null) return t;
        }
        return null;
    }

    private void addJoin(List<String> list, String v) {
        if (!isBlank(v) && !list.contains(v)) list.add(v);
    }

    private String prefix(String label, String name) {
        return isBlank(name) ? null : label + " " + name;
    }

    private String firstNonBlank(String... vals) {
        for (String v : vals) {
            if (!isBlank(v)) return v;
        }
        return "";
    }

    private String nvl(String v) {
        return v == null ? "" : v;
    }

    private boolean isBlank(String v) {
        return v == null || v.isBlank();
    }
}
