package dev.chatgiveaway;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Parse {
    private Parse() {}

    private static final Pattern LINK = Pattern.compile("(?i)tiktok\\.com/@([a-z0-9_.]+)");
    private static final Pattern HANDLE = Pattern.compile("(?i)^@([a-z0-9_.]+)$");
    // must match from the start of a server message, e.g. "You paid Steve $5M."
    private static final Pattern PAID = Pattern.compile(
        "(?i)^You (?:have )?paid (\\.?[a-z0-9_]{2,16}) \\$?([0-9][0-9,]*(?:\\.[0-9]+)?[kmbt]?)(?![a-z0-9])");

    public record Payment(String name, double amount) {}

    /** TikTok username from a link or @name, or null. */
    public static String channel(String link) {
        Matcher m = LINK.matcher(link.trim());
        if (!m.find()) {
            m = HANDLE.matcher(link.trim());
            if (!m.find()) return null;
        }
        return m.group(1).toLowerCase(Locale.ROOT);
    }

    public static Payment payment(String line) {
        Matcher m = PAID.matcher(line.replaceAll("§.", "").trim());
        return m.find() ? new Payment(m.group(1), money(m.group(2))) : null;
    }

    /** "5m", "$500K", "1,000,000" -> number; -1 if unreadable. */
    public static double money(String text) {
        String s = text.trim().toUpperCase(Locale.ROOT).replace("$", "").replace(",", "");
        if (s.isEmpty()) return -1;
        double mult = switch (s.charAt(s.length() - 1)) {
            case 'K' -> 1e3;
            case 'M' -> 1e6;
            case 'B' -> 1e9;
            case 'T' -> 1e12;
            default -> 1;
        };
        if (mult != 1) s = s.substring(0, s.length() - 1);
        try {
            double v = Double.parseDouble(s) * mult;
            return v > 0 && Double.isFinite(v) ? v : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static String format(double v) {
        String[] suffix = {"", "K", "M", "B", "T"};
        int i = 0;
        while (v >= 1000 && i < 4) { v /= 1000; i++; }
        String n = String.format(Locale.ROOT, "%.2f", v).replaceAll("\\.?0+$", "");
        return "$" + n + suffix[i];
    }
}
