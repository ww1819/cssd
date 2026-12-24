-- 灭菌登记：装载确认时间、灭菌开始时间；锅次状态增加已装载
ALTER TABLE cssd.cssd_ster_load
    ADD COLUMN IF NOT EXISTS loaded_at timestamptz,
    ADD COLUMN IF NOT EXISTS ster_started_at timestamptz;

COMMENT ON COLUMN cssd.cssd_ster_load.started_at IS '装载开始时间';
COMMENT ON COLUMN cssd.cssd_ster_load.loaded_at IS '装载确认/装载结束时间';
COMMENT ON COLUMN cssd.cssd_ster_load.ster_started_at IS '灭菌开始时间';
COMMENT ON COLUMN cssd.cssd_ster_load.finished_at IS '灭菌结束时间';

UPDATE cssd.cssd_ster_load
SET ster_started_at = started_at
WHERE COALESCE(is_deleted, 0) = 0
  AND load_status IN ('running', 'finished')
  AND ster_started_at IS NULL
  AND started_at IS NOT NULL;

UPDATE cssd.cssd_ster_load
SET loaded_at = finished_at,
    finished_at = NULL
WHERE COALESCE(is_deleted, 0) = 0
  AND load_status = 'draft'
  AND loaded_at IS NULL
  AND finished_at IS NOT NULL;

INSERT INTO cssd.cssd_dict (id, dict_type, dict_code, dict_label, sort_no, is_active, is_deleted)
VALUES ('d0000000-0000-7000-8000-000000000704', 'load_status', 'loaded', '已装载', 15, 1, 0)
ON CONFLICT DO NOTHING;
