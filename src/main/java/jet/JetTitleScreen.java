package jet;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

public class JetTitleScreen extends Screen {
    private static final String[] STYLES = {"Center", "Side panel", "Bottom bar"};

    public JetTitleScreen() { super(Component.literal("Jet Client")); }

    @Override
    protected void init() {
        String[] names = {"Singleplayer", "Multiplayer", "Jet Menu", "Options", "Quit"};
        Runnable[] actions = {
                () -> minecraft.gui.setScreen(new SelectWorldScreen(this)),
                () -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this)),
                () -> minecraft.gui.setScreen(new JetMenu(this)),
                () -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options, false)),
                () -> minecraft.stop()};
        int style = JetClient.CFG.menuStyle;
        for (int i = 0; i < 5; i++) {
            if (style == 1) add(24, height / 2 - 50 + i * 24, 150, 20, names[i], actions[i]);
            else if (style == 2) add(width / 2 - 197 + i * 80, height - 56, 74, 22, names[i], actions[i]);
            else add(width / 2 - 90, height / 2 - 40 + i * 22, 180, 19, names[i], actions[i]);
        }
        add(6, height - 24, 120, 18, "Style: " + STYLES[style], () -> {
            JetClient.CFG.menuStyle = (JetClient.CFG.menuStyle + 1) % STYLES.length;
            JetClient.CFG.save();
            rebuildWidgets();
        });
    }

    private void add(int x, int y, int w, int h, String label, Runnable r) {
        addRenderableWidget(new JetButton(x, y, w, h, label, false, null, r));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fillGradient(0, 0, width, height, 0xFF16181C, 0xFF000000);
        g.fillGradient(0, 0, width, height / 2, 0x22FFFFFF, 0x02FFFFFF); // gloss
        int sweep = (int) (System.currentTimeMillis() / 8 % (width + 500)) - 250;
        for (int y = 0; y < height; y += 2) g.fill(sweep - y / 2, y, sweep - y / 2 + 60, y + 2, 0x0CFFFFFF);
        g.fillGradient(0, height * 2 / 3, width, height, 0x00000000, JetClient.shadeOf(.35f, 0x60));

        int style = JetClient.CFG.menuStyle;
        int tx = style == 1 ? 99 : width / 2;
        int ty = style == 2 ? height / 2 - 30 : height / 2 - (style == 1 ? 90 : 80);
        if (style == 1) JetClient.glass(g, 12, 8, 174, height - 40, 0x20FFFFFF, 0x50FFFFFF);
        if (style == 0) JetClient.glass(g, width / 2 - 104, height / 2 - 100, 208, 176, 0x18FFFFFF, 0x50FFFFFF);
        if (style == 2) JetClient.glass(g, width / 2 - 204, height - 64, 408, 38, 0x20FFFFFF, 0x50FFFFFF);
        g.pose().pushMatrix();
        g.pose().translate(tx, ty);
        g.pose().scale(3, 3);
        g.centeredText(font, "JET", 0, 0, JetClient.accent());
        g.pose().popMatrix();
        g.centeredText(font, "C L I E N T", tx, ty + 28, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
