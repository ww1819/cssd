-- 退库申请：退库原因
ALTER TABLE cssd.cssd_return_bill
    ADD COLUMN IF NOT EXISTS return_reason varchar(500);

COMMENT ON COLUMN cssd.cssd_return_bill.return_reason IS '退库原因';
