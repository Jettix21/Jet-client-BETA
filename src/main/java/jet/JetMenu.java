package jet;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class JetMenu extends Screen {
    private static final String[] TABS = {"Scoreboard", "Skins", "Capes", "Custom Sky", "Text", "Keyboard",
            "Steal Skin", "Subscribers", "Music", "Inventory", "360 Look", "HUD", "Theme", "Totem", "Weather"};
    // our own 9x9 pixel icons
    private static final String[][] ICONS = {
            ic("#.#####", ".......", "#.#####", ".......", "#.#####"), ic("..###..", "..###..", "...#...", ".#####.", "#.###.#"),
            ic("#######", "#######", ".#####.", ".#####.", ".##.##."), ic("..##...", ".####..", "######.", "#######", "......."),
            ic("#######", "...#...", "...#...", "...#...", "...#..."), ic("#######", "#.#.#.#", "#######", "#.....#", "#######"),
            ic("...#...", "...#...", "#..#..#", ".#.#.#.", "..###..", "...#..."), ic(".#####.", "#..#..#", "#..##.#", "#..#..#", ".#####."),
            ic("...####", "...#..#", "...#..#", ".###.##", ".###.##"), ic("#######", "#.#.#.#", "#######", "#.#.#.#", "#######"),
            ic("..###..", ".#...#.", "#..#..#", ".#...#.", "..###.."), ic("#######", "#.....#", "#######", "..###..", ".#####."),
            ic("..###..", ".#.#.#.", "###.###", ".#...#.", "..###.."),
            ic("..###..", "..#.#..", "#######", "..###..", "..#.#.."), ic("#..#..#", ".#.#.#.", "#######", ".#.#.#.", "#..#..#")};
    private static String[] ic(String... rows) { return rows; }
    private static int tab = 0;
    private final Screen parent;
    private int left, top, row;
    private String note = "";

    public JetMenu(Screen parent) {
        super(Component.literal("Jet Menu"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        left = width / 2 - 200;
        top = height / 2 - 118;
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            addRenderableWidget(new JetButton(left + 10, top + 38 + i * 13, 90, 12, TABS[i], i == tab, ICONS[i],
                    () -> { tab = n; Textures.status = ""; rebuildWidgets(); }));
        }
        row = top + 30;
        note = "";
        Config c = JetClient.CFG;
        switch (tab) {
            case 0 -> {
                toggle("Hide scoreboard", c.scoreboardHidden, () -> c.scoreboardHidden ^= true);
                field("Background hex, e.g. 1E90FF", c.sbColor, 7, v -> c.sbColor = v);
                field("Title bar hex", c.sbTitleColor, 7, v -> c.sbTitleColor = v);
                field("Text hex (empty = server colors)", c.sbTextColor, 7, v -> c.sbTextColor = v);
                slider("Background opacity", 0, 100, c.sbOpacity, v -> c.sbOpacity = v);
                half(0, "Numbers: " + (c.sbNumbers ? "ON" : "OFF"), () -> c.sbNumbers ^= true);
                half(1, "Border: " + (c.sbBorder ? "ON" : "OFF"), () -> c.sbBorder ^= true);
                row += 22;
                slider("Left / right", -300, 0, c.sbX, v -> c.sbX = v);
                slider("Up / down", -100, 100, c.sbY, v -> c.sbY = v);
                slider("Size %", 50, 150, c.sbScale, v -> c.sbScale = v);
            }
            case 1 -> {
                button("Skin: " + label(c.skin), () -> { c.skin = next(Textures.list("skins"), c.skin); Textures.loadSaved(); });
                button("Arms: " + (c.slim ? "Slim" : "Wide"), () -> c.slim ^= true);
                folder("skins");
                note = "Drop 64x64 PNGs in the folder. Only you see it.";
            }
            case 2 -> {
                button("Cape: " + label(c.cape), () -> { c.cape = next(Textures.list("capes"), c.cape); Textures.loadSaved(); });
                folder("capes");
                note = "Custom capes: 64x32 PNG. Only you see it.";
            }
            case 3 -> {
                String[] skies = {"Vanilla", "Black", "Purple", "Sunset Orange", "Mint", "Rainbow"};
                button("Sky color: " + skies[c.sky], () -> c.sky = (c.sky + 1) % skies.length);
            }
            case 4 -> {
                toggle("Show text", c.showText, () -> c.showText ^= true);
                field("Your text", c.text, 48, s -> c.text = s);
                button("Color: " + JetClient.COLOR_NAMES[c.textColor], () -> c.textColor = (c.textColor + 1) % 7);
                button("Size: " + c.textSize + "%", () -> c.textSize = c.textSize >= 200 ? 75 : c.textSize + 25);
            }
            case 5 -> {
                String[] corners = {"Bottom right", "Bottom left", "Top right", "Top left"};
                toggle("Keyboard overlay", c.keys, () -> c.keys ^= true);
                button("Position: " + corners[c.keyCorner], () -> c.keyCorner = (c.keyCorner + 1) % 4);
                slider("Opacity", 0, 100, c.keyAlpha, v -> c.keyAlpha = v);
                slider("Size %", 60, 200, c.keySize, v -> c.keySize = v);
            }
            case 6 -> {
                EditBox name = field("Minecraft username", "", 16, s -> {});
                button("Steal skin", () -> Textures.steal(name.getValue().trim()));
                button("Back to my own skin", () -> { c.skin = ""; c.slim = false; Textures.loadSaved(); });
            }
            case 7 -> {
                field("@handle or channel link", c.ytChannel, 100, s -> c.ytChannel = s);
                field(c.ytKey.isEmpty() ? "YouTube API key" : "API key saved (type to replace)", "", 100,
                        s -> { if (!s.isBlank()) c.ytKey = s; });
                button("Link / refresh", Online::youtube);
                toggle("Show on screen", c.showSubs, () -> c.showSubs ^= true);
            }
            case 8 -> {
                field("Spotify Client ID", c.spotifyId, 64, s -> c.spotifyId = s);
                button("Connect Spotify", Online::connect);
                button("Play / Pause", () -> Online.control("PUT", Online.playing ? "/pause" : "/play"));
                button("Next song", () -> Online.control("POST", "/next"));
                button("Previous song", () -> Online.control("POST", "/previous"));
                toggle("Show song on screen", c.showSong, () -> c.showSong ^= true);
            }
            case 9 -> toggle("Black inventory", c.blackInventory, () -> c.blackInventory ^= true);
            case 10 -> {
                toggle("360 look", c.freelook, () -> c.freelook ^= true);
                note = "Hold Left Alt. Some servers ban freelook!";
            }
            case 11 -> {
                half(0, "FPS: " + (c.fps ? "ON" : "OFF"), () -> c.fps ^= true);
                half(1, "Armor: " + (c.armor ? "ON" : "OFF"), () -> c.armor ^= true);
                row += 22;
                toggle("Food saturation", c.saturation, () -> c.saturation ^= true);
                slider("Background opacity", 0, 100, c.hudOpacity, v -> c.hudOpacity = v);
                slider("FPS size %", 60, 200, c.fpsSize, v -> c.fpsSize = v);
                slider("Armor size %", 60, 200, c.armorSize, v -> c.armorSize = v);
                slider("Food / subs / song size %", 60, 200, c.infoSize, v -> c.infoSize = v);
            }
            case 12 -> {
                field("Theme hex colour", c.theme, 7, v -> c.theme = v);
                String[][] themes = {{"Lime", "B6FF1A"}, {"Ice", "4FC3FF"}, {"Purple", "B388FF"}, {"Red", "FF4D5E"},
                        {"Gold", "FFC933"}, {"Pink", "FF6EC7"}, {"White", "F0F0F0"}};
                for (String[] t : themes) button(t[0], () -> c.theme = t[1]);
                note = "Pick a preset or type any hex colour.";
            }
            case 13 -> {
                EditBox who = field("Player username", "", 16, v -> {});
                button("Make it my totem", () -> Totem.steal(who.getValue().trim()));
                button("Normal totem", () -> { Totem.apply(false); Totem.status = "Normal totem"; });
                note = "Reloads resources. Only you see it.";
            }
            default -> {
                button("Weather: " + Fx.WEATHER[c.weather], () -> c.weather = (c.weather + 1) % 4);
                toggle("Show in game too", c.weatherInGame, () -> c.weatherInGame ^= true);
                note = "A visual effect on your screen.";
            }
        }
    }

    private static String label(String s) { return s.isEmpty() ? "Default" : s.replace(".png", ""); }

    private static String next(List<String> list, String current) {
        return list.get((list.indexOf(current) + 1) % list.size());
    }

    private void button(String text, Runnable r) {
        addRenderableWidget(new JetButton(left + 120, row, 250, 18, text, false, null,
                () -> { r.run(); JetClient.CFG.save(); rebuildWidgets(); }));
        row += 22;
    }

    private void half(int side, String text, Runnable r) {
        addRenderableWidget(new JetButton(left + 120 + side * 127, row, 123, 18, text, false, null,
                () -> { r.run(); JetClient.CFG.save(); rebuildWidgets(); }));
    }

    private void slider(String name, int min, int max, int current, IntConsumer set) {
        double start = Math.max(0, Math.min(1, (current - min) / (double) (max - min)));
        addRenderableWidget(new AbstractSliderButton(left + 120, row, 250, 18, Component.literal(name + ": " + current), start) {
            private int get() { return min + (int) Math.round(value * (max - min)); }
            @Override
            protected void updateMessage() { setMessage(Component.literal(name + ": " + get())); }
            @Override
            protected void applyValue() { set.accept(get()); }
        });
        row += 22;
    }

    private void toggle(String text, boolean on, Runnable r) { button(text + ": " + (on ? "ON" : "OFF"), r); }

    private void folder(String name) {
        button("Open " + name + " folder", () -> Online.open(Config.DIR.resolve(name).toString()));
    }

    private EditBox field(String hint, String value, int max, Consumer<String> change) {
        EditBox f = new EditBox(font, left + 120, row, 250, 18, Component.literal(hint));
        f.setMaxLength(max);
        f.setValue(value);
        f.setHint(Component.literal(hint));
        f.setResponder(change);
        addRenderableWidget(f);
        row += 22;
        return f;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x70000000);
        JetClient.glass(g, left, top, 104, 236, JetClient.shadeOf(.22f, 0xF0), JetClient.shadeOf(.6f, 0xFF));
        JetClient.glass(g, left + 108, top, 292, 236, 0xE40C0E0A, JetClient.shadeOf(.6f, 0xFF));
        Fx.logo(g, left + 8, top + 6, 1);
        g.text(font, "JET", left + 34, top + 12, 0xFFFFFFFF, false);
        g.text(font, "MODULES", left + 10, top + 28, 0xFF808872, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(font, TABS[tab], left + 120, top + 10, JetClient.accent(), true);
        String status = switch (tab) {
            case 1, 2, 6 -> Textures.status;
            case 7 -> "Subscribers: " + Online.subs;
            case 13 -> Totem.status;
            case 8 -> Online.spotifyStatus + "  " + Online.song;
            default -> "";
        };
        g.text(font, font.plainSubstrByWidth(status, 270), left + 120, top + 208, 0xFFFFFFFF, false);
        g.text(font, font.plainSubstrByWidth(note, 270), left + 120, top + 221, 0xFFA0A890, false);
    }

    @Override
    public void onClose() {
        JetClient.CFG.save();
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
