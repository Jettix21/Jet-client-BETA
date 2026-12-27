package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.*;

/** The classic Donut SMP scoreboard look, filled with the server's current values. */
public class Donut {
    private record Row(String label, String value, int color, String[] icon) {}

    private static final String[] KEYS = {"money", "shards", "kills", "deaths", "keyall", "playtime"};
    private static final String[] LABELS = {"Money", "Shards", "Kills", "Deaths", "Keyall", "Playtime"};
    private static final int[] TINT = {0xFF2EE62E, 0xFFB43CF0, 0xFFF0262E, 0xFFFF9A1F, 0xFF2FB8FF, 0xFFFFD91F};
    private static final String[][] ICONS = {
            {"..#..", ".####", "#.#..", ".###.", "..#.#", "####.", "..#.."},
            {".....", ".###.", "#####", "#####", "#####", ".###.", "....."},
            {"....#", "...##", "#.##.", ".##..", ".##..", "#.#..", "....."},
            {".###.", "#####", "#.#.#", "#####", ".###.", ".#.#.", "....."},
            {"#####", ".#.#.", "..#..", "..#..", ".#.#.", "#####", "....."},
            {".###.", "#.#.#", "#.###", "#...#", "#...#", ".###.", "....."}};

    /** Servers often write labels in small capitals, so turn those back into letters. */
    private static String plain(String s) {
        s = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFKC);
        String small = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ", normal = "abcdefghijklmnopqrstuvwyz";
        StringBuilder out = new StringBuilder();
        for (char ch : s.replaceAll("§.", "").toCharArray()) {
            int i = small.indexOf(ch);
            out.append(i >= 0 ? normal.charAt(i) : ch);
        }
        return out.toString().trim();
    }

    public static String lastRaw = "";

    public static void draw(GuiGraphicsExtractor g, List<String> raw) {
        List<Row> rows = new ArrayList<>();
        String region = "";
        lastRaw = String.join("\n", raw);
        for (String line : raw) {
            String text = plain(line), low = text.toLowerCase(Locale.ROOT);
            if (low.matches(".*\\(\\d+ ?ms\\).*")) region = text;
            for (int k = 0; k < KEYS.length; k++) {
                int at = low.replace("key all", "keyall ").indexOf(KEYS[k]);
                if (at < 0) continue;
                String rest = low.startsWith("key all", at) ? text.substring(at + 7) : text.substring(Math.min(text.length(), at + KEYS[k].length()));
                rows.add(new Row(LABELS[k], rest.replaceFirst("^[\\s:»|-]+", "").trim(), TINT[k], ICONS[k]));
                break;
            }
        }
        // always show all six lines; "--" means the server didn't send that one
        List<Row> all = new ArrayList<>();
        for (int k = 0; k < KEYS.length; k++) {
            String label = LABELS[k];
            all.add(rows.stream().filter(r -> r.label().equals(label)).findFirst()
                    .orElse(new Row(label, "--", TINT[k], ICONS[k])));
        }
        rows = all;
        Money.update(rows.get(0).value());

        Config c = JetClient.CFG;
        var font = Minecraft.getInstance().font;
        int width = Math.max(font.width("Donut SMP"), Math.max(font.width(region), font.width(Money.session())));
        for (Row r : rows) width = Math.max(width, 9 + font.width(r.label() + " " + r.value()));
        width = Math.max(width, 9 + font.width("Money " + rows.get(0).value() + " " + Money.change()));
        int height = 26 + rows.size() * 10 + (region.isEmpty() ? 0 : 14);

        g.pose().pushMatrix();
        g.pose().translate(g.guiWidth() - 3 + c.sbX, g.guiHeight() / 2f + c.sbY);
        g.pose().scale(c.sbScale / 100f, c.sbScale / 100f);
        int x = -width - 6, y = -height / 2;
        g.fill(x, y, 0, y + height, JetClient.argb(JetClient.hex(c.sbColor, 0), c.sbOpacity));
        g.centeredText(font, "§lDonut SMP", x + (width + 6) / 2, y + 3, 0xFF12A8FF);
        int ly = y + 15;
        for (Row r : rows) {
            for (int j = 0; j < r.icon().length; j++)
                for (int i = 0; i < r.icon()[j].length(); i++)
                    if (r.icon()[j].charAt(i) == '#') g.fill(x + 3 + i, ly + j, x + 4 + i, ly + j + 1, r.color());
            g.text(font, r.label(), x + 12, ly, 0xFFFFFFFF, true);
            g.text(font, r.value(), x + 12 + font.width(r.label() + " "), ly, r.color(), true);
            if (r.label().equals("Money"))
                g.text(font, Money.change(), x + 12 + font.width(r.label() + " " + r.value() + " "), ly, Money.color(), true);
            ly += 10;
        }
        g.text(font, Money.session(), x + 3, ly + 2, 0xFFCFCFCF, true);
        if (!region.isEmpty()) g.text(font, region, x + 3, ly + 14, 0xFFA8A8A8, true);
        g.pose().popMatrix();
    }
}
