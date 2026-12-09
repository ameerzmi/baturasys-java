package com.baturasys.domain.entity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Free watercraft per activity on one date: on-site per time slot, and off-site for the whole day. */
public class Availability {

    public final Map<String, Map<String, Integer>> onsite = new LinkedHashMap<>();
    public final Map<String, Integer> offsite = new LinkedHashMap<>();

    /** Free units for an on-site booking that starts at slot and lasts hours. */
    public int onsiteFor(String act, String slot, int hours) {
        List<String> all = Booking.slots();
        int start = all.indexOf(slot);
        if (start < 0 || !onsite.containsKey(act)) return 0;
        int min = Integer.MAX_VALUE;
        for (int i = 0; i < Math.max(1, hours); i++) {
            if (start + i >= all.size()) return 0;
            min = Math.min(min, onsite.get(act).getOrDefault(all.get(start + i), 0));
        }
        return min == Integer.MAX_VALUE ? 0 : min;
    }
}
