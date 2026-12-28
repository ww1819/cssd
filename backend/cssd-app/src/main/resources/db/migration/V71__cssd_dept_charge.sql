-- 科室计费明细
CREATE TABLE IF NOT EXISTS cssd.cssd_dept_charge_bill (
    id varchar(36) PRIMARY KEY,
    org_id varchar(36),
    org_code varchar(32),
    bill_no varchar(64) NOT NULL,
    bill_status varchar(32) NOT NULL DEFAULT 'pending',
    source_type varchar(16) NOT NULL,
    source_id varchar(36),
    source_item_id varchar(36) NOT NULL,
    source_no varchar(64),
    dept_id varchar(36),
    dept_code varchar(64),
    dept_name varchar(128),
    surgery_date date,
    session_no varchar(16),
    template_id varchar(36),
    template_code varchar(64),
    template_name varchar(200),
    instance_id varchar(36),
    barcode varchar(64),
    qty integer DEFAULT 1,
    unit_price numeric(12,2) DEFAULT 0,
    amount numeric(12,2) DEFAULT 0,
    urgent_flag integer DEFAULT 0,
    urgent_amount numeric(12,2) DEFAULT 0,
    external_flag integer DEFAULT 0,
    billed_at timestamptz,
    cost_bill_id varchar(36),
    version_no varchar(32),
    material_cost numeric(12,2) DEFAULT 0,
    labor_cost numeric(12,2) DEFAULT 0,
    equip_cost numeric(12,2) DEFAULT 0,
    instrument_cost numeric(12,2) DEFAULT 0,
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

CREATE UNIQUE INDEX IF NOT EXISTS uk_cssd_dept_charge_bill_no ON cssd.cssd_dept_charge_bill (bill_no) WHERE is_deleted = 0;
CREATE UNIQUE INDEX IF NOT EXISTS uk_cssd_dept_charge_source ON cssd.cssd_dept_charge_bill (org_id, source_type, source_item_id) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_cssd_dept_charge_org ON cssd.cssd_dept_charge_bill (org_id);
CREATE INDEX IF NOT EXISTS idx_cssd_dept_charge_dept ON cssd.cssd_dept_charge_bill (dept_id);

COMMENT ON TABLE cssd.cssd_dept_charge_bill IS '科室计费明细';
COMMENT ON COLUMN cssd.cssd_dept_charge_bill.org_id IS '所属组织机构ID（cssd_campus.id）';
COMMENT ON COLUMN cssd.cssd_dept_charge_bill.org_code IS '所属组织机构编码';
COMMENT ON COLUMN cssd.cssd_dept_charge_bill.bill_no IS '核算单号';
COMMENT ON COLUMN cssd.cssd_dept_charge_bill.bill_status IS 'pending待核算 / billed已核算 / reversed已冲减';
COMMENT ON COLUMN cssd.cssd_dept_charge_bill.source_type IS 'use使用 / return退回';
