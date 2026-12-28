-- 退库审批：接收与核验信息
ALTER TABLE cssd.cssd_return_bill
    ADD COLUMN IF NOT EXISTS received_at timestamptz,
    ADD COLUMN IF NOT EXISTS verify_staff_id varchar(36),
    ADD COLUMN IF NOT EXISTS verify_staff_no varchar(64),
    ADD COLUMN IF NOT EXISTS verify_staff_name varchar(64),
    ADD COLUMN IF NOT EXISTS verified_at timestamptz,
    ADD COLUMN IF NOT EXISTS verify_result varchar(32),
    ADD COLUMN IF NOT EXISTS verify_remark varchar(500);

COMMENT ON COLUMN cssd.cssd_return_bill.received_at IS '接收时间';
COMMENT ON COLUMN cssd.cssd_return_bill.verify_staff_id IS '核验人';
COMMENT ON COLUMN cssd.cssd_return_bill.verify_staff_no IS '核验人工号';
COMMENT ON COLUMN cssd.cssd_return_bill.verify_staff_name IS '核验人姓名';
COMMENT ON COLUMN cssd.cssd_return_bill.verified_at IS '核验时间';
COMMENT ON COLUMN cssd.cssd_return_bill.verify_result IS '核验结论 pass合格可回库 / reprocess需重新处理 / scrap报废 / isolate_eval隔离待评估';
COMMENT ON COLUMN cssd.cssd_return_bill.verify_remark IS '核验备注';
