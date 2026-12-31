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

    /** Stretches a part of the skin over a rounded-off block of the plushie. */
    private static void part(GuiGraphicsExtractor g, BufferedImage s, int sx, int sy, int sw, int sh, float x, float y, int w, int h) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        for (int j = 0; j < h; j++)
            for (int i = 0; i < w; i++) {
                if ((i == 0 || i == w - 1) && (j == 0 || j == h - 1)) continue; // soft corners
                int px = sx + i * sw / w, py = sy + j * sh / h;
                int argb = py < s.getHeight() ? s.getRGB(px, py) : 0;
                if ((argb >>> 24) < 128) continue;
                if (i == 0 || j == h - 1 || i == w - 1) argb = 0xFF000000 | Theme.mix(argb & 0xFFFFFF, 0, .22f); // shading
                g.fill(i, j, i + 1, j + 1, argb);
            }
        g.pose().popMatrix();
    }

    /** Draws a plushie about 24 wide and 34 tall, scaled. */
    public static void draw(GuiGraphicsExtractor g, String name, float x, float y, float scale) {
        BufferedImage s = skin(name);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        JetClient.round(g, 3, 31, 18, 4, 2, 0x50000000, 0);
        if (s == null) JetClient.round(g, 4, 4, 16, 26, 7, 0x40FFFFFF, 0);
        else {
            part(g, s, 4, 20, 4, 12, 6, 26, 6, 7);      // legs
            part(g, s, 4, 20, 4, 12, 12, 26, 6, 7);
            part(g, s, 44, 20, 4, 12, 2, 18, 5, 9);     // arms
            part(g, s, 44, 20, 4, 12, 17, 18, 5, 9);
            part(g, s, 20, 20, 8, 12, 6, 17, 12, 10);   // body
            part(g, s, 8, 8, 8, 8, 3, 0, 18, 18);       // big head
            part(g, s, 40, 8, 8, 8, 3, 0, 18, 18);      // hat layer
        }
        g.pose().popMatrix();
    }

    public static void totem(String name) { Totem.steal(name); }
}
