package com.baturasys.dataaccess;

import com.baturasys.util.Row;
import java.util.List;

/** SDD_CLASS_306 — reads and writes the payments table (rental payments and expenses). */
public final class PaymentDA {

    private PaymentDA() { }

    public static void insertPayment(String ref, String paymentDate, double amount, String method, String type) {
        Db.exec("INSERT INTO payments (ref,payment_date,amount,method,type) VALUES (?,?,?,?,?)",
                ref, paymentDate, amount, method, type);
    }

    /** Total of all records of a type (expenses are returned as a positive number). */
    public static double sumByType(String type) {
        return Db.scalarDouble("SELECT COALESCE(SUM(ABS(amount)),0) FROM payments WHERE type=?", type);
    }

    public static double sumByType(String type, String from, String to) {
        return Db.scalarDouble("SELECT COALESCE(SUM(ABS(amount)),0) FROM payments WHERE type=? AND payment_date BETWEEN ? AND ?", type, from, to);
    }

    public static int countByPeriod(String from, String to) {
        return Db.scalarInt("SELECT COUNT(*) FROM payments WHERE payment_date BETWEEN ? AND ?", from, to);
    }

    public static List<Row> findRecent(int limit) {
        return Db.all("SELECT * FROM payments ORDER BY created_at DESC FETCH FIRST " + Math.max(1, limit) + " ROWS ONLY");
    }

    public static List<Row> findByPeriod(String from, String to) {
        return Db.all("SELECT * FROM payments WHERE payment_date BETWEEN ? AND ? ORDER BY payment_date DESC, created_at DESC", from, to);
    }

    /** type, total, cnt for each type in the period. */
    public static List<Row> totalsByType(String from, String to) {
        return Db.all("SELECT type, SUM(amount) as total, COUNT(*) as cnt FROM payments WHERE payment_date BETWEEN ? AND ? GROUP BY type ORDER BY total DESC", from, to);
    }
}
