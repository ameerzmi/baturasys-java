package com.baturasys.domain.entity;

import com.baturasys.dataaccess.PaymentDA;
import com.baturasys.util.Row;
import java.sql.Timestamp;

/**
 * SDD_CLASS_218 — a payment record in the payments table: a rental payment
 * from a verified booking (positive amount) or an expense (negative amount).
 */
public class Payment {

    public static final String RENTAL = "Rental";
    public static final String EXPENSE = "Expense";

    private int paymentId;
    private String paymentReference;
    private String paymentDate;
    private double paymentAmount;
    private String paymentMethod;
    private String paymentType;
    private Timestamp createdDate;

    public static Payment fromRow(Row r) {
        if (r == null) return null;
        Payment p = new Payment();
        p.paymentId = r.i("id");
        p.paymentReference = r.s("ref");
        p.paymentDate = r.s("payment_date");
        p.paymentAmount = r.d("amount");
        p.paymentMethod = r.s("method");
        p.paymentType = r.s("type");
        p.createdDate = r.ts("created_at");
        return p;
    }

    public int getPaymentId() { return paymentId; }
    public String getPaymentReference() { return paymentReference; }
    public String getPaymentDate() { return paymentDate; }
    public double getPaymentAmount() { return paymentAmount; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getPaymentType() { return paymentType; }
    public Timestamp getCreatedDate() { return createdDate; }

    /** Records a payment or expense. */
    public static void addTransaction(String ref, String date, double amount, String method, String type) {
        PaymentDA.insertPayment(ref, date, amount, method, type);
    }
}
