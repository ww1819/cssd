package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_qc_sample", schema = "cssd")
public class CssdQcSample extends BaseEntity {
    private String orgId;
    private String orgCode;
    private String sampleNo;
    private LocalDate sampleDate;
    private Integer packQty;
    private String sampleResult;
    private String failItems;
    private String reviewerId;
    private String reviewerNo;
    private String reviewerName;
    private String capaRecord;
    private String remark;
}
