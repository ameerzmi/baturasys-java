package com.baturasys.dataaccess;

import com.baturasys.util.Row;

/** SDD_CLASS_301 — reads and writes the customers table. */
public final class CustomerDA {

    private CustomerDA() { }

    public static Row findById(int id) {
        return Db.one("SELECT * FROM customers WHERE id=?", id);
    }

    public static Row findByEmail(String email) {
        return Db.one("SELECT * FROM customers WHERE email=?", email);
    }

    /** True when another account (not excludeId) already uses this email. */
    public static boolean emailTaken(String email, int excludeId) {
        return Db.one("SELECT id FROM customers WHERE email=? AND id <> ?", email, excludeId) != null;
    }

    /** Returns the new customer's id. */
    public static int insertCustomer(String name, String email, String phone, String icNumber, String passwordHash) {
        return (int) Db.insert("INSERT INTO customers (name,email,phone,ic_number,password_hash) VALUES (?,?,?,?,?)",
                name, email, phone, icNumber, passwordHash);
    }

    public static void updateProfile(int id, String name, String phone, String email) {
        Db.exec("UPDATE customers SET name=?,phone=?,email=? WHERE id=?", name, phone, email, id);
    }

    public static void updatePassword(int id, String passwordHash) {
        Db.exec("UPDATE customers SET password_hash=? WHERE id=?", passwordHash, id);
    }

    /** Scrubs personal details but keeps the row so past bookings still add up. */
    public static void deactivate(int id, String anonEmail, String randomPasswordHash) {
        Db.exec("UPDATE customers SET name='Deactivated User', email=?, phone=NULL, ic_number=NULL, password_hash=?, status='Deactivated' WHERE id=?",
                anonEmail, randomPasswordHash, id);
    }
}
