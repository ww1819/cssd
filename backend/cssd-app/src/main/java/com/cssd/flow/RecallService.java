package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cssd.common.BizException;
import com.cssd.common.PageQuery;
import com.cssd.infra.entity.CssdDept;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdRecall;
import com.cssd.infra.entity.CssdRecallItem;
import com.cssd.infra.entity.CssdRecallLog;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdRecallItemMapper;
import com.cssd.infra.mapper.CssdRecallLogMapper;
import com.cssd.infra.mapper.CssdRecallMapper;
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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RecallService {
    private static final List<String> RECALLABLE = List.of(
            "released", "stored", "distributed", "received", "pre_checked", "used", "expired");

    private final FlowSupport support;
    private final CssdRecallMapper recallMapper;
    private final CssdRecallItemMapper itemMapper;
    private final CssdRecallLogMapper logMapper;
    private final CssdPackInstanceMapper instanceMapper;

    public RecallService(FlowSupport support, CssdRecallMapper recallMapper,
                         CssdRecallItemMapper itemMapper, CssdRecallLogMapper logMapper,
                         CssdPackInstanceMapper instanceMapper) {
        this.support = support;
        this.recallMapper = recallMapper;
        this.itemMapper = itemMapper;
        this.logMapper = logMapper;
        this.instanceMapper = instanceMapper;
    }

    public Page<CssdRecall> list(PageQuery q, String recallType, String riskLevel) {
        QueryWrapper<CssdRecall> w = new QueryWrapper<CssdRecall>().orderByDesc("recalled_at").orderByDesc("created_at");
        support.applyListFilter(w);
        if (recallType != null && !recallType.isBlank()) {
            w.eq("recall_type", recallType.trim());
        }
        if (riskLevel != null && !riskLevel.isBlank()) {
            w.eq("risk_level", riskLevel.trim());
        }
        if (q != null && q.getDeptId() != null && !q.getDeptId().isBlank()) {
            w.eq("duty_dept_id", q.getDeptId().trim());
        }
        if (q != null && q.getStatus() != null && !q.getStatus().isBlank()) {
            w.eq("recall_status", normalizeStatus(q.getStatus()));
        }
        if (q != null && q.getFrom() != null && !q.getFrom().isBlank()) {
            w.ge("recalled_at", parseStart(q.getFrom()));
        }
        if (q != null && q.getTo() != null && !q.getTo().isBlank()) {
            w.lt("recalled_at", parseStart(q.getTo()).plusDays(1));
        }
        String keyword = q == null ? null : q.getKeyword();
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            List<String> itemRecallIds = itemMapper.selectList(new LambdaQueryWrapper<CssdRecallItem>()
                            .like(CssdRecallItem::getBarcode, kw))
                    .stream().map(CssdRecallItem::getRecallId).distinct().toList();
            w.and(x -> {
                x.like("recall_no", kw).or().like("recall_name", kw)
                        .or().like("batch_no", kw).or().like("load_no", kw);
                if (!itemRecallIds.isEmpty()) {
                    x.or().in("id", itemRecallIds);
                }
            });
        }
        long page = q == null || q.getPage() < 1 ? 1 : q.getPage();
        long size = q == null || q.getSize() < 1 ? 20 : q.getSize();
        Page<CssdRecall> result = recallMapper.selectPage(new Page<>(page, size), w);
        for (CssdRecall row : result.getRecords()) {
            fillDisplay(row);
        }
        return result;
    }

    public CssdRecall detail(String id) {
        CssdRecall recall = requireRecall(id);
        fillDisplay(recall);
        return recall;
    }

    public List<CssdRecallItem> items(String recallId) {
        CssdRecall recall = requireRecall(recallId);
        List<CssdRecallItem> list = itemMapper.selectList(new LambdaQueryWrapper<CssdRecallItem>()
                .eq(CssdRecallItem::getRecallId, recall.getId())
                .orderByAsc(CssdRecallItem::getLineNo));
        for (CssdRecallItem item : list) {
            fillItemDisplay(recall, item);
        }
        return list;
    }

    public List<CssdRecallLog> logs(String recallId) {
        CssdRecall recall = requireRecall(recallId);
        List<CssdRecallLog> list = logMapper.selectList(new LambdaQueryWrapper<CssdRecallLog>()
                .eq(CssdRecallLog::getRecallId, recall.getId())
                .orderByAsc(CssdRecallLog::getOccurredAt)
                .orderByAsc(CssdRecallLog::getCreatedAt));
        if (!list.isEmpty()) {
            return list;
        }
        List<CssdRecallLog> fallback = new ArrayList<>();
        if (!"draft".equals(normalizeStatus(recall.getRecallStatus()))) {
            fallback.add(synthLog(recall, recall.getRecalledAt() != null ? recall.getRecalledAt() : recall.getCreatedAt(),
                    first(recall.getDutyDeptName(), "供应中心"), recall.getOperatorName(), "发起召回"));
        }
        if ("closed".equals(normalizeStatus(recall.getRecallStatus()))) {
            fallback.add(synthLog(recall, recall.getUpdatedAt() != null ? recall.getUpdatedAt() : support.now(),
                    first(recall.getDutyDeptName(), "供应中心"),
                    first(recall.getUpdatedByName(), recall.getOperatorName()), "确认召回完成"));
        }
        return fallback;
    }

    public Map<String, Object> lookup(String keyword, String scope) {
        if (keyword == null || keyword.isBlank()) {
            throw new BizException("请输入包条码或批次");
        }
        String kw = keyword.trim();
        LambdaQueryWrapper<CssdPackInstance> qw = new LambdaQueryWrapper<CssdPackInstance>()
                .orderByAsc(CssdPackInstance::getBarcode);
        if ("barcode".equals(scope)) {
            qw.eq(CssdPackInstance::getBarcode, kw);
        } else if ("batch".equals(scope)) {
            qw.eq(CssdPackInstance::getSterLoadNo, kw);
        } else {
            qw.and(x -> x.eq(CssdPackInstance::getBarcode, kw).or().eq(CssdPackInstance::getSterLoadNo, kw));
        }
        List<CssdPackInstance> packs = instanceMapper.selectList(qw);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CssdPackInstance inst : packs) {
            try {
                support.requireOrg(inst.getOrgId());
            } catch (BizException e) {
                continue;
            }
            rows.add(packRow(inst));
        }
        if (rows.isEmpty()) {
            throw new BizException("未找到可召回包：" + kw);
        }
        LinkedHashSet<String> depts = new LinkedHashSet<>();
        for (Map<String, Object> row : rows) {
            String dept = str(row.get("locDeptName"));
            if (!dept.isBlank()) {
                depts.add(dept);
            }
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("keyword", kw);
        data.put("batchNo", rows.get(0).get("batchNo"));
        data.put("packQty", rows.size());
        data.put("deptNames", String.join("、", depts));
        data.put("packs", rows);
        return data;
    }

    @Transactional
    public CssdRecall create(Map<String, Object> body) {
        return save(null, body, isDraft(body));
    }

    @Transactional
    public CssdRecall update(String id, Map<String, Object> body) {
        return save(id, body, isDraft(body));
    }

    @Transactional
    public CssdRecall submit(String id) {
        CssdRecall recall = requireRecall(id);
        if (!"draft".equals(recall.getRecallStatus())) {
            throw new BizException("仅草稿召回可确认发起");
        }
        List<CssdRecallItem> items = items(id);
        if (items.isEmpty()) {
            throw new BizException("请添加涉及包");
        }
        List<CssdPackInstance> packs = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (CssdRecallItem item : items) {
            CssdPackInstance inst = instanceMapper.selectById(item.getInstanceId());
            addPack(packs, seen, inst, item.getBarcode());
        }
        itemMapper.delete(new LambdaQueryWrapper<CssdRecallItem>().eq(CssdRecallItem::getRecallId, recall.getId()));
        insertItems(recall, packs, true);
        recall.setPackQty(packs.size());
        recall.setRecallStatus("processing");
        recall.setRecalledAt(support.now());
        if (recall.getFinalHandle() == null || recall.getFinalHandle().isBlank()) {
            recall.setFinalHandle("待评估后重处理或报废");
        }
        int submitted = recallMapper.update(null, new LambdaUpdateWrapper<CssdRecall>()
                .eq(CssdRecall::getId, recall.getId())
                .eq(CssdRecall::getRecallStatus, "draft")
                .set(CssdRecall::getPackQty, recall.getPackQty())
                .set(CssdRecall::getRecallStatus, "processing")
                .set(CssdRecall::getRecalledAt, recall.getRecalledAt())
                .set(CssdRecall::getFinalHandle, recall.getFinalHandle()));
        if (submitted != 1) {
            throw new BizException("仅草稿召回可确认发起");
        }
        addLog(recall, first(recall.getDutyDeptName(), "供应中心"), "发起召回");
        fillDisplay(recall);
        return recall;
    }

    private CssdRecall save(String id, Map<String, Object> body, boolean draft) {
        LoginUser user = support.user();
        boolean updating = id != null && !id.isBlank();
        CssdRecall recall;
        String orgId;
        if (updating) {
            recall = requireRecall(id);
            if (!"draft".equals(recall.getRecallStatus())) {
                throw new BizException("仅草稿召回可修改");
            }
            orgId = recall.getOrgId();
        } else {
            orgId = support.writeOrgId(user.getOrgId());
            recall = new CssdRecall();
            recall.setId(support.id());
            recall.setOrgId(orgId);
            recall.setOrgCode(support.orgCodeOf(orgId));
            recall.setRecallNo(support.billNo("ZH"));
        }
        String recallName = str(body.get("recallName"));
        if (recallName.isBlank()) {
            throw new BizException("请填写召回名称");
        }
        List<CssdPackInstance> packs = resolvePacks(body);
        if (!draft && packs.isEmpty()) {
            throw new BizException("请添加涉及包");
        }
        recall.setRecallName(recallName);
        recall.setRecallStatus(draft ? "draft" : "processing");
        recall.setRecallType(normalizeType(str(body.get("recallType"))));
        recall.setRecallReason(recall.getRecallType());
        recall.setRiskLevel(normalizeRisk(str(body.get("riskLevel"))));
        recall.setRecallScope(normalizeScope(str(body.get("recallScope"))));
        String batchNo = str(body.get("batchNo"));
        if (batchNo.isBlank() && !packs.isEmpty()) {
            batchNo = first(packs.get(0).getSterLoadNo(), "");
        }
        recall.setBatchNo(batchNo);
        recall.setLoadNo(batchNo);
        fillDutyDept(recall, str(body.get("dutyDeptId")));
        recall.setOccurAt(parseDateTime(str(body.get("occurAt")), support.now()));
        recall.setOperatorId(user.getStaffId());
        recall.setOperatorNo(user.getStaffNo());
        recall.setOperatorName(user.getStaffName());
        recall.setRecalledAt(draft ? recall.getOccurAt() : support.now());
        recall.setRemark(str(body.get("remark")));
        recall.setAttachJson(normalizeAttachJson(body.get("attachJson")));
        recall.setNotifyDeptJson(normalizeAttachJson(body.get("notifyDeptJson")));
        recall.setNotifyMethod(first(str(body.get("notifyMethod")), "站内消息 + 短信"));
        recall.setPackQty(packs.size());
        if (recall.getFinalHandle() == null || recall.getFinalHandle().isBlank()) {
            recall.setFinalHandle("待评估后重处理或报废");
        }
        if (updating) {
            recallMapper.updateById(recall);
            itemMapper.delete(new LambdaQueryWrapper<CssdRecallItem>().eq(CssdRecallItem::getRecallId, recall.getId()));
        } else {
            recallMapper.insert(recall);
        }
        insertItems(recall, packs, !draft);
        if (!draft) {
            addLog(recall, first(recall.getDutyDeptName(), "供应中心"), "发起召回");
        }
        fillDisplay(recall);
        return recall;
    }

    @Transactional
    public CssdRecall close(String id) {
        CssdRecall recall = requireRecall(id);
        if ("closed".equals(normalizeStatus(recall.getRecallStatus()))) {
            throw new BizException("该召回单已闭环");
        }
        LoginUser user = support.user();
        if (recall.getFinalHandle() == null || recall.getFinalHandle().isBlank()) {
            recall.setFinalHandle("待评估后重处理或报废");
        }
        int closed = recallMapper.update(null, new LambdaUpdateWrapper<CssdRecall>()
                .eq(CssdRecall::getId, recall.getId())
                .ne(CssdRecall::getRecallStatus, "closed")
                .set(CssdRecall::getRecallStatus, "closed")
                .set(CssdRecall::getFinalHandle, recall.getFinalHandle())
                .set(CssdRecall::getUpdatedBy, user.getStaffId())
                .set(CssdRecall::getUpdatedByNo, user.getStaffNo())
                .set(CssdRecall::getUpdatedByName, user.getStaffName()));
        if (closed != 1) {
            throw new BizException("该召回单已闭环");
        }
        recall.setRecallStatus("closed");
        recall.setUpdatedBy(user.getStaffId());
        recall.setUpdatedByNo(user.getStaffNo());
        recall.setUpdatedByName(user.getStaffName());
        addLog(recall, first(recall.getDutyDeptName(), "供应中心"), "确认召回完成");
        fillDisplay(recall);
        return recall;
    }

    @Transactional
    public CssdPackInstance confirmReturn(String barcode, String recallId) {
        if (barcode == null || barcode.isBlank()) {
            throw new BizException("请扫描包条码");
        }
        CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getBarcode, barcode.trim())
                .last("LIMIT 1"));
        if (inst == null || !"recalled".equals(inst.getStatus())) {
            throw new BizException("非召回包");
        }
        support.requireOrg(inst.getOrgId());
        CssdRecallItem item = findOpenItem(inst, recallId);
        CssdRecall recall = requireRecall(item.getRecallId());
        if (!"processing".equals(normalizeStatus(recall.getRecallStatus()))) {
            throw new BizException("仅处置中的召回可扫码收回");
        }
        LoginUser user = support.user();
        String fromDept = first(item.getLocDeptName(), inst.getLocDeptName());
        OffsetDateTime now = support.now();
        int itemUpdated = itemMapper.update(null, new LambdaUpdateWrapper<CssdRecallItem>()
                .eq(CssdRecallItem::getId, item.getId())
                .and(w -> w.isNull(CssdRecallItem::getReturnedAt))
                .set(CssdRecallItem::getItemStatus, "isolated")
                .set(CssdRecallItem::getReturnedAt, now)
                .set(CssdRecallItem::getReturnedByName, user.getStaffName())
                .set(CssdRecallItem::getLocDeptName, "供应中心"));
        if (itemUpdated != 1) {
            throw new BizException("该包已收回");
        }
        int instUpdated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getId, inst.getId())
                .eq(CssdPackInstance::getStatus, "recalled")
                .set(CssdPackInstance::getIsolateFlag, 1)
                .set(CssdPackInstance::getIsolateAt, now)
                .set(CssdPackInstance::getIsolateStaffId, user.getStaffId())
                .set(CssdPackInstance::getIsolateStaffNo, user.getStaffNo())
                .set(CssdPackInstance::getIsolateStaffName, user.getStaffName())
                .set(CssdPackInstance::getLocDeptName, "供应中心"));
        if (instUpdated != 1) {
            throw new BizException("包状态已变化，不能确认收回: " + inst.getBarcode());
        }
        inst.setIsolateFlag(1);
        inst.setIsolateAt(now);
        inst.setIsolateStaffId(user.getStaffId());
        inst.setIsolateStaffNo(user.getStaffNo());
        inst.setIsolateStaffName(user.getStaffName());
        inst.setLocDeptName("供应中心");
        addLog(recall, first(fromDept, "供应中心"), "确认停用并退回");
        return inst;
    }

    private CssdRecallItem findOpenItem(CssdPackInstance inst, String recallId) {
        LambdaQueryWrapper<CssdRecallItem> qw = new LambdaQueryWrapper<CssdRecallItem>()
                .eq(CssdRecallItem::getInstanceId, inst.getId())
                .orderByDesc(CssdRecallItem::getCreatedAt)
                .last("LIMIT 1");
        if (recallId != null && !recallId.isBlank()) {
            qw.eq(CssdRecallItem::getRecallId, recallId.trim());
        }
        CssdRecallItem item = itemMapper.selectOne(qw);
        if (item == null) {
            throw new BizException("该包不在召回明细中");
        }
        if (item.getOrgId() != null && !item.getOrgId().isBlank()) {
            support.requireOrg(item.getOrgId());
        }
        if ("isolated".equals(item.getItemStatus()) && item.getReturnedAt() != null) {
            throw new BizException("该包已收回");
        }
        return item;
    }

    private List<CssdPackInstance> resolvePacks(Map<String, Object> body) {
        Set<String> keys = new LinkedHashSet<>();
        Object raw = body.get("barcodes");
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                if (o != null && !String.valueOf(o).isBlank()) {
                    keys.add(String.valueOf(o).trim());
                }
            }
        }
        String batchNo = str(body.get("batchNo"));
        List<CssdPackInstance> packs = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        if (!keys.isEmpty()) {
            for (String barcode : keys) {
                CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                        .eq(CssdPackInstance::getBarcode, barcode)
                        .last("LIMIT 1"));
                addPack(packs, seen, inst, barcode);
            }
        } else if (!batchNo.isBlank()) {
            List<CssdPackInstance> found = instanceMapper.selectList(new LambdaQueryWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getSterLoadNo, batchNo));
            for (CssdPackInstance inst : found) {
                addPack(packs, seen, inst, batchNo);
            }
        }
        return packs;
    }

    private void addPack(List<CssdPackInstance> packs, Set<String> seen, CssdPackInstance inst, String key) {
        if (inst == null) {
            throw new BizException("未找到包：" + key);
        }
        support.requireOrg(inst.getOrgId());
        if (!seen.add(inst.getId())) {
            return;
        }
        if ("recalled".equals(inst.getStatus())) {
            throw new BizException("包已召回：" + inst.getBarcode());
        }
        if (!RECALLABLE.contains(inst.getStatus()) && (inst.getExpireDate() == null
                || !inst.getExpireDate().isBefore(LocalDate.now()))) {
            throw new BizException("当前状态不可召回：" + inst.getBarcode());
        }
        packs.add(inst);
    }

    private void insertItems(CssdRecall recall, List<CssdPackInstance> packs, boolean markRecalled) {
        int line = 1;
        for (CssdPackInstance inst : packs) {
            CssdRecallItem ri = new CssdRecallItem();
            ri.setId(support.id());
            ri.setRecallId(recall.getId());
            ri.setRecallNo(recall.getRecallNo());
            ri.setLineNo(line++);
            ri.setInstanceId(inst.getId());
            ri.setBarcode(inst.getBarcode());
            ri.setTemplateId(inst.getTemplateId());
            ri.setTemplateCode(inst.getTemplateCode());
            ri.setTemplateName(inst.getTemplateName());
            ri.setLocDeptId(inst.getLocDeptId());
            ri.setLocDeptCode(inst.getLocDeptCode());
            ri.setLocDeptName(inst.getLocDeptName());
            ri.setLocCampusId(inst.getLocCampusId());
            ri.setLocCampusCode(inst.getLocCampusCode());
            ri.setLocCampusName(inst.getLocCampusName());
            boolean used = "used".equals(inst.getStatus()) || "pre_checked".equals(inst.getStatus());
            ri.setUsedFlag(used ? 1 : 0);
            ri.setPatientNo(inst.getPatientNo());
            ri.setPatientName(inst.getPatientName());
            ri.setBedNo(inst.getBedNo());
            ri.setSurgeonId(inst.getSurgeonId());
            ri.setSurgeonNo(inst.getSurgeonNo());
            ri.setSurgeonName(inst.getSurgeonName());
            snapshotItem(recall, ri, inst, markRecalled);
            itemMapper.insert(ri);
            if (markRecalled) {
                isolatePack(inst);
            }
        }
    }

    public void snapshotItem(CssdRecall recall, CssdRecallItem ri, CssdPackInstance inst, boolean markRecalled) {
        ri.setOrgId(recall.getOrgId());
        ri.setOrgCode(recall.getOrgCode());
        ri.setBatchNo(first(inst.getSterLoadNo(), recall.getBatchNo()));
        ri.setSterilizeDate(inst.getSterilizeDate());
        ri.setExpireDate(inst.getExpireDate());
        if (markRecalled) {
            ri.setItemStatus(inCssd(inst) ? "isolated" : "pending");
        }
    }

    public void isolatePack(CssdPackInstance inst) {
        LoginUser user = support.user();
        OffsetDateTime now = support.now();
        int updated = instanceMapper.update(null, new LambdaUpdateWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getId, inst.getId())
                .in(CssdPackInstance::getStatus, RECALLABLE)
                .set(CssdPackInstance::getStatus, "recalled")
                .set(CssdPackInstance::getIsolateFlag, 1)
                .set(CssdPackInstance::getIsolateAt, now)
                .set(CssdPackInstance::getIsolateStaffId, user.getStaffId())
                .set(CssdPackInstance::getIsolateStaffNo, user.getStaffNo())
                .set(CssdPackInstance::getIsolateStaffName, user.getStaffName()));
        if (updated != 1) {
            throw new BizException("包状态已变化，不能召回: " + inst.getBarcode());
        }
        inst.setStatus("recalled");
        inst.setIsolateFlag(1);
        inst.setIsolateAt(now);
        inst.setIsolateStaffId(user.getStaffId());
        inst.setIsolateStaffNo(user.getStaffNo());
        inst.setIsolateStaffName(user.getStaffName());
    }

    public void addLog(CssdRecall recall, String deptName, String actionText) {
        LoginUser user = support.user();
        CssdRecallLog log = new CssdRecallLog();
        log.setId(support.id());
        log.setOrgId(recall.getOrgId());
        log.setOrgCode(recall.getOrgCode());
        log.setRecallId(recall.getId());
        log.setRecallNo(recall.getRecallNo());
        log.setOccurredAt(support.now());
        log.setDeptName(first(deptName, first(recall.getDutyDeptName(), "供应中心")));
        log.setStaffId(user.getStaffId());
        log.setStaffNo(user.getStaffNo());
        log.setStaffName(user.getStaffName());
        log.setActionText(actionText);
        logMapper.insert(log);
    }

    private void fillItemDisplay(CssdRecall recall, CssdRecallItem item) {
        CssdPackInstance inst = item.getInstanceId() == null ? null : instanceMapper.selectById(item.getInstanceId());
        if (inst != null) {
            try {
                support.requireOrg(inst.getOrgId());
            } catch (BizException e) {
                inst = null;
            }
        }
        if (item.getBatchNo() == null || item.getBatchNo().isBlank()) {
            item.setBatchNo(inst != null ? first(inst.getSterLoadNo(), recall.getBatchNo()) : recall.getBatchNo());
        }
        if (item.getSterilizeDate() == null && inst != null) {
            item.setSterilizeDate(inst.getSterilizeDate());
        }
        if (item.getExpireDate() == null && inst != null) {
            item.setExpireDate(inst.getExpireDate());
        }
        boolean isolated = "isolated".equals(item.getItemStatus())
                || (item.getItemStatus() == null || item.getItemStatus().isBlank())
                && inst != null && inCssdAfterRecall(inst);
        if (item.getItemStatus() == null || item.getItemStatus().isBlank()) {
            item.setItemStatus(isolated ? "isolated" : "pending");
        }
        item.setItemStatusLabel("isolated".equals(item.getItemStatus()) ? "已隔离" : "待召回");
        if ("isolated".equals(item.getItemStatus())) {
            item.setCurrentLocName(first(item.getLocDeptName(), inst == null ? "" : inst.getLocDeptName()));
        } else if (inst != null) {
            item.setCurrentLocName(first(inst.getLocDeptName(), item.getLocDeptName()));
        } else {
            item.setCurrentLocName(item.getLocDeptName());
        }
        if ("draft".equals(normalizeStatus(recall.getRecallStatus()))) {
            item.setItemStatusLabel("-");
        }
    }

    private boolean inCssd(CssdPackInstance inst) {
        String status = inst.getStatus();
        if ("stored".equals(status) || "released".equals(status)) {
            return true;
        }
        String loc = inst.getLocDeptName();
        return loc != null && loc.contains("供应");
    }

    private boolean inCssdAfterRecall(CssdPackInstance inst) {
        if (inst.getIsolateFlag() != null && inst.getIsolateFlag() == 1) {
            String loc = inst.getLocDeptName();
            return loc == null || loc.isBlank() || loc.contains("供应");
        }
        return inCssd(inst);
    }

    private CssdRecallLog synthLog(CssdRecall recall, OffsetDateTime at, String dept, String staff, String action) {
        CssdRecallLog log = new CssdRecallLog();
        log.setId(recall.getId() + "-" + action);
        log.setRecallId(recall.getId());
        log.setRecallNo(recall.getRecallNo());
        log.setOccurredAt(at);
        log.setDeptName(dept);
        log.setStaffName(staff);
        log.setActionText(action);
        return log;
    }

    private void fillDutyDept(CssdRecall recall, String deptId) {
        if (deptId == null || deptId.isBlank()) {
            recall.setDutyDeptName("供应中心");
            return;
        }
        CssdDept dept = support.dept(deptId);
        recall.setDutyDeptId(dept.getId());
        recall.setDutyDeptCode(dept.getDeptCode());
        recall.setDutyDeptName(dept.getDeptName());
    }

    private CssdRecall requireRecall(String id) {
        CssdRecall recall = recallMapper.selectById(id);
        if (recall == null) {
            throw new BizException("召回单不存在");
        }
        support.requireOrg(recall.getOrgId());
        return recall;
    }

    private void fillDisplay(CssdRecall row) {
        if (row.getRecallName() == null || row.getRecallName().isBlank()) {
            row.setRecallName("bio_fail".equals(row.getRecallReason()) ? "生物监测不合格召回" : "召回单");
        }
        if (row.getRecallType() == null || row.getRecallType().isBlank()) {
            row.setRecallType("bio_fail".equals(row.getRecallReason()) ? "bio_fail" : "ster_abnormal");
        }
        if (row.getRiskLevel() == null || row.getRiskLevel().isBlank()) {
            row.setRiskLevel("high");
        }
        if (row.getBatchNo() == null || row.getBatchNo().isBlank()) {
            row.setBatchNo(row.getLoadNo());
        }
        if (row.getDutyDeptName() == null || row.getDutyDeptName().isBlank()) {
            row.setDutyDeptName("供应中心");
        }
        if (row.getRecallScope() == null || row.getRecallScope().isBlank()) {
            row.setRecallScope("batch");
        }
        if (row.getOccurAt() == null) {
            row.setOccurAt(row.getRecalledAt() != null ? row.getRecalledAt() : row.getCreatedAt());
        }
        if (row.getNotifyMethod() == null || row.getNotifyMethod().isBlank()) {
            row.setNotifyMethod("站内消息 + 短信");
        }
        if (row.getFinalHandle() == null || row.getFinalHandle().isBlank()) {
            row.setFinalHandle("待评估后重处理或报废");
        }
        row.setRecallStatus(normalizeStatus(row.getRecallStatus()));
        if (row.getPackQty() == null) {
            Long n = itemMapper.selectCount(new LambdaQueryWrapper<CssdRecallItem>()
                    .eq(CssdRecallItem::getRecallId, row.getId()));
            row.setPackQty(n == null ? 0 : n.intValue());
        }
        if (row.getRecalledAt() == null) {
            row.setRecalledAt(row.getCreatedAt());
        }
    }

    private Map<String, Object> packRow(CssdPackInstance inst) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", inst.getId());
        row.put("instanceId", inst.getId());
        row.put("barcode", inst.getBarcode());
        row.put("templateName", inst.getTemplateName());
        row.put("batchNo", inst.getSterLoadNo());
        row.put("expireDate", inst.getExpireDate());
        row.put("status", inst.getStatus());
        row.put("locDeptName", inst.getLocDeptName());
        return row;
    }

    private String normalizeType(String raw) {
        return switch (raw) {
            case "ster_abnormal", "expire_warn", "pack_defect", "bio_fail" -> raw;
            default -> throw new BizException("请选择召回类型");
        };
    }

    private String normalizeRisk(String raw) {
        return switch (raw) {
            case "high", "mid", "low" -> raw;
            default -> throw new BizException("请选择风险等级");
        };
    }

    private String normalizeStatus(String raw) {
        if ("draft".equals(raw)) {
            return "draft";
        }
        if (raw == null || raw.isBlank() || "submitted".equals(raw) || "processing".equals(raw)) {
            return "processing";
        }
        if ("closed".equals(raw) || "done".equals(raw)) {
            return "closed";
        }
        return raw;
    }

    private String normalizeScope(String raw) {
        return "barcode".equals(raw) ? "barcode" : "batch";
    }

    private boolean isDraft(Map<String, Object> body) {
        Object raw = body == null ? null : body.get("draft");
        return Boolean.TRUE.equals(raw) || "true".equalsIgnoreCase(String.valueOf(raw)) || "1".equals(String.valueOf(raw));
    }

    private String normalizeAttachJson(Object raw) {
        if (raw == null) {
            return "[]";
        }
        String text = String.valueOf(raw).trim();
        if (text.isBlank() || "null".equals(text)) {
            return "[]";
        }
        if (text.length() > 8_000_000) {
            throw new BizException("附件内容过大");
        }
        if (!(text.startsWith("[") && text.endsWith("]"))) {
            throw new BizException("附件格式无效");
        }
        return text;
    }

    private OffsetDateTime parseDateTime(String raw, OffsetDateTime fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String text = raw.trim().replace('T', ' ');
        try {
            if (text.length() <= 10) {
                return LocalDate.parse(text).atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
            }
            DateTimeFormatter fmt = text.length() > 16
                    ? DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                    : DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            return LocalDateTime.parse(text.substring(0, Math.min(text.length(), 19)), fmt)
                    .atZone(ZoneId.systemDefault()).toOffsetDateTime();
        } catch (DateTimeParseException e) {
            return fallback;
        }
    }

    private OffsetDateTime parseStart(String raw) {
        return LocalDate.parse(raw.trim().substring(0, 10)).atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private String first(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        return b == null ? "" : b;
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }
}
