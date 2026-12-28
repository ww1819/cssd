-- 科室使用登记补充字段
ALTER TABLE cssd.cssd_use_check
    ADD COLUMN IF NOT EXISTS circulating_nurse varchar(64),
    ADD COLUMN IF NOT EXISTS anesthetist_name varchar(64),
    ADD COLUMN IF NOT EXISTS surgery_room varchar(64),
    ADD COLUMN IF NOT EXISTS surgery_date date,
    ADD COLUMN IF NOT EXISTS dual_check_flag smallint NOT NULL DEFAULT 0;

COMMENT ON COLUMN cssd.cssd_use_check.circulating_nurse IS '巡回护士';
COMMENT ON COLUMN cssd.cssd_use_check.anesthetist_name IS '麻醉师';
COMMENT ON COLUMN cssd.cssd_use_check.surgery_room IS '手术间';
COMMENT ON COLUMN cssd.cssd_use_check.surgery_date IS '手术日期';
COMMENT ON COLUMN cssd.cssd_use_check.dual_check_flag IS '双人核对';
