-- 物品申请：手术取消标记
ALTER TABLE cssd.cssd_apply_bill
    ADD COLUMN IF NOT EXISTS surgery_cancel_flag smallint NOT NULL DEFAULT 0;

COMMENT ON COLUMN cssd.cssd_apply_bill.surgery_cancel_flag IS '手术取消：0 正常 / 1 手术取消';
