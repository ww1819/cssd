package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.cssd.infra.entity.CssdApplyBill;
import com.cssd.infra.entity.CssdApplyItem;
import com.cssd.infra.entity.CssdDistBill;
import com.cssd.infra.entity.CssdDistItem;
import com.cssd.infra.entity.CssdInstrument;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPackTemplate;
import com.cssd.infra.entity.CssdPackTemplateItem;
import com.cssd.infra.entity.CssdReturnBill;
import com.cssd.infra.entity.CssdReturnItem;
import com.cssd.infra.mapper.CssdApplyBillMapper;
import com.cssd.infra.mapper.CssdApplyItemMapper;
import com.cssd.infra.mapper.CssdDistBillMapper;
import com.cssd.infra.mapper.CssdDistItemMapper;
import com.cssd.infra.mapper.CssdInstrumentMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackTemplateItemMapper;
import com.cssd.infra.mapper.CssdPackTemplateMapper;
import com.cssd.infra.mapper.CssdReturnBillMapper;
import com.cssd.infra.mapper.CssdReturnItemMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ApplyQueryService {
    private final FlowSupport support;
    private final CssdApplyBillMapper applyBillMapper;
    private final CssdApplyItemMapper applyItemMapper;
    private final CssdDistBillMapper distBillMapper;
    private final CssdDistItemMapper distItemMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final CssdPackTemplateMapper templateMapper;
    private final CssdPackTemplateItemMapper templateItemMapper;
    private final CssdInstrumentMapper instrumentMapper;
    private final CssdReturnBillMapper returnBillMapper;
    private final CssdReturnItemMapper returnItemMapper;

    public ApplyQueryService(FlowSupport support, CssdApplyBillMapper applyBillMapper, CssdApplyItemMapper applyItemMapper,
                             CssdDistBillMapper distBillMapper, CssdDistItemMapper distItemMapper,
                             CssdPackInstanceMapper instanceMapper, CssdPackTemplateMapper templateMapper,
                             CssdPackTemplateItemMapper templateItemMapper, CssdInstrumentMapper instrumentMapper,
                             CssdReturnBillMapper returnBillMapper, CssdReturnItemMapper returnItemMapper) {
        this.support = support;
        this.applyBillMapper = applyBillMapper;
        this.applyItemMapper = applyItemMapper;
        this.distBillMapper = distBillMapper;
        this.distItemMapper = distItemMapper;
        this.instanceMapper = instanceMapper;
        this.templateMapper = templateMapper;
        this.templateItemMapper = templateItemMapper;
        this.instrumentMapper = instrumentMapper;
        this.returnBillMapper = returnBillMapper;
        this.returnItemMapper = returnItemMapper;
    }

    public Map<String, Object> query() {
        List<Map<String, Object>> detail = buildDetail();
        List<Map<String, Object>> summary = buildSummary(detail);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("detail", detail);
        out.put("summary", summary);
        return out;
    }

    private List<Map<String, Object>> buildDetail() {
        QueryWrapper<CssdApplyBill> bw = new QueryWrapper<CssdApplyBill>().orderByDesc("created_at");
        support.applyListFilter(bw);
        List<CssdApplyBill> bills = applyBillMapper.selectList(bw);
        Map<String, CssdDistBill> distById = loadDistBills();
        Map<String, List<CssdDistItem>> distByApply = loadDistItems();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CssdApplyBill bill : bills) {
            if (isWarehouseBill(bill)) {
                continue;
            }
            List<CssdApplyItem> items = applyItemMapper.selectList(new LambdaQueryWrapper<CssdApplyItem>()
                    .eq(CssdApplyItem::getBillId, bill.getId())
                    .orderByAsc(CssdApplyItem::getLineNo));
            List<CssdDistItem> issued = distByApply.getOrDefault(bill.getId(), List.of());
            if (!issued.isEmpty()) {
                for (CssdDistItem di : issued) {
                    rows.add(detailRow(bill, di, distById.get(di.getBillId())));
                }
                continue;
            }
            for (CssdApplyItem item : items) {
                rows.add(pendingRow(bill, item));
            }
        }
        return rows;
    }

    private Map<String, Object> detailRow(CssdApplyBill bill, CssdDistItem di, CssdDistBill dist) {
        CssdPackInstance inst = di.getInstanceId() == null ? null : instanceMapper.selectById(di.getInstanceId());
        if (inst != null) {
            support.requireOrg(inst.getOrgId());
        }
        Map<String, Object> row = baseBill(bill);
        row.put("id", di.getId());
        row.put("templateId", first(di.getTemplateId(), inst == null ? null : inst.getTemplateId()));
        row.put("barcode", first(di.getBarcode(), inst == null ? null : inst.getBarcode()));
        row.put("templateCode", first(di.getTemplateCode(), inst == null ? null : inst.getTemplateCode()));
        row.put("templateName", first(di.getTemplateName(), inst == null ? null : inst.getTemplateName()));
        row.put("sterBatch", inst == null ? first(di.getLoadNo(), di.getDeviceNo()) : first(inst.getSterLoadNo(), inst.getDeviceNo()));
        row.put("expireDate", di.getExpireDate() != null ? di.getExpireDate().toString()
                : (inst != null && inst.getExpireDate() != null ? inst.getExpireDate().toString() : ""));
        row.put("qty", 1);
        row.put("distDate", dateOf(dist == null ? null : dist.getDistAt()));
        boolean received = inst != null && inst.getStatus() != null && !"distributed".equals(inst.getStatus());
        if (received && dist != null && dist.getReceivedAt() != null) {
            row.put("receiveDate", dateOf(dist.getReceivedAt()));
            row.put("receiverName", nvl(dist.getReceiverName()));
        } else if (received && inst != null) {
            row.put("receiveDate", dateOf(inst.getUpdatedAt()));
            row.put("receiverName", nvl(inst.getUpdatedByName()));
        } else {
            row.put("receiveDate", "");
            row.put("receiverName", "");
        }
        return row;
    }

    private Map<String, Object> pendingRow(CssdApplyBill bill, CssdApplyItem item) {
        Map<String, Object> row = baseBill(bill);
        row.put("id", item.getId());
        row.put("templateId", nvl(item.getTemplateId()));
        row.put("barcode", "");
        row.put("templateCode", nvl(item.getTemplateCode()));
        row.put("templateName", nvl(item.getTemplateName()));
        row.put("sterBatch", "");
        row.put("expireDate", "");
        row.put("qty", item.getQty() == null ? 0 : item.getQty());
        row.put("distDate", "");
        row.put("receiveDate", "");
        row.put("receiverName", "");
        return row;
    }

    private Map<String, Object> baseBill(CssdApplyBill bill) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("applyBillId", bill.getId());
        row.put("billNo", nvl(bill.getBillNo()));
        row.put("applyDate", dateOf(bill.getSubmittedAt() != null ? bill.getSubmittedAt() : bill.getCreatedAt()));
        row.put("applyType", bill.getUrgentFlag() != null && bill.getUrgentFlag() == 1 ? "加急" : "普通");
        row.put("deptId", nvl(bill.getDeptId()));
        row.put("deptName", nvl(bill.getDeptName()));
        row.put("billStatus", nvl(bill.getBillStatus()));
        row.put("statusLabel", statusLabel(bill.getBillStatus()));
        return row;
    }

    private List<Map<String, Object>> buildSummary(List<Map<String, Object>> detail) {
        Map<String, Integer> returnQty = loadReturnQty();
        Map<String, CssdPackTemplate> templates = new HashMap<>();
        Map<String, BigDecimal> prices = new HashMap<>();
        Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> row : detail) {
            String templateId = str(row.get("templateId"));
            if (templateId == null || templateId.isBlank()) {
                continue;
            }
            Map<String, Object> sum = grouped.computeIfAbsent(templateId, id -> {
                CssdPackTemplate tpl = templates.computeIfAbsent(id, templateMapper::selectById);
                if (tpl != null) {
                    support.requireOrg(tpl.getOrgId());
                }
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", id);
                m.put("templateId", id);
                m.put("templateCode", tpl == null ? nvl(str(row.get("templateCode"))) : nvl(tpl.getTemplateCode()));
                m.put("templateName", tpl == null ? nvl(str(row.get("templateName"))) : nvl(tpl.getTemplateName()));
                m.put("packSpec", tpl == null ? "" : nvl(tpl.getMaterialName()));
                m.put("sterMethod", sterLabel(tpl == null ? null : tpl.getSterMethod()));
                m.put("issueQty", 0);
                m.put("returnQty", returnQty.getOrDefault(id, 0));
                m.put("unitPrice", prices.computeIfAbsent(id, this::templatePrice));
                return m;
            });
            if (str(row.get("barcode")) != null && !str(row.get("barcode")).isBlank()) {
                sum.put("issueQty", ((Integer) sum.get("issueQty")) + intOf(row.get("qty"), 1));
            }
        }
        int totalNet = 0;
        for (Map<String, Object> sum : grouped.values()) {
            int issue = (Integer) sum.get("issueQty");
            int ret = (Integer) sum.get("returnQty");
            int net = Math.max(issue - ret, 0);
            sum.put("netQty", net);
            BigDecimal price = (BigDecimal) sum.get("unitPrice");
            sum.put("amount", price.multiply(BigDecimal.valueOf(net)).setScale(2, RoundingMode.HALF_UP));
            totalNet += net;
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> sum : grouped.values()) {
            int net = (Integer) sum.get("netQty");
            BigDecimal ratio = totalNet <= 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(net * 100.0 / totalNet).setScale(2, RoundingMode.HALF_UP);
            sum.put("ratio", ratio);
            out.add(sum);
        }
        return out;
    }

    private Map<String, Integer> loadReturnQty() {
        QueryWrapper<CssdReturnBill> bw = new QueryWrapper<CssdReturnBill>().eq("bill_status", "closed");
        support.applyListFilter(bw);
        List<CssdReturnBill> bills = returnBillMapper.selectList(bw);
        Map<String, Integer> qty = new HashMap<>();
        for (CssdReturnBill bill : bills) {
            List<CssdReturnItem> items = returnItemMapper.selectList(new LambdaQueryWrapper<CssdReturnItem>()
                    .eq(CssdReturnItem::getBillId, bill.getId()));
            for (CssdReturnItem item : items) {
                if (item.getTemplateId() == null || item.getTemplateId().isBlank()) {
                    continue;
                }
                int n = item.getQty() == null ? 1 : item.getQty();
                qty.merge(item.getTemplateId(), n, Integer::sum);
            }
        }
        return qty;
    }

    private Map<String, CssdDistBill> loadDistBills() {
        QueryWrapper<CssdDistBill> w = new QueryWrapper<>();
        support.applyListFilter(w);
        Map<String, CssdDistBill> map = new HashMap<>();
        for (CssdDistBill bill : distBillMapper.selectList(w)) {
            map.put(bill.getId(), bill);
        }
        return map;
    }

    private Map<String, List<CssdDistItem>> loadDistItems() {
        QueryWrapper<CssdDistItem> w = new QueryWrapper<CssdDistItem>().orderByAsc("line_no");
        Map<String, List<CssdDistItem>> map = new HashMap<>();
        for (CssdDistItem item : distItemMapper.selectList(w)) {
            if (item.getApplyBillId() == null || item.getApplyBillId().isBlank()) {
                continue;
            }
            CssdDistBill bill = distBillMapper.selectById(item.getBillId());
            if (bill == null) {
                continue;
            }
            try {
                support.requireOrg(bill.getOrgId());
            } catch (RuntimeException ignored) {
                continue;
            }
            map.computeIfAbsent(item.getApplyBillId(), k -> new ArrayList<>()).add(item);
        }
        return map;
    }

    private BigDecimal templatePrice(String templateId) {
        List<CssdPackTemplateItem> items = templateItemMapper.selectList(new LambdaQueryWrapper<CssdPackTemplateItem>()
                .eq(CssdPackTemplateItem::getTemplateId, templateId));
        BigDecimal sum = BigDecimal.ZERO;
        for (CssdPackTemplateItem item : items) {
            int qty = item.getQty() == null ? 1 : item.getQty();
            BigDecimal price = BigDecimal.ZERO;
            if (item.getInstrumentId() != null) {
                CssdInstrument inst = instrumentMapper.selectById(item.getInstrumentId());
                if (inst != null && inst.getCostPrice() != null) {
                    price = inst.getCostPrice();
                }
            }
            sum = sum.add(price.multiply(BigDecimal.valueOf(qty)));
        }
        return sum.setScale(2, RoundingMode.HALF_UP);
    }

    private boolean isWarehouseBill(CssdApplyBill bill) {
        return bill.getWarehouseId() != null && !bill.getWarehouseId().isBlank()
                && (bill.getSourceApplyId() == null || bill.getSourceApplyId().isBlank());
    }

    private String statusLabel(String raw) {
        String s = raw == null ? "" : raw;
        if ("draft".equals(s)) return "未提交";
        if ("submitted".equals(s) || "pending".equals(s)) return "待发放";
        if ("partial".equals(s)) return "部分发放";
        if ("closed".equals(s) || "done".equals(s)) return "已发放";
        if ("voided".equals(s) || "cancelled".equals(s)) return "作废";
        return s;
    }

    private String sterLabel(String raw) {
        if (raw == null || raw.isBlank()) return "";
        if ("high".equals(raw) || "高温".equals(raw) || "高温蒸汽".equals(raw)) return "高温";
        if ("low".equals(raw) || "低温".equals(raw)) return "低温";
        return raw;
    }

    private String dateOf(OffsetDateTime t) {
        return t == null ? "" : t.toLocalDate().toString();
    }

    private String first(String a, String b) {
        if (a != null && !a.isBlank()) return a;
        return nvl(b);
    }

    private String nvl(String v) {
        return v == null ? "" : v;
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private int intOf(Object v, int fallback) {
        if (v instanceof Number n) return n.intValue();
        try {
            return v == null ? fallback : Integer.parseInt(String.valueOf(v));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
