-- 绩效工作量单
CREATE TABLE IF NOT EXISTS cssd.cssd_workload_bill (
    id varchar(36) PRIMARY KEY,
    org_id varchar(36),
    org_code varchar(32),
    bill_no varchar(64) NOT NULL,
    period_from date,
    period_to date,
    dim_type varchar(16),
    recycle_qty integer DEFAULT 0,
    wash_qty integer DEFAULT 0,
    pack_qty integer DEFAULT 0,
    ster_load_qty integer DEFAULT 0,
    detail_json text,
    maker_id varchar(36),
    maker_no varchar(64),
    maker_name varchar(64),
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

CREATE UNIQUE INDEX IF NOT EXISTS uk_cssd_workload_bill_no ON cssd.cssd_workload_bill (bill_no) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_cssd_workload_bill_org ON cssd.cssd_workload_bill (org_id);

COMMENT ON TABLE cssd.cssd_workload_bill IS '绩效工作量单';
COMMENT ON COLUMN cssd.cssd_workload_bill.org_id IS '所属组织机构ID（cssd_campus.id）';
COMMENT ON COLUMN cssd.cssd_workload_bill.org_code IS '所属组织机构编码';
COMMENT ON COLUMN cssd.cssd_workload_bill.detail_json IS '工作量明细 JSON';
