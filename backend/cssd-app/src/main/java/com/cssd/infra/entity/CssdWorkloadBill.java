package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_workload_bill", schema = "cssd")
public class CssdWorkloadBill extends BaseEntity {
    private String orgId;
    private String orgCode;
    private String billNo;
    private LocalDate periodFrom;
    private LocalDate periodTo;
    private String dimType;
    private Integer recycleQty;
    private Integer washQty;
    private Integer packQty;
    private Integer sterLoadQty;
    private String detailJson;
    private String makerId;
    private String makerNo;
    private String makerName;
}
