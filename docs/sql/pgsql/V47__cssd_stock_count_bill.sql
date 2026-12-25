-- 库存盘点单
CREATE TABLE IF NOT EXISTS cssd.cssd_stock_count_bill (
    id varchar(36) PRIMARY KEY,
    org_id varchar(36),
    org_code varchar(64),
    bill_no varchar(64) NOT NULL,
    bill_status varchar(32) NOT NULL DEFAULT 'draft',
    dept_id varchar(36),
    dept_code varchar(64),
    dept_name varchar(128),
    qty integer DEFAULT 0,
    sender_id varchar(36),
    sender_no varchar(64),
    sender_name varchar(64),
    receiver_id varchar(36),
    receiver_no varchar(64),
    receiver_name varchar(64),
    checker_id varchar(36),
    checker_no varchar(64),
    checker_name varchar(64),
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

CREATE TABLE IF NOT EXISTS cssd.cssd_stock_count_item (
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
    dept_name varchar(128),
    urgent_flag integer DEFAULT 0,
    infect_flag integer DEFAULT 0,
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

CREATE INDEX IF NOT EXISTS idx_cssd_stock_count_bill_org ON cssd.cssd_stock_count_bill (org_id);
CREATE INDEX IF NOT EXISTS idx_cssd_stock_count_item_bill ON cssd.cssd_stock_count_item (bill_id);

COMMENT ON TABLE cssd.cssd_stock_count_bill IS '库存盘点单';
COMMENT ON TABLE cssd.cssd_stock_count_item IS '库存盘点单明细';
COMMENT ON COLUMN cssd.cssd_stock_count_bill.org_id IS '所属机构 cssd_campus.id';
COMMENT ON COLUMN cssd.cssd_stock_count_item.org_id IS '所属机构 cssd_campus.id';
