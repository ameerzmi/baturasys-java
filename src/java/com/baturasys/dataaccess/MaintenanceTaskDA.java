package com.baturasys.dataaccess;

import com.baturasys.util.Row;
import java.util.List;

/** SDD_CLASS_310 — reads and writes the maintenance_tasks table. */
public final class MaintenanceTaskDA {

    private MaintenanceTaskDA() { }

    private static final String STATUS_ORDER =
            "ORDER BY CASE WHEN t.status='OVERDUE' THEN 1 WHEN t.status='IN_PROGRESS' THEN 2 WHEN t.status='SCHEDULED' THEN 3 "
          + "WHEN t.status='COMPLETED' THEN 4 WHEN t.status='APPROVED' THEN 5 ELSE 0 END, t.scheduled_date";

    /** Every task with its watercraft and staff names (manager schedule). */
    public static List<Row> findAll() {
        return Db.all("SELECT t.*, w.name as wc_name, s.name as staff_name FROM maintenance_tasks t "
                + "LEFT JOIN watercraft w ON t.watercraft_id = w.identifier "
                + "LEFT JOIN staff s ON t.assignee_id = s.staff_id " + STATUS_ORDER);
    }

    /** Open tasks assigned to one staff member (staff "My tasks"). */
    public static List<Row> findByAssignee(String staffId) {
        return Db.all("SELECT t.*, w.name as wc_name FROM maintenance_tasks t "
                + "LEFT JOIN watercraft w ON t.watercraft_id = w.identifier "
                + "WHERE t.assignee_id = ? AND t.status NOT IN ('APPROVED') " + STATUS_ORDER, staffId);
    }

    public static Row findById(int id) {
        return Db.one("SELECT * FROM maintenance_tasks WHERE id=?", id);
    }

    public static Row findByIdAndAssignee(int id, String staffId) {
        return Db.one("SELECT * FROM maintenance_tasks WHERE id=? AND assignee_id=?", id, staffId);
    }

    public static Row findByIdWithStatus(int id, String status) {
        return Db.one("SELECT * FROM maintenance_tasks WHERE id=? AND status=?", id, status);
    }

    /** SCHEDULED tasks whose date has passed. */
    public static List<Row> findOverdue() {
        return Db.all("SELECT * FROM maintenance_tasks WHERE status='SCHEDULED' AND scheduled_date < CURRENT_DATE");
    }

    public static int countAll() {
        return Db.scalarInt("SELECT COUNT(*) FROM maintenance_tasks");
    }

    public static int countOpenForAssignee(String staffId) {
        return Db.scalarInt("SELECT COUNT(*) FROM maintenance_tasks WHERE assignee_id=? AND status IN ('SCHEDULED','IN_PROGRESS','OVERDUE')", staffId);
    }

    public static void insertTask(String taskId, String type, String watercraftId, String assigneeId, String scheduledDate, int recurringDays) {
        Db.exec("INSERT INTO maintenance_tasks (task_id, type, watercraft_id, assignee_id, scheduled_date, recurring_days, status) VALUES (?,?,?,?,?,?,'SCHEDULED')",
                taskId, type, watercraftId, assigneeId, scheduledDate, recurringDays);
    }

    public static void updateStatus(int id, String status) {
        Db.exec("UPDATE maintenance_tasks SET status=?, updated_at=CURRENT_TIMESTAMP WHERE id=?", status, id);
    }

    public static void complete(int id, String notes) {
        Db.exec("UPDATE maintenance_tasks SET status='COMPLETED', notes=?, completed_at=CURRENT_TIMESTAMP, updated_at=CURRENT_TIMESTAMP WHERE id=?", notes, id);
    }
}
