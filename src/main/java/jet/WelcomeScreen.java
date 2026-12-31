package jet;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** "Hi, name" loading animation shown before the menu. */
public class WelcomeScreen extends Screen {
    private final long start = System.currentTimeMillis();

    public WelcomeScreen() { super(Component.literal("Jet Client")); }

    private static float ease(float p) {
        p = Math.max(0, Math.min(1, p));
        return 1 - (1 - p) * (1 - p) * (1 - p);
    }

    private void big(GuiGraphicsExtractor g, String s, float y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, y);
        g.pose().scale(scale, scale);
        g.centeredText(font, JetClient.t(s), 0, 0, color);
        g.pose().popMatrix();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long t = System.currentTimeMillis() - start;
        float in = ease(t / 350f);
        int cy = height / 2;
        g.fill(0, 0, width, height, (int) (in * 0xD8) << 24 | 0x06070A);
        for (int i = 0; i < 12; i++) { // orbiting dots
            double a = t / 260.0 + i * Math.PI / 6;
            int r = (int) (44 * in);
            JetClient.round(g, width / 2 + (int) (Math.cos(a) * r) - 2, cy - 34 + (int) (Math.sin(a) * r) - 2, 4, 4, 2,
                    (i * 20 + 20) << 24 | JetClient.accent() & 0xFFFFFF, 0);
        }
        Fx.logo(g, width / 2 - 18, cy - 52 + (int) ((1 - in) * 20), 2);
        float text = ease((t - 200) / 400f);
        if (text > 0.05f) {
            int alpha = (int) (text * 255) << 24;
            big(g, "Hi, " + minecraft.getUser().getName(), cy + 22 + (1 - text) * 10, 2, alpha | 0xFFFFFF);
            big(g, "Welcome to Jet Client", cy + 46, 1, alpha | 0x9AA0A8);
        }
        JetClient.round(g, width / 2 - 70, cy + 66, 140, 4, 2, 0x30FFFFFF, 0);
        JetClient.round(g, width / 2 - 70, cy + 66, Math.max(4, (int) (140 * ease(t / 1300f))), 4, 2, JetClient.accent(), 0);
    }

    @Override
    public void tick() {
        if (System.currentTimeMillis() - start > 1450) minecraft.gui.setScreen(new JetMenu(null));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        minecraft.gui.setScreen(new JetMenu(null));
        return true;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
