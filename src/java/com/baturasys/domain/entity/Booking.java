package com.baturasys.domain.entity;

import com.baturasys.dataaccess.BookingDA;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.*;

/** SDD_CLASS_216 — a booking of one watercraft for one activity, date and slot. */
public class Booking {

    // Booking statuses (bookings.status)
    public static final String PENDING_PAYMENT = "PENDING_PAYMENT";
    public static final String AWAITING_VERIFICATION = "AWAITING_VERIFICATION";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String REJECTED = "REJECTED";
    public static final String CHECKED_IN = "CHECKED_IN";
    public static final String COMPLETED = "COMPLETED";
    public static final String CANCELLED = "CANCELLED";

    /** Off-site pickup times offered on the booking page. */
    public static final List<String> PICKUP_TIMES = Collections.unmodifiableList(Arrays.asList(
            "08:00", "09:00", "10:00", "11:00", "12:00", "13:00", "14:00", "15:00", "16:00", "17:00"));

    /** Serialises "check availability + insert bookings" so two requests can't take the same last unit. */
    public static final Object LOCK = new Object();

    private int id;
    private String bookingReference;
    private String groupRef;
    private Integer customerId;
    private String customerName;
    private String customerPhone;
    private String activityId;
    private String watercraftId;
    private String bookingDate;
    private String bookingTimeSlot;
    private int bookingDurationHours;
    private String rentalType;
    private double amount;
    private String bookingStatus;
    private String paymentReceiptPath;
    private String rejectionReason;
    private Timestamp checkinDate;
    private Timestamp checkoutDate;
    private String returnNotes;
    private Timestamp createdDate;

    public static Booking fromRow(Row r) {
        if (r == null) return null;
        Booking b = new Booking();
        b.id = r.i("id");
        b.bookingReference = r.s("ref");
        b.groupRef = r.s("group_ref");
        b.customerId = r.isNull("customer_id") ? null : r.i("customer_id");
        b.customerName = r.s("customer_name");
        b.customerPhone = r.s("customer_phone");
        b.activityId = r.s("activity_id");
        b.watercraftId = r.s("watercraft_id");
        b.bookingDate = r.s("booking_date");
        b.bookingTimeSlot = r.s("slot");
        b.bookingDurationHours = r.i("hours");
        b.rentalType = r.s("rental_type");
        b.amount = r.d("amount");
        b.bookingStatus = r.s("status");
        b.paymentReceiptPath = r.s("receipt_path");
        b.rejectionReason = r.s("rejection_reason");
        b.checkinDate = r.ts("checkin_at");
        b.checkoutDate = r.ts("checkout_at");
        b.returnNotes = r.s("return_notes");
        b.createdDate = r.ts("created_at");
        return b;
    }

    public int getId() { return id; }
    public String getBookingReference() { return bookingReference; }
    public String getGroupRef() { return groupRef != null ? groupRef : bookingReference; }
    public Integer getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public String getCustomerPhone() { return customerPhone; }
    public String getActivityId() { return activityId; }
    public String getWatercraftId() { return watercraftId; }
    public String getBookingDate() { return bookingDate; }
    public String getBookingTimeSlot() { return bookingTimeSlot; }
    public int getBookingDurationHours() { return bookingDurationHours; }
    public String getRentalType() { return rentalType; }
    public double getAmount() { return amount; }
    public String getBookingStatus() { return bookingStatus; }
    public String getPaymentReceiptPath() { return paymentReceiptPath; }
    public String getRejectionReason() { return rejectionReason; }
    public Timestamp getCheckinDate() { return checkinDate; }
    public Timestamp getCheckoutDate() { return checkoutDate; }
    public String getReturnNotes() { return returnNotes; }
    public Timestamp getCreatedDate() { return createdDate; }

    /** On-site time slots (one hour each). */
    public static List<String> slots() {
        return Arrays.asList("09:00–10:00", "10:00–11:00", "11:00–12:00", "12:00–13:00",
                "13:00–14:00", "14:00–15:00", "15:00–16:00", "16:00–17:00");
    }

    /** Booking date must be a real date, today or later. */
    public static boolean validBookingDate(String date) {
        try {
            return !LocalDate.parse(date).isBefore(LocalDate.now());
        } catch (Exception e) {
            return false;
        }
    }

    /** Next booking reference, e.g. BSY-20260618-0012. */
    public static String generateRef(String date) {
        String d = date.replace("-", "");
        int total = BookingDA.countAll() + 1;
        return "BSY-" + d + "-" + Fn.padLeft(total, 4);
    }

    /** COALESCE(group_ref, ref) of a booking row. */
    public static String groupOf(Row b) {
        return b.s("group_ref") != null ? b.s("group_ref") : b.s("ref");
    }

    /**
     * Groups booking rows (ordered by id) by COALESCE(group_ref, ref), giving one
     * row per checkout: gref, first_id, activity_id, activity_ids, booking_date,
     * slot, amount, total_amount, status, item_count, created_at, customer_name,
     * customer_phone, receipt_path (MIN/SUM/COUNT semantics).
     */
    public static List<Row> groupBookings(List<Row> rows) {
        Map<String, Row> groups = new LinkedHashMap<>();
        Map<String, List<String>> acts = new HashMap<>();
        String[] minCols = {"activity_id", "booking_date", "slot", "status", "created_at",
                            "customer_name", "customer_phone", "receipt_path"};
        for (Row b : rows) {
            String gref = groupOf(b);
            Row g = groups.get(gref);
            if (g == null) {
                g = new Row();
                g.put("gref", gref);
                g.put("first_id", b.i("id"));
                g.put("item_count", 0);
                g.put("amount", 0.0);
                groups.put(gref, g);
                acts.put(gref, new ArrayList<String>());
            }
            g.put("first_id", Math.min(g.i("first_id"), b.i("id")));
            g.put("item_count", g.i("item_count") + 1);
            g.put("amount", g.d("amount") + b.d("amount"));
            g.put("total_amount", g.d("amount"));
            acts.get(gref).add(b.str("activity_id"));
            for (String col : minCols) {
                String v = b.s(col);
                if (v == null) continue;
                String cur = g.s(col);
                if (cur == null || v.compareToIgnoreCase(cur) < 0) g.put(col, v);
            }
        }
        for (Map.Entry<String, Row> e : groups.entrySet()) {
            e.getValue().put("activity_ids", String.join(",", acts.get(e.getKey())));
        }
        return new ArrayList<>(groups.values());
    }

    /** Sorts grouped rows by their (earliest) created_at. */
    public static void sortByCreated(List<Row> rows, final boolean desc) {
        Collections.sort(rows, new Comparator<Row>() {
            @Override
            public int compare(Row a, Row b) {
                int r = a.str("created_at").compareTo(b.str("created_at"));
                return desc ? -r : r;
            }
        });
    }

    /**
     * Cancels PENDING_PAYMENT bookings (grouped by group_ref) that have waited
     * longer than the payment hold time with no receipt uploaded.
     */
    public static void checkExpiredPendingPayments() {
        // Uses the "Payment hold (hours)" value saved on System settings ('hold_hours').
        double holdingHours = Fn.toFloat(Setting.getSetting("hold_hours", Setting.getSetting("holding_hours", "24")));
        if (holdingHours <= 0) holdingHours = 24;
        Timestamp cutoff = new Timestamp(System.currentTimeMillis() - (long) (holdingHours * 3600_000L));
        Map<String, Integer> groups = new LinkedHashMap<>();
        for (Row r : BookingDA.findExpiredPending(cutoff)) {
            String grp = groupOf(r);
            groups.put(grp, groups.getOrDefault(grp, 0) + 1);
        }
        for (Map.Entry<String, Integer> g : groups.entrySet()) {
            BookingDA.cancelPendingGroup(g.getKey());
            String hrs = Fn.numberFormat(holdingHours, 1);
            hrs = Fn.rtrim(Fn.rtrim(hrs, '0'), '.');
            Alert.addAlert("Cancellation", "low", "Booking " + g.getKey() + " auto-cancelled — no payment received within "
                    + hrs + " hour(s) (" + g.getValue() + " item(s)).");
        }
    }
}
