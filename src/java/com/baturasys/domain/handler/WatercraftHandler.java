package com.baturasys.domain.handler;

import static com.baturasys.domain.handler.HandlerException.failIf;

import com.baturasys.dataaccess.WatercraftDA;
import com.baturasys.domain.entity.Activity;
import com.baturasys.domain.entity.Watercraft;
import com.baturasys.util.Fn;
import com.baturasys.util.Row;
import java.util.List;

/** SDD_CLASS_208 — managing the watercraft fleet (UC240). */
public final class WatercraftHandler {

    private WatercraftHandler() { }

    public static List<Row> listWatercraft() {
        return WatercraftDA.findAll();
    }

    /** identifier and name of every watercraft that is not retired. */
    public static List<Row> listNotRetired() {
        return WatercraftDA.findNotRetired();
    }

    /** Adds a watercraft and returns its new ID. yearAcquired may be empty. */
    public static String addWatercraft(String name, String activityId, int capacity, double ratePerUnit, String yearAcquired) {
        failIf(Fn.empty(name) || Fn.empty(activityId), "Name and activity are required");
        failIf(capacity < 1, "Capacity must be at least 1");
        failIf(!Activity.IDS.contains(activityId), "Invalid activity type");
        String identifier = Watercraft.nextWatercraftId(activityId);
        WatercraftDA.insertWatercraft(identifier, name, activityId, capacity, ratePerUnit, Fn.empty(yearAcquired) ? null : yearAcquired);
        return identifier;
    }

    /** status may only be AVAILABLE or UNDER_MAINTENANCE here (IN_USE and RETIRED are set by the system). */
    public static void editWatercraft(int id, String name, String activityId, int capacity, double ratePerUnit,
                                      String status, String yearAcquired) {
        failIf(id == 0 || Fn.empty(name), "Missing required fields");
        failIf(!Watercraft.AVAILABLE.equals(status) && !Watercraft.UNDER_MAINTENANCE.equals(status), "Invalid status");
        WatercraftDA.updateWatercraft(id, name, activityId, capacity, ratePerUnit, status, Fn.empty(yearAcquired) ? null : yearAcquired);
    }

    public static void retireWatercraft(int id) {
        failIf(id == 0, "Missing ID");
        String status = WatercraftDA.findStatusById(id);
        failIf(status == null, "Watercraft not found");
        failIf(Watercraft.IN_USE.equals(status), "Cannot retire a watercraft that is currently in use");
        WatercraftDA.updateStatusById(id, Watercraft.RETIRED);
    }
}
