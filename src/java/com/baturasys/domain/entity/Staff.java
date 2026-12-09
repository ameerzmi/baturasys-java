package com.baturasys.domain.entity;

import com.baturasys.dataaccess.StaffDA;
import com.baturasys.util.BCrypt;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.sql.Timestamp;

/** SDD_CLASS_214 — a staff account. */
public class Staff {

    public static final String ACTIVE = "Active";
    public static final String DEACTIVATED = "Deactivated";

    private int id;
    private String staffId;
    private String name;
    private String icNumber;
    private String email;
    private String phone;
    private String role;
    private String status;
    private String passwordHash;
    private Timestamp lastLoginDate;
    private Timestamp createdDate;

    public static Staff fromRow(Row r) {
        if (r == null) return null;
        Staff s = new Staff();
        s.id = r.i("id");
        s.staffId = r.s("staff_id");
        s.name = r.s("name");
        s.icNumber = r.s("ic_number");
        s.email = r.s("email");
        s.phone = r.s("phone");
        s.role = r.s("role");
        s.status = r.s("status");
        s.passwordHash = r.s("password_hash");
        s.lastLoginDate = r.ts("last_login");
        s.createdDate = r.ts("created_at");
        return s;
    }

    public int getId() { return id; }
    public String getStaffId() { return staffId; }
    public String getName() { return name; }
    public String getIcNumber() { return icNumber; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getRole() { return role; }
    public String getStatus() { return status; }
    public Timestamp getLastLoginDate() { return lastLoginDate; }
    public Timestamp getCreatedDate() { return createdDate; }

    public boolean checkPassword(String password) {
        return passwordHash != null && BCrypt.verify(password, passwordHash);
    }

    /** Next staff ID, e.g. BS-0005. */
    public static String nextStaffId() {
        return "BS-" + Fn.padLeft(StaffDA.countAll() + 1, 4);
    }

    /** The small copy of the account kept in the login session. */
    public Row toSession() {
        Row s = new Row();
        s.put("id", id);
        s.put("staff_id", staffId);
        s.put("name", name);
        s.put("role", role);
        return s;
    }
}
