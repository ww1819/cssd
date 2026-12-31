-- 无菌物品质量抽查
CREATE TABLE IF NOT EXISTS cssd.cssd_qc_sample (
    id varchar(36) PRIMARY KEY,
    org_id varchar(36),
    org_code varchar(32),
    sample_no varchar(64) NOT NULL,
    sample_date date NOT NULL,
    pack_qty integer NOT NULL DEFAULT 0,
    sample_result varchar(32) NOT NULL DEFAULT 'pass',
    fail_items varchar(500),
    reviewer_id varchar(36),
    reviewer_no varchar(64),
    reviewer_name varchar(64),
    capa_record varchar(1000),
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

CREATE UNIQUE INDEX IF NOT EXISTS uk_cssd_qc_sample_no ON cssd.cssd_qc_sample (sample_no) WHERE is_deleted = 0;
CREATE INDEX IF NOT EXISTS idx_cssd_qc_sample_org ON cssd.cssd_qc_sample (org_id);
CREATE INDEX IF NOT EXISTS idx_cssd_qc_sample_date ON cssd.cssd_qc_sample (sample_date);

COMMENT ON TABLE cssd.cssd_qc_sample IS '无菌物品质量抽查';
COMMENT ON COLUMN cssd.cssd_qc_sample.org_id IS '所属组织机构ID（cssd_campus.id）';
COMMENT ON COLUMN cssd.cssd_qc_sample.org_code IS '所属组织机构编码';
COMMENT ON COLUMN cssd.cssd_qc_sample.sample_no IS '抽查单号';
COMMENT ON COLUMN cssd.cssd_qc_sample.sample_date IS '抽查日期';
COMMENT ON COLUMN cssd.cssd_qc_sample.pack_qty IS '抽查包数量';
COMMENT ON COLUMN cssd.cssd_qc_sample.sample_result IS 'pass合格 / fail不合格';
COMMENT ON COLUMN cssd.cssd_qc_sample.fail_items IS '不合格项';
COMMENT ON COLUMN cssd.cssd_qc_sample.reviewer_name IS '复核人';
COMMENT ON COLUMN cssd.cssd_qc_sample.capa_record IS '整改记录';
