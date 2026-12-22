-- 器械包档案：包图片 JSON[{name,dataUrl}]
ALTER TABLE cssd.cssd_pack_template
    ALTER COLUMN image_url TYPE text;

COMMENT ON COLUMN cssd.cssd_pack_template.image_url IS '包图片JSON[{name,dataUrl}]';
