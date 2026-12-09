package com.baturasys.domain.entity;

import com.baturasys.dataaccess.AlertDA;
import com.baturasys.util.Row;
import java.sql.Timestamp;

/** SDD_CLASS_223 — a system alert shown to the manager. */
public class Alert {

    private int alertId;
    private String alertType;
    private String severity;
    private String message;
    private String alertDate;
    private boolean isRead;
    private Timestamp createdDate;

    public static Alert fromRow(Row r) {
        if (r == null) return null;
        Alert a = new Alert();
        a.alertId = r.i("id");
        a.alertType = r.s("kind");
        a.severity = r.s("severity");
        a.message = r.s("message");
        a.alertDate = r.s("alert_date");
        a.isRead = r.truthy("is_read");
        a.createdDate = r.ts("created_at");
        return a;
    }

    public int getAlertId() { return alertId; }
    public String getAlertType() { return alertType; }
    public String getSeverity() { return severity; }
    public String getMessage() { return message; }
    public String getAlertDate() { return alertDate; }
    public boolean isRead() { return isRead; }
    public Timestamp getCreatedDate() { return createdDate; }

    /** Raises a new alert. severity is "low", "medium" or "high". */
    public static void addAlert(String kind, String severity, String message) {
        AlertDA.insertAlert(kind, severity, message);
    }
}
