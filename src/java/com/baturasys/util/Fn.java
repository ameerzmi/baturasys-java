package com.baturasys.util;

import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.sql.Timestamp;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Shared helper functions used by every layer: formatting, HTML/JS escaping
 * and PHP-style casts. No database access and no business rules live here
 * (those are in the domain and data access layers).
 */
public final class Fn {

    private Fn() { }

    // ------------------------------------------------------------ formatting

    /** PHP number_format($n, $decimals) */
    public static String numberFormat(double n, int decimals) {
        StringBuilder pattern = new StringBuilder("#,##0");
        if (decimals > 0) {
            pattern.append('.');
            for (int i = 0; i < decimals; i++) pattern.append('0');
        }
        DecimalFormat df = new DecimalFormat(pattern.toString(), DecimalFormatSymbols.getInstance(Locale.ENGLISH));
        df.setRoundingMode(RoundingMode.HALF_UP);
        return df.format(new BigDecimal(Double.toString(n)));
    }

    /** fmt(): 12.5 -> "RM12.50" */
    public static String fmt(double n) {
        return "RM" + numberFormat(n, 2);
    }

    /** Signed money label used on payment lists: -RM45.00 / RM10.00 */
    public static String signedMoney(double amt) {
        return amt < 0 ? "-RM" + numberFormat(Math.abs(amt), 2) : "RM" + numberFormat(amt, 2);
    }

    /** dateLabel(): "2026-06-18" -> "Thu, 18 Jun 2026" */
    public static String dateLabel(String d) {
        if (empty(d)) return "—";
        try {
            LocalDate dt = LocalDate.parse(d.length() >= 10 ? d.substring(0, 10) : d);
            return dt.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH));
        } catch (Exception e) {
            return d;
        }
    }

    /** date('j F Y') for today */
    public static String todayLong() {
        return LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH));
    }

    /** date('Y-m-d') */
    public static String today() {
        return LocalDate.now().toString();
    }

    /** date('H:i', strtotime($dt)) */
    public static String timeHM(Timestamp ts) {
        if (ts == null) return "";
        return new java.text.SimpleDateFormat("HH:mm").format(ts);
    }

    /** fmtHour(): "09:00" -> "9am", "17:30" -> "5:30pm" */
    public static String fmtHour(String t) {
        if (empty(t)) return "";
        String[] p = t.split(":");
        int h = toInt(p[0]);
        int m = p.length > 1 ? toInt(p[1]) : 0;
        String ap = h < 12 ? "am" : "pm";
        int hh = h % 12 == 0 ? 12 : h % 12;
        return m != 0 ? hh + ":" + pad2(m) + ap : hh + ap;
    }

    public static String pad2(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    /** str_pad($n, $len, '0', STR_PAD_LEFT) */
    public static String padLeft(long n, int len) {
        String s = String.valueOf(n);
        StringBuilder sb = new StringBuilder();
        for (int i = s.length(); i < len; i++) sb.append('0');
        return sb.append(s).toString();
    }

    /** rtrim($s, $c) */
    public static String rtrim(String s, char c) {
        int end = s.length();
        while (end > 0 && s.charAt(end - 1) == c) end--;
        return s.substring(0, end);
    }

    /** htmlspecialchars($s, ENT_QUOTES, 'UTF-8') */
    public static String h(Object o) {
        if (o == null) return "";
        String s = o.toString();
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&':  sb.append("&amp;"); break;
                case '<':  sb.append("&lt;"); break;
                case '>':  sb.append("&gt;"); break;
                case '"':  sb.append("&quot;"); break;
                case '\'': sb.append("&#039;"); break;
                default:   sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Escapes a value for use inside a single- or double-quoted JavaScript string.
     * Quotes, backslashes, &lt; &gt; &amp;, control characters and U+2028/2029 become
     * \\uXXXX escapes, so the value can never end the string or the script.
     */
    public static String js(Object o) {
        if (o == null) return "";
        String s = o.toString();
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\'' || c == '"' || c == '\\' || c == '<' || c == '>' || c == '&' || c == '`'
                    || c < 0x20 || c == 0x2028 || c == 0x2029) {
                sb.append(String.format("\\u%04x", (int) c));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** For JavaScript strings inside an HTML attribute (onclick="f('...')"): JS-escape, then HTML-escape. */
    public static String jsAttr(Object o) {
        return h(js(o));
    }

    /** urlencode() */
    public static String urlencode(String s) {
        try {
            return URLEncoder.encode(s == null ? "" : s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return s;
        }
    }

    /** ucfirst() */
    public static String ucfirst(String s) {
        if (s == null || s.isEmpty()) return "";
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static String substr(String s, int start, int len) {
        if (s == null || start >= s.length()) return "";
        return s.substring(start, Math.min(s.length(), start + len));
    }

    /** $a ?? $b */
    public static String coalesce(String a, String b) {
        return a != null ? a : b;
    }

    /** $settings['key'] ?? 'default' */
    public static String opt(Map<String, String> m, String key, String def) {
        String v = m.get(key);
        return v != null ? v : def;
    }

    /** First word of a name (explode(' ', $name)[0]) */
    public static String firstName(String name) {
        if (name == null) return "";
        int i = name.indexOf(' ');
        return i < 0 ? name : name.substring(0, i);
    }

    /** Initials of the first two words, upper-cased. */
    public static String initials(String name) {
        if (name == null || name.isEmpty()) return "";
        String[] words = name.split(" ", -1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, words.length); i++) {
            if (!words[i].isEmpty()) sb.append(words[i].charAt(0));
        }
        return sb.toString().toUpperCase();
    }

    /** (string)$float the way PHP prints it: 10.0 -> "10", 12.5 -> "12.5" */
    public static String phpFloatStr(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e15) return String.valueOf((long) d);
        return BigDecimal.valueOf(d).stripTrailingZeros().toPlainString();
    }

    /** "Pickup 9:00 AM · 2 days" for off-site rentals, otherwise the time range. */
    public static String bookingSlotLabel(String slot, int hours, String rentalType) {
        if ("Off-site".equals(rentalType)) {
            String[] parts = (slot == null ? "" : slot).split(":");
            int h = parts.length > 0 && !parts[0].isEmpty() ? toInt(parts[0]) : 9;
            String ap = h < 12 ? "AM" : "PM";
            int hh = h % 12 == 0 ? 12 : h % 12;
            return "Pickup " + hh + ":00 " + ap + " · " + hours + " day" + (hours > 1 ? "s" : "");
        }
        return slotDisplay(slot, hours);
    }

    /** "09:00–10:00" booked for 3 hours -> "09:00–12:00" */
    public static String slotDisplay(String startSlot, int hours) {
        if (startSlot == null) return "";
        if (hours <= 1) return startSlot;
        String[] parts = startSlot.split("–", -1);
        if (parts.length < 2) return startSlot;
        String start = parts[0];
        String[] timeParts = start.split(":", -1);
        if (timeParts.length < 2) return startSlot;
        String endH = padLeft(toInt(timeParts[0]) + hours, 2);
        return start + "–" + endH + ":" + timeParts[1];
    }

    /** [label, background, foreground] */
    public static String[] statusBadge(String s) {
        if (s == null) s = "";
        switch (s) {
            case "PENDING_PAYMENT":       return new String[]{"Pending payment", "var(--warn-bg)", "var(--warn)"};
            case "AWAITING_VERIFICATION": return new String[]{"Awaiting verification", "var(--info-bg)", "var(--info)"};
            case "CONFIRMED":             return new String[]{"Confirmed", "var(--ok-bg)", "var(--ok)"};
            case "REJECTED":              return new String[]{"Rejected", "var(--danger-bg)", "var(--danger)"};
            case "CHECKED_IN":            return new String[]{"Checked in", "var(--brand-tint)", "var(--brand-dark)"};
            case "COMPLETED":             return new String[]{"Completed", "#e9edee", "#566469"};
            case "CANCELLED":             return new String[]{"Cancelled", "#efeae8", "#8a7a76"};
            default:                      return new String[]{s, "#eee", "#555"};
        }
    }

    /** [background, foreground] */
    public static String[] condBadge(String c) {
        if (c == null) c = "";
        switch (c) {
            case "Good":    return new String[]{"var(--ok-bg)", "var(--ok)"};
            case "Worn":    return new String[]{"var(--warn-bg)", "var(--warn)"};
            case "Damaged":
            case "Missing": return new String[]{"var(--danger-bg)", "var(--danger)"};
            default:        return new String[]{"#eee", "#555"};
        }
    }

    /** array_count_values(explode(',', $s)) preserving first-seen order */
    public static Map<String, Integer> countValues(String csv) {
        Map<String, Integer> m = new LinkedHashMap<>();
        if (csv == null) return m;
        for (String p : csv.split(",", -1)) m.put(p, m.getOrDefault(p, 0) + 1);
        return m;
    }

    // ------------------------------------------------------------ PHP-style casts

    /** PHP empty()/falsy for strings: null, "" and "0" are false. */
    public static boolean empty(String s) {
        return s == null || s.isEmpty() || s.equals("0");
    }

    /** trim() that also accepts null */
    public static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    /** (int) "12abc" -> 12, "" -> 0 */
    public static int toInt(String s) {
        if (s == null) return 0;
        s = s.trim();
        int i = 0, n = s.length();
        boolean neg = false;
        if (i < n && (s.charAt(i) == '-' || s.charAt(i) == '+')) { neg = s.charAt(i) == '-'; i++; }
        long v = 0;
        int start = i;
        while (i < n && Character.isDigit(s.charAt(i))) {
            v = v * 10 + (s.charAt(i) - '0');
            if (v > Integer.MAX_VALUE) { v = Integer.MAX_VALUE; break; }
            i++;
        }
        if (i == start) {
            // "1.9" style handled by float path; plain garbage -> 0
            return (int) toFloat(s);
        }
        return (int) (neg ? -v : v);
    }

    /** (float) "12.5abc" -> 12.5 */
    public static double toFloat(String s) {
        if (s == null) return 0;
        s = s.trim();
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^[+-]?(\\d+(\\.\\d*)?|\\.\\d+)([eE][+-]?\\d+)?").matcher(s);
        if (m.find()) {
            try { return Double.parseDouble(m.group()); } catch (NumberFormatException e) { return 0; }
        }
        return 0;
    }

    /** ctype_digit() */
    public static boolean ctypeDigit(String s) {
        if (s == null || s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) < '0' || s.charAt(i) > '9') return false;
        return true;
    }

    /** max(min()) clamp */
    public static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
