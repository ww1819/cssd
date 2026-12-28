-- 盘点单区分仓库盘点与科室盘点
ALTER TABLE cssd.cssd_stock_count_bill
    ADD COLUMN IF NOT EXISTS count_kind varchar(32);

COMMENT ON COLUMN cssd.cssd_stock_count_bill.count_kind IS '盘点类型：warehouse仓库盘点，dept科室盘点';

UPDATE cssd.cssd_stock_count_bill
SET count_kind = 'warehouse'
WHERE count_kind IS NULL OR count_kind = '';
