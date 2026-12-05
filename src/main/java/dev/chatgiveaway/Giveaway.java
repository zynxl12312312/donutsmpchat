package dev.chatgiveaway;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Giveaway rules. Only touched from the Minecraft client thread. */
public class Giveaway {
    private static final Pattern JOIN = Pattern.compile("(?i)^\\s*!join\\s+(\\.?[a-z0-9_]{2,16})\\s*$");

    public boolean running;
    public double prize;
    public String winner;      // null while entries are being collected
    public String notice = "";
    public String lastPaid = "";
    public int viewers = -1;

    private final Map<String, String> entries = new LinkedHashMap<>(); // lowercase -> as typed
    private final Set<String> chatters = new HashSet<>();
    private final Set<String> done = new HashSet<>();
    private final Random random = new Random();

    public void start(double amount) {
        entries.clear();
        chatters.clear();
        done.clear();
        prize = amount;
        viewers = -1;
        lastPaid = "";
        notice = "Waiting for players...";
        running = true;
        winner = null;
    }

    public void stop() { running = false; winner = null; }

    public int size() { return entries.size(); }

    public void comment(String chatter, String text) {
        if (!running) return;
        Matcher m = JOIN.matcher(text);
        if (!m.matches()) return;
        String name = m.group(1);
        String key = name.toLowerCase(Locale.ROOT);
        // one entry per viewer and per name; people who already won sit out
        if (done.contains(key) || entries.containsKey(key) || !chatters.add(chatter)) return;
        entries.put(key, name);
        notice = "+ " + name + " joined!";
        if (winner == null) draw();
    }

    /** Picks a new winner right away; null if nobody is waiting. */
    private void draw() {
        winner = null;
        if (entries.isEmpty()) return;
        List<String> pool = new ArrayList<>(entries.values());
        winner = pool.get(random.nextInt(pool.size()));
    }

    private void remove() {
        String key = winner.toLowerCase(Locale.ROOT);
        done.add(key);
        entries.remove(key);
    }

    /** True if this payment settles the current winner; the next winner is then picked. */
    public boolean paid(String name, double amount) {
        // 1% slack in case the server rounds the amount it shows
        if (!running || winner == null || !winner.equalsIgnoreCase(name) || amount < prize * 0.99) return false;
        lastPaid = winner + " got " + Parse.format(amount);
        remove();
        notice = "Join for the next one!";
        draw();
        return true;
    }

    public void skip() {
        if (winner == null) return;
        remove();
        draw();
    }
}
