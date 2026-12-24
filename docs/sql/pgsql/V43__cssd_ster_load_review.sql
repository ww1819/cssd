-- 监测复核：复核人、复核时间
ALTER TABLE cssd.cssd_ster_load
    ADD COLUMN IF NOT EXISTS review_status varchar(32),
    ADD COLUMN IF NOT EXISTS review_staff_id varchar(36),
    ADD COLUMN IF NOT EXISTS review_staff_no varchar(64),
    ADD COLUMN IF NOT EXISTS review_staff_name varchar(64),
    ADD COLUMN IF NOT EXISTS reviewed_at timestamptz;

COMMENT ON COLUMN cssd.cssd_ster_load.review_status IS '监测复核状态 pending/reviewed';
COMMENT ON COLUMN cssd.cssd_ster_load.review_staff_id IS '复核人 ID';
COMMENT ON COLUMN cssd.cssd_ster_load.review_staff_no IS '复核人工号快照';
COMMENT ON COLUMN cssd.cssd_ster_load.review_staff_name IS '复核人姓名快照';
COMMENT ON COLUMN cssd.cssd_ster_load.reviewed_at IS '复核时间';
