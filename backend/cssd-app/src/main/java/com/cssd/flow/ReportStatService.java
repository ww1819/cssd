package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.cssd.infra.entity.CssdApplyBill;
import com.cssd.infra.entity.CssdApplyItem;
import com.cssd.infra.entity.CssdDeptChargeBill;
import com.cssd.infra.entity.CssdDistBill;
import com.cssd.infra.entity.CssdDistItem;
import com.cssd.infra.entity.CssdPackCostBill;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPackTemplate;
import com.cssd.infra.entity.CssdRecall;
import com.cssd.infra.entity.CssdRecallItem;
import com.cssd.infra.entity.CssdRecycleBill;
import com.cssd.infra.entity.CssdRecycleItem;
import com.cssd.infra.entity.CssdReturnBill;
import com.cssd.infra.entity.CssdSterLoad;
import com.cssd.infra.entity.CssdSterLoadItem;
import com.cssd.infra.entity.CssdUseCheck;
import com.cssd.infra.entity.CssdUseCheckItem;
import com.cssd.infra.entity.CssdWashBatch;
import com.cssd.infra.entity.CssdWashItem;
import com.cssd.infra.mapper.CssdApplyBillMapper;
import com.cssd.infra.mapper.CssdApplyItemMapper;
import com.cssd.infra.mapper.CssdDeptChargeBillMapper;
import com.cssd.infra.mapper.CssdDistBillMapper;
import com.cssd.infra.mapper.CssdDistItemMapper;
import com.cssd.infra.mapper.CssdPackCostBillMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackTemplateMapper;
import com.cssd.infra.mapper.CssdRecallItemMapper;
import com.cssd.infra.mapper.CssdRecallMapper;
import com.cssd.infra.mapper.CssdRecycleBillMapper;
import com.cssd.infra.mapper.CssdRecycleItemMapper;
import com.cssd.infra.mapper.CssdReturnBillMapper;
import com.cssd.infra.mapper.CssdSterLoadItemMapper;
import com.cssd.infra.mapper.CssdSterLoadMapper;
import com.cssd.infra.mapper.CssdUseCheckItemMapper;
import com.cssd.infra.mapper.CssdUseCheckMapper;
import com.cssd.infra.mapper.CssdWashBatchMapper;
import com.cssd.infra.mapper.CssdWashItemMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ReportStatService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final FlowSupport support;
    private final DeptChargeService deptChargeService;
    private final CssdWashBatchMapper washBatchMapper;
    private final CssdWashItemMapper washItemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdSterLoadMapper sterLoadMapper;
    private final CssdSterLoadItemMapper sterItemMapper;
    private final CssdDistBillMapper distBillMapper;
    private final CssdDistItemMapper distItemMapper;
    private final CssdApplyBillMapper applyBillMapper;
    private final CssdApplyItemMapper applyItemMapper;
    private final CssdReturnBillMapper returnBillMapper;
    private final CssdDeptChargeBillMapper chargeMapper;
    private final CssdPackCostBillMapper costBillMapper;
    private final CssdUseCheckMapper useCheckMapper;
    private final CssdUseCheckItemMapper useCheckItemMapper;
    private final CssdRecallMapper recallMapper;
    private final CssdRecallItemMapper recallItemMapper;
    private final CssdRecycleBillMapper recycleBillMapper;
    private final CssdRecycleItemMapper recycleItemMapper;
    private final CssdPackTemplateMapper templateMapper;

    public ReportStatService(FlowSupport support, DeptChargeService deptChargeService,
                             CssdWashBatchMapper washBatchMapper, CssdWashItemMapper washItemMapper,
                             CssdPackInstanceMapper instanceMapper, CssdSterLoadMapper sterLoadMapper,
                             CssdSterLoadItemMapper sterItemMapper, CssdDistBillMapper distBillMapper,
                             CssdDistItemMapper distItemMapper, CssdApplyBillMapper applyBillMapper,
                             CssdApplyItemMapper applyItemMapper, CssdReturnBillMapper returnBillMapper,
                             CssdDeptChargeBillMapper chargeMapper, CssdPackCostBillMapper costBillMapper,
                             CssdUseCheckMapper useCheckMapper, CssdUseCheckItemMapper useCheckItemMapper,
                             CssdRecallMapper recallMapper, CssdRecallItemMapper recallItemMapper,
                             CssdRecycleBillMapper recycleBillMapper, CssdRecycleItemMapper recycleItemMapper,
                             CssdPackTemplateMapper templateMapper) {
        this.support = support;
        this.deptChargeService = deptChargeService;
        this.washBatchMapper = washBatchMapper;
        this.washItemMapper = washItemMapper;
        this.instanceMapper = instanceMapper;
        this.sterLoadMapper = sterLoadMapper;
        this.sterItemMapper = sterItemMapper;
        this.distBillMapper = distBillMapper;
        this.distItemMapper = distItemMapper;
        this.applyBillMapper = applyBillMapper;
        this.applyItemMapper = applyItemMapper;
        this.returnBillMapper = returnBillMapper;
        this.chargeMapper = chargeMapper;
        this.costBillMapper = costBillMapper;
        this.useCheckMapper = useCheckMapper;
        this.useCheckItemMapper = useCheckItemMapper;
        this.recallMapper = recallMapper;
        this.recallItemMapper = recallItemMapper;
        this.recycleBillMapper = recycleBillMapper;
        this.recycleItemMapper = recycleItemMapper;
        this.templateMapper = templateMapper;
    }

    public List<Map<String, Object>> staffWorkload(String from, String to, String staffName) {
        LocalDate[] range = monthRange(from, to);
        Map<String, StaffAgg> map = new LinkedHashMap<>();
        String kw = nvl(staffName).trim();

        QueryWrapper<CssdWashBatch> washW = new QueryWrapper<CssdWashBatch>().ne("batch_status", "voided");
        support.applyListFilter(washW);
        List<CssdWashBatch> washes = washBatchMapper.selectList(washW);
        Map<String, CssdWashBatch> washById = new LinkedHashMap<>();
        for (CssdWashBatch batch : washes) {
            washById.put(batch.getId(), batch);
        }
        if (!washById.isEmpty()) {
            List<CssdWashItem> items = washItemMapper.selectList(new LambdaQueryWrapper<CssdWashItem>()
                    .in(CssdWashItem::getBatchId, washById.keySet()));
            for (CssdWashItem item : items) {
                CssdWashBatch batch = washById.get(item.getBatchId());
                if (batch == null) continue;
                LocalDate d = dateOf(batch.getFinishedAt() != null ? batch.getFinishedAt() : batch.getStartedAt());
                if (!inRange(d, range[0], range[1])) continue;
                StaffAgg agg = staffAgg(map, periodOf(d), first(batch.getOperatorName(), "未登记"));
                agg.washQty++;
                agg.posts.add("清洗");
                if (isFail(batch.getCheckResult())) {
                    StaffAgg fail = staffAgg(map, periodOf(d), first(batch.getCheckerName(), batch.getOperatorName(), "未登记"));
                    fail.abnormalQty++;
                }
            }
        }

        QueryWrapper<CssdPackInstance> packW = new QueryWrapper<CssdPackInstance>()
                .isNotNull("packed_at")
                .ne("status", "voided");
        support.applyListFilter(packW);
        for (CssdPackInstance inst : instanceMapper.selectList(packW)) {
            if (isTest(inst.getPackCategory())) continue;
            LocalDate packed = dateOf(inst.getPackedAt());
            if (inRange(packed, range[0], range[1])) {
                StaffAgg agg = staffAgg(map, periodOf(packed), first(inst.getPackerName(), "未登记"));
                agg.packQty++;
                agg.posts.add("包装");
                if (isFail(inst.getPackResult())) {
                    staffAgg(map, periodOf(packed), first(inst.getCheckerName(), inst.getPackerName(), "未登记")).abnormalQty++;
                }
            }
            LocalDate checked = dateOf(inst.getCheckedAt());
            if (inRange(checked, range[0], range[1]) && !isBlank(inst.getReviewerName())) {
                StaffAgg agg = staffAgg(map, periodOf(checked), inst.getReviewerName());
                agg.reviewQty++;
                agg.posts.add("包装");
            }
        }

        QueryWrapper<CssdSterLoad> sterW = new QueryWrapper<CssdSterLoad>().ne("load_status", "draft");
        support.applyListFilter(sterW);
        List<CssdSterLoad> loads = sterLoadMapper.selectList(sterW);
        for (CssdSterLoad load : loads) {
            LocalDate d = loadDate(load);
            if (!inRange(d, range[0], range[1])) continue;
            StaffAgg agg = staffAgg(map, periodOf(d), first(load.getOperatorName(), "未登记"));
            agg.loadQty++;
            agg.posts.add("灭菌");
            if (loadFailed(load) || interrupted(load)) {
                agg.abnormalQty++;
            }
            LocalDate reviewed = dateOf(load.getReviewedAt());
            if (inRange(reviewed, range[0], range[1]) && !isBlank(load.getReviewStaffName())) {
                StaffAgg review = staffAgg(map, periodOf(reviewed), load.getReviewStaffName());
                review.reviewQty++;
                review.posts.add("灭菌");
            }
        }

        QueryWrapper<CssdDistBill> distW = new QueryWrapper<CssdDistBill>().ne("bill_status", "voided");
        support.applyListFilter(distW);
        List<CssdDistBill> distBills = distBillMapper.selectList(distW);
        Map<String, CssdDistBill> distById = new LinkedHashMap<>();
        for (CssdDistBill bill : distBills) {
            LocalDate d = dateOf(bill.getDistAt() != null ? bill.getDistAt() : bill.getCreatedAt());
            if (inRange(d, range[0], range[1])) {
                distById.put(bill.getId(), bill);
            }
        }
        if (!distById.isEmpty()) {
            List<CssdDistItem> items = distItemMapper.selectList(new LambdaQueryWrapper<CssdDistItem>()
                    .in(CssdDistItem::getBillId, distById.keySet()));
            for (CssdDistItem item : items) {
                CssdDistBill bill = distById.get(item.getBillId());
                if (bill == null) continue;
                LocalDate d = dateOf(bill.getDistAt() != null ? bill.getDistAt() : bill.getCreatedAt());
                StaffAgg agg = staffAgg(map, periodOf(d), first(bill.getDistStaffName(), "未登记"));
                agg.distQty++;
                agg.posts.add("发放");
            }
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (StaffAgg agg : map.values()) {
            if (!kw.isBlank() && !agg.staffName.contains(kw)) continue;
            if (agg.washQty + agg.packQty + agg.loadQty + agg.reviewQty + agg.distQty + agg.abnormalQty <= 0) continue;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", agg.period + "|" + agg.staffName);
            row.put("period", agg.period);
            row.put("staffName", agg.staffName);
            row.put("postName", agg.posts.isEmpty() ? "—" : String.join(" / ", agg.posts));
            row.put("washQty", agg.washQty);
            row.put("packQty", agg.packQty);
            row.put("loadQty", agg.loadQty);
            row.put("reviewQty", agg.reviewQty);
            row.put("distQty", agg.distQty);
            row.put("abnormalQty", agg.abnormalQty);
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> str(r.get("period")))
                .thenComparing(r -> str(r.get("staffName"))));
        return rows;
    }

    public List<Map<String, Object>> deptConsume(String from, String to, String deptId) {
        LocalDate[] range = monthRange(from, to);
        Map<String, DeptAgg> map = new LinkedHashMap<>();

        QueryWrapper<CssdApplyBill> applyW = new QueryWrapper<CssdApplyBill>()
                .ne("bill_status", "draft")
                .ne("bill_status", "voided");
        support.applyListFilter(applyW);
        if (deptId != null && !deptId.isBlank()) applyW.eq("dept_id", deptId);
        List<CssdApplyBill> applies = applyBillMapper.selectList(applyW);
        Map<String, CssdApplyBill> applyById = new LinkedHashMap<>();
        for (CssdApplyBill bill : applies) {
            LocalDate d = dateOf(bill.getSubmittedAt() != null ? bill.getSubmittedAt() : bill.getCreatedAt());
            if (!inRange(d, range[0], range[1])) continue;
            applyById.put(bill.getId(), bill);
            DeptAgg agg = deptAgg(map, periodOf(d), bill);
            if (bill.getUrgentFlag() != null && bill.getUrgentFlag() == 1 && "surgery".equals(bill.getApplyType())) {
                agg.emergencyQty++;
            }
        }
        if (!applyById.isEmpty()) {
            List<CssdApplyItem> items = applyItemMapper.selectList(new LambdaQueryWrapper<CssdApplyItem>()
                    .in(CssdApplyItem::getBillId, applyById.keySet()));
            for (CssdApplyItem item : items) {
                CssdApplyBill bill = applyById.get(item.getBillId());
                if (bill == null) continue;
                LocalDate d = dateOf(bill.getSubmittedAt() != null ? bill.getSubmittedAt() : bill.getCreatedAt());
                DeptAgg agg = deptAgg(map, periodOf(d), bill);
                int qty = item.getQty() == null || item.getQty() < 1 ? 1 : item.getQty();
                agg.applyQty += qty;
                if (bill.getUrgentFlag() != null && bill.getUrgentFlag() == 1) {
                    agg.urgentQty += qty;
                }
            }
        }

        QueryWrapper<CssdDistBill> distW = new QueryWrapper<CssdDistBill>().ne("bill_status", "voided");
        support.applyListFilter(distW);
        if (deptId != null && !deptId.isBlank()) distW.eq("dept_id", deptId);
        List<CssdDistBill> distBills = distBillMapper.selectList(distW);
        Map<String, CssdDistBill> distById = new LinkedHashMap<>();
        for (CssdDistBill bill : distBills) {
            LocalDate d = dateOf(bill.getDistAt() != null ? bill.getDistAt() : bill.getCreatedAt());
            if (inRange(d, range[0], range[1])) distById.put(bill.getId(), bill);
        }
        if (!distById.isEmpty()) {
            List<CssdDistItem> items = distItemMapper.selectList(new LambdaQueryWrapper<CssdDistItem>()
                    .in(CssdDistItem::getBillId, distById.keySet()));
            for (CssdDistItem item : items) {
                CssdDistBill bill = distById.get(item.getBillId());
                if (bill == null) continue;
                LocalDate d = dateOf(bill.getDistAt() != null ? bill.getDistAt() : bill.getCreatedAt());
                deptAgg(map, periodOf(d), bill.getDeptId(), bill.getDeptName()).distQty++;
            }
        }

        QueryWrapper<CssdReturnBill> retW = new QueryWrapper<CssdReturnBill>().eq("bill_status", "closed");
        support.applyListFilter(retW);
        if (deptId != null && !deptId.isBlank()) retW.eq("dept_id", deptId);
        for (CssdReturnBill bill : returnBillMapper.selectList(retW)) {
            LocalDate d = dateOf(bill.getVerifiedAt() != null ? bill.getVerifiedAt() : bill.getSubmittedAt());
            if (!inRange(d, range[0], range[1])) continue;
            int qty = bill.getReturnedQty() != null ? bill.getReturnedQty() : (bill.getQty() == null ? 0 : bill.getQty());
            deptAgg(map, periodOf(d), bill.getDeptId(), bill.getDeptName()).returnQty += qty;
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (DeptAgg agg : map.values()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", agg.period + "|" + agg.deptName);
            row.put("period", agg.period);
            row.put("deptId", agg.deptId);
            row.put("deptName", agg.deptName);
            row.put("applyQty", agg.applyQty);
            row.put("distQty", agg.distQty);
            row.put("returnQty", agg.returnQty);
            row.put("consumeQty", Math.max(agg.distQty - agg.returnQty, 0));
            row.put("urgentQty", agg.urgentQty);
            row.put("emergencyQty", agg.emergencyQty);
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> str(r.get("period")))
                .thenComparing(r -> str(r.get("deptName"))));
        return rows;
    }

    public List<Map<String, Object>> sterLoad(String from, String to, String deviceNo) {
        LocalDate[] range = monthRange(from, to);
        QueryWrapper<CssdSterLoad> w = new QueryWrapper<CssdSterLoad>().ne("load_status", "draft");
        support.applyListFilter(w);
        List<CssdSterLoad> loads = sterLoadMapper.selectList(w);
        Map<String, CssdSterLoad> loadById = new LinkedHashMap<>();
        Map<String, SterAgg> map = new LinkedHashMap<>();
        String kw = nvl(deviceNo).trim();
        for (CssdSterLoad load : loads) {
            LocalDate d = loadDate(load);
            if (!inRange(d, range[0], range[1])) continue;
            String no = first(load.getDeviceNo(), load.getDeviceCode(), load.getDeviceName(), "未登记灭菌器");
            if (!kw.isBlank() && !no.contains(kw) && !nvl(load.getDeviceName()).contains(kw)) continue;
            loadById.put(load.getId(), load);
            SterAgg agg = sterAgg(map, periodOf(d), no);
            agg.loadTotal++;
            if (interrupted(load) || loadFailed(load)) {
                agg.failTotal++;
            } else if ("finished".equals(load.getLoadStatus())) {
                agg.passTotal++;
            }
        }
        Map<String, Integer> packByLoad = new LinkedHashMap<>();
        if (!loadById.isEmpty()) {
            List<CssdSterLoadItem> items = sterItemMapper.selectList(new LambdaQueryWrapper<CssdSterLoadItem>()
                    .in(CssdSterLoadItem::getLoadId, loadById.keySet()));
            for (CssdSterLoadItem item : items) {
                if (isTest(item.getPackCategory())) continue;
                packByLoad.merge(item.getLoadId(), 1, Integer::sum);
            }
        }
        Map<String, Integer> maxPack = new LinkedHashMap<>();
        for (Map.Entry<String, CssdSterLoad> e : loadById.entrySet()) {
            CssdSterLoad load = e.getValue();
            String no = first(load.getDeviceNo(), load.getDeviceCode(), load.getDeviceName(), "未登记灭菌器");
            SterAgg agg = sterAgg(map, periodOf(loadDate(load)), no);
            int qty = packByLoad.getOrDefault(load.getId(), 0);
            agg.packTotal += qty;
            maxPack.merge(agg.period + "|" + no, qty, Math::max);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SterAgg agg : map.values()) {
            int max = maxPack.getOrDefault(agg.period + "|" + agg.deviceNo, 0);
            BigDecimal rate = BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
            if (max > 0 && agg.loadTotal > 0) {
                rate = BigDecimal.valueOf(agg.packTotal * 100.0 / (max * agg.loadTotal)).setScale(1, RoundingMode.HALF_UP);
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", agg.period + "|" + agg.deviceNo);
            row.put("period", agg.period);
            row.put("deviceNo", agg.deviceNo);
            row.put("loadTotal", agg.loadTotal);
            row.put("packTotal", agg.packTotal);
            row.put("passTotal", agg.passTotal);
            row.put("failTotal", agg.failTotal);
            row.put("loadRate", rate);
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> str(r.get("period")))
                .thenComparing(r -> str(r.get("deviceNo"))));
        return rows;
    }

    @Transactional
    public List<Map<String, Object>> deptChargeSummary(String from, String to, String deptId) {
        deptChargeService.syncSources();
        LocalDate[] range = monthRange(from, to);
        Map<String, ChargeAgg> map = new LinkedHashMap<>();
        for (CssdDeptChargeBill bill : chargeBills(range[0], range[1], deptId)) {
            LocalDate d = bill.getSurgeryDate() != null ? bill.getSurgeryDate() : dateOf(bill.getBilledAt());
            ChargeAgg agg = chargeAgg(map, periodOf(d), bill.getDeptName());
            int qty = bill.getQty() == null || bill.getQty() == 0 ? 1 : Math.abs(bill.getQty());
            int sign = reversed(bill) ? -1 : 1;
            BigDecimal amount = money(nz(bill.getAmount()));
            BigDecimal material = money(nz(bill.getMaterialCost()).multiply(BigDecimal.valueOf(qty))).multiply(BigDecimal.valueOf(sign));
            BigDecimal labor = money(nz(bill.getLaborCost()).multiply(BigDecimal.valueOf(qty))).multiply(BigDecimal.valueOf(sign));
            if (sign > 0) {
                agg.packQty += qty;
                agg.packAmount = agg.packAmount.add(amount.abs());
            } else {
                agg.adjustAmount = agg.adjustAmount.add(amount.compareTo(BigDecimal.ZERO) < 0 ? amount : amount.negate());
            }
            agg.materialCost = agg.materialCost.add(material);
            agg.laborCost = agg.laborCost.add(labor);
            agg.receivable = agg.receivable.add(amount);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ChargeAgg agg : map.values()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", agg.period + "|" + agg.deptName);
            row.put("period", agg.period);
            row.put("deptName", agg.deptName);
            row.put("packQty", agg.packQty);
            row.put("packAmount", money(agg.packAmount));
            row.put("materialCost", money(agg.materialCost));
            row.put("laborCost", money(agg.laborCost));
            row.put("adjustAmount", money(agg.adjustAmount));
            row.put("receivable", money(agg.receivable));
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> str(r.get("period")))
                .thenComparing(r -> str(r.get("deptName"))));
        return rows;
    }

    @Transactional
    public List<Map<String, Object>> costCompose(String from, String to) {
        deptChargeService.syncSources();
        LocalDate[] range = monthRange(from, to);
        Map<String, ComposeAgg> map = new LinkedHashMap<>();
        for (CssdDeptChargeBill bill : chargeBills(range[0], range[1], null)) {
            LocalDate d = bill.getSurgeryDate() != null ? bill.getSurgeryDate() : dateOf(bill.getBilledAt());
            ComposeAgg agg = map.computeIfAbsent(periodOf(d), ComposeAgg::new);
            int qty = bill.getQty() == null || bill.getQty() == 0 ? 1 : Math.abs(bill.getQty());
            int sign = reversed(bill) ? -1 : 1;
            agg.material = agg.material.add(money(nz(bill.getMaterialCost()).multiply(BigDecimal.valueOf(qty))).multiply(BigDecimal.valueOf(sign)));
            agg.labor = agg.labor.add(money(nz(bill.getLaborCost()).multiply(BigDecimal.valueOf(qty))).multiply(BigDecimal.valueOf(sign)));
            agg.equip = agg.equip.add(money(nz(bill.getInstrumentCost()).multiply(BigDecimal.valueOf(qty))).multiply(BigDecimal.valueOf(sign)));
            agg.energy = agg.energy.add(money(nz(bill.getEquipCost()).multiply(BigDecimal.valueOf(qty))).multiply(BigDecimal.valueOf(sign)));
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ComposeAgg agg : map.values()) {
            BigDecimal total = money(agg.material.add(agg.labor).add(agg.equip).add(agg.energy));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", agg.period);
            row.put("period", agg.period);
            row.put("materialCost", money(agg.material));
            row.put("laborCost", money(agg.labor));
            row.put("equipCost", money(agg.equip));
            row.put("energyCost", money(agg.energy));
            row.put("totalCost", total);
            row.put("costRatio", ratioText(agg, total));
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> str(r.get("period"))));
        return rows;
    }

    @Transactional
    public List<Map<String, Object>> costDiff(String from, String to, String deptId) {
        deptChargeService.syncSources();
        LocalDate[] range = monthRange(from, to);
        Map<String, DiffAgg> map = new LinkedHashMap<>();
        for (CssdDeptChargeBill bill : chargeBills(range[0], range[1], deptId)) {
            LocalDate d = bill.getSurgeryDate() != null ? bill.getSurgeryDate() : dateOf(bill.getBilledAt());
            DiffAgg agg = map.computeIfAbsent(periodOf(d) + "|" + first(bill.getDeptName(), "未登记科室"),
                    k -> new DiffAgg(periodOf(d), first(bill.getDeptName(), "未登记科室")));
            int qty = bill.getQty() == null || bill.getQty() == 0 ? 1 : Math.abs(bill.getQty());
            int sign = reversed(bill) ? -1 : 1;
            BigDecimal estimated = money(nz(bill.getMaterialCost()).add(nz(bill.getLaborCost()))
                    .add(nz(bill.getEquipCost())).add(nz(bill.getInstrumentCost()))
                    .multiply(BigDecimal.valueOf(qty))).multiply(BigDecimal.valueOf(sign));
            if (estimated.compareTo(BigDecimal.ZERO) == 0) {
                estimated = money(nz(bill.getAmount()));
            }
            BigDecimal actual = actualOf(bill, estimated, sign);
            agg.estimated = agg.estimated.add(estimated);
            agg.actual = agg.actual.add(actual);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (DiffAgg agg : map.values()) {
            BigDecimal diff = money(agg.actual.subtract(agg.estimated));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", agg.period + "|" + agg.deptName);
            row.put("period", agg.period);
            row.put("deptName", agg.deptName);
            row.put("estimatedCost", money(agg.estimated));
            row.put("actualCost", money(agg.actual));
            row.put("diffAmount", diff);
            row.put("diffRemark", diffRemark(diff));
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> str(r.get("period")))
                .thenComparing(r -> str(r.get("deptName"))));
        return rows;
    }

    public List<Map<String, Object>> reuseFlow(String from, String to) {
        LocalDate[] range = monthRange(from, to);
        Map<String, FlowAgg> map = new LinkedHashMap<>();

        QueryWrapper<CssdDistBill> distW = new QueryWrapper<CssdDistBill>().ne("bill_status", "voided");
        support.applyListFilter(distW);
        Map<String, CssdDistBill> distById = new LinkedHashMap<>();
        for (CssdDistBill bill : distBillMapper.selectList(distW)) {
            LocalDate d = dateOf(bill.getDistAt() != null ? bill.getDistAt() : bill.getCreatedAt());
            if (inRange(d, range[0], range[1])) {
                distById.put(bill.getId(), bill);
            }
        }
        if (!distById.isEmpty()) {
            List<CssdDistItem> items = distItemMapper.selectList(new LambdaQueryWrapper<CssdDistItem>()
                    .in(CssdDistItem::getBillId, distById.keySet()));
            for (CssdDistItem item : items) {
                CssdDistBill bill = distById.get(item.getBillId());
                if (bill == null) continue;
                LocalDate d = dateOf(bill.getDistAt() != null ? bill.getDistAt() : bill.getCreatedAt());
                flowAgg(map, periodOf(d)).issueQty++;
            }
        }

        QueryWrapper<CssdUseCheck> useW = new QueryWrapper<CssdUseCheck>()
                .eq("check_kind", "reg")
                .eq("check_status", "submitted");
        support.applyListFilter(useW);
        Map<String, CssdUseCheck> useById = new LinkedHashMap<>();
        for (CssdUseCheck chk : useCheckMapper.selectList(useW)) {
            LocalDate d = dateOf(chk.getCheckedAt());
            if (d == null && chk.getSurgeryDate() != null) d = chk.getSurgeryDate();
            if (inRange(d, range[0], range[1])) {
                useById.put(chk.getId(), chk);
            }
        }
        if (!useById.isEmpty()) {
            List<CssdUseCheckItem> items = useCheckItemMapper.selectList(new LambdaQueryWrapper<CssdUseCheckItem>()
                    .in(CssdUseCheckItem::getCheckId, useById.keySet()));
            for (CssdUseCheckItem item : items) {
                CssdUseCheck chk = useById.get(item.getCheckId());
                if (chk == null) continue;
                LocalDate d = dateOf(chk.getCheckedAt());
                if (d == null && chk.getSurgeryDate() != null) d = chk.getSurgeryDate();
                int qty = item.getItemQty() == null || item.getItemQty() < 1 ? 1 : item.getItemQty();
                flowAgg(map, periodOf(d)).consumeQty += qty;
            }
        }

        QueryWrapper<CssdReturnBill> retW = new QueryWrapper<CssdReturnBill>().eq("bill_status", "closed");
        support.applyListFilter(retW);
        for (CssdReturnBill bill : returnBillMapper.selectList(retW)) {
            LocalDate d = dateOf(bill.getVerifiedAt() != null ? bill.getVerifiedAt() : bill.getSubmittedAt());
            if (!inRange(d, range[0], range[1])) continue;
            int qty = bill.getReturnedQty() != null ? bill.getReturnedQty() : (bill.getQty() == null ? 0 : bill.getQty());
            flowAgg(map, periodOf(d)).returnQty += qty;
        }

        QueryWrapper<CssdRecall> recallW = new QueryWrapper<CssdRecall>().ne("recall_status", "draft");
        support.applyListFilter(recallW);
        Map<String, CssdRecall> recallById = new LinkedHashMap<>();
        for (CssdRecall recall : recallMapper.selectList(recallW)) {
            LocalDate d = dateOf(recall.getRecalledAt() != null ? recall.getRecalledAt() : recall.getCreatedAt());
            if (inRange(d, range[0], range[1])) {
                recallById.put(recall.getId(), recall);
            }
        }
        if (!recallById.isEmpty()) {
            List<CssdRecallItem> items = recallItemMapper.selectList(new LambdaQueryWrapper<CssdRecallItem>()
                    .in(CssdRecallItem::getRecallId, recallById.keySet()));
            for (CssdRecallItem item : items) {
                CssdRecall recall = recallById.get(item.getRecallId());
                if (recall == null) continue;
                LocalDate d = dateOf(recall.getRecalledAt() != null ? recall.getRecalledAt() : recall.getCreatedAt());
                flowAgg(map, periodOf(d)).recallIsolateQty++;
            }
        }
        QueryWrapper<CssdPackInstance> isoW = new QueryWrapper<CssdPackInstance>().eq("isolate_flag", 1);
        support.applyListFilter(isoW);
        for (CssdPackInstance inst : instanceMapper.selectList(isoW)) {
            LocalDate d = dateOf(inst.getIsolateAt());
            if (inRange(d, range[0], range[1])) {
                flowAgg(map, periodOf(d)).recallIsolateQty++;
            }
        }

        QueryWrapper<CssdRecycleBill> recW = new QueryWrapper<CssdRecycleBill>()
                .in("bill_status", "submitted", "approved");
        support.applyListFilter(recW);
        Map<String, CssdRecycleBill> recById = new LinkedHashMap<>();
        for (CssdRecycleBill bill : recycleBillMapper.selectList(recW)) {
            LocalDate d = dateOf(bill.getRecycAt() != null ? bill.getRecycAt() : bill.getCreatedAt());
            if (!inRange(d, range[0], range[1])) continue;
            recById.put(bill.getId(), bill);
            flowAgg(map, periodOf(d)).turnoverTimes++;
        }
        if (!recById.isEmpty()) {
            List<CssdRecycleItem> items = recycleItemMapper.selectList(new LambdaQueryWrapper<CssdRecycleItem>()
                    .in(CssdRecycleItem::getBillId, recById.keySet()));
            for (CssdRecycleItem item : items) {
                CssdRecycleBill bill = recById.get(item.getBillId());
                if (bill == null) continue;
                LocalDate d = dateOf(bill.getRecycAt() != null ? bill.getRecycAt() : bill.getCreatedAt());
                int qty = item.getQty() == null || item.getQty() < 1 ? 1 : item.getQty();
                flowAgg(map, periodOf(d)).turnoverPackQty += qty;
            }
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (FlowAgg agg : map.values()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", agg.period);
            row.put("period", agg.period);
            row.put("issueQty", agg.issueQty);
            row.put("consumeQty", agg.consumeQty);
            row.put("returnQty", agg.returnQty);
            row.put("recallIsolateQty", agg.recallIsolateQty);
            row.put("turnoverPackQty", agg.turnoverPackQty);
            row.put("turnoverTimes", agg.turnoverTimes);
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> str(r.get("period"))));
        return rows;
    }

    public List<Map<String, Object>> sterileStockWarn(String statDate, String templateName) {
        LocalDate day = parseDate(statDate);
        if (day == null) {
            day = LocalDate.now(ZONE);
        }
        LocalDate nearEnd = day.plusDays(7);
        String kw = nvl(templateName).trim();
        QueryWrapper<CssdPackTemplate> tw = new QueryWrapper<CssdPackTemplate>().eq("is_active", 1);
        support.applyListFilter(tw);
        Map<String, CssdPackTemplate> templates = new LinkedHashMap<>();
        for (CssdPackTemplate tpl : templateMapper.selectList(tw)) {
            if (!kw.isBlank() && !nvl(tpl.getTemplateName()).contains(kw) && !nvl(tpl.getTemplateCode()).contains(kw)) {
                continue;
            }
            templates.put(tpl.getId(), tpl);
        }

        QueryWrapper<CssdPackInstance> iw = new QueryWrapper<CssdPackInstance>()
                .eq("status", "stored")
                .and(x -> x.isNull("isolate_flag").or().eq("isolate_flag", 0));
        support.applyListFilter(iw);
        Map<String, StockAgg> map = new LinkedHashMap<>();
        for (CssdPackInstance inst : instanceMapper.selectList(iw)) {
            if (isTest(inst.getPackCategory())) continue;
            if (inst.getExpireDate() != null && inst.getExpireDate().isBefore(day)) continue;
            CssdPackTemplate tpl = templates.get(inst.getTemplateId());
            if (tpl == null && !kw.isBlank()) continue;
            String key = first(inst.getTemplateId(), inst.getTemplateName(), "未登记模板");
            StockAgg agg = map.computeIfAbsent(key, k -> new StockAgg(
                    first(inst.getTemplateName(), tpl == null ? null : tpl.getTemplateName(), "未登记模板"),
                    tpl == null || tpl.getSafetyStockQty() == null ? 0 : tpl.getSafetyStockQty()));
            agg.inStock++;
            if (inst.getExpireDate() != null && !inst.getExpireDate().isAfter(nearEnd)) {
                agg.nearExpireQty++;
            }
            String loc = first(inst.getWarehouseName(), inst.getLocDeptName(), "未登记位置");
            agg.locations.add(loc);
        }
        for (CssdPackTemplate tpl : templates.values()) {
            int safety = tpl.getSafetyStockQty() == null ? 0 : tpl.getSafetyStockQty();
            if (safety <= 0) continue;
            map.computeIfAbsent(tpl.getId(), k -> new StockAgg(first(tpl.getTemplateName(), "未登记模板"), safety));
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (StockAgg agg : map.values()) {
            int below = Math.max(agg.safetyQty - agg.inStock, 0);
            if (agg.inStock <= 0 && below <= 0 && agg.nearExpireQty <= 0) continue;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", agg.templateName);
            row.put("statDate", day.toString());
            row.put("templateName", agg.templateName);
            row.put("inStockQty", agg.inStock);
            row.put("nearExpireQty", agg.nearExpireQty);
            row.put("belowBaseQty", below);
            row.put("locationName", agg.locations.isEmpty() ? "—" : String.join("、", agg.locations));
            row.put("suggestQty", below);
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> str(r.get("templateName"))));
        return rows;
    }

    public List<Map<String, Object>> externalSummary(String from, String to, String vendorName) {
        LocalDate[] range = monthRange(from, to);
        String kw = nvl(vendorName).trim();
        QueryWrapper<CssdPackInstance> w = new QueryWrapper<CssdPackInstance>()
                .eq("pack_category", "external")
                .ne("status", "voided");
        support.applyListFilter(w);
        Map<String, ExtAgg> map = new LinkedHashMap<>();
        for (CssdPackInstance inst : instanceMapper.selectList(w)) {
            LocalDate d = dateOf(inst.getCreatedAt());
            if (!inRange(d, range[0], range[1])) continue;
            String vendor = first(inst.getExtVendorName(), "未登记供应商");
            if (!kw.isBlank() && !vendor.contains(kw)) continue;
            ExtAgg agg = map.computeIfAbsent(periodOf(d) + "|" + vendor, k -> new ExtAgg(periodOf(d), vendor));
            agg.packQty++;
            OffsetDateTime received = inst.getCreatedAt();
            if (received != null && (agg.receiveAt == null || received.isBefore(agg.receiveAt))) {
                agg.receiveAt = received;
            }
            String status = nvl(inst.getStatus());
            agg.statuses.add(statusLabel(status));
            if ("vendor_taken".equals(status) && inst.getUpdatedAt() != null
                    && (agg.returnAt == null || inst.getUpdatedAt().isAfter(agg.returnAt))) {
                agg.returnAt = inst.getUpdatedAt();
            }
            String dept = first(inst.getLocDeptName(), inst.getOwnerDeptName());
            if (!isBlank(dept)) {
                agg.depts.add(dept);
            }
            if ((inst.getIsolateFlag() != null && inst.getIsolateFlag() == 1)
                    || "ster_failed".equals(status) || "recalled".equals(status) || "expired".equals(status)
                    || !isBlank(inst.getRemark())) {
                agg.abnormals.add(first(inst.getRemark(), statusLabel(status)));
            }
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ExtAgg agg : map.values()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", agg.period + "|" + agg.vendorName);
            row.put("period", agg.period);
            row.put("vendorName", agg.vendorName);
            row.put("packQty", agg.packQty);
            row.put("receiveTime", formatDateTime(agg.receiveAt));
            row.put("processStatus", agg.statuses.size() == 1 ? agg.statuses.iterator().next() : "处理中");
            row.put("surgeryDept", agg.depts.isEmpty() ? "—" : String.join("、", agg.depts));
            row.put("returnTime", formatDateTime(agg.returnAt));
            row.put("abnormalRecord", agg.abnormals.isEmpty() ? "—" : String.join("；", agg.abnormals));
            rows.add(row);
        }
        rows.sort(Comparator.comparing((Map<String, Object> r) -> str(r.get("period")))
                .thenComparing(r -> str(r.get("vendorName"))));
        return rows;
    }

    private List<CssdDeptChargeBill> chargeBills(LocalDate from, LocalDate to, String deptId) {
        QueryWrapper<CssdDeptChargeBill> w = new QueryWrapper<CssdDeptChargeBill>()
                .in("bill_status", "billed", "reversed")
                .and(x -> x.ge("surgery_date", from).le("surgery_date", to)
                        .or(y -> y.isNull("surgery_date")
                                .ge("billed_at", from.atStartOfDay().atZone(ZONE).toOffsetDateTime())
                                .lt("billed_at", to.plusDays(1).atStartOfDay().atZone(ZONE).toOffsetDateTime())));
        support.applyListFilter(w);
        if (deptId != null && !deptId.isBlank()) w.eq("dept_id", deptId);
        return chargeMapper.selectList(w);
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
        } catch (Exception e) {
            return standard;
        }
        BigDecimal ratio = cost.getActualTotal().divide(cost.getStandardTotal(), 6, RoundingMode.HALF_UP);
        return money(standard.abs().multiply(ratio)).multiply(BigDecimal.valueOf(sign));
    }

    private String ratioText(ComposeAgg agg, BigDecimal total) {
        return "耗材" + ratio(agg.material, total) + "% / 人工" + ratio(agg.labor, total)
                + "% / 设备" + ratio(agg.equip, total) + "% / 能源" + ratio(agg.energy, total) + "%";
    }

    private String diffRemark(BigDecimal diff) {
        int c = diff.compareTo(BigDecimal.ZERO);
        if (c > 0) return "实际发生成本高于预估成本";
        if (c < 0) return "实际发生成本低于预估成本";
        return "预估与实际一致";
    }

    private boolean reversed(CssdDeptChargeBill bill) {
        return "reversed".equals(bill.getBillStatus()) || nz(bill.getAmount()).compareTo(BigDecimal.ZERO) < 0;
    }

    private boolean loadFailed(CssdSterLoad load) {
        return isFail(load.getPcdResult()) || isFail(load.getChemResult()) || isFail(load.getBioResult())
                || isFail(load.getBdResult());
    }

    private boolean interrupted(CssdSterLoad load) {
        return "running".equals(load.getLoadStatus()) || "loaded".equals(load.getLoadStatus());
    }

    private StaffAgg staffAgg(Map<String, StaffAgg> map, String period, String staffName) {
        String name = first(staffName, "未登记");
        return map.computeIfAbsent(period + "|" + name, k -> new StaffAgg(period, name));
    }

    private DeptAgg deptAgg(Map<String, DeptAgg> map, String period, CssdApplyBill bill) {
        return deptAgg(map, period, bill.getDeptId(), bill.getDeptName());
    }

    private DeptAgg deptAgg(Map<String, DeptAgg> map, String period, String deptId, String deptName) {
        String name = first(deptName, "未登记科室");
        return map.computeIfAbsent(period + "|" + name, k -> new DeptAgg(period, nvl(deptId), name));
    }

    private SterAgg sterAgg(Map<String, SterAgg> map, String period, String deviceNo) {
        return map.computeIfAbsent(period + "|" + deviceNo, k -> new SterAgg(period, deviceNo));
    }

    private FlowAgg flowAgg(Map<String, FlowAgg> map, String period) {
        return map.computeIfAbsent(period, FlowAgg::new);
    }

    private String statusLabel(String status) {
        return switch (nvl(status)) {
            case "packed" -> "已接收";
            case "washed" -> "已清洗";
            case "checked" -> "已核包";
            case "in_ster" -> "灭菌中";
            case "ster_done" -> "灭菌完成";
            case "released" -> "已放行";
            case "stored" -> "已入库";
            case "distributed" -> "已发放";
            case "received" -> "科室已签收";
            case "used" -> "已使用";
            case "vendor_taken" -> "已归还";
            case "ster_failed" -> "灭菌不合格";
            case "recalled" -> "已召回";
            case "expired" -> "已过期";
            default -> isBlank(status) ? "—" : status;
        };
    }

    private String formatDateTime(OffsetDateTime time) {
        if (time == null) {
            return "—";
        }
        return time.atZoneSameInstant(ZONE).toLocalDateTime().toString().replace('T', ' ').substring(0, 16);
    }

    private ChargeAgg chargeAgg(Map<String, ChargeAgg> map, String period, String deptName) {
        String name = first(deptName, "未登记科室");
        return map.computeIfAbsent(period + "|" + name, k -> new ChargeAgg(period, name));
    }

    private LocalDate loadDate(CssdSterLoad load) {
        if (load.getSterilizeDate() != null) return load.getSterilizeDate();
        if (load.getFinishedAt() != null) return dateOf(load.getFinishedAt());
        if (load.getSterStartedAt() != null) return dateOf(load.getSterStartedAt());
        return dateOf(load.getStartedAt());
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

    private String periodOf(LocalDate date) {
        return date == null ? "" : YearMonth.from(date).toString();
    }

    private LocalDate parseDate(String raw) {
        String s = trimToNull(raw);
        if (s == null) return null;
        try {
            return LocalDate.parse(s.substring(0, Math.min(10, s.length())));
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDate dateOf(OffsetDateTime time) {
        return time == null ? null : time.atZoneSameInstant(ZONE).toLocalDate();
    }

    private boolean isTest(String cat) {
        return cat != null && cat.startsWith("test_");
    }

    private boolean isFail(String raw) {
        String s = nvl(raw).trim();
        return "fail".equalsIgnoreCase(s) || "不合格".equals(s);
    }

    private BigDecimal ratio(BigDecimal part, BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        return nz(part).multiply(new BigDecimal("100")).divide(total, 1, RoundingMode.HALF_UP);
    }

    private BigDecimal money(BigDecimal v) {
        return nz(v).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private String first(String... vals) {
        for (String v : vals) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return "";
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    private String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static class StaffAgg {
        private final String period;
        private final String staffName;
        private final Set<String> posts = new LinkedHashSet<>();
        private int washQty;
        private int packQty;
        private int loadQty;
        private int reviewQty;
        private int distQty;
        private int abnormalQty;
        private StaffAgg(String period, String staffName) {
            this.period = period;
            this.staffName = staffName;
        }
    }

    private static class DeptAgg {
        private final String period;
        private final String deptId;
        private final String deptName;
        private int applyQty;
        private int distQty;
        private int returnQty;
        private int urgentQty;
        private int emergencyQty;
        private DeptAgg(String period, String deptId, String deptName) {
            this.period = period;
            this.deptId = deptId;
            this.deptName = deptName;
        }
    }

    private static class SterAgg {
        private final String period;
        private final String deviceNo;
        private int loadTotal;
        private int packTotal;
        private int passTotal;
        private int failTotal;
        private SterAgg(String period, String deviceNo) {
            this.period = period;
            this.deviceNo = deviceNo;
        }
    }

    private static class ChargeAgg {
        private final String period;
        private final String deptName;
        private int packQty;
        private BigDecimal packAmount = BigDecimal.ZERO;
        private BigDecimal materialCost = BigDecimal.ZERO;
        private BigDecimal laborCost = BigDecimal.ZERO;
        private BigDecimal adjustAmount = BigDecimal.ZERO;
        private BigDecimal receivable = BigDecimal.ZERO;
        private ChargeAgg(String period, String deptName) {
            this.period = period;
            this.deptName = deptName;
        }
    }

    private static class ComposeAgg {
        private final String period;
        private BigDecimal material = BigDecimal.ZERO;
        private BigDecimal labor = BigDecimal.ZERO;
        private BigDecimal equip = BigDecimal.ZERO;
        private BigDecimal energy = BigDecimal.ZERO;
        private ComposeAgg(String period) {
            this.period = period;
        }
    }

    private static class FlowAgg {
        private final String period;
        private int issueQty;
        private int consumeQty;
        private int returnQty;
        private int recallIsolateQty;
        private int turnoverPackQty;
        private int turnoverTimes;
        private FlowAgg(String period) {
            this.period = period;
        }
    }

    private static class StockAgg {
        private final String templateName;
        private final int safetyQty;
        private int inStock;
        private int nearExpireQty;
        private final Set<String> locations = new LinkedHashSet<>();
        private StockAgg(String templateName, int safetyQty) {
            this.templateName = templateName;
            this.safetyQty = safetyQty;
        }
    }

    private static class ExtAgg {
        private final String period;
        private final String vendorName;
        private int packQty;
        private OffsetDateTime receiveAt;
        private OffsetDateTime returnAt;
        private final Set<String> statuses = new LinkedHashSet<>();
        private final Set<String> depts = new LinkedHashSet<>();
        private final Set<String> abnormals = new LinkedHashSet<>();
        private ExtAgg(String period, String vendorName) {
            this.period = period;
            this.vendorName = vendorName;
        }
    }

    private static class DiffAgg {
        private final String period;
        private final String deptName;
        private BigDecimal estimated = BigDecimal.ZERO;
        private BigDecimal actual = BigDecimal.ZERO;
        private DiffAgg(String period, String deptName) {
            this.period = period;
            this.deptName = deptName;
        }
    }
}
