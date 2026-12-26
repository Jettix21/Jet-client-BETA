package jet;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Falling snow, rain or leaves, and the Jet logo. */
public class Fx {
    public static final String[] WEATHER = {"Off", "Snow", "Rain", "Leaves"};
    private static final int[] LEAF = {0xFFD9822B, 0xFFB84A2A, 0xFFE0B03A, 0xFF7FA83A};
    private static final String[] LOGO = {
            "................", "..........####..", "........######..", "......#######...",
            "....########....", "..#########.....", ".##########.....", "....######......",
            "......####..#...", ".......###.##...", ".......######...", "........####....",
            "........###.....", ".........#......", "................", "................"};

    public static void logo(GuiGraphicsExtractor g, int x, int y, int px) {
        JetClient.glass(g, x, y, 16 * px + 4, 16 * px + 4, JetClient.accent(), JetClient.accent());
        for (int r = 0; r < 16; r++)
            for (int c = 0; c < 16; c++)
                if (LOGO[r].charAt(c) == '#')
                    g.fill(x + 2 + c * px, y + 3 + r * px, x + 2 + (c + 1) * px, y + 3 + (r + 1) * px, 0xFF0B0C0E);
    }

    public static void weather(GuiGraphicsExtractor g, int amount) {
        int type = JetClient.CFG.weather;
        if (type == 0) return;
        int w = g.guiWidth(), h = g.guiHeight() + 12;
        double t = System.currentTimeMillis() % 3_600_000L / 1000.0;
        for (int i = 0; i < amount; i++) {
            int speed = type == 2 ? 260 + i * 7 % 90 : 18 + i * 13 % 30;
            int y = (int) ((t * speed + i * 97) % h) - 6;
            double sway = type == 2 ? 0 : Math.sin(t * 1.4 + i) * (type == 3 ? 14 : 6);
            int x = Math.floorMod((int) (i * 149 + sway + (type == 3 ? t * 9 : 0)), w);
            if (type == 1) {
                int s = 1 + i % 3 / 2;
                g.fill(x, y, x + s, y + s, 0xC0FFFFFF);
            } else if (type == 2) {
                g.fill(x, y, x + 1, y + 7, 0x808FC4FF);
            } else {
                boolean flip = ((int) (t * 3) + i) % 2 == 0;
                g.fill(x, y, x + (flip ? 4 : 2), y + (flip ? 2 : 4), LEAF[i % 4]);
                g.fill(x + 1, y + 1, x + 3, y + 3, LEAF[i % 4]);
            }
        }
    }
}
