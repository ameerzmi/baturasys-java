package com.baturasys.domain.entity;

import com.baturasys.dataaccess.MaintenanceTaskDA;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.sql.Timestamp;

/** SDD_CLASS_222 — a maintenance task for one watercraft. */
public class MaintenanceTask {

    // Task statuses (maintenance_tasks.status)
    public static final String SCHEDULED = "SCHEDULED";
    public static final String OVERDUE = "OVERDUE";
    public static final String IN_PROGRESS = "IN_PROGRESS";
    public static final String COMPLETED = "COMPLETED";
    public static final String APPROVED = "APPROVED";

    private int id;
    private String taskId;
    private String watercraftId;
    private String staffId;
    private String taskType;
    private String scheduledDate;
    private String taskStatus;
    private String notes;
    private int recurringDays;
    private Timestamp completedAt;
    private Timestamp createdDate;

    public static MaintenanceTask fromRow(Row r) {
        if (r == null) return null;
        MaintenanceTask t = new MaintenanceTask();
        t.id = r.i("id");
        t.taskId = r.s("task_id");
        t.watercraftId = r.s("watercraft_id");
        t.staffId = r.s("assignee_id");
        t.taskType = r.s("type");
        t.scheduledDate = r.s("scheduled_date");
        t.taskStatus = r.s("status");
        t.notes = r.s("notes");
        t.recurringDays = r.i("recurring_days");
        t.completedAt = r.ts("completed_at");
        t.createdDate = r.ts("created_at");
        return t;
    }

    public int getId() { return id; }
    public String getTaskId() { return taskId; }
    public String getWatercraftId() { return watercraftId; }
    public String getStaffId() { return staffId; }
    public String getTaskType() { return taskType; }
    public String getScheduledDate() { return scheduledDate; }
    public String getTaskStatus() { return taskStatus; }
    public String getNotes() { return notes; }
    public int getRecurringDays() { return recurringDays; }
    public Timestamp getCompletedAt() { return completedAt; }
    public Timestamp getCreatedDate() { return createdDate; }

    /** Next task ID, e.g. M007. */
    public static String nextTaskId() {
        return "M" + Fn.padLeft(MaintenanceTaskDA.countAll() + 1, 3);
    }

    /** Marks SCHEDULED tasks whose date has passed as OVERDUE and raises one alert for each. */
    public static void checkOverdueMaintenance() {
        for (Row t : MaintenanceTaskDA.findOverdue()) {
            MaintenanceTaskDA.updateStatus(t.i("id"), OVERDUE);
            Alert.addAlert("Overdue Maintenance", "high", t.s("type") + " for " + t.s("watercraft_id")
                    + " is overdue (was due " + Fn.dateLabel(t.s("scheduled_date")) + ").");
        }
    }
}
