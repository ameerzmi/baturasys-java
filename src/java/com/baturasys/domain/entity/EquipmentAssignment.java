package com.baturasys.domain.entity;

import com.baturasys.dataaccess.EquipmentAssignmentDA;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.util.HashSet;
import java.util.Set;

/** SDD_CLASS_221 — equipment issued to a booking at check-in. */
public class EquipmentAssignment {

    private String bookingReference;
    private String equipmentId;

    public EquipmentAssignment(String bookingReference, String equipmentId) {
        this.bookingReference = bookingReference;
        this.equipmentId = equipmentId;
    }

    public String getBookingReference() { return bookingReference; }
    public String getEquipmentId() { return equipmentId; }

    /** Equipment IDs currently out with checked-in rentals. */
    public static Set<String> takenEquipmentIds() {
        Set<String> taken = new HashSet<>();
        for (Row r : EquipmentAssignmentDA.findTaken()) {
            for (String part : r.str("equipment_assigned").split(",")) {
                String id = part.trim().split(" ")[0];
                if (!Fn.empty(id)) taken.add(id);
            }
        }
        return taken;
    }
}
