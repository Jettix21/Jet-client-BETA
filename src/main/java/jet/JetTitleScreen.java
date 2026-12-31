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
                () -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options)),
                () -> minecraft.stop()};
        int style = JetClient.CFG.menuStyle;
        for (int i = 0; i < 5; i++) {
            if (style == 1) add(24, height / 2 - 50 + i * 24, 150, 20, names[i], actions[i]);
            else if (style == 2) add(width / 2 - 197 + i * 80, height - 56, 74, 22, names[i], actions[i]);
            else add(width / 2 - 90, height / 2 - 40 + i * 22, 180, 19, names[i], actions[i]);
        }
        add(6, height - 24, 104, 18, "Style: " + STYLES[style], () -> {
            JetClient.CFG.menuStyle = (JetClient.CFG.menuStyle + 1) % STYLES.length;
            JetClient.CFG.save();
            rebuildWidgets();
        });
        add(114, height - 24, 104, 18, "Weather: " + Fx.WEATHER[JetClient.CFG.weather], () -> {
            JetClient.CFG.weather = (JetClient.CFG.weather + 1) % Fx.WEATHER.length;
            JetClient.CFG.save();
            rebuildWidgets();
        });
        add(222, height - 24, 120, 18, "BG: " + JetClient.CFG.background.replaceAll("\\.(png|jpg)$", ""), () -> {
            JetClient.CFG.background = Backgrounds.next(JetClient.CFG.background);
            JetClient.CFG.save();
            rebuildWidgets();
        });
    }

    private void add(int x, int y, int w, int h, String label, Runnable r) {
        addRenderableWidget(new JetButton(x, y, w, h, label, false, false, r));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Backgrounds.draw(g, width, height);
        Fx.weather(g, 140);

        int style = JetClient.CFG.menuStyle;
        int tx = style == 1 ? 99 : width / 2;
        int ty = style == 2 ? height / 2 - 20 : height / 2 - (style == 1 ? 76 : 66);
        if (style == 1) g.fill(12, 0, 186, height - 30, 0x14FFFFFF);
        Fx.logo(g, tx - 18, ty - 44, 2);
        if (JetClient.CFG.christmas) {
            Gadgets.santaHat(g, tx - 26, ty - 58, 2);
            Gadgets.lights(g, 0, 0, width);
            g.fill(0, height - 3, width, height, 0xFFF2F6FA);
        }
        g.pose().pushMatrix();
        g.pose().translate(tx, ty);
        g.pose().scale(2, 2);
        g.centeredText(font, JetClient.t("JET CLIENT"), 0, 0, 0xFFFFFFFF);
        g.pose().popMatrix();
        g.fill(tx - 30, ty + 20, tx + 30, ty + 21, JetClient.accent());
        g.text(font, "v3.1", width - 26, height - 12, 0xFF70767E, false);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
