-- 不良事件登记、质控审批、台账
CREATE TABLE IF NOT EXISTS cssd.cssd_adverse_bill (
    id varchar(36) PRIMARY KEY,
    org_id varchar(36),
    org_code varchar(64),
    bill_no varchar(64) NOT NULL,
    bill_status varchar(32) NOT NULL DEFAULT 'draft',
    dept_id varchar(36),
    dept_code varchar(64),
    dept_name varchar(128),
    event_type varchar(32),
    event_stage varchar(32),
    severity varchar(32),
    occurred_at timestamptz,
    found_at timestamptz,
    reporter_id varchar(36),
    reporter_no varchar(64),
    reporter_name varchar(64),
    patient_name varchar(64),
    patient_no varchar(64),
    event_desc varchar(1000),
    immediate_action varchar(1000),
    qty integer DEFAULT 0,
    submitted_at timestamptz,
    approve_result varchar(32),
    approve_staff_id varchar(36),
    approve_staff_no varchar(64),
    approve_staff_name varchar(64),
    approved_at timestamptz,
    approve_remark varchar(500),
    cause_analysis varchar(1000),
    capa_action varchar(1000),
    remark varchar(500),
    created_at timestamptz,
    created_by varchar(36),
    created_by_no varchar(64),
    created_by_name varchar(64),
    updated_at timestamptz,
    updated_by varchar(36),
    updated_by_no varchar(64),
    updated_by_name varchar(64),
    is_deleted integer DEFAULT 0,
    deleted_at timestamptz,
    deleted_by varchar(36),
    deleted_by_no varchar(64),
    deleted_by_name varchar(64),
    create_channel varchar(32),
    update_channel varchar(32),
    delete_channel varchar(32)
);

CREATE TABLE IF NOT EXISTS cssd.cssd_adverse_item (
    id varchar(36) PRIMARY KEY,
    org_id varchar(36),
    org_code varchar(64),
    bill_id varchar(36) NOT NULL,
    bill_no varchar(64),
    line_no integer,
    instance_id varchar(36),
    barcode varchar(64),
    template_id varchar(36),
    template_code varchar(64),
    template_name varchar(128),
    pack_category varchar(32),
    ster_batch varchar(64),
    expire_date date,
    qty integer DEFAULT 1,
    created_at timestamptz,
    created_by varchar(36),
    created_by_no varchar(64),
    created_by_name varchar(64),
    updated_at timestamptz,
    updated_by varchar(36),
    updated_by_no varchar(64),
    updated_by_name varchar(64),
    is_deleted integer DEFAULT 0,
    deleted_at timestamptz,
    deleted_by varchar(36),
    deleted_by_no varchar(64),
    deleted_by_name varchar(64),
    create_channel varchar(32),
    update_channel varchar(32),
    delete_channel varchar(32)
);

CREATE INDEX IF NOT EXISTS idx_cssd_adverse_bill_org ON cssd.cssd_adverse_bill (org_id);
CREATE INDEX IF NOT EXISTS idx_cssd_adverse_item_bill ON cssd.cssd_adverse_item (bill_id);
CREATE INDEX IF NOT EXISTS idx_cssd_adverse_item_inst ON cssd.cssd_adverse_item (instance_id);

COMMENT ON TABLE cssd.cssd_adverse_bill IS '不良事件单';
COMMENT ON TABLE cssd.cssd_adverse_item IS '不良事件涉及包明细';
COMMENT ON COLUMN cssd.cssd_adverse_bill.org_id IS '所属机构 cssd_campus.id';
COMMENT ON COLUMN cssd.cssd_adverse_bill.bill_status IS 'draft未提交 / submitted待审批 / approved已通过 / rejected已驳回 / voided作废';
COMMENT ON COLUMN cssd.cssd_adverse_bill.event_type IS 'wet湿包 / pack_break包装破损 / label标识错误 / missing器械缺失损坏 / ster_fail灭菌不合格 / bio_fail生物监测不合格 / expired过期包 / dist_error发放错误 / wash_fail清洗不合格 / other其他';
COMMENT ON COLUMN cssd.cssd_adverse_bill.event_stage IS 'recycle回收 / wash清洗 / pack包装 / ster灭菌 / store存储 / dist发放 / use科室使用';
COMMENT ON COLUMN cssd.cssd_adverse_bill.severity IS 'normal一般 / serious严重 / major重大';
