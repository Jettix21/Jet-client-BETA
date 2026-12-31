package jet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.net.URI;
import java.net.http.*;
import java.util.*;

/** The classic Donut SMP board. Stats come from Donut's own API, the rest from the server's scoreboard. */
public class Donut {
    private static final String[] KEYS = {"money", "shards", "kills", "deaths", "keyall", "playtime", "team"};
    private static final String[] LABELS = {"Money", "Shards", "Kills", "Deaths", "Keyall", "Playtime", "Team"};
    private static final int[] TINT = {0xFF2EE62E, 0xFFB43CF0, 0xFFF0262E, 0xFFFF9A1F, 0xFF2FB8FF, 0xFFFFD91F, 0xFF3AA8FF};
    private static final String[][] ICONS = {
            {"..#..", ".####", "#.#..", ".###.", "..#.#", "####.", "..#.."},
            {".....", ".###.", "#####", "#####", "#####", ".###.", "....."},
            {"....#", "...##", "#.##.", ".##..", ".##..", "#.#..", "....."},
            {".###.", "#####", "#.#.#", "#####", ".###.", ".#.#.", "....."},
            {"#####", ".#.#.", "..#..", "..#..", ".#.#.", "#####", "....."},
            {".###.", "#.#.#", "#.###", "#...#", "#...#", ".###.", "....."},
            {"...##", "..###", "..##.", ".#...", "#....", ".....", "....."}};

    private static final Map<String, String> API = new java.util.concurrent.ConcurrentHashMap<>();
    public static volatile String status = "Add your API key (type /api on Donut SMP)";
    public static String lastRaw = "";

    private static long wantKey, wantBalance;
    private static final java.util.regex.Pattern KEY = java.util.regex.Pattern.compile("(?=[A-Za-z_-]*[0-9])[A-Za-z0-9_-]{20,}");
    private static final java.util.regex.Pattern CASH = java.util.regex.Pattern.compile("\\$\\s?([0-9][0-9.,]*[KMBT]?)", java.util.regex.Pattern.CASE_INSENSITIVE);

    public static void init() {
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            // servers often hide the key behind "click to copy"
            if (System.currentTimeMillis() < wantKey)
                for (var piece : message.toFlatList())
                    if (piece.getStyle().getClickEvent() instanceof net.minecraft.network.chat.ClickEvent.CopyToClipboard copy) {
                        onChat(copy.value());
                        return;
                    }
            onChat(message.getString());
        });
    }

    private static void onChat(String raw) {
        String line = plain(raw), low = line.toLowerCase(Locale.ROOT);
        long now = System.currentTimeMillis();
        if (now < wantKey) {
            var m = KEY.matcher(line);
            if (m.find()) {
                JetClient.CFG.donutKey = m.group();
                JetClient.CFG.save();
                wantKey = 0;
                status = "Key saved, loading your stats...";
                fetch();
                return;
            }
        }
        // only trust replies about your balance, never chat from other players
        if (low.startsWith("you have $") || low.startsWith("your balance") || low.startsWith("balance:")
                || (now < wantBalance && low.startsWith("you have"))) {
            var m = CASH.matcher(line);
            if (m.find()) {
                API.put("money", m.group(1));
                wantBalance = 0;
                status = "Money read from /bal";
            }
        }
    }

    private static void command(String name) {
        var player = Minecraft.getInstance().player;
        if (player == null) { status = "Join Donut SMP first"; return; }
        player.connection.sendCommand(name);
    }

    public static void requestKey() {
        wantKey = System.currentTimeMillis() + 15000;
        status = "Asked the server for your key...";
        command("api");
    }

    public static void checkBalance() {
        wantBalance = System.currentTimeMillis() + 8000;
        command("bal");
    }

    public static void tick(int ticks) {
        if (!JetClient.CFG.donutOld || Minecraft.getInstance().level == null) return;
        if (ticks % 100 == 0) fetch();
        if (JetClient.CFG.autoBal && ticks % 1200 == 600 && JetClient.CFG.donutKey.isEmpty()) checkBalance();
    }

    public static void fetch() {
        String key = JetClient.CFG.donutKey.trim();
        if (!JetClient.CFG.donutOld || key.isEmpty()) return;
        String name = Minecraft.getInstance().getUser().getName();
        var req = HttpRequest.newBuilder(URI.create("https://api.donutsmp.net/v1/stats/" + name))
                .header("Authorization", "Bearer " + key).timeout(java.time.Duration.ofSeconds(8)).build();
        Textures.HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((res, error) -> {
            if (error != null) { status = "Can't reach Donut's API"; return; }
            if (res.statusCode() != 200) { status = "Donut API error " + res.statusCode() + " (check your key)"; return; }
            try {
                JsonObject json = JsonParser.parseString(res.body()).getAsJsonObject();
                if (json.has("result")) json = json.getAsJsonObject("result");
                for (String k : new String[]{"money", "shards", "kills", "deaths", "playtime"})
                    if (json.has(k)) API.put(k, json.get(k).getAsString());
                status = "Connected to Donut's API";
            } catch (Exception e) { status = "Donut API sent something unexpected"; }
        });
    }

    private static String pretty(String key, String value) {
        try {
            double n = Double.parseDouble(value);
            if (key.equals("playtime")) {
                long hours = (long) (n / 3_600_000);
                return hours / 24 + "d " + hours % 24 + "h";
            }
            return Money.format(n);
        } catch (NumberFormatException e) { return value; }
    }

    private static String plain(String s) {
        s = java.text.Normalizer.normalize(s.replaceAll("§.", ""), java.text.Normalizer.Form.NFKC);
        String small = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ", normal = "abcdefghijklmnopqrstuvwyz";
        StringBuilder out = new StringBuilder();
        for (char ch : s.toCharArray()) {
            int i = small.indexOf(ch);
            out.append(i >= 0 ? normal.charAt(i) : ch);
        }
        return out.toString().trim();
    }

    private static int previewX = -1, previewY;
    private static List<String> lastLines = List.of();

    /** Draws the board inside the menu. */
    public static void preview(GuiGraphicsExtractor g, int x, int y) {
        previewX = x;
        previewY = y;
        draw(g, lastLines);
        previewX = -1;
    }

    public static void draw(GuiGraphicsExtractor g, List<String> raw) {
        if (previewX < 0) lastLines = raw;
        lastRaw = String.join("\n", raw);
        String[] values = new String[KEYS.length];
        String region = "";
        for (String line : raw) {
            String text = plain(line), low = text.toLowerCase(Locale.ROOT);
            if (low.matches(".*\\(\\d+ ?ms\\).*")) region = text;
            for (int k = 0; k < KEYS.length; k++) {
                int at = low.indexOf(KEYS[k]);
                if (at >= 0) values[k] = text.substring(Math.min(text.length(), at + KEYS[k].length())).replaceFirst("^[\\s:»|-]+", "").trim();
            }
        }
        for (int k = 0; k < KEYS.length; k++)
            if (API.containsKey(KEYS[k])) values[k] = pretty(KEYS[k], API.get(KEYS[k]));
        // track the exact number when the API has it
        Money.update(API.containsKey("money") ? API.get("money") : values[0] == null ? "" : values[0]);

        Config c = JetClient.CFG;
        var font = Minecraft.getInstance().font;
        String change = Money.change();
        int width = Math.max(font.width(JetClient.t(region)), font.width(JetClient.t(Money.session())));
        width = Math.max(width, 70);
        int shown = 0;
        for (int k = 0; k < KEYS.length; k++) {
            if (values[k] == null || values[k].isEmpty()) {
                values[k] = k == 0 ? "press Get key" : null; // no empty lines
                if (k != 0) continue;
            }
            shown++;
            String extra = k == 0 ? " " + change : "";
            width = Math.max(width, 9 + font.width(JetClient.t(LABELS[k] + " " + values[k] + extra)));
        }
        int head = c.sbHead ? 12 : 0;
        if (c.sbHead) width = Math.max(width, 12 + font.width(JetClient.t(Minecraft.getInstance().getUser().getName())));
        int height = head + 28 + shown * 10 + (region.isEmpty() ? 0 : 12);

        g.pose().pushMatrix();
        if (previewX >= 0) g.pose().translate(previewX + (width + 6) / 2f, previewY);
        else g.pose().translate(g.guiWidth() - 3 + c.sbX, g.guiHeight() / 2f + c.sbY);
        g.pose().scale(c.sbScale / 100f, c.sbScale / 100f);
        int x = -width - 6, y = -height / 2;
        if (!c.sbClear) JetClient.round(g, x, y, -x, height, c.sbRound ? 7 : 0,
                JetClient.argb(c.sbThemed ? Theme.current().base() : JetClient.hex(c.sbColor, 0), c.sbOpacity), 0);
        g.centeredText(font, JetClient.t("Donut SMP"), x + (width + 6) / 2, y + 3, 0xFF12A8FF);
        int ly = y + 15;
        if (c.sbHead) {
            Head.draw(g, x + 3, ly, 1);
            g.text(font, JetClient.t(Minecraft.getInstance().getUser().getName()), x + 14, ly, 0xFFFFFFFF, true);
            ly += head;
        }
        for (int k = 0; k < KEYS.length; k++) {
            if (values[k] == null) continue;
            for (int j = 0; j < ICONS[k].length; j++)
                for (int i = 0; i < ICONS[k][j].length(); i++)
                    if (ICONS[k][j].charAt(i) == '#') g.fill(x + 3 + i, ly + j + 1, x + 4 + i, ly + j + 2, TINT[k]);
            g.text(font, JetClient.t(LABELS[k]), x + 12, ly, 0xFFFFFFFF, true);
            int vx = x + 12 + font.width(JetClient.t(LABELS[k] + " "));
            g.text(font, JetClient.t(values[k]), vx, ly, TINT[k], true);
            if (k == 0) g.text(font, JetClient.t(change), vx + font.width(JetClient.t(values[k] + " ")), ly, Money.color(), true);
            ly += 10;
        }
        g.text(font, JetClient.t(Money.session()), x + 3, ly + 2, 0xFFCFCFCF, true);
        if (!region.isEmpty()) g.text(font, JetClient.t(region), x + 3, ly + 13, 0xFFA8A8A8, true);
        g.pose().popMatrix();
    }
}
