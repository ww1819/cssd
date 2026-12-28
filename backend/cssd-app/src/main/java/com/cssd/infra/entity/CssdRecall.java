package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.time.OffsetDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_recall", schema = "cssd")
public class CssdRecall extends BaseEntity {
    private String orgId;
    private String orgCode;
    private String recallNo;
    private String recallName;
    private String recallStatus;
    private String recallReason;
    private String recallType;
    private String riskLevel;
    private String recallScope;
    private String batchNo;
    private Integer packQty;
    private OffsetDateTime occurAt;
    private String attachJson;
    private String notifyDeptJson;
    private String notifyMethod;
    private String dutyDeptId;
    private String dutyDeptCode;
    private String dutyDeptName;
    private String deviceId;
    private String deviceCode;
    private String deviceName;
    private String deviceNo;
    private String loadId;
    private String loadNo;
    private String monitorId;
    private OffsetDateTime sinceTime;
    private String operatorId;
    private String operatorNo;
    private String operatorName;
    private OffsetDateTime recalledAt;
    private String remark;
    private String finalHandle;
}