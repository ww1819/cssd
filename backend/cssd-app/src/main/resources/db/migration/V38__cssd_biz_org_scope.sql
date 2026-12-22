-- 业务单据与尚未隔离的主数据：补 org_id / org_code，并按现有归属回填
DO $$
DECLARE
    t text;
BEGIN
    FOREACH t IN ARRAY ARRAY[
        'cssd_recycle_bill', 'cssd_recycle_item',
        'cssd_wash_batch', 'cssd_wash_item',
        'cssd_pack_instance',
        'cssd_ster_load', 'cssd_monitor', 'cssd_recall',
        'cssd_apply_bill', 'cssd_dist_bill', 'cssd_use_check', 'cssd_once_io',
        'cssd_pack_material', 'cssd_basket', 'cssd_cart',
        'cssd_device_program', 'cssd_once_item', 'cssd_once_lot'
    ]
    LOOP
        EXECUTE format('ALTER TABLE cssd.%I ADD COLUMN IF NOT EXISTS org_id varchar(36)', t);
        EXECUTE format('ALTER TABLE cssd.%I ADD COLUMN IF NOT EXISTS org_code varchar(32)', t);
        EXECUTE format('CREATE INDEX IF NOT EXISTS idx_%s_org_id ON cssd.%I (org_id)', t, t);
        EXECUTE format('COMMENT ON COLUMN cssd.%I.org_id IS %L', t, '所属组织机构ID（cssd_campus.id）');
        EXECUTE format('COMMENT ON COLUMN cssd.%I.org_code IS %L', t, '所属组织机构编码');
    END LOOP;
END $$;

-- 回收单：按明细器械包所属机构回填
UPDATE cssd.cssd_recycle_bill b
SET org_id = x.org_id,
    org_code = COALESCE(x.org_code, c.campus_code)
FROM (
    SELECT DISTINCT ON (i.bill_id)
           i.bill_id,
           t.org_id,
           t.org_code
    FROM cssd.cssd_recycle_item i
    JOIN cssd.cssd_pack_template t ON t.id = i.template_id
    WHERE COALESCE(i.is_deleted, 0) = 0
      AND t.org_id IS NOT NULL
      AND t.org_id <> ''
    ORDER BY i.bill_id, i.line_no NULLS LAST
) x
LEFT JOIN cssd.cssd_campus c ON c.id = x.org_id
WHERE b.id = x.bill_id
  AND (b.org_id IS NULL OR b.org_id = '');

UPDATE cssd.cssd_recycle_item i
SET org_id = b.org_id,
    org_code = b.org_code
FROM cssd.cssd_recycle_bill b
WHERE i.bill_id = b.id
  AND b.org_id IS NOT NULL
  AND (i.org_id IS NULL OR i.org_id = '');

-- 清洗批：按清洗设备所属机构回填
UPDATE cssd.cssd_wash_batch w
SET org_id = d.org_id,
    org_code = COALESCE(d.org_code, c.campus_code)
FROM cssd.cssd_device d
LEFT JOIN cssd.cssd_campus c ON c.id = d.org_id
WHERE w.device_id = d.id
  AND d.org_id IS NOT NULL
  AND (w.org_id IS NULL OR w.org_id = '');

UPDATE cssd.cssd_wash_item i
SET org_id = w.org_id,
    org_code = w.org_code
FROM cssd.cssd_wash_batch w
WHERE i.batch_id = w.id
  AND w.org_id IS NOT NULL
  AND (i.org_id IS NULL OR i.org_id = '');

-- 包实例：按模板所属机构回填
UPDATE cssd.cssd_pack_instance p
SET org_id = t.org_id,
    org_code = COALESCE(t.org_code, c.campus_code)
FROM cssd.cssd_pack_template t
LEFT JOIN cssd.cssd_campus c ON c.id = t.org_id
WHERE p.template_id = t.id
  AND t.org_id IS NOT NULL
  AND (p.org_id IS NULL OR p.org_id = '');

-- 灭菌锅次：按设备所属机构回填
UPDATE cssd.cssd_ster_load s
SET org_id = d.org_id,
    org_code = COALESCE(d.org_code, c.campus_code)
FROM cssd.cssd_device d
LEFT JOIN cssd.cssd_campus c ON c.id = d.org_id
WHERE s.device_id = d.id
  AND d.org_id IS NOT NULL
  AND (s.org_id IS NULL OR s.org_id = '');

UPDATE cssd.cssd_monitor m
SET org_id = s.org_id,
    org_code = s.org_code
FROM cssd.cssd_ster_load s
WHERE m.load_id = s.id
  AND s.org_id IS NOT NULL
  AND (m.org_id IS NULL OR m.org_id = '');

-- 科室单据：campus_id 可能是机构或院区
UPDATE cssd.cssd_apply_bill b
SET org_id = COALESCE(a.org_id, CASE WHEN c.org_id IS NULL THEN c.id ELSE c.org_id END),
    org_code = COALESCE(oc.campus_code, b.org_code)
FROM cssd.cssd_dept d
LEFT JOIN cssd.cssd_area a ON a.id = d.campus_id
LEFT JOIN cssd.cssd_campus c ON c.id = d.campus_id
LEFT JOIN cssd.cssd_campus oc ON oc.id = COALESCE(a.org_id, CASE WHEN c.org_id IS NULL THEN c.id ELSE c.org_id END)
WHERE b.dept_id = d.id
  AND (b.org_id IS NULL OR b.org_id = '');

UPDATE cssd.cssd_dist_bill b
SET org_id = COALESCE(a.org_id, CASE WHEN c.org_id IS NULL THEN c.id ELSE c.org_id END),
    org_code = COALESCE(oc.campus_code, b.org_code)
FROM cssd.cssd_dept d
LEFT JOIN cssd.cssd_area a ON a.id = d.campus_id
LEFT JOIN cssd.cssd_campus c ON c.id = d.campus_id
LEFT JOIN cssd.cssd_campus oc ON oc.id = COALESCE(a.org_id, CASE WHEN c.org_id IS NULL THEN c.id ELSE c.org_id END)
WHERE b.dept_id = d.id
  AND (b.org_id IS NULL OR b.org_id = '');

UPDATE cssd.cssd_use_check b
SET org_id = COALESCE(a.org_id, CASE WHEN c.org_id IS NULL THEN c.id ELSE c.org_id END),
    org_code = COALESCE(oc.campus_code, b.org_code)
FROM cssd.cssd_dept d
LEFT JOIN cssd.cssd_area a ON a.id = d.campus_id
LEFT JOIN cssd.cssd_campus c ON c.id = d.campus_id
LEFT JOIN cssd.cssd_campus oc ON oc.id = COALESCE(a.org_id, CASE WHEN c.org_id IS NULL THEN c.id ELSE c.org_id END)
WHERE b.dept_id = d.id
  AND (b.org_id IS NULL OR b.org_id = '');

-- 程序：跟随设备机构
UPDATE cssd.cssd_device_program p
SET org_id = d.org_id,
    org_code = COALESCE(d.org_code, c.campus_code)
FROM cssd.cssd_device d
LEFT JOIN cssd.cssd_campus c ON c.id = d.org_id
WHERE p.device_id = d.id
  AND d.org_id IS NOT NULL
  AND (p.org_id IS NULL OR p.org_id = '');

-- 其余主数据：按创建人所属机构回填
UPDATE cssd.cssd_pack_material m
SET org_id = s.org_id, org_code = s.org_code
FROM cssd.cssd_staff s
WHERE m.created_by = s.id AND s.org_id IS NOT NULL AND (m.org_id IS NULL OR m.org_id = '');

UPDATE cssd.cssd_basket m
SET org_id = s.org_id, org_code = s.org_code
FROM cssd.cssd_staff s
WHERE m.created_by = s.id AND s.org_id IS NOT NULL AND (m.org_id IS NULL OR m.org_id = '');

UPDATE cssd.cssd_cart m
SET org_id = s.org_id, org_code = s.org_code
FROM cssd.cssd_staff s
WHERE m.created_by = s.id AND s.org_id IS NOT NULL AND (m.org_id IS NULL OR m.org_id = '');

UPDATE cssd.cssd_once_item m
SET org_id = s.org_id, org_code = s.org_code
FROM cssd.cssd_staff s
WHERE m.created_by = s.id AND s.org_id IS NOT NULL AND (m.org_id IS NULL OR m.org_id = '');

UPDATE cssd.cssd_once_lot m
SET org_id = s.org_id, org_code = s.org_code
FROM cssd.cssd_staff s
WHERE m.created_by = s.id AND s.org_id IS NOT NULL AND (m.org_id IS NULL OR m.org_id = '');
