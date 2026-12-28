-- 不良事件上报表单字段：发生地点、手术、上报时间、附件、事件等级
ALTER TABLE cssd.cssd_adverse_bill ADD COLUMN IF NOT EXISTS occur_place varchar(128);
ALTER TABLE cssd.cssd_adverse_bill ADD COLUMN IF NOT EXISTS surgery_name varchar(128);
ALTER TABLE cssd.cssd_adverse_bill ADD COLUMN IF NOT EXISTS surgery_room varchar(64);
ALTER TABLE cssd.cssd_adverse_bill ADD COLUMN IF NOT EXISTS surgery_seq varchar(32);
ALTER TABLE cssd.cssd_adverse_bill ADD COLUMN IF NOT EXISTS reported_at timestamptz;
ALTER TABLE cssd.cssd_adverse_bill ADD COLUMN IF NOT EXISTS attach_json text;

COMMENT ON COLUMN cssd.cssd_adverse_bill.occur_place IS '发生地点';
COMMENT ON COLUMN cssd.cssd_adverse_bill.surgery_name IS '手术名称';
COMMENT ON COLUMN cssd.cssd_adverse_bill.surgery_room IS '手术间';
COMMENT ON COLUMN cssd.cssd_adverse_bill.surgery_seq IS '台次';
COMMENT ON COLUMN cssd.cssd_adverse_bill.reported_at IS '上报时间';
COMMENT ON COLUMN cssd.cssd_adverse_bill.attach_json IS '附件 JSON';
COMMENT ON COLUMN cssd.cssd_adverse_bill.severity IS 'I/II/III/IV 不良事件等级';
