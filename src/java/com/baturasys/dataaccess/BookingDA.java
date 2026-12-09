package com.baturasys.dataaccess;

import com.baturasys.util.Row;
import java.sql.Timestamp;
import java.util.List;

/**
 * SDD_CLASS_304 — reads and writes the bookings table.
 * A "group" is all bookings made in one checkout: they share group_ref
 * (older bookings without a group_ref form a group on their own ref).
 */
public final class BookingDA {

    private BookingDA() { }

    private static final String IN_GROUP = "(group_ref=? OR (group_ref IS NULL AND ref=?))";

    // ---------------------------------------------------------------- find

    public static Row findById(int id) {
        return Db.one("SELECT * FROM bookings WHERE id=?", id);
    }

    public static List<Row> findByIds(List<Integer> ids) {
        StringBuilder ph = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) ph.append(i == 0 ? "?" : ",?");
        return Db.all("SELECT * FROM bookings WHERE id IN (" + ph + ")", ids.toArray());
    }

    /** Bookings that share this group_ref, oldest first. */
    public static List<Row> findByGroupRef(String groupRef) {
        return Db.all("SELECT * FROM bookings WHERE group_ref=? ORDER BY id", groupRef);
    }

    /** All bookings of a group (or the single booking with that ref). */
    public static List<Row> findGroup(String groupRef) {
        return Db.all("SELECT * FROM bookings WHERE " + IN_GROUP, groupRef, groupRef);
    }

    public static List<Row> findGroupWithStatus(String groupRef, String status) {
        return Db.all("SELECT * FROM bookings WHERE " + IN_GROUP + " AND status=?", groupRef, groupRef, status);
    }

    /** First booking whose group_ref or ref matches (booking lookup, UC150). */
    public static Row findByRef(String ref) {
        return Db.one("SELECT id, ref, group_ref FROM bookings WHERE group_ref=? OR ref=? ORDER BY id FETCH FIRST 1 ROWS ONLY", ref, ref);
    }

    public static Row findByReceiptPath(String path) {
        return Db.one("SELECT * FROM bookings WHERE receipt_path=? FETCH FIRST 1 ROWS ONLY", path);
    }

    public static List<Row> findByCustomer(int customerId) {
        return Db.all("SELECT * FROM bookings WHERE customer_id=? ORDER BY id", customerId);
    }

    public static List<Row> findByStatus(String status) {
        return Db.all("SELECT * FROM bookings WHERE status=? ORDER BY id", status);
    }

    public static Row findByIdWithStatus(int id, String status) {
        return Db.one("SELECT * FROM bookings WHERE id=? AND status=?", id, status);
    }

    /** Confirmed bookings with their watercraft name, for the check-in list. */
    public static List<Row> findConfirmed() {
        return Db.all("SELECT b.*, w.name as wc_name FROM bookings b "
                + "LEFT JOIN watercraft w ON b.watercraft_id = w.identifier "
                + "WHERE b.status = 'CONFIRMED' ORDER BY b.booking_date, b.slot");
    }

    /** Confirmed bookings whose ref or customer name contains q (check-in search). */
    public static List<Row> searchConfirmed(String q) {
        String like = "%" + q + "%";
        return Db.all("SELECT b.*, w.name as wc_name FROM bookings b "
                + "LEFT JOIN watercraft w ON b.watercraft_id = w.identifier "
                + "WHERE b.status='CONFIRMED' AND (b.ref LIKE ? OR b.customer_name LIKE ?) "
                + "ORDER BY b.booking_date, b.slot FETCH FIRST 10 ROWS ONLY", like, like);
    }

    /** Checked-in rentals with their watercraft name, for the returns list. */
    public static List<Row> findActiveRentals() {
        return Db.all("SELECT b.*, w.name as wc_name FROM bookings b LEFT JOIN watercraft w ON b.watercraft_id=w.identifier WHERE b.status='CHECKED_IN' ORDER BY b.checkin_at");
    }

    /** PENDING_PAYMENT bookings created before the cutoff. */
    public static List<Row> findExpiredPending(Timestamp cutoff) {
        return Db.all("SELECT group_ref, ref FROM bookings WHERE status='PENDING_PAYMENT' AND created_at < ? ORDER BY id", cutoff);
    }

    /** Watercraft already given to another booking in the same date / slot / activity. */
    public static List<Row> findAssignedWatercraft(String date, String slot, String activityId, int excludeId) {
        return Db.all("SELECT watercraft_id FROM bookings WHERE booking_date=? AND slot=? AND activity_id=? AND status IN ('AWAITING_VERIFICATION','CONFIRMED','CHECKED_IN') AND watercraft_id IS NOT NULL AND watercraft_id <> '' AND id <> ?",
                date, slot, activityId, excludeId);
    }

    /** Receipt path of the first booking in a group that has one. */
    public static String findGroupReceipt(String groupRef) {
        Row r = Db.one("SELECT receipt_path FROM bookings WHERE " + IN_GROUP + " AND receipt_path IS NOT NULL ORDER BY id FETCH FIRST 1 ROWS ONLY",
                groupRef, groupRef);
        return r == null ? null : r.s("receipt_path");
    }

    public static String findReceipt(int id) {
        Row r = Db.one("SELECT receipt_path FROM bookings WHERE id=?", id);
        return r == null ? null : r.s("receipt_path");
    }

    // ---------------------------------------------------------------- count

    public static int countAll() {
        return Db.scalarInt("SELECT COUNT(*) FROM bookings");
    }

    public static int countByStatus(String status) {
        return Db.scalarInt("SELECT COUNT(*) FROM bookings WHERE status=?", status);
    }

    /** Number of booking groups with this status. */
    public static int countGroupsByStatus(String status) {
        return Db.scalarInt("SELECT COUNT(DISTINCT COALESCE(group_ref, ref)) FROM bookings WHERE status=?", status);
    }

    public static int countByCustomerAndStatus(int customerId, String status) {
        return Db.scalarInt("SELECT COUNT(*) FROM bookings WHERE customer_id=? AND status=?", customerId, status);
    }

    /** activity_id, cnt of confirmed bookings for today. */
    public static List<Row> countConfirmedTodayByActivity() {
        return Db.all("SELECT activity_id, COUNT(*) AS cnt FROM bookings WHERE status='CONFIRMED' AND booking_date=CURRENT_DATE GROUP BY activity_id");
    }

    // ---------------------------------------------------------------- write

    /** Inserts one PENDING_PAYMENT booking and returns its id. */
    public static int insertBooking(String ref, String groupRef, Integer customerId, String name, String phone,
                                    String activityId, String date, String slot, int hours, String rentalType, double amount) {
        return (int) Db.insert("INSERT INTO bookings (ref,group_ref,customer_id,customer_name,customer_phone,activity_id,booking_date,slot,hours,rental_type,amount,status) VALUES (?,?,?,?,?,?,?,?,?,?,?,'PENDING_PAYMENT')",
                ref, groupRef, customerId, name, phone, activityId, date, slot, hours, rentalType, amount);
    }

    public static void updateStatus(int id, String status) {
        Db.exec("UPDATE bookings SET status=?, updated_at=CURRENT_TIMESTAMP WHERE id=?", status, id);
    }

    public static void reject(int id, String reason) {
        Db.exec("UPDATE bookings SET status='REJECTED', rejection_reason=?, updated_at=CURRENT_TIMESTAMP WHERE id=?", reason, id);
    }

    /** Cancels every still-unpaid booking of a group. */
    public static void cancelPendingGroup(String groupRef) {
        Db.exec("UPDATE bookings SET status='CANCELLED', updated_at=CURRENT_TIMESTAMP WHERE " + IN_GROUP + " AND status='PENDING_PAYMENT'",
                groupRef, groupRef);
    }

    /** Saves the uploaded receipt on a booking that is unpaid or was rejected. */
    public static void saveReceipt(int id, String path) {
        Db.exec("UPDATE bookings SET status='AWAITING_VERIFICATION', receipt_path=? WHERE id=? AND status IN ('PENDING_PAYMENT','REJECTED')", path, id);
    }

    public static void checkIn(int id, String watercraftId, String equipmentAssigned) {
        Db.exec("UPDATE bookings SET status='CHECKED_IN', watercraft_id=?, checkin_at=CURRENT_TIMESTAMP, equipment_assigned=?, updated_at=CURRENT_TIMESTAMP WHERE id=?",
                watercraftId, equipmentAssigned, id);
    }

    public static void completeReturn(int id, String returnNotes) {
        Db.exec("UPDATE bookings SET status='COMPLETED', checkout_at=CURRENT_TIMESTAMP, return_notes=?, updated_at=CURRENT_TIMESTAMP WHERE id=?",
                returnNotes, id);
    }
}
