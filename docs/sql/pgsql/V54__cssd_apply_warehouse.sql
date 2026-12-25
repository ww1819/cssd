-- 发放申请增加仓库
ALTER TABLE cssd.cssd_apply_bill
    ADD COLUMN IF NOT EXISTS warehouse_id varchar(36),
    ADD COLUMN IF NOT EXISTS warehouse_code varchar(64),
    ADD COLUMN IF NOT EXISTS warehouse_name varchar(200);

COMMENT ON COLUMN cssd.cssd_apply_bill.warehouse_id IS '发放仓库 ID';
COMMENT ON COLUMN cssd.cssd_apply_bill.warehouse_code IS '发放仓库编码快照';
COMMENT ON COLUMN cssd.cssd_apply_bill.warehouse_name IS '发放仓库名称快照';

CREATE INDEX IF NOT EXISTS ix_cssd_apply_warehouse
    ON cssd.cssd_apply_bill (warehouse_id)
    WHERE is_deleted = 0;
