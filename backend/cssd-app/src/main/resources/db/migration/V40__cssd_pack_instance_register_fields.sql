-- 包装登记：复核人员、包重量、包装状态
ALTER TABLE cssd.cssd_pack_instance
    ADD COLUMN IF NOT EXISTS reviewer_id varchar(36),
    ADD COLUMN IF NOT EXISTS reviewer_no varchar(32),
    ADD COLUMN IF NOT EXISTS reviewer_name varchar(64),
    ADD COLUMN IF NOT EXISTS pack_weight_kg numeric(10,3),
    ADD COLUMN IF NOT EXISTS pack_result varchar(16);

COMMENT ON COLUMN cssd.cssd_pack_instance.reviewer_id IS '包装复核人员 ID';
COMMENT ON COLUMN cssd.cssd_pack_instance.reviewer_no IS '包装复核人员工号快照';
COMMENT ON COLUMN cssd.cssd_pack_instance.reviewer_name IS '包装复核人员姓名快照';
COMMENT ON COLUMN cssd.cssd_pack_instance.pack_weight_kg IS '包重量（kg）';
COMMENT ON COLUMN cssd.cssd_pack_instance.pack_result IS '包装状态：pass 合格 / fail 不合格';
