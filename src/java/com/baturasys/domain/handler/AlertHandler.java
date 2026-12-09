package com.baturasys.domain.handler;

import static com.baturasys.domain.handler.HandlerException.failIf;

import com.baturasys.dataaccess.AlertDA;
import com.baturasys.domain.entity.Booking;
import com.baturasys.domain.entity.Equipment;
import com.baturasys.domain.entity.MaintenanceTask;
import com.baturasys.util.Row;
import java.util.List;

/** SDD_CLASS_212 — the manager's alerts (UC300). */
public final class AlertHandler {

    private AlertHandler() { }

    /**
     * Runs the automatic checks (overdue maintenance, equipment replacement,
     * unpaid bookings) and returns the alerts: all of them, or only unread ones.
     */
    public static List<Row> listAlerts(boolean all) {
        MaintenanceTask.checkOverdueMaintenance();
        Equipment.checkReplacementReminders();
        Booking.checkExpiredPendingPayments();
        return all ? AlertDA.findAll() : AlertDA.findUnread();
    }

    public static int countUnread() {
        return AlertDA.countUnread();
    }

    public static void markRead(int alertId) {
        failIf(alertId == 0, "Missing alert ID");
        AlertDA.markRead(alertId);
    }

    public static void markAllRead() {
        AlertDA.markAllRead();
    }
}
