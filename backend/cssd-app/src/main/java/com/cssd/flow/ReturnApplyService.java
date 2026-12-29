package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cssd.common.BizException;
import com.cssd.common.PageQuery;
import com.cssd.infra.entity.CssdDept;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdReturnBill;
import com.cssd.infra.entity.CssdReturnItem;
import com.cssd.infra.entity.CssdWarehouse;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdReturnBillMapper;
import com.cssd.infra.mapper.CssdReturnItemMapper;
import com.cssd.infra.mapper.CssdWarehouseMapper;
import com.cssd.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ReturnApplyService {
    private final FlowSupport support;
    private final CssdReturnBillMapper billMapper;
    private final CssdReturnItemMapper itemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdWarehouseMapper warehouseMapper;

    public ReturnApplyService(FlowSupport support, CssdReturnBillMapper billMapper, CssdReturnItemMapper itemMapper,
                              CssdPackInstanceMapper instanceMapper, CssdWarehouseMapper warehouseMapper) {
        this.support = support;
        this.billMapper = billMapper;
        this.itemMapper = itemMapper;
        this.instanceMapper = instanceMapper;
        this.warehouseMapper = warehouseMapper;
    }

    public Page<CssdReturnBill> list(PageQuery q) {
        return list(q, false);
    }

    public Page<CssdReturnBill> listApprove(PageQuery q) {
        return list(q, true);
    }

    private Page<CssdReturnBill> list(PageQuery q, boolean approveOnly) {
        QueryWrapper<CssdReturnBill> w = new QueryWrapper<CssdReturnBill>().orderByDesc("created_at");
        support.applyListFilter(w);
        if (approveOnly) {
            w.ne("bill_status", "draft");
        }
        long page = q == null || q.getPage() < 1 ? 1 : q.getPage();
        long size = q == null || q.getSize() < 1 ? 20 : q.getSize();
        return billMapper.selectPage(new Page<>(page, size), w);
    }

    public List<CssdReturnItem> items(String billId) {
        CssdReturnBill bill = requireBill(billId);
        return itemMapper.selectList(new LambdaQueryWrapper<CssdReturnItem>()
                .eq(CssdReturnItem::getBillId, bill.getId())
                .orderByAsc(CssdReturnItem::getLineNo));
    }

    public List<CssdPackInstance> deptStock(String deptId) {
        QueryWrapper<CssdPackInstance> w = new QueryWrapper<CssdPackInstance>()
                .eq("status", "received")
                .isNotNull("loc_dept_id")
                .ne("loc_dept_id", "")
                .orderByAsc("template_name")
                .orderByAsc("expire_date")
                .orderByAsc("barcode");
        support.applyListFilter(w);
        if (deptId != null && !deptId.isBlank()) {
            w.eq("loc_dept_id", deptId);
        }
        List<CssdPackInstance> rows = instanceMapper.selectList(w);
        Set<String> occupied = occupiedInstanceIds(null);
        List<CssdPackInstance> out = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (CssdPackInstance inst : rows) {
            if (inst.getIsolateFlag() != null && inst.getIsolateFlag() == 1) {
                continue;
            }
            if (inst.getExpireDate() != null && inst.getExpireDate().isBefore(today)) {
                continue;
            }
            if (occupied.contains(inst.getId())) {
                continue;
            }
            out.add(inst);
        }
        return out;
    }

    @Transactional
    public CssdReturnBill save(Map<String, Object> body) {
        LoginUser user = support.user();
        String id = str(body.get("id"));
        boolean updating = id != null && !id.isBlank();
        CssdReturnBill bill;
        String orgId;
        if (updating) {
            bill = requireDraft(id);
            orgId = bill.getOrgId();
        } else {
            orgId = support.writeOrgId(user.getOrgId());
            bill = new CssdReturnBill();
            bill.setId(support.id());
            bill.setOrgId(orgId);
            bill.setOrgCode(support.orgCodeOf(orgId));
            bill.setBillNo(support.billNo("TK"));
            bill.setBillStatus("draft");
            bill.setReturnedQty(0);
        }
        fillDept(bill, str(body.get("deptId")));
        fillWarehouse(bill, str(body.get("warehouseId")));
        bill.setApplicantId(user.getStaffId());
        bill.setApplicantNo(user.getStaffNo());
        bill.setApplicantName(user.getStaffName());
        bill.setReturnReason(str(body.get("returnReason")));
        bill.setRemark(str(body.get("remark")));
        List<Map<String, Object>> items = itemsOf(body);
        if (items.isEmpty()) {
            throw new BizException("请添加退库明细");
        }
        bill.setQty(items.size());
        if (updating) {
            billMapper.updateById(bill);
            itemMapper.delete(new LambdaQueryWrapper<CssdReturnItem>().eq(CssdReturnItem::getBillId, bill.getId()));
        } else {
            billMapper.insert(bill);
        }
        insertItems(bill, items);
        return bill;
    }

    @Transactional
    public CssdReturnBill submit(String id) {
        CssdReturnBill bill = requireDraft(id);
        List<CssdReturnItem> items = itemMapper.selectList(new LambdaQueryWrapper<CssdReturnItem>()
                .eq(CssdReturnItem::getBillId, bill.getId()));
        if (items == null || items.isEmpty()) {
            throw new BizException("请添加退库明细");
        }
        for (CssdReturnItem item : items) {
            requireReturnable(bill, item.getInstanceId(), item.getBarcode(), bill.getId());
        }
        LoginUser user = support.user();
        OffsetDateTime now = support.now();
        int updated = billMapper.update(null, new LambdaUpdateWrapper<CssdReturnBill>()
                .eq(CssdReturnBill::getId, bill.getId())
                .eq(CssdReturnBill::getBillStatus, "draft")
                .set(CssdReturnBill::getBillStatus, "submitted")
                .set(CssdReturnBill::getSubmittedAt, now)
                .set(CssdReturnBill::getUpdatedBy, user.getStaffId())
                .set(CssdReturnBill::getUpdatedByNo, user.getStaffNo())
                .set(CssdReturnBill::getUpdatedByName, user.getStaffName()));
        if (updated != 1) {
            throw new BizException("仅未提交退库申请可提交");
        }
        bill.setBillStatus("submitted");
        bill.setSubmittedAt(now);
        return bill;
    }

    @Transactional
    public void delete(String id) {
        CssdReturnBill bill = requireDraft(id);
        itemMapper.delete(new LambdaQueryWrapper<CssdReturnItem>().eq(CssdReturnItem::getBillId, bill.getId()));
        billMapper.deleteById(bill.getId());
    }

    @Transactional
    public CssdReturnBill voidBill(String id) {
        CssdReturnBill bill = requireBill(id);
        if ("voided".equals(bill.getBillStatus())) {
            throw new BizException("该退库申请已作废");
        }
        if (!"submitted".equals(bill.getBillStatus())) {
            throw new BizException("仅待退库申请可作废");
        }
        if (bill.getReturnedQty() != null && bill.getReturnedQty() > 0) {
            throw new BizException("已经退库的申请不能作废");
        }
        LoginUser user = support.user();
        int updated = billMapper.update(null, new LambdaUpdateWrapper<CssdReturnBill>()
                .eq(CssdReturnBill::getId, bill.getId())
                .eq(CssdReturnBill::getBillStatus, "submitted")
                .and(w -> w.isNull(CssdReturnBill::getReturnedQty).or().eq(CssdReturnBill::getReturnedQty, 0))
                .set(CssdReturnBill::getBillStatus, "voided")
                .set(CssdReturnBill::getUpdatedBy, user.getStaffId())
                .set(CssdReturnBill::getUpdatedByNo, user.getStaffNo())
                .set(CssdReturnBill::getUpdatedByName, user.getStaffName()));
        if (updated != 1) {
            throw new BizException("仅待退库申请可作废");
        }
        bill.setBillStatus("voided");
        return bill;
    }

    @Transactional
    public CssdReturnBill approve(String id, Map<String, Object> body) {
        CssdReturnBill bill = requireBill(id);
        if ("closed".equals(bill.getBillStatus())) {
            throw new BizException("该退库申请已审批");
        }
        if ("voided".equals(bill.getBillStatus())) {
            throw new BizException("已作废退库申请不能审批");
        }
        if (!"submitted".equals(bill.getBillStatus())) {
            throw new BizException("仅待退库申请可审批");
        }
        if (bill.getWarehouseId() == null || bill.getWarehouseId().isBlank()) {
            throw new BizException("退库申请未指定仓库");
        }
        String verifyDest = normalizeVerifyDest(body == null ? null : str(body.get("verifyDest")));
        String verifyResult = normalizeVerifyResult(body == null ? null : str(body.get("verifyResult")));
        List<CssdReturnItem> items = itemMapper.selectList(new LambdaQueryWrapper<CssdReturnItem>()
                .eq(CssdReturnItem::getBillId, bill.getId())
                .orderByAsc(CssdReturnItem::getLineNo));
        if (items == null || items.isEmpty()) {
            throw new BizException("退库申请没有明细");
        }
        LoginUser user = support.user();
        OffsetDateTime now = support.now();
        OffsetDateTime receivedAt = parseDateTime(body == null ? null : str(body.get("receivedAt")), now);
        String verifyName = body == null ? null : str(body.get("verifyStaffName"));
        String verifyStaffName = verifyName == null || verifyName.isBlank() ? user.getStaffName() : verifyName.trim();
        OffsetDateTime verifiedAt = parseDateTime(body == null ? null : str(body.get("verifiedAt")), now);
        String verifyRemark = body == null ? null : str(body.get("verifyRemark"));
        int claimed = billMapper.update(null, new LambdaUpdateWrapper<CssdReturnBill>()
                .eq(CssdReturnBill::getId, bill.getId())
                .eq(CssdReturnBill::getBillStatus, "submitted")
                .set(CssdReturnBill::getBillStatus, "closed")
                .set(CssdReturnBill::getVerifyDest, verifyDest)
                .set(CssdReturnBill::getReceivedAt, receivedAt)
                .set(CssdReturnBill::getVerifyStaffId, user.getStaffId())
                .set(CssdReturnBill::getVerifyStaffNo, user.getStaffNo())
                .set(CssdReturnBill::getVerifyStaffName, verifyStaffName)
                .set(CssdReturnBill::getVerifiedAt, verifiedAt)
                .set(CssdReturnBill::getVerifyResult, verifyResult)
                .set(CssdReturnBill::getVerifyRemark, verifyRemark)
                .set(CssdReturnBill::getUpdatedBy, user.getStaffId())
                .set(CssdReturnBill::getUpdatedByNo, user.getStaffNo())
                .set(CssdReturnBill::getUpdatedByName, user.getStaffName()));
        if (claimed != 1) {
            throw new BizException("该退库申请已审批或状态已变化");
        }
        int returned = 0;
        for (CssdReturnItem item : items) {
            CssdPackInstance inst = requireReturnable(bill, item.getInstanceId(), item.getBarcode(), bill.getId());
            applyVerifyDest(bill, inst, verifyDest, user, now);
            item.setReturnedFlag(1);
            itemMapper.updateById(item);
            returned += 1;
        }
        billMapper.update(null, new LambdaUpdateWrapper<CssdReturnBill>()
                .eq(CssdReturnBill::getId, bill.getId())
                .eq(CssdReturnBill::getBillStatus, "closed")
                .set(CssdReturnBill::getReturnedQty, returned));
        bill.setVerifyDest(verifyDest);
        bill.setReceivedAt(receivedAt);
        bill.setVerifyStaffId(user.getStaffId());
        bill.setVerifyStaffNo(user.getStaffNo());
        bill.setVerifyStaffName(verifyStaffName);
        bill.setVerifiedAt(verifiedAt);
        bill.setVerifyResult(verifyResult);
        bill.setVerifyRemark(verifyRemark);
        bill.setBillStatus("closed");
        bill.setReturnedQty(returned);
        return bill;
    }

    private void applyVerifyDest(CssdReturnBill bill, CssdPackInstance inst, String verifyDest, LoginUser user, OffsetDateTime now) {
        LambdaUpdateWrapper<CssdPackInstance> uw = new LambdaUpdateWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getId, inst.getId())
                .eq(CssdPackInstance::getStatus, "received")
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
        if ("wash".equals(verifyDest)) {
            uw.set(CssdPackInstance::getStatus, "recycled")
                    .set(CssdPackInstance::getIsolateFlag, 0)
                    .set(CssdPackInstance::getIsolateAt, null)
                    .set(CssdPackInstance::getIsolateStaffId, null)
                    .set(CssdPackInstance::getIsolateStaffNo, null)
                    .set(CssdPackInstance::getIsolateStaffName, null);
        } else if ("scrap".equals(verifyDest)) {
            uw.set(CssdPackInstance::getStatus, "voided")
                    .set(CssdPackInstance::getIsolateFlag, 0)
                    .set(CssdPackInstance::getIsolateAt, null)
                    .set(CssdPackInstance::getIsolateStaffId, null)
                    .set(CssdPackInstance::getIsolateStaffNo, null)
                    .set(CssdPackInstance::getIsolateStaffName, null);
        } else {
            boolean store = !Integer.valueOf(0).equals(inst.getNeedStore());
            uw.set(CssdPackInstance::getStatus, store ? "stored" : "released");
            if (store) {
                uw.set(CssdPackInstance::getStoredAt, now)
                        .set(CssdPackInstance::getStoreStaffId, user.getStaffId())
                        .set(CssdPackInstance::getStoreStaffNo, user.getStaffNo())
                        .set(CssdPackInstance::getStoreStaffName, user.getStaffName());
            } else {
                uw.set(CssdPackInstance::getReleasedAt, now)
                        .set(CssdPackInstance::getReleaseStaffId, user.getStaffId())
                        .set(CssdPackInstance::getReleaseStaffNo, user.getStaffNo())
                        .set(CssdPackInstance::getReleaseStaffName, user.getStaffName());
            }
            if ("isolate".equals(verifyDest)) {
                uw.set(CssdPackInstance::getIsolateFlag, 1)
                        .set(CssdPackInstance::getIsolateAt, now)
                        .set(CssdPackInstance::getIsolateStaffId, user.getStaffId())
                        .set(CssdPackInstance::getIsolateStaffNo, user.getStaffNo())
                        .set(CssdPackInstance::getIsolateStaffName, user.getStaffName());
            } else {
                uw.set(CssdPackInstance::getIsolateFlag, 0)
                        .set(CssdPackInstance::getIsolateAt, null)
                        .set(CssdPackInstance::getIsolateStaffId, null)
                        .set(CssdPackInstance::getIsolateStaffNo, null)
                        .set(CssdPackInstance::getIsolateStaffName, null);
            }
        }
        int updated = instanceMapper.update(null, uw);
        if (updated != 1) {
            throw new BizException("包状态已变化，不能退库: " + inst.getBarcode());
        }
    }

    private String normalizeVerifyDest(String raw) {
        String dest = raw == null ? "" : raw.trim();
        if (dest.isEmpty() || "sterile".equals(dest) || "无菌库房".equals(dest)) {
            return "sterile";
        }
        if ("wash".equals(dest) || "清洗回收".equals(dest)) {
            return "wash";
        }
        if ("scrap".equals(dest) || "报废台账".equals(dest)) {
            return "scrap";
        }
        if ("isolate".equals(dest) || "隔离区".equals(dest)) {
            return "isolate";
        }
        throw new BizException("核验去向无效");
    }

    private String normalizeVerifyResult(String raw) {
        String result = raw == null ? "" : raw.trim();
        if (result.isEmpty() || "pass".equals(result) || "合格可回库".equals(result)) {
            return "pass";
        }
        if ("reprocess".equals(result) || "需重新处理".equals(result)) {
            return "reprocess";
        }
        if ("scrap".equals(result) || "报废".equals(result)) {
            return "scrap";
        }
        if ("isolate_eval".equals(result) || "隔离待评估".equals(result)) {
            return "isolate_eval";
        }
        throw new BizException("核验结论无效");
    }

    private OffsetDateTime parseDateTime(String raw, OffsetDateTime fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String s = raw.trim().replace('T', ' ');
        if (s.length() > 19) {
            s = s.substring(0, 19);
        }
        try {
            return OffsetDateTime.parse(raw.trim());
        } catch (DateTimeParseException ignore) {
            /* fall through */
        }
        try {
            LocalDateTime ldt = LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            return ldt.atZone(ZoneId.of("Asia/Shanghai")).toOffsetDateTime();
        } catch (DateTimeParseException ignore) {
            return fallback;
        }
    }

    private void insertItems(CssdReturnBill bill, List<Map<String, Object>> items) {
        Set<String> seen = new HashSet<>();
        int line = 1;
        for (Map<String, Object> row : items) {
            CssdPackInstance inst = requireReturnable(bill, str(row.get("instanceId")), str(row.get("barcode")), bill.getId());
            if (!seen.add(inst.getId())) {
                throw new BizException("同一包不能重复加入退库单: " + inst.getBarcode());
            }
            CssdReturnItem item = new CssdReturnItem();
            item.setId(support.id());
            item.setOrgId(bill.getOrgId());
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
            item.setExpireDate(inst.getExpireDate());
            item.setQty(1);
            item.setReturnedFlag(0);
            itemMapper.insert(item);
        }
    }

    private CssdPackInstance requireReturnable(CssdReturnBill bill, String instanceId, String barcode, String currentBillId) {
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
        support.requireOrg(inst.getOrgId());
        if (!"received".equals(inst.getStatus()) || inst.getLocDeptId() == null || inst.getLocDeptId().isBlank()) {
            throw new BizException("仅科室二级库未使用包可退库: " + inst.getBarcode());
        }
        if (bill.getDeptId() != null && !bill.getDeptId().equals(inst.getLocDeptId())) {
            throw new BizException("只能退库当前科室的库存包: " + inst.getBarcode());
        }
        if (inst.getIsolateFlag() != null && inst.getIsolateFlag() == 1) {
            throw new BizException("已隔离包不能退库: " + inst.getBarcode());
        }
        if (inst.getExpireDate() != null && inst.getExpireDate().isBefore(LocalDate.now())) {
            throw new BizException("已过期包不能退库: " + inst.getBarcode());
        }
        if (occupiedInstanceIds(currentBillId).contains(inst.getId())) {
            throw new BizException("该包已在其他退库申请中: " + inst.getBarcode());
        }
        return inst;
    }

    private Set<String> occupiedInstanceIds(String excludeBillId) {
        QueryWrapper<CssdReturnBill> bw = new QueryWrapper<CssdReturnBill>()
                .in("bill_status", "draft", "submitted");
        support.applyListFilter(bw);
        List<CssdReturnBill> bills = billMapper.selectList(bw);
        Set<String> ids = new HashSet<>();
        for (CssdReturnBill bill : bills) {
            if (excludeBillId != null && excludeBillId.equals(bill.getId())) {
                continue;
            }
            List<CssdReturnItem> items = itemMapper.selectList(new LambdaQueryWrapper<CssdReturnItem>()
                    .eq(CssdReturnItem::getBillId, bill.getId()));
            for (CssdReturnItem item : items) {
                if (item.getInstanceId() != null && !item.getInstanceId().isBlank()) {
                    ids.add(item.getInstanceId());
                }
            }
        }
        return ids;
    }

    private CssdReturnBill requireBill(String id) {
        CssdReturnBill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BizException(404, "退库申请不存在");
        }
        support.requireOrg(bill.getOrgId());
        return bill;
    }

    private CssdReturnBill requireDraft(String id) {
        CssdReturnBill bill = requireBill(id);
        if (!"draft".equals(bill.getBillStatus())) {
            throw new BizException("仅未提交退库申请可修改或删除");
        }
        return bill;
    }

    private void fillDept(CssdReturnBill bill, String deptId) {
        if (deptId == null || deptId.isBlank()) {
            throw new BizException("请选择退库科室");
        }
        CssdDept dept = support.dept(deptId);
        bill.setDeptId(dept.getId());
        bill.setDeptCode(dept.getDeptCode());
        bill.setDeptName(dept.getDeptName());
    }

    private void fillWarehouse(CssdReturnBill bill, String warehouseId) {
        if (warehouseId == null || warehouseId.isBlank()) {
            throw new BizException("请选择仓库");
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
}
