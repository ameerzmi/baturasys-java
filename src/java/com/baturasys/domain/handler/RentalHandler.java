package com.baturasys.domain.handler;

import static com.baturasys.domain.handler.HandlerException.failIf;

import com.baturasys.dataaccess.BookingDA;
import com.baturasys.dataaccess.WatercraftDA;
import com.baturasys.domain.entity.Alert;
import com.baturasys.domain.entity.Booking;
import com.baturasys.domain.entity.Watercraft;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.util.*;

/** SDD_CLASS_205 — customer check-in (UC190) and rental return (UC200). */
public final class RentalHandler {

    private RentalHandler() { }

    /** Confirmed bookings waiting to be checked in. */
    public static List<Row> getConfirmedBookings() {
        return BookingDA.findConfirmed();
    }

    /** Confirmed bookings whose reference or customer name contains q. */
    public static List<Row> searchCheckIn(String q) {
        failIf(q == null || q.trim().length() < 2, "Query too short");
        return BookingDA.searchConfirmed(q.trim());
    }

    /** Watercraft that can be given to this booking: available now and not given to another booking in the same slot. */
    public static List<Row> getAvailableWatercraft(int bookingId) {
        failIf(bookingId == 0, "Missing booking ID");
        Row booking = BookingDA.findByIdWithStatus(bookingId, Booking.CONFIRMED);
        failIf(booking == null, "Booking not found or not in CONFIRMED status");

        Set<String> blocked = new HashSet<>();
        for (Row r : BookingDA.findAssignedWatercraft(booking.s("booking_date"), booking.s("slot"), booking.s("activity_id"), bookingId)) {
            blocked.add(r.s("watercraft_id"));
        }
        List<Row> available = new ArrayList<>();
        for (Row w : WatercraftDA.findAvailable(booking.s("activity_id"))) {
            if (!blocked.contains(w.s("identifier"))) available.add(w);
        }
        return available;
    }

    /** Checks the customer in: assigns the watercraft and records the equipment issued. */
    public static void checkIn(int bookingId, String watercraftId, List<String> equipment) {
        failIf(bookingId == 0, "Missing booking ID");
        failIf(Fn.empty(watercraftId), "Please select a watercraft");
        failIf(BookingDA.findByIdWithStatus(bookingId, Booking.CONFIRMED) == null, "Booking not found or not in CONFIRMED status");
        failIf(!Watercraft.AVAILABLE.equals(WatercraftDA.findStatus(watercraftId)), "Selected watercraft is no longer available");

        List<String> parts = new ArrayList<>();
        if (equipment != null) {
            for (String e : equipment) {
                String t = e == null ? "" : e.trim();
                if (!Fn.empty(t)) parts.add(t);
            }
        }
        String equip = String.join(", ", parts);
        BookingDA.checkIn(bookingId, watercraftId, Fn.empty(equip) ? null : equip);
        WatercraftDA.updateStatus(watercraftId, Watercraft.IN_USE);
    }

    /** Rentals that are out now. */
    public static List<Row> getActiveRentals() {
        return BookingDA.findActiveRentals();
    }

    /** Completes a rental. damage = true raises a high alert with the issue notes. */
    public static void processReturn(int bookingId, boolean damage, String issue) {
        failIf(bookingId == 0, "Missing booking ID");
        failIf(damage && Fn.empty(issue), "Notes required when reporting an incident");
        Row booking = BookingDA.findByIdWithStatus(bookingId, Booking.CHECKED_IN);
        failIf(booking == null, "Booking not found or not in CHECKED_IN status");

        BookingDA.completeReturn(bookingId, Fn.empty(issue) ? null : issue);
        WatercraftDA.updateStatus(booking.s("watercraft_id"), Watercraft.AVAILABLE);
        if (damage) {
            Alert.addAlert("Flagged Booking", "high", "Return incident reported for " + booking.s("ref") + ": " + issue);
        }
    }
}
