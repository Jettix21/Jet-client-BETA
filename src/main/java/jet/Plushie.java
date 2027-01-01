package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Little soft toys made from any player's skin. */
public class Plushie {
    private static final Map<String, BufferedImage> SKINS = new ConcurrentHashMap<>();
    private static final Map<String, String> STATE = new ConcurrentHashMap<>();

    private static BufferedImage skin(String name) {
        BufferedImage have = SKINS.get(name);
        if (have != null || STATE.putIfAbsent(name, "Loading...") != null) return have;
        Thread.startVirtualThread(() -> {
            try {
                Path cache = Config.DIR.resolve("plushies").resolve(name + ".png");
                byte[] png;
                if (Files.exists(cache)) png = Files.readAllBytes(cache);
                else {
                    png = Textures.fetchSkin(name).png();
                    Files.createDirectories(cache.getParent());
                    Files.write(cache, png);
                }
                SKINS.put(name, ImageIO.read(new ByteArrayInputStream(png)));
            } catch (Exception e) {
                STATE.put(name, "Not found");
            }
        });
        return null;
    }

    public static String state(String name) { return SKINS.containsKey(name) ? "" : STATE.getOrDefault(name, "Loading..."); }

    private static final Map<String, java.util.List<int[]>> SHAPES = new ConcurrentHashMap<>();

    /** Adds one block of the plushie as horizontal strips of {x, y, width, colour}. */
    private static void part(java.util.List<int[]> out, BufferedImage s, int sx, int sy, int sw, int sh, int x, int y, int w, int h) {
        for (int j = 0; j < h; j++) {
            int[] run = null;
            for (int i = 0; i < w; i++) {
                int px = sx + i * sw / w, py = sy + j * sh / h;
                int argb = py < s.getHeight() ? s.getRGB(px, py) : 0;
                boolean corner = (i == 0 || i == w - 1) && (j == 0 || j == h - 1);
                if (corner || (argb >>> 24) < 128) { run = null; continue; }
                if (i == 0 || j == h - 1 || i == w - 1) argb = 0xFF000000 | Theme.mix(argb & 0xFFFFFF, 0, .22f);
                if (run != null && run[3] == argb) run[2]++;
                else out.add(run = new int[]{x + i, y + j, 1, argb});
            }
        }
    }

    private static java.util.List<int[]> shape(BufferedImage s) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        part(out, s, 4, 20, 4, 12, 6, 26, 6, 7);    // legs
        part(out, s, 4, 20, 4, 12, 12, 26, 6, 7);
        part(out, s, 44, 20, 4, 12, 2, 18, 5, 9);   // arms
        part(out, s, 44, 20, 4, 12, 17, 18, 5, 9);
        part(out, s, 20, 20, 8, 12, 6, 17, 12, 10); // body
        part(out, s, 8, 8, 8, 8, 3, 0, 18, 18);     // big head
        part(out, s, 40, 8, 8, 8, 3, 0, 18, 18);    // hat layer
        return out;
    }

    /** Draws a plushie about 24 wide and 34 tall, scaled. */
    public static void draw(GuiGraphicsExtractor g, String name, float x, float y, float scale) {
        BufferedImage s = skin(name);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.fill(5, 32, 19, 34, 0x50000000);
        if (s == null) g.fill(6, 6, 18, 30, 0x40FFFFFF);
        else for (int[] r : SHAPES.computeIfAbsent(name, n -> shape(s))) g.fill(r[0], r[1], r[0] + r[2], r[1] + 1, r[3]);
        g.pose().popMatrix();
    }

    public static void totem(String name) { Totem.steal(name); }
}
