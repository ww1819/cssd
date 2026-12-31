package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cssd.common.BizException;
import com.cssd.common.PageQuery;
import com.cssd.infra.entity.CssdDept;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPackReturnBill;
import com.cssd.infra.entity.CssdPackReturnItem;
import com.cssd.infra.entity.CssdRecycleBill;
import com.cssd.infra.entity.CssdRecycleItem;
import com.cssd.infra.entity.CssdReturnBill;
import com.cssd.infra.entity.CssdReturnItem;
import com.cssd.infra.entity.CssdWarehouse;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackReturnBillMapper;
import com.cssd.infra.mapper.CssdPackReturnItemMapper;
import com.cssd.infra.mapper.CssdRecycleBillMapper;
import com.cssd.infra.mapper.CssdRecycleItemMapper;
import com.cssd.infra.mapper.CssdReturnBillMapper;
import com.cssd.infra.mapper.CssdReturnItemMapper;
import com.cssd.infra.mapper.CssdWarehouseMapper;
import com.cssd.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class PackReturnService {
    private final FlowSupport support;
    private final CssdPackReturnBillMapper billMapper;
    private final CssdPackReturnItemMapper itemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdWarehouseMapper warehouseMapper;
    private final CssdReturnBillMapper returnBillMapper;
    private final CssdReturnItemMapper returnItemMapper;
    private final CssdRecycleBillMapper recycleBillMapper;
    private final CssdRecycleItemMapper recycleItemMapper;

    public PackReturnService(FlowSupport support, CssdPackReturnBillMapper billMapper, CssdPackReturnItemMapper itemMapper,
                             CssdPackInstanceMapper instanceMapper, CssdWarehouseMapper warehouseMapper,
                             CssdReturnBillMapper returnBillMapper, CssdReturnItemMapper returnItemMapper,
                             CssdRecycleBillMapper recycleBillMapper, CssdRecycleItemMapper recycleItemMapper) {
        this.support = support;
        this.billMapper = billMapper;
        this.itemMapper = itemMapper;
        this.instanceMapper = instanceMapper;
        this.warehouseMapper = warehouseMapper;
        this.returnBillMapper = returnBillMapper;
        this.returnItemMapper = returnItemMapper;
        this.recycleBillMapper = recycleBillMapper;
        this.recycleItemMapper = recycleItemMapper;
    }

    public Page<CssdPackReturnBill> list(PageQuery q) {
        QueryWrapper<CssdPackReturnBill> w = new QueryWrapper<CssdPackReturnBill>().orderByDesc("created_at");
        support.applyListFilter(w);
        if (q != null && q.getDeptId() != null && !q.getDeptId().isBlank()) {
            w.eq("dept_id", q.getDeptId());
        }
        if (q != null && q.getStatus() != null && !q.getStatus().isBlank()) {
            w.eq("bill_status", q.getStatus());
        }
        if (q != null && q.getKeyword() != null && !q.getKeyword().isBlank()) {
            w.like("bill_no", q.getKeyword().trim());
        }
        long page = q == null || q.getPage() < 1 ? 1 : q.getPage();
        long size = q == null || q.getSize() < 1 ? 20 : q.getSize();
        return billMapper.selectPage(new Page<>(page, size), w);
    }

    public List<CssdPackReturnItem> items(String billId) {
        CssdPackReturnBill bill = requireBill(billId);
        return itemMapper.selectList(new LambdaQueryWrapper<CssdPackReturnItem>()
                .eq(CssdPackReturnItem::getBillId, bill.getId())
                .orderByAsc(CssdPackReturnItem::getLineNo));
    }

    public Map<String, Object> preview(String barcode, String deptId) {
        CssdPackInstance inst = requireInstance(barcode);
        Dest dest = decide(inst, deptId, null);
        Map<String, Object> row = new HashMap<>();
        row.put("instanceId", inst.getId());
        row.put("barcode", inst.getBarcode());
        row.put("templateId", inst.getTemplateId());
        row.put("templateCode", inst.getTemplateCode());
        row.put("templateName", inst.getTemplateName());
        row.put("packCategory", inst.getPackCategory());
        row.put("expireDate", inst.getExpireDate());
        row.put("status", inst.getStatus());
        row.put("isolateFlag", inst.getIsolateFlag() == null ? 0 : inst.getIsolateFlag());
        row.put("locDeptId", inst.getLocDeptId());
        row.put("locDeptName", inst.getLocDeptName());
        row.put("needStore", inst.getNeedStore());
        row.put("destKind", dest.kind);
        row.put("destReason", dest.reason);
        row.put("destLabel", "sterile".equals(dest.kind) ? "退回无菌侧" : "转回收");
        return row;
    }

    @Transactional
    public CssdPackReturnBill save(Map<String, Object> body) {
        LoginUser user = support.user();
        String id = str(body.get("id"));
        boolean updating = id != null && !id.isBlank();
        CssdPackReturnBill bill;
        if (updating) {
            bill = requireDraft(id);
        } else {
            String orgId = support.writeOrgId(user.getOrgId());
            bill = new CssdPackReturnBill();
            bill.setId(support.id());
            bill.setOrgId(orgId);
            bill.setOrgCode(support.orgCodeOf(orgId));
            bill.setBillNo(support.billNo("TB"));
            bill.setBillStatus("draft");
            bill.setSterileQty(0);
            bill.setRecycleQty(0);
        }
        fillDept(bill, str(body.get("deptId")));
        bill.setRemark(str(body.get("remark")));
        List<Map<String, Object>> rawItems = itemsOf(body);
        if (rawItems.isEmpty()) {
            throw new BizException("请添加退包明细");
        }
        List<CssdPackReturnItem> lines = buildItems(bill, rawItems);
        boolean needWarehouse = lines.stream().anyMatch(it -> "sterile".equals(it.getDestKind()));
        if (needWarehouse) {
            fillWarehouse(bill, str(body.get("warehouseId")));
        } else {
            bill.setWarehouseId(null);
            bill.setWarehouseCode(null);
            bill.setWarehouseName(null);
            String warehouseId = str(body.get("warehouseId"));
            if (warehouseId != null && !warehouseId.isBlank()) {
                fillWarehouse(bill, warehouseId);
            }
        }
        bill.setQty(lines.size());
        if (updating) {
            billMapper.updateById(bill);
            itemMapper.delete(new LambdaQueryWrapper<CssdPackReturnItem>().eq(CssdPackReturnItem::getBillId, bill.getId()));
        } else {
            billMapper.insert(bill);
        }
        for (CssdPackReturnItem line : lines) {
            itemMapper.insert(line);
        }
        return bill;
    }

    @Transactional
    public CssdPackReturnBill submit(String id) {
        CssdPackReturnBill bill = requireDraft(id);
        List<CssdPackReturnItem> items = itemMapper.selectList(new LambdaQueryWrapper<CssdPackReturnItem>()
                .eq(CssdPackReturnItem::getBillId, bill.getId())
                .orderByAsc(CssdPackReturnItem::getLineNo));
        if (items == null || items.isEmpty()) {
            throw new BizException("请添加退包明细");
        }
        boolean needWarehouse = false;
        for (CssdPackReturnItem item : items) {
            CssdPackInstance inst = requireInstance(item.getBarcode());
            Dest dest = decide(inst, bill.getDeptId(), bill.getId());
            if ("sterile".equals(dest.kind)) {
                needWarehouse = true;
            }
        }
        if (needWarehouse && (bill.getWarehouseId() == null || bill.getWarehouseId().isBlank())) {
            throw new BizException("退回无菌侧须选择仓库");
        }
        LoginUser user = support.user();
        OffsetDateTime now = support.now();
        int claimed = billMapper.update(null, new LambdaUpdateWrapper<CssdPackReturnBill>()
                .eq(CssdPackReturnBill::getId, bill.getId())
                .eq(CssdPackReturnBill::getBillStatus, "draft")
                .set(CssdPackReturnBill::getBillStatus, "closed")
                .set(CssdPackReturnBill::getSubmittedAt, now)
                .set(CssdPackReturnBill::getUpdatedBy, user.getStaffId())
                .set(CssdPackReturnBill::getUpdatedByNo, user.getStaffNo())
                .set(CssdPackReturnBill::getUpdatedByName, user.getStaffName()));
        if (claimed != 1) {
            throw new BizException("仅未提交退包单可提交");
        }
        int sterileQty = 0;
        int recycleQty = 0;
        List<CssdPackInstance> recycleInsts = new ArrayList<>();
        for (CssdPackReturnItem item : items) {
            CssdPackInstance inst = requireInstance(item.getBarcode());
            Dest dest = decide(inst, bill.getDeptId(), bill.getId());
            item.setFromStatus(inst.getStatus());
            item.setIsolateFlag(inst.getIsolateFlag() == null ? 0 : inst.getIsolateFlag());
            item.setDestKind(dest.kind);
            item.setDestReason(dest.reason);
            itemMapper.updateById(item);
            if ("sterile".equals(dest.kind)) {
                applySterile(bill, inst, user, now);
                sterileQty++;
            } else {
                applyRecycle(inst);
                recycleInsts.add(inst);
                recycleQty++;
            }
        }
        String recycleBillId = null;
        String recycleBillNo = null;
        if (!recycleInsts.isEmpty()) {
            CssdRecycleBill recycle = createRecycleBill(bill, recycleInsts, user, now);
            recycleBillId = recycle.getId();
            recycleBillNo = recycle.getBillNo();
        }
        billMapper.update(null, new LambdaUpdateWrapper<CssdPackReturnBill>()
                .eq(CssdPackReturnBill::getId, bill.getId())
                .eq(CssdPackReturnBill::getBillStatus, "closed")
                .set(CssdPackReturnBill::getSterileQty, sterileQty)
                .set(CssdPackReturnBill::getRecycleQty, recycleQty)
                .set(CssdPackReturnBill::getRecycleBillId, recycleBillId)
                .set(CssdPackReturnBill::getRecycleBillNo, recycleBillNo));
        bill.setBillStatus("closed");
        bill.setSubmittedAt(now);
        bill.setSterileQty(sterileQty);
        bill.setRecycleQty(recycleQty);
        bill.setRecycleBillId(recycleBillId);
        bill.setRecycleBillNo(recycleBillNo);
        return bill;
    }

    @Transactional
    public CssdPackReturnBill voidBill(String id) {
        CssdPackReturnBill bill = requireDraft(id);
        LoginUser user = support.user();
        int updated = billMapper.update(null, new LambdaUpdateWrapper<CssdPackReturnBill>()
                .eq(CssdPackReturnBill::getId, bill.getId())
                .eq(CssdPackReturnBill::getBillStatus, "draft")
                .set(CssdPackReturnBill::getBillStatus, "voided")
                .set(CssdPackReturnBill::getUpdatedBy, user.getStaffId())
                .set(CssdPackReturnBill::getUpdatedByNo, user.getStaffNo())
                .set(CssdPackReturnBill::getUpdatedByName, user.getStaffName()));
        if (updated != 1) {
            throw new BizException("仅未提交退包单可作废");
        }
        bill.setBillStatus("voided");
        return bill;
    }

    @Transactional
    public void delete(String id) {
        CssdPackReturnBill bill = requireDraft(id);
        itemMapper.delete(new LambdaQueryWrapper<CssdPackReturnItem>().eq(CssdPackReturnItem::getBillId, bill.getId()));
        billMapper.deleteById(bill.getId());
    }

    private List<CssdPackReturnItem> buildItems(CssdPackReturnBill bill, List<Map<String, Object>> rawItems) {
        Set<String> seen = new HashSet<>();
        List<CssdPackReturnItem> lines = new ArrayList<>();
        int lineNo = 1;
        for (Map<String, Object> raw : rawItems) {
            String barcode = str(raw.get("barcode"));
            CssdPackInstance inst = requireInstance(barcode);
            if (!seen.add(inst.getId())) {
                throw new BizException("同一包不能重复加入退包单: " + inst.getBarcode());
            }
            Dest dest = decide(inst, bill.getDeptId(), bill.getId());
            CssdPackReturnItem item = new CssdPackReturnItem();
            item.setId(support.id());
            item.setOrgId(bill.getOrgId());
            item.setOrgCode(bill.getOrgCode());
            item.setBillId(bill.getId());
            item.setBillNo(bill.getBillNo());
            item.setLineNo(lineNo++);
            item.setInstanceId(inst.getId());
            item.setBarcode(inst.getBarcode());
            item.setTemplateId(inst.getTemplateId());
            item.setTemplateCode(inst.getTemplateCode());
            item.setTemplateName(inst.getTemplateName());
            item.setPackCategory(inst.getPackCategory());
            item.setExpireDate(inst.getExpireDate());
            item.setFromStatus(inst.getStatus());
            item.setIsolateFlag(inst.getIsolateFlag() == null ? 0 : inst.getIsolateFlag());
            item.setDestKind(dest.kind);
            item.setDestReason(dest.reason);
            lines.add(item);
        }
        return lines;
    }

    private Dest decide(CssdPackInstance inst, String deptId, String currentBillId) {
        String status = inst.getStatus() == null ? "" : inst.getStatus();
        if ("recalled".equals(status)) {
            throw new BizException("召回包须走召回收回，不能退包登记: " + inst.getBarcode());
        }
        boolean issued = List.of("distributed", "received", "pre_checked", "used", "expired").contains(status);
        if (!issued) {
            throw new BizException("当前状态不得退包: " + inst.getBarcode());
        }
        if (deptId != null && !deptId.isBlank()
                && inst.getLocDeptId() != null && !inst.getLocDeptId().isBlank()
                && !deptId.equals(inst.getLocDeptId())) {
            throw new BizException("只能登记当前科室的退回包: " + inst.getBarcode());
        }
        if (occupiedByReturnApply(inst.getId())) {
            throw new BizException("该包已在未完成退库申请中: " + inst.getBarcode());
        }
        if (occupiedByPackReturn(inst.getId(), currentBillId)) {
            throw new BizException("该包已在其他退包单中: " + inst.getBarcode());
        }
        boolean isolated = inst.getIsolateFlag() != null && inst.getIsolateFlag() == 1;
        boolean expired = support.isExpired(inst) || "expired".equals(status);
        boolean opened = List.of("pre_checked", "used").contains(status);
        if (!opened && !expired && !isolated && List.of("distributed", "received").contains(status)) {
            return new Dest("sterile", "未开包、未过期、未隔离，退回无菌侧");
        }
        if (opened) {
            return new Dest("recycle", "已开包或已使用，转回收");
        }
        if (expired) {
            return new Dest("recycle", "已过期，转回收");
        }
        return new Dest("recycle", "已隔离，转回收");
    }

    private void applySterile(CssdPackReturnBill bill, CssdPackInstance inst, LoginUser user, OffsetDateTime now) {
        boolean store = !Integer.valueOf(0).equals(inst.getNeedStore());
        LambdaUpdateWrapper<CssdPackInstance> uw = new LambdaUpdateWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getId, inst.getId())
                .eq(CssdPackInstance::getStatus, inst.getStatus())
                .set(CssdPackInstance::getWarehouseId, bill.getWarehouseId())
                .set(CssdPackInstance::getWarehouseCode, bill.getWarehouseCode())
                .set(CssdPackInstance::getWarehouseName, bill.getWarehouseName())
                .set(CssdPackInstance::getLocDeptId, null)
                .set(CssdPackInstance::getLocDeptCode, null)
                .set(CssdPackInstance::getLocDeptName, null)
                .set(CssdPackInstance::getUpdatedBy, user.getStaffId())
                .set(CssdPackInstance::getUpdatedByNo, user.getStaffNo())
                .set(CssdPackInstance::getUpdatedByName, user.getStaffName())
                .set(CssdPackInstance::getUpdatedAt, now);
        if (store) {
            uw.set(CssdPackInstance::getStatus, "stored")
                    .set(CssdPackInstance::getStoredAt, now)
                    .set(CssdPackInstance::getStoreStaffId, user.getStaffId())
                    .set(CssdPackInstance::getStoreStaffNo, user.getStaffNo())
                    .set(CssdPackInstance::getStoreStaffName, user.getStaffName());
        } else {
            uw.set(CssdPackInstance::getStatus, "released")
                    .set(CssdPackInstance::getReleasedAt, now)
                    .set(CssdPackInstance::getReleaseStaffId, user.getStaffId())
                    .set(CssdPackInstance::getReleaseStaffNo, user.getStaffNo())
                    .set(CssdPackInstance::getReleaseStaffName, user.getStaffName());
        }
        int updated = instanceMapper.update(null, uw);
        if (updated != 1) {
            throw new BizException("包状态已变化，不能退包: " + inst.getBarcode());
        }
    }

    private void applyRecycle(CssdPackInstance inst) {
        int updated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getId, inst.getId())
                .eq(CssdPackInstance::getStatus, inst.getStatus())
                .set(CssdPackInstance::getStatus, "recycled")
                .set(CssdPackInstance::getIsolateFlag, 0)
                .set(CssdPackInstance::getIsolateAt, null)
                .set(CssdPackInstance::getIsolateStaffId, null)
                .set(CssdPackInstance::getIsolateStaffNo, null)
                .set(CssdPackInstance::getIsolateStaffName, null)
                .set(CssdPackInstance::getLocDeptId, null)
                .set(CssdPackInstance::getLocDeptCode, null)
                .set(CssdPackInstance::getLocDeptName, null));
        if (updated != 1) {
            throw new BizException("包状态已变化，不能退包: " + inst.getBarcode());
        }
    }

    private CssdRecycleBill createRecycleBill(CssdPackReturnBill bill, List<CssdPackInstance> insts,
                                              LoginUser user, OffsetDateTime now) {
        CssdDept dept = support.dept(bill.getDeptId());
        CssdRecycleBill recycle = new CssdRecycleBill();
        recycle.setId(support.id());
        recycle.setOrgId(bill.getOrgId());
        recycle.setOrgCode(bill.getOrgCode());
        recycle.setBillNo(support.recycleBillNo());
        recycle.setBillStatus("approved");
        recycle.setDeptId(dept.getId());
        recycle.setDeptCode(dept.getDeptCode());
        recycle.setDeptName(dept.getDeptName());
        recycle.setRecycAt(now);
        recycle.setRecycStaffId(user.getStaffId());
        recycle.setRecycStaffNo(user.getStaffNo());
        recycle.setRecycStaffName(user.getStaffName());
        recycle.setSourceKind("pack_return");
        recycle.setRemark("退包登记 " + bill.getBillNo());
        recycleBillMapper.insert(recycle);
        int line = 1;
        for (CssdPackInstance inst : insts) {
            CssdRecycleItem row = new CssdRecycleItem();
            row.setId(support.id());
            row.setOrgId(recycle.getOrgId());
            row.setOrgCode(recycle.getOrgCode());
            row.setBillId(recycle.getId());
            row.setBillNo(recycle.getBillNo());
            row.setLineNo(line++);
            row.setInstanceId(inst.getId());
            row.setBarcode(inst.getBarcode());
            row.setTemplateId(inst.getTemplateId());
            row.setTemplateCode(inst.getTemplateCode());
            row.setTemplateName(inst.getTemplateName());
            row.setQty(1);
            row.setPackedQty(0);
            recycleItemMapper.insert(row);
        }
        return recycle;
    }

    private boolean occupiedByReturnApply(String instanceId) {
        QueryWrapper<CssdReturnBill> bw = new QueryWrapper<CssdReturnBill>().in("bill_status", "draft", "submitted");
        support.applyListFilter(bw);
        List<CssdReturnBill> bills = returnBillMapper.selectList(bw);
        if (bills == null || bills.isEmpty()) {
            return false;
        }
        for (CssdReturnBill bill : bills) {
            Long n = returnItemMapper.selectCount(new LambdaQueryWrapper<CssdReturnItem>()
                    .eq(CssdReturnItem::getBillId, bill.getId())
                    .eq(CssdReturnItem::getInstanceId, instanceId));
            if (n != null && n > 0) {
                return true;
            }
        }
        return false;
    }

    private boolean occupiedByPackReturn(String instanceId, String excludeBillId) {
        QueryWrapper<CssdPackReturnBill> bw = new QueryWrapper<CssdPackReturnBill>().eq("bill_status", "draft");
        support.applyListFilter(bw);
        List<CssdPackReturnBill> bills = billMapper.selectList(bw);
        if (bills == null || bills.isEmpty()) {
            return false;
        }
        for (CssdPackReturnBill bill : bills) {
            if (excludeBillId != null && excludeBillId.equals(bill.getId())) {
                continue;
            }
            Long n = itemMapper.selectCount(new LambdaQueryWrapper<CssdPackReturnItem>()
                    .eq(CssdPackReturnItem::getBillId, bill.getId())
                    .eq(CssdPackReturnItem::getInstanceId, instanceId));
            if (n != null && n > 0) {
                return true;
            }
        }
        return false;
    }

    private CssdPackInstance requireInstance(String barcode) {
        if (barcode == null || barcode.isBlank()) {
            throw new BizException("请扫描包条码");
        }
        CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getBarcode, barcode.trim())
                .last("LIMIT 1"));
        if (inst == null) {
            throw new BizException("条码不存在: " + barcode.trim());
        }
        support.requireOrg(inst.getOrgId());
        return inst;
    }

    private CssdPackReturnBill requireBill(String id) {
        CssdPackReturnBill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BizException(404, "退包单不存在");
        }
        support.requireOrg(bill.getOrgId());
        return bill;
    }

    private CssdPackReturnBill requireDraft(String id) {
        CssdPackReturnBill bill = requireBill(id);
        if (!"draft".equals(bill.getBillStatus())) {
            throw new BizException("仅未提交退包单可修改或删除");
        }
        return bill;
    }

    private void fillDept(CssdPackReturnBill bill, String deptId) {
        if (deptId == null || deptId.isBlank()) {
            throw new BizException("请选择退回科室");
        }
        CssdDept dept = support.dept(deptId);
        bill.setDeptId(dept.getId());
        bill.setDeptCode(dept.getDeptCode());
        bill.setDeptName(dept.getDeptName());
    }

    private void fillWarehouse(CssdPackReturnBill bill, String warehouseId) {
        if (warehouseId == null || warehouseId.isBlank()) {
            throw new BizException("退回无菌侧须选择仓库");
        }
        CssdWarehouse warehouse = warehouseMapper.selectById(warehouseId);
        if (warehouse == null) {
            throw new BizException("仓库不存在");
        }
        support.requireOrg(warehouse.getOrgId());
        if (bill.getOrgId() != null && warehouse.getOrgId() != null && !bill.getOrgId().equals(warehouse.getOrgId())) {
            throw new BizException("不能选择其他机构仓库");
        }
        bill.setWarehouseId(warehouse.getId());
        bill.setWarehouseCode(warehouse.getWarehouseCode());
        bill.setWarehouseName(warehouse.getWarehouseName());
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> itemsOf(Map<String, Object> body) {
        if (body.get("items") instanceof List<?> list) {
            return (List<Map<String, Object>>) list;
        }
        return List.of();
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private record Dest(String kind, String reason) {
    }
}
