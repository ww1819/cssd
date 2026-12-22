package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_pack_template_item", schema = "cssd")
public class CssdPackTemplateItem extends BaseEntity {
    private String templateId;
    private String templateCode;
    private String templateName;
    private Integer lineNo;
    private String instrumentId;
    private String instrumentCode;
    private String instrumentName;
    private String spec;
    private String model;
    private Integer qty;

    /** 展示用：来自器械基础档案，不落库 */
    @TableField(exist = false)
    private String unitName;
    @TableField(exist = false)
    private BigDecimal unitPrice;
    @TableField(exist = false)
    private BigDecimal costPrice;
    @TableField(exist = false)
    private String manufacturerName;
    @TableField(exist = false)
    private String barcode;
    @TableField(exist = false)
    private String registerNo;
    @TableField(exist = false)
    private String materialName;
    /** 展示用：器械分类/风险等级，不落库 */
    @TableField(exist = false)
    private String instrumentCategory;
    @TableField(exist = false)
    private String packRequirement;
    @TableField(exist = false)
    private String washMethod;
    /** 展示用：器械基础档案图片 JSON，不落库 */
    @TableField(exist = false)
    private String instrumentImages;
}