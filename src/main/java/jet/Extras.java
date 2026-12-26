package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.*;

/** Crosshairs, mouse cursors, screen overlays and click sounds. */
public class Extras {
    public static volatile String status = "";
    public static final String[] CROSS = {"Vanilla", "Cross", "Dot", "Circle", "Square", "T shape", "Gap", "X", "Heart", "Chevron"};
    public static final String[] CURSORS = {"Off", "Arrow", "Dot", "Ring", "Jet"};
    public static final String[] OVERLAYS = {"Off", "Vignette", "Warm", "Cool", "Night", "Scanlines"};
    private static final Map<String, int[][]> CACHE = new HashMap<>();

    public static void sound(float pitch) {
        if (JetClient.CFG.sounds)
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), pitch, 0.4f));
    }

    /** Built-in names plus the PNG files in a folder. */
    public static List<String> choices(String[] builtIn, String folder) {
        List<String> out = new ArrayList<>(Arrays.asList(builtIn));
        try (var files = Files.list(Config.DIR.resolve(folder))) {
            files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".png")).sorted().forEach(out::add);
        } catch (Exception e) { e.printStackTrace(); }
        CACHE.clear();
        return out;
    }

    private static int[][] image(String folder, String name) {
        return CACHE.computeIfAbsent(folder + "/" + name, k -> {
            try {
                BufferedImage in = ImageIO.read(Config.DIR.resolve(folder).resolve(name).toFile());
                int max = Math.max(in.getWidth(), in.getHeight()), size = Math.min(32, max);
                int w = Math.max(1, in.getWidth() * size / max), h = Math.max(1, in.getHeight() * size / max);
                int[][] px = new int[h][w];
                for (int y = 0; y < h; y++)
                    for (int x = 0; x < w; x++) px[y][x] = in.getRGB(x * in.getWidth() / w, y * in.getHeight() / h);
                return px;
            } catch (Exception e) {
                status = "Could not load " + name;
                return new int[0][0];
            }
        });
    }

    private static boolean shape(String style, int x, int y) {
        int ax = Math.abs(x), ay = Math.abs(y);
        double d = Math.hypot(x, y);
        return switch (style) {
            case "Cross" -> (x == 0 && ay <= 5) || (y == 0 && ax <= 5);
            case "Dot" -> ax <= 1 && ay <= 1;
            case "Circle" -> d > 4 && d < 5.4 || d == 0;
            case "Square" -> Math.max(ax, ay) == 4 || (x == 0 && y == 0);
            case "T shape" -> (y == 0 && ax <= 5) || (x == 0 && y > 0 && y <= 5);
            case "Gap" -> (x == 0 && ay >= 3 && ay <= 6) || (y == 0 && ax >= 3 && ax <= 6);
            case "X" -> ax == ay && ax >= 2 && ax <= 5;
            case "Heart" -> Math.pow(x * x / 16.0 + y * y / 16.0 - 1, 3) - x * x / 16.0 * Math.pow(-y / 4.0, 3) <= 0;
            case "Chevron" -> y >= 0 && y <= 5 && ax == y;
            default -> false;
        };
    }

    public static void crosshair(GuiGraphicsExtractor g, int cx, int cy) {
        Config c = JetClient.CFG;
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(c.crossSize / 100f, c.crossSize / 100f);
        if (c.cross.endsWith(".png")) {
            int[][] px = image("crosshairs", c.cross);
            for (int y = 0; y < px.length; y++)
                for (int x = 0; x < px[y].length; x++)
                    if ((px[y][x] >>> 24) > 0) g.fill(x - px[y].length / 2, y - px.length / 2, x - px[y].length / 2 + 1, y - px.length / 2 + 1, px[y][x]);
        } else {
            int color = JetClient.color(c.crossColor);
            for (int y = -7; y <= 7; y++)
                for (int x = -7; x <= 7; x++)
                    if (shape(c.cross, x, y)) g.fill(x, y, x + 1, y + 1, color);
        }
        g.pose().popMatrix();
    }

    /** Copies the current crosshair as a text code. */
    public static void export() {
        String name = JetClient.CFG.cross;
        if (name.equals("Vanilla")) { status = "Pick a Jet or custom crosshair first"; return; }
        int[][] px;
        if (name.endsWith(".png")) px = image("crosshairs", name);
        else {
            px = new int[15][15];
            for (int y = 0; y < 15; y++)
                for (int x = 0; x < 15; x++) px[y][x] = shape(name, x - 7, y - 7) ? JetClient.color(JetClient.CFG.crossColor) : 0;
        }
        if (px.length == 0) return;
        ByteBuffer b = ByteBuffer.allocate(px.length * px[0].length * 4);
        for (int[] row : px) for (int p : row) b.putInt(p);
        Minecraft.getInstance().keyboardHandler.setClipboard(
                "JET1:" + px[0].length + ":" + px.length + ":" + Base64.getEncoder().encodeToString(b.array()));
        status = "Code copied";
    }

    /** Reads a code from the clipboard and saves it as a PNG. */
    public static void paste() {
        try {
            String[] p = Minecraft.getInstance().keyboardHandler.getClipboard().trim().split(":");
            int w = Integer.parseInt(p[1]), h = Integer.parseInt(p[2]);
            if (!p[0].equals("JET1") || w < 1 || h < 1 || w > 32 || h > 32) throw new IllegalArgumentException();
            ByteBuffer b = ByteBuffer.wrap(Base64.getDecoder().decode(p[3]));
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) img.setRGB(x, y, b.getInt());
            String name = "imported-" + System.currentTimeMillis() % 100000 + ".png";
            ImageIO.write(img, "png", Config.DIR.resolve("crosshairs").resolve(name).toFile());
            JetClient.CFG.cross = name;
            status = "Imported " + name;
        } catch (Exception e) {
            status = "Clipboard has no valid JET1 code";
        }
    }

    private static boolean hidden;

    private static void systemCursor(boolean hide) {
        if (hide == hidden) return;
        try {
            Class.forName("org.lwjgl.sdl.SDLMouse").getMethod(hide ? "SDL_HideCursor" : "SDL_ShowCursor").invoke(null);
        } catch (Exception e) { e.printStackTrace(); }
        hidden = hide;
    }

    public static void cursor(GuiGraphicsExtractor g, int x, int y) {
        Config c = JetClient.CFG;
        systemCursor(!c.cursor.equals("Off"));
        if (c.cursor.equals("Off")) return;
        int color = JetClient.color(c.cursorColor);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(c.cursorSize / 100f, c.cursorSize / 100f);
        if (c.cursor.endsWith(".png")) {
            int[][] px = image("cursors", c.cursor);
            for (int j = 0; j < px.length; j++)
                for (int i = 0; i < px[j].length; i++)
                    if ((px[j][i] >>> 24) > 0) g.fill(i, j, i + 1, j + 1, px[j][i]);
        } else if (c.cursor.equals("Arrow")) {
            for (int j = 0; j < 11; j++) {
                g.fill(0, j, j * 2 / 3 + 2, j + 1, 0xFF000000);
                if (j > 0 && j < 10) g.fill(1, j, j * 2 / 3 + 1, j + 1, color);
            }
        } else if (c.cursor.equals("Jet")) {
            for (int j = 1; j < 15; j++)
                for (int i = 0; i < 16; i++)
                    if (Fx.LOGO[j].charAt(15 - i) == '#') g.fill(i - 2, j - 2, i - 1, j - 1, color);
        } else {
            for (int j = -5; j <= 5; j++)
                for (int i = -5; i <= 5; i++) {
                    double d = Math.hypot(i, j);
                    if (c.cursor.equals("Dot") ? d < 3 : d > 3.5 && d < 5) g.fill(i, j, i + 1, j + 1, color);
                }
        }
        g.pose().popMatrix();
    }

    public static void overlay(GuiGraphicsExtractor g) {
        Config c = JetClient.CFG;
        int w = g.guiWidth(), h = g.guiHeight(), s = c.overlayStrength;
        switch (c.overlay) {
            case 1 -> {
                g.fillGradient(0, 0, w, h / 3, JetClient.argb(0, s), 0);
                g.fillGradient(0, h * 2 / 3, w, h, 0, JetClient.argb(0, s));
                for (int i = 0; i < 24; i++) {
                    int col = JetClient.argb(0, s * (24 - i) / 60);
                    g.fill(i * 3, 0, i * 3 + 3, h, col);
                    g.fill(w - i * 3 - 3, 0, w - i * 3, h, col);
                }
            }
            case 2 -> g.fill(0, 0, w, h, JetClient.argb(0xFF8A30, s / 4));
            case 3 -> g.fill(0, 0, w, h, JetClient.argb(0x3090FF, s / 4));
            case 4 -> g.fill(0, 0, w, h, JetClient.argb(0x050820, s * 2 / 3));
            case 5 -> { for (int y = 0; y < h; y += 3) g.fill(0, y, w, y + 1, JetClient.argb(0, s / 2)); }
            default -> {}
        }
    }
}
