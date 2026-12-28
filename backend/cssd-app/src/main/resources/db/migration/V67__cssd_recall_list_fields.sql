-- 告警与召回列表字段
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS recall_name varchar(128);
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS recall_type varchar(32);
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS risk_level varchar(16);
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS batch_no varchar(64);
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS pack_qty integer DEFAULT 0;
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS duty_dept_id varchar(36);
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS duty_dept_code varchar(64);
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS duty_dept_name varchar(128);

COMMENT ON COLUMN cssd.cssd_recall.recall_name IS '召回名称';
COMMENT ON COLUMN cssd.cssd_recall.recall_type IS 'ster_abnormal灭菌异常 / expire_warn效期预警 / pack_defect包装缺陷 / bio_fail生物监测不合格';
COMMENT ON COLUMN cssd.cssd_recall.risk_level IS 'high高 / mid中 / low低';
COMMENT ON COLUMN cssd.cssd_recall.batch_no IS '涉及批次';
COMMENT ON COLUMN cssd.cssd_recall.pack_qty IS '涉及包数';
COMMENT ON COLUMN cssd.cssd_recall.duty_dept_name IS '责任科室';
COMMENT ON COLUMN cssd.cssd_recall.recall_status IS 'processing处置中 / closed已闭环';

UPDATE cssd.cssd_recall
SET recall_name = COALESCE(NULLIF(recall_name, ''), CASE WHEN recall_reason = 'bio_fail' THEN '生物监测不合格召回' ELSE '召回单' END),
    recall_type = COALESCE(NULLIF(recall_type, ''), CASE WHEN recall_reason = 'bio_fail' THEN 'bio_fail' ELSE 'ster_abnormal' END),
    risk_level = COALESCE(NULLIF(risk_level, ''), 'high'),
    batch_no = COALESCE(NULLIF(batch_no, ''), load_no),
    duty_dept_name = COALESCE(NULLIF(duty_dept_name, ''), '供应中心'),
    recall_status = CASE WHEN recall_status IN ('closed', 'done') THEN 'closed' ELSE 'processing' END
WHERE is_deleted = 0;

UPDATE cssd.cssd_recall r
SET pack_qty = (
    SELECT COUNT(1) FROM cssd.cssd_recall_item i
    WHERE i.recall_id = r.id AND i.is_deleted = 0
)
WHERE r.is_deleted = 0;
