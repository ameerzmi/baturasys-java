package com.baturasys.dataaccess;

import com.baturasys.util.Row;
import java.util.List;

/** SDD_CLASS_311 — reads and writes the alerts table. */
public final class AlertDA {

    private AlertDA() { }

    public static void insertAlert(String kind, String severity, String message) {
        Db.exec("INSERT INTO alerts (kind,severity,message,alert_date) VALUES (?,?,?,CURRENT_DATE)", kind, severity, message);
    }

    public static List<Row> findAll() {
        return Db.all("SELECT * FROM alerts ORDER BY created_at DESC");
    }

    public static List<Row> findUnread() {
        return Db.all("SELECT * FROM alerts WHERE is_read=0 ORDER BY created_at DESC");
    }

    public static List<Row> findRecentUnread(int limit) {
        return Db.all("SELECT * FROM alerts WHERE is_read=0 ORDER BY created_at DESC FETCH FIRST " + Math.max(1, limit) + " ROWS ONLY");
    }

    public static int countUnread() {
        return Db.scalarInt("SELECT COUNT(*) FROM alerts WHERE is_read=0");
    }

    /** Number of alerts whose message contains this text (stops duplicate reminders). */
    public static int countWithMessage(String text) {
        return Db.scalarInt("SELECT COUNT(*) FROM alerts WHERE message LIKE ?", "%" + text + "%");
    }

    public static void markRead(int id) {
        Db.exec("UPDATE alerts SET is_read=1 WHERE id=?", id);
    }

    public static void markAllRead() {
        Db.exec("UPDATE alerts SET is_read=1 WHERE is_read=0");
    }
}
