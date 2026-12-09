package com.baturasys.domain.handler;

import com.baturasys.dataaccess.AlertDA;
import com.baturasys.dataaccess.PaymentDA;
import com.baturasys.dataaccess.WatercraftDA;
import com.baturasys.domain.entity.Payment;
import com.baturasys.util.Fn;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** SDD_CLASS_211 — manager dashboard and financial reports (UC290). */
public final class ReportHandler {

    private ReportHandler() { }

    /**
     * Figures for the manager dashboard: revenue, expenses, fleetAvailable,
     * fleetTotal, recentPayments (6) and unreadAlerts (5).
     */
    public static Map<String, Object> getDashboard() {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("revenue", PaymentDA.sumByType(Payment.RENTAL));
        d.put("expenses", PaymentDA.sumByType(Payment.EXPENSE));
        d.put("fleetAvailable", WatercraftDA.countAvailable());
        d.put("fleetTotal", WatercraftDA.countFleet());
        d.put("recentPayments", PaymentDA.findRecent(6));
        d.put("unreadAlerts", AlertDA.findRecentUnread(5));
        return d;
    }

    /**
     * Report dates for a period: "week" (from Monday), "year", "custom" (from / to)
     * or anything else for this month. Returns {from, to} as yyyy-mm-dd.
     */
    public static String[] periodRange(String period, String from, String to) {
        LocalDate today = LocalDate.now();
        if ("custom".equals(period) && !Fn.empty(from) && !Fn.empty(to)) return new String[]{from, to};
        if ("week".equals(period)) return new String[]{today.with(DayOfWeek.MONDAY).toString(), today.toString()};
        if ("year".equals(period)) return new String[]{today.withDayOfYear(1).toString(), today.toString()};
        return new String[]{today.withDayOfMonth(1).toString(), today.toString()};
    }

    /** Figures for a period: revenue, expenses, count, payments and byType. */
    public static Map<String, Object> getReport(String from, String to) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("revenue", PaymentDA.sumByType(Payment.RENTAL, from, to));
        r.put("expenses", PaymentDA.sumByType(Payment.EXPENSE, from, to));
        r.put("count", PaymentDA.countByPeriod(from, to));
        r.put("payments", PaymentDA.findByPeriod(from, to));
        r.put("byType", PaymentDA.totalsByType(from, to));
        return r;
    }
}
