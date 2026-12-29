package com.cssd.sys;

import com.cssd.common.BizException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 院内参数白名单。未登记键不得新增。 */
public final class SysConfigCatalog {
    public record Item(String key, String label, String defaultValue, String remark, boolean locked, String category) {
    }

    public static final List<Item> ITEMS = List.of(
            new Item("hospital.name", "医院名称", "演示医院", "禁止写死在代码", false, "basic"),
            new Item("his.base-url", "HIS地址", "mock://his", "一期 Mock", true, "api"),
            new Item("expire.warn.days", "即将过期提前天数", "7", null, false, "expire"),
            new Item("recycle.overdue.days", "未回收逾期天数", "3", null, false, "recycle"),
            new Item("ster.release.wait_bio", "放行须等生物", "1", "仅管理员改参数；放宽须另提需求", true, "ster"),
            new Item("basket.allow_remove", "已入筐允许移出", "1", "1 允许 / 0 不允许", false, "wash"),
            new Item("pack.safety.stock", "缺省安全库存", "2", null, false, "pack"),
            new Item("material.default.shelf_days", "缺省包装有效期天数", "14", null, false, "pack")
    );

    private static final Map<String, Item> BY_KEY = new LinkedHashMap<>();

    static {
        for (Item item : ITEMS) {
            BY_KEY.put(item.key(), item);
        }
    }

    private SysConfigCatalog() {
    }

    public static Item require(String key) {
        if (key == null || key.isBlank()) {
            throw new BizException("参数键不能为空");
        }
        Item item = BY_KEY.get(key.trim());
        if (item == null) {
            throw new BizException("未知参数，不能新增未登记项: " + key.trim());
        }
        return item;
    }

    public static String normalize(String key, String raw) {
        Item item = require(key);
        String value = raw == null ? "" : raw.trim();
        if (item.locked()) {
            if (!item.defaultValue().equals(value)) {
                if ("ster.release.wait_bio".equals(item.key())) {
                    throw new BizException("放行须等生物保持开启，放宽须另提需求");
                }
                if ("his.base-url".equals(item.key())) {
                    throw new BizException("一期 HIS 保持 Mock，不能改地址");
                }
                throw new BizException("该参数已锁定，不能修改: " + item.label());
            }
            return item.defaultValue();
        }
        return switch (item.key()) {
            case "hospital.name" -> requireHospitalName(value);
            case "expire.warn.days", "recycle.overdue.days", "material.default.shelf_days" ->
                    requirePositiveInt(item.label(), value, 3650);
            case "pack.safety.stock" -> requireNonNegativeInt(item.label(), value, 9999);
            case "basket.allow_remove" -> requireFlag(item.label(), value);
            default -> value;
        };
    }

    private static String requireHospitalName(String value) {
        if (value.isBlank()) {
            throw new BizException("医院名称不能为空");
        }
        if (value.length() > 128) {
            throw new BizException("医院名称不能超过 128 字");
        }
        return value;
    }

    private static String requirePositiveInt(String label, String value, int max) {
        int n = parseInt(label, value);
        if (n < 1 || n > max) {
            throw new BizException(label + "须为 1～" + max + " 的整数");
        }
        return String.valueOf(n);
    }

    private static String requireNonNegativeInt(String label, String value, int max) {
        int n = parseInt(label, value);
        if (n < 0 || n > max) {
            throw new BizException(label + "须为 0～" + max + " 的整数");
        }
        return String.valueOf(n);
    }

    private static String requireFlag(String label, String value) {
        if (!"0".equals(value) && !"1".equals(value)) {
            throw new BizException(label + "只能为 0 或 1");
        }
        return value;
    }

    private static int parseInt(String label, String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw new BizException(label + "须为整数");
        }
    }
}
