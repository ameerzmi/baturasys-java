package com.baturasys.view;

import com.baturasys.domain.handler.BookingHandler;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;

/** JSON actions for customers: cancel a booking (calls BookingHandler). */
@WebServlet(name = "BookingActionServlet", urlPatterns = {"/api/booking-action"})
@MultipartConfig
public class BookingActionServlet extends ApiServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void handle(Ctx c) {
        String action = c.has("action") ? c.post("action") : "";
        switch (action) {
            case "cancel":
                cancelBooking(c);
                break;
            default:
                jsonErr("Unknown action");
        }
    }

    private void cancelBooking(Ctx c) {
        String groupRef = p(c, "group_ref").trim();
        int bookingId = Fn.toInt(p(c, "booking_id"));
        Row cust = c.currentCustomer();
        Integer customerId = cust != null ? cust.i("id") : null;

        BookingHandler.cancelBooking(groupRef, bookingId, customerId, c.isStaff() || c.isManager());
        c.sessRemove("booking_draft");
        jsonOk(map("message", "Booking cancelled"));
    }
}
