package com.baturasys.domain.handler;

import static com.baturasys.domain.handler.HandlerException.failIf;

import com.baturasys.dataaccess.BookingDA;
import com.baturasys.dataaccess.CustomerDA;
import com.baturasys.domain.entity.Booking;
import com.baturasys.domain.entity.Customer;
import com.baturasys.util.BCrypt;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.security.SecureRandom;

/** SDD_CLASS_202 — customer sign-up (UC110) and profile (UC170). */
public final class CustomerHandler {

    private CustomerHandler() { }

    /** Creates an account and returns the details to keep in the session. */
    public static Row registerCustomer(String name, String email, String phone, String icNumber, String password) {
        failIf(Fn.empty(name) || Fn.empty(email) || Fn.empty(password), "Please fill in all required fields.");
        failIf(!Customer.strongPassword(password), "Password must be at least 8 characters with letters and numbers.");
        failIf(!Fn.empty(icNumber) && !icNumber.matches("\\d{12}"), "IC number must be exactly 12 digits with no dashes.");
        failIf(CustomerDA.findByEmail(email) != null, "An account with this email already exists. Try logging in.");

        int id = CustomerDA.insertCustomer(name, email, phone, Fn.empty(icNumber) ? null : icNumber, BCrypt.hash(password));
        Row s = new Row();
        s.put("id", id);
        s.put("name", name);
        s.put("email", email);
        s.put("phone", phone);
        return s;
    }

    public static Row getProfile(int customerId) {
        return CustomerDA.findById(customerId);
    }

    /** Saves name, phone and email. Returns the phone number as saved (012-3456789). */
    public static String updateProfile(int customerId, String name, String phone, String email) {
        String digits = phone.replaceAll("\\D", "");
        failIf(Fn.empty(name) || Fn.empty(email), "Name and email are required.");
        failIf(!phone.isEmpty() && digits.length() != 10, "Phone number must be in the format 012-3456789.");
        failIf(CustomerDA.emailTaken(email, customerId), "This email has already been registered.");

        String saved = !digits.isEmpty() ? digits.substring(0, 3) + "-" + digits.substring(3) : "";
        CustomerDA.updateProfile(customerId, name, saved, email);
        return saved;
    }

    public static void changePassword(int customerId, String oldPassword, String newPassword) {
        Customer cu = Customer.fromRow(CustomerDA.findById(customerId));
        failIf(cu == null || !cu.checkPassword(oldPassword), "Current password is incorrect.");
        failIf(!Customer.strongPassword(newPassword), "New password must be 8+ characters with letters and numbers.");
        CustomerDA.updatePassword(customerId, BCrypt.hash(newPassword));
    }

    /**
     * Deactivates the account: personal details are removed but the row is kept
     * so past bookings (which keep their own name/phone) still add up.
     */
    public static void deleteAccount(int customerId) {
        failIf(BookingDA.countByCustomerAndStatus(customerId, Booking.CONFIRMED) > 0,
                "You have an upcoming confirmed booking. Cancel it first.");
        String anonEmail = "deactivated-" + customerId + "@deleted.local";
        byte[] rnd = new byte[32];
        new SecureRandom().nextBytes(rnd);
        StringBuilder hex = new StringBuilder();
        for (byte bt : rnd) hex.append(String.format("%02x", bt));
        CustomerDA.deactivate(customerId, anonEmail, BCrypt.hash(hex.toString()));
    }
}
