package com.baturasys.domain.entity;

import com.baturasys.dataaccess.BookingItemDA;
import com.baturasys.dataaccess.WatercraftDA;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.io.Serializable;
import java.util.*;

/**
 * SDD_CLASS_217 — one line of the booking cart (an activity, slot, duration
 * and number of watercraft). Kept in the session until checkout, then saved
 * as bookings.
 */
public class BookingItem implements Serializable {
    private static final long serialVersionUID = 1L;

    public String activityId;
    public String activityName;
    public String emoji;
    public String swatch;
    public String slot;
    public int hours;
    public int count;
    public double rate;
    public String unit;
    public String date;
    public String rentalType;

    /** Price of this item: rate x duration x number of watercraft. */
    public double totalAmount() {
        return rate * hours * count;
    }

    /** Builds a cart line for an activity with the current rate. */
    public static BookingItem addItem(String activityId, String slot, int hours, int count, String date, String rentalType) {
        boolean offsite = "Off-site".equals(rentalType);
        Activity meta = Activity.get(activityId);
        BookingItem item = new BookingItem();
        item.activityId   = activityId;
        item.activityName = activityId.equals("kayak") ? "Kayaking (Single)" : meta.name;
        item.emoji        = meta.emoji;
        item.swatch       = meta.swatch;
        item.slot         = slot;
        item.hours        = hours;
        item.count        = count;
        item.rate         = offsite ? meta.offsiteRate : meta.rate;
        item.unit         = offsite ? meta.offsiteUnit : meta.unit;
        item.date         = date;
        item.rentalType   = rentalType;
        return item;
    }

    /**
     * Availability on a date = fleet size minus bookings that hold a unit, minus
     * the given extra cart items. Bookings whose id is in excludeIds are ignored
     * (used when re-checking bookings that are being re-submitted).
     */
    public static Availability availability(String date, List<BookingItem> extra, Collection<Integer> excludeIds) {
        List<String> allSlots = Booking.slots();
        Map<String, Map<String, Integer>> onOcc = new HashMap<>();
        Map<String, Integer> offOcc = new HashMap<>();

        for (Row bk : BookingItemDA.findBookedSlots(date)) {
            if (excludeIds != null && excludeIds.contains(bk.i("id"))) continue;
            occupy(onOcc, offOcc, allSlots, bk.s("activity_id"), bk.s("rental_type"), bk.s("slot"), bk.i("hours"), 1);
        }
        if (extra != null) {
            for (BookingItem it : extra) {
                if (date.equals(it.date)) occupy(onOcc, offOcc, allSlots, it.activityId, it.rentalType, it.slot, it.hours, it.count);
            }
        }

        Availability a = new Availability();
        for (String act : Activity.IDS) {
            int total = WatercraftDA.countBookable(act);
            Map<String, Integer> occ = onOcc.containsKey(act) ? onOcc.get(act) : new HashMap<String, Integer>();
            Map<String, Integer> m = new LinkedHashMap<>();
            for (String s : allSlots) m.put(s, Math.max(0, total - occ.getOrDefault(s, 0)));
            a.onsite.put(act, m);
            a.offsite.put(act, Math.max(0, total - offOcc.getOrDefault(act, 0)));
        }
        return a;
    }

    private static void occupy(Map<String, Map<String, Integer>> onOcc, Map<String, Integer> offOcc, List<String> allSlots,
                               String act, String rentalType, String slot, int hours, int count) {
        if ("Off-site".equals(rentalType)) {
            offOcc.put(act, offOcc.getOrDefault(act, 0) + count);
            return;
        }
        int start = allSlots.indexOf(slot);
        if (start < 0) return;
        Map<String, Integer> m = onOcc.get(act);
        if (m == null) { m = new HashMap<>(); onOcc.put(act, m); }
        for (int i = 0; i < Math.max(1, hours) && start + i < allSlots.size(); i++) {
            String s = allSlots.get(start + i);
            m.put(s, m.getOrDefault(s, 0) + count);
        }
    }

    /**
     * Validates one requested cart line and checks it still fits.
     * Returns an error message, or null when it can be booked.
     */
    public static String checkItem(BookingItem it, Availability a, int closeHour) {
        if (!Activity.IDS.contains(it.activityId)) return "Please choose a valid activity.";
        if (it.count < 1) return "Please choose at least one watercraft.";
        if ("Off-site".equals(it.rentalType)) {
            if (!Booking.PICKUP_TIMES.contains(it.slot)) return "Please choose a valid pickup time.";
            if (it.hours < 1 || it.hours > 7) return "Off-site rentals are 1 to 7 days.";
            int free = a.offsite.getOrDefault(it.activityId, 0);
            if (it.count > free) return notEnough(free);
        } else {
            if (!Booking.slots().contains(it.slot)) return "Please choose a valid time slot.";
            int startHour = Fn.toInt(it.slot.split(":")[0]);
            if (it.hours < 1 || startHour + it.hours > closeHour) return "That booking would run past closing time.";
            int free = a.onsiteFor(it.activityId, it.slot, it.hours);
            if (it.count > free) return notEnough(free);
        }
        return null;
    }

    private static String notEnough(int free) {
        return free <= 0 ? "Sorry, that time is fully booked. Please choose another slot."
                         : "Sorry, only " + free + " watercraft " + (free == 1 ? "is" : "are") + " still available for that time.";
    }
}
