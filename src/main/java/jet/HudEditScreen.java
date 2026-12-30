package jet;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag HUD elements where you want them. */
public class HudEditScreen extends Screen {
    private final Screen parent;
    private String held;
    private boolean grab;
    private int offX, offY, mx, my;

    public HudEditScreen(Screen parent) {
        super(Component.literal("Move HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(new JetButton(width / 2 - 92, height / 2, 90, 18, "Done", false, false, this::onClose));
        addRenderableWidget(new JetButton(width / 2 + 2, height / 2, 90, 18, "Reset", false, false, () -> JetClient.CFG.positions.clear()));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        mx = mouseX;
        my = mouseY;
        if (held != null)
            JetClient.CFG.positions.put(held, new int[]{(mouseX - offX) * 1000 / width, (mouseY - offY) * 1000 / height});
        if (minecraft.player != null) {
            Hud.draw(g, true);
            for (String id : Hud.IDS) {
                int[] b = Hud.BOUNDS.get(id);
                if (b != null) g.outline(b[0] - 1, b[1] - 1, b[2] + 2, b[3] + 2, id.equals(held) ? JetClient.accent() : 0x80FFFFFF);
            }
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, JetClient.t(minecraft.player == null ? "Join a world to move the HUD" : "Drag any box"), width / 2, height / 2 - 16, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (String id : Hud.IDS) {
            int[] b = Hud.BOUNDS.get(id);
            if (b != null && mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) {
                held = id;
                offX = mx - b[0];
                offY = my - b[1];
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        held = null;
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        JetClient.CFG.save();
        minecraft.gui.setScreen(parent);
    }
}
