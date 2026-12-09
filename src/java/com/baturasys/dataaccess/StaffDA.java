package com.baturasys.dataaccess;

import com.baturasys.util.Row;
import java.util.List;

/** SDD_CLASS_302 — reads and writes the staff table. */
public final class StaffDA {

    private StaffDA() { }

    /** Active staff member with this staff ID (used to log in), or null. */
    public static Row findActiveByStaffId(String staffId) {
        return Db.one("SELECT * FROM staff WHERE staff_id=? AND status='Active'", staffId);
    }

    public static List<Row> findAll() {
        return Db.all("SELECT * FROM staff ORDER BY staff_id");
    }

    /** staff_id and name of active staff, for the "assign to" list. */
    public static List<Row> findActive() {
        return Db.all("SELECT staff_id, name FROM staff WHERE status='Active' ORDER BY name");
    }

    public static int countAll() {
        return Db.scalarInt("SELECT COUNT(*) FROM staff");
    }

    public static void insertStaff(String staffId, String name, String email, String phone, String passwordHash) {
        Db.exec("INSERT INTO staff (staff_id, name, email, phone, password_hash, status) VALUES (?,?,?,?,?,'Active')",
                staffId, name, email, phone, passwordHash);
    }

    public static void updateStatus(int id, String status) {
        Db.exec("UPDATE staff SET status=? WHERE id=?", status, id);
    }

    public static void updatePassword(int id, String passwordHash) {
        Db.exec("UPDATE staff SET password_hash=? WHERE id=?", passwordHash, id);
    }

    public static void updateLastLogin(int id) {
        Db.exec("UPDATE staff SET last_login=CURRENT_TIMESTAMP WHERE id=?", id);
    }
}
