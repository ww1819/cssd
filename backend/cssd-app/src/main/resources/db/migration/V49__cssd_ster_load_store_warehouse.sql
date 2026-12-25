-- 复核入库：入库仓库
ALTER TABLE cssd.cssd_ster_load
    ADD COLUMN IF NOT EXISTS warehouse_id varchar(36),
    ADD COLUMN IF NOT EXISTS warehouse_code varchar(64),
    ADD COLUMN IF NOT EXISTS warehouse_name varchar(128);

COMMENT ON COLUMN cssd.cssd_ster_load.warehouse_id IS '入库仓库 ID';
COMMENT ON COLUMN cssd.cssd_ster_load.warehouse_code IS '入库仓库编码快照';
COMMENT ON COLUMN cssd.cssd_ster_load.warehouse_name IS '入库仓库名称快照';

ALTER TABLE cssd.cssd_pack_instance
    ADD COLUMN IF NOT EXISTS warehouse_id varchar(36),
    ADD COLUMN IF NOT EXISTS warehouse_code varchar(64),
    ADD COLUMN IF NOT EXISTS warehouse_name varchar(128);

COMMENT ON COLUMN cssd.cssd_pack_instance.warehouse_id IS '入库仓库 ID';
COMMENT ON COLUMN cssd.cssd_pack_instance.warehouse_code IS '入库仓库编码快照';
COMMENT ON COLUMN cssd.cssd_pack_instance.warehouse_name IS '入库仓库名称快照';
