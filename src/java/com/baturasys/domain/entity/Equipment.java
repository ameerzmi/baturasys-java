package com.baturasys.domain.entity;

import com.baturasys.dataaccess.AlertDA;
import com.baturasys.dataaccess.EquipmentDA;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** SDD_CLASS_220 — one safety equipment item (life jacket, paddle, helmet ...). */
public class Equipment {

    /** Allowed values of equipment.condition_status. */
    public static final List<String> CONDITIONS = Collections.unmodifiableList(
            Arrays.asList("Good", "Worn", "Damaged", "Missing"));

    private int id;
    private String equipmentId;
    private String equipmentType;
    private String equipmentSize;
    private String equipmentConditionStatus;
    private String purchaseDate;
    private int expectedLifespanMonths;
    private String replacementDueDate;
    private String equipmentStatus;
    private Timestamp createdDate;

    public static Equipment fromRow(Row r) {
        if (r == null) return null;
        Equipment e = new Equipment();
        e.id = r.i("id");
        e.equipmentId = r.s("equipment_id");
        e.equipmentType = r.s("type");
        e.equipmentSize = r.s("size");
        e.equipmentConditionStatus = r.s("condition_status");
        e.purchaseDate = r.s("purchase_date");
        e.expectedLifespanMonths = r.i("lifespan_months");
        e.replacementDueDate = r.s("replacement_due");
        e.equipmentStatus = r.s("status");
        e.createdDate = r.ts("created_at");
        return e;
    }

    public int getId() { return id; }
    public String getEquipmentId() { return equipmentId; }
    public String getEquipmentType() { return equipmentType; }
    public String getEquipmentSize() { return equipmentSize; }
    public String getEquipmentConditionStatus() { return equipmentConditionStatus; }
    public String getPurchaseDate() { return purchaseDate; }
    public int getExpectedLifespanMonths() { return expectedLifespanMonths; }
    public String getReplacementDueDate() { return replacementDueDate; }
    public String getEquipmentStatus() { return equipmentStatus; }
    public Timestamp getCreatedDate() { return createdDate; }

    /** Next equipment ID after the highest "EQ-" number, e.g. EQ-114. */
    public static String nextEquipId() {
        int max = 0;
        for (Row r : EquipmentDA.findAllIds()) {
            String rest = r.str("equipment_id").substring(3);
            if (!rest.isEmpty() && Character.isDigit(rest.charAt(0))) max = Math.max(max, Fn.toInt(rest));
        }
        return "EQ-" + Fn.padLeft(max + 1, 3);
    }

    /**
     * Staged reminders as equipment approaches its replacement date — one alert
     * at each of the 90/60/30-day marks, and one when it is overdue.
     */
    public static void checkReplacementReminders() {
        LocalDate today = LocalDate.now();
        for (Row eq : EquipmentDA.findWithReplacementDate()) {
            LocalDate due;
            try { due = LocalDate.parse(eq.s("replacement_due")); } catch (Exception e) { continue; }
            long daysLeft = ChronoUnit.DAYS.between(today, due);

            String marker, message, severity;
            if (daysLeft < 0) {
                marker = "(" + eq.s("equipment_id") + ") replacement is overdue";
                message = eq.s("type") + " " + marker + " — was due " + Fn.dateLabel(eq.s("replacement_due")) + ".";
                severity = "high";
            } else {
                Integer threshold = null;
                for (int t : new int[]{30, 60, 90}) { if (daysLeft <= t) { threshold = t; break; } }
                if (threshold == null) continue;
                marker = "(" + eq.s("equipment_id") + ") is within " + threshold + " days";
                message = eq.s("type") + " " + marker + " of its replacement due date (" + Fn.dateLabel(eq.s("replacement_due")) + ").";
                severity = threshold <= 30 ? "high" : (threshold <= 60 ? "medium" : "low");
            }

            if (AlertDA.countWithMessage(marker) > 0) continue;
            Alert.addAlert("Replacement", severity, message);
        }
    }
}
