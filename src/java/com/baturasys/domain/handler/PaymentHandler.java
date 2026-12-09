package com.baturasys.domain.handler;

import static com.baturasys.domain.handler.HandlerException.failIf;

import com.baturasys.dataaccess.BookingDA;
import com.baturasys.dataaccess.WatercraftDA;
import com.baturasys.domain.entity.Alert;
import com.baturasys.domain.entity.Booking;
import com.baturasys.domain.entity.BookingItem;
import com.baturasys.domain.entity.Payment;
import com.baturasys.domain.entity.Watercraft;
import com.baturasys.util.Config;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** SDD_CLASS_204 — paying for a booking (UC140) and verifying payments (UC180). */
public final class PaymentHandler {

    private PaymentHandler() { }

    // ---------------------------------------------------------------- customer: upload receipt

    /** Bookings that still need a receipt (unpaid, or the last receipt was rejected). */
    public static List<Row> payableBookings(List<Row> bookings) {
        List<Row> payable = new ArrayList<>();
        for (Row b : bookings) {
            String st = b.s("status");
            if (Booking.PENDING_PAYMENT.equals(st) || Booking.REJECTED.equals(st)) payable.add(b);
        }
        return payable;
    }

    /**
     * Saves the DuitNow receipt for the payable bookings and sends them for verification.
     * A rejected booking gave its watercraft back, so it is checked to still be free.
     *
     * @param fileName name of the uploaded file (for the extension)
     * @param size     size of the upload in bytes
     */
    public static void uploadReceipt(List<Row> payable, int firstBookingId, String fileName, long size, InputStream data)
            throws IOException {
        failIf(fileName == null || fileName.isEmpty(), "Please choose a receipt image.");
        failIf(!fileName.toLowerCase().matches(".*\\.(jpg|jpeg|png)$"), "Only JPG, JPEG and PNG image files are allowed.");
        failIf(size > Config.MAX_UPLOAD_BYTES, "File size exceeds the 5 MB limit. Please upload a smaller image.");

        synchronized (Booking.LOCK) {
            List<Integer> payableIds = new ArrayList<>();
            for (Row b : payable) payableIds.add(b.i("id"));
            List<BookingItem> checked = new ArrayList<>();
            for (Row b : payable) {
                if (!Booking.REJECTED.equals(b.s("status"))) continue;
                // legacy slots outside the bookable list aren't tracked by availability
                if (!Booking.slots().contains(b.s("slot")) && !Booking.PICKUP_TIMES.contains(b.s("slot"))) continue;
                BookingItem it = new BookingItem();
                it.activityId = b.s("activity_id"); it.slot = b.s("slot"); it.hours = b.i("hours");
                it.count = 1; it.date = b.s("booking_date"); it.rentalType = b.s("rental_type");
                String err = BookingItem.checkItem(it, BookingItem.availability(it.date, checked, payableIds), 24);
                failIf(err != null, err + " Please make a new booking.");
                checked.add(it);
            }

            String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
            File dir = new File(Config.UPLOAD_DIR + "receipts/");
            if (!dir.isDirectory()) dir.mkdirs();
            String destName = "receipt_" + firstBookingId + "_" + (System.currentTimeMillis() / 1000L) + "." + ext;
            Files.copy(data, new File(dir, destName).toPath(), StandardCopyOption.REPLACE_EXISTING);
            String relPath = "receipts/" + destName;

            for (Integer bid : payableIds) BookingDA.saveReceipt(bid, relPath);
        }
    }

    // ---------------------------------------------------------------- staff: verification

    /** Booking groups waiting for verification, oldest first (expired unpaid bookings are cancelled first). */
    public static List<Row> getVerificationQueue() {
        Booking.checkExpiredPendingPayments();
        List<Row> rows = Booking.groupBookings(BookingDA.findByStatus(Booking.AWAITING_VERIFICATION));
        Booking.sortByCreated(rows, false);
        return rows;
    }

    /** Number of booking groups waiting for verification. */
    public static int countAwaiting() {
        return BookingDA.countGroupsByStatus(Booking.AWAITING_VERIFICATION);
    }

    /** Path of the receipt for a booking group (or a single booking id), or null. */
    public static String viewReceipt(String groupRef, int bookingId) {
        String path = null;
        if (!Fn.empty(groupRef)) path = BookingDA.findGroupReceipt(groupRef);
        else if (bookingId != 0) path = BookingDA.findReceipt(bookingId);
        return Fn.empty(path) ? null : path;
    }

    /** Booking that owns an uploaded receipt (to check who may download it). */
    public static Row findBookingByReceipt(String path) {
        return BookingDA.findByReceiptPath(path);
    }

    /** Confirms every booking in the group and records the rental payment. */
    public static void approvePayment(String groupRef) {
        failIf(Fn.empty(groupRef), "Missing booking reference");
        List<Row> bookings = BookingDA.findGroupWithStatus(groupRef, Booking.AWAITING_VERIFICATION);
        failIf(bookings.isEmpty(), "Booking not found or not awaiting verification");

        double total = 0;
        for (Row b : bookings) {
            BookingDA.updateStatus(b.i("id"), Booking.CONFIRMED);
            if (b.truthy("watercraft_id")) WatercraftDA.updateStatus(b.s("watercraft_id"), Watercraft.AVAILABLE);
            total += b.d("amount");
        }
        Payment.addTransaction(groupRef, Fn.today(), total, "DuitNow", Payment.RENTAL);
        Alert.addAlert("Payment", "low", "Payment verified for " + groupRef + " — " + bookings.size() + " booking(s) confirmed.");
    }

    /** Rejects the receipt of every booking in the group; the customer may upload a new one. */
    public static void rejectPayment(String groupRef, String reason) {
        failIf(Fn.empty(groupRef), "Missing booking reference");
        failIf(Fn.empty(reason), "Please select a reason or type a custom reason.");
        List<Row> bookings = BookingDA.findGroupWithStatus(groupRef, Booking.AWAITING_VERIFICATION);
        failIf(bookings.isEmpty(), "Booking not found or not awaiting verification");

        for (Row b : bookings) {
            BookingDA.reject(b.i("id"), reason);
            if (b.truthy("watercraft_id")) WatercraftDA.updateStatus(b.s("watercraft_id"), Watercraft.AVAILABLE);
        }
        Alert.addAlert("Payment", "medium", "Payment rejected for " + groupRef + ": " + reason);
    }
}
