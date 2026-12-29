-- 物品申请：申领类型（普通/加急）、手术日期、联系电话
ALTER TABLE cssd.cssd_apply_bill
    ADD COLUMN IF NOT EXISTS urgent_flag smallint NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS surgery_date date NULL,
    ADD COLUMN IF NOT EXISTS contact_phone varchar(32) NULL;

COMMENT ON COLUMN cssd.cssd_apply_bill.urgent_flag IS '申领类型：0 普通 / 1 加急';
COMMENT ON COLUMN cssd.cssd_apply_bill.surgery_date IS '手术日期';
COMMENT ON COLUMN cssd.cssd_apply_bill.contact_phone IS '联系电话';
