package com.baturasys.domain.handler;

import static com.baturasys.domain.handler.HandlerException.failIf;

import com.baturasys.dataaccess.StaffDA;
import com.baturasys.domain.entity.Staff;
import com.baturasys.util.BCrypt;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.util.List;

/** SDD_CLASS_209 — managing staff accounts (UC260). */
public final class StaffHandler {

    private StaffHandler() { }

    public static List<Row> listStaff() {
        return StaffDA.findAll();
    }

    /** staff_id and name of active staff (for assigning maintenance). */
    public static List<Row> listActiveStaff() {
        return StaffDA.findActive();
    }

    /** Creates a staff account and returns its staff ID. Email and phone are optional. */
    public static String addStaff(String name, String email, String phone, String password) {
        failIf(Fn.empty(name), "Name is required");
        failIf(password.length() < 8, "Password must be at least 8 characters");
        String staffId = Staff.nextStaffId();
        StaffDA.insertStaff(staffId, name, Fn.empty(email) ? null : email, Fn.empty(phone) ? null : phone, BCrypt.hash(password));
        return staffId;
    }

    /** status is Active or Deactivated (deactivated staff cannot log in). */
    public static void setStaffStatus(int id, String status) {
        failIf(id == 0, "Missing staff ID");
        StaffDA.updateStatus(id, status);
    }

    public static void resetPassword(int id, String newPassword) {
        failIf(id == 0, "Missing staff ID");
        failIf(newPassword.length() < 8, "Password must be at least 8 characters");
        StaffDA.updatePassword(id, BCrypt.hash(newPassword));
    }
}
