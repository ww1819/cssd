-- 发放登记引用科室申领单
ALTER TABLE cssd.cssd_apply_bill
    ADD COLUMN IF NOT EXISTS source_apply_id varchar(36),
    ADD COLUMN IF NOT EXISTS source_apply_no varchar(64);

COMMENT ON COLUMN cssd.cssd_apply_bill.source_apply_id IS '引用的科室申领单 ID';
COMMENT ON COLUMN cssd.cssd_apply_bill.source_apply_no IS '引用的科室申领单号快照';

CREATE INDEX IF NOT EXISTS ix_cssd_apply_source_apply
    ON cssd.cssd_apply_bill (source_apply_id)
    WHERE is_deleted = 0;
