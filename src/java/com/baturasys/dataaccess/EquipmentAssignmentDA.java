package com.baturasys.dataaccess;

import com.baturasys.util.Row;
import java.util.List;

/**
 * SDD_CLASS_309 — equipment issued to bookings. The items issued at check-in
 * are saved in bookings.equipment_assigned (e.g. "EQ-101 Life Jacket, EQ-201 Paddle").
 */
public final class EquipmentAssignmentDA {

    private EquipmentAssignmentDA() { }

    /** equipment_assigned of every booking that is checked in now. */
    public static List<Row> findTaken() {
        return Db.all("SELECT equipment_assigned FROM bookings WHERE status='CHECKED_IN' AND equipment_assigned IS NOT NULL");
    }
}
