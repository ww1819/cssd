package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.OffsetDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_return_bill", schema = "cssd")
public class CssdReturnBill extends BaseEntity {
    private String orgId;
    private String orgCode;
    private String billNo;
    private String billStatus;
    private String deptId;
    private String deptCode;
    private String deptName;
    private String warehouseId;
    private String warehouseCode;
    private String warehouseName;
    private Integer qty;
    private Integer returnedQty;
    private String applicantId;
    private String applicantNo;
    private String applicantName;
    private String returnReason;
    private String verifyDest;
    private OffsetDateTime receivedAt;
    private String verifyStaffId;
    private String verifyStaffNo;
    private String verifyStaffName;
    private OffsetDateTime verifiedAt;
    private String verifyResult;
    private String verifyRemark;
    private OffsetDateTime submittedAt;
    private String remark;
}
