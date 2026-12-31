package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdAdverseBill;
import com.cssd.infra.entity.CssdAdverseItem;
import com.cssd.infra.entity.CssdInstrument;
import com.cssd.infra.entity.CssdMonitor;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPackInstanceItem;
import com.cssd.infra.entity.CssdQcSample;
import com.cssd.infra.entity.CssdSterLoad;
import com.cssd.infra.entity.CssdUseCheck;
import com.cssd.infra.entity.CssdUseCheckItem;
import com.cssd.infra.entity.CssdWashBatch;
import com.cssd.infra.mapper.CssdAdverseBillMapper;
import com.cssd.infra.mapper.CssdAdverseItemMapper;
import com.cssd.infra.mapper.CssdInstrumentMapper;
import com.cssd.infra.mapper.CssdMonitorMapper;
import com.cssd.infra.mapper.CssdPackInstanceItemMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdQcSampleMapper;
import com.cssd.infra.mapper.CssdSterLoadMapper;
import com.cssd.infra.mapper.CssdUseCheckItemMapper;
import com.cssd.infra.mapper.CssdUseCheckMapper;
import com.cssd.infra.mapper.CssdWashBatchMapper;
import com.cssd.security.LoginUser;
import com.cssd.security.OrgScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class InfectionReportService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final FlowSupport support;
    private final OrgScope orgScope;
    private final CssdWashBatchMapper washBatchMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdPackInstanceItemMapper instanceItemMapper;
    private final CssdSterLoadMapper sterLoadMapper;
    private final CssdMonitorMapper monitorMapper;
    private final CssdAdverseBillMapper adverseBillMapper;
    private final CssdAdverseItemMapper adverseItemMapper;
    private final CssdUseCheckMapper useCheckMapper;
    private final CssdUseCheckItemMapper useCheckItemMapper;
    private final CssdInstrumentMapper instrumentMapper;
    private final CssdQcSampleMapper qcSampleMapper;

    public InfectionReportService(FlowSupport support, OrgScope orgScope,
                                  CssdWashBatchMapper washBatchMapper, CssdPackInstanceMapper instanceMapper,
                                  CssdPackInstanceItemMapper instanceItemMapper, CssdSterLoadMapper sterLoadMapper,
                                  CssdMonitorMapper monitorMapper, CssdAdverseBillMapper adverseBillMapper,
                                  CssdAdverseItemMapper adverseItemMapper, CssdUseCheckMapper useCheckMapper,
                                  CssdUseCheckItemMapper useCheckItemMapper, CssdInstrumentMapper instrumentMapper,
                                  CssdQcSampleMapper qcSampleMapper) {
        this.support = support;
        this.orgScope = orgScope;
        this.washBatchMapper = washBatchMapper;
        this.instanceMapper = instanceMapper;
        this.instanceItemMapper = instanceItemMapper;
        this.sterLoadMapper = sterLoadMapper;
        this.monitorMapper = monitorMapper;
        this.adverseBillMapper = adverseBillMapper;
        this.adverseItemMapper = adverseItemMapper;
        this.useCheckMapper = useCheckMapper;
        this.useCheckItemMapper = useCheckItemMapper;
        this.instrumentMapper = instrumentMapper;
        this.qcSampleMapper = qcSampleMapper;
    }

    public List<Map<String, Object>> qualityMonitor(String from, String to) {
        LocalDate[] range = monthRange(from, to);
        LocalDate start = range[0];
        LocalDate end = range[1];
        String statistician = currentStaffName();

        QueryWrapper<CssdWashBatch> washW = new QueryWrapper<CssdWashBatch>().orderByAsc("checked_at");
        support.applyListFilter(washW);
        List<CssdWashBatch> washes = washBatchMapper.selectList(washW);

        QueryWrapper<CssdPackInstance> packW = new QueryWrapper<CssdPackInstance>().isNotNull("pack_result");
        support.applyListFilter(packW);
        List<CssdPackInstance> packs = instanceMapper.selectList(packW);

        QueryWrapper<CssdSterLoad> sterW = new QueryWrapper<CssdSterLoad>().orderByAsc("sterilize_date");
        support.applyListFilter(sterW);
        List<CssdSterLoad> loads = sterLoadMapper.selectList(sterW);

        QueryWrapper<CssdMonitor> monW = new QueryWrapper<CssdMonitor>().orderByAsc("monitor_date");
        support.applyListFilter(monW);
        List<CssdMonitor> monitors = monitorMapper.selectList(monW);

        List<Map<String, Object>> rows = new ArrayList<>();
        YearMonth cursor = YearMonth.from(start);
        YearMonth last = YearMonth.from(end);
        while (!cursor.isAfter(last)) {
            LocalDate monthFrom = cursor.atDay(1).isBefore(start) ? start : cursor.atDay(1);
            LocalDate monthTo = cursor.atEndOfMonth().isAfter(end) ? end : cursor.atEndOfMonth();
            Map<String, Object> row = buildQualityRow(cursor, monthFrom, monthTo, washes, packs, loads, monitors, statistician);
            if (hasQualityData(row)) {
                rows.add(row);
            }
            cursor = cursor.plusMonths(1);
        }
        return rows;
    }

    public List<Map<String, Object>> adverseSummary(String from, String to, String deptId, String eventType, String closedStatus) {
        LocalDate[] range = monthRange(from, to);
        QueryWrapper<CssdAdverseBill> w = new QueryWrapper<CssdAdverseBill>()
                .in("bill_status", "submitted", "approved", "rejected")
                .orderByDesc("reported_at")
                .orderByDesc("created_at");
        support.applyListFilter(w);
        if (deptId != null && !deptId.isBlank()) {
            w.eq("dept_id", deptId);
        }
        if (eventType != null && !eventType.isBlank()) {
            w.eq("event_type", eventType);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        String scope = orgScope.currentOrgId();
        for (CssdAdverseBill bill : adverseBillMapper.selectList(w)) {
            support.requireOrg(bill.getOrgId());
            LocalDate reported = dateOf(bill.getReportedAt() != null ? bill.getReportedAt() : bill.getCreatedAt());
            if (!inRange(reported, range[0], range[1])) {
                continue;
            }
            String closed = closedLabel(bill.getBillStatus());
            if (closedStatus != null && !closedStatus.isBlank() && !closedStatus.equals(closedCode(bill.getBillStatus()))) {
                continue;
            }
            rows.add(adverseRow(bill, scope));
        }
        return rows;
    }

    public List<Map<String, Object>> implantTrace(String from, String to, String deptId, String keyword) {
        LocalDate[] range = monthRange(from, to);
        QueryWrapper<CssdUseCheck> w = new QueryWrapper<CssdUseCheck>()
                .eq("check_kind", "reg")
                .eq("check_status", "submitted")
                .orderByDesc("checked_at");
        support.applyListFilter(w);
        if (deptId != null && !deptId.isBlank()) {
            w.eq("dept_id", deptId);
        }
        String scope = orgScope.currentOrgId();
        String kw = keyword == null ? "" : keyword.trim();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CssdUseCheck chk : useCheckMapper.selectList(w)) {
            support.requireOrg(chk.getOrgId());
            LocalDate surgeryDate = chk.getSurgeryDate() != null ? chk.getSurgeryDate() : dateOf(chk.getCheckedAt());
            if (!inRange(surgeryDate, range[0], range[1])) {
                continue;
            }
            List<CssdUseCheckItem> items = useCheckItemMapper.selectList(new LambdaQueryWrapper<CssdUseCheckItem>()
                    .eq(CssdUseCheckItem::getCheckId, chk.getId())
                    .orderByAsc(CssdUseCheckItem::getLineNo));
            for (CssdUseCheckItem item : items) {
                CssdPackInstance inst = loadInst(item.getInstanceId(), scope);
                if (inst == null || inst.getIsImplant() == null || inst.getIsImplant() != 1) {
                    continue;
                }
                Map<String, Object> row = implantRow(chk, inst, item, surgeryDate);
                if (!kw.isBlank() && !implantHit(row, kw)) {
                    continue;
                }
                rows.add(row);
            }
        }
        return rows;
    }

    public List<Map<String, Object>> sterileSample(String from, String to, String sampleResult) {
        LocalDate[] range = monthRange(from, to);
        QueryWrapper<CssdQcSample> w = new QueryWrapper<CssdQcSample>()
                .ge("sample_date", range[0])
                .le("sample_date", range[1])
                .orderByDesc("sample_date")
                .orderByDesc("created_at");
        support.applyListFilter(w);
        if (sampleResult != null && !sampleResult.isBlank()) {
            w.eq("sample_result", sampleResult);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CssdQcSample sample : qcSampleMapper.selectList(w)) {
            support.requireOrg(sample.getOrgId());
            rows.add(sampleRow(sample));
        }
        return rows;
    }

    @Transactional
    public Map<String, Object> saveSterileSample(Map<String, Object> body) {
        if (body == null) {
            throw new BizException("请填写抽查记录");
        }
        LocalDate sampleDate = parseDate(str(body.get("sampleDate")));
        if (sampleDate == null) {
            throw new BizException("请选择抽查日期");
        }
        int packQty = intVal(body.get("packQty"));
        if (packQty < 1) {
            throw new BizException("抽查包数量须大于 0");
        }
        String result = normResult(str(body.get("sampleResult")));
        if (result == null) {
            throw new BizException("请选择抽查结果");
        }
        String failItems = trimToNull(str(body.get("failItems")));
        if ("fail".equals(result) && failItems == null) {
            throw new BizException("不合格时请填写不合格项");
        }
        LoginUser user = support.user();
        String writeOrg = support.writeOrgId(user.getOrgId());
        CssdQcSample row = new CssdQcSample();
        row.setId(support.id());
        row.setOrgId(writeOrg);
        row.setOrgCode(support.orgCodeOf(writeOrg));
        row.setSampleNo(support.billNo("CJ"));
        row.setSampleDate(sampleDate);
        row.setPackQty(packQty);
        row.setSampleResult(result);
        row.setFailItems(failItems);
        String reviewerName = first(str(body.get("reviewerName")), user.getStaffName());
        row.setReviewerId(user.getStaffId());
        row.setReviewerNo(user.getStaffNo());
        row.setReviewerName(reviewerName);
        row.setCapaRecord(trimToNull(str(body.get("capaRecord"))));
        row.setRemark(trimToNull(str(body.get("remark"))));
        qcSampleMapper.insert(row);
        return sampleRow(row);
    }

    private Map<String, Object> buildQualityRow(YearMonth period, LocalDate from, LocalDate to,
                                                List<CssdWashBatch> washes, List<CssdPackInstance> packs,
                                                List<CssdSterLoad> loads, List<CssdMonitor> monitors,
                                                String statistician) {
        int washQty = 0;
        int packQty = 0;
        int physicalPass = 0;
        int chemPass = 0;
        int bioPass = 0;
        int bioFail = 0;
        int bioPending = 0;
        int failQty = 0;
        Set<String> reasons = new LinkedHashSet<>();
        Set<String> actions = new LinkedHashSet<>();

        for (CssdWashBatch batch : washes) {
            LocalDate d = dateOf(batch.getCheckedAt() != null ? batch.getCheckedAt() : batch.getFinishedAt());
            if (!inRange(d, from, to) || isBlank(batch.getCheckResult())) {
                continue;
            }
            washQty++;
            if (isFail(batch.getCheckResult())) {
                failQty++;
                reasons.add("清洗质量不合格");
                actions.add("重新清洗");
            }
        }
        for (CssdPackInstance pack : packs) {
            LocalDate d = dateOf(pack.getCheckedAt() != null ? pack.getCheckedAt() : pack.getPackedAt());
            if (!inRange(d, from, to) || isBlank(pack.getPackResult())) {
                continue;
            }
            packQty++;
            if (isFail(pack.getPackResult())) {
                failQty++;
                reasons.add("包装核查不合格");
                actions.add("重新包装");
            }
        }
        for (CssdSterLoad load : loads) {
            LocalDate d = load.getSterilizeDate() != null ? load.getSterilizeDate() : dateOf(load.getFinishedAt());
            if (!inRange(d, from, to)) {
                continue;
            }
            if (physicalPassOf(load)) {
                physicalPass++;
            } else if (isFail(load.getPcdResult()) || isFail(load.getBdResult())) {
                failQty++;
                reasons.add("灭菌物理监测不合格");
                actions.add("重新灭菌");
            }
            if (isPass(load.getChemResult())) {
                chemPass++;
            } else if (isFail(load.getChemResult())) {
                failQty++;
                reasons.add("化学监测不合格");
                actions.add("停止放行并重新灭菌");
            }
            if (isPass(load.getBioResult())) {
                bioPass++;
            } else if (isFail(load.getBioResult())) {
                bioFail++;
                failQty++;
                reasons.add("生物监测不合格");
                actions.add("召回并重新灭菌");
            } else if (load.getFinishedAt() != null) {
                bioPending++;
            }
        }
        for (CssdMonitor monitor : monitors) {
            LocalDate d = monitor.getMonitorDate() != null ? monitor.getMonitorDate() : dateOf(monitor.getResultAt());
            if (!inRange(d, from, to) || !isFail(monitor.getResultCode())) {
                continue;
            }
            String kind = nvl(monitor.getMonitorKind());
            if ("chem".equals(kind) || "bio".equals(kind) || "pcd".equals(kind) || "bd".equals(kind)) {
                continue;
            }
            failQty++;
            reasons.add("监测不合格");
        }

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", period.toString());
        row.put("period", period.toString());
        row.put("washQty", washQty);
        row.put("packQty", packQty);
        row.put("physicalPassQty", physicalPass);
        row.put("chemPassQty", chemPass);
        row.put("bioResult", bioResultLabel(bioPass, bioFail, bioPending));
        row.put("failQty", failQty);
        row.put("failReason", reasons.isEmpty() ? "—" : String.join("；", reasons));
        row.put("handleWay", actions.isEmpty() ? "—" : String.join("；", actions));
        row.put("statistician", statistician);
        return row;
    }

    private boolean hasQualityData(Map<String, Object> row) {
        return intVal(row.get("washQty")) > 0
                || intVal(row.get("packQty")) > 0
                || intVal(row.get("physicalPassQty")) > 0
                || intVal(row.get("chemPassQty")) > 0
                || intVal(row.get("failQty")) > 0
                || (!"待判定".equals(row.get("bioResult")) && !"—".equals(row.get("bioResult")));
    }

    private Map<String, Object> adverseRow(CssdAdverseBill bill, String scope) {
        List<CssdAdverseItem> items = adverseItemMapper.selectList(new LambdaQueryWrapper<CssdAdverseItem>()
                .eq(CssdAdverseItem::getBillId, bill.getId())
                .orderByAsc(CssdAdverseItem::getLineNo));
        Set<String> packs = new LinkedHashSet<>();
        for (CssdAdverseItem item : items) {
            String name = first(item.getTemplateName(), item.getBarcode());
            CssdPackInstance inst = loadInst(item.getInstanceId(), scope);
            if (inst != null && inst.getIsImplant() != null && inst.getIsImplant() == 1) {
                name = "植入物 " + first(name, inst.getTemplateName());
            }
            if (!isBlank(name)) {
                packs.add(name);
            }
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", bill.getId());
        row.put("reportedAt", formatDateTime(bill.getReportedAt() != null ? bill.getReportedAt() : bill.getCreatedAt()));
        row.put("eventType", eventTypeLabel(bill.getEventType()));
        row.put("eventTypeCode", nvl(bill.getEventType()));
        row.put("deptId", nvl(bill.getDeptId()));
        row.put("deptName", nvl(bill.getDeptName()));
        row.put("relatedPacks", packs.isEmpty() ? "—" : String.join("、", packs));
        row.put("eventDesc", nvl(bill.getEventDesc()));
        row.put("riskLevel", severityLabel(bill.getSeverity()));
        row.put("handleMeasure", first(bill.getCapaAction(), first(bill.getImmediateAction(), "—")));
        row.put("closedStatus", closedLabel(bill.getBillStatus()));
        row.put("closedStatusCode", closedCode(bill.getBillStatus()));
        row.put("reporterName", nvl(bill.getReporterName()));
        row.put("reviewerName", first(bill.getApproveStaffName(), "—"));
        return row;
    }

    private Map<String, Object> implantRow(CssdUseCheck chk, CssdPackInstance inst, CssdUseCheckItem item, LocalDate surgeryDate) {
        List<CssdPackInstanceItem> packItems = instanceItemMapper.selectList(new LambdaQueryWrapper<CssdPackInstanceItem>()
                .eq(CssdPackInstanceItem::getInstanceId, inst.getId())
                .orderByAsc(CssdPackInstanceItem::getLineNo));
        CssdInstrument instrument = pickInstrument(packItems);
        String udi = instrument == null ? "" : nvl(instrument.getUdi());
        String implantName = first(item.getTemplateName(), inst.getTemplateName());
        if (instrument != null && !isBlank(instrument.getInstrumentName())
                && (isBlank(implantName) || implantName.equals(inst.getTemplateName()))) {
            implantName = first(implantName, instrument.getInstrumentName());
        }
        LocalDate expire = item.getExpireDate() != null ? item.getExpireDate() : inst.getExpireDate();
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", item.getId());
        row.put("surgeryDate", surgeryDate == null ? "" : surgeryDate.toString());
        row.put("deptId", nvl(chk.getDeptId()));
        row.put("deptName", nvl(chk.getDeptName()));
        row.put("patientInfo", patientInfo(chk.getPatientName(), chk.getPatientNo()));
        row.put("patientName", nvl(chk.getPatientName()));
        row.put("patientNo", nvl(chk.getPatientNo()));
        row.put("surgeryName", nvl(chk.getSurgeryName()));
        row.put("implantName", nvl(implantName));
        row.put("udi", first(udi, first(instrument == null ? null : instrument.getBarcode(), nvl(item.getBarcode()))));
        row.put("lotNo", first(inst.getSterLoadNo(), first(item.getDeviceNo(), inst.getDeviceNo())));
        row.put("expireDate", expire == null ? "" : expire.toString());
        row.put("packBarcode", first(item.getBarcode(), inst.getBarcode()));
        row.put("sterLoadNo", first(inst.getSterLoadNo(), nvl(item.getDeviceNo())));
        row.put("nurseName", first(chk.getCirculatingNurse(), first(chk.getScannerName(), chk.getCheckerName())));
        row.put("traceStatus", traceStatus(expire));
        return row;
    }

    private Map<String, Object> sampleRow(CssdQcSample sample) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", sample.getId());
        row.put("sampleNo", nvl(sample.getSampleNo()));
        row.put("sampleDate", sample.getSampleDate() == null ? "" : sample.getSampleDate().toString());
        row.put("packQty", sample.getPackQty() == null ? 0 : sample.getPackQty());
        row.put("sampleResult", resultLabel(sample.getSampleResult()));
        row.put("sampleResultCode", nvl(sample.getSampleResult()));
        row.put("failItems", first(sample.getFailItems(), "—"));
        row.put("reviewerName", nvl(sample.getReviewerName()));
        row.put("capaRecord", first(sample.getCapaRecord(), "—"));
        return row;
    }

    private CssdInstrument pickInstrument(List<CssdPackInstanceItem> packItems) {
        CssdInstrument fallback = null;
        String scope = orgScope.currentOrgId();
        for (CssdPackInstanceItem hit : packItems) {
            CssdInstrument cand = hit.getInstrumentId() == null ? null : instrumentMapper.selectById(hit.getInstrumentId());
            if (cand != null && scope != null && (cand.getOrgId() == null || !scope.equals(cand.getOrgId()))) {
                cand = null;
            }
            if (cand != null && !isBlank(cand.getUdi())) {
                return cand;
            }
            if (fallback == null) {
                fallback = cand;
            }
        }
        return fallback;
    }

    private CssdPackInstance loadInst(String instanceId, String scope) {
        if (isBlank(instanceId)) {
            return null;
        }
        CssdPackInstance inst = instanceMapper.selectById(instanceId);
        if (inst == null) {
            return null;
        }
        if (scope != null && (inst.getOrgId() == null || !scope.equals(inst.getOrgId()))) {
            return null;
        }
        return inst;
    }

    private boolean physicalPassOf(CssdSterLoad load) {
        if (isPass(load.getPcdResult()) || isPass(load.getBdResult())) {
            return true;
        }
        return load.getFinishedAt() != null && !isFail(load.getPcdResult()) && !isFail(load.getBdResult())
                && !isBlank(load.getParamsJson());
    }

    private String bioResultLabel(int pass, int fail, int pending) {
        if (pass == 0 && fail == 0 && pending == 0) {
            return "—";
        }
        if (fail > 0 && pass == 0 && pending == 0) {
            return "不合格";
        }
        if (fail > 0) {
            return "部分不合格";
        }
        if (pending > 0 && pass == 0) {
            return "待判定";
        }
        if (pending > 0) {
            return "部分待判定";
        }
        return "合格";
    }

    private String eventTypeLabel(String code) {
        return switch (nvl(code)) {
            case "wet" -> "湿包";
            case "pack_break" -> "包装破损";
            case "label" -> "标识错误";
            case "missing" -> "器械缺失损坏";
            case "ster_fail" -> "灭菌不合格";
            case "bio_fail" -> "生物监测不合格";
            case "expired" -> "过期包";
            case "dist_error" -> "发放错误";
            case "wash_fail" -> "清洗不合格";
            case "other" -> "其他";
            default -> isBlank(code) ? "—" : code;
        };
    }

    private String severityLabel(String code) {
        return switch (nvl(code)) {
            case "I" -> "I级";
            case "II" -> "II级";
            case "III" -> "III级";
            case "IV" -> "IV级";
            default -> isBlank(code) ? "—" : code;
        };
    }

    private String closedLabel(String status) {
        return switch (nvl(status)) {
            case "approved" -> "已闭环";
            case "rejected" -> "已驳回";
            default -> "未闭环";
        };
    }

    private String closedCode(String status) {
        return switch (nvl(status)) {
            case "approved" -> "closed";
            case "rejected" -> "rejected";
            default -> "open";
        };
    }

    private String traceStatus(LocalDate expire) {
        if (expire != null && expire.isBefore(LocalDate.now(ZONE))) {
            return "已失效";
        }
        return "追溯成功";
    }

    private String patientInfo(String name, String no) {
        if (isBlank(name) && isBlank(no)) {
            return "—";
        }
        if (isBlank(no)) {
            return name;
        }
        if (isBlank(name)) {
            return no;
        }
        return name + " / " + no;
    }

    private boolean implantHit(Map<String, Object> row, String kw) {
        return contains(row.get("patientName"), kw)
                || contains(row.get("patientNo"), kw)
                || contains(row.get("implantName"), kw)
                || contains(row.get("udi"), kw)
                || contains(row.get("packBarcode"), kw)
                || contains(row.get("surgeryName"), kw);
    }

    private LocalDate[] monthRange(String from, String to) {
        LocalDate start = parseDate(from);
        LocalDate end = parseDate(to);
        LocalDate today = LocalDate.now(ZONE);
        if (start == null && end == null) {
            start = today.withDayOfMonth(1);
            end = today.withDayOfMonth(today.lengthOfMonth());
        } else if (start == null) {
            start = end.withDayOfMonth(1);
        } else if (end == null) {
            end = start.withDayOfMonth(start.lengthOfMonth());
        }
        if (end.isBefore(start)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }
        return new LocalDate[]{start, end};
    }

    private boolean inRange(LocalDate date, LocalDate from, LocalDate to) {
        return date != null && !date.isBefore(from) && !date.isAfter(to);
    }

    private LocalDate parseDate(String raw) {
        String s = trimToNull(raw);
        if (s == null) {
            return null;
        }
        try {
            return LocalDate.parse(s.substring(0, Math.min(10, s.length())));
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDate dateOf(OffsetDateTime time) {
        return time == null ? null : time.atZoneSameInstant(ZONE).toLocalDate();
    }

    private String formatDateTime(OffsetDateTime time) {
        if (time == null) {
            return "";
        }
        return time.atZoneSameInstant(ZONE).toLocalDateTime().toString().replace('T', ' ').substring(0, 16);
    }

    private String currentStaffName() {
        LoginUser user = support.user();
        return first(user.getStaffName(), user.getStaffNo());
    }

    private String resultLabel(String code) {
        if (isPass(code)) {
            return "合格";
        }
        if (isFail(code)) {
            return "不合格";
        }
        return isBlank(code) ? "—" : code;
    }

    private String normResult(String raw) {
        if (isPass(raw)) {
            return "pass";
        }
        if (isFail(raw)) {
            return "fail";
        }
        return null;
    }

    private boolean isPass(String raw) {
        String s = nvl(raw).trim();
        return "pass".equalsIgnoreCase(s) || "合格".equals(s);
    }

    private boolean isFail(String raw) {
        String s = nvl(raw).trim();
        return "fail".equalsIgnoreCase(s) || "不合格".equals(s);
    }

    private boolean contains(Object value, String kw) {
        return nvl(value == null ? null : String.valueOf(value)).contains(kw);
    }

    private int intVal(Object v) {
        if (v instanceof Number n) {
            return n.intValue();
        }
        try {
            return v == null || String.valueOf(v).isBlank() ? 0 : Integer.parseInt(String.valueOf(v).trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private String first(String a, String b) {
        return !isBlank(a) ? a.trim() : nvl(b);
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }

    private String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
