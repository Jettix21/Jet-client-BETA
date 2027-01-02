package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import java.util.HashMap;
import java.util.Map;

/** A settings row: title, description and either a switch or a value. */
public class Card extends AbstractButton {
    private static final Map<String, Float> ANIM = new HashMap<>();
    private final String title, description, value;
    private final Boolean on;
    private final Runnable action;

    public Card(int x, int y, int w, String title, String description, Boolean on, String value, Runnable action) {
        super(x, y, w, 32, Component.literal(title));
        this.title = title;
        this.description = description;
        this.on = on;
        this.value = value;
        this.action = action;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        Extras.sound(1f);
        action.run();
    }

    private static float ease(String key, float target) {
        float now = ANIM.getOrDefault(key, target);
        now += (target - now) * 0.25f;
        ANIM.put(key, now);
        return now;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        var font = Minecraft.getInstance().font;
        int x = getX(), y = getY(), w = getWidth();
        float p = Math.max(0, Math.min(1, (System.currentTimeMillis() - JetMenu.shownAt - y / 2f) / 240f));
        g.pose().pushMatrix();
        g.pose().translate((1 - p) * (1 - p) * 40, 0);
        float hover = ease("h" + title, isHoveredOrFocused() ? 1 : 0);
        JetClient.glass(g, x, y, w, 32, (int) (0x14 + hover * 0x16) << 24 | 0xFFFFFF, (int) (0x18 + hover * 0x30) << 24 | 0xFFFFFF);
        g.text(font, JetClient.t(title), x + 9, y + 6, 0xFFFFFFFF, false);
        g.text(font, JetClient.t(description), x + 9, y + 19, 0xFF8A8F98, false);
        if (on != null) {
            float p = ease("s" + title, on ? 1 : 0);
            int sx = x + w - 34;
            JetClient.glass(g, sx, y + 10, 26, 12, p > 0.5f ? JetClient.accent() : 0xFF3A3D45, 0x40FFFFFF);
            int kx = sx + 2 + (int) (p * 14);
            JetClient.glass(g, kx, y + 11, 9, 10, 0xFFFFFFFF, 0xFFFFFFFF);
        } else {
            int vw = font.width(JetClient.t(value)) + 14;
            JetClient.glass(g, x + w - vw - 8, y + 8, vw, 16, 0x30FFFFFF, 0x40FFFFFF);
            g.text(font, JetClient.t(value), x + w - vw - 1, y + 12, 0xFFFFFFFF, false);
        }
        if (hover > 0.05f) {
            int half = (int) (11 * hover);
            g.fill(x + 2, y + 16 - half, x + 4, y + 16 + half, JetClient.accent());
        }
        g.pose().popMatrix();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
}
