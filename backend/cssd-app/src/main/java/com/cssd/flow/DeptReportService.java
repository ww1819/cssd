package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.cssd.infra.entity.CssdDistBill;
import com.cssd.infra.entity.CssdDistItem;
import com.cssd.infra.entity.CssdInstrument;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPackInstanceItem;
import com.cssd.infra.entity.CssdReturnBill;
import com.cssd.infra.entity.CssdReturnItem;
import com.cssd.infra.entity.CssdStockCountBill;
import com.cssd.infra.entity.CssdStockCountItem;
import com.cssd.infra.entity.CssdUseCheck;
import com.cssd.infra.entity.CssdUseCheckItem;
import com.cssd.infra.mapper.CssdDistBillMapper;
import com.cssd.infra.mapper.CssdDistItemMapper;
import com.cssd.infra.mapper.CssdInstrumentMapper;
import com.cssd.infra.mapper.CssdPackInstanceItemMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdReturnBillMapper;
import com.cssd.infra.mapper.CssdReturnItemMapper;
import com.cssd.infra.mapper.CssdStockCountBillMapper;
import com.cssd.infra.mapper.CssdStockCountItemMapper;
import com.cssd.infra.mapper.CssdUseCheckItemMapper;
import com.cssd.infra.mapper.CssdUseCheckMapper;
import com.cssd.security.OrgScope;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DeptReportService {
    private final FlowSupport support;
    private final OrgScope orgScope;
    private final CssdDistBillMapper distBillMapper;
    private final CssdDistItemMapper distItemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdUseCheckMapper useCheckMapper;
    private final CssdUseCheckItemMapper useCheckItemMapper;
    private final CssdReturnBillMapper returnBillMapper;
    private final CssdReturnItemMapper returnItemMapper;
    private final CssdStockCountBillMapper countBillMapper;
    private final CssdStockCountItemMapper countItemMapper;
    private final CssdPackInstanceItemMapper instanceItemMapper;
    private final CssdInstrumentMapper instrumentMapper;

    public DeptReportService(FlowSupport support, OrgScope orgScope,
                             CssdDistBillMapper distBillMapper, CssdDistItemMapper distItemMapper,
                             CssdPackInstanceMapper instanceMapper, CssdUseCheckMapper useCheckMapper,
                             CssdUseCheckItemMapper useCheckItemMapper, CssdReturnBillMapper returnBillMapper,
                             CssdReturnItemMapper returnItemMapper, CssdStockCountBillMapper countBillMapper,
                             CssdStockCountItemMapper countItemMapper, CssdPackInstanceItemMapper instanceItemMapper,
                             CssdInstrumentMapper instrumentMapper) {
        this.support = support;
        this.orgScope = orgScope;
        this.distBillMapper = distBillMapper;
        this.distItemMapper = distItemMapper;
        this.instanceMapper = instanceMapper;
        this.useCheckMapper = useCheckMapper;
        this.useCheckItemMapper = useCheckItemMapper;
        this.returnBillMapper = returnBillMapper;
        this.returnItemMapper = returnItemMapper;
        this.countBillMapper = countBillMapper;
        this.countItemMapper = countItemMapper;
        this.instanceItemMapper = instanceItemMapper;
        this.instrumentMapper = instrumentMapper;
    }

    public List<Map<String, Object>> stockFlow() {
        List<FlowEvent> events = loadEvents();
        events.sort(Comparator
                .comparing((FlowEvent e) -> e.at == null ? OffsetDateTime.MIN : e.at)
                .thenComparingInt(e -> e.order)
                .thenComparing(e -> nvl(e.billNo))
                .thenComparing(e -> nvl(e.id)));
        Map<String, Integer> balance = new HashMap<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (FlowEvent event : events) {
            String key = balanceKey(event.deptId, event.templateId, event.templateName);
            int next = balance.getOrDefault(key, 0) + event.inQty - event.outQty;
            if (next < 0) {
                next = 0;
            }
            balance.put(key, next);
            rows.add(flowRow(event, next));
        }
        rows.sort(Comparator
                .comparing((Map<String, Object> r) -> nvl((String) r.get("bizDate"))).reversed()
                .thenComparing(r -> nvl((String) r.get("billNo"))));
        return rows;
    }

    public List<Map<String, Object>> monthBalance(String month, String deptId) {
        YearMonth ym = parseMonth(month);
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();
        String dept = nvl(deptId);
        List<FlowEvent> events = loadEvents();
        Map<String, MonthAgg> agg = new LinkedHashMap<>();
        for (FlowEvent event : events) {
            if (event.bizDate == null) {
                continue;
            }
            if (!dept.isBlank() && !dept.equals(event.deptId)) {
                continue;
            }
            String key = nvl(event.templateId).isBlank() ? nvl(event.templateName) : event.templateId;
            if (key.isBlank()) {
                continue;
            }
            MonthAgg row = agg.computeIfAbsent(key, k -> new MonthAgg(event.templateId, event.templateName, dept));
            if (row.templateName.isBlank() && event.templateName != null) {
                row.templateName = event.templateName;
            }
            if (event.bizDate.isBefore(from)) {
                row.beginQty += event.inQty - event.outQty;
            } else if (!event.bizDate.isAfter(to)) {
                if ("领用".equals(event.bizType)) {
                    row.receiveQty += event.inQty;
                } else if ("使用".equals(event.bizType)) {
                    row.useQty += event.outQty;
                } else if ("退回".equals(event.bizType)) {
                    row.returnQty += event.outQty;
                } else if ("盘点".equals(event.bizType)) {
                    row.lossQty += event.outQty;
                }
            }
        }
        applyActualCount(agg, from, to, dept);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (MonthAgg item : agg.values()) {
            if (item.beginQty < 0) {
                item.beginQty = 0;
            }
            int endQty = item.beginQty + item.receiveQty - item.useQty - item.returnQty - item.lossQty;
            if (endQty < 0) {
                endQty = 0;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", nvl(item.templateId).isBlank() ? item.templateName : item.templateId);
            row.put("templateId", nvl(item.templateId));
            row.put("templateName", nvl(item.templateName));
            row.put("deptId", nvl(item.deptId));
            row.put("beginQty", item.beginQty);
            row.put("receiveQty", item.receiveQty);
            row.put("useQty", item.useQty);
            row.put("returnQty", item.returnQty);
            row.put("endQty", endQty);
            row.put("actualQty", item.actualQty);
            Integer diff = item.actualQty == null ? null : item.actualQty - endQty;
            row.put("diffQty", diff);
            row.put("diffRemark", diffRemark(item.actualQty, diff));
            rows.add(row);
        }
        rows.sort(Comparator.comparing(r -> nvl((String) r.get("templateName"))));
        return rows;
    }

    public List<Map<String, Object>> useStat(String month, String deptId) {
        YearMonth ym = parseMonth(month);
        YearMonth prev = ym.minusMonths(1);
        String dept = nvl(deptId);
        QueryWrapper<CssdUseCheck> w = new QueryWrapper<CssdUseCheck>()
                .eq("check_kind", "reg")
                .eq("check_status", "submitted")
                .orderByAsc("checked_at");
        support.applyListFilter(w);
        if (!dept.isBlank()) {
            w.eq("dept_id", dept);
        }
        Map<String, UseStatAgg> agg = new LinkedHashMap<>();
        int deptMonthTotal = 0;
        String scope = orgScope.currentOrgId();
        for (CssdUseCheck chk : useCheckMapper.selectList(w)) {
            LocalDate date = useDate(chk);
            if (date == null) {
                continue;
            }
            YearMonth hit = YearMonth.from(date);
            boolean thisMonth = ym.equals(hit);
            boolean lastMonth = prev.equals(hit);
            if (!thisMonth && !lastMonth) {
                continue;
            }
            List<CssdUseCheckItem> items = useCheckItemMapper.selectList(new LambdaQueryWrapper<CssdUseCheckItem>()
                    .eq(CssdUseCheckItem::getCheckId, chk.getId())
                    .orderByAsc(CssdUseCheckItem::getLineNo));
            for (CssdUseCheckItem item : items) {
                CssdPackInstance inst = loadInst(item.getInstanceId(), scope);
                String templateId = first(item.getTemplateId(), inst == null ? null : inst.getTemplateId());
                String templateName = first(item.getTemplateName(), inst == null ? null : inst.getTemplateName());
                String key = nvl(templateId).isBlank() ? nvl(templateName) : templateId;
                if (key.isBlank()) {
                    continue;
                }
                int qty = item.getItemQty() == null || item.getItemQty() < 1 ? 1 : item.getItemQty();
                UseStatAgg row = agg.computeIfAbsent(key, k -> new UseStatAgg(templateId, templateName));
                if (row.templateName.isBlank()) {
                    row.templateName = nvl(templateName);
                }
                if (thisMonth) {
                    row.monthQty += qty;
                    row.checkIds.add(chk.getId());
                    deptMonthTotal += qty;
                    addRemark(row.remarks, chk.getRemark());
                    addRemark(row.remarks, item.getRemark());
                } else {
                    row.lastQty += qty;
                }
            }
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (UseStatAgg item : agg.values()) {
            int times = item.checkIds.size();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", nvl(item.templateId).isBlank() ? item.templateName : item.templateId);
            row.put("templateId", nvl(item.templateId));
            row.put("templateName", nvl(item.templateName));
            row.put("lastQty", item.lastQty);
            row.put("monthQty", item.monthQty);
            row.put("momRate", momRate(item.monthQty, item.lastQty));
            row.put("useTimes", times);
            row.put("avgQty", times <= 0 ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.valueOf(item.monthQty).divide(BigDecimal.valueOf(times), 2, RoundingMode.HALF_UP));
            row.put("ratio", deptMonthTotal <= 0 ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                    : BigDecimal.valueOf(item.monthQty * 100.0 / deptMonthTotal).setScale(2, RoundingMode.HALF_UP));
            row.put("remark", String.join("；", item.remarks));
            rows.add(row);
        }
        rows.sort(Comparator.comparing(r -> nvl((String) r.get("templateName"))));
        return rows;
    }

    public List<Map<String, Object>> implantReg() {
        QueryWrapper<CssdUseCheck> w = new QueryWrapper<CssdUseCheck>()
                .eq("check_kind", "reg")
                .eq("check_status", "submitted")
                .orderByDesc("checked_at");
        support.applyListFilter(w);
        List<Map<String, Object>> rows = new ArrayList<>();
        String scope = orgScope.currentOrgId();
        for (CssdUseCheck chk : useCheckMapper.selectList(w)) {
            List<CssdUseCheckItem> items = useCheckItemMapper.selectList(new LambdaQueryWrapper<CssdUseCheckItem>()
                    .eq(CssdUseCheckItem::getCheckId, chk.getId())
                    .orderByAsc(CssdUseCheckItem::getLineNo));
            for (CssdUseCheckItem item : items) {
                CssdPackInstance inst = loadInst(item.getInstanceId(), scope);
                if (inst == null || inst.getIsImplant() == null || inst.getIsImplant() != 1) {
                    continue;
                }
                List<CssdPackInstanceItem> packItems = instanceItemMapper.selectList(new LambdaQueryWrapper<CssdPackInstanceItem>()
                        .eq(CssdPackInstanceItem::getInstanceId, inst.getId())
                        .orderByAsc(CssdPackInstanceItem::getLineNo));
                CssdPackInstanceItem packItem = packItems.isEmpty() ? null : packItems.get(0);
                CssdInstrument instrument = null;
                for (CssdPackInstanceItem hit : packItems) {
                    CssdInstrument cand = hit.getInstrumentId() == null ? null : instrumentMapper.selectById(hit.getInstrumentId());
                    if (cand != null && scope != null
                            && (cand.getOrgId() == null || !scope.equals(cand.getOrgId()))) {
                        cand = null;
                    }
                    if (cand != null && cand.getUdi() != null && !cand.getUdi().isBlank()) {
                        packItem = hit;
                        instrument = cand;
                        break;
                    }
                    if (instrument == null) {
                        packItem = hit;
                        instrument = cand;
                    }
                }
                rows.add(implantRow(chk, inst, item, packItem, instrument));
            }
        }
        return rows;
    }

    private Map<String, Object> implantRow(CssdUseCheck chk, CssdPackInstance inst, CssdUseCheckItem item,
                                           CssdPackInstanceItem packItem, CssdInstrument instrument) {
        LocalDate date = useDate(chk);
        String spec = packItem == null ? "" : nvl(packItem.getSpec());
        String model = packItem == null ? "" : nvl(packItem.getModel());
        if (spec.isBlank() && instrument != null) {
            spec = nvl(instrument.getSpec());
        }
        if (model.isBlank() && instrument != null) {
            model = nvl(instrument.getModel());
        }
        String specModel = spec;
        if (!model.isBlank()) {
            specModel = spec.isBlank() ? model : spec + " / " + model;
        }
        String udi = instrument == null ? "" : nvl(instrument.getUdi());
        String barcode = first(udi, first(instrument == null ? null : instrument.getBarcode(),
                first(packItem == null ? null : packItem.getBarcode(), first(item.getBarcode(), inst.getBarcode()))));
        int qty = item.getItemQty() == null || item.getItemQty() < 1 ? 1 : item.getItemQty();
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", item.getId());
        row.put("deptId", nvl(chk.getDeptId()));
        row.put("deptName", nvl(chk.getDeptName()));
        row.put("useDate", date == null ? "" : date.toString());
        row.put("patientName", nvl(chk.getPatientName()));
        row.put("patientNo", nvl(chk.getPatientNo()));
        row.put("surgeryName", nvl(chk.getSurgeryName()));
        row.put("surgeonName", nvl(chk.getSurgeonName()));
        row.put("implantName", first(item.getTemplateName(), inst.getTemplateName()));
        row.put("specModel", specModel);
        row.put("udiBarcode", barcode);
        row.put("lotNo", first(inst.getSterLoadNo(), inst.getDeviceNo()));
        row.put("qty", qty);
        row.put("checker1", first(chk.getScannerName(), chk.getCheckerName()));
        row.put("checker2", nvl(chk.getScannerName()).isBlank() ? "" : nvl(chk.getCheckerName()));
        return row;
    }

    private void addRemark(Set<String> remarks, String remark) {
        if (remark != null && !remark.isBlank()) {
            remarks.add(remark.trim());
        }
    }

    private BigDecimal momRate(int monthQty, int lastQty) {
        if (lastQty <= 0) {
            return monthQty <= 0 ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : null;
        }
        return BigDecimal.valueOf((monthQty - lastQty) * 100.0 / lastQty).setScale(2, RoundingMode.HALF_UP);
    }

    private LocalDate useDate(CssdUseCheck chk) {
        if (chk.getCheckedAt() != null) {
            return chk.getCheckedAt().toLocalDate();
        }
        if (chk.getSurgeryDate() != null) {
            return chk.getSurgeryDate();
        }
        return dateOf(chk.getCreatedAt());
    }

    private void applyActualCount(Map<String, MonthAgg> agg, LocalDate from, LocalDate to, String deptId) {
        QueryWrapper<CssdStockCountBill> w = new QueryWrapper<CssdStockCountBill>()
                .eq("count_kind", "dept")
                .in("bill_status", "counted", "submitted")
                .orderByDesc("created_at");
        orgScope.applyListFilter(w);
        if (deptId != null && !deptId.isBlank()) {
            w.eq("dept_id", deptId);
        }
        List<CssdStockCountBill> bills = countBillMapper.selectList(w);
        Map<String, CssdStockCountBill> latestByDept = new HashMap<>();
        for (CssdStockCountBill bill : bills) {
            LocalDate date = dateOf(bill.getCreatedAt());
            if (date == null || date.isBefore(from) || date.isAfter(to)) {
                continue;
            }
            String billDeptId = nvl(bill.getDeptId());
            latestByDept.putIfAbsent(billDeptId, bill);
        }
        String scope = orgScope.currentOrgId();
        Map<String, Integer> actualByTemplate = new HashMap<>();
        for (CssdStockCountBill bill : latestByDept.values()) {
            LambdaQueryWrapper<CssdStockCountItem> iw = new LambdaQueryWrapper<CssdStockCountItem>()
                    .eq(CssdStockCountItem::getBillId, bill.getId());
            if (scope != null) {
                iw.eq(CssdStockCountItem::getOrgId, scope);
            }
            for (CssdStockCountItem item : countItemMapper.selectList(iw)) {
                int countQty = item.getCountQty() == null ? 0 : item.getCountQty();
                boolean counted = countQty > 0 || (item.getCountedFlag() != null && item.getCountedFlag() == 1);
                if (!counted) {
                    continue;
                }
                String key = nvl(item.getTemplateId()).isBlank() ? nvl(item.getTemplateName()) : item.getTemplateId();
                if (key.isBlank()) {
                    continue;
                }
                actualByTemplate.merge(key, countQty, Integer::sum);
                MonthAgg row = agg.computeIfAbsent(key, k -> new MonthAgg(item.getTemplateId(), item.getTemplateName(), bill.getDeptId()));
                if (row.templateName.isBlank()) {
                    row.templateName = nvl(item.getTemplateName());
                }
            }
        }
        for (Map.Entry<String, Integer> e : actualByTemplate.entrySet()) {
            MonthAgg row = agg.get(e.getKey());
            if (row != null) {
                row.actualQty = e.getValue();
            }
        }
    }

    private List<FlowEvent> loadEvents() {
        List<FlowEvent> events = new ArrayList<>();
        events.addAll(receiveEvents());
        events.addAll(useEvents());
        events.addAll(returnEvents());
        events.addAll(countLossEvents());
        return events;
    }

    private List<FlowEvent> receiveEvents() {
        QueryWrapper<CssdDistBill> w = new QueryWrapper<CssdDistBill>().orderByAsc("dist_at");
        support.applyListFilter(w);
        List<FlowEvent> events = new ArrayList<>();
        String scope = orgScope.currentOrgId();
        for (CssdDistBill dist : distBillMapper.selectList(w)) {
            List<CssdDistItem> items = distItemMapper.selectList(new LambdaQueryWrapper<CssdDistItem>()
                    .eq(CssdDistItem::getBillId, dist.getId())
                    .orderByAsc(CssdDistItem::getLineNo));
            for (CssdDistItem item : items) {
                CssdPackInstance inst = loadInst(item.getInstanceId(), scope);
                if (inst != null && "distributed".equals(inst.getStatus())) {
                    continue;
                }
                if (inst == null && dist.getReceivedAt() == null) {
                    continue;
                }
                OffsetDateTime at = receiveAt(dist, inst);
                if (at == null) {
                    continue;
                }
                FlowEvent event = new FlowEvent();
                event.id = "R-" + item.getId();
                event.order = 1;
                event.at = at;
                event.bizDate = dateOf(at);
                event.bizType = "领用";
                event.billNo = first(dist.getBillNo(), item.getBillNo());
                event.deptId = nvl(dist.getDeptId());
                event.deptName = nvl(dist.getDeptName());
                event.templateId = first(item.getTemplateId(), inst == null ? null : inst.getTemplateId());
                event.templateName = first(item.getTemplateName(), inst == null ? null : inst.getTemplateName());
                event.sterBatch = inst == null ? first(item.getLoadNo(), item.getDeviceNo())
                        : first(inst.getSterLoadNo(), inst.getDeviceNo());
                event.expireDate = item.getExpireDate() != null ? item.getExpireDate().toString()
                        : (inst != null && inst.getExpireDate() != null ? inst.getExpireDate().toString() : "");
                event.inQty = 1;
                event.outQty = 0;
                event.staffName = first(dist.getReceiverName(), dist.getDistStaffName());
                events.add(event);
            }
        }
        return events;
    }

    private List<FlowEvent> useEvents() {
        QueryWrapper<CssdUseCheck> w = new QueryWrapper<CssdUseCheck>()
                .eq("check_kind", "reg")
                .eq("check_status", "submitted")
                .orderByAsc("checked_at");
        support.applyListFilter(w);
        List<FlowEvent> events = new ArrayList<>();
        String scope = orgScope.currentOrgId();
        for (CssdUseCheck chk : useCheckMapper.selectList(w)) {
            List<CssdUseCheckItem> items = useCheckItemMapper.selectList(new LambdaQueryWrapper<CssdUseCheckItem>()
                    .eq(CssdUseCheckItem::getCheckId, chk.getId())
                    .orderByAsc(CssdUseCheckItem::getLineNo));
            for (CssdUseCheckItem item : items) {
                CssdPackInstance inst = loadInst(item.getInstanceId(), scope);
                OffsetDateTime at = chk.getCheckedAt() != null ? chk.getCheckedAt() : chk.getUpdatedAt();
                if (at == null) {
                    at = chk.getCreatedAt();
                }
                FlowEvent event = new FlowEvent();
                event.id = "U-" + item.getId();
                event.order = 2;
                event.at = at;
                event.bizDate = dateOf(at);
                event.bizType = "使用";
                event.billNo = first(chk.getCheckNo(), chk.getApplyBillNo());
                event.deptId = nvl(chk.getDeptId());
                event.deptName = nvl(chk.getDeptName());
                event.templateId = first(item.getTemplateId(), inst == null ? null : inst.getTemplateId());
                event.templateName = first(item.getTemplateName(), inst == null ? null : inst.getTemplateName());
                event.sterBatch = inst == null ? nvl(item.getDeviceNo()) : first(inst.getSterLoadNo(), inst.getDeviceNo());
                event.expireDate = item.getExpireDate() != null ? item.getExpireDate().toString()
                        : (inst != null && inst.getExpireDate() != null ? inst.getExpireDate().toString() : "");
                event.inQty = 0;
                event.outQty = 1;
                event.staffName = nvl(chk.getCheckerName());
                events.add(event);
            }
        }
        return events;
    }

    private List<FlowEvent> returnEvents() {
        QueryWrapper<CssdReturnBill> w = new QueryWrapper<CssdReturnBill>()
                .eq("bill_status", "closed")
                .orderByAsc("verified_at");
        support.applyListFilter(w);
        List<FlowEvent> events = new ArrayList<>();
        String scope = orgScope.currentOrgId();
        for (CssdReturnBill bill : returnBillMapper.selectList(w)) {
            LambdaQueryWrapper<CssdReturnItem> iw = new LambdaQueryWrapper<CssdReturnItem>()
                    .eq(CssdReturnItem::getBillId, bill.getId())
                    .orderByAsc(CssdReturnItem::getLineNo);
            if (scope != null) {
                iw.eq(CssdReturnItem::getOrgId, scope);
            }
            for (CssdReturnItem item : returnItemMapper.selectList(iw)) {
                CssdPackInstance inst = loadInst(item.getInstanceId(), scope);
                OffsetDateTime at = bill.getVerifiedAt() != null ? bill.getVerifiedAt()
                        : (bill.getReceivedAt() != null ? bill.getReceivedAt() : bill.getUpdatedAt());
                FlowEvent event = new FlowEvent();
                event.id = "T-" + item.getId();
                event.order = 3;
                event.at = at;
                event.bizDate = dateOf(at);
                event.bizType = "退回";
                event.billNo = first(bill.getBillNo(), item.getBillNo());
                event.deptId = nvl(bill.getDeptId());
                event.deptName = nvl(bill.getDeptName());
                event.templateId = first(item.getTemplateId(), inst == null ? null : inst.getTemplateId());
                event.templateName = first(item.getTemplateName(), inst == null ? null : inst.getTemplateName());
                event.sterBatch = inst == null ? "" : first(inst.getSterLoadNo(), inst.getDeviceNo());
                event.expireDate = item.getExpireDate() != null ? item.getExpireDate().toString()
                        : (inst != null && inst.getExpireDate() != null ? inst.getExpireDate().toString() : "");
                event.inQty = 0;
                event.outQty = item.getQty() == null ? 1 : item.getQty();
                event.staffName = first(bill.getVerifyStaffName(), bill.getApplicantName());
                events.add(event);
            }
        }
        return events;
    }

    private List<FlowEvent> countLossEvents() {
        QueryWrapper<CssdStockCountBill> w = new QueryWrapper<CssdStockCountBill>()
                .eq("count_kind", "dept")
                .eq("profit_loss_status", "done")
                .orderByAsc("profit_loss_at");
        orgScope.applyListFilter(w);
        List<FlowEvent> events = new ArrayList<>();
        String scope = orgScope.currentOrgId();
        for (CssdStockCountBill bill : countBillMapper.selectList(w)) {
            LambdaQueryWrapper<CssdStockCountItem> iw = new LambdaQueryWrapper<CssdStockCountItem>()
                    .eq(CssdStockCountItem::getBillId, bill.getId())
                    .orderByAsc(CssdStockCountItem::getLineNo);
            if (scope != null) {
                iw.eq(CssdStockCountItem::getOrgId, scope);
            }
            for (CssdStockCountItem item : countItemMapper.selectList(iw)) {
                int bookQty = item.getQty() == null ? 1 : item.getQty();
                int countQty = item.getCountQty() == null ? 0 : item.getCountQty();
                boolean counted = countQty > 0 || (item.getCountedFlag() != null && item.getCountedFlag() == 1);
                if (!counted || countQty >= bookQty) {
                    continue;
                }
                CssdPackInstance inst = loadInst(item.getInstanceId(), scope);
                OffsetDateTime at = bill.getProfitLossAt() != null ? bill.getProfitLossAt() : bill.getUpdatedAt();
                FlowEvent event = new FlowEvent();
                event.id = "C-" + item.getId();
                event.order = 4;
                event.at = at;
                event.bizDate = dateOf(at);
                event.bizType = "盘点";
                event.billNo = nvl(bill.getBillNo());
                event.deptId = nvl(bill.getDeptId());
                event.deptName = nvl(bill.getDeptName());
                event.templateId = first(item.getTemplateId(), inst == null ? null : inst.getTemplateId());
                event.templateName = first(item.getTemplateName(), inst == null ? null : inst.getTemplateName());
                event.sterBatch = inst == null ? "" : first(inst.getSterLoadNo(), inst.getDeviceNo());
                event.expireDate = inst != null && inst.getExpireDate() != null ? inst.getExpireDate().toString() : "";
                event.inQty = 0;
                event.outQty = bookQty - countQty;
                event.staffName = first(bill.getReceiverName(), bill.getCheckerName());
                events.add(event);
            }
        }
        return events;
    }

    private Map<String, Object> flowRow(FlowEvent event, int balanceQty) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", event.id);
        row.put("bizDate", event.bizDate == null ? "" : event.bizDate.toString());
        row.put("bizType", event.bizType);
        row.put("billNo", nvl(event.billNo));
        row.put("deptId", nvl(event.deptId));
        row.put("deptName", nvl(event.deptName));
        row.put("templateId", nvl(event.templateId));
        row.put("templateName", nvl(event.templateName));
        row.put("sterBatch", nvl(event.sterBatch));
        row.put("expireDate", nvl(event.expireDate));
        row.put("receiveQty", event.inQty);
        row.put("useQty", event.outQty);
        row.put("balanceQty", balanceQty);
        row.put("staffName", nvl(event.staffName));
        return row;
    }

    private CssdPackInstance loadInst(String instanceId, String scope) {
        if (instanceId == null || instanceId.isBlank()) {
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

    private OffsetDateTime receiveAt(CssdDistBill dist, CssdPackInstance inst) {
        if (dist.getReceivedAt() != null) {
            return dist.getReceivedAt();
        }
        if (inst != null && ("received".equals(inst.getStatus()) || "pre_checked".equals(inst.getStatus()))) {
            return inst.getUpdatedAt();
        }
        if (dist.getDistAt() != null) {
            return dist.getDistAt();
        }
        return inst == null ? null : inst.getUpdatedAt();
    }

    private String diffRemark(Integer actualQty, Integer diff) {
        if (actualQty == null) {
            return "未盘点";
        }
        if (diff == null || diff == 0) {
            return "账实相符";
        }
        return diff < 0 ? "盘亏" : "盘盈";
    }

    private YearMonth parseMonth(String month) {
        if (month != null && month.matches("\\d{4}-\\d{2}")) {
            return YearMonth.parse(month);
        }
        return YearMonth.now();
    }

    private LocalDate dateOf(OffsetDateTime at) {
        return at == null ? null : at.toLocalDate();
    }

    private String balanceKey(String deptId, String templateId, String templateName) {
        String tpl = nvl(templateId).isBlank() ? nvl(templateName) : templateId;
        return nvl(deptId) + "|" + tpl;
    }

    private String first(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        return nvl(b);
    }

    private String nvl(String v) {
        return v == null ? "" : v;
    }

    private static final class FlowEvent {
        private String id;
        private int order;
        private OffsetDateTime at;
        private LocalDate bizDate;
        private String bizType;
        private String billNo;
        private String deptId;
        private String deptName;
        private String templateId;
        private String templateName;
        private String sterBatch;
        private String expireDate;
        private int inQty;
        private int outQty;
        private String staffName;
    }

    private static final class MonthAgg {
        private final String templateId;
        private String templateName;
        private final String deptId;
        private int beginQty;
        private int receiveQty;
        private int useQty;
        private int returnQty;
        private int lossQty;
        private Integer actualQty;

        private MonthAgg(String templateId, String templateName, String deptId) {
            this.templateId = templateId == null ? "" : templateId;
            this.templateName = templateName == null ? "" : templateName;
            this.deptId = deptId == null ? "" : deptId;
        }
    }

    private static final class UseStatAgg {
        private final String templateId;
        private String templateName;
        private int lastQty;
        private int monthQty;
        private final Set<String> checkIds = new HashSet<>();
        private final Set<String> remarks = new LinkedHashSet<>();

        private UseStatAgg(String templateId, String templateName) {
            this.templateId = templateId == null ? "" : templateId;
            this.templateName = templateName == null ? "" : templateName;
        }
    }
}
