package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.time.OffsetDateTime;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_apply_bill", schema = "cssd")
public class CssdApplyBill extends BaseEntity {
    private String orgId;
    private String orgCode;
    private String billNo;
    /** 发放申请单号，FF- 开头 */
    private String formNo;
    private String billStatus;
    private String deptId;
    private String deptCode;
    private String deptName;
    private String warehouseId;
    private String warehouseCode;
    private String warehouseName;
    /** 发放登记引用的科室申领单 */
    private String sourceApplyId;
    private String sourceApplyNo;
    private String campusId;
    private String campusCode;
    private String campusName;
    private String applyType;
    private String surgeryCode;
    private String surgeryName;
    private java.time.LocalDate surgeryDate;
    private String patientNo;
    private String patientName;
    private String bedNo;
    private String hisPatientId;
    private String hisEncounterId;
    private String hisApplyId;
    private OffsetDateTime needAt;
    private Integer urgentFlag;
    /** 手术取消：0 正常 / 1 手术取消 */
    private Integer surgeryCancelFlag;
    private String contactPhone;
    private String applicantId;
    private String applicantNo;
    private String applicantName;
    private OffsetDateTime submittedAt;
    private String remark;
}