package jet;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Watch, AirPods, key sounds, turn streaks and Christmas lights. */
public class Gadgets {
    private static final boolean[] DOWN = new boolean[7];
    private static float lastYaw, lastPitch, smear;
    private static boolean started;

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) ->
                ScreenKeyboardEvents.beforeKeyPress(screen).register((s, event) -> {
                    if (JetClient.CFG.keySounds && !(s instanceof PhoneScreen)) Sfx.key(event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_SPACE ? 5 : Math.floorMod(event.key(), 5));
                }));
    }

    public static void tick(Minecraft mc) {
        if (!started) {
            started = true;
            Sfx.music(JetClient.CFG.airpods);
        }
        PhoneScreen.cameraTick(mc);
        Tools.tick(mc);
        Flight.tick(mc);
        if (mc.player != null && mc.player.getHealth() <= 0)
            Hud.lastDeath = new int[]{(int) Math.floor(mc.player.getX()), (int) Math.floor(mc.player.getY()), (int) Math.floor(mc.player.getZ())};
        var o = mc.options;
        KeyMapping[] keys = {o.keyUp, o.keyLeft, o.keyDown, o.keyRight, o.keyJump};
        int[] sounds = {1, 0, 1, 2, 5}; // same key to sound mapping as the pack
        for (int i = 0; i < keys.length; i++) {
            boolean down = mc.gui.screen() == null && keys[i].isDown();
            if (down && !DOWN[i] && JetClient.CFG.keySounds) Sfx.key(sounds[i]);
            DOWN[i] = down;
        }
    }

    public static void hud(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        Config c = JetClient.CFG;
        int w = g.guiWidth(), h = g.guiHeight();
        if (c.motionBlur) {
            float yaw = mc.player.getYRot(), pitch = mc.player.getXRot();
            float moved = Math.abs(yaw - lastYaw) + Math.abs(pitch - lastPitch);
            lastYaw = yaw;
            lastPitch = pitch;
            smear = smear * 0.85f + Math.min(30, moved) * 0.15f;
            int alpha = (int) Math.min(90, smear * c.blurStrength / 8);
            if (alpha > 3)
                for (int i = 0; i < 40; i++) {
                    int y = i * 53 % h, len = w / 8 + i * 17 % (w / 6);
                    g.fill(0, y, len, y + 2, alpha << 24 | 0xDDE4F0);
                    g.fill(w - len, (y + 29) % h, w, (y + 29) % h + 2, alpha << 24 | 0xDDE4F0);
                }
        }
        if (c.watch) {
            int x = w / 2 - 134, y = h - 38;
            g.fill(x + 8, y - 5, x + 26, y + 37, 0xFF3A2A22);
            JetClient.glass(g, x, y, 34, 30, 0xFF08090C, 0xFFC9CCD4);
            g.centeredText(mc.font, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), x + 17, y + 11, JetClient.accent());
        }
        if (c.airpods) {
            for (int side : new int[]{0, 10}) {
                g.fill(w - 22 + side, h - 24, w - 16 + side, h - 18, 0xFFF4F4F4);
                g.fill(w - 20 + side, h - 18, w - 17 + side, h - 8, 0xFFF4F4F4);
            }
        }
    }

    public static void lights(GuiGraphicsExtractor g, int x, int y, int width) {
        int[] colors = {0xFFFF4D5E, 0xFF3BE36B, 0xFFFFD54F, 0xFF4FC3FF};
        long phase = System.currentTimeMillis() / 400;
        g.fill(x, y, x + width, y + 1, 0xFF1F6A38);
        for (int i = 0; i * 14 + 8 < width; i++) {
            int color = colors[i % 4];
            if ((i + phase) % 3 == 0) color = color & 0xFFFFFF | 0x70000000;
            g.fill(x + 5 + i * 14, y + 1, x + 8 + i * 14, y + 6, color);
            g.fill(x + 4 + i * 14, y + 2, x + 9 + i * 14, y + 5, color);
        }
    }

    public static void santaHat(GuiGraphicsExtractor g, int x, int y, int px) {
        for (int i = 0; i < 7; i++) g.fill(x + i * px, y + (6 - i) * px, x + (11 - i / 2) * px, y + (7 - i) * px, 0xFFD61F2C);
        g.fill(x - px, y + 7 * px, x + 12 * px, y + 9 * px, 0xFFFFFFFF);
        g.fill(x + 6 * px, y - px, x + 9 * px, y + 2 * px, 0xFFFFFFFF);
    }
}
