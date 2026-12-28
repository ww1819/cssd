package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdRecycleBill;
import com.cssd.infra.entity.CssdRecycleItem;
import com.cssd.infra.entity.CssdStaff;
import com.cssd.infra.entity.CssdSterLoad;
import com.cssd.infra.entity.CssdSterLoadItem;
import com.cssd.infra.entity.CssdWashBatch;
import com.cssd.infra.entity.CssdWashItem;
import com.cssd.infra.entity.CssdWorkloadBill;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdRecycleBillMapper;
import com.cssd.infra.mapper.CssdRecycleItemMapper;
import com.cssd.infra.mapper.CssdStaffMapper;
import com.cssd.infra.mapper.CssdSterLoadItemMapper;
import com.cssd.infra.mapper.CssdSterLoadMapper;
import com.cssd.infra.mapper.CssdWashBatchMapper;
import com.cssd.infra.mapper.CssdWashItemMapper;
import com.cssd.infra.mapper.CssdWorkloadBillMapper;
import com.cssd.security.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class WorkloadService {
    private static final BigDecimal RECYCLE_MIN = new BigDecimal("2");
    private static final BigDecimal PACK_MIN = new BigDecimal("3");
    private static final BigDecimal WASH_FALLBACK_MIN = new BigDecimal("45");
    private static final BigDecimal STER_FALLBACK_MIN = new BigDecimal("60");

    private final FlowSupport support;
    private final CssdRecycleBillMapper recycleBillMapper;
    private final CssdRecycleItemMapper recycleItemMapper;
    private final CssdWashBatchMapper washBatchMapper;
    private final CssdWashItemMapper washItemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdSterLoadMapper sterLoadMapper;
    private final CssdSterLoadItemMapper sterItemMapper;
    private final CssdStaffMapper staffMapper;
    private final CssdWorkloadBillMapper billMapper;
    private final ObjectMapper objectMapper;

    public WorkloadService(FlowSupport support, CssdRecycleBillMapper recycleBillMapper,
                           CssdRecycleItemMapper recycleItemMapper, CssdWashBatchMapper washBatchMapper,
                           CssdWashItemMapper washItemMapper, CssdPackInstanceMapper instanceMapper,
                           CssdSterLoadMapper sterLoadMapper, CssdSterLoadItemMapper sterItemMapper,
                           CssdStaffMapper staffMapper, CssdWorkloadBillMapper billMapper, ObjectMapper objectMapper) {
        this.support = support;
        this.recycleBillMapper = recycleBillMapper;
        this.recycleItemMapper = recycleItemMapper;
        this.washBatchMapper = washBatchMapper;
        this.washItemMapper = washItemMapper;
        this.instanceMapper = instanceMapper;
        this.sterLoadMapper = sterLoadMapper;
        this.sterItemMapper = sterItemMapper;
        this.staffMapper = staffMapper;
        this.billMapper = billMapper;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> report(String from, String to, String dim) {
        LocalDate start = parseDate(from, LocalDate.now().withDayOfMonth(1));
        LocalDate end = parseDate(to, LocalDate.now());
        if (end.isBefore(start)) {
            throw new BizException("统计结束日期不能早于开始日期");
        }
        String dimension = normalizeDim(dim);
        Map<String, StaffSnap> staffMap = loadStaff();

        List<CssdRecycleBill> recycleBills = recycleBills(start, end);
        Map<String, CssdRecycleBill> recycleById = indexBills(recycleBills);
        List<CssdRecycleItem> recycleItems = recycleById.isEmpty() ? List.of()
                : recycleItemMapper.selectList(new LambdaQueryWrapper<CssdRecycleItem>()
                .in(CssdRecycleItem::getBillId, recycleById.keySet()));

        List<CssdWashBatch> washBatches = washBatches(start, end);
        Map<String, CssdWashBatch> washById = indexWash(washBatches);
        List<CssdWashItem> washItems = washById.isEmpty() ? List.of()
                : washItemMapper.selectList(new LambdaQueryWrapper<CssdWashItem>()
                .in(CssdWashItem::getBatchId, washById.keySet()));

        List<CssdPackInstance> packs = packedInstances(start, end);
        List<CssdSterLoad> loads = sterLoads(start, end);
        Map<String, CssdSterLoad> loadById = indexLoads(loads);
        List<CssdSterLoadItem> sterItems = loadById.isEmpty() ? List.of()
                : sterItemMapper.selectList(new LambdaQueryWrapper<CssdSterLoadItem>()
                .in(CssdSterLoadItem::getLoadId, loadById.keySet()));

        Map<String, CssdRecycleBill> washRecycleBills = loadRecycleBills(washItems);
        Map<String, CssdRecycleItem> washRecycleItems = loadRecycleItems(washItems);
        Map<String, CssdPackInstance> sterPacks = loadSterPacks(sterItems);

        int recycleQty = 0;
        Map<String, Agg> recycleAgg = new LinkedHashMap<>();
        Map<String, Integer> staffPacks = new LinkedHashMap<>();
        for (CssdRecycleItem item : recycleItems) {
            CssdRecycleBill bill = recycleById.get(item.getBillId());
            if (bill == null) continue;
            int qty = item.getQty() == null || item.getQty() < 1 ? 1 : item.getQty();
            recycleQty += qty;
            String staffName = first(bill.getRecycStaffName(), bill.getReceiverName(), "未登记");
            StaffSnap staff = staffOf(staffMap, bill.getRecycStaffId(), staffName);
            String key;
            String name;
            String roleName;
            if ("dept".equals(dimension)) {
                key = first(bill.getDeptName(), "未登记科室");
                name = key;
                roleName = "申领科室";
            } else if ("role".equals(dimension)) {
                key = staff.roleLabel;
                name = staff.roleLabel;
                roleName = staff.roleLabel;
            } else if ("device".equals(dimension)) {
                key = "人工回收";
                name = "人工回收";
                roleName = "回收";
            } else {
                key = staffName;
                name = staffName;
                roleName = staff.roleLabel;
            }
            Agg agg = recycleAgg.computeIfAbsent(key, k -> new Agg(name, roleName));
            agg.packQty += qty;
            agg.minutes = agg.minutes.add(RECYCLE_MIN.multiply(BigDecimal.valueOf(qty)));
            addStaff(staffPacks, staffName, qty);
        }

        int washQty = 0;
        Map<String, Agg> washAgg = new LinkedHashMap<>();
        Map<String, List<CssdWashItem>> washItemsByBatch = new LinkedHashMap<>();
        for (CssdWashItem item : washItems) {
            washItemsByBatch.computeIfAbsent(item.getBatchId(), k -> new ArrayList<>()).add(item);
            washQty += washItemQty(item, washRecycleItems);
        }
        for (CssdWashBatch batch : washBatches) {
            List<CssdWashItem> items = washItemsByBatch.getOrDefault(batch.getId(), List.of());
            int qty = 0;
            for (CssdWashItem item : items) {
                qty += washItemQty(item, washRecycleItems);
            }
            String device = first(batch.getDeviceName(), batch.getDeviceNo(), "未登记设备");
            String operator = first(batch.getOperatorName(), "未登记");
            StaffSnap staff = staffOf(staffMap, batch.getOperatorId(), operator);
            BigDecimal minutes = durationMin(batch.getStartedAt(), batch.getFinishedAt(), WASH_FALLBACK_MIN);
            addStaff(staffPacks, operator, qty);
            if ("dept".equals(dimension)) {
                Map<String, Integer> deptQty = new LinkedHashMap<>();
                for (CssdWashItem item : items) {
                    CssdRecycleBill bill = washRecycleBills.get(item.getRecycleBillId());
                    String dept = first(bill == null ? null : bill.getDeptName(), "未登记科室");
                    deptQty.merge(dept, washItemQty(item, washRecycleItems), Integer::sum);
                }
                if (deptQty.isEmpty()) {
                    deptQty.put("未登记科室", 0);
                }
                for (Map.Entry<String, Integer> e : deptQty.entrySet()) {
                    Agg agg = washAgg.computeIfAbsent(e.getKey(), k -> new Agg(e.getKey(), device));
                    agg.batchQty += 1;
                    agg.packQty += e.getValue();
                    agg.minutes = agg.minutes.add(minutes);
                }
            } else {
                String key;
                String extra;
                if ("role".equals(dimension)) {
                    key = staff.roleLabel;
                    extra = staff.roleLabel;
                } else if ("staff".equals(dimension) || "device".equals(dimension)) {
                    key = device;
                    extra = device;
                } else {
                    key = operator;
                    extra = staff.roleLabel;
                }
                Agg agg = washAgg.computeIfAbsent(key, k -> new Agg(key, extra));
                agg.batchQty += 1;
                agg.packQty += qty;
                agg.minutes = agg.minutes.add(minutes);
            }
        }

        int packQty = packs.size();
        Map<String, Agg> packAgg = new LinkedHashMap<>();
        for (CssdPackInstance inst : packs) {
            String staffName = first(inst.getPackerName(), "未登记");
            StaffSnap staff = staffOf(staffMap, inst.getPackerId(), staffName);
            String key;
            String name;
            String roleName;
            if ("role".equals(dimension)) {
                key = staff.roleLabel;
                name = staff.roleLabel;
                roleName = staff.roleLabel;
            } else if ("dept".equals(dimension)) {
                key = first(inst.getOwnerDeptName(), "未登记科室");
                name = key;
                roleName = "归属科室";
            } else if ("device".equals(dimension)) {
                key = "人工包装";
                name = "人工包装";
                roleName = "包装";
            } else {
                key = staffName;
                name = staffName;
                roleName = staff.roleLabel;
            }
            Agg agg = packAgg.computeIfAbsent(key, k -> new Agg(name, roleName));
            agg.packQty += 1;
            agg.minutes = agg.minutes.add(PACK_MIN);
            addStaff(staffPacks, staffName, 1);
        }

        int sterLoadQty = loads.size();
        int sterPackQty = 0;
        Map<String, Agg> sterAgg = new LinkedHashMap<>();
        Map<String, List<CssdSterLoadItem>> sterItemsByLoad = new LinkedHashMap<>();
        for (CssdSterLoadItem item : sterItems) {
            if (isTest(item.getPackCategory())) continue;
            sterItemsByLoad.computeIfAbsent(item.getLoadId(), k -> new ArrayList<>()).add(item);
            sterPackQty++;
        }
        for (CssdSterLoad load : loads) {
            List<CssdSterLoadItem> items = sterItemsByLoad.getOrDefault(load.getId(), List.of());
            int qty = items.size();
            String device = first(load.getDeviceName(), load.getDeviceNo(), "未登记设备");
            String operator = first(load.getOperatorName(), "未登记");
            StaffSnap staff = staffOf(staffMap, load.getOperatorId(), operator);
            BigDecimal minutes = durationMin(load.getSterStartedAt() != null ? load.getSterStartedAt() : load.getStartedAt(),
                    load.getFinishedAt(), STER_FALLBACK_MIN);
            addStaff(staffPacks, operator, qty);
            if ("dept".equals(dimension)) {
                Map<String, Integer> deptQty = new LinkedHashMap<>();
                for (CssdSterLoadItem item : items) {
                    CssdPackInstance inst = sterPacks.get(item.getInstanceId());
                    String dept = first(inst == null ? null : inst.getOwnerDeptName(), "未登记科室");
                    deptQty.merge(dept, 1, Integer::sum);
                }
                if (deptQty.isEmpty()) {
                    deptQty.put("未登记科室", 0);
                }
                for (Map.Entry<String, Integer> e : deptQty.entrySet()) {
                    Agg agg = sterAgg.computeIfAbsent(e.getKey(), k -> new Agg(e.getKey(), device));
                    agg.batchQty += 1;
                    agg.packQty += e.getValue();
                    agg.minutes = agg.minutes.add(minutes);
                }
            } else {
                String key;
                String extra;
                if ("role".equals(dimension)) {
                    key = staff.roleLabel;
                    extra = staff.roleLabel;
                } else {
                    key = device;
                    extra = device;
                }
                Agg agg = sterAgg.computeIfAbsent(key, k -> new Agg(key, extra));
                agg.batchQty += 1;
                agg.packQty += qty;
                agg.minutes = agg.minutes.add(minutes);
            }
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("recycleQty", recycleQty);
        summary.put("washQty", washQty);
        summary.put("packQty", packQty);
        summary.put("sterLoadQty", sterLoadQty);
        summary.put("sterPackQty", sterPackQty);
        summary.put("from", start.toString());
        summary.put("to", end.toString());
        summary.put("dim", dimension);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("summary", summary);
        data.put("recycleRows", toRows(recycleAgg));
        data.put("washRows", toRows(washAgg));
        data.put("packRows", toRows(packAgg));
        data.put("sterRows", toRows(sterAgg));
        data.put("staffBars", staffBars(staffPacks));
        return data;
    }

    @Transactional
    public CssdWorkloadBill generate(Map<String, Object> body) {
        String from = str(body == null ? null : body.get("from"));
        String to = str(body == null ? null : body.get("to"));
        String dim = str(body == null ? null : body.get("dim"));
        Map<String, Object> report = report(from, to, dim);
        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) report.get("summary");
        LoginUser user = support.user();
        String orgId = support.writeOrgId(user.getOrgId());
        CssdWorkloadBill bill = new CssdWorkloadBill();
        bill.setId(support.id());
        bill.setOrgId(orgId);
        bill.setOrgCode(support.orgCodeOf(orgId));
        bill.setBillNo(support.billNo("WL"));
        bill.setPeriodFrom(parseDate(from, LocalDate.now().withDayOfMonth(1)));
        bill.setPeriodTo(parseDate(to, LocalDate.now()));
        bill.setDimType(normalizeDim(dim));
        bill.setRecycleQty(intVal(summary.get("recycleQty")));
        bill.setWashQty(intVal(summary.get("washQty")));
        bill.setPackQty(intVal(summary.get("packQty")));
        bill.setSterLoadQty(intVal(summary.get("sterLoadQty")));
        bill.setMakerId(user.getStaffId());
        bill.setMakerNo(user.getStaffNo());
        bill.setMakerName(user.getStaffName());
        try {
            bill.setDetailJson(objectMapper.writeValueAsString(report));
        } catch (Exception e) {
            throw new BizException("工作量单保存失败");
        }
        billMapper.insert(bill);
        return bill;
    }

    private List<CssdRecycleBill> recycleBills(LocalDate start, LocalDate end) {
        QueryWrapper<CssdRecycleBill> w = new QueryWrapper<CssdRecycleBill>()
                .in("bill_status", "submitted", "approved")
                .ge("recyc_at", startOf(start))
                .lt("recyc_at", startOf(end.plusDays(1)));
        support.applyListFilter(w);
        return recycleBillMapper.selectList(w);
    }

    private List<CssdWashBatch> washBatches(LocalDate start, LocalDate end) {
        QueryWrapper<CssdWashBatch> w = new QueryWrapper<CssdWashBatch>()
                .eq("batch_status", "finished")
                .and(x -> x.ge("finished_at", startOf(start)).lt("finished_at", startOf(end.plusDays(1)))
                        .or(y -> y.isNull("finished_at").ge("started_at", startOf(start)).lt("started_at", startOf(end.plusDays(1)))));
        support.applyListFilter(w);
        return washBatchMapper.selectList(w);
    }

    private List<CssdPackInstance> packedInstances(LocalDate start, LocalDate end) {
        QueryWrapper<CssdPackInstance> w = new QueryWrapper<CssdPackInstance>()
                .isNotNull("packed_at")
                .ne("status", "voided")
                .ge("packed_at", startOf(start))
                .lt("packed_at", startOf(end.plusDays(1)));
        support.applyListFilter(w);
        List<CssdPackInstance> rows = new ArrayList<>();
        for (CssdPackInstance inst : instanceMapper.selectList(w)) {
            if (!isTest(inst.getPackCategory())) {
                rows.add(inst);
            }
        }
        return rows;
    }

    private List<CssdSterLoad> sterLoads(LocalDate start, LocalDate end) {
        QueryWrapper<CssdSterLoad> w = new QueryWrapper<CssdSterLoad>()
                .eq("load_status", "finished")
                .isNotNull("finished_at")
                .and(x -> x.ge("sterilize_date", start).le("sterilize_date", end)
                        .or(y -> y.isNull("sterilize_date").ge("finished_at", startOf(start)).lt("finished_at", startOf(end.plusDays(1)))));
        support.applyListFilter(w);
        return sterLoadMapper.selectList(w);
    }

    private int washItemQty(CssdWashItem item, Map<String, CssdRecycleItem> recycleItems) {
        if (item.getRecycleItemId() != null && recycleItems.containsKey(item.getRecycleItemId())) {
            CssdRecycleItem ri = recycleItems.get(item.getRecycleItemId());
            return ri.getQty() == null || ri.getQty() < 1 ? 1 : ri.getQty();
        }
        return 1;
    }

    private Map<String, CssdRecycleItem> loadRecycleItems(List<CssdWashItem> washItems) {
        Set<String> ids = new HashSet<>();
        for (CssdWashItem item : washItems) {
            if (item.getRecycleItemId() != null && !item.getRecycleItemId().isBlank()) {
                ids.add(item.getRecycleItemId());
            }
        }
        if (ids.isEmpty()) return Map.of();
        QueryWrapper<CssdRecycleItem> w = new QueryWrapper<CssdRecycleItem>().in("id", ids);
        support.applyListFilter(w);
        Map<String, CssdRecycleItem> map = new LinkedHashMap<>();
        for (CssdRecycleItem item : recycleItemMapper.selectList(w)) {
            map.put(item.getId(), item);
        }
        return map;
    }

    private Map<String, CssdRecycleBill> loadRecycleBills(List<CssdWashItem> washItems) {
        Set<String> ids = new HashSet<>();
        for (CssdWashItem item : washItems) {
            if (item.getRecycleBillId() != null && !item.getRecycleBillId().isBlank()) {
                ids.add(item.getRecycleBillId());
            }
        }
        if (ids.isEmpty()) return Map.of();
        QueryWrapper<CssdRecycleBill> w = new QueryWrapper<CssdRecycleBill>().in("id", ids);
        support.applyListFilter(w);
        return indexBills(recycleBillMapper.selectList(w));
    }

    private Map<String, CssdPackInstance> loadSterPacks(List<CssdSterLoadItem> sterItems) {
        Set<String> ids = new HashSet<>();
        for (CssdSterLoadItem item : sterItems) {
            if (item.getInstanceId() != null && !item.getInstanceId().isBlank()) {
                ids.add(item.getInstanceId());
            }
        }
        if (ids.isEmpty()) return Map.of();
        QueryWrapper<CssdPackInstance> w = new QueryWrapper<CssdPackInstance>().in("id", ids);
        support.applyListFilter(w);
        Map<String, CssdPackInstance> map = new LinkedHashMap<>();
        for (CssdPackInstance inst : instanceMapper.selectList(w)) {
            map.put(inst.getId(), inst);
        }
        return map;
    }

    private Map<String, StaffSnap> loadStaff() {
        Map<String, StaffSnap> map = new LinkedHashMap<>();
        for (CssdStaff staff : staffMapper.selectList(new QueryWrapper<>())) {
            StaffSnap snap = new StaffSnap();
            snap.id = staff.getId();
            snap.name = staff.getStaffName();
            snap.roleLabel = first(roleLabel(staff.getStaffRole()), staff.getJobTitle(), "操作员");
            map.put(staff.getId(), snap);
            if (staff.getStaffName() != null) {
                map.putIfAbsent("name:" + staff.getStaffName(), snap);
            }
        }
        return map;
    }

    private StaffSnap staffOf(Map<String, StaffSnap> map, String id, String name) {
        if (id != null && map.containsKey(id)) {
            return map.get(id);
        }
        if (name != null && map.containsKey("name:" + name)) {
            return map.get("name:" + name);
        }
        StaffSnap snap = new StaffSnap();
        snap.name = first(name, "未登记");
        snap.roleLabel = "操作员";
        return snap;
    }

    private List<Map<String, Object>> toRows(Map<String, Agg> agg) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Agg a : agg.values()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", a.name);
            row.put("roleName", a.roleName);
            row.put("deviceName", a.roleName);
            row.put("packQty", a.packQty);
            row.put("batchQty", a.batchQty);
            row.put("hours", hours(a.minutes));
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> intVal(r.get("packQty"))).reversed());
        return rows;
    }

    private List<Map<String, Object>> staffBars(Map<String, Integer> staffPacks) {
        List<Map<String, Object>> rows = new ArrayList<>();
        staffPacks.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(8)
                .forEach(e -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("name", e.getKey());
                    row.put("qty", e.getValue());
                    rows.add(row);
                });
        return rows;
    }

    private void addStaff(Map<String, Integer> map, String name, int qty) {
        if (name == null || name.isBlank() || "未登记".equals(name) || qty <= 0) {
            return;
        }
        map.merge(name, qty, Integer::sum);
    }

    private Map<String, CssdRecycleBill> indexBills(List<CssdRecycleBill> bills) {
        Map<String, CssdRecycleBill> map = new LinkedHashMap<>();
        for (CssdRecycleBill bill : bills) {
            map.put(bill.getId(), bill);
        }
        return map;
    }

    private Map<String, CssdWashBatch> indexWash(List<CssdWashBatch> batches) {
        Map<String, CssdWashBatch> map = new LinkedHashMap<>();
        for (CssdWashBatch batch : batches) {
            map.put(batch.getId(), batch);
        }
        return map;
    }

    private Map<String, CssdSterLoad> indexLoads(List<CssdSterLoad> loads) {
        Map<String, CssdSterLoad> map = new LinkedHashMap<>();
        for (CssdSterLoad load : loads) {
            map.put(load.getId(), load);
        }
        return map;
    }

    private BigDecimal durationMin(OffsetDateTime start, OffsetDateTime end, BigDecimal fallback) {
        if (start == null || end == null || !end.isAfter(start)) {
            return fallback;
        }
        long min = Math.max(1, Duration.between(start, end).toMinutes());
        return BigDecimal.valueOf(min);
    }

    private BigDecimal hours(BigDecimal minutes) {
        return minutes.divide(new BigDecimal("60"), 1, RoundingMode.HALF_UP);
    }

    private OffsetDateTime startOf(LocalDate d) {
        return d.atStartOfDay(ZoneId.of("Asia/Shanghai")).toOffsetDateTime();
    }

    private LocalDate parseDate(String raw, LocalDate fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return LocalDate.parse(raw.trim().substring(0, 10));
        } catch (Exception e) {
            return fallback;
        }
    }

    private boolean isTest(String cat) {
        return cat != null && cat.startsWith("test_");
    }

    private String normalizeDim(String dim) {
        if (dim == null || dim.isBlank()) return "staff";
        String v = dim.trim();
        if ("role".equals(v) || "device".equals(v) || "dept".equals(v) || "staff".equals(v)) {
            return v;
        }
        return "staff";
    }

    private String roleLabel(String role) {
        if (role == null) return "";
        return switch (role) {
            case "admin" -> "管理员";
            case "nurse_lead" -> "护士长";
            case "operator" -> "操作员";
            case "qc" -> "质检员";
            case "delivery" -> "下送";
            case "cssd" -> "供应中心";
            case "clinical" -> "临床科室";
            case "surgeon" -> "外科医生";
            default -> role;
        };
    }

    private String first(String... vals) {
        for (String v : vals) {
            if (v != null && !v.isBlank()) return v;
        }
        return "";
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }

    private int intVal(Object v) {
        if (v instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(v));
        } catch (Exception e) {
            return 0;
        }
    }

    private static class StaffSnap {
        private String id;
        private String name;
        private String roleLabel;
    }

    private static class Agg {
        private final String name;
        private final String roleName;
        private int packQty;
        private int batchQty;
        private BigDecimal minutes = BigDecimal.ZERO;

        private Agg(String name, String roleName) {
            this.name = name;
            this.roleName = roleName;
        }
    }
}
