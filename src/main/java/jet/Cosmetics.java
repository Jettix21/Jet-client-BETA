package jet;

import net.minecraft.client.Minecraft;
import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;

/** Paints accessories and clothes onto the skin's outer layer. */
public class Cosmetics {
    public static final String[] ALL = {"Headphones", "Glasses", "Crown", "Cap", "Earrings", "Necklace", "Scarf",
            "Hoodie", "Jacket", "Tie", "Watch", "Gloves", "Pants", "Shoes"};
    private static boolean fetching;

    private static void rect(Graphics2D g, int x, int y, int w, int h, int rgb) {
        g.setColor(new java.awt.Color(rgb));
        g.fillRect(x, y, w, h);
    }

    /** Returns PNG bytes of the skin with cosmetics, or null if the base skin isn't ready. */
    public static byte[] compose() {
        Config c = JetClient.CFG;
        try {
            Path base = c.skin.isEmpty() ? Config.DIR.resolve("own.png") : Config.DIR.resolve("skins").resolve(c.skin);
            if (!Files.exists(base)) { fetchOwn(); return null; }
            BufferedImage src = ImageIO.read(base.toFile());
            if (src.getHeight() != 64) { Textures.status = "Cosmetics need a 64x64 skin"; return null; }
            BufferedImage out = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.drawImage(src, 0, 0, null);
            int col = JetClient.color(c.cosmeticColor) & 0xFFFFFF, dark = (col >> 1) & 0x7F7F7F, gold = 0xFFC933;
            var on = c.cosmetics;
            if (on.contains("Pants")) for (int y : new int[]{36, 52}) rect(g, 0, y, 16, 9, 0x2B3550);
            if (on.contains("Shoes")) for (int y : new int[]{36, 52}) { rect(g, 0, y + 9, 16, 3, col); rect(g, 0, y + 11, 16, 1, 0xF0F0F0); }
            if (on.contains("Hoodie") || on.contains("Jacket")) {
                rect(g, 16, 36, 24, 12, col);
                rect(g, 40, 36, 16, 9, col);
                rect(g, 48, 52, 16, 9, col);
                if (on.contains("Jacket")) rect(g, 23, 36, 2, 12, 0x16161A);
                if (on.contains("Hoodie")) { rect(g, 22, 43, 4, 3, dark); rect(g, 56, 8, 8, 8, dark); rect(g, 22, 36, 1, 4, 0xFFFFFF); rect(g, 25, 36, 1, 4, 0xFFFFFF); }
            }
            if (on.contains("Tie")) { rect(g, 23, 36, 2, 2, 0xB81E28); rect(g, 23, 38, 2, 7, 0xE0303C); }
            if (on.contains("Scarf")) { rect(g, 16, 36, 24, 2, 0xE0303C); rect(g, 21, 38, 2, 5, 0xE0303C); }
            if (on.contains("Necklace")) { rect(g, 21, 37, 1, 2, gold); rect(g, 26, 37, 1, 2, gold); rect(g, 22, 39, 4, 1, gold); rect(g, 23, 40, 2, 2, 0x4FC3FF); }
            if (on.contains("Gloves")) { rect(g, 40, 45, 16, 3, 0x16161A); rect(g, 48, 61, 16, 3, 0x16161A); }
            if (on.contains("Watch")) { rect(g, 48, 59, 16, 1, 0x16161A); rect(g, 53, 58, 2, 3, gold); }
            if (on.contains("Cap")) { rect(g, 40, 0, 8, 8, col); rect(g, 32, 8, 32, 2, col); rect(g, 40, 10, 8, 1, dark); }
            if (on.contains("Crown")) { rect(g, 32, 9, 32, 1, gold); for (int x = 32; x < 64; x += 2) rect(g, x, 8, 1, 1, gold); rect(g, 43, 9, 2, 1, 0x4FC3FF); }
            if (on.contains("Glasses")) { rect(g, 40, 12, 8, 1, 0x101014); rect(g, 41, 12, 2, 2, 0x101014); rect(g, 45, 12, 2, 2, 0x101014); }
            if (on.contains("Earrings")) { rect(g, 35, 14, 1, 2, gold); rect(g, 52, 14, 1, 2, gold); }
            if (on.contains("Headphones")) {
                rect(g, 40, 3, 8, 2, 0x16161A);
                rect(g, 35, 8, 2, 3, 0x16161A);
                rect(g, 51, 8, 2, 3, 0x16161A);
                for (int x : new int[]{34, 50}) { rect(g, x, 11, 4, 4, 0x16161A); rect(g, x + 1, 12, 2, 2, col); }
            }
            g.dispose();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(out, "png", bytes);
            return bytes.toByteArray();
        } catch (Exception e) {
            Textures.status = "Could not add cosmetics";
            return null;
        }
    }

    private static void fetchOwn() {
        if (fetching) return;
        fetching = true;
        String name = Minecraft.getInstance().getUser().getName();
        Textures.status = "Getting your skin...";
        Thread.startVirtualThread(() -> {
            try {
                Textures.Skin found = Textures.fetchSkin(name);
                Files.write(Config.DIR.resolve("own.png"), found.png());
                Minecraft.getInstance().execute(() -> {
                    JetClient.CFG.ownSlim = found.slim();
                    JetClient.CFG.save();
                    Textures.status = "Cosmetics applied";
                    Textures.loadSaved();
                    fetching = false;
                });
            } catch (Exception e) {
                Textures.status = "Couldn't get your skin: pick one in Skins";
                fetching = false;
            }
        });
    }
}
