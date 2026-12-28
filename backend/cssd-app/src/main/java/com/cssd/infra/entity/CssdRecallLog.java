package com.cssd.infra.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.OffsetDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "cssd_recall_log", schema = "cssd")
public class CssdRecallLog extends BaseEntity {
    private String orgId;
    private String orgCode;
    private String recallId;
    private String recallNo;
    private OffsetDateTime occurredAt;
    private String deptName;
    private String staffId;
    private String staffNo;
    private String staffName;
    private String actionText;
}
