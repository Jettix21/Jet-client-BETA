package jet;

/** Watches the money on the Donut scoreboard and shows gains and losses. */
public class Money {
    private static double last = -1, session;
    private static String change = "";
    private static long changedAt;
    private static boolean up;

    static double parse(String s) {
        try {
            String t = s.replace("$", "").replace(",", "").trim().toUpperCase();
            if (t.isEmpty()) return -1;
            double mult = switch (t.charAt(t.length() - 1)) {
                case 'K' -> 1e3;
                case 'M' -> 1e6;
                case 'B' -> 1e9;
                case 'T' -> 1e12;
                default -> 1;
            };
            if (mult > 1) t = t.substring(0, t.length() - 1);
            return Double.parseDouble(t) * mult;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    static String format(double v) {
        String[] units = {"", "K", "M", "B", "T"};
        int i = 0;
        while (v >= 1000 && i < 4) { v /= 1000; i++; }
        return new java.math.BigDecimal(v).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + units[i];
    }

    public static void update(String value) {
        double now = parse(value);
        if (now < 0) return;
        if (last >= 0 && now != last) {
            double diff = now - last;
            session += diff;
            up = diff > 0;
            change = (up ? "+$" : "-$") + format(Math.abs(diff));
            changedAt = System.currentTimeMillis();
        }
        if (now != last) {
            HISTORY.add(new double[]{System.currentTimeMillis(), now});
            if (HISTORY.size() > 60) HISTORY.remove(0);
        }
        last = now;
    }

    /** Milliseconds since money last went up, or a big number. */
    public static long gainAge() { return up ? System.currentTimeMillis() - changedAt : Long.MAX_VALUE; }

    private static final java.util.List<double[]> HISTORY = new java.util.ArrayList<>();

    public static java.util.List<double[]> history() { return HISTORY; }
    public static double current() { return last; }

    public static void reset() { last = -1; session = 0; change = ""; }

    /** The recent change, or an empty string after a few seconds. */
    public static String change() { return System.currentTimeMillis() - changedAt < 6000 ? change : ""; }
    public static int color() { return up ? 0xFF2EE62E : 0xFFFF3B3B; }
    public static String session() { return "Session " + (session < 0 ? "-$" : "+$") + format(Math.abs(session)); }
}
