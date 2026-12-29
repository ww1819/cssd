-- 成本核算台账
CREATE TABLE IF NOT EXISTS cssd.cssd_cost_ledger (
    id varchar(36) PRIMARY KEY,
    org_id varchar(36),
    org_code varchar(32),
    ledger_no varchar(64) NOT NULL,
    charge_bill_id varchar(36) NOT NULL,
    charge_bill_no varchar(64) NOT NULL,
    bill_status varchar(32) NOT NULL DEFAULT 'billed',
    dept_id varchar(36),
    dept_code varchar(64),
    dept_name varchar(128),
    template_id varchar(36),
    template_code varchar(64),
    template_name varchar(200),
    qty integer DEFAULT 1,
    unit_price numeric(12,2) DEFAULT 0,
    amount numeric(12,2) DEFAULT 0,
    version_no varchar(32),
    material_cost numeric(12,2) DEFAULT 0,
    labor_cost numeric(12,2) DEFAULT 0,
    equip_cost numeric(12,2) DEFAULT 0,
    instrument_cost numeric(12,2) DEFAULT 0,
    billed_at timestamptz,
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

CREATE UNIQUE INDEX IF NOT EXISTS uk_cssd_cost_ledger_no ON cssd.cssd_cost_ledger (ledger_no) WHERE is_deleted = 0;
CREATE UNIQUE INDEX IF NOT EXISTS uk_cssd_cost_ledger_charge ON cssd.cssd_cost_ledger (charge_bill_id) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_cssd_cost_ledger_org ON cssd.cssd_cost_ledger (org_id);
CREATE INDEX IF NOT EXISTS idx_cssd_cost_ledger_dept ON cssd.cssd_cost_ledger (dept_id);
CREATE INDEX IF NOT EXISTS idx_cssd_cost_ledger_billed ON cssd.cssd_cost_ledger (billed_at);

COMMENT ON TABLE cssd.cssd_cost_ledger IS '成本核算台账';
COMMENT ON COLUMN cssd.cssd_cost_ledger.org_id IS '所属组织机构ID（cssd_campus.id）';
COMMENT ON COLUMN cssd.cssd_cost_ledger.org_code IS '所属组织机构编码';
COMMENT ON COLUMN cssd.cssd_cost_ledger.ledger_no IS '台账编号';
COMMENT ON COLUMN cssd.cssd_cost_ledger.charge_bill_no IS '核算单号';
COMMENT ON COLUMN cssd.cssd_cost_ledger.bill_status IS 'billed已核算 / reversed已冲减';
COMMENT ON COLUMN cssd.cssd_cost_ledger.version_no IS '规则版本快照';
