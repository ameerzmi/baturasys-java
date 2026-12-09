package com.baturasys.domain.entity;

import com.baturasys.util.Fn;
import java.util.*;

/**
 * An activity customers can book (kayak, double kayak, canoe, paddle boat, cruise).
 * Names, units and rates can be changed by the manager in System settings.
 */
public class Activity {

    /** Activity IDs, also the allowed values of watercraft.activity_id. */
    public static final List<String> IDS = Collections.unmodifiableList(
            Arrays.asList("kayak", "kayak2", "canoe", "paddle", "cruise"));

    private static final Map<String, Activity> DEFAULTS = new LinkedHashMap<>();
    static {
        DEFAULTS.put("kayak",  new Activity("kayak",  "Kayaking",          "🛶", "linear-gradient(135deg,#7fd0d9,#3fa6b3)", "Single kayak — glide solo across the lake.", 10.00, "/hour",   60.00, "/day"));
        DEFAULTS.put("kayak2", new Activity("kayak2", "Kayaking (Double)", "🛶", "linear-gradient(135deg,#86d6c2,#3fae93)", "Double kayak — paddle with a partner.",      15.00, "/hour",   90.00, "/day"));
        DEFAULTS.put("canoe",  new Activity("canoe",  "Canoeing",          "🚣", "linear-gradient(135deg,#8fc7e8,#4f93c4)", "Stable canoe for groups & families.",        12.00, "/hour",   70.00, "/day"));
        DEFAULTS.put("paddle", new Activity("paddle", "Paddle Boat",       "⛵", "linear-gradient(135deg,#9ad0a6,#56a86d)", "Pedal-powered fun, no experience needed.",   15.00, "/hour",   90.00, "/day"));
        DEFAULTS.put("cruise", new Activity("cruise", "Cruise Boat",       "🚤", "linear-gradient(135deg,#f0c98a,#d79a4e)", "Relaxing guided ride around the lake.",      6.00,  "/person", 50.00, "/day"));
    }

    public String id;
    public String name;
    public String emoji;
    public String swatch;
    public String blurb;
    public double rate;
    public String unit;
    public double offsiteRate;
    public String offsiteUnit;

    Activity(String id, String name, String emoji, String swatch, String blurb,
             double rate, String unit, double offsiteRate, String offsiteUnit) {
        this.id = id;
        this.name = name;
        this.emoji = emoji;
        this.swatch = swatch;
        this.blurb = blurb;
        this.rate = rate;
        this.unit = unit;
        this.offsiteRate = offsiteRate;
        this.offsiteUnit = offsiteUnit;
    }

    Activity copy() {
        return new Activity(id, name, emoji, swatch, blurb, rate, unit, offsiteRate, offsiteUnit);
    }

    /** The activity with the manager's name / unit / rate overrides applied (unknown IDs give kayak). */
    public static Activity get(String id) {
        Activity base = DEFAULTS.get(id);
        if (base == null) base = DEFAULTS.get("kayak");
        Activity a = base.copy();
        a.name = Setting.getSetting("act_" + a.id + "_name", a.name);
        a.unit = Setting.getSetting("act_" + a.id + "_unit", a.unit);
        a.rate = Fn.toFloat(Setting.getSetting("act_" + a.id + "_rate", Fn.phpFloatStr(a.rate)));
        return a;
    }
}
