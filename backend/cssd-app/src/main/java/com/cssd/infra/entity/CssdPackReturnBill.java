package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.OffsetDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_pack_return_bill", schema = "cssd")
public class CssdPackReturnBill extends BaseEntity {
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
    private Integer sterileQty;
    private Integer recycleQty;
    private String recycleBillId;
    private String recycleBillNo;
    private OffsetDateTime submittedAt;
    private String remark;
}
