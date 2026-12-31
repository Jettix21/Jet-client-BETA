package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;

public class JetButton extends AbstractButton {
    private final Runnable action;
    private final boolean selected, sidebar;
    private String[] icon;
    private int dot;
    private float glow;
    private long last = System.currentTimeMillis();

    public JetButton(int x, int y, int w, int h, String label, boolean selected, boolean sidebar, Runnable action) {
        super(x, y, w, h, Component.literal(label));
        this.action = action;
        this.selected = selected;
        this.sidebar = sidebar;
        if (selected) glow = 1;
    }

    public JetButton withDot(int color) {
        dot = color;
        return this;
    }

    public JetButton withIcon(String[] rows) {
        icon = rows;
        return this;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        Extras.sound(1f);
        action.run();
    }

    @Override
    public void playDownSound(SoundManager sounds) {
        if (!JetClient.CFG.sounds) super.playDownSound(sounds);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        var font = Minecraft.getInstance().font;
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        long now = System.currentTimeMillis();
        float target = isHoveredOrFocused() || selected ? 1 : 0;
        glow += (target - glow) * Math.min(1f, (now - last) / 90f); // smooth hover animation
        last = now;
        Component label = JetClient.t(getMessage().getString());
        int text = glow > 0.5f ? 0xFFFFFFFF : 0xFFC8CCC0;
        JetClient.glass(g, x, y, w, h, (int) (0x18 + glow * 0x40) << 24 | 0xFFFFFF, (int) (0x20 + glow * 0xA0) << 24 | JetClient.accent() & 0xFFFFFF);
        int bar = (int) ((w - 8) * glow);
        g.fill(x + w / 2 - bar / 2, y + h - 2, x + w / 2 + bar / 2, y + h - 1, JetClient.accent());
        if (sidebar) {
            int color = selected ? JetClient.accent() : text, ix = x + 5 + (int) (glow * 2);
            if (icon != null)
                for (int r = 0; r < icon.length; r++)
                    for (int c = 0; c < icon[r].length(); c++)
                        if (icon[r].charAt(c) == '#') g.fill(ix + c, y + 5 + r, ix + c + 1, y + 6 + r, color);
            g.text(font, label, ix + 12, y + (h - 8) / 2, color, false);
        }
        else if (dot != 0) {
            JetClient.round(g, x + 8, y + h / 2 - 6, 12, 12, 6, dot, 0);
            g.text(font, label, x + 28, y + (h - 8) / 2, text, false);
        } else g.centeredText(font, label, x + w / 2, y + (h - 8) / 2, text);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
}
