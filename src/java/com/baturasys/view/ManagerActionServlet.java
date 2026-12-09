package com.baturasys.view;

import com.baturasys.domain.handler.AlertHandler;
import com.baturasys.domain.handler.EquipmentHandler;
import com.baturasys.domain.handler.HandlerException;
import com.baturasys.domain.handler.MaintenanceHandler;
import com.baturasys.domain.handler.SettingHandler;
import com.baturasys.domain.handler.StaffHandler;
import com.baturasys.domain.handler.WatercraftHandler;
import com.baturasys.util.Config;
import com.baturasys.util.Fn;
import java.io.*;
import java.util.*;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.Part;

/**
 * JSON actions for the manager console. Reads the request, calls the handler
 * (EquipmentHandler, WatercraftHandler, MaintenanceHandler, StaffHandler,
 * SettingHandler, AlertHandler) and returns the result as JSON.
 */
@WebServlet(name = "ManagerActionServlet", urlPatterns = {"/api/manager-action"})
@MultipartConfig(maxFileSize = 52428800L, maxRequestSize = 62914560L)
public class ManagerActionServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void handle(Ctx c) {
        if (!c.requireManager()) return;

        String action = c.post("action");
        try {
            switch (action) {
                case "upload_qr":            uploadQr(c); break;
                case "add_equipment":        addEquipment(c); break;
                case "edit_equipment":       editEquipment(c); break;
                case "retire_equipment":     retireEquipment(c); break;
                case "add_watercraft":       addWatercraft(c); break;
                case "edit_watercraft":      editWatercraft(c); break;
                case "retire_watercraft":    retireWatercraft(c); break;
                case "schedule_task":        scheduleTask(c); break;
                case "approve_task":         approveTask(c); break;
                case "reopen_task":          reopenTask(c); break;
                case "add_staff":            addStaff(c); break;
                case "deactivate_staff":     setStaffStatus(c, "Deactivated"); break;
                case "activate_staff":       setStaffStatus(c, "Active"); break;
                case "reset_staff_pw":       resetStaffPw(c); break;
                case "save_payment":         savePayment(c); break;
                case "save_settings":        saveSettings(c); break;
                case "save_activity":        saveActivity(c); break;
                case "mark_alert_read":      markAlertRead(c); break;
                case "mark_all_alerts_read": markAllAlertsRead(); break;
                default:                     jsonErr("Unknown action");
            }
        } catch (JsonExit | HandlerException e) {
            throw e;
        } catch (Exception e) {
            jsonErr("Server error: " + e.getMessage());
        }
    }

    // ---------- QR upload (SettingHandler) ----------

    private void uploadQr(Ctx c) throws IOException, ServletException {
        Part file;
        try {
            file = c.req.getPart("qr_file");
        } catch (IllegalStateException e) {
            jsonErr("File too large (max 5 MB)");
            return;
        }
        if (file == null || file.getSubmittedFileName() == null || file.getSubmittedFileName().isEmpty()) {
            jsonErr("No file uploaded");
        }
        if (file.getSize() > Config.MAX_UPLOAD_BYTES) jsonErr("File too large (max 5 MB)");

        String filename = SettingHandler.uploadQr(readAll(file));
        jsonOk(map("url", c.UPLOAD_URL + filename));
    }

    static byte[] readAll(Part part) throws IOException {
        try (InputStream in = part.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }

    // ---------- Equipment (EquipmentHandler) ----------

    private void addEquipment(Ctx c) {
        List<String> ids = EquipmentHandler.addEquipment(p(c, "type").trim(), p(c, "size").trim(), p(c, "count").trim());
        jsonOk(map("message", ids.size() + " item(s) added", "equipment_ids", ids));
    }

    private void editEquipment(Ctx c) {
        String cond = c.has("condition_status") ? c.post("condition_status").trim() : "Good";
        EquipmentHandler.editEquipment(Fn.toInt(p(c, "equip_db_id")), p(c, "type").trim(), p(c, "size").trim(), cond);
        jsonOk(map("message", "Equipment updated"));
    }

    private void retireEquipment(Ctx c) {
        EquipmentHandler.retireEquipment(Fn.toInt(p(c, "equip_db_id")));
        jsonOk(map("message", "Equipment retired"));
    }

    // ---------- Watercraft (WatercraftHandler) ----------

    private void addWatercraft(Ctx c) {
        int capacity = c.has("capacity") ? Fn.toInt(c.post("capacity")) : 1;
        String identifier = WatercraftHandler.addWatercraft(p(c, "name").trim(), p(c, "activity_id").trim(), capacity,
                Fn.toFloat(p(c, "rate_per_unit")), p(c, "year_acquired").trim());
        jsonOk(map("message", "Watercraft added", "identifier", identifier));
    }

    private void editWatercraft(Ctx c) {
        int capacity = c.has("capacity") ? Fn.toInt(c.post("capacity")) : 1;
        String status = c.has("status") ? c.post("status").trim() : "AVAILABLE";
        WatercraftHandler.editWatercraft(Fn.toInt(p(c, "wc_id")), p(c, "name").trim(), p(c, "activity_id").trim(), capacity,
                Fn.toFloat(p(c, "rate_per_unit")), status, p(c, "year_acquired").trim());
        jsonOk(map("message", "Watercraft updated"));
    }

    private void retireWatercraft(Ctx c) {
        WatercraftHandler.retireWatercraft(Fn.toInt(p(c, "wc_id")));
        jsonOk(map("message", "Watercraft retired"));
    }

    // ---------- Maintenance (MaintenanceHandler) ----------

    private void scheduleTask(Ctx c) {
        String recurRaw = c.has("recurring_days") ? c.post("recurring_days").trim() : "0";
        String taskId = MaintenanceHandler.scheduleTask(p(c, "type").trim(), p(c, "watercraft_id").trim(),
                p(c, "assignee_id").trim(), p(c, "scheduled_date").trim(), recurRaw);
        jsonOk(map("message", "Task scheduled", "task_id", taskId));
    }

    private void approveTask(Ctx c) {
        MaintenanceHandler.approveTask(Fn.toInt(p(c, "task_id")));
        jsonOk(map("message", "Task approved"));
    }

    private void reopenTask(Ctx c) {
        MaintenanceHandler.reopenTask(Fn.toInt(p(c, "task_id")));
        jsonOk(map("message", "Task reopened"));
    }

    // ---------- Staff (StaffHandler) ----------

    private void addStaff(Ctx c) {
        String staffId = StaffHandler.addStaff(p(c, "name").trim(), p(c, "email").trim(), p(c, "phone").trim(), p(c, "password"));
        jsonOk(map("message", "Staff account created", "staff_id", staffId));
    }

    private void setStaffStatus(Ctx c, String status) {
        StaffHandler.setStaffStatus(Fn.toInt(p(c, "staff_db_id")), status);
        jsonOk(map("message", "Staff status updated"));
    }

    private void resetStaffPw(Ctx c) {
        StaffHandler.resetPassword(Fn.toInt(p(c, "staff_db_id")), p(c, "new_password"));
        jsonOk(map("message", "Password reset successfully"));
    }

    // ---------- Settings (SettingHandler) ----------

    private void savePayment(Ctx c) {
        SettingHandler.savePaymentDetails(p(c, "bank_name").trim(), p(c, "bank_account").trim(), p(c, "bank_holder").trim());
        jsonOk(map("message", "Payment settings saved"));
    }

    private void saveSettings(Ctx c) {
        Map<String, String> values = new HashMap<>();
        for (String key : new String[]{"open_time", "close_time", "operating_days", "hold_hours", "cancel_hours"}) {
            if (c.has(key)) values.put(key, c.post(key));
        }
        SettingHandler.saveSystemSettings(values);
        jsonOk(map("message", "Settings saved"));
    }

    private void saveActivity(Ctx c) {
        SettingHandler.saveActivity(p(c, "activity_id").trim(), p(c, "name").trim(), p(c, "unit").trim(), Fn.toFloat(p(c, "rate")));
        jsonOk(map("message", "Activity updated"));
    }

    // ---------- Alerts (AlertHandler) ----------

    private void markAlertRead(Ctx c) {
        AlertHandler.markRead(Fn.toInt(p(c, "alert_id")));
        jsonOk(map("message", "Alert marked as read"));
    }

    private void markAllAlertsRead() {
        AlertHandler.markAllRead();
        jsonOk(map("message", "All alerts marked as read"));
    }
}
