package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cssd.common.BizException;
import com.cssd.common.PageQuery;
import com.cssd.infra.entity.CssdAdverseBill;
import com.cssd.infra.entity.CssdAdverseItem;
import com.cssd.infra.entity.CssdDept;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.mapper.CssdAdverseBillMapper;
import com.cssd.infra.mapper.CssdAdverseItemMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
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
import java.util.List;
import java.util.Map;

@Service
public class AdverseEventService {
    private final FlowSupport support;
    private final CssdAdverseBillMapper billMapper;
    private final CssdAdverseItemMapper itemMapper;
    private final CssdPackInstanceMapper instanceMapper;

    public AdverseEventService(FlowSupport support, CssdAdverseBillMapper billMapper,
                               CssdAdverseItemMapper itemMapper, CssdPackInstanceMapper instanceMapper) {
        this.support = support;
        this.billMapper = billMapper;
        this.itemMapper = itemMapper;
        this.instanceMapper = instanceMapper;
    }

    public Page<CssdAdverseBill> list(PageQuery q) {
        QueryWrapper<CssdAdverseBill> w = new QueryWrapper<CssdAdverseBill>().orderByDesc("created_at");
        support.applyListFilter(w);
        String kind = q == null ? null : q.getKind();
        if ("approve".equals(kind)) {
            w.in("bill_status", "submitted", "approved", "rejected", "voided");
        } else if ("ledger".equals(kind)) {
            w.eq("bill_status", "approved");
        }
        long page = q == null || q.getPage() < 1 ? 1 : q.getPage();
        long size = q == null || q.getSize() < 1 ? 20 : q.getSize();
        return billMapper.selectPage(new Page<>(page, size), w);
    }

    public List<CssdAdverseItem> items(String billId) {
        CssdAdverseBill bill = requireBill(billId);
        return itemMapper.selectList(new LambdaQueryWrapper<CssdAdverseItem>()
                .eq(CssdAdverseItem::getBillId, bill.getId())
                .orderByAsc(CssdAdverseItem::getLineNo));
    }

    public Map<String, Object> lookupPack(String barcode) {
        if (barcode == null || barcode.isBlank()) {
            throw new BizException("请输入包条码");
        }
        CssdPackInstance inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getBarcode, barcode.trim())
                .last("LIMIT 1"));
        if (inst == null) {
            throw new BizException("未找到包：" + barcode.trim());
        }
        support.requireOrg(inst.getOrgId());
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", inst.getId());
        row.put("instanceId", inst.getId());
        row.put("barcode", inst.getBarcode());
        row.put("templateId", inst.getTemplateId());
        row.put("templateCode", inst.getTemplateCode());
        row.put("templateName", inst.getTemplateName());
        row.put("packCategory", inst.getPackCategory());
        row.put("sterBatch", first(inst.getSterLoadNo(), inst.getDeviceNo()));
        row.put("expireDate", inst.getExpireDate());
        return row;
    }

    @Transactional
    public CssdAdverseBill save(Map<String, Object> body) {
        LoginUser user = support.user();
        String id = str(body.get("id"));
        boolean updating = id != null && !id.isBlank();
        CssdAdverseBill bill;
        String orgId;
        if (updating) {
            bill = requireEditable(id);
            orgId = bill.getOrgId();
        } else {
            orgId = support.writeOrgId(user.getOrgId());
            bill = new CssdAdverseBill();
            bill.setId(support.id());
            bill.setOrgId(orgId);
            bill.setOrgCode(support.orgCodeOf(orgId));
            bill.setBillNo("AE-" + support.billNo("AE").substring(2));
            bill.setBillStatus("draft");
        }
        fillDept(bill, str(body.get("deptId")));
        bill.setEventType(normalizeType(str(body.get("eventType"))));
        bill.setEventStage(normalizeStage(str(body.get("eventStage"))));
        bill.setSeverity(normalizeSeverity(str(body.get("severity"))));
        bill.setOccurredAt(parseDateTime(str(body.get("occurredAt")), support.now()));
        bill.setReportedAt(parseDateTime(str(body.get("reportedAt")), support.now()));
        bill.setFoundAt(parseDateTime(str(body.get("foundAt")), bill.getReportedAt()));
        bill.setOccurPlace(str(body.get("occurPlace")));
        bill.setReporterId(user.getStaffId());
        bill.setReporterNo(user.getStaffNo());
        bill.setReporterName(user.getStaffName());
        bill.setPatientName(str(body.get("patientName")));
        bill.setPatientNo(str(body.get("patientNo")));
        bill.setSurgeryName(str(body.get("surgeryName")));
        bill.setSurgeryRoom(str(body.get("surgeryRoom")));
        bill.setSurgerySeq(str(body.get("surgerySeq")));
        bill.setEventDesc(str(body.get("eventDesc")));
        bill.setImmediateAction(str(body.get("immediateAction")));
        bill.setAttachJson(normalizeAttachJson(body.get("attachJson")));
        bill.setRemark(str(body.get("remark")));
        if (bill.getEventType() == null || bill.getEventType().isBlank()) {
            throw new BizException("请选择事件类型");
        }
        if (bill.getEventDesc() == null || bill.getEventDesc().isBlank()) {
            throw new BizException("请填写事件描述");
        }
        List<Map<String, Object>> items = itemsOf(body);
        bill.setQty(items.size());
        if (updating) {
            billMapper.updateById(bill);
            itemMapper.delete(new LambdaQueryWrapper<CssdAdverseItem>().eq(CssdAdverseItem::getBillId, bill.getId()));
        } else {
            billMapper.insert(bill);
        }
        insertItems(bill, items);
        return bill;
    }

    @Transactional
    public CssdAdverseBill submit(String id) {
        CssdAdverseBill bill = requireEditable(id);
        if (bill.getEventDesc() == null || bill.getEventDesc().isBlank()) {
            throw new BizException("请填写事件描述");
        }
        LoginUser user = support.user();
        OffsetDateTime submittedAt = support.now();
        int submitted = billMapper.update(null, new LambdaUpdateWrapper<CssdAdverseBill>()
                .eq(CssdAdverseBill::getId, bill.getId())
                .in(CssdAdverseBill::getBillStatus, "draft", "rejected")
                .set(CssdAdverseBill::getBillStatus, "submitted")
                .set(CssdAdverseBill::getSubmittedAt, submittedAt)
                .set(CssdAdverseBill::getUpdatedBy, user.getStaffId())
                .set(CssdAdverseBill::getUpdatedByNo, user.getStaffNo())
                .set(CssdAdverseBill::getUpdatedByName, user.getStaffName()));
        if (submitted != 1) {
            throw new BizException("仅未提交或已驳回不良事件可提交");
        }
        bill.setBillStatus("submitted");
        bill.setSubmittedAt(submittedAt);
        return bill;
    }

    @Transactional
    public CssdAdverseBill approve(String id, Map<String, Object> body) {
        CssdAdverseBill bill = requireBill(id);
        if (!"submitted".equals(bill.getBillStatus())) {
            throw new BizException("仅待审批不良事件可审批");
        }
        String result = str(body == null ? null : body.get("approveResult"));
        if (!"pass".equals(result) && !"reject".equals(result)) {
            throw new BizException("请选择审批结论");
        }
        LoginUser user = support.user();
        OffsetDateTime now = support.now();
        bill.setApproveResult(result);
        bill.setApproveStaffId(user.getStaffId());
        bill.setApproveStaffNo(user.getStaffNo());
        String approveName = body == null ? null : str(body.get("approveStaffName"));
        bill.setApproveStaffName(approveName == null || approveName.isBlank() ? user.getStaffName() : approveName.trim());
        bill.setApprovedAt(parseDateTime(body == null ? null : str(body.get("approvedAt")), now));
        bill.setApproveRemark(body == null ? null : str(body.get("approveRemark")));
        bill.setCauseAnalysis(body == null ? null : str(body.get("causeAnalysis")));
        bill.setCapaAction(body == null ? null : str(body.get("capaAction")));
        String toStatus = "pass".equals(result) ? "approved" : "rejected";
        int approved = billMapper.update(null, new LambdaUpdateWrapper<CssdAdverseBill>()
                .eq(CssdAdverseBill::getId, bill.getId())
                .eq(CssdAdverseBill::getBillStatus, "submitted")
                .set(CssdAdverseBill::getApproveResult, result)
                .set(CssdAdverseBill::getApproveStaffId, user.getStaffId())
                .set(CssdAdverseBill::getApproveStaffNo, user.getStaffNo())
                .set(CssdAdverseBill::getApproveStaffName, bill.getApproveStaffName())
                .set(CssdAdverseBill::getApprovedAt, bill.getApprovedAt())
                .set(CssdAdverseBill::getApproveRemark, bill.getApproveRemark())
                .set(CssdAdverseBill::getCauseAnalysis, bill.getCauseAnalysis())
                .set(CssdAdverseBill::getCapaAction, bill.getCapaAction())
                .set(CssdAdverseBill::getBillStatus, toStatus)
                .set(CssdAdverseBill::getUpdatedBy, user.getStaffId())
                .set(CssdAdverseBill::getUpdatedByNo, user.getStaffNo())
                .set(CssdAdverseBill::getUpdatedByName, user.getStaffName()));
        if (approved != 1) {
            throw new BizException("仅待审批不良事件可审批");
        }
        bill.setBillStatus(toStatus);
        bill.setUpdatedBy(user.getStaffId());
        bill.setUpdatedByNo(user.getStaffNo());
        bill.setUpdatedByName(user.getStaffName());
        return bill;
    }

    @Transactional
    public void delete(String id) {
        CssdAdverseBill bill = requireEditable(id);
        itemMapper.delete(new LambdaQueryWrapper<CssdAdverseItem>().eq(CssdAdverseItem::getBillId, bill.getId()));
        billMapper.deleteById(bill.getId());
    }

    @Transactional
    public CssdAdverseBill voidBill(String id) {
        CssdAdverseBill bill = requireBill(id);
        if ("voided".equals(bill.getBillStatus())) {
            throw new BizException("该不良事件已作废");
        }
        if (!"submitted".equals(bill.getBillStatus()) && !"rejected".equals(bill.getBillStatus())) {
            throw new BizException("仅待审批或已驳回不良事件可作废");
        }
        LoginUser user = support.user();
        int voided = billMapper.update(null, new LambdaUpdateWrapper<CssdAdverseBill>()
                .eq(CssdAdverseBill::getId, bill.getId())
                .in(CssdAdverseBill::getBillStatus, "submitted", "rejected")
                .set(CssdAdverseBill::getBillStatus, "voided")
                .set(CssdAdverseBill::getUpdatedBy, user.getStaffId())
                .set(CssdAdverseBill::getUpdatedByNo, user.getStaffNo())
                .set(CssdAdverseBill::getUpdatedByName, user.getStaffName()));
        if (voided != 1) {
            throw new BizException("仅待审批或已驳回不良事件可作废");
        }
        bill.setBillStatus("voided");
        return bill;
    }

    private void insertItems(CssdAdverseBill bill, List<Map<String, Object>> items) {
        int line = 1;
        for (Map<String, Object> row : items) {
            CssdPackInstance inst = resolveInstance(str(row.get("instanceId")), str(row.get("barcode")));
            support.requireOrg(inst.getOrgId());
            CssdAdverseItem item = new CssdAdverseItem();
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
            item.setSterBatch(first(inst.getSterLoadNo(), inst.getDeviceNo()));
            item.setExpireDate(inst.getExpireDate());
            item.setQty(1);
            itemMapper.insert(item);
        }
    }

    private CssdPackInstance resolveInstance(String instanceId, String barcode) {
        CssdPackInstance inst = null;
        if (instanceId != null && !instanceId.isBlank()) {
            inst = instanceMapper.selectById(instanceId);
        }
        if (inst == null && barcode != null && !barcode.isBlank()) {
            inst = instanceMapper.selectOne(new LambdaQueryWrapper<CssdPackInstance>()
                    .eq(CssdPackInstance::getBarcode, barcode.trim())
                    .last("LIMIT 1"));
        }
        if (inst == null) {
            throw new BizException("包不存在");
        }
        return inst;
    }

    private void fillDept(CssdAdverseBill bill, String deptId) {
        if (deptId == null || deptId.isBlank()) {
            throw new BizException("请选择发生科室");
        }
        CssdDept dept = support.dept(deptId);
        bill.setDeptId(dept.getId());
        bill.setDeptCode(dept.getDeptCode());
        bill.setDeptName(dept.getDeptName());
    }

    private CssdAdverseBill requireBill(String id) {
        CssdAdverseBill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BizException("不良事件不存在");
        }
        support.requireOrg(bill.getOrgId());
        return bill;
    }

    private CssdAdverseBill requireEditable(String id) {
        CssdAdverseBill bill = requireBill(id);
        if (!"draft".equals(bill.getBillStatus()) && !"rejected".equals(bill.getBillStatus())) {
            throw new BizException("仅未提交或已驳回不良事件可修改");
        }
        return bill;
    }

    private String normalizeType(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        return switch (raw) {
            case "wet", "pack_break", "label", "missing", "ster_fail", "bio_fail",
                    "expired", "dist_error", "wash_fail", "other" -> raw;
            default -> throw new BizException("事件类型无效");
        };
    }

    private String normalizeStage(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        return switch (raw) {
            case "recycle", "wash", "pack", "ster", "store", "dist", "use" -> raw;
            default -> throw new BizException("发生环节无效");
        };
    }

    private String normalizeSeverity(String raw) {
        if (raw == null || raw.isBlank()) {
            return "III";
        }
        return switch (raw) {
            case "I", "II", "III", "IV" -> raw;
            case "normal" -> "III";
            case "serious" -> "II";
            case "major" -> "I";
            default -> throw new BizException("不良事件等级无效");
        };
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

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> itemsOf(Map<String, Object> body) {
        Object raw = body == null ? null : body.get("items");
        if (!(raw instanceof List<?> list)) {
            return List.of();
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (Object o : list) {
            if (o instanceof Map<?, ?> m) {
                items.add((Map<String, Object>) m);
            }
        }
        return items;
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
