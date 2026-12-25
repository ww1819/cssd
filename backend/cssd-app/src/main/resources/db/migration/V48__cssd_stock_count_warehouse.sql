-- 库存盘点单增加仓库
ALTER TABLE cssd.cssd_stock_count_bill
    ADD COLUMN IF NOT EXISTS warehouse_id varchar(36),
    ADD COLUMN IF NOT EXISTS warehouse_code varchar(64),
    ADD COLUMN IF NOT EXISTS warehouse_name varchar(128);

COMMENT ON COLUMN cssd.cssd_stock_count_bill.warehouse_id IS '盘点仓库 ID';
COMMENT ON COLUMN cssd.cssd_stock_count_bill.warehouse_code IS '盘点仓库编码快照';
COMMENT ON COLUMN cssd.cssd_stock_count_bill.warehouse_name IS '盘点仓库名称快照';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cssd_stock_count_bill_no
    ON cssd.cssd_stock_count_bill (bill_no)
    WHERE is_deleted = 0;
