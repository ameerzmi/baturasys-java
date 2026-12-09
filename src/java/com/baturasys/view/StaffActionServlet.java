package com.baturasys.view;

import com.baturasys.domain.handler.EquipmentHandler;
import com.baturasys.domain.handler.HandlerException;
import com.baturasys.domain.handler.MaintenanceHandler;
import com.baturasys.domain.handler.PaymentHandler;
import com.baturasys.domain.handler.RentalHandler;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.util.*;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;

/**
 * JSON actions for the staff portal. Reads the request, calls the handler
 * (PaymentHandler, RentalHandler, EquipmentHandler, MaintenanceHandler) and
 * returns the result as JSON.
 */
@WebServlet(name = "StaffActionServlet", urlPatterns = {"/api/staff-action"})
@MultipartConfig
public class StaffActionServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void handle(Ctx c) {
        if (!c.requireStaff()) return;

        // receipt_img is loaded as img.src (GET), so handle before JSON
        String getAction = c.req.getQueryString() != null ? c.get("action") : "";
        if ("receipt_img".equals(getAction) && "GET".equalsIgnoreCase(c.req.getMethod())) {
            String groupRef = c.get("group_ref").trim();
            int bookingId = Fn.toInt(c.has("id") ? c.get("id") : c.get("booking_id"));
            String path = PaymentHandler.viewReceipt(groupRef, bookingId);
            if (path != null) {
                c.redirect(c.UPLOAD_URL + path);
                return;
            }
            try {
                c.res.setStatus(404);
                c.res.setContentType("text/plain; charset=UTF-8");
                c.res.getWriter().print("Receipt not found");
            } catch (java.io.IOException ignored) { }
            return;
        }

        String action = c.post("action");
        try {
            switch (action) {
                case "approve":        approvePayment(c); break;
                case "reject":         rejectPayment(c); break;
                case "receipt_img":    receiptImg(c); break;
                case "checkin_search": checkinSearch(c); break;
                case "available_wc":   availableWatercraft(c); break;
                case "checkin":        checkin(c); break;
                case "return":         processReturn(c); break;
                case "equip_update":   equipUpdate(c); break;
                case "flag_equip":     flagEquip(c); break;
                case "task_start":     taskStart(c); break;
                case "task_complete":  taskComplete(c); break;
                default:               jsonErr("Unknown action");
            }
        } catch (JsonExit | HandlerException e) {
            throw e;
        } catch (RuntimeException e) {
            jsonErr("Server error: " + e.getMessage());
        }
    }

    // ---------- Payment verification (PaymentHandler) ----------

    private void approvePayment(Ctx c) {
        PaymentHandler.approvePayment(p(c, "group_ref").trim());
        jsonOk(map("message", "Payment approved"));
    }

    private void rejectPayment(Ctx c) {
        String custom = p(c, "reason").trim();
        String preset = p(c, "preset").trim();
        PaymentHandler.rejectPayment(p(c, "group_ref").trim(), !Fn.empty(custom) ? custom : preset);
        jsonOk(map("message", "Payment rejected"));
    }

    private void receiptImg(Ctx c) {
        String raw = c.has("booking_id") ? c.post("booking_id") : (c.has("id") ? c.get("id") : "");
        int bookingId = Fn.toInt(raw);
        if (bookingId == 0) jsonErr("Missing booking ID");
        String path = PaymentHandler.viewReceipt(null, bookingId);
        if (path == null) jsonErr("No receipt found");
        jsonOk(map("url", c.UPLOAD_URL + path));
    }

    // ---------- Check-in (RentalHandler) ----------

    private void availableWatercraft(Ctx c) {
        List<Map<String, Object>> available = new ArrayList<>();
        for (Row w : RentalHandler.getAvailableWatercraft(Fn.toInt(p(c, "booking_id")))) {
            available.add(map("identifier", w.s("identifier"), "name", w.s("name"),
                    "usage_hours", w.i("usage_hours"), "condition_status", w.s("condition_status")));
        }
        jsonOk(map("watercraft", available));
    }

    private void checkinSearch(Ctx c) {
        List<Row> rows = RentalHandler.searchCheckIn(p(c, "q"));

        StringBuilder html = new StringBuilder();
        if (rows.isEmpty()) {
            html.append("<div style=\"padding:14px;font-size:13px;color:var(--muted)\">No confirmed bookings matched.</div>");
        } else {
            for (Row b : rows) {
                String custName = Fn.h(b.s("customer_name"));
                String wcName = Fn.h(Fn.coalesce(b.s("wc_name"), b.s("watercraft_id")));
                String ref = Fn.h(b.s("ref"));
                String slot = Fn.h(b.s("slot"));
                html.append("<div class=\"bsy-row\" style=\"padding:12px 16px;display:flex;align-items:center;gap:12px;border-bottom:1px solid var(--border-2)\">")
                    .append("<div style=\"flex:1\">")
                    .append("<div class=\"fw-800 fs-13\">").append(custName).append("</div>")
                    .append("<div class=\"fs-12 mono text-muted\">").append(ref).append(" · ").append(slot).append(" · ").append(wcName).append("</div>")
                    .append("</div>")
                    .append("<button class=\"btn btn-brand btn-xs\" onclick=\"openCheckinModal(").append(b.i("id"))
                    .append(",'").append(Fn.jsAttr(b.s("ref"))).append("','").append(Fn.jsAttr(b.s("customer_name"))).append("')\">Check in</button>")
                    .append("</div>");
            }
        }
        jsonOk(map("html", html.toString()));
    }

    private void checkin(Ctx c) {
        String[] equipRaw = c.req.getParameterValues("equip[]");
        if (equipRaw == null) equipRaw = c.req.getParameterValues("equip");
        RentalHandler.checkIn(Fn.toInt(p(c, "booking_id")), p(c, "watercraft_id").trim(),
                equipRaw == null ? null : Arrays.asList(equipRaw));
        jsonOk(map("message", "Customer checked in"));
    }

    // ---------- Returns (RentalHandler) ----------

    private void processReturn(Ctx c) {
        String damage = c.has("damage") ? c.post("damage") : "no";
        RentalHandler.processReturn(Fn.toInt(p(c, "booking_id")), "yes".equals(damage), p(c, "issue").trim());
        jsonOk(map("message", "Return processed"));
    }

    // ---------- Equipment (EquipmentHandler) ----------

    private void equipUpdate(Ctx c) {
        EquipmentHandler.updateCondition(Fn.toInt(p(c, "equip_id")), p(c, "cond").trim(), p(c, "note").trim());
        jsonOk(map("message", "Condition updated"));
    }

    private void flagEquip(Ctx c) {
        EquipmentHandler.flagEquipment(Fn.toInt(p(c, "equip_id")));
        jsonOk(map("message", "Equipment flagged"));
    }

    // ---------- Maintenance (MaintenanceHandler) ----------

    private void taskStart(Ctx c) {
        MaintenanceHandler.startTask(Fn.toInt(p(c, "task_id")), c.currentStaff().s("staff_id"));
        jsonOk(map("message", "Task started"));
    }

    private void taskComplete(Ctx c) {
        MaintenanceHandler.completeTask(Fn.toInt(p(c, "task_id")), c.currentStaff().s("staff_id"), p(c, "note").trim());
        jsonOk(map("message", "Task submitted for approval"));
    }
}
