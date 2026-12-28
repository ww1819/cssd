-- 科室使用登记扫描人
ALTER TABLE cssd.cssd_use_check
    ADD COLUMN IF NOT EXISTS scanner_id varchar(36),
    ADD COLUMN IF NOT EXISTS scanner_no varchar(32),
    ADD COLUMN IF NOT EXISTS scanner_name varchar(64);

COMMENT ON COLUMN cssd.cssd_use_check.scanner_id IS '扫描人';
COMMENT ON COLUMN cssd.cssd_use_check.scanner_no IS '扫描人工号';
COMMENT ON COLUMN cssd.cssd_use_check.scanner_name IS '扫描人姓名';
