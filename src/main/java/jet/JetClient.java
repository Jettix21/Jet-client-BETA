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
        Donut.init();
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
        Donut.tick(ticks);
        while (menuKey.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(CFG.welcome ? new WelcomeScreen() : new JetMenu(null));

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

    public static int accent() { return 0xFF000000 | Theme.current().accent(); }

    /** The theme colour darkened, for panels. */
    public static int shadeOf(float light, int alpha) {
        int a = accent();
        return alpha << 24 | (int) ((a >> 16 & 255) * light) << 16 | (int) ((a >> 8 & 255) * light) << 8 | (int) ((a & 255) * light);
    }

    public static int argb(int rgb, int percent) {
        return Math.max(0, Math.min(100, percent)) * 255 / 100 << 24 | rgb;
    }

    public static int hex(String s, int fallback) {
        String h = s.trim().replace("#", "");
        return h.matches("[0-9a-fA-F]{6}") ? Integer.parseInt(h, 16) : fallback;
    }

    /** Extra zoom in effect while the menu is drawing. */
    public static float uiScale = 1;

    public static void glass(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int edge) {
        round(g, x, y, w, h, Math.min(7, h / 2), fill, edge);
    }

    /** Anti-aliased rounded rectangle drawn at real screen resolution, so corners aren't blocky. */
    public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int fill, int edge) {
        float s = Math.max(1, (float) Minecraft.getInstance().getWindow().getGuiScale() * uiScale);
        int W = Math.round(w * s), H = Math.round(h * s), R = Math.max(0, Math.min((int) (radius * s), Math.min(W, H) / 2));
        int line = Math.max(1, Math.round(s / 2));
        boolean border = edge >>> 24 > 0;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1 / s, 1 / s);
        g.fill(0, R, W, H - R, fill);
        for (int row = 0; row < R; row++) {
            double dy = R - row - 0.5, inset = R - Math.sqrt(R * (double) R - dy * dy);
            int in = (int) Math.ceil(inset);
            int soft = (int) ((fill >>> 24) * (in - inset)) << 24 | fill & 0xFFFFFF;
            for (int yy : new int[]{row, H - 1 - row}) {
                g.fill(in, yy, W - in, yy + 1, fill);
                if (in > 0) {
                    g.fill(in - 1, yy, in, yy + 1, soft);
                    g.fill(W - in, yy, W - in + 1, yy + 1, soft);
                }
                if (border) {
                    double prev = R - Math.sqrt(Math.max(0, R * (double) R - (dy + 1) * (dy + 1)));
                    int span = Math.max(line, (int) Math.ceil(row == 0 ? R : prev - inset));
                    g.fill(in, yy, Math.min(W - in, in + span), yy + 1, edge);
                    g.fill(Math.max(in, W - in - span), yy, W - in, yy + 1, edge);
                }
            }
        }
        if (border) {
            g.fill(R, 0, W - R, line, edge);
            g.fill(R, H - line, W - R, H, edge);
            g.fill(0, R, line, H - R, edge);
            g.fill(W - line, R, W, H - R, edge);
        }
        g.pose().popMatrix();
    }

    private static void hud(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (CFG.weatherInGame && mc.gui.screen() == null) Fx.weather(g, 70);
        Gadgets.hud(g);
        if (!CFG.brb && !(mc.gui.screen() instanceof HudEditScreen)) { Hud.draw(g, false); Hud.alerts(g); }
        Stream.hud(g);
    }
}
