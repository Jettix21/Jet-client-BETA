package jet;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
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
            "Steal Skin", "Subscribers", "Music", "Inventory", "360 Look", "HUD", "Theme", "Totem", "Weather", "Crosshair", "Cursor", "Overlay", "Cosmetics", "Motion Blur", "Utilities", "PvP", "Fonts", "Highlighter"};
    // our own 9x9 pixel icons
    private static final String[][] ICONS = {
            ic("#.#####", ".......", "#.#####", ".......", "#.#####"), ic("..###..", "..###..", "...#...", ".#####.", "#.###.#"),
            ic("#######", "#######", ".#####.", ".#####.", ".##.##."), ic("..##...", ".####..", "######.", "#######", "......."),
            ic("#######", "...#...", "...#...", "...#...", "...#..."), ic("#######", "#.#.#.#", "#######", "#.....#", "#######"),
            ic("...#...", "...#...", "#..#..#", ".#.#.#.", "..###..", "...#..."), ic(".#####.", "#..#..#", "#..##.#", "#..#..#", ".#####."),
            ic("...####", "...#..#", "...#..#", ".###.##", ".###.##"), ic("#######", "#.#.#.#", "#######", "#.#.#.#", "#######"),
            ic("..###..", ".#...#.", "#..#..#", ".#...#.", "..###.."), ic("#######", "#.....#", "#######", "..###..", ".#####."),
            ic("..###..", ".#.#.#.", "###.###", ".#...#.", "..###.."),
            ic("..###..", "..#.#..", "#######", "..###..", "..#.#.."), ic("#..#..#", ".#.#.#.", "#######", ".#.#.#.", "#..#..#"),
            ic("...#...", "...#...", "##...##", "...#...", "...#..."), ic("##.....", "####...", "######.", "###....", "#..#..."),
            ic("#######", "##...##", "#.....#", "##...##", "#######"), ic(".#...#.", "###.###", ".#####.", ".#####.", ".#####."),
            ic("..#####", "#####..", "...####", ".####..", "..#####"), ic("#####..", "#...#..", "#...#..", "#...#..", "##.##.."),
            ic("#....##", ".#..##.", "..###..", "..###..", ".#...#."), ic("...#...", "..#.#..", ".#...#.", ".#####.", "##...##"),
            ic(".#####.", "#.....#", "#..#..#", "#.....#", ".#####.")};
    private static String[] ic(String... rows) { return rows; }
    private static int tab = 0;
    private final Screen parent;
    private int left, top, row;
    private boolean binding;
    private String note = "";

    public JetMenu(Screen parent) {
        super(Component.literal("Jet Menu"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        left = width / 2 - 213;
        top = height / 2 - 119;
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            addRenderableWidget(new JetButton(left + 4 + (i / 12) * 78, top + 30 + (i % 12) * 16, 76, 14, TABS[i], i == tab, ICONS[i],
                    () -> { tab = n; binding = false; Textures.status = ""; Extras.status = ""; Extras.sound(1f); rebuildWidgets(); }));
        }
        row = top + 30;
        note = "";
        Config c = JetClient.CFG;
        switch (tab) {
            case 0 -> {
                addRenderableWidget(new JetButton(left + 245, top + 5, 70, 16, "Copy text", false, null, () -> {
                    minecraft.keyboardHandler.setClipboard(Donut.lastRaw);
                    note = "Copied. Paste it in the chat with Claude.";
                }));
                addRenderableWidget(new JetButton(left + 319, top + 5, 104, 16, "Old Donut: " + (c.donutOld ? "ON" : "OFF"),
                        false, null, () -> { c.donutOld ^= true; c.save(); rebuildWidgets(); }));
                half(0, "Hidden: " + (c.scoreboardHidden ? "YES" : "NO"), () -> c.scoreboardHidden ^= true);
                String[] presets = {"000000", "1E2A78", "4B1E78", "7A1420", "0F5A32"};
                half(1, "Colour preset", () -> {
                    int i = (java.util.Arrays.asList(presets).indexOf(c.sbColor) + 1) % presets.length;
                    c.sbColor = c.sbTitleColor = presets[i];
                });
                row += 22;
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
                toggle("Satisfying key sounds", c.keySounds, () -> c.keySounds ^= true);
                button("Sound: " + Sfx.KEY_STYLES[c.keyStyle], () -> { c.keyStyle = (c.keyStyle + 1) % 4; Sfx.key(0); });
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
                button("Mode: " + (c.lookToggle ? "Press to switch" : "Hold"), () -> c.lookToggle ^= true);
                button(binding ? "Press any key or mouse button..." : "Key: " + JetClient.lookKey.getTranslatedKeyMessage().getString(),
                        () -> binding = true);
                note = "Some servers ban freelook!";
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
                half(0, "Clicks: " + (c.sounds ? "ON" : "OFF"), () -> c.sounds ^= true);
                half(1, "Christmas: " + (c.christmas ? "ON" : "OFF"), () -> c.christmas ^= true);
            }
            case 13 -> {
                EditBox who = field("Player username", "", 16, v -> {});
                button("Make it my totem", () -> Totem.steal(who.getValue().trim()));
                button("Normal totem", () -> { Packs.apply("JetTotem", false); Totem.status = "Normal totem"; });
                note = "Reloads resources. Only you see it.";
            }
            case 14 -> {
                button("Weather: " + Fx.WEATHER[c.weather], () -> c.weather = (c.weather + 1) % 4);
                toggle("Show in game too", c.weatherInGame, () -> c.weatherInGame ^= true);
                note = "A visual effect on your screen.";
            }
            case 15 -> {
                button("Style: " + label(c.cross), () -> c.cross = next(Extras.choices(Extras.CROSS, "crosshairs"), c.cross));
                button("Color: " + JetClient.COLOR_NAMES[c.crossColor], () -> c.crossColor = (c.crossColor + 1) % 7);
                slider("Size %", 50, 300, c.crossSize, v -> c.crossSize = v);
                button("Export (copy code)", Extras::export);
                button("Import (paste code)", Extras::paste);
                folder("crosshairs");
                note = "You can also drop PNGs in the folder.";
            }
            case 16 -> {
                button("Cursor: " + label(c.cursor), () -> c.cursor = next(Extras.choices(Extras.CURSORS, "cursors"), c.cursor));
                button("Color: " + JetClient.COLOR_NAMES[c.cursorColor], () -> c.cursorColor = (c.cursorColor + 1) % 7);
                slider("Size %", 50, 250, c.cursorSize, v -> c.cursorSize = v);
                folder("cursors");
                note = "Shows in menus. PNG tip is top left.";
            }
            case 17 -> {
                button("Overlay: " + Extras.OVERLAYS[c.overlay], () -> c.overlay = (c.overlay + 1) % Extras.OVERLAYS.length);
                slider("Strength", 0, 100, c.overlayStrength, v -> c.overlayStrength = v);
            }
            case 18 -> {
                for (int i = 0; i < Cosmetics.ALL.length; i++) {
                    String item = Cosmetics.ALL[i];
                    half(i % 2, item + (c.cosmetics.contains(item) ? ": ON" : ""), () -> {
                        if (!c.cosmetics.remove(item)) c.cosmetics.add(item);
                        Textures.loadSaved();
                    });
                    if (i % 2 == 1) row += 22;
                }
                button("Color: " + JetClient.COLOR_NAMES[c.cosmeticColor], () -> {
                    c.cosmeticColor = (c.cosmeticColor + 1) % 6;
                    Textures.loadSaved();
                });
                note = "Painted on your skin. Only you see them.";
            }
            case 19 -> {
                toggle("Turn streaks", c.motionBlur, () -> c.motionBlur ^= true);
                slider("Strength", 10, 100, c.blurStrength, v -> c.blurStrength = v);
                note = "A streak effect when you turn, not true blur.";
            }
            case 20 -> {
                toggle("Watch (shows the time)", c.watch, () -> c.watch ^= true);
                toggle("AirPods (chill music)", c.airpods, () -> { c.airpods ^= true; Sfx.music(c.airpods); });
                button("Open phone", () -> minecraft.gui.setScreen(new PhoneScreen()));
                note = "Phone calls are pretend calls.";
            }
            case 21 -> {
                toggle("Crystal optimizer", c.crystalOptimizer, () -> c.crystalOptimizer ^= true);
                toggle("Anchor optimizer", c.anchorOptimizer, () -> c.anchorOptimizer ^= true);
                toggle("No food particles", c.noFoodParticles, () -> c.noFoodParticles ^= true);
                toggle("No explosion particles", c.noExplosionParticles, () -> c.noExplosionParticles ^= true);
                toggle("Small totem", c.smallTotem, () -> { c.smallTotem ^= true; Packs.smallTotem(c.smallTotem); });
                note = "Optimizers can get you banned. Check rules!";
            }
            case 22 -> {
                button("Font: " + c.font.replace(".ttf", ""), () -> {
                    var all = Packs.fonts();
                    c.font = next(all, c.font);
                    Packs.font(c.font);
                });
                button("Applies to: " + (c.fontWholeGame ? "Whole game" : "Client only"), () -> {
                    c.fontWholeGame ^= true;
                    Packs.font(c.font);
                });
                folder("fonts");
                note = "Drop .ttf files in the folder.";
            }
            default -> {
                toggle("Highlight enemies", c.highlight, () -> c.highlight ^= true);
                toggle("Players", c.highlightPlayers, () -> c.highlightPlayers ^= true);
                toggle("Hostile mobs", c.highlightMobs, () -> c.highlightMobs ^= true);
                button("Color: " + JetClient.COLOR_NAMES[c.highlightColor], () -> c.highlightColor = (c.highlightColor + 1) % 7);
                note = "Only people you can see. Check server rules.";
            }
        }
    }

    private static String label(String s) { return s.isEmpty() ? "Default" : s.replace(".png", ""); }

    private static String next(List<String> list, String current) {
        return list.get((list.indexOf(current) + 1) % list.size());
    }

    private void button(String text, Runnable r) {
        addRenderableWidget(new JetButton(left + 171, row, 250, 18, text, false, null,
                () -> { r.run(); JetClient.CFG.save(); rebuildWidgets(); }));
        row += 22;
    }

    private void half(int side, String text, Runnable r) {
        addRenderableWidget(new JetButton(left + 171 + side * 127, row, 123, 18, text, false, null,
                () -> { r.run(); JetClient.CFG.save(); rebuildWidgets(); }));
    }

    private void slider(String name, int min, int max, int current, IntConsumer set) {
        double start = Math.max(0, Math.min(1, (current - min) / (double) (max - min)));
        addRenderableWidget(new AbstractSliderButton(left + 171, row, 250, 18, Component.literal(name + ": " + current), start) {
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
        EditBox f = new EditBox(font, left + 171, row, 250, 18, Component.literal(hint));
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
        JetClient.glass(g, left, top, 162, 238, JetClient.shadeOf(.22f, 0xF0), JetClient.shadeOf(.6f, 0xFF));
        JetClient.glass(g, left + 165, top, 262, 238, 0xE40C0E0A, JetClient.shadeOf(.6f, 0xFF));
        Fx.logo(g, left + 8, top + 4, 1);
        if (JetClient.CFG.christmas) {
            Gadgets.santaHat(g, left + 4, top - 5, 1);
            Gadgets.lights(g, left + 169, top + 1, 254);
            Fx.weather(g, 25);
        }
        g.text(font, "JET", left + 34, top + 10, 0xFFFFFFFF, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(font, JetClient.t(TABS[tab]), left + 171, top + 10, JetClient.accent(), true);
        String status = switch (tab) {
            case 1, 2, 6, 18 -> Textures.status;
            case 15 -> Extras.status;
            case 7 -> "Subscribers: " + Online.subs;
            case 13 -> Totem.status;
            case 22 -> Packs.status;
            case 8 -> Online.spotifyStatus + "  " + Online.song;
            default -> "";
        };
        if (tab == 15 && !JetClient.CFG.cross.equals("Vanilla")) Extras.crosshair(g, left + 296, top + 190);
        g.text(font, font.plainSubstrByWidth(status, 250), left + 171, top + 208, 0xFFFFFFFF, false);
        g.text(font, font.plainSubstrByWidth(note, 250), left + 171, top + 221, 0xFFA0A890, false);
    }

    private void bind(InputConstants.Key key) {
        binding = false;
        JetClient.lookKey.setKey(key);
        KeyMapping.resetMapping();
        minecraft.options.save();
        rebuildWidgets();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!binding) return super.keyPressed(event);
        bind(event.key() == InputConstants.KEY_ESCAPE ? JetClient.lookKey.getDefaultKey() : InputConstants.getKey(event));
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!binding) return super.mouseClicked(event, doubleClick);
        bind(InputConstants.Type.MOUSE.getOrCreate(event.button()));
        return true;
    }

    @Override
    public void onClose() {
        JetClient.CFG.save();
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
