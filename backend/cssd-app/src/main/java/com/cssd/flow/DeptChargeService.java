package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cssd.common.BizException;
import com.cssd.common.PageQuery;
import com.cssd.infra.entity.CssdApplyBill;
import com.cssd.infra.entity.CssdDeptChargeBill;
import com.cssd.infra.entity.CssdPackCostBill;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPackTemplate;
import com.cssd.infra.entity.CssdReturnBill;
import com.cssd.infra.entity.CssdReturnItem;
import com.cssd.infra.entity.CssdUseCheck;
import com.cssd.infra.entity.CssdUseCheckItem;
import com.cssd.infra.mapper.CssdApplyBillMapper;
import com.cssd.infra.mapper.CssdDeptChargeBillMapper;
import com.cssd.infra.mapper.CssdPackCostBillMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackTemplateMapper;
import com.cssd.infra.mapper.CssdReturnBillMapper;
import com.cssd.infra.mapper.CssdReturnItemMapper;
import com.cssd.infra.mapper.CssdUseCheckItemMapper;
import com.cssd.infra.mapper.CssdUseCheckMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DeptChargeService {
    private static final BigDecimal URGENT_RATE = new BigDecimal("0.20");

    private final FlowSupport support;
    private final PackCostService packCostService;
    private final CssdDeptChargeBillMapper chargeMapper;
    private final CssdUseCheckMapper useCheckMapper;
    private final CssdUseCheckItemMapper useItemMapper;
    private final CssdReturnBillMapper returnBillMapper;
    private final CssdReturnItemMapper returnItemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdPackTemplateMapper templateMapper;
    private final CssdPackCostBillMapper costBillMapper;
    private final CssdApplyBillMapper applyBillMapper;

    public DeptChargeService(FlowSupport support, PackCostService packCostService,
                             CssdDeptChargeBillMapper chargeMapper, CssdUseCheckMapper useCheckMapper,
                             CssdUseCheckItemMapper useItemMapper, CssdReturnBillMapper returnBillMapper,
                             CssdReturnItemMapper returnItemMapper, CssdPackInstanceMapper instanceMapper,
                             CssdPackTemplateMapper templateMapper, CssdPackCostBillMapper costBillMapper,
                             CssdApplyBillMapper applyBillMapper) {
        this.support = support;
        this.packCostService = packCostService;
        this.chargeMapper = chargeMapper;
        this.useCheckMapper = useCheckMapper;
        this.useItemMapper = useItemMapper;
        this.returnBillMapper = returnBillMapper;
        this.returnItemMapper = returnItemMapper;
        this.instanceMapper = instanceMapper;
        this.templateMapper = templateMapper;
        this.costBillMapper = costBillMapper;
        this.applyBillMapper = applyBillMapper;
    }

    @Transactional
    public Map<String, Object> list(PageQuery q, String packName, String externalFlag, String urgentFlag) {
        syncSources();
        QueryWrapper<CssdDeptChargeBill> w = filter(q, packName, externalFlag, urgentFlag);
        long page = q == null || q.getPage() < 1 ? 1 : q.getPage();
        long size = q == null || q.getSize() < 1 ? 10 : q.getSize();
        Page<CssdDeptChargeBill> result = chargeMapper.selectPage(new Page<>(page, size), w);
        for (CssdDeptChargeBill row : result.getRecords()) {
            fillDisplay(row);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        data.put("summary", summary(q, packName, externalFlag, urgentFlag));
        return data;
    }

    public CssdDeptChargeBill detail(String id) {
        CssdDeptChargeBill bill = requireBill(id);
        fillDisplay(bill);
        return bill;
    }

    @Transactional
    public int settle(List<String> ids) {
        syncSources();
        QueryWrapper<CssdDeptChargeBill> w = new QueryWrapper<CssdDeptChargeBill>().eq("bill_status", "pending");
        support.applyListFilter(w);
        if (ids != null && !ids.isEmpty()) {
            w.in("id", ids);
        }
        List<CssdDeptChargeBill> rows = chargeMapper.selectList(w);
        OffsetDateTime now = support.now();
        int n = 0;
        for (CssdDeptChargeBill row : rows) {
            support.requireOrg(row.getOrgId());
            row.setBillStatus("billed");
            row.setBilledAt(now);
            chargeMapper.updateById(row);
            n++;
        }
        return n;
    }

    private QueryWrapper<CssdDeptChargeBill> filter(PageQuery q, String packName, String externalFlag, String urgentFlag) {
        QueryWrapper<CssdDeptChargeBill> w = new QueryWrapper<CssdDeptChargeBill>()
                .orderByDesc("surgery_date").orderByDesc("created_at");
        support.applyListFilter(w);
        if (q != null && q.getDeptId() != null && !q.getDeptId().isBlank()) {
            w.eq("dept_id", q.getDeptId().trim());
        }
        if (q != null && q.getStatus() != null && !q.getStatus().isBlank()) {
            w.eq("bill_status", q.getStatus().trim());
        }
        if (q != null && q.getFrom() != null && !q.getFrom().isBlank()) {
            w.ge("surgery_date", LocalDate.parse(q.getFrom().trim().substring(0, 10)));
        }
        if (q != null && q.getTo() != null && !q.getTo().isBlank()) {
            w.le("surgery_date", LocalDate.parse(q.getTo().trim().substring(0, 10)));
        }
        if (packName != null && !packName.isBlank()) {
            w.like("template_name", packName.trim());
        }
        if ("1".equals(externalFlag) || "0".equals(externalFlag)) {
            w.eq("external_flag", Integer.parseInt(externalFlag));
        }
        if ("1".equals(urgentFlag) || "0".equals(urgentFlag)) {
            w.eq("urgent_flag", Integer.parseInt(urgentFlag));
        }
        return w;
    }

    private Map<String, Object> summary(PageQuery q, String packName, String externalFlag, String urgentFlag) {
        List<CssdDeptChargeBill> rows = chargeMapper.selectList(filter(q, packName, externalFlag, urgentFlag));
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal reverseAmount = BigDecimal.ZERO;
        BigDecimal urgentAmount = BigDecimal.ZERO;
        int packQty = 0;
        for (CssdDeptChargeBill row : rows) {
            BigDecimal amount = nz(row.getAmount());
            if ("reversed".equals(row.getBillStatus()) || amount.compareTo(BigDecimal.ZERO) < 0) {
                reverseAmount = reverseAmount.add(amount.abs());
            } else if ("billed".equals(row.getBillStatus())) {
                totalAmount = totalAmount.add(amount);
                packQty += row.getQty() == null ? 0 : row.getQty();
                urgentAmount = urgentAmount.add(nz(row.getUrgentAmount()));
            }
        }
        Map<String, Object> sum = new LinkedHashMap<>();
        sum.put("totalAmount", money(totalAmount.subtract(reverseAmount)));
        sum.put("packQty", packQty);
        sum.put("reverseAmount", money(reverseAmount.negate()));
        sum.put("urgentAmount", money(urgentAmount));
        return sum;
    }

    public void syncSources() {
        QueryWrapper<CssdUseCheck> useW = new QueryWrapper<CssdUseCheck>().eq("check_status", "submitted");
        support.applyListFilter(useW);
        for (CssdUseCheck check : useCheckMapper.selectList(useW)) {
            support.requireOrg(check.getOrgId());
            List<CssdUseCheckItem> items = useItemMapper.selectList(new LambdaQueryWrapper<CssdUseCheckItem>()
                    .eq(CssdUseCheckItem::getCheckId, check.getId()));
            int session = 1;
            for (CssdUseCheckItem item : items) {
                if (exists("use", item.getId(), check.getOrgId())) {
                    session++;
                    continue;
                }
                CssdPackInstance inst = item.getInstanceId() == null ? null : instanceMapper.selectById(item.getInstanceId());
                insertCharge(check.getOrgId(), "use", check.getId(), item.getId(), check.getCheckNo(),
                        check.getDeptId(), check.getDeptCode(), check.getDeptName(),
                        check.getSurgeryDate() != null ? check.getSurgeryDate() : toDate(check.getCheckedAt()),
                        sessionNo(check.getSurgeryRoom(), session++),
                        item.getTemplateId(), item.getTemplateCode(), item.getTemplateName(),
                        item.getInstanceId(), item.getBarcode(),
                        item.getItemQty() == null || item.getItemQty() < 1 ? 1 : item.getItemQty(),
                        inst, check.getApplyBillId(), false);
            }
        }

        QueryWrapper<CssdReturnBill> retW = new QueryWrapper<CssdReturnBill>().eq("bill_status", "closed");
        support.applyListFilter(retW);
        for (CssdReturnBill bill : returnBillMapper.selectList(retW)) {
            support.requireOrg(bill.getOrgId());
            List<CssdReturnItem> items = returnItemMapper.selectList(new LambdaQueryWrapper<CssdReturnItem>()
                    .eq(CssdReturnItem::getBillId, bill.getId()));
            for (CssdReturnItem item : items) {
                if (exists("return", item.getId(), bill.getOrgId())) {
                    continue;
                }
                CssdPackInstance inst = item.getInstanceId() == null ? null : instanceMapper.selectById(item.getInstanceId());
                insertCharge(bill.getOrgId(), "return", bill.getId(), item.getId(), bill.getBillNo(),
                        bill.getDeptId(), bill.getDeptCode(), bill.getDeptName(),
                        toDate(bill.getVerifiedAt() != null ? bill.getVerifiedAt() : bill.getReceivedAt()),
                        "",
                        item.getTemplateId(), item.getTemplateCode(), item.getTemplateName(),
                        item.getInstanceId(), item.getBarcode(),
                        item.getQty() == null || item.getQty() < 1 ? 1 : item.getQty(),
                        inst, inst == null ? null : inst.getApplyBillId(), true);
            }
        }
    }

    private void insertCharge(String orgId, String sourceType, String sourceId, String sourceItemId, String sourceNo,
                              String deptId, String deptCode, String deptName, LocalDate surgeryDate, String sessionNo,
                              String templateId, String templateCode, String templateName,
                              String instanceId, String barcode, int qty, CssdPackInstance inst,
                              String applyBillId, boolean reverse) {
        String writeOrg = support.writeOrgId(orgId);
        PriceSnap price = priceOf(templateId, writeOrg);
        boolean urgent = isUrgent(applyBillId, inst);
        boolean external = isExternal(inst, templateId);
        BigDecimal unit = price.unitPrice;
        BigDecimal amount = money(unit.multiply(BigDecimal.valueOf(qty)));
        if (reverse) {
            amount = amount.negate();
        }
        CssdDeptChargeBill row = new CssdDeptChargeBill();
        row.setId(support.id());
        row.setOrgId(writeOrg);
        row.setOrgCode(support.orgCodeOf(writeOrg));
        row.setBillNo(support.billNo("HS"));
        row.setBillStatus(reverse ? "reversed" : "pending");
        row.setSourceType(sourceType);
        row.setSourceId(sourceId);
        row.setSourceItemId(sourceItemId);
        row.setSourceNo(sourceNo);
        row.setDeptId(deptId);
        row.setDeptCode(deptCode);
        row.setDeptName(deptName);
        row.setSurgeryDate(surgeryDate);
        row.setSessionNo(sessionNo);
        row.setTemplateId(templateId);
        row.setTemplateCode(templateCode);
        row.setTemplateName(templateName);
        row.setInstanceId(instanceId);
        row.setBarcode(barcode);
        row.setQty(qty);
        row.setUnitPrice(unit);
        row.setAmount(amount);
        row.setUrgentFlag(urgent ? 1 : 0);
        row.setUrgentAmount(urgent && !reverse ? money(amount.abs().multiply(URGENT_RATE)) : BigDecimal.ZERO);
        row.setExternalFlag(external ? 1 : 0);
        row.setCostBillId(price.costBillId);
        row.setVersionNo(price.versionNo);
        row.setMaterialCost(price.materialCost);
        row.setLaborCost(price.laborCost);
        row.setEquipCost(price.equipCost);
        row.setInstrumentCost(price.instrumentCost);
        if (reverse) {
            row.setBilledAt(support.now());
        }
        chargeMapper.insert(row);
    }

    private boolean exists(String sourceType, String sourceItemId, String orgId) {
        Long n = chargeMapper.selectCount(new LambdaQueryWrapper<CssdDeptChargeBill>()
                .eq(CssdDeptChargeBill::getSourceType, sourceType)
                .eq(CssdDeptChargeBill::getSourceItemId, sourceItemId)
                .eq(orgId != null && !orgId.isBlank(), CssdDeptChargeBill::getOrgId, orgId));
        return n != null && n > 0;
    }

    private PriceSnap priceOf(String templateId, String orgId) {
        PriceSnap snap = new PriceSnap();
        if (templateId == null || templateId.isBlank()) {
            snap.unitPrice = BigDecimal.ZERO;
            return snap;
        }
        QueryWrapper<CssdPackCostBill> w = new QueryWrapper<CssdPackCostBill>()
                .eq("template_id", templateId)
                .orderByDesc("created_at")
                .last("LIMIT 1");
        if (orgId != null && !orgId.isBlank()) {
            w.eq("org_id", orgId);
        }
        CssdPackCostBill cost = costBillMapper.selectOne(w);
        if (cost == null) {
            try {
                cost = packCostService.preview(templateId, null, null);
            } catch (BizException e) {
                snap.unitPrice = BigDecimal.ZERO;
                return snap;
            }
        }
        snap.costBillId = cost.getId();
        snap.versionNo = cost.getVersionNo();
        snap.unitPrice = money(cost.getStandardTotal());
        snap.materialCost = money(cost.getMaterialCost());
        snap.laborCost = money(cost.getLaborCost());
        snap.equipCost = money(cost.getEquipCost());
        snap.instrumentCost = money(cost.getInstrumentCost());
        return snap;
    }

    private boolean isUrgent(String applyBillId, CssdPackInstance inst) {
        if (inst != null && inst.getUrgentFlag() != null && inst.getUrgentFlag() == 1) {
            return true;
        }
        String id = applyBillId;
        if ((id == null || id.isBlank()) && inst != null) {
            id = inst.getApplyBillId();
        }
        if (id == null || id.isBlank()) {
            return false;
        }
        CssdApplyBill bill = applyBillMapper.selectById(id);
        return bill != null && bill.getUrgentFlag() != null && bill.getUrgentFlag() == 1;
    }

    private boolean isExternal(CssdPackInstance inst, String templateId) {
        if (inst != null) {
            if (inst.getExtVendorId() != null && !inst.getExtVendorId().isBlank()) {
                return true;
            }
            if ("external".equals(inst.getPackCategory()) || "loan".equals(inst.getPackCategory())) {
                return true;
            }
        }
        if (templateId == null || templateId.isBlank()) {
            return false;
        }
        CssdPackTemplate t = templateMapper.selectById(templateId);
        return t != null && ("external".equals(t.getPackCategory()) || "loan".equals(t.getPackCategory()));
    }

    private CssdDeptChargeBill requireBill(String id) {
        CssdDeptChargeBill bill = chargeMapper.selectById(id);
        if (bill == null) {
            throw new BizException("核算单不存在");
        }
        support.requireOrg(bill.getOrgId());
        return bill;
    }

    private void fillDisplay(CssdDeptChargeBill row) {
        if ("billed".equals(row.getBillStatus())) {
            row.setStatusLabel("已核算");
        } else if ("reversed".equals(row.getBillStatus())) {
            row.setStatusLabel("已冲减");
        } else {
            row.setStatusLabel("待核算");
        }
    }

    private String sessionNo(String room, int seq) {
        if (room != null && !room.isBlank()) {
            return room;
        }
        return String.format("%02d", seq);
    }

    private LocalDate toDate(OffsetDateTime t) {
        return t == null ? LocalDate.now() : t.atZoneSameInstant(ZoneId.systemDefault()).toLocalDate();
    }

    private BigDecimal money(BigDecimal v) {
        return nz(v).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static class PriceSnap {
        private String costBillId;
        private String versionNo;
        private BigDecimal unitPrice = BigDecimal.ZERO;
        private BigDecimal materialCost = BigDecimal.ZERO;
        private BigDecimal laborCost = BigDecimal.ZERO;
        private BigDecimal equipCost = BigDecimal.ZERO;
        private BigDecimal instrumentCost = BigDecimal.ZERO;
    }
}
