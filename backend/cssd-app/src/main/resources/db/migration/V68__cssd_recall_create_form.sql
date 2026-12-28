-- 发起召回表单字段
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS recall_scope varchar(16);
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS occur_at timestamptz;
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS attach_json text;
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS notify_dept_json text;
ALTER TABLE cssd.cssd_recall ADD COLUMN IF NOT EXISTS notify_method varchar(64);

COMMENT ON COLUMN cssd.cssd_recall.recall_scope IS 'batch按批次 / barcode按包条码';
COMMENT ON COLUMN cssd.cssd_recall.occur_at IS '发生时间';
COMMENT ON COLUMN cssd.cssd_recall.attach_json IS '附件 JSON';
COMMENT ON COLUMN cssd.cssd_recall.notify_dept_json IS '通知对象 JSON';
COMMENT ON COLUMN cssd.cssd_recall.notify_method IS '通知方式';
COMMENT ON COLUMN cssd.cssd_recall.recall_status IS 'draft草稿 / processing处置中 / closed已闭环';

UPDATE cssd.cssd_recall
SET recall_scope = COALESCE(NULLIF(recall_scope, ''), 'batch'),
    occur_at = COALESCE(occur_at, recalled_at, created_at),
    notify_method = COALESCE(NULLIF(notify_method, ''), '站内消息 + 短信')
WHERE is_deleted = 0;
