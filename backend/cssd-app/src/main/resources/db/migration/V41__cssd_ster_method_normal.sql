-- 包模板灭菌方式增加常温，并作为默认
INSERT INTO cssd.cssd_dict (id, dict_type, dict_code, dict_label, sort_no, is_active, is_deleted)
VALUES ('d0000000-0000-7000-8000-000000001803', 'ster_method', 'normal', '常温', 5, 1, 0)
ON CONFLICT DO NOTHING;

COMMENT ON COLUMN cssd.cssd_pack_template.ster_method IS '灭菌方式 normal/high/low，默认常温；高温低温装锅须与设备 ster_temp_class 匹配';
COMMENT ON COLUMN cssd.cssd_pack_instance.ster_method IS '灭菌方式 normal/high/low，默认常温；高温低温装锅与设备 ster_temp_class 比对';
