package com.baturasys.dataaccess;

import com.baturasys.util.Row;
import java.util.LinkedHashMap;
import java.util.Map;

/** SDD_CLASS_312 — reads and writes the settings table (key / value pairs). */
public final class SettingDA {

    private SettingDA() { }

    public static Map<String, String> findAll() {
        Map<String, String> map = new LinkedHashMap<>();
        for (Row r : Db.all("SELECT setting_key, setting_value FROM settings")) {
            map.put(r.s("setting_key"), r.s("setting_value"));
        }
        return map;
    }

    /** Insert-or-update a setting. */
    public static void upsert(String key, String value) {
        if (Db.exec("UPDATE settings SET setting_value=? WHERE setting_key=?", value, key) == 0) {
            Db.exec("INSERT INTO settings (setting_key,setting_value) VALUES (?,?)", key, value);
        }
    }
}
