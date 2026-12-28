-- 召回处置页：明细快照、收回状态、执行轨迹
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS final_handle varchar(200);

ALTER TABLE cssd.cssd_recall_item ADD COLUMN IF NOT EXISTS org_id varchar(36);
ALTER TABLE cssd.cssd_recall_item ADD COLUMN IF NOT EXISTS org_code varchar(32);
ALTER TABLE cssd.cssd_recall_item ADD COLUMN IF NOT EXISTS batch_no varchar(64);
ALTER TABLE cssd.cssd_recall_item ADD COLUMN IF NOT EXISTS sterilize_date date;
ALTER TABLE cssd.cssd_recall_item ADD COLUMN IF NOT EXISTS expire_date date;
ALTER TABLE cssd.cssd_recall_item ADD COLUMN IF NOT EXISTS item_status varchar(16);
ALTER TABLE cssd.cssd_recall_item ADD COLUMN IF NOT EXISTS returned_at timestamptz;
ALTER TABLE cssd.cssd_recall_item ADD COLUMN IF NOT EXISTS returned_by_name varchar(64);

COMMENT ON COLUMN cssd.cssd_recall.final_handle IS '最终处置';
COMMENT ON COLUMN cssd.cssd_recall_item.org_id IS '所属组织机构ID（cssd_campus.id）';
COMMENT ON COLUMN cssd.cssd_recall_item.org_code IS '所属组织机构编码';
COMMENT ON COLUMN cssd.cssd_recall_item.batch_no IS '灭菌批次快照';
COMMENT ON COLUMN cssd.cssd_recall_item.sterilize_date IS '灭菌日期快照';
COMMENT ON COLUMN cssd.cssd_recall_item.expire_date IS '失效日期快照';
COMMENT ON COLUMN cssd.cssd_recall_item.item_status IS 'pending待召回 / isolated已隔离';
COMMENT ON COLUMN cssd.cssd_recall_item.returned_at IS '收回时间';
COMMENT ON COLUMN cssd.cssd_recall_item.returned_by_name IS '收回人姓名';

CREATE INDEX IF NOT EXISTS idx_cssd_recall_item_org_id ON cssd.cssd_recall_item (org_id);

UPDATE cssd.cssd_recall_item i
SET org_id = r.org_id,
    org_code = r.org_code
FROM cssd.cssd_recall r
WHERE i.recall_id = r.id
  AND (i.org_id IS NULL OR i.org_id = '');

UPDATE cssd.cssd_recall_item i
SET batch_no = COALESCE(NULLIF(i.batch_no, ''), p.ster_load_no),
    sterilize_date = COALESCE(i.sterilize_date, p.sterilize_date),
    expire_date = COALESCE(i.expire_date, p.expire_date)
FROM cssd.cssd_pack_instance p
WHERE i.instance_id = p.id
  AND COALESCE(i.is_deleted, 0) = 0;

UPDATE cssd.cssd_recall
SET final_handle = COALESCE(NULLIF(final_handle, ''), '待评估后重处理或报废')
WHERE is_deleted = 0;

CREATE TABLE IF NOT EXISTS cssd.cssd_recall_log (
    id varchar(36) PRIMARY KEY,
    org_id varchar(36),
    org_code varchar(32),
    recall_id varchar(36) NOT NULL,
    recall_no varchar(64),
    occurred_at timestamptz,
    dept_name varchar(128),
    staff_id varchar(36),
    staff_no varchar(64),
    staff_name varchar(64),
    action_text varchar(200),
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

CREATE INDEX IF NOT EXISTS idx_cssd_recall_log_org_id ON cssd.cssd_recall_log (org_id);
CREATE INDEX IF NOT EXISTS idx_cssd_recall_log_recall_id ON cssd.cssd_recall_log (recall_id) WHERE is_deleted = 0;

COMMENT ON TABLE cssd.cssd_recall_log IS '召回执行轨迹';
COMMENT ON COLUMN cssd.cssd_recall_log.org_id IS '所属组织机构ID（cssd_campus.id）';
COMMENT ON COLUMN cssd.cssd_recall_log.org_code IS '所属组织机构编码';
COMMENT ON COLUMN cssd.cssd_recall_log.recall_id IS '召回单 ID';
COMMENT ON COLUMN cssd.cssd_recall_log.action_text IS '轨迹动作';
