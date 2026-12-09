package com.baturasys.dataaccess;

import com.baturasys.util.Row;
import java.util.List;

/**
 * SDD_CLASS_305 — booking items. Each line of the booking cart is saved as
 * one row of the bookings table, so this class reads the item columns
 * (activity, slot, hours, rental type) to work out availability.
 */
public final class BookingItemDA {

    private BookingItemDA() { }

    /** Items on a date that still hold a watercraft (unpaid bookings hold one until auto-cancelled). */
    public static List<Row> findBookedSlots(String date) {
        return Db.all("SELECT id, activity_id, slot, hours, rental_type FROM bookings WHERE booking_date = ? "
                + "AND status IN ('PENDING_PAYMENT','AWAITING_VERIFICATION','CONFIRMED','CHECKED_IN')", date);
    }
}
