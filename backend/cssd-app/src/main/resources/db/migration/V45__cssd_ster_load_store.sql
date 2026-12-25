-- 复核入库：锅次入库状态
ALTER TABLE cssd.cssd_ster_load
    ADD COLUMN IF NOT EXISTS store_status varchar(32),
    ADD COLUMN IF NOT EXISTS store_staff_id varchar(36),
    ADD COLUMN IF NOT EXISTS store_staff_no varchar(64),
    ADD COLUMN IF NOT EXISTS store_staff_name varchar(64),
    ADD COLUMN IF NOT EXISTS stored_at timestamptz;

COMMENT ON COLUMN cssd.cssd_ster_load.store_status IS '复核入库状态 pending/stored';
COMMENT ON COLUMN cssd.cssd_ster_load.store_staff_id IS '入库人 ID';
COMMENT ON COLUMN cssd.cssd_ster_load.store_staff_no IS '入库人工号快照';
COMMENT ON COLUMN cssd.cssd_ster_load.store_staff_name IS '入库人姓名快照';
COMMENT ON COLUMN cssd.cssd_ster_load.stored_at IS '入库时间';
