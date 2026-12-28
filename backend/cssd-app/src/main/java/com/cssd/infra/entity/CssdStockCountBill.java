package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_stock_count_bill", schema = "cssd")
public class CssdStockCountBill extends BaseEntity {
    private String orgId;
    private String orgCode;
    private String billNo;
    private String billStatus;
    /** warehouse=仓库盘点，dept=科室盘点 */
    private String countKind;
    private String deptId;
    private String deptCode;
    private String deptName;
    private String warehouseId;
    private String warehouseCode;
    private String warehouseName;
    private Integer qty;
    @TableField(exist = false)
    private Integer countedQty;
    @TableField(exist = false)
    private Integer pendingQty;
    @TableField(exist = false)
    private Integer profitLossQty;
    private String profitLossStatus;
    private java.time.OffsetDateTime profitLossAt;
    private String senderId;
    private String senderNo;
    private String senderName;
    private String receiverId;
    private String receiverNo;
    private String receiverName;
    private String checkerId;
    private String checkerNo;
    private String checkerName;
    private String remark;
}
