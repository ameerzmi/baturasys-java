package com.baturasys.dataaccess;

import com.baturasys.util.Row;
import java.util.List;

/** SDD_CLASS_307 — reads and writes the watercraft table. */
public final class WatercraftDA {

    private WatercraftDA() { }

    public static List<Row> findAll() {
        return Db.all("SELECT * FROM watercraft ORDER BY identifier");
    }

    /** identifier and name of every watercraft that is not retired. */
    public static List<Row> findNotRetired() {
        return Db.all("SELECT identifier, name FROM watercraft WHERE status <> 'RETIRED' ORDER BY identifier");
    }

    /** Watercraft of an activity that are physically available now. */
    public static List<Row> findAvailable(String activityId) {
        return Db.all("SELECT identifier, name, usage_hours, condition_status FROM watercraft WHERE activity_id=? AND status='AVAILABLE' ORDER BY name",
                activityId);
    }

    public static String findStatus(String identifier) {
        Row r = Db.one("SELECT status FROM watercraft WHERE identifier=?", identifier);
        return r == null ? null : r.s("status");
    }

    public static String findStatusById(int id) {
        Row r = Db.one("SELECT status FROM watercraft WHERE id=?", id);
        return r == null ? null : r.s("status");
    }

    public static int countAvailable(String activityId) {
        return Db.scalarInt("SELECT COUNT(*) FROM watercraft WHERE activity_id=? AND status='AVAILABLE'", activityId);
    }

    /** Units of an activity that can be booked (not retired and not under maintenance). */
    public static int countBookable(String activityId) {
        return Db.scalarInt("SELECT COUNT(*) FROM watercraft WHERE activity_id=? AND status NOT IN ('RETIRED','UNDER_MAINTENANCE')", activityId);
    }

    public static int countByActivity(String activityId) {
        return Db.scalarInt("SELECT COUNT(*) FROM watercraft WHERE activity_id=?", activityId);
    }

    public static int countAvailable() {
        return Db.scalarInt("SELECT COUNT(*) FROM watercraft WHERE status='AVAILABLE'");
    }

    public static int countFleet() {
        return Db.scalarInt("SELECT COUNT(*) FROM watercraft WHERE status<>'RETIRED'");
    }

    public static void insertWatercraft(String identifier, String name, String activityId, int capacity, double ratePerUnit, String yearAcquired) {
        Db.exec("INSERT INTO watercraft (identifier, name, activity_id, capacity, rate_per_unit, year_acquired, status) VALUES (?,?,?,?,?,?,'AVAILABLE')",
                identifier, name, activityId, capacity, ratePerUnit, yearAcquired);
    }

    public static void updateWatercraft(int id, String name, String activityId, int capacity, double ratePerUnit, String status, String yearAcquired) {
        Db.exec("UPDATE watercraft SET name=?, activity_id=?, capacity=?, rate_per_unit=?, status=?, year_acquired=? WHERE id=?",
                name, activityId, capacity, ratePerUnit, status, yearAcquired, id);
    }

    public static void updateStatus(String identifier, String status) {
        Db.exec("UPDATE watercraft SET status=? WHERE identifier=?", status, identifier);
    }

    public static void updateStatusById(int id, String status) {
        Db.exec("UPDATE watercraft SET status=? WHERE id=?", status, id);
    }
}
