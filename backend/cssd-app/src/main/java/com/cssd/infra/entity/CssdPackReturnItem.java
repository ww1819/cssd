package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_pack_return_item", schema = "cssd")
public class CssdPackReturnItem extends BaseEntity {
    private String orgId;
    private String orgCode;
    private String billId;
    private String billNo;
    private Integer lineNo;
    private String instanceId;
    private String barcode;
    private String templateId;
    private String templateCode;
    private String templateName;
    private String packCategory;
    private LocalDate expireDate;
    private String fromStatus;
    private Integer isolateFlag;
    private String destKind;
    private String destReason;
}
