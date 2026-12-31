-- 回收审批清理：仅保留最新一张回收单，其余软删（演示/历史数据）
WITH keep AS (
    SELECT id
    FROM cssd.cssd_recycle_bill
    WHERE COALESCE(is_deleted, 0) = 0
    ORDER BY COALESCE(recyc_at, created_at) DESC NULLS LAST, created_at DESC NULLS LAST
    LIMIT 1
)
UPDATE cssd.cssd_recycle_item i
SET is_deleted = 1,
    deleted_at = NOW()
WHERE COALESCE(i.is_deleted, 0) = 0
  AND NOT EXISTS (SELECT 1 FROM keep k WHERE k.id = i.bill_id);

WITH keep AS (
    SELECT id
    FROM cssd.cssd_recycle_bill
    WHERE COALESCE(is_deleted, 0) = 0
    ORDER BY COALESCE(recyc_at, created_at) DESC NULLS LAST, created_at DESC NULLS LAST
    LIMIT 1
)
UPDATE cssd.cssd_recycle_bill b
SET is_deleted = 1,
    deleted_at = NOW()
WHERE COALESCE(b.is_deleted, 0) = 0
  AND NOT EXISTS (SELECT 1 FROM keep k WHERE k.id = b.id);
