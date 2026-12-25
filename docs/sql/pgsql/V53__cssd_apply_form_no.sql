-- 发放申请单号：FF-yyyyMMdd0001；原 bill_no 仍为申领单号
ALTER TABLE cssd.cssd_apply_bill
    ADD COLUMN IF NOT EXISTS form_no varchar(32);

COMMENT ON COLUMN cssd.cssd_apply_bill.form_no IS '发放申请单号，FF- 开头';
COMMENT ON COLUMN cssd.cssd_apply_bill.bill_no IS '申领单号';

WITH existing AS (
    SELECT substr(form_no, 4, 8) AS day,
           MAX(CAST(substr(form_no, 12) AS integer)) AS max_n
    FROM cssd.cssd_apply_bill
    WHERE form_no LIKE 'FF-%'
      AND length(form_no) >= 15
    GROUP BY substr(form_no, 4, 8)
),
ranked AS (
    SELECT id,
           to_char(created_at AT TIME ZONE 'Asia/Shanghai', 'YYYYMMDD') AS day,
           row_number() OVER (
               PARTITION BY to_char(created_at AT TIME ZONE 'Asia/Shanghai', 'YYYYMMDD')
               ORDER BY created_at, id
           ) AS n
    FROM cssd.cssd_apply_bill
    WHERE COALESCE(is_deleted, 0) = 0
      AND (form_no IS NULL OR btrim(form_no) = '')
)
UPDATE cssd.cssd_apply_bill b
SET form_no = 'FF-' || r.day || lpad((COALESCE(e.max_n, 0) + r.n)::text, 4, '0')
FROM ranked r
LEFT JOIN existing e ON e.day = r.day
WHERE b.id = r.id;

CREATE UNIQUE INDEX IF NOT EXISTS uk_cssd_apply_form_no
    ON cssd.cssd_apply_bill (form_no)
    WHERE is_deleted = 0 AND form_no IS NOT NULL;

INSERT INTO cssd.cssd_bill_seq (prefix, biz_date, next_no)
SELECT 'FFA',
       substr(form_no, 4, 8),
       MAX(CAST(substr(form_no, 12) AS integer))
FROM cssd.cssd_apply_bill
WHERE form_no LIKE 'FF-%'
  AND length(form_no) >= 15
GROUP BY substr(form_no, 4, 8)
ON CONFLICT (prefix, biz_date)
DO UPDATE SET next_no = GREATEST(cssd.cssd_bill_seq.next_no, EXCLUDED.next_no);
