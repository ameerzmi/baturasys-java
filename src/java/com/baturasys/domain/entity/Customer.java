package com.baturasys.domain.entity;

import com.baturasys.util.BCrypt;
import com.baturasys.util.Row;
import java.sql.Timestamp;

/** SDD_CLASS_213 — a registered customer account. */
public class Customer {

    private int customerId;
    private String name;
    private String icNumber;
    private String email;
    private String phone;
    private String passwordHash;
    private String status;
    private Timestamp createdDate;

    public static Customer fromRow(Row r) {
        if (r == null) return null;
        Customer c = new Customer();
        c.customerId = r.i("id");
        c.name = r.s("name");
        c.icNumber = r.s("ic_number");
        c.email = r.s("email");
        c.phone = r.s("phone");
        c.passwordHash = r.s("password_hash");
        c.status = r.s("status");
        c.createdDate = r.ts("created_at");
        return c;
    }

    public int getCustomerId() { return customerId; }
    public String getName() { return name; }
    public String getIcNumber() { return icNumber; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getStatus() { return status; }
    public Timestamp getCreatedDate() { return createdDate; }

    public boolean checkPassword(String password) {
        return passwordHash != null && BCrypt.verify(password, passwordHash);
    }

    public boolean isDeactivated() {
        return "Deactivated".equals(status);
    }

    /** At least 8 characters with letters and numbers. */
    public static boolean strongPassword(String pw) {
        return pw.length() >= 8 && pw.matches("(?s).*[a-zA-Z].*") && pw.matches("(?s).*[0-9].*");
    }

    /** The small copy of the account kept in the login session. */
    public Row toSession() {
        Row s = new Row();
        s.put("id", customerId);
        s.put("name", name);
        s.put("email", email);
        s.put("phone", phone);
        return s;
    }
}
