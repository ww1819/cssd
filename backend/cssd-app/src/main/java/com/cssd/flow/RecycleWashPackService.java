package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdBasket;
import com.cssd.infra.entity.CssdDept;
import com.cssd.infra.entity.CssdDevice;
import com.cssd.infra.entity.CssdDeviceProgram;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPackInstanceItem;
import com.cssd.infra.entity.CssdPackMaterial;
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
import com.cssd.infra.mapper.CssdPackMaterialMapper;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RecycleWashPackService {
    private final FlowSupport support;
    private final CssdRecycleBillMapper recycleBillMapper;
    private final CssdRecycleItemMapper recycleItemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdPackInstanceItemMapper instanceItemMapper;
    private final CssdPackTemplateMapper templateMapper;
    private final CssdPackTemplateItemMapper templateItemMapper;
    private final CssdPackMaterialMapper materialMapper;
    private final CssdBasketMapper basketMapper;
    private final CssdWashBatchMapper washBatchMapper;
    private final CssdWashItemMapper washItemMapper;
    private final CssdDeviceMapper deviceMapper;
    private final CssdDeviceProgramMapper programMapper;
    private final CssdStaffMapper staffMapper;

    public RecycleWashPackService(FlowSupport support, CssdRecycleBillMapper recycleBillMapper,
                                  CssdRecycleItemMapper recycleItemMapper, CssdPackInstanceMapper instanceMapper,
                                  CssdPackInstanceItemMapper instanceItemMapper, CssdPackTemplateMapper templateMapper,
                                  CssdPackTemplateItemMapper templateItemMapper, CssdPackMaterialMapper materialMapper,
                                  CssdBasketMapper basketMapper,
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
        this.materialMapper = materialMapper;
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
                requireRecyclable(inst);
                row.setInstanceId(inst.getId());
                row.setBarcode(inst.getBarcode());
                row.setTemplateId(inst.getTemplateId());
                row.setTemplateCode(inst.getTemplateCode());
                row.setTemplateName(inst.getTemplateName());
                int recycled = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                        .eq(CssdPackInstance::getId, inst.getId())
                        .eq(CssdPackInstance::getStatus, inst.getStatus())
                        .set(CssdPackInstance::getStatus, "recycled"));
                if (recycled != 1) {
                    throw new BizException("包状态已变化，不能回收: " + inst.getBarcode());
                }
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
        requireWashTimes(startedAt, finishedAt);
        batch.setStartedAt(startedAt);
        batch.setFinishedAt(finishedAt);
        String orgId = support.writeOrgId(fallbackOrg);
        batch.setOrgId(orgId);
        batch.setOrgCode(support.orgCodeOf(orgId));
        washBatchMapper.insert(batch);
        insertWashItems(batch, body, null);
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
        OffsetDateTime startedAt = parseDateTime(str(body.get("startTime")));
        OffsetDateTime finishedAt = parseDateTime(str(body.get("endTime")));
        requireWashTimes(startedAt, finishedAt);
        batch.setStartedAt(startedAt);
        batch.setFinishedAt(finishedAt);
        washBatchMapper.updateById(batch);

        washItemMapper.delete(new LambdaQueryWrapper<CssdWashItem>().eq(CssdWashItem::getBatchId, id));
        insertWashItems(batch, body, id);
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
        OffsetDateTime startedAt = batch.getStartedAt() == null ? support.now() : batch.getStartedAt();
        int started = washBatchMapper.update(null, new LambdaUpdateWrapper<CssdWashBatch>()
                .eq(CssdWashBatch::getId, batch.getId())
                .eq(CssdWashBatch::getBatchStatus, "draft")
                .set(CssdWashBatch::getBatchStatus, "running")
                .set(CssdWashBatch::getStartedAt, startedAt));
        if (started != 1) {
            throw new BizException("仅草稿批次可开始");
        }
        batch.setBatchStatus("running");
        batch.setStartedAt(startedAt);
        finishWashIfDue(batch);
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
        OffsetDateTime finishedAt = support.now();
        LambdaUpdateWrapper<CssdWashBatch> finishUw = new LambdaUpdateWrapper<CssdWashBatch>()
                .eq(CssdWashBatch::getId, batch.getId())
                .eq(CssdWashBatch::getBatchStatus, "running")
                .set(CssdWashBatch::getBatchStatus, "finished")
                .set(CssdWashBatch::getFinishedAt, finishedAt);
        if (body != null) {
            finishUw.set(CssdWashBatch::getReportUrl, str(body.get("reportUrl")));
            batch.setReportUrl(str(body.get("reportUrl")));
        }
        int finished = washBatchMapper.update(null, finishUw);
        if (finished != 1) {
            throw new BizException("仅进行中批次可结束");
        }
        batch.setBatchStatus("finished");
        batch.setFinishedAt(finishedAt);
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
        OffsetDateTime checkedAt = support.now();
        LambdaUpdateWrapper<CssdWashBatch> checkUw = new LambdaUpdateWrapper<CssdWashBatch>()
                .eq(CssdWashBatch::getId, batch.getId())
                .eq(CssdWashBatch::getBatchStatus, "finished")
                .set(CssdWashBatch::getCheckResult, result)
                .set(CssdWashBatch::getCheckerId, user.getStaffId())
                .set(CssdWashBatch::getCheckerNo, user.getStaffNo())
                .set(CssdWashBatch::getCheckerName, user.getStaffName())
                .set(CssdWashBatch::getCheckedAt, checkedAt);
        if (batch.getCheckResult() == null || batch.getCheckResult().isBlank()) {
            checkUw.and(w -> w.isNull(CssdWashBatch::getCheckResult).or().eq(CssdWashBatch::getCheckResult, ""));
        } else {
            checkUw.eq(CssdWashBatch::getCheckResult, batch.getCheckResult());
        }
        int checked = washBatchMapper.update(null, checkUw);
        if (checked != 1) {
            throw new BizException("清洗检测状态已变化");
        }
        batch.setCheckResult(result);
        batch.setCheckerId(user.getStaffId());
        batch.setCheckerNo(user.getStaffNo());
        batch.setCheckerName(user.getStaffName());
        batch.setCheckedAt(checkedAt);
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
        List<CssdWashItem> oldItems = washItemMapper.selectList(new LambdaQueryWrapper<CssdWashItem>()
                .eq(CssdWashItem::getBatchId, id));
        List<String> ids = oldItems.stream()
                .map(CssdWashItem::getRecycleItemId)
                .filter(x -> x != null && !x.isBlank())
                .toList();
        List<String> templateIds = oldItems.stream()
                .filter(x -> x.getRecycleItemId() == null || x.getRecycleItemId().isBlank())
                .map(CssdWashItem::getTemplateId)
                .filter(x -> x != null && !x.isBlank())
                .toList();
        body.put("recycleItemIds", ids);
        body.put("templateIds", templateIds);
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
        CssdWashItem washItem = resolvePackWashItem(body);
        CssdWashBatch washBatch = requireWashReadyForPack(washItem);
        if (washItem.getTemplateId() != null && !washItem.getTemplateId().isBlank()
                && !washItem.getTemplateId().equals(tpl.getId())) {
            throw new BizException("清洗明细与所选器械包不一致");
        }
        String recycleItemId = washItem.getRecycleItemId();
        if (recycleItemId == null || recycleItemId.isBlank()) {
            recycleItemId = str(body.get("recycleItemId"));
        }
        CssdRecycleItem ri = null;
        if (recycleItemId != null && !recycleItemId.isBlank()) {
            ri = recycleItemMapper.selectById(recycleItemId);
            if (ri == null) {
                throw new BizException("来源回收明细不存在");
            }
            support.requireOrg(ri.getOrgId());
        }
        int remain = packRemainQty(washItem, washBatch, ri);
        int qty = num(body.get("qty"), 1);
        if (qty < 1) {
            qty = 1;
        }
        if (qty > remain) {
            throw new BizException("超过剩余可配数量");
        }
        List<CssdPackTemplateItem> tItems = templateItemMapper.selectList(
                new LambdaQueryWrapper<CssdPackTemplateItem>().eq(CssdPackTemplateItem::getTemplateId, tpl.getId())
                        .orderByAsc(CssdPackTemplateItem::getLineNo));
        Map<String, Object> actual = body.get("actualQty") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
        PackRegisterSnapshot snap = resolvePackRegister(body, tpl, user);
        CssdPackInstance last = null;
        for (int i = 0; i < qty; i++) {
            last = insertPackInstance(tpl, ri, washBatch, tItems, actual, snap);
        }
        if (ri != null) {
            int packed = ri.getPackedQty() == null ? 0 : ri.getPackedQty();
            int total = ri.getQty() == null ? 0 : ri.getQty();
            if (packed + qty > total) {
                throw new BizException("超过剩余可配数量");
            }
            LambdaUpdateWrapper<CssdRecycleItem> qtyUw = new LambdaUpdateWrapper<CssdRecycleItem>()
                    .eq(CssdRecycleItem::getId, ri.getId())
                    .set(CssdRecycleItem::getPackedQty, packed + qty);
            if (ri.getPackedQty() == null) {
                qtyUw.isNull(CssdRecycleItem::getPackedQty);
            } else {
                qtyUw.eq(CssdRecycleItem::getPackedQty, ri.getPackedQty());
            }
            int updatedQty = recycleItemMapper.update(null, qtyUw);
            if (updatedQty != 1) {
                throw new BizException("超过剩余可配数量");
            }
            ri.setPackedQty(packed + qty);
        }
        return last;
    }

    private CssdPackInstance insertPackInstance(CssdPackTemplate tpl, CssdRecycleItem ri, CssdWashBatch washBatch,
                                                List<CssdPackTemplateItem> tItems, Map<String, Object> actual,
                                                PackRegisterSnapshot snap) {
        CssdPackInstance inst = new CssdPackInstance();
        inst.setId(support.id());
        String fallbackOrg = ri != null && ri.getOrgId() != null ? ri.getOrgId()
                : (washBatch != null ? washBatch.getOrgId() : null);
        String packOrgId = support.writeOrgId(tpl.getOrgId() != null ? tpl.getOrgId() : fallbackOrg);
        inst.setOrgId(packOrgId);
        inst.setOrgCode(support.orgCodeOf(packOrgId));
        inst.setBarcode("P" + support.billNo("PK").substring(2));
        inst.setLabelCarrier("qr");
        inst.setTemplateId(tpl.getId());
        inst.setTemplateCode(tpl.getTemplateCode());
        inst.setTemplateName(tpl.getTemplateName());
        inst.setPackCategory(tpl.getPackCategory());
        inst.setStatus("packed");
        inst.setMaterialId(snap.materialId);
        inst.setMaterialCode(snap.materialCode);
        inst.setMaterialName(snap.materialName);
        inst.setShelfLifeDays(snap.shelfLifeDays != null ? snap.shelfLifeDays : tpl.getShelfLifeDays());
        inst.setIsImplant(tpl.getIsImplant());
        inst.setNeedWash(tpl.getNeedWash());
        inst.setWashMode(tpl.getWashMode());
        inst.setNeedPack(tpl.getNeedPack());
        inst.setNeedStore(tpl.getNeedStore());
        inst.setNeedRecycle(tpl.getNeedRecycle());
        inst.setSterMethod(tpl.getSterMethod() == null || tpl.getSterMethod().isBlank() ? "normal" : tpl.getSterMethod());
        inst.setDeviceId(snap.deviceId);
        inst.setDeviceCode(snap.deviceCode);
        inst.setDeviceName(snap.deviceName);
        inst.setDeviceNo(snap.deviceNo);
        inst.setUrgentFlag(ri != null ? ri.getUrgentFlag() : 0);
        inst.setOwnerDeptId(tpl.getOwnerDeptId());
        inst.setOwnerDeptCode(tpl.getOwnerDeptCode());
        inst.setOwnerDeptName(tpl.getOwnerDeptName());
        inst.setPackerId(snap.packerId);
        inst.setPackerNo(snap.packerNo);
        inst.setPackerName(snap.packerName);
        inst.setPackedAt(support.now());
        inst.setReviewerId(snap.reviewerId);
        inst.setReviewerNo(snap.reviewerNo);
        inst.setReviewerName(snap.reviewerName);
        inst.setPackWeightKg(snap.packWeightKg);
        inst.setPackResult(snap.packResult);
        if (washBatch != null) {
            inst.setWashBatchId(washBatch.getId());
            inst.setWashBatchNo(washBatch.getBatchNo());
        }
        if (ri != null) {
            inst.setRecycleBillId(ri.getBillId());
            inst.setRecycleBillNo(ri.getBillNo());
            inst.setRecycleItemId(ri.getId());
            inst.setPrevInstanceId(ri.getInstanceId());
        }
        if (snap.remark != null && !snap.remark.isBlank()) {
            inst.setRemark(snap.remark);
        }
        instanceMapper.insert(inst);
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
        return inst;
    }

    public List<CssdPackInstanceItem> packItems(String instanceId) {
        CssdPackInstance inst = instanceMapper.selectById(instanceId);
        if (inst == null) {
            throw new BizException("实例不存在");
        }
        support.requireOrg(inst.getOrgId());
        return instanceItemMapper.selectList(new LambdaQueryWrapper<CssdPackInstanceItem>()
                .eq(CssdPackInstanceItem::getInstanceId, instanceId)
                .orderByAsc(CssdPackInstanceItem::getLineNo));
    }

    @Transactional
    public CssdPackInstance updatePack(String instanceId, Map<String, Object> body) {
        LoginUser user = support.user();
        CssdPackInstance inst = instanceMapper.selectById(instanceId);
        if (inst == null) {
            throw new BizException("实例不存在");
        }
        support.requireOrg(inst.getOrgId());
        support.requireStatus(inst, "packed");
        CssdPackTemplate tpl = templateMapper.selectById(inst.getTemplateId());
        if (tpl == null) {
            throw new BizException("模板不存在或已禁用");
        }
        support.requireOrg(tpl.getOrgId());
        PackRegisterSnapshot snap = resolvePackRegister(body, tpl, user);
        LambdaUpdateWrapper<CssdPackInstance> uw = new LambdaUpdateWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getId, inst.getId())
                .set(CssdPackInstance::getMaterialId, snap.materialId)
                .set(CssdPackInstance::getMaterialCode, snap.materialCode)
                .set(CssdPackInstance::getMaterialName, snap.materialName)
                .set(CssdPackInstance::getPackerId, snap.packerId)
                .set(CssdPackInstance::getPackerNo, snap.packerNo)
                .set(CssdPackInstance::getPackerName, snap.packerName)
                .set(CssdPackInstance::getReviewerId, snap.reviewerId)
                .set(CssdPackInstance::getReviewerNo, snap.reviewerNo)
                .set(CssdPackInstance::getReviewerName, snap.reviewerName)
                .set(CssdPackInstance::getPackWeightKg, snap.packWeightKg)
                .set(CssdPackInstance::getPackResult, snap.packResult)
                .set(CssdPackInstance::getDeviceId, snap.deviceId)
                .set(CssdPackInstance::getDeviceCode, snap.deviceCode)
                .set(CssdPackInstance::getDeviceName, snap.deviceName)
                .set(CssdPackInstance::getDeviceNo, snap.deviceNo)
                .set(CssdPackInstance::getRemark, snap.remark);
        if (snap.shelfLifeDays != null) {
            uw.set(CssdPackInstance::getShelfLifeDays, snap.shelfLifeDays);
        }
        instanceMapper.update(null, uw);
        updatePackActualQty(inst.getId(), body);
        return instanceMapper.selectById(inst.getId());
    }

    private void updatePackActualQty(String instanceId, Map<String, Object> body) {
        Map<String, Integer> qtyMap = new HashMap<>();
        Object itemsObj = body.get("items");
        if (itemsObj instanceof List<?> rows) {
            for (Object row : rows) {
                if (!(row instanceof Map<?, ?> m)) {
                    continue;
                }
                String id = str(m.get("id"));
                if (id == null || id.isBlank()) {
                    continue;
                }
                qtyMap.put(id, num(m.get("actualQty"), 0));
            }
        }
        Object actualObj = body.get("actualQty");
        if (actualObj instanceof Map<?, ?> actual) {
            for (Map.Entry<?, ?> e : actual.entrySet()) {
                String id = str(e.getKey());
                if (id == null || id.isBlank() || qtyMap.containsKey(id)) {
                    continue;
                }
                qtyMap.put(id, num(e.getValue(), 0));
            }
        }
        if (qtyMap.isEmpty()) {
            return;
        }
        List<CssdPackInstanceItem> items = instanceItemMapper.selectList(new LambdaQueryWrapper<CssdPackInstanceItem>()
                .eq(CssdPackInstanceItem::getInstanceId, instanceId));
        for (CssdPackInstanceItem item : items) {
            if (!qtyMap.containsKey(item.getId())) {
                continue;
            }
            int actualQty = qtyMap.get(item.getId());
            if (actualQty < 0) {
                throw new BizException("实点数量不能为负数");
            }
            item.setActualQty(actualQty);
            instanceItemMapper.updateById(item);
        }
    }

    @Transactional
    public void syncWashFinishedByTime() {
        doSyncWashFinishedByTime();
    }

    private void doSyncWashFinishedByTime() {
        QueryWrapper<CssdWashBatch> w = new QueryWrapper<CssdWashBatch>()
                .eq("batch_status", "running")
                .isNotNull("finished_at")
                .le("finished_at", support.now());
        support.applyListFilter(w);
        List<CssdWashBatch> due = washBatchMapper.selectList(w);
        for (CssdWashBatch batch : due) {
            finishWashIfDue(batch);
        }
    }

    private void finishWashIfDue(CssdWashBatch batch) {
        if (batch == null || !"running".equals(batch.getBatchStatus())) {
            return;
        }
        if (batch.getFinishedAt() == null || batch.getFinishedAt().isAfter(support.now())) {
            return;
        }
        washBatchMapper.update(null, new LambdaUpdateWrapper<CssdWashBatch>()
                .eq(CssdWashBatch::getId, batch.getId())
                .eq(CssdWashBatch::getBatchStatus, "running")
                .set(CssdWashBatch::getBatchStatus, "finished"));
        batch.setBatchStatus("finished");
    }

    public List<Map<String, Object>> packableItems() {
        doSyncWashFinishedByTime();
        QueryWrapper<CssdWashBatch> batchW = new QueryWrapper<CssdWashBatch>()
                .ne("batch_status", "voided")
                .ne("batch_status", "cancelled")
                .orderByDesc("created_at");
        support.applyListFilter(batchW);
        List<CssdWashBatch> batches = washBatchMapper.selectList(batchW);
        if (batches.isEmpty()) {
            return List.of();
        }
        Map<String, CssdWashBatch> batchMap = new LinkedHashMap<>();
        List<String> batchIds = new ArrayList<>();
        for (CssdWashBatch batch : batches) {
            if (batch == null || batch.getId() == null || batch.getId().isBlank()) continue;
            batchMap.put(batch.getId(), batch);
            batchIds.add(batch.getId());
        }
        if (batchIds.isEmpty()) {
            return List.of();
        }
        List<CssdWashItem> washItems = washItemMapper.selectList(new QueryWrapper<CssdWashItem>()
                .in("batch_id", batchIds)
                .orderByAsc("line_no"));
        if (washItems.isEmpty()) {
            return List.of();
        }
        Set<String> recycleItemIds = new HashSet<>();
        Set<String> billIds = new HashSet<>();
        Set<String> templateIds = new HashSet<>();
        for (CssdWashItem wi : washItems) {
            if (wi.getRecycleItemId() != null && !wi.getRecycleItemId().isBlank()) {
                recycleItemIds.add(wi.getRecycleItemId());
            }
            if (wi.getRecycleBillId() != null && !wi.getRecycleBillId().isBlank()) {
                billIds.add(wi.getRecycleBillId());
            }
            if (wi.getTemplateId() != null && !wi.getTemplateId().isBlank()) {
                templateIds.add(wi.getTemplateId());
            }
        }
        Map<String, CssdRecycleItem> recycleItems = new HashMap<>();
        if (!recycleItemIds.isEmpty()) {
            for (CssdRecycleItem it : recycleItemMapper.selectBatchIds(recycleItemIds)) {
                if (it != null) recycleItems.put(it.getId(), it);
            }
        }
        Map<String, CssdRecycleBill> bills = new HashMap<>();
        if (!billIds.isEmpty()) {
            for (CssdRecycleBill bill : recycleBillMapper.selectBatchIds(billIds)) {
                if (bill != null) bills.put(bill.getId(), bill);
            }
        }
        Map<String, CssdPackTemplate> tpls = new HashMap<>();
        if (!templateIds.isEmpty()) {
            for (CssdPackTemplate tpl : templateMapper.selectBatchIds(templateIds)) {
                if (tpl != null) tpls.put(tpl.getId(), tpl);
            }
        }
        Set<String> usedRecycleItems = new HashSet<>();
        Map<String, Integer> manualRemain = new HashMap<>();
        List<Map<String, Object>> out = new ArrayList<>();
        for (CssdWashItem wi : washItems) {
            CssdWashBatch batch = batchMap.get(wi.getBatchId());
            if (batch == null) continue;
            CssdPackTemplate tpl = tpls.get(wi.getTemplateId());
            if (tpl == null || Integer.valueOf(0).equals(tpl.getIsActive()) || Integer.valueOf(0).equals(tpl.getNeedPack())) {
                continue;
            }
            try {
                support.requireOrg(batch.getOrgId());
                support.requireOrg(tpl.getOrgId());
                support.requireOrg(wi.getOrgId());
            } catch (BizException ex) {
                continue;
            }
            CssdRecycleItem it = wi.getRecycleItemId() == null ? null : recycleItems.get(wi.getRecycleItemId());
            CssdRecycleBill bill = it == null ? null : bills.get(it.getBillId());
            if (it != null && (bill == null)) {
                bill = wi.getRecycleBillId() == null ? null : bills.get(wi.getRecycleBillId());
            }
            boolean hasRecycleRef = wi.getRecycleItemId() != null && !wi.getRecycleItemId().isBlank();
            int remain;
            if (it != null) {
                if (!usedRecycleItems.add(it.getId())) continue;
                remain = (it.getQty() == null ? 0 : it.getQty()) - (it.getPackedQty() == null ? 0 : it.getPackedQty());
            } else if (hasRecycleRef) {
                remain = 0;
            } else {
                String key = batch.getId() + "|" + tpl.getId();
                remain = manualRemain.computeIfAbsent(key, k -> manualWashRemain(batch.getId(), tpl.getId()));
                if (remain > 0) {
                    manualRemain.put(key, remain - 1);
                    remain = 1;
                }
            }
            if (remain < 0) remain = 0;
            boolean packReady = washReadyForPack(batch) && remain > 0;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", wi.getId());
            row.put("washItemId", wi.getId());
            row.put("washBatchId", batch.getId());
            row.put("washBatchNo", batch.getBatchNo());
            row.put("batchStatus", batch.getBatchStatus());
            row.put("checkResult", batch.getCheckResult());
            row.put("washStatus", washStatusLabel(batch));
            row.put("packReady", packReady);
            row.put("deviceName", batch.getDeviceName());
            row.put("deviceNo", batch.getDeviceNo());
            row.put("createdAt", batch.getCreatedAt());
            row.put("finishedAt", batch.getFinishedAt() != null ? batch.getFinishedAt()
                    : (batch.getStartedAt() != null ? batch.getStartedAt() : batch.getCreatedAt()));
            row.put("recycleItemId", it != null ? it.getId() : (hasRecycleRef ? wi.getRecycleItemId() : ""));
            row.put("billId", it == null ? "" : it.getBillId());
            row.put("billNo", it == null ? "" : (it.getBillNo() != null ? it.getBillNo() : (bill == null ? "" : bill.getBillNo())));
            row.put("deptName", bill != null ? bill.getDeptName() : tpl.getOwnerDeptName());
            row.put("templateId", tpl.getId());
            row.put("templateCode", wi.getTemplateCode() != null ? wi.getTemplateCode() : tpl.getTemplateCode());
            row.put("templateName", wi.getTemplateName() != null ? wi.getTemplateName() : tpl.getTemplateName());
            row.put("qty", it == null ? 1 : it.getQty());
            row.put("packedQty", it == null ? 0 : (it.getPackedQty() == null ? 0 : it.getPackedQty()));
            row.put("remainQty", remain);
            row.put("urgentFlag", it == null ? 0 : it.getUrgentFlag());
            row.put("contaminationFlag", it == null ? 0 : it.getContaminationFlag());
            row.put("packCategory", tpl.getPackCategory());
            row.put("ownerDeptName", tpl.getOwnerDeptName());
            row.put("materialName", tpl.getMaterialName());
            row.put("shelfLifeDays", tpl.getShelfLifeDays());
            row.put("sterMethod", tpl.getSterMethod());
            row.put("imageUrl", tpl.getImageUrl());
            row.put("needWash", tpl.getNeedWash());
            out.add(row);
        }
        return out;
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
            int remarked = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getId, inst.getId())
                    .eq(CssdPackInstance::getStatus, "packed")
                    .set(CssdPackInstance::getRemark, str(body.get("reason"))));
            if (remarked != 1) {
                throw new BizException("包状态已变化，不能核包: " + inst.getBarcode());
            }
            inst.setRemark(str(body.get("reason")));
            return inst;
        }
        if (user.getStaffId().equals(inst.getPackerId())) {
            throw new BizException("配包人与核包人不得为同一人");
        }
        OffsetDateTime checkedAt = support.now();
        int checked = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getId, inst.getId())
                .eq(CssdPackInstance::getStatus, "packed")
                .set(CssdPackInstance::getStatus, "checked")
                .set(CssdPackInstance::getCheckerId, user.getStaffId())
                .set(CssdPackInstance::getCheckerNo, user.getStaffNo())
                .set(CssdPackInstance::getCheckerName, user.getStaffName())
                .set(CssdPackInstance::getCheckedAt, checkedAt));
        if (checked != 1) {
            throw new BizException("包状态已变化，不能核包: " + inst.getBarcode());
        }
        inst.setStatus("checked");
        inst.setCheckerId(user.getStaffId());
        inst.setCheckerNo(user.getStaffNo());
        inst.setCheckerName(user.getStaffName());
        inst.setCheckedAt(checkedAt);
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
        int voided = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getId, inst.getId())
                .eq(CssdPackInstance::getStatus, "packed")
                .set(CssdPackInstance::getStatus, "voided"));
        if (voided != 1) {
            throw new BizException("包状态已变化，不能作废: " + inst.getBarcode());
        }
        inst.setStatus("voided");
        instanceMapper.deleteById(inst.getId());
        if (inst.getRecycleItemId() != null) {
            CssdRecycleItem ri = recycleItemMapper.selectById(inst.getRecycleItemId());
            if (ri != null) {
                int packed = ri.getPackedQty() == null ? 0 : ri.getPackedQty();
                int next = Math.max(0, packed - 1);
                LambdaUpdateWrapper<CssdRecycleItem> qtyUw = new LambdaUpdateWrapper<CssdRecycleItem>()
                        .eq(CssdRecycleItem::getId, ri.getId())
                        .set(CssdRecycleItem::getPackedQty, next);
                if (ri.getPackedQty() == null) {
                    qtyUw.isNull(CssdRecycleItem::getPackedQty);
                } else {
                    qtyUw.eq(CssdRecycleItem::getPackedQty, ri.getPackedQty());
                }
                int qtyUpdated = recycleItemMapper.update(null, qtyUw);
                if (qtyUpdated != 1) {
                    throw new BizException("回收明细已配数量已变化，不能作废");
                }
                ri.setPackedQty(next);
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
        if (recycleItemId == null || recycleItemId.isBlank()) return false;
        List<CssdWashItem> items = washItemMapper.selectList(new LambdaQueryWrapper<CssdWashItem>()
                .eq(CssdWashItem::getRecycleItemId, recycleItemId));
        for (CssdWashItem wi : items) {
            CssdWashBatch b = washBatchMapper.selectById(wi.getBatchId());
            if (washReadyForPack(b)) {
                return true;
            }
        }
        return false;
    }

    private boolean washReadyForPack(CssdWashBatch batch) {
        return batch != null
                && "finished".equals(batch.getBatchStatus())
                && "pass".equals(batch.getCheckResult());
    }

    private String washStatusLabel(CssdWashBatch batch) {
        String status = batch == null || batch.getBatchStatus() == null
                ? ""
                : batch.getBatchStatus().trim().toLowerCase();
        if ("draft".equals(status)) return "未清洗";
        if ("running".equals(status)) return "清洗中";
        if ("finished".equals(status) || "done".equals(status)) return "已清洗";
        return batch == null || batch.getBatchStatus() == null ? "" : batch.getBatchStatus();
    }

    private CssdWashItem resolvePackWashItem(Map<String, Object> body) {
        String washItemId = str(body.get("washItemId"));
        if (washItemId != null && !washItemId.isBlank()) {
            CssdWashItem wi = washItemMapper.selectById(washItemId);
            if (wi == null) {
                throw new BizException("清洗明细不存在");
            }
            support.requireOrg(wi.getOrgId());
            return wi;
        }
        String washBatchId = str(body.get("washBatchId"));
        String recycleItemId = str(body.get("recycleItemId"));
        if (recycleItemId == null || recycleItemId.isBlank()) {
            throw new BizException("必须指定已清洗完成的清洗单明细");
        }
        List<CssdWashItem> items = washItemMapper.selectList(new LambdaQueryWrapper<CssdWashItem>()
                .eq(CssdWashItem::getRecycleItemId, recycleItemId)
                .eq(washBatchId != null && !washBatchId.isBlank(), CssdWashItem::getBatchId, washBatchId)
                .orderByDesc(CssdWashItem::getCreatedAt));
        for (CssdWashItem wi : items) {
            CssdWashBatch batch = washBatchMapper.selectById(wi.getBatchId());
            if (washReadyForPack(batch)) {
                support.requireOrg(wi.getOrgId());
                return wi;
            }
        }
        throw new BizException("未清洗完成的不能打包");
    }

    private CssdWashBatch requireWashReadyForPack(CssdWashItem washItem) {
        if (washItem == null) {
            throw new BizException("必须指定已清洗完成的清洗单明细");
        }
        CssdWashBatch batch = washBatchMapper.selectById(washItem.getBatchId());
        if (!washReadyForPack(batch)) {
            throw new BizException("未清洗完成的不能打包");
        }
        support.requireOrg(batch.getOrgId());
        return batch;
    }

    private int packRemainQty(CssdWashItem washItem, CssdWashBatch batch, CssdRecycleItem ri) {
        if (ri != null) {
            return (ri.getQty() == null ? 0 : ri.getQty()) - (ri.getPackedQty() == null ? 0 : ri.getPackedQty());
        }
        String templateId = washItem.getTemplateId();
        return manualWashRemain(batch.getId(), templateId);
    }

    private int manualWashRemain(String batchId, String templateId) {
        if (batchId == null || templateId == null) return 0;
        Long washCount = washItemMapper.selectCount(new LambdaQueryWrapper<CssdWashItem>()
                .eq(CssdWashItem::getBatchId, batchId)
                .eq(CssdWashItem::getTemplateId, templateId)
                .and(w -> w.isNull(CssdWashItem::getRecycleItemId).or().eq(CssdWashItem::getRecycleItemId, "")));
        Long packed = instanceMapper.selectCount(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getWashBatchId, batchId)
                .eq(CssdPackInstance::getTemplateId, templateId)
                .and(w -> w.isNull(CssdPackInstance::getRecycleItemId).or().eq(CssdPackInstance::getRecycleItemId, "")));
        int remain = (washCount == null ? 0 : washCount.intValue()) - (packed == null ? 0 : packed.intValue());
        return Math.max(0, remain);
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

    private void insertWashItems(CssdWashBatch batch, Map<String, Object> body, String excludeBatchId) {
        List<String> recycleItemIds = stringList(body.get("recycleItemIds"));
        List<String> templateIds = stringList(body.get("templateIds"));
        if (recycleItemIds.isEmpty() && templateIds.isEmpty()) {
            throw new BizException("请先引用回收单或手工新增包");
        }
        int line = 1;
        for (String rid : recycleItemIds) {
            CssdRecycleItem ri = recycleItemMapper.selectById(rid);
            if (ri == null) {
                throw new BizException("回收明细不存在");
            }
            support.requireOrg(ri.getOrgId());
            if (recycleItemReferenced(rid, excludeBatchId)) {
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
        for (String tid : templateIds) {
            CssdPackTemplate tpl = templateMapper.selectById(tid);
            if (tpl == null || Integer.valueOf(0).equals(tpl.getIsActive())) {
                throw new BizException("器械包不存在或已停用");
            }
            support.requireOrg(tpl.getOrgId());
            CssdWashItem wi = new CssdWashItem();
            wi.setId(support.id());
            wi.setOrgId(batch.getOrgId());
            wi.setOrgCode(batch.getOrgCode());
            wi.setBatchId(batch.getId());
            wi.setBatchNo(batch.getBatchNo());
            wi.setLineNo(line++);
            wi.setTemplateId(tpl.getId());
            wi.setTemplateCode(tpl.getTemplateCode());
            wi.setTemplateName(tpl.getTemplateName());
            washItemMapper.insert(wi);
        }
    }

    private static List<String> stringList(Object raw) {
        if (!(raw instanceof List<?> list) || list.isEmpty()) {
            return List.of();
        }
        List<String> out = new java.util.ArrayList<>();
        for (Object o : list) {
            String s = str(o);
            if (s != null && !s.isBlank() && !"null".equals(s)) {
                out.add(s);
            }
        }
        return out;
    }

    private void requireRecyclable(CssdPackInstance inst) {
        String status = inst.getStatus() == null ? "" : inst.getStatus();
        if ("recycled".equals(status) || "voided".equals(status)) {
            throw new BizException("当前状态不得回收: " + inst.getBarcode());
        }
        boolean afterIssue = List.of("distributed", "received", "pre_checked", "used", "expired", "recalled").contains(status);
        boolean expiredStock = ("stored".equals(status) || "released".equals(status))
                && inst.getExpireDate() != null
                && inst.getExpireDate().isBefore(LocalDate.now());
        if (!afterIssue && !expiredStock) {
            throw new BizException("当前状态不得回收: " + inst.getBarcode());
        }
    }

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

    private static void requireWashTimes(OffsetDateTime startedAt, OffsetDateTime finishedAt) {
        if (startedAt == null) {
            throw new BizException("请选择开始时间");
        }
        if (finishedAt == null) {
            throw new BizException("请选择结束时间");
        }
        if (startedAt.isAfter(finishedAt)) {
            throw new BizException("开始时间不能晚于结束时间");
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

    private PackRegisterSnapshot resolvePackRegister(Map<String, Object> body, CssdPackTemplate tpl, LoginUser user) {
        PackRegisterSnapshot snap = new PackRegisterSnapshot();
        snap.remark = str(body.get("remark"));
        String materialName = normalizePackMaterial(str(body.get("materialName")));
        if (materialName == null || materialName.isBlank()) {
            materialName = normalizePackMaterial(tpl.getMaterialName());
        }
        if (materialName == null || materialName.isBlank()) {
            throw new BizException("请选择包装材料");
        }
        snap.materialName = materialName;
        CssdPackMaterial material = findPackMaterial(materialName, tpl);
        if (material != null) {
            support.requireOrg(material.getOrgId());
            snap.materialId = material.getId();
            snap.materialCode = material.getMaterialCode();
            if (material.getShelfLifeDays() != null) {
                snap.shelfLifeDays = material.getShelfLifeDays();
            }
        } else {
            snap.materialId = tpl.getMaterialId();
            snap.materialCode = tpl.getMaterialCode();
        }
        CssdStaff packer = resolvePackStaff(str(body.get("packerId")), user, "包装人员");
        snap.packerId = packer.getId();
        snap.packerNo = packer.getStaffNo();
        snap.packerName = packer.getStaffName();
        String reviewerId = str(body.get("reviewerId"));
        if (reviewerId != null && !reviewerId.isBlank()) {
            CssdStaff reviewer = resolvePackStaff(reviewerId, user, "复核人员");
            if (reviewer.getId().equals(packer.getId())) {
                throw new BizException("包装人员与复核人员不得为同一人");
            }
            snap.reviewerId = reviewer.getId();
            snap.reviewerNo = reviewer.getStaffNo();
            snap.reviewerName = reviewer.getStaffName();
        }
        snap.packWeightKg = decimal(body.get("packWeightKg"));
        if (snap.packWeightKg != null && snap.packWeightKg.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("包重量不能为负数");
        }
        String packResult = str(body.get("packResult"));
        if (packResult == null || packResult.isBlank()) {
            packResult = "pass";
        }
        if (!"pass".equals(packResult) && !"fail".equals(packResult)) {
            throw new BizException("包装状态无效");
        }
        snap.packResult = packResult;
        resolvePackDevice(str(body.get("deviceId")), snap);
        return snap;
    }

    private void resolvePackDevice(String deviceId, PackRegisterSnapshot snap) {
        if (deviceId == null || deviceId.isBlank()) {
            return;
        }
        CssdDevice device = deviceMapper.selectById(deviceId);
        if (device == null || Integer.valueOf(0).equals(device.getIsActive())) {
            throw new BizException("灭菌设备不存在或已停用");
        }
        if (device.getOrgId() != null && !device.getOrgId().isBlank()) {
            support.requireOrg(device.getOrgId());
        }
        snap.deviceId = device.getId();
        snap.deviceCode = device.getDeviceCode();
        snap.deviceName = device.getDeviceName();
        snap.deviceNo = device.getDeviceNo();
    }

    private CssdStaff resolvePackStaff(String staffId, LoginUser user, String label) {
        if (staffId == null || staffId.isBlank()) {
            CssdStaff self = staffMapper.selectById(user.getStaffId());
            if (self != null) {
                return self;
            }
            CssdStaff fallback = new CssdStaff();
            fallback.setId(user.getStaffId());
            fallback.setStaffNo(user.getStaffNo());
            fallback.setStaffName(user.getStaffName());
            return fallback;
        }
        CssdStaff staff = staffMapper.selectById(staffId);
        if (staff == null || Integer.valueOf(0).equals(staff.getIsActive())) {
            throw new BizException(label + "不存在或已停用");
        }
        if (staff.getOrgId() != null && !staff.getOrgId().isBlank()) {
            support.requireOrg(staff.getOrgId());
        }
        return staff;
    }

    private CssdPackMaterial findPackMaterial(String materialName, CssdPackTemplate tpl) {
        QueryWrapper<CssdPackMaterial> w = new QueryWrapper<CssdPackMaterial>()
                .eq("is_active", 1)
                .and(x -> x.eq("material_name", materialName)
                        .or().like("material_name", materialName)
                        .or().eq("id", tpl.getMaterialId() == null ? "" : tpl.getMaterialId()))
                .last("limit 20");
        support.applyListFilter(w);
        List<CssdPackMaterial> rows = materialMapper.selectList(w);
        CssdPackMaterial exact = null;
        CssdPackMaterial fuzzy = null;
        for (CssdPackMaterial row : rows) {
            if (row == null) continue;
            if (materialName.equals(row.getMaterialName())) {
                exact = row;
                break;
            }
            if (fuzzy == null && row.getMaterialName() != null && row.getMaterialName().contains(materialName)) {
                fuzzy = row;
            }
        }
        if (exact != null) return exact;
        if (fuzzy != null) return fuzzy;
        if (tpl.getMaterialId() != null) {
            CssdPackMaterial byId = materialMapper.selectById(tpl.getMaterialId());
            if (byId != null && normalizePackMaterial(byId.getMaterialName()) != null
                    && normalizePackMaterial(byId.getMaterialName()).equals(materialName)) {
                return byId;
            }
        }
        return null;
    }

    private static String normalizePackMaterial(String raw) {
        if (raw == null || raw.isBlank()) return "";
        String s = raw.trim();
        if (s.contains("纸塑")) return "纸塑";
        if (s.contains("无纺布")) return "无纺布";
        if (s.contains("硬质")) return "硬质容器";
        if ("纸塑".equals(s) || "无纺布".equals(s) || "硬质容器".equals(s)) return s;
        return "";
    }

    private static BigDecimal decimal(Object o) {
        if (o == null) return null;
        String s = String.valueOf(o).trim();
        if (s.isEmpty() || "null".equalsIgnoreCase(s)) return null;
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new BizException("包重量格式不正确");
        }
    }

    private static final class PackRegisterSnapshot {
        private String materialId;
        private String materialCode;
        private String materialName;
        private Integer shelfLifeDays;
        private String packerId;
        private String packerNo;
        private String packerName;
        private String reviewerId;
        private String reviewerNo;
        private String reviewerName;
        private BigDecimal packWeightKg;
        private String packResult;
        private String remark;
        private String deviceId;
        private String deviceCode;
        private String deviceName;
        private String deviceNo;
    }
}
