-- 盘点单盈亏处理
ALTER TABLE cssd.cssd_stock_count_bill
    ADD COLUMN IF NOT EXISTS profit_loss_status varchar(32),
    ADD COLUMN IF NOT EXISTS profit_loss_at timestamptz;

COMMENT ON COLUMN cssd.cssd_stock_count_bill.profit_loss_status IS '盈亏处理状态：空未处理 done已处理';
COMMENT ON COLUMN cssd.cssd_stock_count_bill.profit_loss_at IS '盈亏处理时间';
