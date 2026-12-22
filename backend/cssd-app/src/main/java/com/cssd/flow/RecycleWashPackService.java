package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdBasket;
import com.cssd.infra.entity.CssdDept;
import com.cssd.infra.entity.CssdDevice;
import com.cssd.infra.entity.CssdDeviceProgram;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPackInstanceItem;
import com.cssd.infra.entity.CssdPackTemplate;
import com.cssd.infra.entity.CssdPackTemplateItem;
import com.cssd.infra.entity.CssdRecycleBill;
import com.cssd.infra.entity.CssdRecycleItem;
import com.cssd.infra.entity.CssdStaff;
import com.cssd.infra.entity.CssdWashBatch;
import com.cssd.infra.entity.CssdWashItem;
import com.cssd.infra.mapper.CssdBasketMapper;
import com.cssd.infra.mapper.CssdDeviceMapper;
import com.cssd.infra.mapper.CssdDeviceProgramMapper;
import com.cssd.infra.mapper.CssdPackInstanceItemMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackTemplateItemMapper;
import com.cssd.infra.mapper.CssdPackTemplateMapper;
import com.cssd.infra.mapper.CssdRecycleBillMapper;
import com.cssd.infra.mapper.CssdRecycleItemMapper;
import com.cssd.infra.mapper.CssdStaffMapper;
import com.cssd.infra.mapper.CssdWashBatchMapper;
import com.cssd.infra.mapper.CssdWashItemMapper;
import com.cssd.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

@Service
public class RecycleWashPackService {
    private final FlowSupport support;
    private final CssdRecycleBillMapper recycleBillMapper;
    private final CssdRecycleItemMapper recycleItemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdPackInstanceItemMapper instanceItemMapper;
    private final CssdPackTemplateMapper templateMapper;
    private final CssdPackTemplateItemMapper templateItemMapper;
    private final CssdBasketMapper basketMapper;
    private final CssdWashBatchMapper washBatchMapper;
    private final CssdWashItemMapper washItemMapper;
    private final CssdDeviceMapper deviceMapper;
    private final CssdDeviceProgramMapper programMapper;
    private final CssdStaffMapper staffMapper;

    public RecycleWashPackService(FlowSupport support, CssdRecycleBillMapper recycleBillMapper,
                                  CssdRecycleItemMapper recycleItemMapper, CssdPackInstanceMapper instanceMapper,
                                  CssdPackInstanceItemMapper instanceItemMapper, CssdPackTemplateMapper templateMapper,
                                  CssdPackTemplateItemMapper templateItemMapper, CssdBasketMapper basketMapper,
                                  CssdWashBatchMapper washBatchMapper, CssdWashItemMapper washItemMapper,
                                  CssdDeviceMapper deviceMapper, CssdDeviceProgramMapper programMapper,
                                  CssdStaffMapper staffMapper) {
        this.support = support;
        this.recycleBillMapper = recycleBillMapper;
        this.recycleItemMapper = recycleItemMapper;
        this.instanceMapper = instanceMapper;
        this.instanceItemMapper = instanceItemMapper;
        this.templateMapper = templateMapper;
        this.templateItemMapper = templateItemMapper;
        this.basketMapper = basketMapper;
        this.washBatchMapper = washBatchMapper;
        this.washItemMapper = washItemMapper;
        this.deviceMapper = deviceMapper;
        this.programMapper = programMapper;
        this.staffMapper = staffMapper;
    }

    public String nextRecycleBillNo() {
        return support.recycleBillNo();
    }

    public String nextWashBillNo() {
        return support.billNo("QX");
    }

    @Transactional
    public CssdRecycleBill alignRecycleBillNo(Map<String, Object> body) {
        String id = str(body.get("id"));
        String billNo = str(body.get("billNo"));
        String fromBillNo = str(body.get("fromBillNo"));
        if (billNo == null || billNo.isBlank()) {
            throw new BizException("目标单号不能为空");
        }
        billNo = billNo.trim();
        CssdRecycleBill bill = null;
        if (id != null && !id.isBlank()) {
            bill = recycleBillMapper.selectById(id.trim());
        }
        if (bill == null && fromBillNo != null && !fromBillNo.isBlank()) {
            bill = recycleBillMapper.selectOne(new LambdaQueryWrapper<CssdRecycleBill>()
                    .eq(CssdRecycleBill::getBillNo, fromBillNo.trim())
                    .last("limit 1"));
        }
        if (bill == null) {
            throw new BizException("回收单不存在");
        }
        support.requireOrg(bill.getOrgId());
        if (billNo.equals(bill.getBillNo())) {
            return bill;
        }
        Long exists = recycleBillMapper.selectCount(new LambdaQueryWrapper<CssdRecycleBill>()
                .eq(CssdRecycleBill::getBillNo, billNo)
                .ne(CssdRecycleBill::getId, bill.getId()));
        if (exists != null && exists > 0) {
            throw new BizException("回收单号已存在: " + billNo);
        }
        String oldNo = bill.getBillNo();
        bill.setBillNo(billNo);
        recycleBillMapper.updateById(bill);
        List<CssdRecycleItem> lines = recycleItemMapper.selectList(new LambdaQueryWrapper<CssdRecycleItem>()
                .eq(CssdRecycleItem::getBillId, bill.getId()));
        for (CssdRecycleItem line : lines) {
            line.setBillNo(billNo);
            recycleItemMapper.updateById(line);
        }
        if (oldNo != null && !oldNo.equals(billNo)) {
            // no-op: keep for clarity
        }
        return bill;
    }

    @Transactional
    public CssdRecycleBill submitRecycle(Map<String, Object> body) {
        LoginUser user = support.user();
        String deptId = str(body.get("deptId"));
        CssdDept dept = support.dept(deptId);
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
        if (items == null || items.isEmpty()) {
            throw new BizException("回收明细不能为空");
        }

        // 优先使用前端传入的单号（与常规回收页一致），避免两边各生成一套
        String clientBillNo = str(body.get("billNo"));
        CssdRecycleBill existing = null;
        if (clientBillNo != null && !clientBillNo.isBlank()) {
            existing = recycleBillMapper.selectOne(new LambdaQueryWrapper<CssdRecycleBill>()
                    .eq(CssdRecycleBill::getBillNo, clientBillNo.trim())
                    .last("limit 1"));
        }

        CssdRecycleBill bill;
        String orgId = support.writeOrgId(support.resolveDeptOrgId(dept.getCampusId()));
        String orgCode = support.orgCodeOf(orgId);
        if (existing != null) {
            support.requireOrg(existing.getOrgId());
            String st = existing.getBillStatus() == null ? "" : existing.getBillStatus().trim();
            if ("approved".equalsIgnoreCase(st) || "已审核".equals(st)) {
                throw new BizException("回收单已审核，不能重复提交: " + existing.getBillNo());
            }
            // 未审核单据允许改单后按原单号重新提交：更新主表并替换明细
            bill = existing;
            bill.setOrgId(orgId);
            bill.setOrgCode(orgCode);
            bill.setBillStatus("submitted");
            bill.setDeptId(dept.getId());
            bill.setDeptCode(dept.getDeptCode());
            bill.setDeptName(dept.getDeptName());
            bill.setRecycAt(support.now());
            bill.setRecycStaffId(user.getStaffId());
            bill.setRecycStaffNo(user.getStaffNo());
            bill.setRecycStaffName(user.getStaffName());
            bill.setSourceKind("web");
            bill.setRemark(str(body.get("remark")));
            fillRecycleParties(bill, body);
            recycleBillMapper.updateById(bill);
            recycleItemMapper.delete(new LambdaQueryWrapper<CssdRecycleItem>()
                    .eq(CssdRecycleItem::getBillId, bill.getId()));
        } else {
            bill = new CssdRecycleBill();
            bill.setId(support.id());
            bill.setOrgId(orgId);
            bill.setOrgCode(orgCode);
            if (clientBillNo != null && !clientBillNo.isBlank()) {
                bill.setBillNo(clientBillNo.trim());
            } else {
                bill.setBillNo(nextRecycleBillNo());
            }
            bill.setBillStatus("submitted");
            bill.setDeptId(dept.getId());
            bill.setDeptCode(dept.getDeptCode());
            bill.setDeptName(dept.getDeptName());
            bill.setRecycAt(support.now());
            bill.setRecycStaffId(user.getStaffId());
            bill.setRecycStaffNo(user.getStaffNo());
            bill.setRecycStaffName(user.getStaffName());
            bill.setSourceKind("web");
            bill.setRemark(str(body.get("remark")));
            fillRecycleParties(bill, body);
            recycleBillMapper.insert(bill);
        }

        int line = 1;
        for (Map<String, Object> it : items) {
            CssdRecycleItem row = new CssdRecycleItem();
            row.setId(support.id());
            row.setOrgId(bill.getOrgId());
            row.setOrgCode(bill.getOrgCode());
            row.setBillId(bill.getId());
            row.setBillNo(bill.getBillNo());
            row.setLineNo(line++);
            String barcode = str(it.get("barcode"));
            if (barcode != null && !barcode.isBlank()) {
                CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                        .eq(CssdPackInstance::getBarcode, barcode));
                if (inst == null) {
                    throw new BizException("条码不存在: " + barcode);
                }
                support.requireOrg(inst.getOrgId());
                row.setInstanceId(inst.getId());
                row.setBarcode(inst.getBarcode());
                row.setTemplateId(inst.getTemplateId());
                row.setTemplateCode(inst.getTemplateCode());
                row.setTemplateName(inst.getTemplateName());
                inst.setStatus("recycled");
                instanceMapper.updateById(inst);
            } else {
                CssdPackTemplate tpl = templateMapper.selectById(str(it.get("templateId")));
                if (tpl == null) {
                    throw new BizException("无码入洗必须选择包模板");
                }
                support.requireOrg(tpl.getOrgId());
                row.setTemplateId(tpl.getId());
                row.setTemplateCode(tpl.getTemplateCode());
                row.setTemplateName(tpl.getTemplateName());
            }
            row.setQty(num(it.get("qty"), 1));
            row.setPackedQty(0);
            row.setUrgentFlag(num(it.get("urgentFlag"), 0));
            row.setContaminationFlag(num(it.get("contaminationFlag"), 0));
            row.setInfectionType(str(it.get("infectionType")));
            String basketId = str(it.get("basketId"));
            if (basketId != null) {
                CssdBasket basket = basketMapper.selectById(basketId);
                if (basket != null) {
                    row.setBasketId(basket.getId());
                    row.setBasketCode(basket.getBasketCode());
                    row.setBasketName(basket.getBasketName());
                    basket.setBasketStatus("pending_wash");
                    basketMapper.updateById(basket);
                }
            }
            recycleItemMapper.insert(row);
        }
        return bill;
    }

    @Transactional
    public CssdWashBatch saveWash(Map<String, Object> body) {
        LoginUser user = support.user();
        CssdWashBatch batch = new CssdWashBatch();
        batch.setId(support.id());
        String fallbackOrg = null;
        String batchNo = str(body.get("batchNo"));
        if (batchNo == null || batchNo.isBlank()) {
            batchNo = support.billNo("QX");
        } else {
            batchNo = batchNo.trim();
            Long dup = washBatchMapper.selectCount(new LambdaQueryWrapper<CssdWashBatch>()
                    .eq(CssdWashBatch::getBatchNo, batchNo));
            if (dup != null && dup > 0) {
                throw new BizException("清洗单号已存在：" + batchNo);
            }
        }
        batch.setBatchNo(batchNo);
        batch.setWashMode(str(body.getOrDefault("washMode", "machine")));
        batch.setTemplateWashMode(str(body.get("templateWashMode")));
        batch.setModeOverridden(num(body.get("modeOverridden"), 0));
        batch.setOverrideReason(str(body.get("overrideReason")));
        if (Integer.valueOf(1).equals(batch.getModeOverridden())
                && (batch.getOverrideReason() == null || batch.getOverrideReason().isBlank())) {
            throw new BizException("覆盖清洗方式必须填写原因");
        }
        batch.setBatchStatus("draft");
        String deviceId = str(body.get("deviceId"));
        if (deviceId != null) {
            CssdDevice d = deviceMapper.selectById(deviceId);
            if (d != null) {
                support.requireOrg(d.getOrgId());
                fallbackOrg = d.getOrgId();
                batch.setDeviceId(d.getId());
                batch.setDeviceCode(d.getDeviceCode());
                batch.setDeviceName(d.getDeviceName());
                batch.setDeviceNo(d.getDeviceNo());
            }
        }
        String programId = str(body.get("programId"));
        if (programId != null) {
            CssdDeviceProgram p = programMapper.selectById(programId);
            if (p != null) {
                batch.setProgramId(p.getId());
                batch.setProgramCode(p.getProgramCode());
                batch.setProgramName(p.getProgramName());
            }
        }
        fillWashStaff(batch, str(body.get("operatorId")), true, user);
        String checkerId = str(body.get("checkerId"));
        if (checkerId != null && !checkerId.isBlank()) {
            fillWashStaff(batch, checkerId, false, user);
        }
        String checkResult = str(body.get("checkResult"));
        if (checkResult != null && !checkResult.isBlank()) {
            batch.setCheckResult(checkResult);
            batch.setCheckedAt(support.now());
        }
        batch.setRemark(str(body.get("remark")));
        OffsetDateTime startedAt = parseDateTime(str(body.get("startTime")));
        OffsetDateTime finishedAt = parseDateTime(str(body.get("endTime")));
        if (startedAt != null) {
            batch.setStartedAt(startedAt);
        }
        if (finishedAt != null) {
            batch.setFinishedAt(finishedAt);
        }
        String orgId = support.writeOrgId(fallbackOrg);
        batch.setOrgId(orgId);
        batch.setOrgCode(support.orgCodeOf(orgId));
        washBatchMapper.insert(batch);
        List<String> recycleItemIds = (List<String>) body.get("recycleItemIds");
        if (recycleItemIds == null || recycleItemIds.isEmpty()) {
            throw new BizException("请选择入洗回收明细");
        }
        int line = 1;
        for (String rid : recycleItemIds) {
            CssdRecycleItem ri = recycleItemMapper.selectById(rid);
            if (ri == null) {
                throw new BizException("回收明细不存在");
            }
            support.requireOrg(ri.getOrgId());
            if (recycleItemReferenced(rid, null)) {
                throw new BizException("回收单已被引用，不能重复引用：" + (ri.getBillNo() == null ? rid : ri.getBillNo()));
            }
            CssdWashItem wi = new CssdWashItem();
            wi.setId(support.id());
            wi.setOrgId(batch.getOrgId());
            wi.setOrgCode(batch.getOrgCode());
            wi.setBatchId(batch.getId());
            wi.setBatchNo(batch.getBatchNo());
            wi.setLineNo(line++);
            wi.setBasketId(ri.getBasketId());
            wi.setBasketCode(ri.getBasketCode());
            wi.setBasketName(ri.getBasketName());
            wi.setRecycleBillId(ri.getBillId());
            wi.setRecycleBillNo(ri.getBillNo());
            wi.setRecycleItemId(ri.getId());
            wi.setInstanceId(ri.getInstanceId());
            wi.setBarcode(ri.getBarcode());
            wi.setTemplateId(ri.getTemplateId());
            wi.setTemplateCode(ri.getTemplateCode());
            wi.setTemplateName(ri.getTemplateName());
            washItemMapper.insert(wi);
        }
        return batch;
    }

    @Transactional
    public CssdWashBatch updateWash(String id, Map<String, Object> body) {
        CssdWashBatch batch = washBatchMapper.selectById(id);
        if (batch == null || !"draft".equals(batch.getBatchStatus())) {
            throw new BizException("仅草稿批次可修改");
        }
        support.requireOrg(batch.getOrgId());
        LoginUser user = support.user();
        batch.setWashMode(str(body.getOrDefault("washMode", batch.getWashMode() == null ? "machine" : batch.getWashMode())));
        String deviceId = str(body.get("deviceId"));
        if (deviceId != null && !deviceId.isBlank()) {
            CssdDevice d = deviceMapper.selectById(deviceId);
            if (d != null) {
                support.requireOrg(d.getOrgId());
                batch.setDeviceId(d.getId());
                batch.setDeviceCode(d.getDeviceCode());
                batch.setDeviceName(d.getDeviceName());
                batch.setDeviceNo(d.getDeviceNo());
            }
        } else {
            batch.setDeviceId(null);
            batch.setDeviceCode(null);
            batch.setDeviceName(null);
            batch.setDeviceNo(null);
        }
        String programId = str(body.get("programId"));
        if (programId != null && !programId.isBlank()) {
            CssdDeviceProgram p = programMapper.selectById(programId);
            if (p != null) {
                batch.setProgramId(p.getId());
                batch.setProgramCode(p.getProgramCode());
                batch.setProgramName(p.getProgramName());
            }
        } else {
            batch.setProgramId(null);
            batch.setProgramCode(null);
            batch.setProgramName(null);
        }
        fillWashStaff(batch, str(body.get("operatorId")), true, user);
        String checkerId = str(body.get("checkerId"));
        if (checkerId != null && !checkerId.isBlank()) {
            fillWashStaff(batch, checkerId, false, user);
        } else {
            batch.setCheckerId(null);
            batch.setCheckerNo(null);
            batch.setCheckerName(null);
        }
        String checkResult = str(body.get("checkResult"));
        if (checkResult != null && !checkResult.isBlank()) {
            batch.setCheckResult(checkResult);
            batch.setCheckedAt(support.now());
        } else {
            batch.setCheckResult(null);
            batch.setCheckedAt(null);
        }
        batch.setRemark(str(body.get("remark")));
        batch.setStartedAt(parseDateTime(str(body.get("startTime"))));
        batch.setFinishedAt(parseDateTime(str(body.get("endTime"))));
        washBatchMapper.updateById(batch);

        List<String> recycleItemIds = (List<String>) body.get("recycleItemIds");
        if (recycleItemIds == null || recycleItemIds.isEmpty()) {
            throw new BizException("请选择入洗回收明细");
        }
        washItemMapper.delete(new LambdaQueryWrapper<CssdWashItem>().eq(CssdWashItem::getBatchId, id));
        int line = 1;
        for (String rid : recycleItemIds) {
            CssdRecycleItem ri = recycleItemMapper.selectById(rid);
            if (ri == null) {
                throw new BizException("回收明细不存在");
            }
            support.requireOrg(ri.getOrgId());
            if (recycleItemReferenced(rid, id)) {
                throw new BizException("回收单已被引用，不能重复引用：" + (ri.getBillNo() == null ? rid : ri.getBillNo()));
            }
            CssdWashItem wi = new CssdWashItem();
            wi.setId(support.id());
            wi.setOrgId(batch.getOrgId());
            wi.setOrgCode(batch.getOrgCode());
            wi.setBatchId(batch.getId());
            wi.setBatchNo(batch.getBatchNo());
            wi.setLineNo(line++);
            wi.setBasketId(ri.getBasketId());
            wi.setBasketCode(ri.getBasketCode());
            wi.setBasketName(ri.getBasketName());
            wi.setRecycleBillId(ri.getBillId());
            wi.setRecycleBillNo(ri.getBillNo());
            wi.setRecycleItemId(ri.getId());
            wi.setInstanceId(ri.getInstanceId());
            wi.setBarcode(ri.getBarcode());
            wi.setTemplateId(ri.getTemplateId());
            wi.setTemplateCode(ri.getTemplateCode());
            wi.setTemplateName(ri.getTemplateName());
            washItemMapper.insert(wi);
        }
        return batch;
    }

    @Transactional
    public void deleteWash(String id) {
        CssdWashBatch batch = washBatchMapper.selectById(id);
        if (batch == null || !"draft".equals(batch.getBatchStatus())) {
            throw new BizException("仅草稿批次可删除");
        }
        support.requireOrg(batch.getOrgId());
        washItemMapper.delete(new LambdaQueryWrapper<CssdWashItem>().eq(CssdWashItem::getBatchId, id));
        washBatchMapper.deleteById(id);
    }

    @Transactional
    public CssdWashBatch startWash(String id) {
        CssdWashBatch batch = washBatchMapper.selectById(id);
        if (batch == null || !"draft".equals(batch.getBatchStatus())) {
            throw new BizException("仅草稿批次可开始");
        }
        support.requireOrg(batch.getOrgId());
        batch.setBatchStatus("running");
        batch.setStartedAt(support.now());
        washBatchMapper.updateById(batch);
        for (CssdWashItem wi : washItemMapper.selectList(new LambdaQueryWrapper<CssdWashItem>()
                .eq(CssdWashItem::getBatchId, id))) {
            if (wi.getBasketId() != null) {
                CssdBasket b = basketMapper.selectById(wi.getBasketId());
                if (b != null) {
                    b.setBasketStatus("washing");
                    basketMapper.updateById(b);
                }
            }
        }
        return batch;
    }

    @Transactional
    public CssdWashBatch finishWash(String id, Map<String, Object> body) {
        CssdWashBatch batch = washBatchMapper.selectById(id);
        if (batch == null || !"running".equals(batch.getBatchStatus())) {
            throw new BizException("仅进行中批次可结束");
        }
        support.requireOrg(batch.getOrgId());
        batch.setBatchStatus("finished");
        batch.setFinishedAt(support.now());
        if (body != null) {
            batch.setReportUrl(str(body.get("reportUrl")));
        }
        washBatchMapper.updateById(batch);
        return batch;
    }

    @Transactional
    public CssdWashBatch checkWash(String id, Map<String, Object> body) {
        LoginUser user = support.user();
        CssdWashBatch batch = washBatchMapper.selectById(id);
        if (batch == null || !"finished".equals(batch.getBatchStatus())) {
            throw new BizException("须先结束清洗再检测");
        }
        support.requireOrg(batch.getOrgId());
        String result = str(body.getOrDefault("checkResult", "pass"));
        if ("pass".equals(batch.getCheckResult()) && "pass".equals(result)) {
            return batch;
        }
        if (batch.getCheckResult() != null && !batch.getCheckResult().equals(result)
                && "pass".equals(result) && "fail".equals(batch.getCheckResult())) {
            throw new BizException("禁止无痕把不合格改为合格，请复洗");
        }
        batch.setCheckResult(result);
        batch.setCheckerId(user.getStaffId());
        batch.setCheckerNo(user.getStaffNo());
        batch.setCheckerName(user.getStaffName());
        batch.setCheckedAt(support.now());
        washBatchMapper.updateById(batch);
        if ("pass".equals(result) || "fail".equals(result)) {
            releaseBaskets(id);
        }
        return batch;
    }

    @Transactional
    public CssdWashBatch rewash(String id) {
        CssdWashBatch old = washBatchMapper.selectById(id);
        if (old == null || !"fail".equals(old.getCheckResult())) {
            throw new BizException("仅检测不合格批次可复洗");
        }
        support.requireOrg(old.getOrgId());
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("washMode", old.getWashMode());
        body.put("deviceId", old.getDeviceId());
        body.put("programId", old.getProgramId());
        List<String> ids = washItemMapper.selectList(new LambdaQueryWrapper<CssdWashItem>()
                        .eq(CssdWashItem::getBatchId, id))
                .stream().map(CssdWashItem::getRecycleItemId).toList();
        body.put("recycleItemIds", ids);
        CssdWashBatch neu = saveWash(body);
        return startWash(neu.getId());
    }

    @Transactional
    public CssdPackInstance pack(Map<String, Object> body) {
        LoginUser user = support.user();
        CssdPackTemplate tpl = templateMapper.selectById(str(body.get("templateId")));
        if (tpl == null || Integer.valueOf(0).equals(tpl.getIsActive())) {
            throw new BizException("模板不存在或已禁用");
        }
        support.requireOrg(tpl.getOrgId());
        if (Integer.valueOf(0).equals(tpl.getNeedPack())) {
            throw new BizException("该模板不走配包");
        }
        String recycleItemId = str(body.get("recycleItemId"));
        CssdRecycleItem ri = recycleItemMapper.selectById(recycleItemId);
        if (ri == null) {
            throw new BizException("必须指定来源回收明细");
        }
        support.requireOrg(ri.getOrgId());
        int remain = ri.getQty() - (ri.getPackedQty() == null ? 0 : ri.getPackedQty());
        int qty = num(body.get("qty"), 1);
        if (qty > remain) {
            throw new BizException("超过回收剩余可配数量");
        }
        if (Integer.valueOf(1).equals(tpl.getNeedWash()) && !washedPass(recycleItemId)) {
            throw new BizException("来源回收明细须出现在检测合格的清洗批上");
        }
        CssdPackInstance inst = new CssdPackInstance();
        inst.setId(support.id());
        String packOrgId = support.writeOrgId(tpl.getOrgId() != null ? tpl.getOrgId() : ri.getOrgId());
        inst.setOrgId(packOrgId);
        inst.setOrgCode(support.orgCodeOf(packOrgId));
        inst.setBarcode("P" + support.billNo("PK").substring(2));
        inst.setLabelCarrier("qr");
        inst.setTemplateId(tpl.getId());
        inst.setTemplateCode(tpl.getTemplateCode());
        inst.setTemplateName(tpl.getTemplateName());
        inst.setPackCategory(tpl.getPackCategory());
        inst.setStatus("packed");
        inst.setMaterialId(tpl.getMaterialId());
        inst.setMaterialCode(tpl.getMaterialCode());
        inst.setMaterialName(tpl.getMaterialName());
        inst.setShelfLifeDays(tpl.getShelfLifeDays());
        inst.setIsImplant(tpl.getIsImplant());
        inst.setNeedWash(tpl.getNeedWash());
        inst.setWashMode(tpl.getWashMode());
        inst.setNeedPack(tpl.getNeedPack());
        inst.setNeedStore(tpl.getNeedStore());
        inst.setNeedRecycle(tpl.getNeedRecycle());
        inst.setSterMethod(tpl.getSterMethod());
        inst.setUrgentFlag(ri.getUrgentFlag());
        inst.setOwnerDeptId(tpl.getOwnerDeptId());
        inst.setOwnerDeptCode(tpl.getOwnerDeptCode());
        inst.setOwnerDeptName(tpl.getOwnerDeptName());
        inst.setPackerId(user.getStaffId());
        inst.setPackerNo(user.getStaffNo());
        inst.setPackerName(user.getStaffName());
        inst.setPackedAt(support.now());
        inst.setRecycleBillId(ri.getBillId());
        inst.setRecycleBillNo(ri.getBillNo());
        inst.setRecycleItemId(ri.getId());
        inst.setPrevInstanceId(ri.getInstanceId());
        instanceMapper.insert(inst);
        List<CssdPackTemplateItem> tItems = templateItemMapper.selectList(
                new LambdaQueryWrapper<CssdPackTemplateItem>().eq(CssdPackTemplateItem::getTemplateId, tpl.getId())
                        .orderByAsc(CssdPackTemplateItem::getLineNo));
        Map<String, Object> actual = body.get("actualQty") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
        for (CssdPackTemplateItem ti : tItems) {
            CssdPackInstanceItem ii = new CssdPackInstanceItem();
            ii.setId(support.id());
            ii.setInstanceId(inst.getId());
            ii.setBarcode(inst.getBarcode());
            ii.setLineNo(ti.getLineNo());
            ii.setInstrumentId(ti.getInstrumentId());
            ii.setInstrumentCode(ti.getInstrumentCode());
            ii.setInstrumentName(ti.getInstrumentName());
            ii.setSpec(ti.getSpec());
            ii.setModel(ti.getModel());
            ii.setQty(ti.getQty());
            Object av = actual.get(ti.getId());
            ii.setActualQty(av == null ? ti.getQty() : num(av, ti.getQty()));
            instanceItemMapper.insert(ii);
        }
        ri.setPackedQty((ri.getPackedQty() == null ? 0 : ri.getPackedQty()) + qty);
        recycleItemMapper.updateById(ri);
        return inst;
    }

    @Transactional
    public CssdPackInstance checkPack(String instanceId, Map<String, Object> body) {
        LoginUser user = support.user();
        CssdPackInstance inst = instanceMapper.selectById(instanceId);
        if (inst == null) {
            throw new BizException("实例不存在");
        }
        support.requireOrg(inst.getOrgId());
        support.requireStatus(inst, "packed");
        boolean pass = !"0".equals(String.valueOf(body.getOrDefault("pass", "1")));
        if (!pass) {
            inst.setRemark(str(body.get("reason")));
            instanceMapper.updateById(inst);
            return inst;
        }
        if (user.getStaffId().equals(inst.getPackerId())) {
            throw new BizException("配包人与核包人不得为同一人");
        }
        inst.setStatus("checked");
        inst.setCheckerId(user.getStaffId());
        inst.setCheckerNo(user.getStaffNo());
        inst.setCheckerName(user.getStaffName());
        inst.setCheckedAt(support.now());
        instanceMapper.updateById(inst);
        return inst;
    }

    @Transactional
    public CssdPackInstance voidPack(String instanceId) {
        CssdPackInstance inst = instanceMapper.selectById(instanceId);
        if (inst == null) {
            throw new BizException("实例不存在");
        }
        support.requireOrg(inst.getOrgId());
        support.requireStatus(inst, "packed");
        inst.setStatus("voided");
        instanceMapper.updateById(inst);
        instanceMapper.deleteById(inst.getId());
        if (inst.getRecycleItemId() != null) {
            CssdRecycleItem ri = recycleItemMapper.selectById(inst.getRecycleItemId());
            if (ri != null) {
                ri.setPackedQty(Math.max(0, (ri.getPackedQty() == null ? 0 : ri.getPackedQty()) - 1));
                recycleItemMapper.updateById(ri);
            }
        }
        return inst;
    }

    public Map<String, Object> referencedRecycleItems() {
        QueryWrapper<CssdWashItem> w = new QueryWrapper<>();
        support.applyListFilter(w);
        List<CssdWashItem> items = washItemMapper.selectList(w);
        java.util.LinkedHashSet<String> itemIds = new java.util.LinkedHashSet<>();
        java.util.LinkedHashSet<String> billIds = new java.util.LinkedHashSet<>();
        for (CssdWashItem wi : items) {
            if (wi.getRecycleItemId() == null || wi.getRecycleItemId().isBlank()) continue;
            if (!recycleItemReferencedOnBatch(wi.getBatchId())) continue;
            itemIds.add(wi.getRecycleItemId());
            if (wi.getRecycleBillId() != null && !wi.getRecycleBillId().isBlank()) {
                billIds.add(wi.getRecycleBillId());
            }
        }
        Map<String, Object> out = new java.util.HashMap<>();
        out.put("recycleItemIds", new java.util.ArrayList<>(itemIds));
        out.put("recycleBillIds", new java.util.ArrayList<>(billIds));
        return out;
    }

    private boolean recycleItemReferenced(String recycleItemId, String excludeBatchId) {
        List<CssdWashItem> items = washItemMapper.selectList(new LambdaQueryWrapper<CssdWashItem>()
                .eq(CssdWashItem::getRecycleItemId, recycleItemId));
        for (CssdWashItem wi : items) {
            if (excludeBatchId != null && excludeBatchId.equals(wi.getBatchId())) continue;
            if (recycleItemReferencedOnBatch(wi.getBatchId())) return true;
        }
        return false;
    }

    private boolean recycleItemReferencedOnBatch(String batchId) {
        if (batchId == null || batchId.isBlank()) return false;
        CssdWashBatch batch = washBatchMapper.selectById(batchId);
        if (batch == null) return false;
        if ("voided".equals(batch.getBatchStatus())) return false;
        return !"fail".equals(batch.getCheckResult());
    }

    private boolean washedPass(String recycleItemId) {
        List<CssdWashItem> items = washItemMapper.selectList(new LambdaQueryWrapper<CssdWashItem>()
                .eq(CssdWashItem::getRecycleItemId, recycleItemId));
        for (CssdWashItem wi : items) {
            CssdWashBatch b = washBatchMapper.selectById(wi.getBatchId());
            if (b != null && "pass".equals(b.getCheckResult())) {
                return true;
            }
        }
        return false;
    }

    private void releaseBaskets(String batchId) {
        for (CssdWashItem wi : washItemMapper.selectList(new LambdaQueryWrapper<CssdWashItem>()
                .eq(CssdWashItem::getBatchId, batchId))) {
            if (wi.getBasketId() == null) {
                continue;
            }
            CssdBasket b = basketMapper.selectById(wi.getBasketId());
            if (b != null) {
                b.setBasketStatus("idle");
                basketMapper.updateById(b);
            }
        }
    }

    /** 下收人 / 核对人 / 接收人：优先按人员主数据补全工号姓名，否则用前端快照 */
    private void fillRecycleParties(CssdRecycleBill bill, Map<String, Object> body) {
        PartySnapshot sender = resolveParty(str(body.get("senderId")), str(body.get("senderName")), str(body.get("senderNo")));
        bill.setSenderId(sender.id);
        bill.setSenderNo(sender.no);
        bill.setSenderName(sender.name);

        PartySnapshot checker = resolveParty(str(body.get("checkerId")), str(body.get("checkerName")), str(body.get("checkerNo")));
        bill.setCheckerId(checker.id);
        bill.setCheckerNo(checker.no);
        bill.setCheckerName(checker.name);

        PartySnapshot receiver = resolveParty(str(body.get("receiverId")), str(body.get("receiverName")), str(body.get("receiverNo")));
        bill.setReceiverId(receiver.id);
        bill.setReceiverNo(receiver.no);
        bill.setReceiverName(receiver.name);
    }

    private PartySnapshot resolveParty(String id, String name, String no) {
        String sid = id == null || id.isBlank() ? null : id.trim();
        String sname = name == null || name.isBlank() ? null : name.trim();
        String sno = no == null || no.isBlank() ? null : no.trim();
        if (sid != null) {
            CssdStaff staff = staffMapper.selectById(sid);
            if (staff != null) {
                return new PartySnapshot(staff.getId(),
                        staff.getStaffNo() != null ? staff.getStaffNo() : sno,
                        staff.getStaffName() != null ? staff.getStaffName() : sname);
            }
        }
        return new PartySnapshot(sid, sno, sname);
    }

    private record PartySnapshot(String id, String no, String name) {}

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static int num(Object o, int def) {
        if (o == null) {
            return def;
        }
        if (o instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(o));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private void fillWashStaff(CssdWashBatch batch, String staffId, boolean operator, LoginUser user) {
        if (staffId == null || staffId.isBlank()) {
            if (operator) {
                batch.setOperatorId(user.getStaffId());
                batch.setOperatorNo(user.getStaffNo());
                batch.setOperatorName(user.getStaffName());
            }
            return;
        }
        CssdStaff staff = staffMapper.selectById(staffId);
        if (staff == null) {
            throw new BizException(operator ? "清洗执行人不存在" : "复核人不存在");
        }
        if (operator) {
            batch.setOperatorId(staff.getId());
            batch.setOperatorNo(staff.getStaffNo());
            batch.setOperatorName(staff.getStaffName());
        } else {
            batch.setCheckerId(staff.getId());
            batch.setCheckerNo(staff.getStaffNo());
            batch.setCheckerName(staff.getStaffName());
        }
    }

    private static OffsetDateTime parseDateTime(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim();
        try {
            return OffsetDateTime.parse(s);
        } catch (DateTimeParseException ignore) {
            /* fall through */
        }
        try {
            LocalDateTime ldt = LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            return ldt.atZone(ZoneId.systemDefault()).toOffsetDateTime();
        } catch (DateTimeParseException ignore) {
            return null;
        }
    }
}
