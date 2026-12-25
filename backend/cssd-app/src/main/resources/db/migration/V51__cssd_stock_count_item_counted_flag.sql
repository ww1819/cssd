-- 盘点明细：是否已填写盘点数量
ALTER TABLE cssd.cssd_stock_count_item
    ADD COLUMN IF NOT EXISTS counted_flag integer DEFAULT 0;

UPDATE cssd.cssd_stock_count_item
SET counted_flag = 1
WHERE COALESCE(count_qty, 0) > 0
  AND COALESCE(counted_flag, 0) = 0;

COMMENT ON COLUMN cssd.cssd_stock_count_item.counted_flag IS '已填写盘点数量：1已盘点 0未盘点';
