-- 无菌库存：库存隔离
ALTER TABLE cssd.cssd_pack_instance
    ADD COLUMN IF NOT EXISTS isolate_flag integer DEFAULT 0,
    ADD COLUMN IF NOT EXISTS isolate_at timestamptz,
    ADD COLUMN IF NOT EXISTS isolate_staff_id varchar(36),
    ADD COLUMN IF NOT EXISTS isolate_staff_no varchar(64),
    ADD COLUMN IF NOT EXISTS isolate_staff_name varchar(64);

COMMENT ON COLUMN cssd.cssd_pack_instance.isolate_flag IS '库存隔离：1 已隔离';
COMMENT ON COLUMN cssd.cssd_pack_instance.isolate_at IS '隔离时间';
COMMENT ON COLUMN cssd.cssd_pack_instance.isolate_staff_id IS '隔离人 ID';
COMMENT ON COLUMN cssd.cssd_pack_instance.isolate_staff_no IS '隔离人工号快照';
COMMENT ON COLUMN cssd.cssd_pack_instance.isolate_staff_name IS '隔离人姓名快照';
