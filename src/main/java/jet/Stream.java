package jet;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.util.regex.*;

/** Streamer tools: giveaway, sub count, texture pack card, stream timer and BRB screen. */
public class Stream {
    public static final Set<String> ENTRIES = new LinkedHashSet<>();
    public static long endsAt, startedAt = System.currentTimeMillis(), wonAt;
    public static String winner = "";
    public static volatile String subs = "--", status = "";

    public static void init() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) read(message.getString()); });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> read(message.getString()));
    }

    /** Anyone whose chat message contains the keyword joins the giveaway. */
    private static void read(String line) {
        if (endsAt == 0) return;
        String word = JetClient.CFG.keyword.trim().toLowerCase(Locale.ROOT);
        Matcher m = Pattern.compile("([A-Za-z0-9_]{3,16})\\s*(?::|»|>)\\s*(.*)$").matcher(line.replaceAll("§.", ""));
        if (!word.isEmpty() && m.find() && m.group(2).toLowerCase(Locale.ROOT).contains(word)
                && !m.group(1).equals(Minecraft.getInstance().getUser().getName())) ENTRIES.add(m.group(1));
    }

    public static void start() {
        ENTRIES.clear();
        winner = "";
        endsAt = System.currentTimeMillis() + Math.max(1, JetClient.CFG.minutes) * 60_000L;
    }

    public static void draw() {
        List<String> list = new ArrayList<>(ENTRIES);
        winner = list.isEmpty() ? "" : list.get(new Random().nextInt(list.size()));
        wonAt = System.currentTimeMillis();
        endsAt = 0;
        status = winner.isEmpty() ? "Nobody entered" : "Winner: " + winner;
        Sfx.pop(0);
    }

    public static void tick(int ticks) {
        if (endsAt != 0 && System.currentTimeMillis() >= endsAt) draw();
        if (ticks % 1200 == 1) subscribers();
    }

    /** Reads the public number from the channel page. YouTube rounds it. */
    public static void subscribers() {
        String handle = JetClient.CFG.handle.trim();
        if (handle.isEmpty()) return;
        handle = handle.substring(handle.lastIndexOf('/') + 1).replace("@", "");
        if (!handle.matches("[A-Za-z0-9._-]{2,40}")) { subs = "check handle"; return; }
        var req = HttpRequest.newBuilder(URI.create("https://www.youtube.com/@" + handle + "?hl=en"))
                .header("Accept-Language", "en-US,en").header("Cookie", "SOCS=CAI")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)").build();
        Textures.HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((res, error) -> {
            if (error != null || res.statusCode() != 200) { subs = "unavailable"; return; }
            Matcher m = Pattern.compile("\"([0-9][0-9.,]*[KMB]?) subscribers?\"").matcher(res.body());
            subs = m.find() ? m.group(1) : "unavailable";
        });
    }

    private static void card(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        JetClient.glass(g, x, y, w, h, 0xC0101216, JetClient.accent());
    }

    private static void centered(GuiGraphicsExtractor g, String s, int x, int y, int color) {
        g.centeredText(Minecraft.getInstance().font, JetClient.t(s), x, y, color);
    }

    public static void hud(GuiGraphicsExtractor g) {
        Config c = JetClient.CFG;
        Minecraft mc = Minecraft.getInstance();
        int w = g.guiWidth(), h = g.guiHeight();
        long now = System.currentTimeMillis();
        if (c.brb && mc.gui.screen() == null) {
            g.fill(0, 0, w, h, 0xF0080A10);
            Fx.weather(g, 80);
            centered(g, "Be right back", w / 2, h / 2 - 10 + (int) (Math.sin(now / 400.0) * 4), JetClient.accent());
            centered(g, "Turn off in the Stream tab", w / 2, h / 2 + 8, 0xFF9098A0);
            return;
        }
        if (endsAt != 0) {
            long left = Math.max(0, endsAt - now) / 1000;
            card(g, w / 2 - 80, 20, 160, 44);
            centered(g, "GIVEAWAY " + c.prize, w / 2, 24, 0xFF2EE62E);
            centered(g, String.format("%d:%02d  -  %d in", left / 60, left % 60, ENTRIES.size()), w / 2, 36, 0xFFFFFFFF);
            centered(g, "type " + c.keyword + " to join", w / 2, 48, 0xFFB8C0C8);
            int bar = (int) (150 * (endsAt - now) / (Math.max(1, c.minutes) * 60_000.0));
            g.fill(w / 2 - 75, 60, w / 2 - 75 + Math.max(0, bar), 62, JetClient.accent());
        } else if (!winner.isEmpty() && now - wonAt < 12000) {
            double pop = Math.min(1, (now - wonAt) / 400.0);
            int half = (int) (90 * pop);
            card(g, w / 2 - half, 24, half * 2, 38);
            if (pop == 1) {
                centered(g, "WINNER: " + winner, w / 2, 30, 0xFFFFD54F);
                centered(g, c.prize, w / 2, 44, 0xFF2EE62E);
                for (int i = 0; i < 50; i++)
                    g.fill(w / 2 - 110 + i * 41 % 220, (int) ((now - wonAt) / (12 + i % 7) + i * 17) % 120, w / 2 - 108 + i * 41 % 220,
                            (int) ((now - wonAt) / (12 + i % 7) + i * 17) % 120 + 3, JetClient.color(1 + i % 5));
            }
        }
        if (c.showSubs) {
            card(g, w / 2 + 96, h - 42, 92, 30);
            centered(g, "Subs " + subs, w / 2 + 142, h - 37, 0xFFFFFFFF);
            double have = 0;
            try {
                String s = subs.replace(",", "");
                double mult = s.endsWith("K") ? 1e3 : s.endsWith("M") ? 1e6 : 1;
                have = Double.parseDouble(mult > 1 ? s.substring(0, s.length() - 1) : s) * mult;
            } catch (NumberFormatException ignored) {}
            if (c.goal > 0) {
                g.fill(w / 2 + 102, h - 22, w / 2 + 182, h - 18, 0xFF30343C);
                g.fill(w / 2 + 102, h - 22, w / 2 + 102 + (int) (80 * Math.min(1, have / c.goal)), h - 18, 0xFFFF3B46);
            }
        }
        if (c.streamTimer) {
            long s = (now - startedAt) / 1000;
            card(g, w - 78, h - 62, 74, 18);
            if (now / 600 % 2 == 0) g.fill(w - 72, h - 56, w - 67, h - 51, 0xFFFF3B46);
            centered(g, String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60), w - 36, h - 57, 0xFFFFFFFF);
        }
        if (c.packCard) {
            List<String> packs = mc.getResourcePackRepository().getSelectedIds().stream()
                    .filter(id -> id.startsWith("file/") && !id.startsWith("file/Jet"))
                    .map(id -> id.substring(5).replaceAll("\\.zip$", "").replaceAll("§.", "")).toList();
            String name = packs.isEmpty() ? "Default textures" : packs.get((int) (now / 4000 % packs.size()));
            int width = Math.max(110, mc.font.width(JetClient.t(name)) + 40);
            int x = w - 4 - (int) (width * Math.min(1, (now % 4000) / 350.0));
            card(g, x, 4, width, 28);
            for (int i = 0; i < 4; i++) { // spinning blocks
                double a = now / 350.0 + i * Math.PI / 2;
                int bx = x + 15 + (int) (Math.cos(a) * 6), by = 18 + (int) (Math.sin(a) * 6);
                g.fill(bx - 3, by - 3, bx + 3, by + 3, JetClient.color(1 + i));
            }
            g.text(mc.font, JetClient.t("Texture pack"), x + 30, 8, 0xFF9098A0, false);
            g.text(mc.font, JetClient.t(name), x + 30, 19, 0xFFFFFFFF, false);
        }
    }
}
