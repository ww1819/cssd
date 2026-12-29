-- 供应中心退包登记：扫码登记科室退回包，按规则退回无菌侧或转回收
CREATE TABLE IF NOT EXISTS cssd.cssd_pack_return_bill (
    id varchar(36) PRIMARY KEY,
    org_id varchar(36),
    org_code varchar(64),
    bill_no varchar(64) NOT NULL,
    bill_status varchar(32) NOT NULL DEFAULT 'draft',
    dept_id varchar(36),
    dept_code varchar(64),
    dept_name varchar(128),
    warehouse_id varchar(36),
    warehouse_code varchar(64),
    warehouse_name varchar(128),
    qty integer DEFAULT 0,
    sterile_qty integer DEFAULT 0,
    recycle_qty integer DEFAULT 0,
    recycle_bill_id varchar(36),
    recycle_bill_no varchar(64),
    submitted_at timestamptz,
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

CREATE TABLE IF NOT EXISTS cssd.cssd_pack_return_item (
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
    expire_date date,
    from_status varchar(32),
    isolate_flag integer DEFAULT 0,
    dest_kind varchar(32),
    dest_reason varchar(200),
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

CREATE UNIQUE INDEX IF NOT EXISTS uk_cssd_pack_return_bill_no
    ON cssd.cssd_pack_return_bill (bill_no) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_cssd_pack_return_bill_org ON cssd.cssd_pack_return_bill (org_id);
CREATE INDEX IF NOT EXISTS idx_cssd_pack_return_item_bill ON cssd.cssd_pack_return_item (bill_id);
CREATE INDEX IF NOT EXISTS idx_cssd_pack_return_item_inst ON cssd.cssd_pack_return_item (instance_id);

COMMENT ON TABLE cssd.cssd_pack_return_bill IS '供应中心退包登记单';
COMMENT ON TABLE cssd.cssd_pack_return_item IS '供应中心退包登记明细';
COMMENT ON COLUMN cssd.cssd_pack_return_bill.bill_status IS 'draft未提交 / closed已提交 / voided作废';
COMMENT ON COLUMN cssd.cssd_pack_return_item.dest_kind IS 'sterile退回无菌侧 / recycle转回收';
COMMENT ON COLUMN cssd.cssd_pack_return_item.from_status IS '登记时包状态快照';
