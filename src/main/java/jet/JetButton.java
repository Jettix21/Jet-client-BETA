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
    private final boolean selected;
    private final String[] icon;

    public JetButton(int x, int y, int w, int h, String label, boolean selected, String[] icon, Runnable action) {
        super(x, y, w, h, Component.literal(label));
        this.action = action;
        this.selected = selected;
        this.icon = icon;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        if (icon == null) Extras.sound(1.2f);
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
        boolean hot = isHoveredOrFocused() || selected;
        int text = hot ? JetClient.accent() : 0xFFD8DCD0;
        if (icon != null) { // sidebar row
            if (hot) JetClient.glass(g, x, y, w, h, 0x28FFFFFF, 0x20FFFFFF);
            if (selected) g.fill(x - 4, y + 2, x - 2, y + h - 2, JetClient.accent());
            for (int r = 0; r < icon.length; r++)
                for (int c = 0; c < icon[r].length(); c++)
                    if (icon[r].charAt(c) == '#') g.fill(x + 3 + c, y + 3 + r, x + 4 + c, y + 4 + r, text);
            g.text(font, JetClient.t(getMessage().getString()), x + 14, y + (h - 8) / 2, text, false);
        } else {
            JetClient.glass(g, x, y, w, h, hot ? JetClient.shadeOf(.5f, 0xC0) : 0x28FFFFFF, hot ? JetClient.accent() : 0x40FFFFFF);
            g.centeredText(font, JetClient.t(getMessage().getString()), x + w / 2, y + (h - 8) / 2, hot ? 0xFFFFFFFF : text);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
}
