package com.cssd.flow;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.cssd.common.BizException;
import com.cssd.infra.entity.CssdInstrument;
import com.cssd.infra.entity.CssdPackCostBill;
import com.cssd.infra.entity.CssdPackInstance;
import com.cssd.infra.entity.CssdPackTemplate;
import com.cssd.infra.entity.CssdPackTemplateItem;
import com.cssd.infra.mapper.CssdInstrumentMapper;
import com.cssd.infra.mapper.CssdPackCostBillMapper;
import com.cssd.infra.mapper.CssdPackInstanceMapper;
import com.cssd.infra.mapper.CssdPackTemplateItemMapper;
import com.cssd.infra.mapper.CssdPackTemplateMapper;
import com.cssd.security.LoginUser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PackCostService {
    private static final BigDecimal LABOR_RATE = new BigDecimal("0.52");
    private static final BigDecimal WASH_ALLOC = new BigDecimal("2.40");
    private static final BigDecimal STER_ALLOC = new BigDecimal("2.40");
    private static final BigDecimal INDICATOR = new BigDecimal("1.20");
    private static final BigDecimal CONSUMABLE_EACH = new BigDecimal("0.28");
    private static final BigDecimal INSTRUMENT_FALLBACK = new BigDecimal("0.15");
    private static final BigDecimal INSTRUMENT_USES = new BigDecimal("200");

    private final FlowSupport support;
    private final CssdPackCostBillMapper billMapper;
    private final CssdPackTemplateMapper templateMapper;
    private final CssdPackTemplateItemMapper itemMapper;
    private final CssdInstrumentMapper instrumentMapper;
    private final CssdPackInstanceMapper instanceMapper;
    private final ObjectMapper objectMapper;

    public PackCostService(FlowSupport support, CssdPackCostBillMapper billMapper,
                           CssdPackTemplateMapper templateMapper, CssdPackTemplateItemMapper itemMapper,
                           CssdInstrumentMapper instrumentMapper, CssdPackInstanceMapper instanceMapper,
                           ObjectMapper objectMapper) {
        this.support = support;
        this.billMapper = billMapper;
        this.templateMapper = templateMapper;
        this.itemMapper = itemMapper;
        this.instrumentMapper = instrumentMapper;
        this.instanceMapper = instanceMapper;
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> templates() {
        QueryWrapper<CssdPackTemplate> w = new QueryWrapper<CssdPackTemplate>()
                .and(x -> x.eq("is_active", 1).or().isNull("is_active"))
                .orderByAsc("template_name");
        support.applyListFilter(w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (CssdPackTemplate t : templateMapper.selectList(w)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", t.getId());
            row.put("templateCode", t.getTemplateCode());
            row.put("templateName", t.getTemplateName());
            row.put("packSpec", packSpec(t));
            rows.add(row);
        }
        return rows;
    }

    public CssdPackCostBill preview(String templateId, String versionNo, String effectiveDate) {
        CssdPackTemplate template = requireTemplate(templateId);
        return buildSheet(template, versionNo, parseDate(effectiveDate), false);
    }

    public CssdPackCostBill latest(String templateId) {
        CssdPackTemplate template = requireTemplate(templateId);
        QueryWrapper<CssdPackCostBill> w = new QueryWrapper<CssdPackCostBill>()
                .eq("template_id", template.getId())
                .orderByDesc("created_at")
                .last("LIMIT 1");
        support.applyListFilter(w);
        CssdPackCostBill bill = billMapper.selectOne(w);
        if (bill == null) {
            return preview(templateId, null, null);
        }
        fillDisplay(bill);
        return bill;
    }

    @Transactional
    public CssdPackCostBill generate(Map<String, Object> body) {
        String templateId = str(body == null ? null : body.get("templateId"));
        CssdPackTemplate template = requireTemplate(templateId);
        CssdPackCostBill sheet = buildSheet(template, str(body.get("versionNo")), parseDate(str(body.get("effectiveDate"))), true);
        LoginUser user = support.user();
        sheet.setId(support.id());
        sheet.setBillNo(support.billNo("CB"));
        sheet.setBillStatus("pending");
        sheet.setMakerId(user.getStaffId());
        sheet.setMakerNo(user.getStaffNo());
        sheet.setMakerName(user.getStaffName());
        try {
            sheet.setDetailJson(objectMapper.writeValueAsString(sheet.getLines()));
        } catch (Exception e) {
            throw new BizException("成本明细保存失败");
        }
        billMapper.insert(sheet);
        fillDisplay(sheet);
        return sheet;
    }

    private CssdPackCostBill buildSheet(CssdPackTemplate template, String versionNo, LocalDate effectiveDate, boolean persistOrg) {
        List<CssdPackTemplateItem> items = itemMapper.selectList(new LambdaQueryWrapper<CssdPackTemplateItem>()
                .eq(CssdPackTemplateItem::getTemplateId, template.getId())
                .orderByAsc(CssdPackTemplateItem::getLineNo));
        int itemQty = 0;
        BigDecimal instrumentCost = BigDecimal.ZERO;
        for (CssdPackTemplateItem item : items) {
            int qty = item.getQty() == null || item.getQty() < 1 ? 1 : item.getQty();
            itemQty += qty;
            instrumentCost = instrumentCost.add(instrumentUnitDepr(item).multiply(BigDecimal.valueOf(qty)));
        }
        instrumentCost = money(instrumentCost);

        BigDecimal materialBase = materialBase(template.getMaterialName());
        BigDecimal materialCost = money(materialBase.add(INDICATOR).add(CONSUMABLE_EACH.multiply(BigDecimal.valueOf(itemQty))));
        int laborMinutes = 8 + itemQty;
        BigDecimal laborCost = money(LABOR_RATE.multiply(BigDecimal.valueOf(laborMinutes)));
        BigDecimal equipCost = BigDecimal.ZERO;
        if (template.getNeedWash() == null || template.getNeedWash() != 0) {
            equipCost = equipCost.add(WASH_ALLOC);
        }
        equipCost = money(equipCost.add(STER_ALLOC));
        BigDecimal standard = money(materialCost.add(laborCost).add(equipCost).add(instrumentCost));
        BigDecimal actual = money(actualTotal(template, laborCost, equipCost, materialCost, instrumentCost));

        List<Map<String, Object>> lines = new ArrayList<>();
        lines.add(line("耗材", materialBasis(template, itemQty), materialCost));
        lines.add(line("人工", "包装岗工时×" + laborMinutes + "分钟、指示卡×1", laborCost));
        lines.add(line("设备", equipBasis(template), equipCost));
        lines.add(line("折旧", "器械按使用次数折旧", instrumentCost));

        LoginUser user = support.user();
        String orgId = persistOrg ? support.writeOrgId(template.getOrgId()) : template.getOrgId();
        if (orgId == null || orgId.isBlank()) {
            orgId = support.writeOrgId(user.getOrgId());
        }
        support.requireOrg(orgId);

        CssdPackCostBill bill = new CssdPackCostBill();
        bill.setOrgId(orgId);
        bill.setOrgCode(support.orgCodeOf(orgId));
        bill.setTemplateId(template.getId());
        bill.setTemplateCode(template.getTemplateCode());
        bill.setTemplateName(template.getTemplateName());
        bill.setPackSpec(packSpec(template));
        bill.setVersionNo(versionNo == null || versionNo.isBlank()
                ? "V" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) : versionNo.trim());
        bill.setEffectiveDate(effectiveDate == null ? LocalDate.now() : effectiveDate);
        bill.setMaterialCost(materialCost);
        bill.setLaborCost(laborCost);
        bill.setEquipCost(equipCost);
        bill.setInstrumentCost(instrumentCost);
        bill.setStandardTotal(standard);
        bill.setActualTotal(actual);
        bill.setMakerName(user.getStaffName());
        bill.setBillStatus("pending");
        bill.setLines(lines);
        fillDisplay(bill);
        return bill;
    }

    private BigDecimal actualTotal(CssdPackTemplate template, BigDecimal labor, BigDecimal equip,
                                   BigDecimal material, BigDecimal instrument) {
        Long n = instanceMapper.selectCount(new LambdaQueryWrapper<CssdPackInstance>()
                .eq(CssdPackInstance::getTemplateId, template.getId())
                .eq(template.getOrgId() != null && !template.getOrgId().isBlank(),
                        CssdPackInstance::getOrgId, template.getOrgId()));
        if (n == null || n < 1) {
            return material.add(labor).add(equip).add(instrument);
        }
        return material.add(labor.multiply(new BigDecimal("1.05")))
                .add(equip.multiply(new BigDecimal("1.08")))
                .add(instrument);
    }

    private BigDecimal instrumentUnitDepr(CssdPackTemplateItem item) {
        CssdInstrument inst = item.getInstrumentId() == null ? null : instrumentMapper.selectById(item.getInstrumentId());
        if (inst != null) {
            support.requireOrg(inst.getOrgId());
            if (inst.getCostPrice() != null && inst.getCostPrice().compareTo(BigDecimal.ZERO) > 0) {
                return inst.getCostPrice().divide(INSTRUMENT_USES, 4, RoundingMode.HALF_UP);
            }
        }
        return INSTRUMENT_FALLBACK;
    }

    private CssdPackTemplate requireTemplate(String templateId) {
        if (templateId == null || templateId.isBlank()) {
            throw new BizException("请选择器械包模板");
        }
        CssdPackTemplate template = templateMapper.selectById(templateId.trim());
        if (template == null) {
            throw new BizException("器械包模板不存在");
        }
        support.requireOrg(template.getOrgId());
        return template;
    }

    private void fillDisplay(CssdPackCostBill bill) {
        if (bill.getLines() == null) {
            bill.setLines(parseLines(bill.getDetailJson()));
        }
        BigDecimal standard = nz(bill.getStandardTotal());
        BigDecimal actual = nz(bill.getActualTotal());
        bill.setDiffAmount(money(actual.subtract(standard)));
        bill.setAuditStatusLabel("approved".equals(bill.getBillStatus()) ? "已审核" : "待审核");
        if (bill.getMakerName() == null || bill.getMakerName().isBlank()) {
            bill.setMakerName(bill.getCreatedByName());
        }
    }

    private List<Map<String, Object>> parseLines(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private Map<String, Object> line(String item, String basis, BigDecimal amount) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("costItem", item);
        row.put("basis", basis);
        row.put("amount", money(amount));
        return row;
    }

    private String materialBasis(CssdPackTemplate template, int itemQty) {
        String material = template.getMaterialName() == null || template.getMaterialName().isBlank()
                ? "包装材料" : template.getMaterialName();
        return material + "×1、指示卡×1、耗材按器械 " + itemQty + " 件";
    }

    private String equipBasis(CssdPackTemplate template) {
        boolean wash = template.getNeedWash() == null || template.getNeedWash() != 0;
        return wash ? "清洗机+灭菌器按锅次分摊" : "灭菌器按锅次分摊";
    }

    private String packSpec(CssdPackTemplate template) {
        if (template.getMaterialName() != null && !template.getMaterialName().isBlank()) {
            return template.getMaterialName();
        }
        if (template.getPackCategory() != null && !template.getPackCategory().isBlank()) {
            return template.getPackCategory();
        }
        return template.getTemplateName();
    }

    private BigDecimal materialBase(String name) {
        String text = name == null ? "" : name;
        if (text.contains("无纺")) return new BigDecimal("6.50");
        if (text.contains("棉")) return new BigDecimal("8.00");
        if (text.contains("纸塑") || text.contains("纸袋")) return new BigDecimal("3.20");
        if (text.contains("容器") || text.contains("盒")) return new BigDecimal("4.50");
        return new BigDecimal("5.80");
    }

    private LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(raw.trim().substring(0, 10));
        } catch (Exception e) {
            return LocalDate.now();
        }
    }

    private BigDecimal money(BigDecimal v) {
        return nz(v).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }
}
