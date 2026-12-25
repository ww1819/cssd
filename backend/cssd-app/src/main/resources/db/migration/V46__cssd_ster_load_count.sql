-- 库存盘点：锅次盘点状态
ALTER TABLE cssd.cssd_ster_load
    ADD COLUMN IF NOT EXISTS count_status varchar(32),
    ADD COLUMN IF NOT EXISTS count_staff_id varchar(36),
    ADD COLUMN IF NOT EXISTS count_staff_no varchar(64),
    ADD COLUMN IF NOT EXISTS count_staff_name varchar(64),
    ADD COLUMN IF NOT EXISTS counted_at timestamptz;

COMMENT ON COLUMN cssd.cssd_ster_load.count_status IS '库存盘点状态 pending/counted';
COMMENT ON COLUMN cssd.cssd_ster_load.count_staff_id IS '盘点人 ID';
COMMENT ON COLUMN cssd.cssd_ster_load.count_staff_no IS '盘点人工号快照';
COMMENT ON COLUMN cssd.cssd_ster_load.count_staff_name IS '盘点人姓名快照';
COMMENT ON COLUMN cssd.cssd_ster_load.counted_at IS '盘点时间';
