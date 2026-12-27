package jet;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class JetClient implements ClientModInitializer {
    public static Config CFG;
    public static boolean looking;
    public static float lookYaw, lookPitch;
    private static CameraType previous;
    private static KeyMapping menuKey;
    static KeyMapping lookKey;
    private static boolean toggled;
    private static int ticks;
    public static final int[] COLORS = {0xFFFFFFFF, 0xFF4FC3FF, 0xFFB388FF, 0xFFFF5C7A, 0xFF5CFF9D, 0xFFFFD54F, 0};
    public static final String[] COLOR_NAMES = {"White", "Blue", "Purple", "Red", "Green", "Gold", "Rainbow"};

    @Override
    public void onInitializeClient() {
        CFG = Config.load();
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.jetclient.menu",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT, KeyMapping.Category.MISC));
        lookKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.jetclient.freelook",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_LALT, KeyMapping.Category.MISC));
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, old -> (g, delta) -> {
            if (CFG.cross.equals("Vanilla")) old.extractRenderState(g, delta);
            else if (Minecraft.getInstance().options.getCameraType() == CameraType.FIRST_PERSON)
                Extras.crosshair(g, g.guiWidth() / 2, g.guiHeight() / 2);
        });
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) ->
                ScreenEvents.afterExtract(screen).register((s, g, mouseX, mouseY, delta) -> Extras.cursor(g, mouseX, mouseY)));
        Gadgets.init();
        Pvp.init();
        ClientTickEvents.END_CLIENT_TICK.register(JetClient::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("jetclient", "hud"), (g, delta) -> hud(g));
        HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, old -> (g, delta) -> Sidebar.draw(g));
    }

    private static void tick(Minecraft mc) {
        if (mc.gui.screen() instanceof TitleScreen) mc.gui.setScreen(new JetTitleScreen());
        Gadgets.tick(mc);
        Pvp.tick(mc);
        if (mc.level == null) Money.reset();
        if (ticks == 0) {
            Textures.loadSaved();
            Online.youtube();
        }
        ticks++;
        if (ticks % 1200 == 0) Online.youtube();
        if (ticks % 100 == 0) Online.nowPlaying();
        while (menuKey.consumeClick()) mc.gui.setScreen(new JetMenu(null));

        while (lookKey.consumeClick()) if (mc.gui.screen() == null) toggled = !toggled;
        if (!CFG.lookToggle || !CFG.freelook) toggled = false;
        boolean want = CFG.freelook && (CFG.lookToggle ? toggled : lookKey.isDown()) && mc.player != null && mc.gui.screen() == null;
        if (want && !looking) {
            previous = mc.options.getCameraType();
            lookYaw = mc.player.getYRot();
            lookPitch = mc.player.getXRot();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (!want && looking) {
            mc.options.setCameraType(previous);
        }
        looking = want;
    }

    public static int color(int index) {
        if (index != 6) return COLORS[index];
        float hue = (System.currentTimeMillis() % 4000) / 4000f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.7f, 1f);
    }

    /** Text in the chosen font, when the font is set to client only. */
    public static Component t(String s) {
        var text = Component.literal(s);
        if (CFG.font.equals("Minecraft") || CFG.fontWholeGame) return text;
        return text.withStyle(style -> style.withFont(new FontDescription.Resource(
                Identifier.fromNamespaceAndPath("jetclient", "jet"))));
    }

    public static int accent() { return CFG.christmas ? 0xFFFF4D5E : 0xFF000000 | hex(CFG.theme, 0xB6FF1A); }

    /** The theme colour darkened, for panels. */
    public static int shadeOf(float light, int alpha) {
        int a = CFG.christmas ? 0xFF2FBF5A : accent(); // green panels at Christmas
        return alpha << 24 | (int) ((a >> 16 & 255) * light) << 16 | (int) ((a >> 8 & 255) * light) << 8 | (int) ((a & 255) * light);
    }

    public static int argb(int rgb, int percent) {
        return Math.max(0, Math.min(100, percent)) * 255 / 100 << 24 | rgb;
    }

    public static int hex(String s, int fallback) {
        String h = s.trim().replace("#", "");
        return h.matches("[0-9a-fA-F]{6}") ? Integer.parseInt(h, 16) : fallback;
    }

    /** Rounded, glossy rectangle. */
    public static void glass(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int edge) {
        int[] in = {3, 2, 1};
        for (int i = 0; i < 3; i++) {
            g.fill(x + in[i], y + i, x + w - in[i], y + i + 1, edge);
            g.fill(x + in[i], y + h - 1 - i, x + w - in[i], y + h - i, fill);
        }
        g.fill(x, y + 3, x + w, y + h - 3, fill);
        g.fill(x, y + 3, x + 1, y + h - 3, edge);
        g.fill(x + w - 1, y + 3, x + w, y + h - 3, edge);
        g.fillGradient(x + 2, y + 2, x + w - 2, y + h / 2, 0x20FFFFFF, 0x04FFFFFF);
    }

    private static void start(GuiGraphicsExtractor g, float x, float y, int size) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / 100f, size / 100f);
    }

    private static int box(GuiGraphicsExtractor g, int y, String s, int size) {
        var font = Minecraft.getInstance().font;
        start(g, 4, y, size);
        g.fill(0, 0, font.width(t(s)) + 10, 13, argb(0, CFG.hudOpacity));
        g.fill(0, 0, 2, 13, accent());
        g.text(font, t(s), 6, 3, 0xFFFFFFFF, true);
        g.pose().popMatrix();
        return y + 15 * size / 100 + 1;
    }

    private static void key(GuiGraphicsExtractor g, int x, int y, int w, String label, boolean down) {
        g.fill(x, y, x + w, y + 20, down ? accent() : argb(0, CFG.keyAlpha));
        g.fill(x, y, x + w, y + 1, argb(0xFFFFFF, CFG.keyAlpha / 2));
        g.centeredText(Minecraft.getInstance().font, t(label), x + w / 2, y + 6, down ? 0xFF000000 : 0xFFFFFFFF);
    }

    private static void hud(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int w = g.guiWidth(), h = g.guiHeight();
        Extras.overlay(g);
        Gadgets.hud(g);
        int y = 4;
        if (CFG.weatherInGame && mc.gui.screen() == null) Fx.weather(g, 70);
        if (CFG.fps) y = box(g, y, "FPS " + mc.getFps(), CFG.fpsSize);
        if (CFG.saturation) y = box(g, y, String.format("Food %d  Sat %.1f", mc.player.getFoodData().getFoodLevel(),
                mc.player.getFoodData().getSaturationLevel()), CFG.infoSize);
        if (CFG.showSubs) y = box(g, y, "Subs " + Online.subs, CFG.infoSize);
        if (CFG.showSong && !CFG.spotifyRefresh.isEmpty()) y = box(g, y, "\u266B " + Online.song, CFG.infoSize);
        if (CFG.armor) {
            start(g, 4, y, CFG.armorSize);
            int ay = 0;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack s = mc.player.getItemBySlot(slot);
                if (s.isEmpty()) continue;
                g.item(s, 0, ay);
                if (s.isDamageableItem()) g.text(mc.font, String.valueOf(s.getMaxDamage() - s.getDamageValue()), 19, ay + 5, 0xFFFFFFFF, true);
                ay += 18;
            }
            g.pose().popMatrix();
        }
        if (CFG.showText) {
            start(g, w / 2f, 4, CFG.textSize);
            g.centeredText(mc.font, CFG.text, 0, 0, color(CFG.textColor));
            g.pose().popMatrix();
        }
        if (CFG.keys) {
            float scale = CFG.keySize / 100f;
            float x = CFG.keyCorner % 2 == 0 ? w - 70 * scale : 4;
            float ky = CFG.keyCorner < 2 ? h - 92 * scale : 40;
            var o = mc.options;
            start(g, x, ky, CFG.keySize);
            key(g, 22, 0, 20, "W", o.keyUp.isDown());
            key(g, 0, 22, 20, "A", o.keyLeft.isDown());
            key(g, 22, 22, 20, "S", o.keyDown.isDown());
            key(g, 44, 22, 20, "D", o.keyRight.isDown());
            key(g, 0, 44, 31, "LMB", o.keyAttack.isDown());
            key(g, 33, 44, 31, "RMB", o.keyUse.isDown());
            key(g, 0, 66, 64, "SPACE", o.keyJump.isDown());
            g.pose().popMatrix();
        }
    }
}
