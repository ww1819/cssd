-- 退库审批：核验去向
ALTER TABLE cssd.cssd_return_bill
    ADD COLUMN IF NOT EXISTS verify_dest varchar(32);

COMMENT ON COLUMN cssd.cssd_return_bill.verify_dest IS '核验去向 sterile无菌库房 / wash清洗回收 / scrap报废台账 / isolate隔离区';
