package jet;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Backgrounds {
    public static final String[] BUILT_IN = {"Glossy black", "Christmas night", "Aurora", "Sunset"};
    private static final Identifier ID = Identifier.fromNamespaceAndPath("jetclient", "background");
    private static String loaded = "";
    private static boolean ok;

    public static String next(String current) {
        List<String> all = new ArrayList<>(Arrays.asList(BUILT_IN));
        try (var files = Files.list(Config.DIR.resolve("backgrounds"))) {
            files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".png") || n.endsWith(".jpg")).sorted().forEach(all::add);
        } catch (Exception e) { e.printStackTrace(); }
        loaded = "";
        return all.get((all.indexOf(current) + 1) % all.size());
    }

    private static boolean load(String name) {
        if (!name.equals(loaded)) {
            loaded = name;
            try {
                ByteArrayOutputStream png = new ByteArrayOutputStream();
                ImageIO.write(ImageIO.read(Config.DIR.resolve("backgrounds").resolve(name).toFile()), "png", png);
                NativeImage img = NativeImage.read(new ByteArrayInputStream(png.toByteArray()));
                Minecraft.getInstance().getTextureManager().register(ID, new DynamicTexture(() -> "jet background", img));
                ok = true;
            } catch (Exception e) {
                ok = false;
                e.printStackTrace();
            }
        }
        return ok;
    }

    public static void draw(GuiGraphicsExtractor g, int w, int h) {
        String name = JetClient.CFG.background;
        double t = System.currentTimeMillis() % 600000 / 1000.0;
        if ((name.endsWith(".png") || name.endsWith(".jpg")) && load(name)) {
            g.blit(RenderPipelines.GUI_TEXTURED, ID, 0, 0, 0f, 0f, w, h, w, h);
            g.fill(0, 0, w, h, 0x40000000);
            return;
        }
        switch (name) {
            case "Christmas night" -> {
                g.fillGradient(0, 0, w, h, 0xFF081a3a, 0xFF123050);
                for (int i = 0; i < 12; i++) { // trees
                    int x = i * w / 11, size = 26 + i * 17 % 30;
                    for (int r = 0; r < size; r += 2) g.fill(x - r / 3, h - size + r - 8, x + r / 3, h - size + r - 6, 0xFF0d3b24);
                }
                g.fill(0, h - 10, w, h, 0xFFe8f0fa);
            }
            case "Aurora" -> {
                g.fillGradient(0, 0, w, h, 0xFF030714, 0xFF0a1420);
                for (int x = 0; x < w; x += 4) {
                    int y = (int) (h * 0.25 + Math.sin(x * 0.02 + t) * 25 + Math.sin(x * 0.051 - t * 0.7) * 12);
                    g.fillGradient(x, y, x + 4, y + h / 3, 0x6030ffa0, 0x003060ff);
                }
            }
            case "Sunset" -> {
                g.fillGradient(0, 0, w, h / 2, 0xFF2a1650, 0xFFc0466a);
                g.fillGradient(0, h / 2, w, h, 0xFFc0466a, 0xFFffa24a);
                for (int x = 0; x < w; x += 12) {
                    int top = h - 34 - (int) (Math.abs(Math.sin(x * 0.013)) * 40);
                    g.fill(x, top / 4 * 4, x + 12, h, 0xFF1a0c22);
                }
            }
            default -> {
                g.fillGradient(0, 0, w, h, 0xFF121418, 0xFF000000);
                g.fillGradient(0, 0, w, h / 2, 0x18FFFFFF, 0x01FFFFFF);
                g.fillGradient(0, h * 2 / 3, w, h, 0x00000000, JetClient.shadeOf(.3f, 0x50));
            }
        }
    }
}
