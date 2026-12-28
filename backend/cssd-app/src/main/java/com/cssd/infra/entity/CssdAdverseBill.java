package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.OffsetDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_adverse_bill", schema = "cssd")
public class CssdAdverseBill extends BaseEntity {
    private String orgId;
    private String orgCode;
    private String billNo;
    private String billStatus;
    private String deptId;
    private String deptCode;
    private String deptName;
    private String eventType;
    private String eventStage;
    private String severity;
    private OffsetDateTime occurredAt;
    private OffsetDateTime foundAt;
    private OffsetDateTime reportedAt;
    private String occurPlace;
    private String reporterId;
    private String reporterNo;
    private String reporterName;
    private String patientName;
    private String patientNo;
    private String surgeryName;
    private String surgeryRoom;
    private String surgerySeq;
    private String eventDesc;
    private String immediateAction;
    private String attachJson;
    private Integer qty;
    private OffsetDateTime submittedAt;
    private String approveResult;
    private String approveStaffId;
    private String approveStaffNo;
    private String approveStaffName;
    private OffsetDateTime approvedAt;
    private String approveRemark;
    private String causeAnalysis;
    private String capaAction;
    private String remark;
}
