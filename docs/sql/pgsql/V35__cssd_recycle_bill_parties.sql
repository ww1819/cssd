-- 回收单：下收人 / 核对人 / 接收人
ALTER TABLE cssd.cssd_recycle_bill
    ADD COLUMN IF NOT EXISTS sender_id varchar(36) NULL,
    ADD COLUMN IF NOT EXISTS sender_no varchar(32) NULL,
    ADD COLUMN IF NOT EXISTS sender_name varchar(64) NULL,
    ADD COLUMN IF NOT EXISTS checker_id varchar(36) NULL,
    ADD COLUMN IF NOT EXISTS checker_no varchar(32) NULL,
    ADD COLUMN IF NOT EXISTS checker_name varchar(64) NULL,
    ADD COLUMN IF NOT EXISTS receiver_id varchar(36) NULL,
    ADD COLUMN IF NOT EXISTS receiver_no varchar(32) NULL,
    ADD COLUMN IF NOT EXISTS receiver_name varchar(64) NULL;

COMMENT ON COLUMN cssd.cssd_recycle_bill.sender_id IS '下收人 ID';
COMMENT ON COLUMN cssd.cssd_recycle_bill.sender_no IS '下收人工号快照';
COMMENT ON COLUMN cssd.cssd_recycle_bill.sender_name IS '下收人姓名快照';
COMMENT ON COLUMN cssd.cssd_recycle_bill.checker_id IS '核对人 ID';
COMMENT ON COLUMN cssd.cssd_recycle_bill.checker_no IS '核对人工号快照';
COMMENT ON COLUMN cssd.cssd_recycle_bill.checker_name IS '核对人姓名快照';
COMMENT ON COLUMN cssd.cssd_recycle_bill.receiver_id IS '接收人 ID';
COMMENT ON COLUMN cssd.cssd_recycle_bill.receiver_no IS '接收人工号快照';
COMMENT ON COLUMN cssd.cssd_recycle_bill.receiver_name IS '接收人姓名快照';
