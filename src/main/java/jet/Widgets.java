package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import java.util.function.IntConsumer;

public class Widgets {
    /** A theme tile: name on top, its four colours underneath. */
    public static class ThemeTile extends AbstractButton {
        private final int index;
        private final Runnable action;

        public ThemeTile(int x, int y, int w, int h, int index, Runnable action) {
            super(x, y, w, h, Component.literal(Theme.get(index).name()));
            this.index = index;
            this.action = action;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            Extras.sound(1f);
            action.run();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            Theme t = Theme.get(index);
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean on = JetClient.CFG.themeIndex == index;
            int edge = on ? 0xFF000000 | t.accent() : isHoveredOrFocused() ? 0x70FFFFFF : 0x20FFFFFF;
            JetClient.round(g, x, y, w, h, 6, 0x28FFFFFF, edge);
            g.text(Minecraft.getInstance().font, JetClient.t(t.name()), x + 6, y + 5, on ? 0xFF000000 | t.accent() : 0xFFFFFFFF, false);
            int[] colors = {t.accent(), t.light(), t.deep(), t.base()};
            int each = (w - 8) / 4;
            for (int i = 0; i < 4; i++) g.fill(x + 4 + i * each, y + 19, x + 4 + (i + 1) * each, y + h - 4, 0xFF000000 | colors[i]);
            if (on) JetClient.round(g, x + w - 12, y + 6, 7, 7, 4, 0xFF000000 | t.accent(), 0xFFFFFFFF);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }

    /** A 15 by 15 grid you click to draw your own crosshair. */
    public static class Painter extends AbstractButton {
        public static final int CELL = 11;
        private final boolean[] cells;
        private final Runnable changed;
        private final java.util.function.Supplier<int[]> mouse;

        public Painter(int x, int y, boolean[] cells, java.util.function.Supplier<int[]> mouse, Runnable changed) {
            super(x, y, 15 * CELL, 15 * CELL, Component.literal("Draw crosshair"));
            this.cells = cells;
            this.mouse = mouse;
            this.changed = changed;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            int[] m = mouse.get();
            int i = (m[0] - getX()) / CELL, j = (m[1] - getY()) / CELL;
            if (i < 0 || i > 14 || j < 0 || j > 14) return;
            cells[j * 15 + i] = !cells[j * 15 + i];
            Extras.sound(1f);
            changed.run();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            for (int j = 0; j < 15; j++)
                for (int i = 0; i < 15; i++) {
                    int color = cells[j * 15 + i] ? JetClient.color(JetClient.CFG.crossColor) : i == 7 || j == 7 ? 0x38FFFFFF : 0x18FFFFFF;
                    JetClient.round(g, getX() + i * CELL, getY() + j * CELL, CELL - 1, CELL - 1, 2, color, 0);
                }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }

    /** A card with a draggable slider. The menu feeds it the mouse while it is held. */
    public static class Slider extends AbstractButton {
        private final String title, description;
        private final int min, max;
        private int value;
        private final IntConsumer set;
        private final java.util.function.Consumer<Slider> grab;

        public Slider(int x, int y, int w, String title, String description, int min, int max, int value,
                      IntConsumer set, java.util.function.Consumer<Slider> grab) {
            super(x, y, w, 32, Component.literal(title));
            this.title = title;
            this.description = description;
            this.min = min;
            this.max = max;
            this.value = value;
            this.set = set;
            this.grab = grab;
        }

        private int trackX() { return getX() + getWidth() * 55 / 100; }
        private int trackW() { return getWidth() - (trackX() - getX()) - 10; }

        public void drag(int mouseX) {
            float p = Math.max(0, Math.min(1, (mouseX - trackX()) / (float) trackW()));
            value = min + Math.round(p * (max - min));
            set.accept(value);
        }

        @Override
        public void onPress(InputWithModifiers input) { grab.accept(this); }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            var font = Minecraft.getInstance().font;
            int x = getX(), y = getY();
            JetClient.round(g, x, y, getWidth(), 32, 7, 0x18FFFFFF, 0x1CFFFFFF);
            g.text(font, JetClient.t(title), x + 9, y + 6, 0xFFFFFFFF, false);
            g.text(font, JetClient.t(description), x + 9, y + 19, 0xFF8A90A0, false);
            String shown = String.valueOf(value);
            g.text(font, JetClient.t(shown), trackX() - font.width(JetClient.t(shown)) - 8, y + 12, 0xFFD8DCE4, false);
            float p = (value - min) / (float) (max - min);
            JetClient.round(g, trackX(), y + 14, trackW(), 4, 2, 0x30FFFFFF, 0);
            JetClient.round(g, trackX(), y + 14, Math.max(4, (int) (trackW() * p)), 4, 2, JetClient.accent(), 0);
            JetClient.round(g, trackX() + (int) (trackW() * p) - 5, y + 11, 10, 10, 5, 0xFFFFFFFF, 0);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }
}
