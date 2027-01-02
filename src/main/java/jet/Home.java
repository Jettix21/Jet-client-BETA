package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The dashboard, the living background and the settings search. */
public class Home {
    private static final String[][] SEARCH = {
            {"fps ping armor food coord keystroke sprint hud", "HUD"}, {"donut money scoreboard shard board", "Scoreboard"},
            {"stream giveaway twitch sub youtube chat", "Stream"}, {"skin cape totem", "Looks"}, {"plush", "Plushies"},
            {"theme color colour snow light rainbow", "Themes"}, {"crosshair aim", "Crosshair"}, {"sky weather rain", "World"},
            {"pvp crystal anchor particle highlight", "PvP"}, {"360 watch airpod music phone look", "Utilities"},
            {"cockpit trail money rain draw death mood", "Extras"}, {"waypoint compass cps goal profile recap privacy", "Tools"},
            {"sound keyboard click welcome inventory alert ping", "Settings"}};

    /** The tab that best matches what was typed, or an empty string. */
    public static String find(String query) {
        String q = query.trim().toLowerCase();
        if (q.length() < 2) return "";
        for (String[] s : SEARCH)
            if (s[0].contains(q) || s[1].toLowerCase().startsWith(q)) return s[1];
        return "";
    }

    /** Drifting dots joined by thin lines. */
    public static void constellation(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        double t = System.currentTimeMillis() % 1_000_000 / 1000.0;
        int n = 22;
        float[] px = new float[n], py = new float[n];
        for (int i = 0; i < n; i++) {
            px[i] = x + (float) (w * (0.5 + 0.48 * Math.sin(t * (0.03 + i % 5 * 0.012) + i * 2.4)));
            py[i] = y + (float) (h * (0.5 + 0.47 * Math.cos(t * (0.04 + i % 7 * 0.008) + i * 1.7)));
        }
        int rgb = JetClient.accent() & 0xFFFFFF;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                float dx = px[j] - px[i], dy = py[j] - py[i], d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d > 90) continue;
                g.pose().pushMatrix();
                g.pose().translate(px[i], py[i]);
                g.pose().rotate((float) Math.atan2(dy, dx));
                g.fill(0, 0, (int) d, 1, (int) (60 * (1 - d / 90)) << 24 | rgb);
                g.pose().popMatrix();
            }
            g.fill((int) px[i] - 1, (int) py[i] - 1, (int) px[i] + 1, (int) py[i] + 1, 0x90000000 | rgb);
        }
    }

    public static void draw(GuiGraphicsExtractor g, int x, int y, int w) {
        Minecraft mc = Minecraft.getInstance();
        var font = mc.font;
        int accent = JetClient.accent(), rgb = accent & 0xFFFFFF;
        // banner
        JetClient.round(g, x, y, w, 58, 11, 0x50000000 | rgb, 0x60000000 | rgb);
        g.fillGradient(x + 6, y + 4, x + w - 6, y + 54, 0x30FFFFFF, 0x00FFFFFF);
        int shine = (int) (System.currentTimeMillis() / 6 % (w + 200)) - 100;
        if (shine > 8 && shine < w - 30) g.fillGradient(x + shine, y + 4, x + shine + 20, y + 54, 0x28FFFFFF, 0x08FFFFFF);
        int hour = java.time.LocalTime.now().getHour();
        String hello = hour < 12 ? "Good morning" : hour < 18 ? "Good afternoon" : "Good evening";
        g.pose().pushMatrix();
        g.pose().translate(x + 60, y + 13);
        g.pose().scale(1.6f, 1.6f);
        g.text(font, JetClient.t(hello + ", " + mc.getUser().getName()), 0, 0, 0xFFFFFFFF, false);
        g.pose().popMatrix();
        g.text(font, JetClient.t("Everything for your game, in one place."), x + 60, y + 36, 0xFFD0D6E4, false);
        Head.draw(g, x + 14, y + 11 + (int) (Math.sin(System.currentTimeMillis() / 500.0) * 2), 4);

        long minutes = (System.currentTimeMillis() - Tools.STARTED) / 60000;
        int ping = 0;
        if (mc.player != null && mc.getConnection() != null) {
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info != null) ping = info.getLatency();
        }
        String[][] tiles = {{"FPS", String.valueOf(mc.getFps())}, {"PING", mc.player == null ? "-" : ping + " ms"},
                {"MONEY", Money.current() < 0 ? "-" : "$" + Money.format(Money.current())},
                {"PLAYED", minutes / 60 + "h " + minutes % 60 + "m"}, {"DEATHS", String.valueOf(Tools.deaths)}};
        int each = w / tiles.length;
        for (int i = 0; i < tiles.length; i++) {
            int tx = x + i * each, lift = (int) (Math.sin(System.currentTimeMillis() / 600.0 + i) * 1.5);
            JetClient.round(g, tx, y + 66 + lift, each - 6, 40, 8, 0x22FFFFFF, 0x28FFFFFF);
            g.fill(tx + 8, y + 104 + lift, tx + each - 14, y + 105 + lift, accent);
            g.text(font, JetClient.t(tiles[i][0]), tx + 8, y + 72 + lift, 0xFF9AA2B4, false);
            g.text(font, JetClient.t(tiles[i][1]), tx + 8, y + 87 + lift, 0xFFFFFFFF, false);
        }
        g.text(font, JetClient.t("QUICK SWITCHES"), x + 2, y + 116, 0xFF7C8294, false);
    }
}
