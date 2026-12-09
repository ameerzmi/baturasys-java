package com.baturasys.domain.handler;

import static com.baturasys.domain.handler.HandlerException.failIf;

import com.baturasys.dataaccess.CustomerDA;
import com.baturasys.dataaccess.LoginAttemptDA;
import com.baturasys.dataaccess.ManagerDA;
import com.baturasys.dataaccess.StaffDA;
import com.baturasys.domain.entity.Customer;
import com.baturasys.domain.entity.Manager;
import com.baturasys.domain.entity.Staff;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.sql.Timestamp;

/**
 * SDD_CLASS_203 — logs customers, staff and managers in (UC120).
 * After 5 failed attempts the account is locked for 15 minutes.
 */
public final class LoginHandler {

    public static final int MAX_ATTEMPTS = 5;
    public static final int LOCK_MINUTES = 15;

    private LoginHandler() { }

    /**
     * Logs a customer in. Returns the details to keep in the session.
     * @throws HandlerException with the message to show on the login form
     */
    public static Row loginCustomer(String email, String password) {
        failIf(Fn.empty(email) || Fn.empty(password), "Please enter your email and password.");
        String lock = checkLockout(email, "customer");
        failIf(lock != null, lock);

        Customer cu = Customer.fromRow(CustomerDA.findByEmail(email));
        if (cu == null || !cu.checkPassword(password)) {
            recordFailedLogin(email, "customer");
            throw new HandlerException("Incorrect email or password. Please try again.");
        }
        failIf(cu.isDeactivated(), "This account has been deactivated.");
        resetLoginAttempts(email, "customer");
        return cu.toSession();
    }

    /**
     * Logs staff or a manager in through the portal. role is "staff" or "manager".
     * Returns the details to keep in the session.
     */
    public static Row loginPortal(String role, String id, String password) {
        failIf(Fn.empty(id) || Fn.empty(password), "Please enter your ID and password to continue.");
        String lock = checkLockout(id, role);
        failIf(lock != null, lock);

        if ("manager".equals(role)) {
            Manager mgr = Manager.fromRow(ManagerDA.findByIdOrEmail(id));
            if (mgr != null && mgr.checkPassword(password)) {
                resetLoginAttempts(id, role);
                return mgr.toSession();
            }
            recordFailedLogin(id, role);
            throw new HandlerException("Invalid Manager ID or password.");
        }

        Staff sf = Staff.fromRow(StaffDA.findActiveByStaffId(id));
        if (sf != null && sf.checkPassword(password)) {
            resetLoginAttempts(id, role);
            StaffDA.updateLastLogin(sf.getId());
            return sf.toSession();
        }
        recordFailedLogin(id, role);
        throw new HandlerException(sf == null ? "Staff ID not found or account deactivated." : "Incorrect password.");
    }

    /** Message to show while the account is locked, or null when it may log in. */
    public static String checkLockout(String identifier, String role) {
        identifier = Fn.trim(identifier).toLowerCase();
        Row row = LoginAttemptDA.find(identifier, role);
        long now = System.currentTimeMillis();
        if (row != null && row.ts("locked_until") != null && row.ts("locked_until").getTime() > now) {
            int mins = (int) Math.ceil((row.ts("locked_until").getTime() - now) / 60000.0);
            return "Too many failed attempts. Try again in " + mins + " minute" + (mins == 1 ? "" : "s") + ".";
        }
        return null;
    }

    private static void recordFailedLogin(String identifier, String role) {
        identifier = Fn.trim(identifier).toLowerCase();
        Row row = LoginAttemptDA.find(identifier, role);
        long now = System.currentTimeMillis();

        // Already locked — don't extend the window on further attempts.
        if (row != null && row.ts("locked_until") != null && row.ts("locked_until").getTime() > now) return;

        if (row != null) {
            int newCount = row.i("fail_count") + 1;
            Timestamp lockedUntil = newCount >= MAX_ATTEMPTS ? new Timestamp(now + LOCK_MINUTES * 60L * 1000L) : null;
            LoginAttemptDA.updateFailures(row.i("id"), newCount, lockedUntil);
        } else {
            LoginAttemptDA.insertFirstFailure(identifier, role);
        }
    }

    private static void resetLoginAttempts(String identifier, String role) {
        LoginAttemptDA.delete(Fn.trim(identifier).toLowerCase(), role);
    }
}
