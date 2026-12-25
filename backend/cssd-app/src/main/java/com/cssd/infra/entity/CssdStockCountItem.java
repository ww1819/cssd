package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_stock_count_item", schema = "cssd")
public class CssdStockCountItem extends BaseEntity {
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
    private String deptName;
    private Integer urgentFlag;
    private Integer infectFlag;
    private Integer qty;
    private Integer countQty;
    private Integer countedFlag;
}
