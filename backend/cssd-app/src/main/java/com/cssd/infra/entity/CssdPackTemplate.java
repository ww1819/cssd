package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_pack_template", schema = "cssd")
public class CssdPackTemplate extends BaseEntity {
    /** 所属组织机构 id */
    private String orgId;
    /** 所属组织机构编码 */
    private String orgCode;
    private String templateCode;
    private String templateName;
    private String namePinyin;
    /** 简码 */
    private String shortCode;
    private String packCategory;
    private String ownerDeptId;
    private String ownerDeptCode;
    private String ownerDeptName;
    private String materialId;
    private String materialCode;
    private String materialName;
    private Integer shelfLifeDays;
    private Integer basketLoadQty;
    private Integer safetyStockQty;
    private Integer needWash;
    private String washMode;
    private Integer needPack;
    private Integer needStore;
    private Integer needRecycle;
    private Integer isImplant;
    /** 包图片 JSON[{name,dataUrl}] */
    private String imageUrl;
    private String checkImageUrl;
    private String sterMethod;
    private Integer isActive;
    private String remark;
}