package com.baturasys.domain.handler;

import static com.baturasys.domain.handler.HandlerException.failIf;

import com.baturasys.dataaccess.DbInit;
import com.baturasys.dataaccess.DemoSeed;
import com.baturasys.dataaccess.ManagerDA;
import com.baturasys.domain.entity.Activity;
import com.baturasys.domain.entity.Setting;
import com.baturasys.util.Config;
import com.baturasys.util.Fn;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

/** SDD_CLASS_210 — payment settings (UC270) and system settings (UC280). */
public final class SettingHandler {

    /** Settings the System settings page may change. */
    private static final String[] SYSTEM_KEYS = {"open_time", "close_time", "operating_days", "hold_hours", "cancel_hours"};

    private SettingHandler() { }

    public static Map<String, String> getAllSettings() {
        return Setting.getAllSettings();
    }

    public static void savePaymentDetails(String bankName, String bankAccount, String bankHolder) {
        Setting.saveSetting("bank_name", bankName);
        Setting.saveSetting("bank_account", bankAccount);
        Setting.saveSetting("bank_holder", bankHolder);
    }

    /**
     * Saves the DuitNow QR image (PNG or JPG, at most 5 MB) and returns its file name.
     * The type is checked from the file content, not the name.
     */
    public static String uploadQr(byte[] data) throws IOException {
        failIf(data.length > Config.MAX_UPLOAD_BYTES, "File too large (max 5 MB)");
        String mime = sniffMime(data);
        failIf(!"image/png".equals(mime) && !"image/jpeg".equals(mime), "Only PNG and JPG allowed");

        String filename = "duitnow_qr." + ("image/png".equals(mime) ? "png" : "jpg");
        File dir = new File(Config.UPLOAD_DIR);
        failIf(!dir.isDirectory() && !dir.mkdirs(), "Failed to save file");
        try {
            Files.write(new File(dir, filename).toPath(), data);
        } catch (IOException e) {
            throw new HandlerException("Failed to save file");
        }
        Setting.saveSetting("qr_image_path", filename);
        return filename;
    }

    private static String sniffMime(byte[] d) {
        if (d.length >= 8 && (d[0] & 0xff) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') return "image/png";
        if (d.length >= 3 && (d[0] & 0xff) == 0xFF && (d[1] & 0xff) == 0xD8 && (d[2] & 0xff) == 0xFF) return "image/jpeg";
        return "application/octet-stream";
    }

    /** Saves the opening hours and booking policy. Only the keys present in values are changed. */
    public static void saveSystemSettings(Map<String, String> values) {
        for (String key : SYSTEM_KEYS) {
            if (values.containsKey(key)) Setting.saveSetting(key, values.get(key).trim());
        }
    }

    /** Changes an activity's display name, price unit and rate. */
    public static void saveActivity(String activityId, String name, String unit, double rate) {
        failIf(!Activity.IDS.contains(activityId), "Invalid activity");
        failIf(Fn.empty(name), "Name is required");
        failIf(Fn.empty(unit), "Unit is required");
        failIf(rate <= 0, "Rate must be greater than 0");
        Setting.saveSetting("act_" + activityId + "_name", name);
        Setting.saveSetting("act_" + activityId + "_unit", unit);
        Setting.saveSetting("act_" + activityId + "_rate", Fn.phpFloatStr(rate));
    }

    // ---------------------------------------------------------------- setup page (demo data)

    public static boolean hasTables() {
        return DbInit.hasTables();
    }

    /** A fresh install has no manager yet, so nobody could log in to confirm a reset. */
    public static boolean isFreshInstall() {
        return ManagerDA.countAll() == 0;
    }

    /** Deletes ALL data and loads the demo data again. */
    public static void resetDemoData(List<String> messages) {
        DemoSeed.run(messages);
    }
}
