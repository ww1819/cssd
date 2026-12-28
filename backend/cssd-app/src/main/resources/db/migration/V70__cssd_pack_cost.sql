-- 包成本测算 / 标准成本单
CREATE TABLE IF NOT EXISTS cssd.cssd_pack_cost_bill (
    id varchar(36) PRIMARY KEY,
    org_id varchar(36),
    org_code varchar(32),
    bill_no varchar(64) NOT NULL,
    bill_status varchar(32) NOT NULL DEFAULT 'pending',
    template_id varchar(36) NOT NULL,
    template_code varchar(64),
    template_name varchar(200),
    pack_spec varchar(128),
    version_no varchar(32),
    effective_date date,
    material_cost numeric(12,2) DEFAULT 0,
    labor_cost numeric(12,2) DEFAULT 0,
    equip_cost numeric(12,2) DEFAULT 0,
    instrument_cost numeric(12,2) DEFAULT 0,
    standard_total numeric(12,2) DEFAULT 0,
    actual_total numeric(12,2) DEFAULT 0,
    maker_id varchar(36),
    maker_no varchar(64),
    maker_name varchar(64),
    detail_json text,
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

CREATE UNIQUE INDEX IF NOT EXISTS uk_cssd_pack_cost_bill_no ON cssd.cssd_pack_cost_bill (bill_no) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_cssd_pack_cost_bill_org ON cssd.cssd_pack_cost_bill (org_id);
CREATE INDEX IF NOT EXISTS idx_cssd_pack_cost_bill_tpl ON cssd.cssd_pack_cost_bill (template_id) WHERE is_deleted = 0;

COMMENT ON TABLE cssd.cssd_pack_cost_bill IS '包标准成本单';
COMMENT ON COLUMN cssd.cssd_pack_cost_bill.org_id IS '所属组织机构ID（cssd_campus.id）';
COMMENT ON COLUMN cssd.cssd_pack_cost_bill.org_code IS '所属组织机构编码';
COMMENT ON COLUMN cssd.cssd_pack_cost_bill.bill_no IS '成本单号';
COMMENT ON COLUMN cssd.cssd_pack_cost_bill.bill_status IS 'pending待审核 / approved已审核';
COMMENT ON COLUMN cssd.cssd_pack_cost_bill.version_no IS '测算版本';
COMMENT ON COLUMN cssd.cssd_pack_cost_bill.standard_total IS '标准成本合计';
COMMENT ON COLUMN cssd.cssd_pack_cost_bill.actual_total IS '实际成本合计';
COMMENT ON COLUMN cssd.cssd_pack_cost_bill.detail_json IS '成本项计算依据 JSON';
