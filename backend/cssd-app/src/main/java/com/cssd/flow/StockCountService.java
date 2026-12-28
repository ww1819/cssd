package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cssd.common.BizException;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cssd.common.PageQuery;
import com.cssd.infra.entity.CssdDept;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdStaff;
import com.cssd.infra.entity.CssdStockCountBill;
import com.cssd.infra.entity.CssdStockCountItem;
import com.cssd.infra.entity.CssdWarehouse;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdStaffMapper;
import com.cssd.infra.mapper.CssdStockCountBillMapper;
import com.cssd.infra.mapper.CssdStockCountItemMapper;
import com.cssd.infra.mapper.CssdWarehouseMapper;
import com.cssd.security.OrgScope;
import com.cssd.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class StockCountService {
    private final FlowSupport support;
    private final CssdStockCountBillMapper billMapper;
    private final CssdStockCountItemMapper itemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdStaffMapper staffMapper;
    private final CssdWarehouseMapper warehouseMapper;
    private final OrgScope orgScope;

    public StockCountService(FlowSupport support, CssdStockCountBillMapper billMapper,
                             CssdStockCountItemMapper itemMapper, CssdPackInstanceMapper instanceMapper,
                             CssdStaffMapper staffMapper, CssdWarehouseMapper warehouseMapper, OrgScope orgScope) {
        this.support = support;
        this.billMapper = billMapper;
        this.itemMapper = itemMapper;
        this.instanceMapper = instanceMapper;
        this.staffMapper = staffMapper;
        this.warehouseMapper = warehouseMapper;
        this.orgScope = orgScope;
    }

    public Page<CssdStockCountBill> list(PageQuery q) {
        QueryWrapper<CssdStockCountBill> w = new QueryWrapper<CssdStockCountBill>().orderByDesc("created_at");
        orgScope.applyListFilter(w);
        String kind = q == null ? null : q.getKind();
        if ("dept".equals(kind)) {
            w.eq("count_kind", "dept");
        } else {
            w.and(x -> x.eq("count_kind", "warehouse").or().isNull("count_kind").or().eq("count_kind", ""));
        }
        long page = q.getPage() < 1 ? 1 : q.getPage();
        long size = q.getSize() < 1 ? 20 : q.getSize();
        Page<CssdStockCountBill> result = billMapper.selectPage(new Page<>(page, size), w);
        fillCountStats(result.getRecords());
        return result;
    }

    private void fillCountStats(List<CssdStockCountBill> bills) {
        if (bills == null || bills.isEmpty()) {
            return;
        }
        for (CssdStockCountBill bill : bills) {
            List<CssdStockCountItem> items = itemMapper.selectList(new LambdaQueryWrapper<CssdStockCountItem>()
                    .eq(CssdStockCountItem::getBillId, bill.getId()));
            int total = items.size();
            int counted = 0;
            int profitLoss = 0;
            for (CssdStockCountItem item : items) {
                int stockQty = item.getQty() == null ? 1 : item.getQty();
                int countQty = item.getCountQty() == null ? 0 : item.getCountQty();
                boolean filled = countQty > 0 || (item.getCountedFlag() != null && item.getCountedFlag() == 1);
                if (filled) {
                    counted++;
                    profitLoss += countQty - stockQty;
                }
            }
            bill.setQty(total);
            bill.setCountedQty(counted);
            bill.setPendingQty(Math.max(0, total - counted));
            bill.setProfitLossQty(profitLoss);
        }
    }

    public Map<String, Object> detail(String id) {
        CssdStockCountBill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BizException("盘点单不存在");
        }
        support.requireOrg(bill.getOrgId());
        List<CssdStockCountItem> items = itemMapper.selectList(new LambdaQueryWrapper<CssdStockCountItem>()
                .eq(CssdStockCountItem::getBillId, id)
                .orderByAsc(CssdStockCountItem::getLineNo));
        return Map.of("bill", bill, "items", items);
    }

    @Transactional
    public CssdStockCountBill submit(String id) {
        CssdStockCountBill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BizException("盘点单不存在");
        }
        support.requireOrg(bill.getOrgId());
        if ("counted".equals(bill.getBillStatus()) || "submitted".equals(bill.getBillStatus())) {
            throw new BizException("该盘点单已审核");
        }
        LoginUser user = support.user();
        if (bill.getReceiverId() == null || bill.getReceiverId().isBlank()) {
            if (user.getStaffId() != null && !user.getStaffId().isBlank()) {
                fillStaff(bill, "receiver", user.getStaffId(), false);
            } else {
                bill.setReceiverId(user.getStaffId());
                bill.setReceiverNo(user.getStaffNo());
                bill.setReceiverName(user.getStaffName());
            }
        }
        bill.setBillStatus("counted");
        billMapper.updateById(bill);
        return bill;
    }

    @Transactional
    public CssdStockCountBill adjustProfitLoss(String id) {
        CssdStockCountBill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BizException("盘点单不存在");
        }
        support.requireOrg(bill.getOrgId());
        if (!"counted".equals(bill.getBillStatus()) && !"submitted".equals(bill.getBillStatus())) {
            throw new BizException("仅已审核盘点单可做盈亏处理");
        }
        if ("done".equals(bill.getProfitLossStatus())) {
            throw new BizException("该盘点单已做盈亏处理");
        }
        List<CssdStockCountItem> items = itemMapper.selectList(new LambdaQueryWrapper<CssdStockCountItem>()
                .eq(CssdStockCountItem::getBillId, id));
        int pending = 0;
        for (CssdStockCountItem item : items) {
            int countQty = item.getCountQty() == null ? 0 : item.getCountQty();
            boolean filled = countQty > 0 || (item.getCountedFlag() != null && item.getCountedFlag() == 1);
            if (!filled) {
                pending++;
            }
        }
        if (pending > 0) {
            throw new BizException("仍有未盘点明细，不能做盈亏处理");
        }
        LoginUser user = support.user();
        for (CssdStockCountItem item : items) {
            int stockQty = item.getQty() == null ? 1 : item.getQty();
            int countQty = item.getCountQty() == null ? 0 : item.getCountQty();
            if (countQty >= stockQty) {
                continue;
            }
            if (item.getInstanceId() == null || item.getInstanceId().isBlank()) {
                continue;
            }
            CssdPackInstance inst = instanceMapper.selectById(item.getInstanceId());
            if (inst == null) {
                continue;
            }
            support.requireOrg(inst.getOrgId());
            String status = inst.getStatus() == null ? "" : inst.getStatus();
            boolean deptCount = "dept".equals(bill.getCountKind());
            if (deptCount) {
                if (!"received".equals(status)) {
                    continue;
                }
                if (bill.getDeptId() != null && !bill.getDeptId().isBlank()
                        && inst.getLocDeptId() != null && !inst.getLocDeptId().isBlank()
                        && !bill.getDeptId().equals(inst.getLocDeptId())) {
                    continue;
                }
            } else if (!"stored".equals(status) && !"released".equals(status)) {
                continue;
            }
            inst.setIsolateFlag(1);
            inst.setIsolateAt(support.now());
            inst.setIsolateStaffId(user.getStaffId());
            inst.setIsolateStaffNo(user.getStaffNo());
            inst.setIsolateStaffName(user.getStaffName());
            instanceMapper.updateById(inst);
        }
        bill.setProfitLossStatus("done");
        bill.setProfitLossAt(support.now());
        billMapper.updateById(bill);
        fillCountStats(List.of(bill));
        return bill;
    }

    @Transactional
    public void delete(String id) {
        CssdStockCountBill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BizException("盘点单不存在");
        }
        support.requireOrg(bill.getOrgId());
        if ("counted".equals(bill.getBillStatus()) || "submitted".equals(bill.getBillStatus())) {
            throw new BizException("已审核盘点单不可删除");
        }
        itemMapper.delete(new LambdaQueryWrapper<CssdStockCountItem>().eq(CssdStockCountItem::getBillId, id));
        billMapper.deleteById(id);
    }

    public String nextBillNo() {
        return "PD-" + support.billNo("PD").substring(2);
    }

    @Transactional
    public CssdStockCountBill save(Map<String, Object> body) {
        LoginUser user = support.user();
        String id = str(body.get("id"));
        boolean updating = id != null && !id.isBlank();
        CssdStockCountBill bill;
        String orgId;
        if (updating) {
            bill = billMapper.selectById(id);
            if (bill == null) {
                throw new BizException("盘点单不存在");
            }
            support.requireOrg(bill.getOrgId());
            if ("counted".equals(bill.getBillStatus()) || "submitted".equals(bill.getBillStatus())) {
                throw new BizException("已审核盘点单不可修改");
            }
            String incomingKind = str(body.get("countKind"));
            if (incomingKind != null && !incomingKind.isBlank()
                    && !normalizeKind(bill.getCountKind()).equals(normalizeKind(incomingKind))) {
                throw new BizException("盘点类型不可修改");
            }
            orgId = bill.getOrgId();
        } else {
            orgId = support.writeOrgId(user.getOrgId());
            bill = new CssdStockCountBill();
            bill.setId(support.id());
            bill.setOrgId(orgId);
            bill.setOrgCode(support.orgCodeOf(orgId));
            String billNo = str(body.get("billNo"));
            bill.setBillNo(billNo == null || billNo.isBlank() ? nextBillNo() : billNo.trim());
            bill.setCountKind(normalizeKind(str(body.get("countKind"))));
            Long dup = billMapper.selectCount(new LambdaQueryWrapper<CssdStockCountBill>()
                    .eq(CssdStockCountBill::getBillNo, bill.getBillNo()));
            if (dup != null && dup > 0) {
                throw new BizException("盘点单号已存在");
            }
        }
        boolean deptCount = "dept".equals(normalizeKind(bill.getCountKind() == null ? str(body.get("countKind")) : bill.getCountKind()));
        bill.setCountKind(deptCount ? "dept" : "warehouse");
        if (deptCount) {
            String deptId = str(body.get("deptId"));
            if (deptId == null || deptId.isBlank()) {
                throw new BizException("请选择科室");
            }
            fillDept(bill, deptId, updating);
            bill.setWarehouseId("");
            bill.setWarehouseCode("");
            bill.setWarehouseName("");
        } else {
            fillWarehouse(bill, str(body.get("warehouseId")));
            fillDept(bill, str(body.get("deptId")), updating);
        }
        fillStaff(bill, "sender", str(body.get("senderId")), updating);
        fillStaff(bill, "receiver", str(body.get("receiverId")), updating);
        bill.setRemark(str(body.get("remark")));
        bill.setBillStatus(bill.getReceiverId() == null || bill.getReceiverId().isBlank() ? "draft" : "counted");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = body.get("items") instanceof List<?> list
                ? (List<Map<String, Object>>) list : List.of();
        bill.setQty(items.size());
        if (updating) {
            billMapper.updateById(bill);
            itemMapper.delete(new LambdaQueryWrapper<CssdStockCountItem>().eq(CssdStockCountItem::getBillId, bill.getId()));
        } else {
            billMapper.insert(bill);
        }
        int line = 1;
        for (Map<String, Object> row : items) {
            CssdPackInstance inst = resolveInstance(str(row.get("instanceId")), str(row.get("barcode")));
            support.requireOrg(inst.getOrgId());
            String status = inst.getStatus() == null ? "" : inst.getStatus();
            if (deptCount) {
                if (!"received".equals(status)) {
                    throw new BizException("仅科室二级库在库包可盘点: " + inst.getBarcode());
                }
                if (inst.getLocDeptId() == null || inst.getLocDeptId().isBlank()) {
                    throw new BizException("包尚未进入科室二级库: " + inst.getBarcode());
                }
                if (bill.getDeptId() != null && !bill.getDeptId().isBlank()
                        && !bill.getDeptId().equals(inst.getLocDeptId())) {
                    throw new BizException("只能盘点当前科室的库存包: " + inst.getBarcode());
                }
            } else if (!"stored".equals(status) && !"released".equals(status)) {
                throw new BizException("仅在库包可盘点: " + inst.getBarcode());
            }
            CssdStockCountItem item = new CssdStockCountItem();
            item.setId(support.id());
            item.setOrgId(orgId);
            item.setOrgCode(bill.getOrgCode());
            item.setBillId(bill.getId());
            item.setBillNo(bill.getBillNo());
            item.setLineNo(line++);
            item.setInstanceId(inst.getId());
            item.setBarcode(inst.getBarcode());
            item.setTemplateId(inst.getTemplateId());
            item.setTemplateCode(inst.getTemplateCode());
            item.setTemplateName(inst.getTemplateName());
            item.setPackCategory(inst.getPackCategory());
            item.setDeptName(deptCount
                    ? (inst.getLocDeptName() != null ? inst.getLocDeptName() : inst.getOwnerDeptName())
                    : (inst.getOwnerDeptName() != null ? inst.getOwnerDeptName() : inst.getLocDeptName()));
            item.setUrgentFlag(intFlag(row.get("urgent"), inst.getUrgentFlag()));
            item.setInfectFlag(intFlag(row.get("infect"), 0));
            item.setQty(1);
            item.setCountQty(intQty(row.get("countQty"), 0));
            item.setCountedFlag(intFlag(row.get("counted"), 0));
            itemMapper.insert(item);
        }
        return bill;
    }

    private CssdPackInstance resolveInstance(String instanceId, String barcode) {
        CssdPackInstance inst = null;
        if (instanceId != null && !instanceId.isBlank()) {
            inst = instanceMapper.selectById(instanceId);
        }
        if (inst == null && barcode != null && !barcode.isBlank()) {
            inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getBarcode, barcode.trim()));
        }
        if (inst == null) {
            throw new BizException("包不存在");
        }
        return inst;
    }

    private void fillWarehouse(CssdStockCountBill bill, String warehouseId) {
        if (warehouseId == null || warehouseId.isBlank()) {
            throw new BizException("请选择仓库");
        }
        CssdWarehouse warehouse = warehouseMapper.selectById(warehouseId);
        if (warehouse == null) {
            throw new BizException("仓库不存在");
        }
        support.requireOrg(warehouse.getOrgId());
        bill.setWarehouseId(warehouse.getId());
        bill.setWarehouseCode(warehouse.getWarehouseCode());
        bill.setWarehouseName(warehouse.getWarehouseName());
    }

    private void fillDept(CssdStockCountBill bill, String deptId, boolean clearIfBlank) {
        if (deptId == null || deptId.isBlank()) {
            if (clearIfBlank) {
                bill.setDeptId("");
                bill.setDeptCode("");
                bill.setDeptName("");
            }
            return;
        }
        CssdDept dept = support.dept(deptId);
        bill.setDeptId(dept.getId());
        bill.setDeptCode(dept.getDeptCode());
        bill.setDeptName(dept.getDeptName());
    }

    private void fillStaff(CssdStockCountBill bill, String role, String staffId, boolean clearIfBlank) {
        if (staffId == null || staffId.isBlank()) {
            if (clearIfBlank) {
                if ("sender".equals(role)) {
                    bill.setSenderId("");
                    bill.setSenderNo("");
                    bill.setSenderName("");
                } else if ("receiver".equals(role)) {
                    bill.setReceiverId("");
                    bill.setReceiverNo("");
                    bill.setReceiverName("");
                }
            }
            return;
        }
        CssdStaff staff = staffMapper.selectById(staffId);
        if (staff == null) {
            throw new BizException("人员不存在");
        }
        support.requireOrg(staff.getOrgId());
        if ("sender".equals(role)) {
            bill.setSenderId(staff.getId());
            bill.setSenderNo(staff.getStaffNo());
            bill.setSenderName(staff.getStaffName());
        } else if ("receiver".equals(role)) {
            bill.setReceiverId(staff.getId());
            bill.setReceiverNo(staff.getStaffNo());
            bill.setReceiverName(staff.getStaffName());
        } else {
            bill.setCheckerId(staff.getId());
            bill.setCheckerNo(staff.getStaffNo());
            bill.setCheckerName(staff.getStaffName());
        }
    }

    private Integer intFlag(Object raw, Integer fallback) {
        if (raw instanceof Boolean b) {
            return b ? 1 : 0;
        }
        if (raw != null) {
            String s = String.valueOf(raw).trim();
            if ("1".equals(s) || "true".equalsIgnoreCase(s)) {
                return 1;
            }
            if ("0".equals(s) || "false".equalsIgnoreCase(s)) {
                return 0;
            }
        }
        return fallback == null ? 0 : fallback;
    }

    private int intQty(Object raw, int fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Math.max(0, Integer.parseInt(String.valueOf(raw).trim()));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private String normalizeKind(String kind) {
        return "dept".equals(kind) ? "dept" : "warehouse";
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }
}
