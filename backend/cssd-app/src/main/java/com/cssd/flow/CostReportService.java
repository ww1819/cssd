package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdDeptChargeBill;
import com.cssd.infra.entity.CssdPackCostBill;
import com.cssd.infra.mapper.CssdDeptChargeBillMapper;
import com.cssd.infra.mapper.CssdPackCostBillMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CostReportService {
    private final FlowSupport support;
    private final DeptChargeService deptChargeService;
    private final CssdDeptChargeBillMapper chargeMapper;
    private final CssdPackCostBillMapper costBillMapper;

    public CostReportService(FlowSupport support, DeptChargeService deptChargeService,
                             CssdDeptChargeBillMapper chargeMapper, CssdPackCostBillMapper costBillMapper) {
        this.support = support;
        this.deptChargeService = deptChargeService;
        this.chargeMapper = chargeMapper;
        this.costBillMapper = costBillMapper;
    }

    @Transactional
    public Map<String, Object> report(String from, String to, String deptId, String packType) {
        LocalDate start = parseDate(from, LocalDate.now().withDayOfMonth(1));
        LocalDate end = parseDate(to, LocalDate.now());
        if (end.isBefore(start)) {
            throw new BizException("统计结束日期不能早于开始日期");
        }
        deptChargeService.syncSources();

        QueryWrapper<CssdDeptChargeBill> w = new QueryWrapper<CssdDeptChargeBill>()
                .ge("surgery_date", start)
                .le("surgery_date", end)
                .orderByAsc("dept_name");
        support.applyListFilter(w);
        if (deptId != null && !deptId.isBlank()) {
            w.eq("dept_id", deptId.trim());
        }
        if ("external".equals(packType)) {
            w.eq("external_flag", 1);
        } else if ("normal".equals(packType)) {
            w.and(x -> x.eq("external_flag", 0).or().isNull("external_flag"));
        }
        List<CssdDeptChargeBill> rows = chargeMapper.selectList(w);

        Totals all = new Totals();
        Map<String, Totals> byDept = new LinkedHashMap<>();
        Map<String, Totals> byTemplate = new LinkedHashMap<>();
        Map<String, Totals> externalByDept = new LinkedHashMap<>();
        Map<String, Totals> urgentByDept = new LinkedHashMap<>();
        Map<String, DiffAgg> diffByTemplate = new LinkedHashMap<>();

        for (CssdDeptChargeBill row : rows) {
            Line line = lineOf(row);
            all.add(line);
            byDept.computeIfAbsent(line.deptName, k -> new Totals()).add(line);
            byTemplate.computeIfAbsent(line.templateName, k -> new Totals()).add(line);
            if (line.external) {
                externalByDept.computeIfAbsent(line.deptName, k -> new Totals()).add(line);
            }
            if (line.urgent) {
                urgentByDept.computeIfAbsent(line.deptName, k -> new Totals()).add(line);
            }
            DiffAgg diff = diffByTemplate.computeIfAbsent(line.templateName, k -> new DiffAgg(line.templateName));
            diff.packQty += line.qty;
            diff.standard = diff.standard.add(line.total);
            diff.actual = diff.actual.add(line.actual);
        }

        Map<String, Object> summary = all.toSummary();
        summary.put("from", start.toString());
        summary.put("to", end.toString());
        summary.put("deptId", deptId == null ? "" : deptId);
        summary.put("packType", packType == null || packType.isBlank() ? "all" : packType);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("summary", summary);
        data.put("compose", composeOf(all));
        data.put("deptRows", deptRows(byDept, all.total));
        data.put("deptBars", barsOf(byDept));
        data.put("templateRows", deptRows(byTemplate, all.total));
        data.put("diffRows", diffRows(diffByTemplate));
        data.put("externalRows", deptRows(externalByDept, all.externalCost));
        data.put("urgentRows", urgentRows(urgentByDept));
        data.put("diffSummary", diffSummary(diffByTemplate));
        return data;
    }

    private Line lineOf(CssdDeptChargeBill row) {
        int qty = row.getQty() == null || row.getQty() == 0 ? 1 : Math.abs(row.getQty());
        int sign = ("reversed".equals(row.getBillStatus()) || nz(row.getAmount()).compareTo(BigDecimal.ZERO) < 0) ? -1 : 1;
        Line line = new Line();
        line.deptName = first(row.getDeptName(), "未登记科室");
        line.templateName = first(row.getTemplateName(), "未登记器械包");
        line.qty = qty * sign;
        line.material = money(nz(row.getMaterialCost()).multiply(BigDecimal.valueOf(qty))).multiply(BigDecimal.valueOf(sign));
        line.labor = money(nz(row.getLaborCost()).multiply(BigDecimal.valueOf(qty))).multiply(BigDecimal.valueOf(sign));
        line.equip = money(nz(row.getEquipCost()).multiply(BigDecimal.valueOf(qty))).multiply(BigDecimal.valueOf(sign));
        line.instrument = money(nz(row.getInstrumentCost()).multiply(BigDecimal.valueOf(qty))).multiply(BigDecimal.valueOf(sign));
        line.total = money(line.material.add(line.labor).add(line.equip).add(line.instrument));
        line.urgent = row.getUrgentFlag() != null && row.getUrgentFlag() == 1;
        line.external = row.getExternalFlag() != null && row.getExternalFlag() == 1;
        line.urgentAmount = line.urgent && sign > 0 ? money(nz(row.getUrgentAmount())) : BigDecimal.ZERO;
        line.actual = actualOf(row, line.total, sign);
        return line;
    }

    private BigDecimal actualOf(CssdDeptChargeBill row, BigDecimal standard, int sign) {
        if (row.getCostBillId() == null || row.getCostBillId().isBlank()) {
            return standard;
        }
        CssdPackCostBill cost = costBillMapper.selectById(row.getCostBillId());
        if (cost == null || cost.getStandardTotal() == null || cost.getStandardTotal().compareTo(BigDecimal.ZERO) == 0
                || cost.getActualTotal() == null) {
            return standard;
        }
        try {
            support.requireOrg(cost.getOrgId());
        } catch (BizException e) {
            return standard;
        }
        BigDecimal ratio = cost.getActualTotal().divide(cost.getStandardTotal(), 6, RoundingMode.HALF_UP);
        return money(standard.abs().multiply(ratio)).multiply(BigDecimal.valueOf(sign));
    }

    private List<Map<String, Object>> composeOf(Totals all) {
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(compose("耗材", all.material, all.total, "包装材料、指示卡及按器械件数计耗材"));
        rows.add(compose("人工", all.labor, all.total, "包装岗标准工时分摊"));
        rows.add(compose("设备能耗", all.equip, all.total, "清洗机与灭菌器按锅次分摊"));
        rows.add(compose("器械折旧", all.instrument, all.total, "器械按使用次数折旧"));
        return rows;
    }

    private Map<String, Object> compose(String name, BigDecimal amount, BigDecimal total, String basis) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("name", name);
        row.put("amount", money(amount));
        row.put("ratio", ratio(amount, total));
        row.put("basis", basis);
        return row;
    }

    private List<Map<String, Object>> deptRows(Map<String, Totals> map, BigDecimal total) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<String, Totals> e : map.entrySet()) {
            Map<String, Object> row = e.getValue().toRow(e.getKey());
            row.put("ratio", ratio(e.getValue().total, total));
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> (BigDecimal) r.get("totalCost")).reversed());
        return rows;
    }

    private List<Map<String, Object>> barsOf(Map<String, Totals> map) {
        List<Map<String, Object>> rows = new ArrayList<>();
        map.entrySet().stream()
                .sorted((a, b) -> b.getValue().total.compareTo(a.getValue().total))
                .limit(8)
                .forEach(e -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("name", e.getKey());
                    row.put("amount", money(e.getValue().total));
                    rows.add(row);
                });
        return rows;
    }

    private List<Map<String, Object>> diffRows(Map<String, DiffAgg> map) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (DiffAgg agg : map.values()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("templateName", agg.templateName);
            row.put("packQty", agg.packQty);
            row.put("standardCost", money(agg.standard));
            row.put("actualCost", money(agg.actual));
            row.put("diffAmount", money(agg.actual.subtract(agg.standard)));
            row.put("diffRate", ratio(agg.actual.subtract(agg.standard), agg.standard.abs()));
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> ((BigDecimal) r.get("diffAmount")).abs()).reversed());
        return rows;
    }

    private Map<String, Object> diffSummary(Map<String, DiffAgg> map) {
        BigDecimal standard = BigDecimal.ZERO;
        BigDecimal actual = BigDecimal.ZERO;
        for (DiffAgg agg : map.values()) {
            standard = standard.add(agg.standard);
            actual = actual.add(agg.actual);
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("standardCost", money(standard));
        row.put("actualCost", money(actual));
        row.put("diffAmount", money(actual.subtract(standard)));
        row.put("diffRate", ratio(actual.subtract(standard), standard.abs()));
        return row;
    }

    private List<Map<String, Object>> urgentRows(Map<String, Totals> map) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<String, Totals> e : map.entrySet()) {
            Map<String, Object> row = e.getValue().toRow(e.getKey());
            row.put("urgentAmount", money(e.getValue().urgentAmount));
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> (BigDecimal) r.get("totalCost")).reversed());
        return rows;
    }

    private BigDecimal ratio(BigDecimal part, BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        return nz(part).multiply(new BigDecimal("100")).divide(total, 1, RoundingMode.HALF_UP);
    }

    private LocalDate parseDate(String raw, LocalDate fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return LocalDate.parse(raw.trim().substring(0, 10));
        } catch (Exception e) {
            return fallback;
        }
    }

    private BigDecimal money(BigDecimal v) {
        return nz(v).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private String first(String... vals) {
        for (String v : vals) {
            if (v != null && !v.isBlank()) return v;
        }
        return "";
    }

    private static class Line {
        private String deptName;
        private String templateName;
        private int qty;
        private BigDecimal material = BigDecimal.ZERO;
        private BigDecimal labor = BigDecimal.ZERO;
        private BigDecimal equip = BigDecimal.ZERO;
        private BigDecimal instrument = BigDecimal.ZERO;
        private BigDecimal total = BigDecimal.ZERO;
        private BigDecimal actual = BigDecimal.ZERO;
        private BigDecimal urgentAmount = BigDecimal.ZERO;
        private boolean urgent;
        private boolean external;
    }

    private class Totals {
        private int packQty;
        private int urgentQty;
        private int externalQty;
        private BigDecimal material = BigDecimal.ZERO;
        private BigDecimal labor = BigDecimal.ZERO;
        private BigDecimal equip = BigDecimal.ZERO;
        private BigDecimal instrument = BigDecimal.ZERO;
        private BigDecimal total = BigDecimal.ZERO;
        private BigDecimal actual = BigDecimal.ZERO;
        private BigDecimal urgentAmount = BigDecimal.ZERO;
        private BigDecimal externalCost = BigDecimal.ZERO;

        private void add(Line line) {
            packQty += line.qty;
            material = material.add(line.material);
            labor = labor.add(line.labor);
            equip = equip.add(line.equip);
            instrument = instrument.add(line.instrument);
            total = total.add(line.total);
            actual = actual.add(line.actual);
            if (line.urgent) {
                urgentQty += line.qty;
                urgentAmount = urgentAmount.add(line.urgentAmount);
            }
            if (line.external) {
                externalQty += line.qty;
                externalCost = externalCost.add(line.total);
            }
        }

        private Map<String, Object> toSummary() {
            Map<String, Object> row = toRow(null);
            row.put("urgentQty", urgentQty);
            row.put("externalQty", externalQty);
            row.put("urgentAmount", money(urgentAmount));
            row.put("externalCost", money(externalCost));
            row.put("actualCost", money(actual));
            return row;
        }

        private Map<String, Object> toRow(String name) {
            Map<String, Object> row = new LinkedHashMap<>();
            if (name != null) {
                row.put("name", name);
                row.put("deptName", name);
                row.put("templateName", name);
            }
            row.put("packQty", packQty);
            row.put("materialCost", money(material));
            row.put("laborCost", money(labor));
            row.put("equipCost", money(equip));
            row.put("instrumentCost", money(instrument));
            row.put("totalCost", money(total));
            return row;
        }
    }

    private static class DiffAgg {
        private final String templateName;
        private int packQty;
        private BigDecimal standard = BigDecimal.ZERO;
        private BigDecimal actual = BigDecimal.ZERO;

        private DiffAgg(String templateName) {
            this.templateName = templateName;
        }
    }
}
