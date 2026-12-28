package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_dept_charge_bill", schema = "cssd")
public class CssdDeptChargeBill extends BaseEntity {
    private String orgId;
    private String orgCode;
    private String billNo;
    private String billStatus;
    private String sourceType;
    private String sourceId;
    private String sourceItemId;
    private String sourceNo;
    private String deptId;
    private String deptCode;
    private String deptName;
    private LocalDate surgeryDate;
    private String sessionNo;
    private String templateId;
    private String templateCode;
    private String templateName;
    private String instanceId;
    private String barcode;
    private Integer qty;
    private BigDecimal unitPrice;
    private BigDecimal amount;
    private Integer urgentFlag;
    private BigDecimal urgentAmount;
    private Integer externalFlag;
    private OffsetDateTime billedAt;
    private String costBillId;
    private String versionNo;
    private BigDecimal materialCost;
    private BigDecimal laborCost;
    private BigDecimal equipCost;
    private BigDecimal instrumentCost;
    private String remark;
    @TableField(exist = false)
    private String statusLabel;
}
