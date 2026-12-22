-- 设备台账：使用科室、管理科室、院区、区域、管理员、负责人、合格证
ALTER TABLE cssd.cssd_device
    ADD COLUMN IF NOT EXISTS use_dept_id varchar(36),
    ADD COLUMN IF NOT EXISTS use_dept_name varchar(128),
    ADD COLUMN IF NOT EXISTS manage_dept_id varchar(36),
    ADD COLUMN IF NOT EXISTS manage_dept_name varchar(128),
    ADD COLUMN IF NOT EXISTS campus_id varchar(36),
    ADD COLUMN IF NOT EXISTS campus_name varchar(128),
    ADD COLUMN IF NOT EXISTS region_name varchar(128),
    ADD COLUMN IF NOT EXISTS device_admin_id varchar(36),
    ADD COLUMN IF NOT EXISTS device_admin_name varchar(64),
    ADD COLUMN IF NOT EXISTS daily_owner_id varchar(36),
    ADD COLUMN IF NOT EXISTS daily_owner_name varchar(64),
    ADD COLUMN IF NOT EXISTS qualified_cert_no varchar(128);

COMMENT ON COLUMN cssd.cssd_device.use_dept_id IS '使用科室ID（cssd_dept.id）';
COMMENT ON COLUMN cssd.cssd_device.use_dept_name IS '使用科室名称（冗余）';
COMMENT ON COLUMN cssd.cssd_device.manage_dept_id IS '管理科室ID（cssd_dept.id）';
COMMENT ON COLUMN cssd.cssd_device.manage_dept_name IS '管理科室名称（冗余）';
COMMENT ON COLUMN cssd.cssd_device.campus_id IS '院区ID（cssd_area.id）';
COMMENT ON COLUMN cssd.cssd_device.campus_name IS '院区名称（冗余）';
COMMENT ON COLUMN cssd.cssd_device.region_name IS '区域';
COMMENT ON COLUMN cssd.cssd_device.device_admin_id IS '设备管理员（cssd_staff.id）';
COMMENT ON COLUMN cssd.cssd_device.device_admin_name IS '设备管理员姓名（冗余）';
COMMENT ON COLUMN cssd.cssd_device.daily_owner_id IS '日常负责人（cssd_staff.id）';
COMMENT ON COLUMN cssd.cssd_device.daily_owner_name IS '日常负责人姓名（冗余）';
COMMENT ON COLUMN cssd.cssd_device.qualified_cert_no IS '合格证编号';
