-- 盘点明细：库存数量与盘点数量分列
ALTER TABLE cssd.cssd_stock_count_item
    ADD COLUMN IF NOT EXISTS count_qty integer DEFAULT 1;

UPDATE cssd.cssd_stock_count_item
SET count_qty = COALESCE(qty, 1)
WHERE count_qty IS NULL;

COMMENT ON COLUMN cssd.cssd_stock_count_item.qty IS '库存数量';
COMMENT ON COLUMN cssd.cssd_stock_count_item.count_qty IS '盘点数量';
