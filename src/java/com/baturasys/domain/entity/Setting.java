package com.baturasys.domain.entity;

import com.baturasys.dataaccess.SettingDA;
import com.baturasys.util.Fn;
import java.util.Map;

/**
 * SDD_CLASS_224 — a system setting (key / value), e.g. open_time, hold_hours,
 * bank_name, qr_image_path or an activity rate (act_kayak_rate).
 */
public class Setting {

    private static final ThreadLocal<Map<String, String>> CACHE = new ThreadLocal<>();

    private final String settingKey;
    private final String settingValue;

    public Setting(String settingKey, String settingValue) {
        this.settingKey = settingKey;
        this.settingValue = settingValue;
    }

    public String getSettingKey() { return settingKey; }
    public String getSettingValue() { return settingValue; }

    /** Clears the per-request settings cache (called at the start and end of each request). */
    public static void resetRequestCache() {
        CACHE.remove();
    }

    /** Value of a setting, or def when it is not set. Read once per request. */
    public static String getSetting(String key, String def) {
        Map<String, String> cache = CACHE.get();
        if (cache == null) {
            cache = SettingDA.findAll();
            CACHE.set(cache);
        }
        String v = cache.get(key);
        return v != null ? v : def;
    }

    public static Map<String, String> getAllSettings() {
        return SettingDA.findAll();
    }

    public static void saveSetting(String key, String value) {
        SettingDA.upsert(key, value);
        CACHE.remove();
    }

    /** Closing hour from settings (falls back to 18 if the setting is invalid). */
    public static int closeHour() {
        String ct = getSetting("close_time", "18:00");
        int h = Fn.toInt(ct.split(":")[0]);
        return (h >= 1 && h <= 24) ? h : 18;
    }
}
