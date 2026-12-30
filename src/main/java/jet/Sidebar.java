package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.*;
import java.util.Comparator;

public class Sidebar {
    private record Line(Component name, Component score, int scoreWidth) {}

    public static void draw(GuiGraphicsExtractor g) {
        Config cfg = JetClient.CFG;
        Minecraft mc = Minecraft.getInstance();
        if (cfg.scoreboardHidden || mc.level == null) return;
        Scoreboard board = mc.level.getScoreboard();
        Objective obj = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (obj == null)
            for (DisplaySlot slot : DisplaySlot.values())
                if (slot.name().startsWith("TEAM_") && (obj = board.getDisplayObjective(slot)) != null) break;
        if (obj == null) {
            if (cfg.donutOld) Donut.draw(g, java.util.List.of());
            return;
        }

        var font = mc.font;
        final Objective shown = obj;
        var format = obj.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
        var lines = board.listPlayerScores(shown).stream()
                .filter(e -> !e.isHidden())
                .sorted(Comparator.comparingInt((PlayerScoreEntry e) -> e.value()).reversed()
                        .thenComparing(e -> e.owner(), String.CASE_INSENSITIVE_ORDER))
                .limit(15)
                .map(e -> {
                    Component name = PlayerTeam.formatNameForTeam(board.getPlayersTeam(e.owner()), e.ownerName());
                    Component score = cfg.sbNumbers ? e.formatValue(format) : Component.empty();
                    return new Line(name, score, font.width(score));
                })
                .toList();

        Component title = obj.getDisplayName();
        int width = font.width(title) + (cfg.sbHead ? 24 : 0);
        for (Line l : lines) width = Math.max(width, font.width(l.name()) + (l.scoreWidth() > 0 ? 8 + l.scoreWidth() : 0));
        int height = 11 + lines.size() * 9;

        if (cfg.donutOld) {
            java.util.List<String> raw = new java.util.ArrayList<>();
            raw.add(obj.getDisplayName().getString());
            lines.forEach(l -> raw.add(l.name().getString() + " " + l.score().getString()));
            Donut.draw(g, raw);
            return;
        }

        float scale = cfg.sbScale / 100f;
        g.pose().pushMatrix();
        g.pose().translate(g.guiWidth() - 3 + cfg.sbX, g.guiHeight() / 2f + cfg.sbY);
        g.pose().scale(scale, scale);
        int x = -width - 4, y = -height / 2;
        if (!cfg.sbClear) {
            g.fill(x, y, 0, y + 11, JetClient.argb(JetClient.hex(cfg.sbTitleColor, 0), Math.min(100, cfg.sbOpacity * 3 / 2)));
            g.fill(x, y + 11, 0, y + height, JetClient.argb(JetClient.hex(cfg.sbColor, 0), cfg.sbOpacity));
        }
        if (cfg.sbBorder) g.outline(x - 1, y - 1, width + 6, height + 2, JetClient.accent());

        int custom = JetClient.hex(cfg.sbTextColor, -1);
        text(g, title, x + 2 + (width - font.width(title)) / 2, y + 2, custom);
        if (cfg.sbHead) Head.draw(g, x + 2 + (width - font.width(title)) / 2 - 11, y + 1, 1);
        for (int i = 0; i < lines.size(); i++) {
            Line l = lines.get(i);
            text(g, l.name(), x + 2, y + 11 + i * 9, custom);
            text(g, l.score(), -2 - l.scoreWidth(), y + 11 + i * 9, custom);
        }
        g.pose().popMatrix();
    }

    private static void text(GuiGraphicsExtractor g, Component t, int x, int y, int custom) {
        var font = Minecraft.getInstance().font;
        if (custom < 0) g.text(font, t, x, y, 0xFFFFFFFF, false);
        else g.text(font, t.getString().replaceAll("§.", ""), x, y, 0xFF000000 | custom, false);
    }
}
