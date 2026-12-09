package com.baturasys.dataaccess;

import com.baturasys.util.Row;
import java.util.List;

/** SDD_CLASS_308 — reads and writes the equipment table. */
public final class EquipmentDA {

    private EquipmentDA() { }

    private static final String ORDER = " ORDER BY type, size, equipment_id";

    public static List<Row> findAll() {
        return Db.all("SELECT * FROM equipment" + ORDER);
    }

    /** Items that can be issued at check-in. */
    public static List<Row> findActive() {
        return Db.all("SELECT * FROM equipment WHERE status='Active'" + ORDER);
    }

    public static List<Row> findNotRetired() {
        return Db.all("SELECT * FROM equipment WHERE status <> 'Retired'" + ORDER);
    }

    public static Row findById(int id) {
        return Db.one("SELECT * FROM equipment WHERE id=?", id);
    }

    public static Row findActiveById(int id) {
        return Db.one("SELECT * FROM equipment WHERE id=? AND status='Active'", id);
    }

    /** equipment_id of every item with an "EQ-" id (to work out the next id). */
    public static List<Row> findAllIds() {
        return Db.all("SELECT equipment_id FROM equipment WHERE equipment_id LIKE 'EQ-%'");
    }

    /** Items that have a replacement date and are still in use. */
    public static List<Row> findWithReplacementDate() {
        return Db.all("SELECT * FROM equipment WHERE replacement_due IS NOT NULL AND status <> 'Retired'");
    }

    public static void insertEquipment(String equipmentId, String type, String size) {
        Db.exec("INSERT INTO equipment (equipment_id, type, size, condition_status, status) VALUES (?,?,?,'Good','Active')",
                equipmentId, type, size);
    }

    public static void updateEquipment(int id, String type, String size, String conditionStatus) {
        Db.exec("UPDATE equipment SET type=?, size=?, condition_status=?, updated_at=CURRENT_TIMESTAMP WHERE id=?", type, size, conditionStatus, id);
    }

    public static void updateCondition(int id, String conditionStatus) {
        Db.exec("UPDATE equipment SET condition_status=?, updated_at=CURRENT_TIMESTAMP WHERE id=?", conditionStatus, id);
    }

    public static void updateStatus(int id, String status) {
        Db.exec("UPDATE equipment SET status=?, updated_at=CURRENT_TIMESTAMP WHERE id=?", status, id);
    }
}
