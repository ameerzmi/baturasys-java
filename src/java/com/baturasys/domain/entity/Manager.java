package com.baturasys.domain.entity;

import com.baturasys.util.BCrypt;
import com.baturasys.util.Row;
import java.sql.Timestamp;

/** SDD_CLASS_215 — a manager account. */
public class Manager {

    private int id;
    private String managerId;
    private String name;
    private String email;
    private String passwordHash;
    private Timestamp createdDate;

    public static Manager fromRow(Row r) {
        if (r == null) return null;
        Manager m = new Manager();
        m.id = r.i("id");
        m.managerId = r.s("manager_id");
        m.name = r.s("name");
        m.email = r.s("email");
        m.passwordHash = r.s("password_hash");
        m.createdDate = r.ts("created_at");
        return m;
    }

    public int getId() { return id; }
    public String getManagerId() { return managerId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public Timestamp getCreatedDate() { return createdDate; }

    public boolean checkPassword(String password) {
        return passwordHash != null && BCrypt.verify(password, passwordHash);
    }

    /** The small copy of the account kept in the login session. */
    public Row toSession() {
        Row s = new Row();
        s.put("id", id);
        s.put("manager_id", managerId);
        s.put("name", name);
        return s;
    }
}
