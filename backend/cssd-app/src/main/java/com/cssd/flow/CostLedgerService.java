package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cssd.common.BizException;
import com.cssd.common.PageQuery;
import com.cssd.infra.entity.CssdCostLedger;
import com.cssd.infra.entity.CssdDeptChargeBill;
import com.cssd.infra.mapper.CssdCostLedgerMapper;
import com.cssd.infra.mapper.CssdDeptChargeBillMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CostLedgerService {
    private final FlowSupport support;
    private final DeptChargeService deptChargeService;
    private final CssdDeptChargeBillMapper chargeMapper;
    private final CssdCostLedgerMapper ledgerMapper;

    public CostLedgerService(FlowSupport support, DeptChargeService deptChargeService,
                             CssdDeptChargeBillMapper chargeMapper, CssdCostLedgerMapper ledgerMapper) {
        this.support = support;
        this.deptChargeService = deptChargeService;
        this.chargeMapper = chargeMapper;
        this.ledgerMapper = ledgerMapper;
    }

    @Transactional
    public Map<String, Object> list(PageQuery q, String billNo, String packName, String versionNo) {
        syncFromCharge();
        QueryWrapper<CssdCostLedger> w = filter(q, billNo, packName, versionNo);
        long page = q == null || q.getPage() < 1 ? 1 : q.getPage();
        long size = q == null || q.getSize() < 1 ? 10 : q.getSize();
        Page<CssdCostLedger> result = ledgerMapper.selectPage(new Page<>(page, size), w);
        for (CssdCostLedger row : result.getRecords()) {
            fillDisplay(row);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        data.put("versions", versions());
        return data;
    }

    public CssdCostLedger detail(String id) {
        CssdCostLedger row = requireLedger(id);
        fillDisplay(row);
        return row;
    }

    @Transactional
    public List<CssdCostLedger> exportRows(PageQuery q, String billNo, String packName, String versionNo) {
        syncFromCharge();
        List<CssdCostLedger> rows = ledgerMapper.selectList(filter(q, billNo, packName, versionNo));
        for (CssdCostLedger row : rows) {
            fillDisplay(row);
        }
        return rows;
    }

    private void syncFromCharge() {
        deptChargeService.syncSources();
        QueryWrapper<CssdDeptChargeBill> w = new QueryWrapper<CssdDeptChargeBill>()
                .in("bill_status", "billed", "reversed")
                .orderByAsc("billed_at")
                .orderByAsc("created_at");
        support.applyListFilter(w);
        List<CssdDeptChargeBill> charges = chargeMapper.selectList(w);
        for (CssdDeptChargeBill charge : charges) {
            support.requireOrg(charge.getOrgId());
            CssdCostLedger exist = ledgerMapper.selectOne(new LambdaQueryWrapper<CssdCostLedger>()
                    .eq(CssdCostLedger::getChargeBillId, charge.getId())
                    .last("LIMIT 1"));
            if (exist == null) {
                insertLedger(charge);
            } else if (!charge.getBillStatus().equals(exist.getBillStatus())) {
                support.requireOrg(exist.getOrgId());
                exist.setBillStatus(charge.getBillStatus());
                exist.setBilledAt(charge.getBilledAt() != null ? charge.getBilledAt() : exist.getBilledAt());
                exist.setAmount(charge.getAmount());
                ledgerMapper.updateById(exist);
            }
        }
    }

    private void insertLedger(CssdDeptChargeBill charge) {
        String writeOrg = support.writeOrgId(charge.getOrgId());
        CssdCostLedger row = new CssdCostLedger();
        row.setId(support.id());
        row.setOrgId(writeOrg);
        row.setOrgCode(support.orgCodeOf(writeOrg));
        row.setLedgerNo(support.billNo("TZ"));
        row.setChargeBillId(charge.getId());
        row.setChargeBillNo(charge.getBillNo());
        row.setBillStatus(charge.getBillStatus());
        row.setDeptId(charge.getDeptId());
        row.setDeptCode(charge.getDeptCode());
        row.setDeptName(charge.getDeptName());
        row.setTemplateId(charge.getTemplateId());
        row.setTemplateCode(charge.getTemplateCode());
        row.setTemplateName(charge.getTemplateName());
        row.setQty(charge.getQty() == null || charge.getQty() == 0 ? 1 : charge.getQty());
        row.setUnitPrice(charge.getUnitPrice());
        row.setAmount(charge.getAmount());
        row.setVersionNo(charge.getVersionNo());
        row.setMaterialCost(charge.getMaterialCost());
        row.setLaborCost(charge.getLaborCost());
        row.setEquipCost(charge.getEquipCost());
        row.setInstrumentCost(charge.getInstrumentCost());
        row.setBilledAt(charge.getBilledAt() != null ? charge.getBilledAt() : charge.getCreatedAt());
        ledgerMapper.insert(row);
    }

    private QueryWrapper<CssdCostLedger> filter(PageQuery q, String billNo, String packName, String versionNo) {
        QueryWrapper<CssdCostLedger> w = new QueryWrapper<CssdCostLedger>()
                .orderByDesc("billed_at")
                .orderByDesc("created_at");
        support.applyListFilter(w);
        if (billNo != null && !billNo.isBlank()) {
            String no = billNo.trim();
            w.and(x -> x.like("charge_bill_no", no).or().like("ledger_no", no));
        }
        if (q != null && q.getDeptId() != null && !q.getDeptId().isBlank()) {
            w.eq("dept_id", q.getDeptId().trim());
        }
        if (packName != null && !packName.isBlank()) {
            w.like("template_name", packName.trim());
        }
        if (versionNo != null && !versionNo.isBlank()) {
            w.eq("version_no", versionNo.trim());
        }
        if (q != null && q.getFrom() != null && !q.getFrom().isBlank()) {
            w.ge("billed_at", startOfDay(q.getFrom()));
        }
        if (q != null && q.getTo() != null && !q.getTo().isBlank()) {
            w.lt("billed_at", startOfDay(q.getTo()).plusDays(1));
        }
        return w;
    }

    private List<String> versions() {
        QueryWrapper<CssdCostLedger> w = new QueryWrapper<CssdCostLedger>()
                .select("version_no")
                .isNotNull("version_no")
                .ne("version_no", "")
                .orderByDesc("version_no");
        support.applyListFilter(w);
        Set<String> set = new LinkedHashSet<>();
        for (CssdCostLedger row : ledgerMapper.selectList(w)) {
            if (row.getVersionNo() != null && !row.getVersionNo().isBlank()) {
                set.add(row.getVersionNo());
            }
        }
        return new ArrayList<>(set);
    }

    private CssdCostLedger requireLedger(String id) {
        CssdCostLedger row = ledgerMapper.selectById(id);
        if (row == null) {
            throw new BizException("核算台账不存在");
        }
        support.requireOrg(row.getOrgId());
        return row;
    }

    private void fillDisplay(CssdCostLedger row) {
        if ("reversed".equals(row.getBillStatus())) {
            row.setStatusLabel("已冲减");
        } else {
            row.setStatusLabel("已核算");
        }
    }

    private OffsetDateTime startOfDay(String raw) {
        LocalDate day = LocalDate.parse(raw.trim().substring(0, 10));
        return day.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    }
}
