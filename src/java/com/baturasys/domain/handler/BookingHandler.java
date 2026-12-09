package com.baturasys.domain.handler;

import static com.baturasys.domain.handler.HandlerException.failIf;

import com.baturasys.dataaccess.BookingDA;
import com.baturasys.dataaccess.WatercraftDA;
import com.baturasys.domain.entity.Activity;
import com.baturasys.domain.entity.Alert;
import com.baturasys.domain.entity.Availability;
import com.baturasys.domain.entity.Booking;
import com.baturasys.domain.entity.BookingItem;
import com.baturasys.domain.entity.Setting;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.util.*;

/**
 * SDD_CLASS_201 — making a booking (UC130), checking a booking (UC150)
 * and the customer's booking history / cancellation (UC160).
 */
public final class BookingHandler {

    private BookingHandler() { }

    /** Result of a successful checkout. */
    public static final class Confirmation {
        public final List<Integer> bookingIds;
        public final String groupRef;

        Confirmation(List<Integer> bookingIds, String groupRef) {
            this.bookingIds = bookingIds;
            this.groupRef = groupRef;
        }
    }

    // ---------------------------------------------------------------- landing page / availability

    /**
     * Watercraft free right now for each activity: available units minus
     * today's confirmed bookings, which already claim a unit.
     */
    public static Map<String, Integer> availableNow() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String type : Activity.IDS) counts.put(type, WatercraftDA.countAvailable(type));
        Map<String, Integer> confirmedToday = new HashMap<>();
        for (Row row : BookingDA.countConfirmedTodayByActivity()) {
            confirmedToday.put(row.s("activity_id"), row.i("cnt"));
        }
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            e.setValue(Math.max(0, e.getValue() - confirmedToday.getOrDefault(e.getKey(), 0)));
        }
        return counts;
    }

    /** Free units on a date, counting what is already in this visitor's cart. */
    public static Availability checkAvailability(String date, List<BookingItem> cart) {
        return BookingItem.availability(date, cart, null);
    }

    public static boolean isValidDate(String date) {
        return Booking.validBookingDate(date);
    }

    public static int closeHour() {
        return Setting.closeHour();
    }

    // ---------------------------------------------------------------- cart

    /**
     * Adds a cart line after checking it is valid and still available.
     * Hours are 1-7 and an on-site booking is shortened to end by closing time.
     */
    public static void addToCart(List<BookingItem> cart, String activityId, String slot, int hours, int count,
                                 String date, String rentalType) {
        if (Fn.empty(activityId) || Fn.empty(slot)) return;
        hours = Fn.clamp(hours, 1, 7);
        count = Fn.clamp(count, 1, 10);
        int closeHour = Setting.closeHour();
        if (!"Off-site".equals(rentalType)) {
            int maxHours = closeHour - Fn.toInt(slot.split(":")[0]);
            if (maxHours >= 1) hours = Math.min(hours, maxHours);
        }
        BookingItem item = BookingItem.addItem(activityId, slot, hours, count, date, rentalType);
        String err = BookingItem.checkItem(item, BookingItem.availability(date, cart, null), closeHour);
        failIf(err != null, err);
        cart.add(item);
    }

    public static void removeFromCart(List<BookingItem> cart, int idx) {
        if (idx >= 0 && idx < cart.size()) cart.remove(idx);
    }

    /**
     * Saves the cart as PENDING_PAYMENT bookings (one per watercraft) sharing one
     * group reference. The whole cart is checked again against live availability first.
     */
    public static Confirmation confirmBooking(List<BookingItem> cart, Integer customerId, String name, String phone) {
        failIf(Fn.empty(name) || Fn.empty(phone), "Please enter a valid name and phone number.");
        List<Integer> ids = new ArrayList<>();
        String groupRef = null;
        synchronized (Booking.LOCK) {
            int closeHour = Setting.closeHour();
            List<BookingItem> checked = new ArrayList<>();
            for (BookingItem item : cart) {
                String err = !Booking.validBookingDate(item.date) ? "That booking date is no longer available."
                           : BookingItem.checkItem(item, BookingItem.availability(item.date, checked, null), closeHour);
                failIf(err != null, err + " Please update your booking.");
                checked.add(item);
            }
            for (BookingItem item : cart) {
                for (int i = 0; i < item.count; i++) {
                    String ref = Booking.generateRef(item.date);
                    if (groupRef == null) groupRef = ref;
                    ids.add(BookingDA.insertBooking(ref, groupRef, customerId, name, phone, item.activityId, item.date,
                            item.slot, item.hours, item.rentalType, item.rate * item.hours));
                }
            }
        }
        return new Confirmation(ids, groupRef);
    }

    // ---------------------------------------------------------------- look up / history

    /** First booking with this reference. */
    public static Row lookupBooking(String ref) {
        failIf(Fn.empty(ref), "Please enter a booking reference.");
        Row b = BookingDA.findByRef(ref);
        failIf(b == null, "No booking found with this reference number. Please check and try again.");
        return b;
    }

    public static Row getBooking(int id) {
        return BookingDA.findById(id);
    }

    public static List<Row> getBookings(List<Integer> ids) {
        return ids.isEmpty() ? new ArrayList<Row>() : BookingDA.findByIds(ids);
    }

    /** All bookings made in the same checkout as this one. */
    public static List<Row> getGroup(Row booking) {
        String gref = booking.s("group_ref");
        if (!Fn.empty(gref)) return BookingDA.findByGroupRef(gref);
        List<Row> one = new ArrayList<>();
        one.add(booking);
        return one;
    }

    /** The customer's bookings, one entry per checkout, newest first. */
    public static List<Row> viewHistory(int customerId) {
        List<Row> rows = Booking.groupBookings(BookingDA.findByCustomer(customerId));
        Booking.sortByCreated(rows, true);
        return rows;
    }

    public static int countByStatus(String status) {
        return BookingDA.countByStatus(status);
    }

    /**
     * Cancels a booking group that hasn't been paid for yet.
     * A customer may cancel only their own bookings; staff and managers may cancel
     * any; a guest booking may be cancelled by anyone holding its reference.
     *
     * @param customerId the logged-in customer, or null
     * @param portalUser true for staff and managers
     */
    public static void cancelBooking(String groupRef, int bookingId, Integer customerId, boolean portalUser) {
        List<Row> bookings;
        if (!Fn.empty(groupRef)) bookings = BookingDA.findGroup(groupRef);
        else if (bookingId != 0) {
            bookings = new ArrayList<>();
            Row b = BookingDA.findById(bookingId);
            if (b != null) bookings.add(b);
        } else throw new HandlerException("Missing booking reference");
        failIf(bookings.isEmpty(), "Booking not found");

        Row first = bookings.get(0);
        if (customerId != null) {
            failIf(!first.isNull("customer_id") && first.i("customer_id") != customerId, "Not authorised");
        } else {
            failIf(!portalUser && !first.isNull("customer_id"), "Not authorised");
        }

        String st = first.s("status");
        failIf(!Booking.PENDING_PAYMENT.equals(st) && !Booking.AWAITING_VERIFICATION.equals(st),
                "This booking can no longer be cancelled — payment has already been confirmed.");

        for (Row b : bookings) BookingDA.updateStatus(b.i("id"), Booking.CANCELLED);
        Alert.addAlert("Cancellation", "low", "Booking " + (!Fn.empty(groupRef) ? groupRef : first.s("ref"))
                + " was cancelled (" + bookings.size() + " item(s)).");
    }
}
