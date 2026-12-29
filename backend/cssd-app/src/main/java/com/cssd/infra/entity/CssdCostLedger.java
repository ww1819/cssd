package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_cost_ledger", schema = "cssd")
public class CssdCostLedger extends BaseEntity {
    private String orgId;
    private String orgCode;
    private String ledgerNo;
    private String chargeBillId;
    private String chargeBillNo;
    private String billStatus;
    private String deptId;
    private String deptCode;
    private String deptName;
    private String templateId;
    private String templateCode;
    private String templateName;
    private Integer qty;
    private BigDecimal unitPrice;
    private BigDecimal amount;
    private String versionNo;
    private BigDecimal materialCost;
    private BigDecimal laborCost;
    private BigDecimal equipCost;
    private BigDecimal instrumentCost;
    private OffsetDateTime billedAt;
    private String remark;
    @TableField(exist = false)
    private String statusLabel;
}
