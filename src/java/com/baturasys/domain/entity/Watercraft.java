package com.baturasys.domain.entity;

import com.baturasys.dataaccess.WatercraftDA;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.sql.Timestamp;

/** SDD_CLASS_219 — one watercraft unit in the fleet. */
public class Watercraft {

    // Watercraft statuses (watercraft.status)
    public static final String AVAILABLE = "AVAILABLE";
    public static final String IN_USE = "IN_USE";
    public static final String UNDER_MAINTENANCE = "UNDER_MAINTENANCE";
    public static final String RETIRED = "RETIRED";

    private int id;
    private String watercraftId;
    private String watercraftName;
    private String watercraftType;
    private int capacity;
    private double ratePerUnit;
    private Integer yearAcquired;
    private String watercraftStatus;
    private int totalUsageHours;
    private String lastMaintenanceDate;
    private String nextMaintenanceDate;
    private String watercraftCondition;
    private Timestamp createdDate;

    public static Watercraft fromRow(Row r) {
        if (r == null) return null;
        Watercraft w = new Watercraft();
        w.id = r.i("id");
        w.watercraftId = r.s("identifier");
        w.watercraftName = r.s("name");
        w.watercraftType = r.s("activity_id");
        w.capacity = r.i("capacity");
        w.ratePerUnit = r.d("rate_per_unit");
        w.yearAcquired = r.isNull("year_acquired") ? null : r.i("year_acquired");
        w.watercraftStatus = r.s("status");
        w.totalUsageHours = r.i("usage_hours");
        w.lastMaintenanceDate = r.s("last_maintenance");
        w.nextMaintenanceDate = r.s("next_maintenance");
        w.watercraftCondition = r.s("condition_status");
        w.createdDate = r.ts("created_at");
        return w;
    }

    public int getId() { return id; }
    public String getWatercraftId() { return watercraftId; }
    public String getWatercraftName() { return watercraftName; }
    public String getWatercraftType() { return watercraftType; }
    public int getCapacity() { return capacity; }
    public double getRatePerUnit() { return ratePerUnit; }
    public Integer getYearAcquired() { return yearAcquired; }
    public String getWatercraftStatus() { return watercraftStatus; }
    public int getTotalUsageHours() { return totalUsageHours; }
    public String getLastMaintenanceDate() { return lastMaintenanceDate; }
    public String getNextMaintenanceDate() { return nextMaintenanceDate; }
    public String getWatercraftCondition() { return watercraftCondition; }
    public Timestamp getCreatedDate() { return createdDate; }

    /** Next watercraft ID for an activity, e.g. WC-KA-008. */
    public static String nextWatercraftId(String activityId) {
        String prefix = activityId.substring(0, Math.min(2, activityId.length())).toUpperCase();
        return "WC-" + prefix + "-" + Fn.padLeft(WatercraftDA.countByActivity(activityId) + 1, 3);
    }
}
