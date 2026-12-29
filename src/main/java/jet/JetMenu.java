package jet;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class JetMenu extends Screen {
    private static final String[] TABS = {"Scoreboard", "Skins", "Capes", "Custom Sky", "Text", "Keyboard", "Steal Skin",
            "Inventory", "360 Look", "HUD", "Theme", "Totem", "Weather", "Crosshair", "Overlay", "Motion Blur",
            "Utilities", "PvP", "Highlighter", "Stream"};
    private static String tab = "Scoreboard";
    private static boolean widgetsPage;
    private final Screen parent;
    private final long opened = System.currentTimeMillis();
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
        row = top + 30;
        note = "";
        for (int i = 0; i < TABS.length; i++) {
            String name = TABS[i];
            addRenderableWidget(new JetButton(left + 5 + i / 10 * 78, top + 30 + i % 10 * 20, 75, 17, name, name.equals(tab), true, () -> {
                tab = name;
                binding = false;
                Textures.status = Extras.status = "";
                rebuildWidgets();
            }));
        }
        Config c = JetClient.CFG;
        switch (tab) {
            case "Scoreboard" -> {
                header(245, 70, "Copy text", () -> minecraft.keyboardHandler.setClipboard(Donut.lastRaw));
                header(319, 104, "Old Donut: " + onOff(c.donutOld), () -> c.donutOld ^= true);
                half(0, "Hidden: " + onOff(c.scoreboardHidden), () -> c.scoreboardHidden ^= true);
                half(1, "See-through: " + onOff(c.sbClear), () -> c.sbClear ^= true);
                row += 22;
                if (c.donutOld) {
                    field(c.donutKey.isEmpty() ? "Donut API key" : "API key saved (type to replace)", "", 100,
                            v -> { if (!v.isBlank()) c.donutKey = v.trim(); });
                    button("Paste API key and connect", () -> {
                        String clip = minecraft.keyboardHandler.getClipboard().trim();
                        if (!clip.isEmpty() && !clip.contains(" ")) c.donutKey = clip;
                        Donut.fetch();
                    });
                    note = "Type /api on Donut SMP, then copy the key.";
                } else {
                    field("Background hex", c.sbColor, 7, v -> c.sbColor = v);
                    field("Title bar hex", c.sbTitleColor, 7, v -> c.sbTitleColor = v);
                    field("Text hex (empty = server colors)", c.sbTextColor, 7, v -> c.sbTextColor = v);
                }
                slider("Background opacity", 0, 100, c.sbOpacity, v -> c.sbOpacity = v);
                slider("Left / right", -300, 0, c.sbX, v -> c.sbX = v);
                slider("Up / down", -100, 100, c.sbY, v -> c.sbY = v);
                slider("Size %", 50, 150, c.sbScale, v -> c.sbScale = v);
            }
            case "Skins" -> {
                button("Skin: " + label(c.skin), () -> { c.skin = next(Textures.list("skins"), c.skin); Textures.loadSaved(); });
                button("Arms: " + (c.slim ? "Slim" : "Wide"), () -> { c.slim ^= true; Textures.loadSaved(); });
                folder("skins");
                note = "Drop 64x64 PNGs in the folder. Only you see it.";
            }
            case "Capes" -> {
                button("Cape: " + label(c.cape), () -> { c.cape = next(Textures.list("capes"), c.cape); Textures.loadSaved(); });
                folder("capes");
                note = "Only you see your cape.";
            }
            case "Custom Sky" -> {
                String[] skies = {"Vanilla", "Black", "Purple", "Sunset Orange", "Mint", "Rainbow"};
                button("Sky color: " + skies[c.sky], () -> c.sky = (c.sky + 1) % skies.length);
            }
            case "Text" -> {
                toggle("Show text", c.showText, () -> c.showText ^= true);
                field("Your text", c.text, 48, v -> c.text = v);
                button("Color: " + JetClient.COLOR_NAMES[c.textColor], () -> c.textColor = (c.textColor + 1) % 7);
                slider("Size %", 75, 200, c.textSize, v -> c.textSize = v);
            }
            case "Keyboard" -> {
                String[] corners = {"Bottom right", "Bottom left", "Top right", "Top left"};
                toggle("Keyboard overlay", c.keys, () -> c.keys ^= true);
                button("Position: " + corners[c.keyCorner], () -> c.keyCorner = (c.keyCorner + 1) % 4);
                slider("Opacity", 0, 100, c.keyAlpha, v -> c.keyAlpha = v);
                slider("Size %", 60, 200, c.keySize, v -> c.keySize = v);
                toggle("Key sounds", c.keySounds, () -> c.keySounds ^= true);
                button("Sound: " + Sfx.KEY_STYLES[c.keyStyle], () -> { c.keyStyle = (c.keyStyle + 1) % 4; Sfx.key(0); });
                folder("sounds");
                note = "Your own creamy.wav etc. in here replaces ours.";
            }
            case "Steal Skin" -> {
                EditBox name = field("Minecraft username", "", 16, v -> {});
                button("Steal skin", () -> Textures.steal(name.getValue().trim()));
                button("Back to my own skin", () -> { c.skin = ""; Textures.loadSaved(); });
            }
            case "Inventory" -> toggle("Black inventory", c.blackInventory, () -> c.blackInventory ^= true);
            case "360 Look" -> {
                toggle("360 look", c.freelook, () -> c.freelook ^= true);
                button("Mode: " + (c.lookToggle ? "Press to switch" : "Hold"), () -> c.lookToggle ^= true);
                button(binding ? "Press any key or mouse button..." : "Key: " + JetClient.lookKey.getTranslatedKeyMessage().getString(),
                        () -> binding = true);
                note = "Some servers ban freelook!";
            }
            case "HUD" -> {
                half(0, "FPS: " + onOff(c.fps), () -> c.fps ^= true);
                half(1, "Armor: " + onOff(c.armor), () -> c.armor ^= true);
                row += 22;
                toggle("Food saturation", c.saturation, () -> c.saturation ^= true);
                slider("Background opacity", 0, 100, c.hudOpacity, v -> c.hudOpacity = v);
                slider("FPS size %", 60, 200, c.fpsSize, v -> c.fpsSize = v);
                slider("Armor size %", 60, 200, c.armorSize, v -> c.armorSize = v);
                slider("Food size %", 60, 200, c.infoSize, v -> c.infoSize = v);
            }
            case "Theme" -> {
                field("Theme hex colour", c.theme, 7, v -> c.theme = v);
                String[][] themes = {{"Lime", "B6FF1A"}, {"Ice", "4FC3FF"}, {"Purple", "B388FF"}, {"Red", "FF4D5E"}, {"Gold", "FFC933"}};
                for (String[] t : themes) button(t[0], () -> { c.theme = t[1]; c.christmas = false; });
                half(0, "Clicks: " + onOff(c.sounds), () -> c.sounds ^= true);
                half(1, "Christmas: " + onOff(c.christmas), () -> c.christmas ^= true);
            }
            case "Totem" -> {
                EditBox who = field("Player username", "", 16, v -> {});
                button("Make it my totem", () -> Totem.steal(who.getValue().trim()));
                button("Normal totem", () -> { Packs.apply("JetTotem", false); Totem.status = "Normal totem"; });
                note = "Reloads resources. Only you see it.";
            }
            case "Weather" -> {
                button("Weather: " + Fx.WEATHER[c.weather], () -> c.weather = (c.weather + 1) % 4);
                toggle("Show in game too", c.weatherInGame, () -> c.weatherInGame ^= true);
            }
            case "Crosshair" -> {
                button("Style: " + label(c.cross), () -> c.cross = next(Extras.choices(Extras.CROSS, "crosshairs"), c.cross));
                button("Color: " + JetClient.COLOR_NAMES[c.crossColor], () -> c.crossColor = (c.crossColor + 1) % 7);
                slider("Size %", 50, 300, c.crossSize, v -> c.crossSize = v);
                button("Export (copy code)", Extras::export);
                button("Import (paste code)", Extras::paste);
                folder("crosshairs");
            }
            case "Overlay" -> {
                button("Overlay: " + Extras.OVERLAYS[c.overlay], () -> c.overlay = (c.overlay + 1) % Extras.OVERLAYS.length);
                slider("Strength", 0, 100, c.overlayStrength, v -> c.overlayStrength = v);
            }
            case "Motion Blur" -> {
                toggle("Turn streaks", c.motionBlur, () -> c.motionBlur ^= true);
                slider("Strength", 10, 100, c.blurStrength, v -> c.blurStrength = v);
                note = "A streak effect when you turn, not true blur.";
            }
            case "Utilities" -> {
                toggle("Watch (shows the time)", c.watch, () -> c.watch ^= true);
                toggle("AirPods (chill music)", c.airpods, () -> { c.airpods ^= true; Sfx.music(c.airpods); });
                button("Open phone", () -> minecraft.gui.setScreen(new PhoneScreen()));
            }
            case "PvP" -> {
                toggle("Crystal optimizer", c.crystalOptimizer, () -> c.crystalOptimizer ^= true);
                toggle("Anchor optimizer", c.anchorOptimizer, () -> c.anchorOptimizer ^= true);
                toggle("No food particles", c.noFoodParticles, () -> c.noFoodParticles ^= true);
                toggle("No explosion particles", c.noExplosionParticles, () -> c.noExplosionParticles ^= true);
                toggle("Small totem", c.smallTotem, () -> { c.smallTotem ^= true; Packs.smallTotem(c.smallTotem); });
                note = "Optimizers can get you banned. Check rules!";
            }
            case "Highlighter" -> {
                toggle("Highlight enemies", c.highlight, () -> c.highlight ^= true);
                toggle("Players", c.highlightPlayers, () -> c.highlightPlayers ^= true);
                toggle("Hostile mobs", c.highlightMobs, () -> c.highlightMobs ^= true);
                button("Color: " + JetClient.COLOR_NAMES[c.highlightColor], () -> c.highlightColor = (c.highlightColor + 1) % 7);
                note = "Only people you can see. Check server rules.";
            }
            default -> {
                header(319, 104, widgetsPage ? "< Giveaway" : "Widgets >", () -> widgetsPage ^= true);
                if (widgetsPage) {
                    field("YouTube @handle", c.handle, 60, v -> c.handle = v);
                    toggle("Show sub count", c.showSubs, () -> { c.showSubs ^= true; Stream.subscribers(); });
                    field("Sub goal (number)", String.valueOf(c.goal), 9, v -> c.goal = number(v, c.goal));
                    toggle("Stream timer", c.streamTimer, () -> { c.streamTimer ^= true; Stream.startedAt = System.currentTimeMillis(); });
                    toggle("Texture pack card", c.packCard, () -> c.packCard ^= true);
                    toggle("Be Right Back screen", c.brb, () -> c.brb ^= true);
                } else {
                    field("Prize money, e.g. $10M", c.prize, 16, v -> c.prize = v);
                    field("Minutes until it ends", String.valueOf(c.minutes), 4, v -> c.minutes = number(v, c.minutes));
                    field("Word viewers type to join", c.keyword, 16, v -> c.keyword = v);
                    button(Stream.endsAt == 0 ? "Start giveaway" : "Cancel giveaway", () -> {
                        if (Stream.endsAt == 0) Stream.start(); else Stream.endsAt = 0;
                    });
                    button("Pick winner now", () -> { if (Stream.endsAt != 0) Stream.draw(); });
                    button("Copy /pay command", () -> {
                        if (!Stream.winner.isEmpty())
                            minecraft.keyboardHandler.setClipboard("/pay " + Stream.winner + " " + c.prize.replace("$", "").replace(" ", ""));
                    });
                    note = "You pay the winner yourself.";
                }
            }
        }
    }

    private static int number(String s, int fallback) {
        try { return Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return fallback; }
    }

    private static String onOff(boolean b) { return b ? "ON" : "OFF"; }
    private static String label(String s) { return s.isEmpty() ? "Default" : s.replace(".png", ""); }
    private static String next(List<String> list, String current) { return list.get((list.indexOf(current) + 1) % list.size()); }

    private void add(int x, int y, int w, int h, String text, Runnable r) {
        addRenderableWidget(new JetButton(x, y, w, h, text, false, false, () -> {
            r.run();
            JetClient.CFG.save();
            rebuildWidgets();
        }));
    }

    private void header(int x, int w, String text, Runnable r) { add(left + x, top + 5, w, 16, text, r); }
    private void half(int side, String text, Runnable r) { add(left + 171 + side * 127, row, 123, 18, text, r); }
    private void toggle(String text, boolean on, Runnable r) { button(text + ": " + onOff(on), r); }

    private void button(String text, Runnable r) {
        add(left + 171, row, 250, 18, text, r);
        row += 22;
    }

    private void folder(String name) {
        button("Open " + name + " folder", () -> {
            Config.DIR.resolve(name).toFile().mkdirs();
            String os = System.getProperty("os.name").toLowerCase();
            String path = Config.DIR.resolve(name).toString();
            String[] cmd = os.contains("win") ? new String[]{"explorer.exe", path}
                    : new String[]{os.contains("mac") ? "open" : "xdg-open", path};
            try { new ProcessBuilder(cmd).start(); } catch (java.io.IOException e) { e.printStackTrace(); }
        });
    }

    private void slider(String name, int min, int max, int current, IntConsumer set) {
        double start = Math.max(0, Math.min(1, (current - min) / (double) (max - min)));
        addRenderableWidget(new AbstractSliderButton(left + 171, row, 250, 18, JetClient.t(name + ": " + current), start) {
            private int get() { return min + (int) Math.round(value * (max - min)); }
            @Override
            protected void updateMessage() { setMessage(JetClient.t(name + ": " + get())); }
            @Override
            protected void applyValue() { set.accept(get()); }
        });
        row += 22;
    }

    private EditBox field(String hint, String value, int max, Consumer<String> change) {
        EditBox f = new EditBox(font, left + 171, row, 250, 18, Component.literal(hint));
        f.setMaxLength(max);
        f.setValue(value);
        f.setHint(JetClient.t(hint));
        f.setResponder(change);
        addRenderableWidget(f);
        row += 22;
        return f;
    }

    /** How far the menu still has to slide in, in pixels. */
    private float slide() {
        float p = Math.min(1f, (System.currentTimeMillis() - opened) / 280f);
        return (1 - p) * (1 - p) * (1 - p) * 40;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x70000000);
        g.pose().pushMatrix();
        g.pose().translate(0, slide());
        JetClient.glass(g, left, top, 162, 238, JetClient.shadeOf(.22f, 0xF0), JetClient.shadeOf(.6f, 0xFF));
        JetClient.glass(g, left + 165, top, 262, 238, 0xE40C0E0A, JetClient.shadeOf(.6f, 0xFF));
        Fx.logo(g, left + 8, top + 4, 1);
        if (JetClient.CFG.christmas) {
            Gadgets.santaHat(g, left + 4, top - 5, 1);
            Gadgets.lights(g, left + 169, top + 1, 254);
            Fx.weather(g, 25);
        }
        g.text(font, JetClient.t("JET"), left + 34, top + 10, 0xFFFFFFFF, false);
        g.pose().popMatrix();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.pose().pushMatrix();
        g.pose().translate(0, slide());
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(font, JetClient.t(tab), left + 171, top + 10, JetClient.accent(), true);
        if (tab.equals("Crosshair") && !JetClient.CFG.cross.equals("Vanilla")) Extras.crosshair(g, left + 296, top + 190);
        String status = switch (tab) {
            case "Skins", "Capes", "Steal Skin" -> Textures.status;
            case "Crosshair" -> Extras.status;
            case "Totem" -> Totem.status;
            case "Scoreboard" -> JetClient.CFG.donutOld ? Donut.status : "";
            case "Stream" -> widgetsPage ? "Subs: " + Stream.subs : Stream.endsAt != 0 ? Stream.ENTRIES.size() + " entered" : Stream.status;
            default -> "";
        };
        g.text(font, JetClient.t(status), left + 171, top + 211, 0xFFFFFFFF, false);
        g.text(font, JetClient.t(note), left + 171, top + 224, 0xFFA0A890, false);
        g.pose().popMatrix();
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
