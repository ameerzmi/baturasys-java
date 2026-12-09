package com.baturasys.domain.handler;

import static com.baturasys.domain.handler.HandlerException.failIf;

import com.baturasys.dataaccess.EquipmentDA;
import com.baturasys.domain.entity.Alert;
import com.baturasys.domain.entity.Equipment;
import com.baturasys.domain.entity.EquipmentAssignment;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** SDD_CLASS_206 — equipment condition (UC210) and inventory (UC230). */
public final class EquipmentHandler {

    private EquipmentHandler() { }

    /** Every item, including retired ones (manager inventory). */
    public static List<Row> listEquipment() {
        return EquipmentDA.findAll();
    }

    /** Items still in use (staff equipment list). */
    public static List<Row> listInUse() {
        return EquipmentDA.findNotRetired();
    }

    /** Items that can be issued at check-in. */
    public static List<Row> listIssuable() {
        return EquipmentDA.findActive();
    }

    /** Equipment IDs out with checked-in rentals right now. */
    public static Set<String> takenIds() {
        return EquipmentAssignment.takenEquipmentIds();
    }

    /** Staff update an item's condition. Damaged or Missing needs notes and raises an alert. */
    public static void updateCondition(int id, String condition, String note) {
        failIf(id == 0 || Fn.empty(condition), "Missing fields");
        boolean bad = "Damaged".equals(condition) || "Missing".equals(condition);
        failIf(bad && Fn.empty(note), "Notes required for Damaged or Missing condition");
        failIf(!Equipment.CONDITIONS.contains(condition), "Invalid condition");

        EquipmentDA.updateCondition(id, condition);
        if (bad) {
            Row eq = EquipmentDA.findById(id);
            String eid = eq != null ? eq.str("equipment_id") : "";
            String type = eq != null ? eq.str("type") : "";
            Alert.addAlert("Damaged/Missing Equipment", "high", "Equipment " + eid + " (" + type + ") marked " + condition + ": " + note);
        }
    }

    /** Staff flag an active item for replacement. */
    public static void flagEquipment(int id) {
        failIf(id == 0, "Missing equipment ID");
        Row eq = EquipmentDA.findActiveById(id);
        failIf(eq == null, "Equipment not found or already flagged");
        EquipmentDA.updateStatus(id, "Flagged");
        Alert.addAlert("Flagged Equipment", "medium", "Equipment " + eq.s("equipment_id") + " (" + eq.s("type") + ") flagged for replacement.");
    }

    /** Adds count new items (1-50) and returns their IDs. */
    public static List<String> addEquipment(String type, String size, String countRaw) {
        failIf(Fn.empty(type), "Type is required");
        failIf(Fn.empty(size), "Size / variant is required");
        failIf(!Fn.ctypeDigit(countRaw) || Fn.toInt(countRaw) < 1 || Fn.toInt(countRaw) > 50, "Enter a valid number");
        int count = Fn.toInt(countRaw);
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String equipId = Equipment.nextEquipId();
            EquipmentDA.insertEquipment(equipId, type, size);
            ids.add(equipId);
        }
        return ids;
    }

    public static void editEquipment(int id, String type, String size, String condition) {
        failIf(id == 0 || Fn.empty(type), "Missing required fields");
        EquipmentDA.updateEquipment(id, type, size, condition);
    }

    public static void retireEquipment(int id) {
        failIf(id == 0, "Missing ID");
        EquipmentDA.updateStatus(id, "Retired");
    }
}
