-- 清洗设备默认程序：正常清洗（挂设备，供台账与清洗登记下拉）
INSERT INTO cssd.cssd_device_program (
    id, org_id, org_code, device_id, device_code, device_name, device_no,
    program_code, program_name, name_pinyin, is_active, is_deleted, created_at, updated_at
)
SELECT
    uuidv7()::varchar,
    d.org_id,
    d.org_code,
    d.id,
    d.device_code,
    d.device_name,
    d.device_no,
    'P-NORMAL',
    '正常清洗',
    'ZCQX',
    1,
    0,
    now(),
    now()
FROM cssd.cssd_device d
WHERE COALESCE(d.is_deleted, 0) = 0
  AND (
        COALESCE(d.device_kind, '') = 'washer'
        OR COALESCE(d.device_type, '') LIKE '%清洗%'
        OR COALESCE(d.device_name, '') LIKE '%清洗%'
      )
  AND NOT EXISTS (
        SELECT 1
        FROM cssd.cssd_device_program p
        WHERE p.device_id = d.id
          AND COALESCE(p.is_deleted, 0) = 0
          AND (p.program_name = '正常清洗' OR p.program_code = 'P-NORMAL')
      );
