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
    public static final Set<String> ENTRIES = Collections.synchronizedSet(new LinkedHashSet<>());
    private static final Deque<String> CHAT = new ArrayDeque<>();
    private static List<String> spin = new ArrayList<>();
    private static volatile java.net.Socket socket;
    public static volatile String chatStatus = "Not connected";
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
        endsAt = System.currentTimeMillis() + Math.max(1, JetClient.CFG.seconds) * 1000L;
    }

    public static void draw() {
        List<String> list = new ArrayList<>(ENTRIES);
        spin = list;
        winner = list.isEmpty() ? "" : list.get(new Random().nextInt(list.size()));
        wonAt = System.currentTimeMillis();
        endsAt = 0;
        status = winner.isEmpty() ? "Nobody entered" : "Winner: " + winner;
        Sfx.pop(0);
    }

    public static String clock(int seconds) { return String.format("%d:%02d", seconds / 60, seconds % 60); }

    public static double subNumber() {
        try {
            String s = subs.replace(",", "");
            double mult = s.endsWith("K") ? 1e3 : s.endsWith("M") ? 1e6 : 1;
            return Double.parseDouble(mult > 1 ? s.substring(0, s.length() - 1) : s) * mult;
        } catch (NumberFormatException e) { return 0; }
    }

    public static List<String> recentChat() {
        synchronized (CHAT) { return new ArrayList<>(CHAT); }
    }

    /** Reads Twitch chat as an anonymous viewer, so no password or key is needed. */
    public static void connect() {
        String channel = JetClient.CFG.twitch.trim().toLowerCase(Locale.ROOT);
        channel = channel.substring(channel.lastIndexOf('/') + 1).replace("@", "").replace("#", "");
        try { if (socket != null) socket.close(); } catch (java.io.IOException ignored) {}
        if (!channel.matches("[a-z0-9_]{3,25}")) { chatStatus = "Type your channel name"; return; }
        String join = channel;
        chatStatus = "Connecting...";
        Thread.startVirtualThread(() -> {
            try (var s = new java.net.Socket("irc.chat.twitch.tv", 6667)) {
                socket = s;
                var out = new java.io.PrintStream(s.getOutputStream(), true, "UTF-8");
                out.print("NICK justinfan" + new Random().nextInt(90000) + "\r\nJOIN #" + join + "\r\n");
                var in = new java.io.BufferedReader(new java.io.InputStreamReader(s.getInputStream(), "UTF-8"));
                chatStatus = "Connected to " + join;
                Pattern msg = Pattern.compile("^:([a-z0-9_]+)!\\S+ PRIVMSG #\\S+ :(.*)$");
                for (String line; (line = in.readLine()) != null; ) {
                    if (line.startsWith("PING")) { out.print("PONG :tmi.twitch.tv\r\n"); out.flush(); continue; }
                    Matcher m = msg.matcher(line);
                    if (!m.find()) continue;
                    synchronized (CHAT) {
                        CHAT.addLast(m.group(1) + ": " + m.group(2));
                        while (CHAT.size() > 5) CHAT.removeFirst();
                    }
                    String word = JetClient.CFG.keyword.trim().toLowerCase(Locale.ROOT);
                    if (endsAt != 0 && !word.isEmpty() && m.group(2).toLowerCase(Locale.ROOT).contains(word)) ENTRIES.add(m.group(1));
                }
                chatStatus = "Disconnected";
            } catch (java.io.IOException e) {
                chatStatus = "Disconnected";
            }
        });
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
            int bar = (int) (150 * (endsAt - now) / (Math.max(1, c.seconds) * 1000.0));
            g.fill(w / 2 - 75, 60, w / 2 - 75 + Math.max(0, bar), 62, JetClient.accent());
        } else if (!winner.isEmpty() && now - wonAt < 3000 && !spin.isEmpty()) {
            double t = 1 - (now - wonAt) / 3000.0;
            int index = (int) (60 * (1 - t * t * t));
            card(g, w / 2 - 90, 20, 180, 44);
            centered(g, "Picking a winner...", w / 2, 24, 0xFF9AA0A8);
            centered(g, "> " + spin.get(index % spin.size()) + " <", w / 2, 40, JetClient.color(1 + index % 5));
        } else if (!winner.isEmpty() && now - wonAt < 14000) {
            card(g, w / 2 - 90, 20, 180, 44);
            centered(g, "WINNER: " + winner, w / 2, 28, 0xFFFFD54F);
            centered(g, c.prize, w / 2, 44, 0xFF4CE08A);
            for (int i = 0; i < 60; i++) {
                int x = w / 2 - 130 + i * 41 % 260, y = (int) ((now - wonAt) / (10 + i % 7) + i * 17) % 130;
                g.fill(x, y, x + 2, y + 3, JetClient.color(1 + i % 5));
            }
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
