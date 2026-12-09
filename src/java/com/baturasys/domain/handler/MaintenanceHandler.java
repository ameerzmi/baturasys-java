package com.baturasys.domain.handler;

import static com.baturasys.domain.handler.HandlerException.failIf;

import com.baturasys.dataaccess.MaintenanceTaskDA;
import com.baturasys.dataaccess.WatercraftDA;
import com.baturasys.domain.entity.Alert;
import com.baturasys.domain.entity.MaintenanceTask;
import com.baturasys.domain.entity.Watercraft;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.time.LocalDate;
import java.util.List;

/** SDD_CLASS_207 — staff maintenance tasks (UC220) and the manager's schedule (UC250). */
public final class MaintenanceHandler {

    private MaintenanceHandler() { }

    // ---------------------------------------------------------------- staff

    public static List<Row> getMyTasks(String staffId) {
        return MaintenanceTaskDA.findByAssignee(staffId);
    }

    /** Tasks assigned to this staff member that still need work. */
    public static int countOpenTasks(String staffId) {
        return MaintenanceTaskDA.countOpenForAssignee(staffId);
    }

    /** Staff start a scheduled or overdue task; the watercraft goes under maintenance. */
    public static void startTask(int taskId, String staffId) {
        failIf(taskId == 0, "Missing task ID");
        MaintenanceTask task = MaintenanceTask.fromRow(MaintenanceTaskDA.findByIdAndAssignee(taskId, staffId));
        failIf(task == null, "Task not found or not assigned to you");
        String st = task.getTaskStatus();
        failIf(!MaintenanceTask.SCHEDULED.equals(st) && !MaintenanceTask.OVERDUE.equals(st), "Task cannot be started in its current status");

        MaintenanceTaskDA.updateStatus(taskId, MaintenanceTask.IN_PROGRESS);
        WatercraftDA.updateStatus(task.getWatercraftId(), Watercraft.UNDER_MAINTENANCE);
    }

    /** Staff finish a task in progress; it then waits for the manager's approval. */
    public static void completeTask(int taskId, String staffId, String note) {
        failIf(taskId == 0, "Missing task ID");
        failIf(Fn.empty(note), "Maintenance notes are required");
        MaintenanceTask task = MaintenanceTask.fromRow(MaintenanceTaskDA.findByIdAndAssignee(taskId, staffId));
        failIf(task == null, "Task not found or not assigned to you");
        failIf(!MaintenanceTask.IN_PROGRESS.equals(task.getTaskStatus()), "Task must be in progress to complete");

        MaintenanceTaskDA.complete(taskId, note);
        Alert.addAlert("Maintenance", "low", "Maintenance task #" + taskId + " completed — awaiting manager approval.");
    }

    // ---------------------------------------------------------------- manager

    public static List<Row> listTasks() {
        return MaintenanceTaskDA.findAll();
    }

    /** Schedules a task and returns its ID. recurringDays is 0-365 (0 = once). */
    public static String scheduleTask(String type, String watercraftId, String assigneeId, String scheduledDate, String recurringDays) {
        failIf(Fn.empty(type) || Fn.empty(watercraftId) || Fn.empty(assigneeId) || Fn.empty(scheduledDate),
                "All required fields must be filled");
        failIf(!Fn.ctypeDigit(recurringDays) || Fn.toInt(recurringDays) > 365, "Repeat every (days) must be a whole number from 0 to 365");

        String taskId = MaintenanceTask.nextTaskId();
        MaintenanceTaskDA.insertTask(taskId, type, watercraftId, assigneeId, scheduledDate, Fn.toInt(recurringDays));
        Alert.addAlert("Maintenance", "low", "Maintenance task scheduled: " + type + " for " + watercraftId + " on " + scheduledDate);
        return taskId;
    }

    /** Approves a completed task, frees the watercraft and schedules the next one if it repeats. */
    public static void approveTask(int taskId) {
        failIf(taskId == 0, "Missing task ID");
        MaintenanceTask task = MaintenanceTask.fromRow(MaintenanceTaskDA.findByIdWithStatus(taskId, MaintenanceTask.COMPLETED));
        failIf(task == null, "Task not found or not awaiting approval");

        MaintenanceTaskDA.updateStatus(taskId, MaintenanceTask.APPROVED);
        if (Watercraft.UNDER_MAINTENANCE.equals(WatercraftDA.findStatus(task.getWatercraftId()))) {
            WatercraftDA.updateStatus(task.getWatercraftId(), Watercraft.AVAILABLE);
        }
        if (task.getRecurringDays() > 0) {
            String nextDate = LocalDate.parse(task.getScheduledDate()).plusDays(task.getRecurringDays()).toString();
            MaintenanceTaskDA.insertTask(MaintenanceTask.nextTaskId(), task.getTaskType(), task.getWatercraftId(),
                    task.getStaffId(), nextDate, task.getRecurringDays());
        }
    }

    /** Sends a task back to the staff member (status IN_PROGRESS). */
    public static void reopenTask(int taskId) {
        failIf(taskId == 0, "Missing task ID");
        failIf(MaintenanceTaskDA.findById(taskId) == null, "Task not found");
        MaintenanceTaskDA.updateStatus(taskId, MaintenanceTask.IN_PROGRESS);
    }
}
