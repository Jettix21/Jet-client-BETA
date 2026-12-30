package jet;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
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
        Gadgets.init();
        Stream.init();
        Pvp.init();
        ClientTickEvents.END_CLIENT_TICK.register(JetClient::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("jetclient", "hud"), (g, delta) -> hud(g));
        HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, old -> (g, delta) -> Sidebar.draw(g));
    }

    private static void tick(Minecraft mc) {
        if (mc.gui.screen() instanceof TitleScreen) mc.gui.setScreen(new JetTitleScreen());
        Gadgets.tick(mc);
        if (CFG.sprint && mc.player != null && mc.gui.screen() == null && mc.options.keyUp.isDown()) mc.options.keySprint.setDown(true);
        Pvp.tick(mc);
        if (mc.level == null) Money.reset();
        if (ticks == 0) {
            Textures.loadSaved();
            Packs.apply("JetFont", false);
            Stream.connect();
        }
        ticks++;
        Stream.tick(ticks);
        if (ticks % 100 == 0 && mc.level != null) Donut.fetch();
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

    /** Client text in Jet's own font. The rest of the game keeps the Minecraft font. */
    public static Component t(String s) {
        return Component.literal(s).withStyle(style -> style.withFont(new FontDescription.Resource(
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

    private static void hud(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (CFG.weatherInGame && mc.gui.screen() == null) Fx.weather(g, 70);
        Gadgets.hud(g);
        if (!CFG.brb && !(mc.gui.screen() instanceof HudEditScreen)) Hud.draw(g, false);
        Stream.hud(g);
    }
}
