package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cssd.common.BizException;
import com.cssd.common.IdUtils;
import com.cssd.his.HisAdapter;
import com.cssd.infra.entity.CssdApplyBill;
import com.cssd.infra.entity.CssdApplyItem;
import com.cssd.infra.entity.CssdCart;
import com.cssd.infra.entity.CssdDept;
import com.cssd.infra.entity.CssdDistBill;
import com.cssd.infra.entity.CssdDistItem;
import com.cssd.infra.entity.CssdHisSyncLog;
import com.cssd.infra.entity.CssdOnceLot;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPackTemplate;
import com.cssd.infra.entity.CssdStaff;
import com.cssd.infra.entity.CssdUseCheck;
import com.cssd.infra.entity.CssdUseCheckItem;
import com.cssd.infra.entity.CssdWarehouse;
import com.cssd.infra.mapper.CssdApplyBillMapper;
import com.cssd.infra.mapper.CssdApplyItemMapper;
import com.cssd.infra.mapper.CssdCartMapper;
import com.cssd.infra.mapper.CssdDistBillMapper;
import com.cssd.infra.mapper.CssdDistItemMapper;
import com.cssd.infra.mapper.CssdHisSyncLogMapper;
import com.cssd.infra.mapper.CssdOnceLotMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackTemplateMapper;
import com.cssd.infra.mapper.CssdStaffMapper;
import com.cssd.infra.mapper.CssdWarehouseMapper;
import com.cssd.infra.mapper.CssdUseCheckItemMapper;
import com.cssd.infra.mapper.CssdUseCheckMapper;
import com.cssd.security.LoginUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DistUseService {
    private final FlowSupport support;
    private final CssdApplyBillMapper applyBillMapper;
    private final CssdApplyItemMapper applyItemMapper;
    private final CssdDistBillMapper distBillMapper;
    private final CssdDistItemMapper distItemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdPackTemplateMapper templateMapper;
    private final CssdWarehouseMapper warehouseMapper;
    private final CssdCartMapper cartMapper;
    private final CssdUseCheckMapper useCheckMapper;
    private final CssdUseCheckItemMapper useCheckItemMapper;
    private final CssdStaffMapper staffMapper;
    private final CssdHisSyncLogMapper hisLogMapper;
    private final CssdOnceLotMapper onceLotMapper;
    private final HisAdapter hisAdapter;
    @Value("${cssd.his.mock:true}")
    private boolean hisMock;

    public DistUseService(FlowSupport support, CssdApplyBillMapper applyBillMapper, CssdApplyItemMapper applyItemMapper,
                          CssdDistBillMapper distBillMapper, CssdDistItemMapper distItemMapper,
                          CssdPackInstanceMapper instanceMapper, CssdPackTemplateMapper templateMapper,
                          CssdWarehouseMapper warehouseMapper,
                          CssdCartMapper cartMapper, CssdUseCheckMapper useCheckMapper,
                          CssdUseCheckItemMapper useCheckItemMapper, CssdStaffMapper staffMapper,
                          CssdHisSyncLogMapper hisLogMapper, CssdOnceLotMapper onceLotMapper, HisAdapter hisAdapter) {
        this.support = support;
        this.applyBillMapper = applyBillMapper;
        this.applyItemMapper = applyItemMapper;
        this.distBillMapper = distBillMapper;
        this.distItemMapper = distItemMapper;
        this.instanceMapper = instanceMapper;
        this.templateMapper = templateMapper;
        this.warehouseMapper = warehouseMapper;
        this.cartMapper = cartMapper;
        this.useCheckMapper = useCheckMapper;
        this.useCheckItemMapper = useCheckItemMapper;
        this.staffMapper = staffMapper;
        this.hisLogMapper = hisLogMapper;
        this.onceLotMapper = onceLotMapper;
        this.hisAdapter = hisAdapter;
    }

    @Transactional
    public CssdApplyBill submitApply(Map<String, Object> body) {
        LoginUser user = support.user();
        CssdDept dept = support.dept(String.valueOf(body.get("deptId")));
        CssdApplyBill bill = new CssdApplyBill();
        bill.setId(support.id());
        String applyOrgId = support.writeOrgId(support.resolveDeptOrgId(dept.getCampusId()));
        bill.setOrgId(applyOrgId);
        bill.setOrgCode(support.orgCodeOf(applyOrgId));
        bill.setBillNo(support.billNo("SL"));
        bill.setFormNo(support.distApplyBillNo());
        boolean draft = isDraftFlag(body);
        bill.setBillStatus(draft ? "draft" : "submitted");
        bill.setDeptId(dept.getId());
        bill.setDeptCode(dept.getDeptCode());
        bill.setDeptName(dept.getDeptName());
        fillWarehouse(bill, body, draft && body.containsKey("warehouseId"));
        fillSourceApply(bill, body);
        bill.setApplyType(str(body.getOrDefault("applyType", "dept")));
        bill.setSurgeryCode(str(body.get("surgeryCode")));
        bill.setSurgeryName(str(body.get("surgeryName")));
        bill.setPatientNo(str(body.get("patientNo")));
        bill.setPatientName(str(body.get("patientName")));
        fillNeedAt(bill, body);
        fillApplyExtra(bill, body);
        bill.setApplicantId(user.getStaffId());
        bill.setApplicantNo(user.getStaffNo());
        bill.setApplicantName(user.getStaffName());
        if (!draft) {
            bill.setSubmittedAt(support.now());
        }
        bill.setRemark(str(body.get("remark")));
        applyBillMapper.insert(bill);
        replaceApplyItems(bill, body.get("items"));
        return bill;
    }

    @Transactional
    public CssdApplyBill updateApply(String id, Map<String, Object> body) {
        CssdApplyBill bill = requireDraftApply(id);
        CssdDept dept = support.dept(String.valueOf(body.get("deptId")));
        String applyOrgId = support.writeOrgId(support.resolveDeptOrgId(dept.getCampusId()));
        if (bill.getOrgId() != null && applyOrgId != null && !bill.getOrgId().equals(applyOrgId)) {
            throw new BizException("不能把发放登记改到其他机构");
        }
        bill.setDeptId(dept.getId());
        bill.setDeptCode(dept.getDeptCode());
        bill.setDeptName(dept.getDeptName());
        boolean warehouseRequired = (bill.getWarehouseId() != null && !bill.getWarehouseId().isBlank())
                || body.containsKey("warehouseId");
        fillWarehouse(bill, body, warehouseRequired);
        fillSourceApply(bill, body);
        bill.setApplyType(str(body.getOrDefault("applyType", bill.getApplyType() == null ? "dept" : bill.getApplyType())));
        bill.setSurgeryCode(str(body.get("surgeryCode")));
        bill.setSurgeryName(str(body.get("surgeryName")));
        bill.setPatientNo(str(body.get("patientNo")));
        bill.setPatientName(str(body.get("patientName")));
        fillNeedAt(bill, body);
        fillApplyExtra(bill, body);
        bill.setRemark(str(body.get("remark")));
        applyBillMapper.updateById(bill);
        replaceApplyItems(bill, body.get("items"));
        return bill;
    }

    @Transactional
    public CssdApplyBill submitDraftApply(String id) {
        CssdApplyBill bill = requireDraftApply(id);
        List<CssdApplyItem> items = applyItemMapper.selectList(new LambdaQueryWrapper<CssdApplyItem>()
                .eq(CssdApplyItem::getBillId, bill.getId()));
        if (items == null || items.isEmpty()) {
            throw new BizException("请添加申请明细");
        }
        boolean warehouseBill = bill.getWarehouseId() != null && !bill.getWarehouseId().isBlank();
        if (warehouseBill) {
            for (CssdApplyItem item : items) {
                CssdPackTemplate tpl = templateMapper.selectById(item.getTemplateId());
                if (tpl == null) {
                    throw new BizException("包模板不存在");
                }
                assertWarehouseStock(bill, tpl, item.getQty() == null ? 1 : item.getQty());
                assertSourceRemain(bill, tpl, item.getQty() == null ? 1 : item.getQty());
            }
            if (bill.getFormNo() == null || bill.getFormNo().isBlank()) {
                bill.setFormNo(support.distApplyBillNo());
            }
        }
        LoginUser user = support.user();
        OffsetDateTime submittedAt = support.now();
        LambdaUpdateWrapper<CssdApplyBill> submitUw = new LambdaUpdateWrapper<CssdApplyBill>()
                .eq(CssdApplyBill::getId, bill.getId())
                .eq(CssdApplyBill::getBillStatus, "draft")
                .set(CssdApplyBill::getBillStatus, "submitted")
                .set(CssdApplyBill::getSubmittedAt, submittedAt)
                .set(CssdApplyBill::getUpdatedBy, user.getStaffId())
                .set(CssdApplyBill::getUpdatedByNo, user.getStaffNo())
                .set(CssdApplyBill::getUpdatedByName, user.getStaffName());
        if (bill.getFormNo() != null && !bill.getFormNo().isBlank()) {
            submitUw.set(CssdApplyBill::getFormNo, bill.getFormNo());
        }
        int submitted = applyBillMapper.update(null, submitUw);
        if (submitted != 1) {
            throw new BizException("仅未提交单据可提交");
        }
        bill.setBillStatus("submitted");
        bill.setSubmittedAt(submittedAt);
        if (warehouseBill) {
            issueWarehouseStock(bill);
        }
        return applyBillMapper.selectById(bill.getId());
    }

    @Transactional
    public CssdApplyBill voidSubmittedApply(String id) {
        CssdApplyBill bill = applyBillMapper.selectById(id);
        if (bill == null) {
            throw new BizException(404, "物品申请不存在");
        }
        support.requireOrg(bill.getOrgId());
        if ("voided".equals(bill.getBillStatus())) {
            throw new BizException("该申领单已作废");
        }
        if (!"submitted".equals(bill.getBillStatus())) {
            throw new BizException("仅待发放且未出库的申领单可作废");
        }
        List<CssdApplyItem> items = applyItemMapper.selectList(new LambdaQueryWrapper<CssdApplyItem>()
                .eq(CssdApplyItem::getBillId, bill.getId()));
        boolean issued = items.stream().anyMatch(it -> it.getDistQty() != null && it.getDistQty() > 0);
        if (issued || "partial".equals(bill.getBillStatus()) || "closed".equals(bill.getBillStatus())) {
            throw new BizException("已经出库的申领单不能作废");
        }
        LoginUser user = support.user();
        int voided = applyBillMapper.update(null, new LambdaUpdateWrapper<CssdApplyBill>()
                .eq(CssdApplyBill::getId, bill.getId())
                .eq(CssdApplyBill::getBillStatus, "submitted")
                .set(CssdApplyBill::getBillStatus, "voided")
                .set(CssdApplyBill::getUpdatedBy, user.getStaffId())
                .set(CssdApplyBill::getUpdatedByNo, user.getStaffNo())
                .set(CssdApplyBill::getUpdatedByName, user.getStaffName()));
        if (voided != 1) {
            throw new BizException("仅待发放且未出库的申领单可作废");
        }
        bill.setBillStatus("voided");
        return bill;
    }

    @Transactional
    public CssdApplyBill markSurgeryCancel(String id, boolean cancel) {
        return markApplyFlag(id, "surgeryCancel", cancel);
    }

    @Transactional
    public CssdApplyBill markUrgent(String id, boolean urgent) {
        return markApplyFlag(id, "urgent", urgent);
    }

    private CssdApplyBill markApplyFlag(String id, String flag, boolean on) {
        CssdApplyBill bill = applyBillMapper.selectById(id);
        if (bill == null) {
            throw new BizException(404, "物品申请不存在");
        }
        support.requireOrg(bill.getOrgId());
        String status = bill.getBillStatus() == null ? "" : bill.getBillStatus();
        if ("voided".equals(status)) {
            throw new BizException("已作废申领单不能标记");
        }
        if ("closed".equals(status) || "partial".equals(status) || "done".equals(status)) {
            throw new BizException("已发放申领单不能再加急或手术取消");
        }
        if (!"submitted".equals(status)) {
            throw new BizException("仅待发放申领单可标记手术取消或加急");
        }
        LoginUser user = support.user();
        boolean surgeryCancelled = bill.getSurgeryCancelFlag() != null && bill.getSurgeryCancelFlag() == 1;
        boolean urgentMarked = bill.getUrgentFlag() != null && bill.getUrgentFlag() == 1;
        if ("surgeryCancel".equals(flag)) {
            bill.setSurgeryCancelFlag(on ? 1 : 0);
            if (on && urgentMarked) {
                bill.setUrgentFlag(0);
            }
        } else if ("urgent".equals(flag)) {
            if (on && surgeryCancelled) {
                throw new BizException("手术已取消，不能再加急");
            }
            bill.setUrgentFlag(on ? 1 : 0);
        } else {
            throw new BizException("标记类型不正确");
        }
        bill.setUpdatedBy(user.getStaffId());
        bill.setUpdatedByNo(user.getStaffNo());
        bill.setUpdatedByName(user.getStaffName());
        applyBillMapper.updateById(bill);
        return bill;
    }

    @Transactional
    public void fillMissingFormNos(List<CssdApplyBill> bills) {
        if (bills == null || bills.isEmpty()) {
            return;
        }
        for (CssdApplyBill bill : bills) {
            if (bill == null) {
                continue;
            }
            if (bill.getFormNo() != null && !bill.getFormNo().isBlank()) {
                continue;
            }
            bill.setFormNo(support.distApplyBillNo());
            applyBillMapper.updateById(bill);
        }
    }

    @Transactional
    public void repairConfirmedWarehouseApply(CssdApplyBill bill) {
        if (bill == null || bill.getWarehouseId() == null || bill.getWarehouseId().isBlank()) {
            return;
        }
        if (!List.of("submitted", "partial", "closed").contains(bill.getBillStatus())) {
            return;
        }
        issueWarehouseStock(bill);
    }

    public List<CssdPackInstance> deptStockPacks() {
        QueryWrapper<CssdPackInstance> w = new QueryWrapper<CssdPackInstance>()
                .eq("status", "received")
                .isNotNull("loc_dept_id")
                .ne("loc_dept_id", "")
                .orderByAsc("template_name")
                .orderByAsc("expire_date")
                .orderByAsc("barcode");
        support.applyListFilter(w);
        return instanceMapper.selectList(w);
    }

    public List<Map<String, Object>> deptPendingReceiveRows() {
        QueryWrapper<CssdPackInstance> w = new QueryWrapper<CssdPackInstance>()
                .in("status", "distributed", "received", "pre_checked", "used")
                .isNotNull("loc_dept_id")
                .ne("loc_dept_id", "")
                .orderByDesc("updated_at")
                .orderByAsc("barcode");
        support.applyListFilter(w);
        List<CssdPackInstance> packs = instanceMapper.selectList(w);
        Map<String, CssdDistBill> distMap = new LinkedHashMap<>();
        Map<String, CssdApplyBill> applyMap = new LinkedHashMap<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CssdPackInstance inst : packs) {
            CssdDistBill dist = null;
            if (inst.getDistBillId() != null && !inst.getDistBillId().isBlank()) {
                dist = distMap.computeIfAbsent(inst.getDistBillId(), distBillMapper::selectById);
            }
            CssdApplyBill apply = null;
            if (inst.getApplyBillId() != null && !inst.getApplyBillId().isBlank()) {
                apply = applyMap.computeIfAbsent(inst.getApplyBillId(), applyBillMapper::selectById);
            }
            CssdApplyBill source = null;
            if (apply != null && apply.getSourceApplyId() != null && !apply.getSourceApplyId().isBlank()) {
                source = applyMap.computeIfAbsent(apply.getSourceApplyId(), applyBillMapper::selectById);
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", inst.getId());
            row.put("barcode", inst.getBarcode());
            row.put("templateCode", inst.getTemplateCode());
            row.put("templateName", inst.getTemplateName());
            row.put("status", inst.getStatus());
            row.put("deptId", inst.getLocDeptId());
            row.put("deptName", inst.getLocDeptName());
            row.put("applyBillNo", firstText(
                    source == null ? null : source.getBillNo(),
                    apply == null ? null : apply.getSourceApplyNo(),
                    inst.getApplyBillNo(),
                    apply == null ? null : apply.getBillNo()));
            row.put("distBillId", inst.getDistBillId());
            row.put("distBillNo", firstText(inst.getDistBillNo(), dist == null ? null : dist.getBillNo()));
            row.put("distAt", dist != null && dist.getDistAt() != null ? dist.getDistAt() : inst.getUpdatedAt());
            row.put("distStaffName", dist == null ? inst.getUpdatedByName() : dist.getDistStaffName());
            boolean pendingReceive = "distributed".equals(inst.getStatus());
            Object confirmAt = pendingReceive ? null
                    : (dist != null && dist.getReceivedAt() != null ? dist.getReceivedAt() : inst.getUpdatedAt());
            String confirmName = pendingReceive ? ""
                    : firstText(dist == null ? null : dist.getReceiverName(), inst.getUpdatedByName());
            row.put("receivedAt", confirmAt);
            row.put("receiverName", confirmName);
            row.put("confirmAt", confirmAt);
            row.put("confirmName", confirmName);
            row.put("sterBatch", firstText(inst.getSterLoadNo(), inst.getDeviceNo()));
            row.put("expireDate", inst.getExpireDate());
            row.put("isImplant", inst.getIsImplant());
            rows.add(row);
        }
        return rows;
    }

    @Transactional
    public int receiveDeptPacks(List<String> instanceIds) {
        if (instanceIds == null || instanceIds.isEmpty()) {
            throw new BizException("请选择待签收的包");
        }
        LoginUser user = support.user();
        LinkedHashMap<String, Boolean> distIds = new LinkedHashMap<>();
        int count = 0;
        for (String instanceId : instanceIds) {
            if (instanceId == null || instanceId.isBlank()) {
                continue;
            }
            CssdPackInstance inst = instanceMapper.selectById(instanceId);
            if (inst == null) {
                throw new BizException("包不存在");
            }
            support.requireOrg(inst.getOrgId());
            if (!"distributed".equals(inst.getStatus())) {
                throw new BizException("仅已发放待签收的包可签收确认: " + inst.getBarcode());
            }
            if (inst.getLocDeptId() == null || inst.getLocDeptId().isBlank()) {
                throw new BizException("包未发放到科室: " + inst.getBarcode());
            }
            int received = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .eq(CssdPackInstance::getStatus, "distributed")
                    .set(CssdPackInstance::getStatus, "received"));
            if (received != 1) {
                throw new BizException("该包已签收或状态已变化: " + inst.getBarcode());
            }
            if (inst.getDistBillId() != null && !inst.getDistBillId().isBlank()) {
                distIds.put(inst.getDistBillId(), Boolean.TRUE);
            }
            count += 1;
        }
        if (count == 0) {
            throw new BizException("请选择待签收的包");
        }
        for (String distId : distIds.keySet()) {
            CssdDistBill dist = distBillMapper.selectById(distId);
            if (dist == null) {
                continue;
            }
            support.requireOrg(dist.getOrgId());
            boolean pending = false;
            for (CssdDistItem di : distItemMapper.selectList(new LambdaQueryWrapper<CssdDistItem>()
                    .eq(CssdDistItem::getBillId, distId))) {
                CssdPackInstance pack = di.getInstanceId() == null ? null : instanceMapper.selectById(di.getInstanceId());
                if (pack != null && "distributed".equals(pack.getStatus())) {
                    pending = true;
                    break;
                }
            }
            if (!pending && dist.getReceivedAt() == null) {
                distBillMapper.update(null, new LambdaUpdateWrapper<CssdDistBill>()
                        .eq(CssdDistBill::getId, dist.getId())
                        .isNull(CssdDistBill::getReceivedAt)
                        .set(CssdDistBill::getReceiverId, user.getStaffId())
                        .set(CssdDistBill::getReceiverNo, user.getStaffNo())
                        .set(CssdDistBill::getReceiverName, user.getStaffName())
                        .set(CssdDistBill::getReceivedAt, support.now()));
            }
        }
        return count;
    }

    public List<Map<String, Object>> deptUseTraceRows() {
        QueryWrapper<CssdPackInstance> w = new QueryWrapper<CssdPackInstance>()
                .in("status", "received", "distributed", "pre_checked", "used")
                .isNotNull("loc_dept_id")
                .ne("loc_dept_id", "")
                .orderByDesc("updated_at")
                .orderByAsc("barcode");
        support.applyListFilter(w);
        List<CssdPackInstance> packs = instanceMapper.selectList(w);
        Map<String, CssdApplyBill> applyMap = new LinkedHashMap<>();
        Map<String, CssdUseCheck> checkByInstance = new LinkedHashMap<>();
        Map<String, CssdDistBill> distMap = new LinkedHashMap<>();
        for (CssdPackInstance inst : packs) {
            if (inst.getApplyBillId() != null && !inst.getApplyBillId().isBlank() && !applyMap.containsKey(inst.getApplyBillId())) {
                CssdApplyBill bill = applyBillMapper.selectById(inst.getApplyBillId());
                if (bill != null) {
                    applyMap.put(bill.getId(), bill);
                    if (bill.getSourceApplyId() != null && !bill.getSourceApplyId().isBlank()
                            && !applyMap.containsKey(bill.getSourceApplyId())) {
                        CssdApplyBill source = applyBillMapper.selectById(bill.getSourceApplyId());
                        if (source != null) {
                            applyMap.put(source.getId(), source);
                        }
                    }
                }
            }
        }
        if (!packs.isEmpty()) {
            List<String> ids = packs.stream().map(CssdPackInstance::getId).toList();
            List<CssdUseCheckItem> items = useCheckItemMapper.selectList(new LambdaQueryWrapper<CssdUseCheckItem>()
                    .in(CssdUseCheckItem::getInstanceId, ids)
                    .orderByDesc(CssdUseCheckItem::getCreatedAt));
            for (CssdUseCheckItem item : items) {
                if (item.getInstanceId() == null || checkByInstance.containsKey(item.getInstanceId())) {
                    continue;
                }
                CssdUseCheck chk = item.getCheckId() == null ? null : useCheckMapper.selectById(item.getCheckId());
                if (chk != null) {
                    checkByInstance.put(item.getInstanceId(), chk);
                }
            }
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CssdPackInstance inst : packs) {
            CssdApplyBill apply = inst.getApplyBillId() == null ? null : applyMap.get(inst.getApplyBillId());
            CssdApplyBill source = apply != null && apply.getSourceApplyId() != null ? applyMap.get(apply.getSourceApplyId()) : null;
            CssdUseCheck chk = checkByInstance.get(inst.getId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", inst.getId());
            row.put("barcode", inst.getBarcode());
            row.put("templateId", inst.getTemplateId());
            row.put("templateCode", inst.getTemplateCode());
            row.put("templateName", inst.getTemplateName());
            row.put("status", inst.getStatus());
            row.put("deptId", inst.getLocDeptId());
            row.put("deptName", inst.getLocDeptName());
            row.put("applyBillNo", firstText(
                    source == null ? null : source.getBillNo(),
                    apply == null ? null : apply.getSourceApplyNo(),
                    inst.getApplyBillNo(),
                    apply == null ? null : apply.getBillNo()));
            row.put("sourceApplyId", apply == null ? null : apply.getSourceApplyId());
            row.put("sourceApplyNo", firstText(apply == null ? null : apply.getSourceApplyNo(),
                    source == null ? null : source.getBillNo()));
            row.put("patientName", firstText(inst.getPatientName(), chk == null ? null : chk.getPatientName(),
                    source == null ? null : source.getPatientName(), apply == null ? null : apply.getPatientName()));
            row.put("patientNo", firstText(inst.getPatientNo(), chk == null ? null : chk.getPatientNo(),
                    source == null ? null : source.getPatientNo(), apply == null ? null : apply.getPatientNo()));
            row.put("surgeryName", firstText(inst.getSurgeryName(), chk == null ? null : chk.getSurgeryName(),
                    source == null ? null : source.getSurgeryName(), apply == null ? null : apply.getSurgeryName()));
            row.put("surgeryRoom", firstText(inst.getSurgeryCode(), chk == null ? null : chk.getSurgeryCode(),
                    source == null ? null : source.getSurgeryCode(), apply == null ? null : apply.getSurgeryCode()));
            row.put("sterBatch", firstText(inst.getSterLoadNo(), inst.getDeviceNo()));
            row.put("expireDate", inst.getExpireDate());
            row.put("isImplant", inst.getIsImplant());
            row.put("isolateFlag", inst.getIsolateFlag());
            row.put("applyBillId", inst.getApplyBillId());
            Object surgeryDate = source != null && source.getSurgeryDate() != null ? source.getSurgeryDate()
                    : (apply == null ? null : apply.getSurgeryDate());
            row.put("surgeryDate", surgeryDate);
            Object useAt = chk != null && chk.getCheckedAt() != null ? chk.getCheckedAt()
                    : (inst.getUpdatedAt() != null ? inst.getUpdatedAt() : inst.getCreatedAt());
            row.put("useDate", useAt);
            CssdDistBill dist = null;
            if (inst.getDistBillId() != null && !inst.getDistBillId().isBlank()) {
                dist = distMap.computeIfAbsent(inst.getDistBillId(), distBillMapper::selectById);
            }
            if (dist == null && inst.getApplyBillId() != null && !inst.getApplyBillId().isBlank()) {
                dist = distMap.computeIfAbsent("apply:" + inst.getApplyBillId(), key -> {
                    List<CssdDistBill> bills = distBillMapper.selectList(new LambdaQueryWrapper<CssdDistBill>()
                            .eq(CssdDistBill::getApplyBillId, inst.getApplyBillId())
                            .orderByDesc(CssdDistBill::getDistAt)
                            .last("LIMIT 1"));
                    return bills.isEmpty() ? null : bills.get(0);
                });
            }
            row.put("steps", buildUseTraceSteps(apply, source, dist, chk, inst));
            rows.add(row);
        }
        return rows;
    }

    private List<Map<String, Object>> buildUseTraceSteps(CssdApplyBill apply, CssdApplyBill source,
                                                         CssdDistBill dist, CssdUseCheck chk, CssdPackInstance inst) {
        CssdApplyBill submitBill = source != null ? source : apply;
        List<Map<String, Object>> steps = new ArrayList<>();
        steps.add(traceStep("申领提交",
                submitBill == null ? null : (submitBill.getSubmittedAt() != null ? submitBill.getSubmittedAt() : submitBill.getCreatedAt()),
                submitBill == null ? null : firstText(submitBill.getApplicantName(), submitBill.getCreatedByName())));
        boolean issued = inst != null && List.of("distributed", "received", "pre_checked", "used").contains(inst.getStatus());
        boolean received = inst != null && List.of("received", "pre_checked", "used").contains(inst.getStatus());
        boolean warehouseReady = apply != null && apply.getWarehouseId() != null && !apply.getWarehouseId().isBlank();
        Object stockAt = warehouseReady ? apply.getCreatedAt()
                : (issued && apply != null ? (apply.getSubmittedAt() != null ? apply.getSubmittedAt() : apply.getCreatedAt()) : null);
        steps.add(traceStep("备货完成", stockAt,
                stockAt == null || apply == null ? null : firstText(apply.getCreatedByName(), apply.getApplicantName())));
        Object distAt = dist != null && dist.getDistAt() != null ? dist.getDistAt()
                : (issued ? (apply != null && apply.getUpdatedAt() != null ? apply.getUpdatedAt() : (inst == null ? null : inst.getUpdatedAt())) : null);
        steps.add(traceStep("发放完成", distAt,
                dist != null ? dist.getDistStaffName()
                        : (distAt == null || apply == null ? null : firstText(apply.getUpdatedByName(), apply.getApplicantName()))));
        Object recvAt = dist != null && dist.getReceivedAt() != null ? dist.getReceivedAt()
                : (received && inst != null ? inst.getUpdatedAt() : null);
        steps.add(traceStep("科室签收", recvAt,
                dist != null ? firstText(dist.getReceiverName(), dist.getDistStaffName()) : null));
        steps.add(traceStep("使用确认",
                chk == null ? null : chk.getCheckedAt(),
                chk == null ? null : chk.getCheckerName()));
        return steps;
    }

    private Map<String, Object> traceStep(String title, Object time, String staff) {
        Map<String, Object> step = new LinkedHashMap<>();
        step.put("title", title);
        step.put("time", time);
        step.put("staff", staff == null ? "" : staff);
        step.put("done", time != null);
        return step;
    }

    private static String firstText(String... values) {
        if (values == null) {
            return "";
        }
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return "";
    }

    public List<Map<String, Object>> issuedPacks(String applyId) {
        CssdApplyBill bill = applyBillMapper.selectById(applyId);
        if (bill == null) {
            throw new BizException(404, "发放登记不存在");
        }
        support.requireOrg(bill.getOrgId());
        List<CssdDistItem> items = distItemMapper.selectList(new LambdaQueryWrapper<CssdDistItem>()
                .eq(CssdDistItem::getApplyBillId, applyId)
                .orderByAsc(CssdDistItem::getLineNo));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CssdDistItem item : items) {
            CssdPackInstance inst = item.getInstanceId() == null ? null : instanceMapper.selectById(item.getInstanceId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("templateId", item.getTemplateId());
            row.put("templateName", item.getTemplateName());
            row.put("barcode", item.getBarcode());
            row.put("qty", 1);
            row.put("sterLoadNo", item.getLoadNo() != null ? item.getLoadNo() : (inst == null ? null : inst.getSterLoadNo()));
            row.put("expireDate", item.getExpireDate() != null ? item.getExpireDate() : (inst == null ? null : inst.getExpireDate()));
            row.put("isImplant", inst == null ? null : inst.getIsImplant());
            row.put("warehouseName", inst == null ? bill.getWarehouseName() : inst.getWarehouseName());
            row.put("warehouseCode", inst == null ? bill.getWarehouseCode() : inst.getWarehouseCode());
            row.put("urgentFlag", inst == null ? 0 : inst.getUrgentFlag());
            row.put("reviewerName", inst == null ? null : inst.getReviewerName());
            rows.add(row);
        }
        return rows;
    }

    private void issueWarehouseStock(CssdApplyBill bill) {
        if (bill == null || bill.getWarehouseId() == null || bill.getWarehouseId().isBlank()) {
            return;
        }
        support.requireOrg(bill.getOrgId());
        List<CssdApplyItem> items = applyItemMapper.selectList(new LambdaQueryWrapper<CssdApplyItem>()
                .eq(CssdApplyItem::getBillId, bill.getId())
                .orderByAsc(CssdApplyItem::getLineNo));
        List<String> barcodes = new ArrayList<>();
        for (CssdApplyItem item : items) {
            int qty = item.getQty() == null ? 1 : item.getQty();
            int distQty = item.getDistQty() == null ? 0 : item.getDistQty();
            int need = qty - distQty;
            if (need <= 0) {
                continue;
            }
            List<CssdPackInstance> packs = pickWarehousePacks(bill, item, need);
            if (packs.size() < need) {
                throw new BizException((item.getTemplateName() == null ? "该包" : item.getTemplateName())
                        + " 仓库库存不足，当前库存 " + packs.size());
            }
            for (CssdPackInstance pack : packs) {
                barcodes.add(pack.getBarcode());
            }
        }
        if (barcodes.isEmpty()) {
            refreshSourceApplyIssued(bill);
            return;
        }
        if (!List.of("submitted", "partial").contains(bill.getBillStatus())) {
            bill.setBillStatus("submitted");
            applyBillMapper.updateById(bill);
        }
        issue(Map.of("applyBillId", bill.getId(), "barcodes", barcodes, "distMode", "direct",
                "autoReceive", false, "warehouseIssue", true));
        CssdApplyBill latest = applyBillMapper.selectById(bill.getId());
        if (latest != null && List.of("partial", "closed").contains(latest.getBillStatus())) {
            latest.setBillStatus("submitted");
            applyBillMapper.updateById(latest);
        }
        refreshSourceApplyIssued(bill);
    }

    private List<CssdPackInstance> pickWarehousePacks(CssdApplyBill bill, CssdApplyItem item, int need) {
        LambdaQueryWrapper<CssdPackInstance> w = new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getWarehouseId, bill.getWarehouseId())
                .eq(CssdPackInstance::getTemplateId, item.getTemplateId())
                .eq(CssdPackInstance::getStatus, "stored")
                .and(x -> x.isNull(CssdPackInstance::getIsolateFlag).or().ne(CssdPackInstance::getIsolateFlag, 1))
                .and(x -> x.isNull(CssdPackInstance::getExpireDate).or().ge(CssdPackInstance::getExpireDate, LocalDate.now()))
                .orderByAsc(CssdPackInstance::getExpireDate)
                .orderByAsc(CssdPackInstance::getBarcode);
        if (bill.getOrgId() != null && !bill.getOrgId().isBlank()) {
            w.eq(CssdPackInstance::getOrgId, bill.getOrgId());
        }
        List<CssdPackInstance> rows = instanceMapper.selectList(w);
        List<CssdPackInstance> picked = new ArrayList<>();
        for (CssdPackInstance inst : rows) {
            try {
                mustWarehouseIssuable(inst.getBarcode(), bill.getWarehouseId());
                picked.add(inst);
            } catch (BizException ignored) {
                // skip packs that are stored but cannot leave this warehouse
            }
            if (picked.size() >= need) {
                break;
            }
        }
        return picked;
    }

    @Transactional
    public void deleteDraftApply(String id) {
        CssdApplyBill bill = requireDraftApply(id);
        applyItemMapper.delete(new LambdaQueryWrapper<CssdApplyItem>().eq(CssdApplyItem::getBillId, bill.getId()));
        applyBillMapper.deleteById(bill.getId());
    }

    private CssdApplyBill requireDraftApply(String id) {
        CssdApplyBill bill = applyBillMapper.selectById(id);
        if (bill == null) {
            throw new BizException(404, "物品申请不存在");
        }
        support.requireOrg(bill.getOrgId());
        if (!"draft".equals(bill.getBillStatus())) {
            throw new BizException("仅未提交单据可修改或删除");
        }
        return bill;
    }

    private void replaceApplyItems(CssdApplyBill bill, Object rawItems) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) rawItems;
        if (items == null || items.isEmpty()) {
            throw new BizException("请添加申请明细");
        }
        applyItemMapper.delete(new LambdaQueryWrapper<CssdApplyItem>().eq(CssdApplyItem::getBillId, bill.getId()));
        int line = 1;
        for (Map<String, Object> it : items) {
            CssdPackTemplate tpl = templateMapper.selectById(String.valueOf(it.get("templateId")));
            if (tpl == null) {
                throw new BizException("包模板不存在");
            }
            support.requireOrg(tpl.getOrgId());
            int qty = parseQty(it.get("qty"));
            assertWarehouseStock(bill, tpl, qty);
            assertSourceRemain(bill, tpl, qty);
            CssdApplyItem row = new CssdApplyItem();
            row.setId(support.id());
            row.setBillId(bill.getId());
            row.setBillNo(bill.getBillNo());
            row.setLineNo(line++);
            row.setTemplateId(tpl.getId());
            row.setTemplateCode(tpl.getTemplateCode());
            row.setTemplateName(tpl.getTemplateName());
            row.setQty(qty);
            row.setDistQty(0);
            row.setRecycleQty(0);
            applyItemMapper.insert(row);
        }
    }

    private void fillSourceApply(CssdApplyBill bill, Map<String, Object> body) {
        if (!body.containsKey("sourceApplyId")) {
            return;
        }
        String sourceId = str(body.get("sourceApplyId"));
        if (sourceId == null || sourceId.isBlank()) {
            bill.setSourceApplyId(null);
            bill.setSourceApplyNo(null);
            return;
        }
        if (bill.getWarehouseId() == null || bill.getWarehouseId().isBlank()) {
            throw new BizException("仅发放登记可引用科室申领单");
        }
        CssdApplyBill source = applyBillMapper.selectById(sourceId);
        if (source == null) {
            throw new BizException(404, "科室申领单不存在");
        }
        support.requireOrg(source.getOrgId());
        if (source.getWarehouseId() != null && !source.getWarehouseId().isBlank()) {
            throw new BizException("只能引用科室申领单");
        }
        if (!List.of("submitted", "partial").contains(source.getBillStatus())) {
            throw new BizException("只能引用已提交且未发完的科室申领单");
        }
        if (bill.getOrgId() != null && source.getOrgId() != null && !bill.getOrgId().equals(source.getOrgId())) {
            throw new BizException("不能引用其他机构申领单");
        }
        if (bill.getDeptId() != null && source.getDeptId() != null && !bill.getDeptId().equals(source.getDeptId())) {
            throw new BizException("发放科室必须与申领科室一致");
        }
        Long open = applyBillMapper.selectCount(new LambdaQueryWrapper<CssdApplyBill>()
                .eq(CssdApplyBill::getSourceApplyId, source.getId())
                .eq(CssdApplyBill::getBillStatus, "draft")
                .ne(bill.getId() != null, CssdApplyBill::getId, bill.getId()));
        if (open != null && open > 0) {
            throw new BizException("该科室申领单已被其他待发放登记引用");
        }
        bill.setSourceApplyId(source.getId());
        bill.setSourceApplyNo(source.getBillNo());
    }

    private void assertSourceRemain(CssdApplyBill bill, CssdPackTemplate tpl, int qty) {
        if (bill.getSourceApplyId() == null || bill.getSourceApplyId().isBlank()) {
            return;
        }
        CssdApplyItem sourceItem = applyItemMapper.selectOne(new LambdaQueryWrapper<CssdApplyItem>()
                .eq(CssdApplyItem::getBillId, bill.getSourceApplyId())
                .eq(CssdApplyItem::getTemplateId, tpl.getId()));
        if (sourceItem == null) {
            return;
        }
        int remain = (sourceItem.getQty() == null ? 0 : sourceItem.getQty())
                - (sourceItem.getDistQty() == null ? 0 : sourceItem.getDistQty());
        if (qty > remain) {
            throw new BizException((tpl.getTemplateName() == null ? "该包" : tpl.getTemplateName())
                    + " 可少发不可多发，申领剩余 " + Math.max(remain, 0));
        }
    }

    private void refreshSourceApplyIssued(CssdApplyBill warehouseBill) {
        if (warehouseBill == null || warehouseBill.getSourceApplyId() == null || warehouseBill.getSourceApplyId().isBlank()) {
            return;
        }
        CssdApplyBill source = applyBillMapper.selectById(warehouseBill.getSourceApplyId());
        if (source == null) {
            return;
        }
        support.requireOrg(source.getOrgId());
        List<CssdApplyBill> issuedBills = applyBillMapper.selectList(new LambdaQueryWrapper<CssdApplyBill>()
                .eq(CssdApplyBill::getSourceApplyId, source.getId())
                .in(CssdApplyBill::getBillStatus, "submitted", "partial", "closed"));
        Map<String, Integer> issuedByTpl = new LinkedHashMap<>();
        for (CssdApplyBill issuedBill : issuedBills) {
            List<CssdApplyItem> items = applyItemMapper.selectList(new LambdaQueryWrapper<CssdApplyItem>()
                    .eq(CssdApplyItem::getBillId, issuedBill.getId()));
            for (CssdApplyItem item : items) {
                if (item.getTemplateId() == null) {
                    continue;
                }
                int distQty = item.getDistQty() == null ? 0 : item.getDistQty();
                issuedByTpl.put(item.getTemplateId(), issuedByTpl.getOrDefault(item.getTemplateId(), 0) + distQty);
            }
        }
        List<CssdApplyItem> sourceItems = applyItemMapper.selectList(new LambdaQueryWrapper<CssdApplyItem>()
                .eq(CssdApplyItem::getBillId, source.getId()));
        for (CssdApplyItem sourceItem : sourceItems) {
            int qty = sourceItem.getQty() == null ? 0 : sourceItem.getQty();
            int next = Math.min(qty, issuedByTpl.getOrDefault(sourceItem.getTemplateId(), 0));
            int current = sourceItem.getDistQty() == null ? 0 : sourceItem.getDistQty();
            if (next == current) {
                continue;
            }
            sourceItem.setDistQty(next);
            applyItemMapper.updateById(sourceItem);
        }
        refreshApplyStatus(source);
    }

    private void fillWarehouse(CssdApplyBill bill, Map<String, Object> body, boolean required) {
        String warehouseId = str(body.get("warehouseId"));
        if (warehouseId == null || warehouseId.isBlank()) {
            if (required) {
                throw new BizException("请选择仓库");
            }
            return;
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

    private void assertWarehouseStock(CssdApplyBill bill, CssdPackTemplate tpl, int qty) {
        if (bill.getWarehouseId() == null || bill.getWarehouseId().isBlank()) {
            return;
        }
        LocalDate today = LocalDate.now();
        Long stock = instanceMapper.selectCount(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getWarehouseId, bill.getWarehouseId())
                .eq(CssdPackInstance::getTemplateId, tpl.getId())
                .eq(CssdPackInstance::getStatus, "stored")
                .and(w -> w.isNull(CssdPackInstance::getIsolateFlag).or().ne(CssdPackInstance::getIsolateFlag, 1))
                .and(w -> w.isNull(CssdPackInstance::getExpireDate).or().ge(CssdPackInstance::getExpireDate, today)));
        int available = stock == null ? 0 : stock.intValue();
        if (qty > available) {
            throw new BizException((tpl.getTemplateName() == null ? "该包" : tpl.getTemplateName())
                    + " 仓库库存不足，当前库存 " + available);
        }
    }

    private void fillApplyExtra(CssdApplyBill bill, Map<String, Object> body) {
        if (body.containsKey("urgentFlag") || body.containsKey("priority") || body.containsKey("applyPriority")) {
            Object raw = body.containsKey("urgentFlag") ? body.get("urgentFlag")
                    : (body.containsKey("priority") ? body.get("priority") : body.get("applyPriority"));
            boolean urgent = Boolean.TRUE.equals(raw)
                    || "1".equals(String.valueOf(raw))
                    || "true".equalsIgnoreCase(String.valueOf(raw))
                    || "high".equalsIgnoreCase(String.valueOf(raw))
                    || "urgent".equalsIgnoreCase(String.valueOf(raw))
                    || "加急".equals(String.valueOf(raw));
            bill.setUrgentFlag(urgent ? 1 : 0);
        } else if (bill.getUrgentFlag() == null) {
            bill.setUrgentFlag(0);
        }
        if (bill.getSurgeryCancelFlag() == null) {
            bill.setSurgeryCancelFlag(0);
        }
        if (body.containsKey("contactPhone")) {
            bill.setContactPhone(str(body.get("contactPhone")));
        }
        if (body.containsKey("surgeryDate")) {
            String raw = str(body.get("surgeryDate"));
            if (raw != null && raw.length() >= 10) {
                bill.setSurgeryDate(LocalDate.parse(raw.substring(0, 10)));
            }
        }
    }

    private void fillNeedAt(CssdApplyBill bill, Map<String, Object> body) {
        String raw = str(body.get("needAt"));
        if (raw == null || raw.isBlank()) {
            raw = str(body.get("needDate"));
        }
        if (raw == null || raw.isBlank() || raw.length() < 10) {
            return;
        }
        bill.setNeedAt(LocalDate.parse(raw.substring(0, 10)).atStartOfDay().atOffset(java.time.ZoneOffset.ofHours(8)));
    }

    private static int parseQty(Object raw) {
        int qty = 1;
        if (raw instanceof Number n) {
            qty = n.intValue();
        } else if (raw != null) {
            try {
                qty = Integer.parseInt(String.valueOf(raw).trim());
            } catch (NumberFormatException ignored) {
                qty = 1;
            }
        }
        if (qty < 1) {
            throw new BizException("申请数量必须大于0");
        }
        return qty;
    }

    private static boolean isDraftFlag(Map<String, Object> body) {
        Object draft = body.get("draft");
        if (Boolean.TRUE.equals(draft) || "true".equalsIgnoreCase(String.valueOf(draft)) || "1".equals(String.valueOf(draft))) {
            return true;
        }
        return "draft".equals(String.valueOf(body.getOrDefault("billStatus", "")));
    }

    @Transactional
    public CssdDistBill issue(Map<String, Object> body) {
        LoginUser user = support.user();
        CssdApplyBill apply = applyBillMapper.selectById(String.valueOf(body.get("applyBillId")));
        if (apply == null || !List.of("submitted", "partial").contains(apply.getBillStatus())) {
            throw new BizException("发放必须挂已提交申领");
        }
        support.requireOrg(apply.getOrgId());
        CssdDistBill dist = new CssdDistBill();
        dist.setId(support.id());
        String distOrgId = support.writeOrgId(apply.getOrgId());
        dist.setOrgId(distOrgId);
        dist.setOrgCode(support.orgCodeOf(distOrgId));
        dist.setBillNo(support.billNo("FF"));
        dist.setBillStatus("submitted");
        dist.setDistMode(str(body.getOrDefault("distMode", "direct")));
        dist.setDeptId(apply.getDeptId());
        dist.setDeptCode(apply.getDeptCode());
        dist.setDeptName(apply.getDeptName());
        dist.setApplyBillId(apply.getId());
        dist.setApplyBillNo(apply.getBillNo());
        if (body.get("cartId") != null) {
            CssdCart cart = cartMapper.selectById(String.valueOf(body.get("cartId")));
            if (cart != null) {
                dist.setCartId(cart.getId());
                dist.setCartCode(cart.getCartCode());
                dist.setCartName(cart.getCartName());
            }
        }
        dist.setDistStaffId(user.getStaffId());
        dist.setDistStaffNo(user.getStaffNo());
        dist.setDistStaffName(user.getStaffName());
        dist.setDistAt(support.now());
        boolean warehouseIssue = Boolean.TRUE.equals(body.get("warehouseIssue"))
                || "true".equalsIgnoreCase(String.valueOf(body.get("warehouseIssue")));
        boolean autoReceive = !warehouseIssue
                && (Boolean.TRUE.equals(body.get("autoReceive")) || "direct".equals(dist.getDistMode()));
        if (autoReceive) {
            dist.setReceiverId(user.getStaffId());
            dist.setReceiverNo(user.getStaffNo());
            dist.setReceiverName(user.getStaffName());
            dist.setReceivedAt(support.now());
        }
        distBillMapper.insert(dist);
        List<String> barcodes = (List<String>) body.get("barcodes");
        int line = 1;
        for (String barcode : barcodes) {
            CssdPackInstance inst = warehouseIssue
                    ? mustWarehouseIssuable(barcode, apply.getWarehouseId())
                    : mustIssuable(barcode);
            CssdApplyItem applyItem = matchApplyItem(apply.getId(), inst.getTemplateId());
            int distQty = applyItem.getDistQty() == null ? 0 : applyItem.getDistQty();
            int qty = applyItem.getQty() == null ? 0 : applyItem.getQty();
            if (distQty + 1 > qty) {
                throw new BizException("可少发不可多发: " + inst.getTemplateName());
            }
            CssdDistItem di = new CssdDistItem();
            di.setId(support.id());
            di.setBillId(dist.getId());
            di.setBillNo(dist.getBillNo());
            di.setLineNo(line++);
            di.setApplyBillId(apply.getId());
            di.setApplyBillNo(apply.getBillNo());
            di.setApplyItemId(applyItem.getId());
            di.setInstanceId(inst.getId());
            di.setBarcode(inst.getBarcode());
            di.setTemplateId(inst.getTemplateId());
            di.setTemplateCode(inst.getTemplateCode());
            di.setTemplateName(inst.getTemplateName());
            di.setSterilizeDate(inst.getSterilizeDate());
            di.setExpireDate(inst.getExpireDate());
            di.setDeviceNo(inst.getDeviceNo());
            di.setLoadNo(inst.getSterLoadNo());
            distItemMapper.insert(di);
            int itemUpdated = applyItemMapper.update(null, new LambdaUpdateWrapper<CssdApplyItem>()
                    .eq(CssdApplyItem::getId, applyItem.getId())
                    .apply("COALESCE(dist_qty, 0) = {0}", distQty)
                    .apply("COALESCE(dist_qty, 0) < COALESCE(qty, 0)")
                    .setSql("dist_qty = COALESCE(dist_qty, 0) + 1"));
            if (itemUpdated != 1) {
                throw new BizException("可少发不可多发: " + inst.getTemplateName());
            }
            applyItem.setDistQty(distQty + 1);
            String fromStatus = inst.getStatus();
            String toStatus = autoReceive ? "received" : "distributed";
            int instUpdated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .eq(CssdPackInstance::getStatus, fromStatus)
                    .and(w -> w.isNull(CssdPackInstance::getIsolateFlag).or().ne(CssdPackInstance::getIsolateFlag, 1))
                    .set(CssdPackInstance::getStatus, toStatus)
                    .set(CssdPackInstance::getApplyBillId, apply.getId())
                    .set(CssdPackInstance::getApplyBillNo, apply.getBillNo())
                    .set(CssdPackInstance::getDistBillId, dist.getId())
                    .set(CssdPackInstance::getDistBillNo, dist.getBillNo())
                    .set(CssdPackInstance::getLocDeptId, apply.getDeptId())
                    .set(CssdPackInstance::getLocDeptCode, apply.getDeptCode())
                    .set(CssdPackInstance::getLocDeptName, apply.getDeptName()));
            if (instUpdated != 1) {
                throw new BizException("当前状态不得发放: " + inst.getBarcode());
            }
        }
        refreshApplyStatus(apply);
        return dist;
    }

    @Transactional
    public CssdDistBill receive(String distId) {
        LoginUser user = support.user();
        CssdDistBill dist = distBillMapper.selectById(distId);
        if (dist == null) {
            throw new BizException("发放单不存在");
        }
        support.requireOrg(dist.getOrgId());
        if (dist.getReceivedAt() != null) {
            throw new BizException("该发放单已签收");
        }
        int billUpdated = distBillMapper.update(null, new LambdaUpdateWrapper<CssdDistBill>()
                .eq(CssdDistBill::getId, dist.getId())
                .isNull(CssdDistBill::getReceivedAt)
                .set(CssdDistBill::getReceiverId, user.getStaffId())
                .set(CssdDistBill::getReceiverNo, user.getStaffNo())
                .set(CssdDistBill::getReceiverName, user.getStaffName())
                .set(CssdDistBill::getReceivedAt, support.now()));
        if (billUpdated != 1) {
            throw new BizException("该发放单已签收");
        }
        dist.setReceiverId(user.getStaffId());
        dist.setReceiverNo(user.getStaffNo());
        dist.setReceiverName(user.getStaffName());
        dist.setReceivedAt(support.now());
        for (CssdDistItem di : distItemMapper.selectList(new LambdaQueryWrapper<CssdDistItem>()
                .eq(CssdDistItem::getBillId, distId))) {
            CssdPackInstance inst = instanceMapper.selectById(di.getInstanceId());
            if (inst == null) {
                throw new BizException("包不存在");
            }
            if (!"distributed".equals(inst.getStatus())) {
                throw new BizException("仅已发放待签收的包可签收: " + inst.getBarcode());
            }
            int received = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .eq(CssdPackInstance::getStatus, "distributed")
                    .set(CssdPackInstance::getStatus, "received"));
            if (received != 1) {
                throw new BizException("该包已签收或状态已变化: " + inst.getBarcode());
            }
        }
        return dist;
    }

    @Transactional
    public CssdPackInstance returnUnused(String barcode) {
        CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getBarcode, barcode));
        if (inst == null) {
            throw new BizException("包不存在");
        }
        if (!"received".equals(inst.getStatus())) {
            throw new BizException("仅已接收未术前的完好包装可退无菌库");
        }
        if (support.isExpired(inst)) {
            throw new BizException("过期包不得退无菌库，请污染回收");
        }
        requireNotIsolated(inst, "退无菌库");
        String toStatus = Integer.valueOf(1).equals(inst.getNeedStore()) ? "stored" : "released";
        int updated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getId, inst.getId())
                .eq(CssdPackInstance::getStatus, "received")
                .and(w -> w.isNull(CssdPackInstance::getIsolateFlag).or().ne(CssdPackInstance::getIsolateFlag, 1))
                .set(CssdPackInstance::getStatus, toStatus));
        if (updated != 1) {
            throw new BizException("包状态已变化，不能退无菌库: " + inst.getBarcode());
        }
        inst.setStatus(toStatus);
        return inst;
    }

    @Transactional
    public CssdUseCheck preCheck(Map<String, Object> body) {
        LoginUser user = support.user();
        List<String> barcodes = (List<String>) body.get("barcodes");
        String idem = str(body.get("idempotencyKey"));
        if (idem != null) {
            CssdUseCheck existed = useCheckMapper.selectOne(new LambdaQueryWrapper<CssdUseCheck>()
                    .eq(CssdUseCheck::getIdempotencyKey, idem));
            if (existed != null) {
                return existed;
            }
        }
        CssdUseCheck chk = new CssdUseCheck();
        chk.setId(support.id());
        String preOrgId = support.writeOrgId(firstInstanceOrgId(barcodes));
        chk.setOrgId(preOrgId);
        chk.setOrgCode(support.orgCodeOf(preOrgId));
        chk.setCheckNo(support.billNo("HZ"));
        chk.setCheckKind("pre");
        chk.setCheckStatus("submitted");
        chk.setPatientNo(str(body.get("patientNo")));
        chk.setPatientName(str(body.get("patientName")));
        chk.setBedNo(str(body.get("bedNo")));
        chk.setSurgeryName(str(body.get("surgeryName")));
        chk.setHisPatientId(str(body.get("hisPatientId")));
        chk.setHisEncounterId(str(body.get("hisEncounterId")));
        chk.setIdempotencyKey(idem);
        if (body.get("surgeonId") != null) {
            CssdStaff s = staffMapper.selectById(String.valueOf(body.get("surgeonId")));
            if (s != null) {
                chk.setSurgeonId(s.getId());
                chk.setSurgeonNo(s.getStaffNo());
                chk.setSurgeonName(s.getStaffName());
            }
        }
        chk.setCheckerId(user.getStaffId());
        chk.setCheckerNo(user.getStaffNo());
        chk.setCheckerName(user.getStaffName());
        chk.setCheckedAt(support.now());
        if (barcodes != null && !barcodes.isEmpty()) {
            CssdPackInstance first = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getBarcode, barcodes.get(0)));
            if (first != null) {
                chk.setDeptId(first.getLocDeptId());
                chk.setDeptCode(first.getLocDeptCode());
                chk.setDeptName(first.getLocDeptName());
            }
        }
        useCheckMapper.insert(chk);
        int line = 1;
        for (String barcode : barcodes) {
            CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getBarcode, barcode));
            if (inst == null) {
                throw new BizException("包不存在");
            }
            if (!"received".equals(inst.getStatus())) {
                throw new BizException("术前核准须已接收: " + barcode);
            }
            if (support.isExpired(inst) || "recalled".equals(inst.getStatus()) || inst.getReleasedAt() == null) {
                throw new BizException("过期/召回/未放行包不得术前使用");
            }
            requireNotIsolated(inst, "术前使用");
            CssdUseCheckItem ui = new CssdUseCheckItem();
            ui.setId(support.id());
            ui.setCheckId(chk.getId());
            ui.setCheckNo(chk.getCheckNo());
            ui.setLineNo(line++);
            ui.setInstanceId(inst.getId());
            ui.setBarcode(inst.getBarcode());
            ui.setTemplateId(inst.getTemplateId());
            ui.setTemplateCode(inst.getTemplateCode());
            ui.setTemplateName(inst.getTemplateName());
            ui.setSterilizeDate(inst.getSterilizeDate());
            ui.setExpireDate(inst.getExpireDate());
            ui.setDeviceNo(inst.getDeviceNo());
            ui.setQtyOk(1);
            ui.setSterOk(1);
            useCheckItemMapper.insert(ui);
            int updated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .eq(CssdPackInstance::getStatus, "received")
                    .and(w -> w.isNull(CssdPackInstance::getIsolateFlag).or().ne(CssdPackInstance::getIsolateFlag, 1))
                    .set(CssdPackInstance::getStatus, "pre_checked")
                    .set(CssdPackInstance::getPatientNo, chk.getPatientNo())
                    .set(CssdPackInstance::getPatientName, chk.getPatientName())
                    .set(CssdPackInstance::getBedNo, chk.getBedNo())
                    .set(CssdPackInstance::getSurgeonId, chk.getSurgeonId())
                    .set(CssdPackInstance::getSurgeonNo, chk.getSurgeonNo())
                    .set(CssdPackInstance::getSurgeonName, chk.getSurgeonName())
                    .set(CssdPackInstance::getSurgeryName, chk.getSurgeryName())
                    .set(CssdPackInstance::getHisPatientId, chk.getHisPatientId())
                    .set(CssdPackInstance::getHisEncounterId, chk.getHisEncounterId()));
            if (updated != 1) {
                throw new BizException("包状态已变化，不能术前核准: " + barcode);
            }
            inst.setStatus("pre_checked");
            inst.setPatientNo(chk.getPatientNo());
            inst.setPatientName(chk.getPatientName());
            inst.setBedNo(chk.getBedNo());
            inst.setSurgeonId(chk.getSurgeonId());
            inst.setSurgeonNo(chk.getSurgeonNo());
            inst.setSurgeonName(chk.getSurgeonName());
            inst.setSurgeryName(chk.getSurgeryName());
            inst.setHisPatientId(chk.getHisPatientId());
            inst.setHisEncounterId(chk.getHisEncounterId());
            writeHis(inst, chk);
        }
        List<String> lotIds = (List<String>) body.get("onceLotIds");
        if (lotIds != null) {
            for (String lotId : lotIds) {
                CssdOnceLot lot = onceLotMapper.selectById(lotId);
                if (lot != null && (Integer.valueOf(1).equals(lot.getIsBlocked())
                        || (lot.getExpireDate() != null && lot.getExpireDate().isBefore(LocalDate.now())))) {
                    throw new BizException("一次性批次已禁用或过期");
                }
            }
        }
        return chk;
    }

    @Transactional
    public CssdUseCheck postCheck(Map<String, Object> body) {
        LoginUser user = support.user();
        List<String> barcodes = (List<String>) body.get("barcodes");
        CssdUseCheck chk = new CssdUseCheck();
        chk.setId(support.id());
        String postOrgId = support.writeOrgId(firstInstanceOrgId(barcodes));
        chk.setOrgId(postOrgId);
        chk.setOrgCode(support.orgCodeOf(postOrgId));
        chk.setCheckNo(support.billNo("HZ"));
        chk.setCheckKind("post");
        chk.setCheckStatus("submitted");
        chk.setCheckerId(user.getStaffId());
        chk.setCheckerNo(user.getStaffNo());
        chk.setCheckerName(user.getStaffName());
        chk.setCheckedAt(support.now());
        useCheckMapper.insert(chk);
        int line = 1;
        for (String barcode : barcodes) {
            CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getBarcode, barcode));
            if (inst == null) {
                throw new BizException("包不存在");
            }
            if (!"pre_checked".equals(inst.getStatus())) {
                throw new BizException("术后核准须已术前核准: " + barcode);
            }
            requireNotIsolated(inst, "术后使用");
            CssdUseCheckItem ui = new CssdUseCheckItem();
            ui.setId(support.id());
            ui.setCheckId(chk.getId());
            ui.setCheckNo(chk.getCheckNo());
            ui.setLineNo(line++);
            ui.setInstanceId(inst.getId());
            ui.setBarcode(inst.getBarcode());
            ui.setTemplateId(inst.getTemplateId());
            ui.setTemplateCode(inst.getTemplateCode());
            ui.setTemplateName(inst.getTemplateName());
            useCheckItemMapper.insert(ui);
            int updated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .eq(CssdPackInstance::getStatus, "pre_checked")
                    .and(w -> w.isNull(CssdPackInstance::getIsolateFlag).or().ne(CssdPackInstance::getIsolateFlag, 1))
                    .set(CssdPackInstance::getStatus, "used"));
            if (updated != 1) {
                throw new BizException("包状态已变化，不能术后核准: " + barcode);
            }
        }
        return chk;
    }

    @Transactional
    public CssdPackInstance correctPatient(String instanceId, Map<String, Object> body) {
        LoginUser user = support.user();
        if (!List.of("admin", "nurse_lead", "qc").contains(user.getRole())) {
            throw new BizException(403, "合患者纠错需要高权限");
        }
        CssdPackInstance inst = instanceMapper.selectById(instanceId);
        inst.setPatientNo(str(body.get("patientNo")));
        inst.setPatientName(str(body.get("patientName")));
        inst.setBedNo(str(body.get("bedNo")));
        instanceMapper.updateById(inst);
        return inst;
    }

    private CssdPackInstance mustIssuable(String barcode) {
        CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getBarcode, barcode));
        if (inst == null) {
            throw new BizException("包不存在: " + barcode);
        }
        if (inst.getLegalPrintedAt() == null) {
            throw new BizException("未打法规签不得发放: " + barcode);
        }
        if (support.isExpired(inst)) {
            throw new BizException("过期不得发放");
        }
        if (List.of("recalled", "ster_failed", "voided", "expired").contains(inst.getStatus())) {
            throw new BizException("当前状态不得发放");
        }
        if (isTest(inst.getPackCategory())) {
            throw new BizException("试验包不得发放临床");
        }
        if (Integer.valueOf(1).equals(inst.getIsolateFlag())) {
            throw new BizException("隔离包不得发放");
        }
        if (Integer.valueOf(1).equals(inst.getNeedStore())) {
            if (!"stored".equals(inst.getStatus())) {
                throw new BizException("常规包须先入库再发放");
            }
        } else if (!"released".equals(inst.getStatus())) {
            throw new BizException("直发包须已放行");
        }
        return inst;
    }

    private CssdPackInstance mustWarehouseIssuable(String barcode, String warehouseId) {
        CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getBarcode, barcode));
        if (inst == null) {
            throw new BizException("包不存在: " + barcode);
        }
        support.requireOrg(inst.getOrgId());
        if (inst.getLegalPrintedAt() == null) {
            throw new BizException("未打法规签不得发放: " + barcode);
        }
        if (support.isExpired(inst)) {
            throw new BizException("过期不得发放");
        }
        if (List.of("recalled", "ster_failed", "voided", "expired").contains(inst.getStatus())) {
            throw new BizException("当前状态不得发放");
        }
        if (isTest(inst.getPackCategory())) {
            throw new BizException("试验包不得发放临床");
        }
        if (Integer.valueOf(1).equals(inst.getIsolateFlag())) {
            throw new BizException("隔离包不得发放");
        }
        if (!"stored".equals(inst.getStatus())) {
            throw new BizException("仓库发放须先入库");
        }
        if (warehouseId != null && !warehouseId.isBlank()
                && (inst.getWarehouseId() == null || !warehouseId.equals(inst.getWarehouseId()))) {
            throw new BizException("该包不在当前仓库");
        }
        return inst;
    }

    private CssdApplyItem matchApplyItem(String applyId, String templateId) {
        CssdApplyItem item = applyItemMapper.selectOne(new LambdaQueryWrapper<CssdApplyItem>()
                .eq(CssdApplyItem::getBillId, applyId).eq(CssdApplyItem::getTemplateId, templateId));
        if (item == null) {
            throw new BizException("禁止发放未申请的包类型");
        }
        return item;
    }

    private void refreshApplyStatus(CssdApplyBill apply) {
        List<CssdApplyItem> items = applyItemMapper.selectList(new LambdaQueryWrapper<CssdApplyItem>()
                .eq(CssdApplyItem::getBillId, apply.getId()));
        boolean all = items.stream().allMatch(i -> nvlQty(i.getDistQty()) >= nvlQty(i.getQty()));
        boolean any = items.stream().anyMatch(i -> nvlQty(i.getDistQty()) > 0);
        apply.setBillStatus(all ? "closed" : (any ? "partial" : "submitted"));
        applyBillMapper.updateById(apply);
    }

    private void writeHis(CssdPackInstance inst, CssdUseCheck chk) {
        String key = (inst.getBarcode() == null ? "" : inst.getBarcode()) + "|"
                + (chk.getHisEncounterId() == null ? "manual" : chk.getHisEncounterId()) + "|use";
        CssdHisSyncLog log = new CssdHisSyncLog();
        log.setId(IdUtils.uuid7());
        log.setDirection("out");
        log.setBizType("use_bind");
        log.setIdempotencyKey(key);
        log.setSyncStatus("ok");
        log.setInstanceId(inst.getId());
        log.setBarcode(inst.getBarcode());
        log.setTemplateCode(inst.getTemplateCode());
        log.setTemplateName(inst.getTemplateName());
        log.setPatientNo(chk.getPatientNo());
        log.setPatientName(chk.getPatientName());
        log.setHisPatientId(chk.getHisPatientId());
        log.setHisEncounterId(chk.getHisEncounterId());
        log.setSyncedAt(support.now());
        try {
            hisLogMapper.insert(log);
            if (chk.getHisEncounterId() != null) {
                hisAdapter.pushBind(inst.getBarcode(), chk.getHisEncounterId(), Map.of("patientNo", chk.getPatientNo()));
            }
        } catch (Exception ignored) {
            // unique idempotency: treat as already synced
        }
    }

    @Transactional
    public List<Map<String, Object>> deptUseRegList() {
        Map<String, CssdApplyBill> applyMap = new LinkedHashMap<>();
        Map<String, List<CssdPackInstance>> grouped = new LinkedHashMap<>();
        for (CssdPackInstance inst : deptIssuedUsePacks()) {
            CssdApplyBill clinical = clinicalApplyOf(inst, applyMap);
            if (clinical == null) {
                continue;
            }
            grouped.computeIfAbsent(clinical.getId(), k -> new ArrayList<>()).add(inst);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<String, List<CssdPackInstance>> e : grouped.entrySet()) {
            CssdApplyBill apply = applyMap.get(e.getKey());
            if (apply == null) {
                continue;
            }
            support.requireOrg(apply.getOrgId());
            CssdUseCheck chk = ensureRegCheck(apply);
            fillDemoPatientIfMissing(apply, chk);
            pinDemoPatient(apply, chk);
            Map<String, Object> header = useRegHeader(apply, chk, e.getValue());
            header.put("barcodes", e.getValue().stream().map(CssdPackInstance::getBarcode).filter(v -> v != null && !v.isBlank()).toList());
            rows.add(header);
        }
        return rows;
    }

    @Transactional
    public Map<String, Object> deptUseRegDetail(String applyId) {
        CssdApplyBill apply = requireClinicalApply(applyId);
        CssdUseCheck chk = ensureRegCheck(apply);
        fillDemoPatientIfMissing(apply, chk);
        pinDemoPatient(apply, chk);
        List<CssdPackInstance> packs = packsOfClinicalApply(apply.getId());
        Map<String, Object> detail = useRegHeader(apply, chk, packs);
        detail.put("packs", useRegPackRows(chk, packs));
        return detail;
    }

    @Transactional
    public Map<String, Object> scanUseReg(String applyId, String barcode) {
        CssdApplyBill apply = requireClinicalApply(applyId);
        CssdUseCheck chk = ensureRegCheck(apply);
        if ("submitted".equals(chk.getCheckStatus())) {
            throw new BizException("该使用登记已确认使用");
        }
        if (barcode == null || barcode.isBlank()) {
            throw new BizException("请扫描包条码");
        }
        CssdPackInstance inst = findUseRegPack(apply, barcode.trim());
        if (inst == null) {
            throw new BizException("未找到包：" + barcode.trim() + "。请扫描包标签上的包条码");
        }
        support.requireOrg(inst.getOrgId());
        if (!"received".equals(inst.getStatus())) {
            throw new BizException("仅已签收进入科室二级库的包可登记: " + barcode);
        }
        if (support.isExpired(inst)) {
            throw new BizException("过期包不得使用登记");
        }
        if ("recalled".equals(inst.getStatus())) {
            throw new BizException("召回包不得使用登记: " + inst.getBarcode());
        }
        requireNotIsolated(inst, "使用登记");
        CssdApplyBill packApply = clinicalApplyOf(inst, new LinkedHashMap<>());
        if (packApply == null || !apply.getId().equals(packApply.getId())) {
            throw new BizException("该包不属于当前使用登记单");
        }
        CssdUseCheckItem existed = useCheckItemMapper.selectOne(new LambdaQueryWrapper<CssdUseCheckItem>()
                .eq(CssdUseCheckItem::getCheckId, chk.getId())
                .eq(CssdUseCheckItem::getInstanceId, inst.getId())
                .last("LIMIT 1"));
        if (existed != null) {
            throw new BizException("该包已登记");
        }
        long line = useCheckItemMapper.selectCount(new LambdaQueryWrapper<CssdUseCheckItem>()
                .eq(CssdUseCheckItem::getCheckId, chk.getId()));
        CssdUseCheckItem ui = new CssdUseCheckItem();
        ui.setId(support.id());
        ui.setCheckId(chk.getId());
        ui.setCheckNo(chk.getCheckNo());
        ui.setLineNo((int) line + 1);
        ui.setInstanceId(inst.getId());
        ui.setBarcode(inst.getBarcode());
        ui.setTemplateId(inst.getTemplateId());
        ui.setTemplateCode(inst.getTemplateCode());
        ui.setTemplateName(inst.getTemplateName());
        ui.setSterilizeDate(inst.getSterilizeDate());
        ui.setExpireDate(inst.getExpireDate());
        ui.setDeviceNo(inst.getDeviceNo());
        ui.setItemQty(1);
        ui.setQtyOk(1);
        ui.setSterOk(1);
        useCheckItemMapper.insert(ui);
        LoginUser user = support.user();
        chk.setScannerId(user.getStaffId());
        chk.setScannerNo(user.getStaffNo());
        chk.setScannerName(user.getStaffName());
        useCheckMapper.updateById(chk);
        return deptUseRegDetail(applyId);
    }

    private CssdPackInstance findUseRegPack(CssdApplyBill apply, String code) {
        CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getBarcode, code)
                .last("LIMIT 1"));
        if (inst != null) {
            return inst;
        }
        List<CssdPackInstance> applyPacks = packsOfClinicalApply(apply.getId());
        List<CssdPackInstance> byCode = applyPacks.stream()
                .filter(p -> code.equalsIgnoreCase(p.getTemplateCode()) || code.equalsIgnoreCase(p.getBarcode()))
                .toList();
        if (byCode.size() == 1) {
            return byCode.get(0);
        }
        if (byCode.size() > 1) {
            throw new BizException("该包编码对应多个包，请扫描包条码");
        }
        List<CssdPackInstance> deptMatches = deptIssuedUsePacks().stream()
                .filter(p -> code.equalsIgnoreCase(p.getTemplateCode()))
                .toList();
        if (deptMatches.size() == 1) {
            return deptMatches.get(0);
        }
        if (deptMatches.size() > 1) {
            throw new BizException("该包编码对应多个包，请扫描包条码");
        }
        return null;
    }

    @Transactional
    public Map<String, Object> confirmUseReg(String applyId, Map<String, Object> body) {
        CssdApplyBill apply = requireClinicalApply(applyId);
        CssdUseCheck chk = ensureRegCheck(apply);
        if ("submitted".equals(chk.getCheckStatus())) {
            throw new BizException("该使用登记已确认使用");
        }
        List<CssdUseCheckItem> items = useCheckItemMapper.selectList(new LambdaQueryWrapper<CssdUseCheckItem>()
                .eq(CssdUseCheckItem::getCheckId, chk.getId())
                .orderByAsc(CssdUseCheckItem::getLineNo));
        if (items.isEmpty()) {
            throw new BizException("请先扫码登记使用包");
        }
        LoginUser user = support.user();
        if (body != null && body.get("remark") != null) {
            chk.setRemark(str(body.get("remark")));
        }
        chk.setCheckerId(user.getStaffId());
        chk.setCheckerNo(user.getStaffNo());
        chk.setCheckerName(user.getStaffName());
        chk.setCheckedAt(support.now());
        int claimed = useCheckMapper.update(null, new LambdaUpdateWrapper<CssdUseCheck>()
                .eq(CssdUseCheck::getId, chk.getId())
                .and(w -> w.isNull(CssdUseCheck::getCheckStatus).or().ne(CssdUseCheck::getCheckStatus, "submitted"))
                .set(CssdUseCheck::getRemark, chk.getRemark())
                .set(CssdUseCheck::getCheckerId, user.getStaffId())
                .set(CssdUseCheck::getCheckerNo, user.getStaffNo())
                .set(CssdUseCheck::getCheckerName, user.getStaffName())
                .set(CssdUseCheck::getCheckedAt, support.now())
                .set(CssdUseCheck::getCheckStatus, "submitted"));
        if (claimed != 1) {
            throw new BizException("该使用登记已确认使用");
        }
        chk.setCheckerId(user.getStaffId());
        chk.setCheckerNo(user.getStaffNo());
        chk.setCheckerName(user.getStaffName());
        chk.setCheckedAt(support.now());
        chk.setCheckStatus("submitted");
        for (CssdUseCheckItem item : items) {
            CssdPackInstance inst = item.getInstanceId() == null ? null : instanceMapper.selectById(item.getInstanceId());
            if (inst == null) {
                throw new BizException("包不存在");
            }
            support.requireOrg(inst.getOrgId());
            if (!"received".equals(inst.getStatus())) {
                throw new BizException("包状态已变化，无法确认使用: " + inst.getBarcode());
            }
            if (support.isExpired(inst)) {
                throw new BizException("过期包不得确认使用: " + inst.getBarcode());
            }
            requireNotIsolated(inst, "确认使用");
            int updated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .eq(CssdPackInstance::getStatus, "received")
                    .and(w -> w.isNull(CssdPackInstance::getIsolateFlag).or().ne(CssdPackInstance::getIsolateFlag, 1))
                    .set(CssdPackInstance::getStatus, "used")
                    .set(CssdPackInstance::getPatientNo, chk.getPatientNo())
                    .set(CssdPackInstance::getPatientName, chk.getPatientName())
                    .set(CssdPackInstance::getBedNo, chk.getBedNo())
                    .set(CssdPackInstance::getSurgeryName, chk.getSurgeryName())
                    .set(CssdPackInstance::getSurgeryCode, firstText(chk.getSurgeryRoom(), chk.getSurgeryCode())));
            if (updated != 1) {
                throw new BizException("包状态已变化，无法确认使用: " + inst.getBarcode());
            }
        }
        return deptUseRegDetail(applyId);
    }

    @Transactional
    public Map<String, Object> cancelUseReg(String applyId) {
        CssdApplyBill apply = requireClinicalApply(applyId);
        CssdUseCheck chk = findRegCheck(apply.getId());
        if (chk == null) {
            throw new BizException("使用登记不存在");
        }
        support.requireOrg(chk.getOrgId());
        List<CssdUseCheckItem> items = useCheckItemMapper.selectList(new LambdaQueryWrapper<CssdUseCheckItem>()
                .eq(CssdUseCheckItem::getCheckId, chk.getId()));
        String fromStatus = chk.getCheckStatus();
        int claimed = useCheckMapper.update(null, new LambdaUpdateWrapper<CssdUseCheck>()
                .eq(CssdUseCheck::getId, chk.getId())
                .eq(fromStatus != null, CssdUseCheck::getCheckStatus, fromStatus)
                .isNull(fromStatus == null, CssdUseCheck::getCheckStatus)
                .set(CssdUseCheck::getCheckStatus, "draft")
                .set(CssdUseCheck::getCheckedAt, null)
                .set(CssdUseCheck::getCheckerId, null)
                .set(CssdUseCheck::getCheckerNo, null)
                .set(CssdUseCheck::getCheckerName, null)
                .set(CssdUseCheck::getScannerId, null)
                .set(CssdUseCheck::getScannerNo, null)
                .set(CssdUseCheck::getScannerName, null));
        if (claimed != 1) {
            throw new BizException("使用登记状态已变化，不能取消");
        }
        if ("submitted".equals(fromStatus)) {
            for (CssdUseCheckItem item : items) {
                CssdPackInstance inst = item.getInstanceId() == null ? null : instanceMapper.selectById(item.getInstanceId());
                if (inst == null) {
                    continue;
                }
                support.requireOrg(inst.getOrgId());
                if (List.of("used", "pre_checked").contains(inst.getStatus())) {
                    int reverted = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                            .eq(CssdPackInstance::getId, inst.getId())
                            .eq(CssdPackInstance::getStatus, inst.getStatus())
                            .set(CssdPackInstance::getStatus, "received"));
                    if (reverted != 1) {
                        throw new BizException("包状态已变化，不能取消使用: " + inst.getBarcode());
                    }
                }
            }
        }
        for (CssdUseCheckItem item : items) {
            useCheckItemMapper.deleteById(item.getId());
        }
        return deptUseRegDetail(applyId);
    }

    private List<CssdPackInstance> deptIssuedUsePacks() {
        QueryWrapper<CssdPackInstance> w = new QueryWrapper<CssdPackInstance>()
                .in("status", "received", "pre_checked", "used")
                .isNotNull("loc_dept_id")
                .ne("loc_dept_id", "")
                .orderByDesc("updated_at");
        support.applyListFilter(w);
        return instanceMapper.selectList(w);
    }

    private CssdApplyBill requireClinicalApply(String applyId) {
        CssdApplyBill apply = applyBillMapper.selectById(applyId);
        if (apply == null) {
            throw new BizException(404, "使用登记不存在");
        }
        support.requireOrg(apply.getOrgId());
        if (apply.getSourceApplyId() != null && !apply.getSourceApplyId().isBlank()) {
            CssdApplyBill source = applyBillMapper.selectById(apply.getSourceApplyId());
            if (source != null) {
                support.requireOrg(source.getOrgId());
                return source;
            }
        }
        return apply;
    }

    private CssdApplyBill clinicalApplyOf(CssdPackInstance inst, Map<String, CssdApplyBill> applyMap) {
        if (inst == null || inst.getApplyBillId() == null || inst.getApplyBillId().isBlank()) {
            return null;
        }
        CssdApplyBill apply = applyMap.computeIfAbsent(inst.getApplyBillId(), applyBillMapper::selectById);
        if (apply == null) {
            return null;
        }
        if (apply.getSourceApplyId() != null && !apply.getSourceApplyId().isBlank()) {
            CssdApplyBill source = applyMap.computeIfAbsent(apply.getSourceApplyId(), applyBillMapper::selectById);
            if (source != null) {
                return source;
            }
        }
        return apply;
    }

    private List<CssdPackInstance> packsOfClinicalApply(String applyId) {
        List<CssdPackInstance> rows = new ArrayList<>();
        Map<String, CssdApplyBill> applyMap = new LinkedHashMap<>();
        for (CssdPackInstance inst : deptIssuedUsePacks()) {
            CssdApplyBill clinical = clinicalApplyOf(inst, applyMap);
            if (clinical != null && applyId.equals(clinical.getId())) {
                rows.add(inst);
            }
        }
        return rows;
    }

    private CssdUseCheck findRegCheck(String applyId) {
        return useCheckMapper.selectOne(new LambdaQueryWrapper<CssdUseCheck>()
                .eq(CssdUseCheck::getApplyBillId, applyId)
                .eq(CssdUseCheck::getCheckKind, "reg")
                .orderByDesc(CssdUseCheck::getCreatedAt)
                .last("LIMIT 1"));
    }

    private CssdUseCheck ensureRegCheck(CssdApplyBill apply) {
        CssdUseCheck chk = findRegCheck(apply.getId());
        if (chk != null) {
            support.requireOrg(chk.getOrgId());
            return chk;
        }
        chk = new CssdUseCheck();
        chk.setId(support.id());
        String orgId = support.writeOrgId(apply.getOrgId());
        chk.setOrgId(orgId);
        chk.setOrgCode(support.orgCodeOf(orgId));
        chk.setCheckNo(support.billNo("SY"));
        chk.setCheckKind("reg");
        chk.setCheckStatus("draft");
        chk.setApplyBillId(apply.getId());
        chk.setApplyBillNo(apply.getBillNo());
        chk.setDeptId(apply.getDeptId());
        chk.setDeptCode(apply.getDeptCode());
        chk.setDeptName(apply.getDeptName());
        chk.setCampusId(apply.getCampusId());
        chk.setCampusCode(apply.getCampusCode());
        chk.setCampusName(apply.getCampusName());
        chk.setPatientNo(apply.getPatientNo());
        chk.setPatientName(apply.getPatientName());
        chk.setBedNo(apply.getBedNo());
        chk.setSurgeryCode(apply.getSurgeryCode());
        chk.setSurgeryName(apply.getSurgeryName());
        chk.setSurgeryDate(apply.getSurgeryDate());
        chk.setSurgeryRoom(apply.getSurgeryCode());
        chk.setHisPatientId(apply.getHisPatientId());
        chk.setHisEncounterId(apply.getHisEncounterId());
        chk.setDualCheckFlag(0);
        useCheckMapper.insert(chk);
        return chk;
    }

    private void fillDemoPatientIfMissing(CssdApplyBill apply, CssdUseCheck chk) {
        if (!hisMock || apply == null) {
            return;
        }
        boolean applyHasPatient = apply.getPatientName() != null && !apply.getPatientName().isBlank();
        boolean chkHasPatient = chk != null && chk.getPatientName() != null && !chk.getPatientName().isBlank();
        if (applyHasPatient && chkHasPatient) {
            fillBlankSurgeryExtras(apply, chk);
            return;
        }
        if (!applyHasPatient && chkHasPatient) {
            copyCheckPatientToApply(apply, chk);
            fillBlankSurgeryExtras(apply, chk);
            return;
        }
        DemoPatient demo = demoPatientOf(apply);
        if (!applyHasPatient) {
            apply.setPatientName(demo.patientName);
            apply.setPatientNo(firstText(apply.getPatientNo(), demo.patientNo));
            apply.setBedNo(firstText(apply.getBedNo(), demo.bedNo));
            apply.setSurgeryName(firstText(apply.getSurgeryName(), demo.surgeryName));
            apply.setSurgeryCode(firstText(apply.getSurgeryCode(), demo.sessionNo));
            if (apply.getSurgeryDate() == null) {
                apply.setSurgeryDate(demo.surgeryDate);
            }
            apply.setHisPatientId(firstText(apply.getHisPatientId(), demo.hisPatientId));
            apply.setHisEncounterId(firstText(apply.getHisEncounterId(), demo.hisEncounterId));
            applyBillMapper.updateById(apply);
        }
        if (chk != null && !chkHasPatient) {
            chk.setPatientName(firstText(chk.getPatientName(), apply.getPatientName(), demo.patientName));
            chk.setPatientNo(firstText(chk.getPatientNo(), apply.getPatientNo(), demo.patientNo));
            chk.setBedNo(firstText(chk.getBedNo(), apply.getBedNo(), demo.bedNo));
            chk.setSurgeryName(firstText(chk.getSurgeryName(), apply.getSurgeryName(), demo.surgeryName));
            chk.setSurgeryCode(firstText(chk.getSurgeryCode(), apply.getSurgeryCode(), demo.sessionNo));
            if (chk.getSurgeryRoom() == null || chk.getSurgeryRoom().isBlank()
                    || chk.getSurgeryRoom().equals(chk.getSurgeryCode())) {
                chk.setSurgeryRoom(demo.surgeryRoom);
            }
            if (chk.getSurgeryDate() == null) {
                chk.setSurgeryDate(apply.getSurgeryDate() != null ? apply.getSurgeryDate() : demo.surgeryDate);
            }
            chk.setSurgeonName(firstText(chk.getSurgeonName(), demo.surgeonName));
            chk.setCirculatingNurse(firstText(chk.getCirculatingNurse(), demo.circulateNurse));
            chk.setAnesthetistName(firstText(chk.getAnesthetistName(), demo.anesthetistName));
            chk.setHisPatientId(firstText(chk.getHisPatientId(), apply.getHisPatientId(), demo.hisPatientId));
            chk.setHisEncounterId(firstText(chk.getHisEncounterId(), apply.getHisEncounterId(), demo.hisEncounterId));
            useCheckMapper.updateById(chk);
        }
    }

    private void copyCheckPatientToApply(CssdApplyBill apply, CssdUseCheck chk) {
        apply.setPatientName(chk.getPatientName());
        apply.setPatientNo(firstText(apply.getPatientNo(), chk.getPatientNo()));
        apply.setBedNo(firstText(apply.getBedNo(), chk.getBedNo()));
        apply.setSurgeryName(firstText(apply.getSurgeryName(), chk.getSurgeryName()));
        apply.setSurgeryCode(firstText(apply.getSurgeryCode(), chk.getSurgeryCode()));
        if (apply.getSurgeryDate() == null) {
            apply.setSurgeryDate(chk.getSurgeryDate());
        }
        applyBillMapper.updateById(apply);
    }

    private void fillBlankSurgeryExtras(CssdApplyBill apply, CssdUseCheck chk) {
        if (chk == null) {
            return;
        }
        DemoPatient demo = demoPatientOf(apply);
        boolean dirty = false;
        if (chk.getPatientNo() == null || chk.getPatientNo().isBlank()) {
            chk.setPatientNo(firstText(apply.getPatientNo(), demo.patientNo));
            dirty = true;
        }
        if (chk.getBedNo() == null || chk.getBedNo().isBlank()) {
            chk.setBedNo(firstText(apply.getBedNo(), demo.bedNo));
            dirty = true;
        }
        if (chk.getSurgeryName() == null || chk.getSurgeryName().isBlank()) {
            chk.setSurgeryName(firstText(apply.getSurgeryName(), demo.surgeryName));
            dirty = true;
        }
        if (chk.getSurgeryCode() == null || chk.getSurgeryCode().isBlank()) {
            chk.setSurgeryCode(firstText(apply.getSurgeryCode(), demo.sessionNo));
            dirty = true;
        }
        if (chk.getSurgeryRoom() == null || chk.getSurgeryRoom().isBlank()
                || chk.getSurgeryRoom().equals(chk.getSurgeryCode())) {
            chk.setSurgeryRoom(demo.surgeryRoom);
            dirty = true;
        }
        if (chk.getSurgeryDate() == null) {
            chk.setSurgeryDate(apply.getSurgeryDate() != null ? apply.getSurgeryDate() : demo.surgeryDate);
            dirty = true;
        }
        if (chk.getSurgeonName() == null || chk.getSurgeonName().isBlank()) {
            chk.setSurgeonName(demo.surgeonName);
            dirty = true;
        }
        if (chk.getCirculatingNurse() == null || chk.getCirculatingNurse().isBlank()) {
            chk.setCirculatingNurse(demo.circulateNurse);
            dirty = true;
        }
        if (chk.getAnesthetistName() == null || chk.getAnesthetistName().isBlank()) {
            chk.setAnesthetistName(demo.anesthetistName);
            dirty = true;
        }
        if (dirty) {
            useCheckMapper.updateById(chk);
        }
    }

    private void pinDemoPatient(CssdApplyBill apply, CssdUseCheck chk) {
        if (!hisMock || apply == null || chk == null) {
            return;
        }
        if (!"SY202612280004".equals(chk.getCheckNo())) {
            return;
        }
        DemoPatient demo = DEMO_PATIENTS[1];
        apply.setPatientName(demo.patientName);
        apply.setPatientNo(demo.patientNo);
        apply.setBedNo(demo.bedNo);
        apply.setSurgeryName(demo.surgeryName);
        apply.setSurgeryCode(demo.sessionNo);
        apply.setSurgeryDate(demo.surgeryDate);
        apply.setHisPatientId(demo.hisPatientId);
        apply.setHisEncounterId(demo.hisEncounterId);
        applyBillMapper.updateById(apply);
        chk.setPatientName(demo.patientName);
        chk.setPatientNo(demo.patientNo);
        chk.setBedNo(demo.bedNo);
        chk.setSurgeryName(demo.surgeryName);
        chk.setSurgeryCode(demo.sessionNo);
        chk.setSurgeryRoom(demo.surgeryRoom);
        chk.setSurgeryDate(demo.surgeryDate);
        chk.setSurgeonName(demo.surgeonName);
        chk.setCirculatingNurse(demo.circulateNurse);
        chk.setAnesthetistName(demo.anesthetistName);
        chk.setHisPatientId(demo.hisPatientId);
        chk.setHisEncounterId(demo.hisEncounterId);
        useCheckMapper.updateById(chk);
    }

    private DemoPatient demoPatientOf(CssdApplyBill apply) {
        DemoPatient[] all = DEMO_PATIENTS;
        String key = firstText(apply == null ? null : apply.getBillNo(), apply == null ? null : apply.getId(), "1");
        int n = 0;
        int mul = 1;
        boolean digit = false;
        for (int i = key.length() - 1; i >= 0; i--) {
            char c = key.charAt(i);
            if (c < '0' || c > '9') {
                break;
            }
            digit = true;
            n += (c - '0') * mul;
            mul *= 10;
            if (mul > 100000) {
                break;
            }
        }
        int idx = digit ? Math.floorMod(Math.max(n, 1) - 1, all.length) : Math.floorMod(key.hashCode(), all.length);
        return all[idx];
    }

    private static final DemoPatient[] DEMO_PATIENTS = {
            new DemoPatient("P20001", "E20261228001", "ZY20261201", "张伟", "03-12", "腹腔镜胆囊切除术", "1", "1号手术间", "周医师", "刘护士", "陈麻醉"),
            new DemoPatient("P20002", "E20261228002", "ZY20261202", "李娜", "05-08", "阑尾切除术", "2", "2号手术间", "吴医师", "王护士", "赵麻醉"),
            new DemoPatient("P20003", "E20261228003", "ZY20261203", "王强", "08-03", "疝修补术", "3", "1号手术间", "周医师", "刘护士", "陈麻醉"),
            new DemoPatient("P20004", "E20261228004", "ZY20261204", "赵敏", "11-02", "剖宫产术", "4", "3号手术间", "孙医师", "周护士", "钱麻醉"),
            new DemoPatient("P20005", "E20261228005", "ZY20261205", "刘洋", "06-15", "骨折内固定术", "5", "2号手术间", "吴医师", "王护士", "赵麻醉"),
            new DemoPatient("P20006", "E20261228006", "ZY20261206", "陈静", "09-06", "子宫肌瘤剔除术", "6", "3号手术间", "孙医师", "周护士", "钱麻醉")
    };

    private static final class DemoPatient {
        private final String hisPatientId;
        private final String hisEncounterId;
        private final String patientNo;
        private final String patientName;
        private final String bedNo;
        private final String surgeryName;
        private final String sessionNo;
        private final String surgeryRoom;
        private final String surgeonName;
        private final String circulateNurse;
        private final String anesthetistName;
        private final LocalDate surgeryDate = LocalDate.of(2026, 12, 28);

        private DemoPatient(String hisPatientId, String hisEncounterId, String patientNo, String patientName,
                            String bedNo, String surgeryName, String sessionNo, String surgeryRoom,
                            String surgeonName, String circulateNurse, String anesthetistName) {
            this.hisPatientId = hisPatientId;
            this.hisEncounterId = hisEncounterId;
            this.patientNo = patientNo;
            this.patientName = patientName;
            this.bedNo = bedNo;
            this.surgeryName = surgeryName;
            this.sessionNo = sessionNo;
            this.surgeryRoom = surgeryRoom;
            this.surgeonName = surgeonName;
            this.circulateNurse = circulateNurse;
            this.anesthetistName = anesthetistName;
        }
    }

    private Map<String, Object> useRegHeader(CssdApplyBill apply, CssdUseCheck chk, List<CssdPackInstance> packs) {
        boolean used = chk != null && "submitted".equals(chk.getCheckStatus());
        if (!used && packs != null && !packs.isEmpty()) {
            used = packs.stream().allMatch(p -> List.of("used", "pre_checked").contains(p.getStatus()));
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", apply.getId());
        row.put("useBillNo", chk == null ? apply.getBillNo() : chk.getCheckNo());
        row.put("applyBillNo", apply.getBillNo());
        row.put("deptId", apply.getDeptId());
        row.put("deptName", apply.getDeptName());
        row.put("patientName", firstText(chk == null ? null : chk.getPatientName(), apply.getPatientName()));
        row.put("patientNo", firstText(chk == null ? null : chk.getPatientNo(), apply.getPatientNo()));
        row.put("medicalRecordNo", firstText(chk == null ? null : chk.getHisEncounterId(), apply.getHisEncounterId(),
                chk == null ? null : chk.getPatientNo(), apply.getPatientNo()));
        row.put("bedNo", firstText(chk == null ? null : chk.getBedNo(), apply.getBedNo()));
        row.put("surgeryName", firstText(chk == null ? null : chk.getSurgeryName(), apply.getSurgeryName()));
        row.put("sessionNo", firstText(chk == null ? null : chk.getSurgeryCode(), apply.getSurgeryCode()));
        row.put("surgeryRoom", firstText(chk == null ? null : chk.getSurgeryRoom(), apply.getSurgeryCode()));
        row.put("surgeryDate", chk != null && chk.getSurgeryDate() != null ? chk.getSurgeryDate() : apply.getSurgeryDate());
        row.put("surgeonName", chk == null ? "" : chk.getSurgeonName());
        row.put("circulateNurse", chk == null ? firstText(apply.getApplicantName()) : firstText(chk.getCirculatingNurse(), apply.getApplicantName()));
        row.put("anesthetistName", chk == null ? "" : chk.getAnesthetistName());
        row.put("scannerName", firstText(chk == null ? null : chk.getScannerName(),
                used && chk != null ? chk.getCheckerName() : null));
        row.put("confirmerName", used && chk != null ? firstText(chk.getCheckerName()) : "");
        row.put("checkerName", chk == null ? "" : chk.getCheckerName());
        row.put("useTime", chk == null ? null : chk.getCheckedAt());
        row.put("remark", chk == null ? "" : chk.getRemark());
        row.put("status", used ? "used" : "pending");
        row.put("statusLabel", used ? "已使用" : "待使用");
        return row;
    }

    private List<Map<String, Object>> useRegPackRows(CssdUseCheck chk, List<CssdPackInstance> packs) {
        Map<String, CssdPackInstance> packMap = new LinkedHashMap<>();
        for (CssdPackInstance inst : packs) {
            packMap.put(inst.getId(), inst);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        if (chk == null) {
            return rows;
        }
        List<CssdUseCheckItem> items = useCheckItemMapper.selectList(new LambdaQueryWrapper<CssdUseCheckItem>()
                .eq(CssdUseCheckItem::getCheckId, chk.getId())
                .orderByAsc(CssdUseCheckItem::getLineNo));
        for (CssdUseCheckItem item : items) {
            CssdPackInstance inst = item.getInstanceId() == null ? null : packMap.get(item.getInstanceId());
            if (inst == null && item.getInstanceId() != null) {
                inst = instanceMapper.selectById(item.getInstanceId());
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", item.getId());
            row.put("barcode", item.getBarcode());
            row.put("templateName", item.getTemplateName());
            row.put("templateCode", item.getTemplateCode());
            row.put("sterBatch", inst == null ? item.getDeviceNo() : firstText(inst.getSterLoadNo(), inst.getDeviceNo(), item.getDeviceNo()));
            row.put("expireDate", item.getExpireDate());
            row.put("qty", item.getItemQty() == null ? 1 : item.getItemQty());
            row.put("isImplant", inst == null ? 0 : inst.getIsImplant());
            row.put("location", inst == null ? "" : inst.getLocDeptName());
            String useStatus = "待确认";
            if (inst != null && List.of("used", "pre_checked").contains(inst.getStatus())) {
                useStatus = "已使用";
            } else if (inst != null && Integer.valueOf(1).equals(inst.getIsImplant())) {
                useStatus = "待核对";
            }
            row.put("useStatus", useStatus);
            row.put("expired", inst != null && support.isExpired(inst));
            rows.add(row);
        }
        return rows;
    }

    private String firstInstanceOrgId(List<String> barcodes) {
        if (barcodes == null || barcodes.isEmpty()) return null;
        CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getBarcode, barcodes.get(0))
                .last("limit 1"));
        if (inst == null) return null;
        support.requireOrg(inst.getOrgId());
        return inst.getOrgId();
    }

    private boolean isTest(String cat) {
        return cat != null && cat.startsWith("test_");
    }

    private void requireNotIsolated(CssdPackInstance inst, String action) {
        if (Integer.valueOf(1).equals(inst.getIsolateFlag())) {
            throw new BizException("隔离包不得" + action + ": " + inst.getBarcode());
        }
    }

    private int nvlQty(Integer qty) {
        return qty == null ? 0 : qty;
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }
}
