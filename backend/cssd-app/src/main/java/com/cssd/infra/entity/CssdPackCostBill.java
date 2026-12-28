package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_pack_cost_bill", schema = "cssd")
public class CssdPackCostBill extends BaseEntity {
    private String orgId;
    private String orgCode;
    private String billNo;
    private String billStatus;
    private String templateId;
    private String templateCode;
    private String templateName;
    private String packSpec;
    private String versionNo;
    private LocalDate effectiveDate;
    private BigDecimal materialCost;
    private BigDecimal laborCost;
    private BigDecimal equipCost;
    private BigDecimal instrumentCost;
    private BigDecimal standardTotal;
    private BigDecimal actualTotal;
    private String makerId;
    private String makerNo;
    private String makerName;
    private String detailJson;
    private String remark;
    @TableField(exist = false)
    private List<Map<String, Object>> lines;
    @TableField(exist = false)
    private BigDecimal diffAmount;
    @TableField(exist = false)
    private String auditStatusLabel;
}
