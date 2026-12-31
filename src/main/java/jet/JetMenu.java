package jet;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class JetMenu extends Screen {
    private static final String[] TABS = {"HUD", "Scoreboard", "Stream", "Looks", "Crosshair", "World", "PvP", "Utilities", "Settings"};
    private static final String[] ABOUT = {"What you see while playing", "Your sidebar, your way", "Tools for going live",
            "Skins, capes and totem", "Aim in style", "Sky and weather", "Check server rules first", "Gadgets and 360 look", "Theme and sounds"};
    private static final String[][] ICONS = {
            ic("#######", "#.....#", "#.....#", "#######", "..###.."), ic("#.#####", ".......", "#.#####", ".......", "#.#####"),
            ic("#.....#", "#.###.#", "#.###.#", "#.###.#", "#.....#"), ic("#######", "#######", ".#####.", ".#####.", ".##.##."),
            ic("...#...", "...#...", "##...##", "...#...", "...#..."), ic("..##...", ".####..", "######.", "#######", "......."),
            ic("#....##", ".#..##.", "..###..", "..###..", ".#...#."), ic("#######", "#.#.#.#", "#######", "#.#.#.#", "#######"),
            ic("..###..", ".#.#.#.", "###.###", ".#.#.#.", "..###..")};

    private static String[] ic(String... rows) { return rows; }

    private static int tab = 0, page = 0;
    private final Screen parent;
    private long opened = System.currentTimeMillis();
    private int left, top, row;
    private boolean binding;
    private final List<String[]> labels = new ArrayList<>();

    public JetMenu(Screen parent) {
        super(Component.literal("Jet Menu"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        left = width / 2 - 210;
        top = height / 2 - 118;
        row = top + 38;
        labels.clear();
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            addRenderableWidget(new JetButton(left + 5, top + 36 + i * 18, 94, 16, TABS[i], i == tab, true, () -> {
                tab = n;
                page = 0;
                binding = false;
                Textures.status = Extras.status = "";
                opened = System.currentTimeMillis() - 90;
                rebuildWidgets();
            }).withIcon(ICONS[i]));
        }
        Config c = JetClient.CFG;
        switch (TABS[tab]) {
            case "HUD" -> {
                pages("Info", "Keys");
                if (page == 0) {
                    action("Move the HUD", "Drag things where you want them", "Edit", () -> minecraft.gui.setScreen(new HudEditScreen(this)));
                    toggle("FPS", "Green 60+, yellow 30+", c.fps, () -> c.fps ^= true);
                    toggle("Ping", "Your delay to the server", c.ping, () -> c.ping ^= true);
                    toggle("Armor", "Pieces and durability", c.armor, () -> c.armor ^= true);
                    toggle("Food saturation", "Hunger and saturation", c.saturation, () -> c.saturation ^= true);
                    toggle("Coordinates", "Hide this while streaming", c.coords, () -> c.coords ^= true);
                } else {
                    toggle("Keystrokes", "Shows your keys", c.keys, () -> c.keys ^= true);
                    cycle("Keystroke size", "How big the keys are", c.keySize + "%", () -> c.keySize = c.keySize >= 180 ? 60 : c.keySize + 20);
                    cycle("Keystroke darkness", "Background strength", c.keyAlpha + "%", () -> c.keyAlpha = (c.keyAlpha + 25) % 125);
                    cycle("HUD darkness", "Other HUD boxes", c.hudOpacity + "%", () -> c.hudOpacity = (c.hudOpacity + 25) % 125);
                    toggle("Toggle sprint", "Always sprint when moving", c.sprint, () -> c.sprint ^= true);
                }
            }
            case "Scoreboard" -> {
                pages("Style", "Layout");
                if (page == 0) {
                    toggle("Old Donut SMP board", "Classic look with your stats", c.donutOld, () -> c.donutOld ^= true);
                    toggle("Player head", "Your head next to the name", c.sbHead, () -> c.sbHead ^= true);
                    toggle("See-through", "No background", c.sbClear, () -> c.sbClear ^= true);
                    if (!c.donutOld) toggle("Hide scoreboard", "Turn the sidebar off", c.scoreboardHidden, () -> c.scoreboardHidden ^= true);
                    if (c.donutOld) {
                        action("Get key automatically", "Runs /api and saves your key", "Get key", Donut::requestKey);
                        action(c.donutKey.isEmpty() ? "Paste key" : "Key saved", "Never show it on stream", "Paste", () -> {
                            String clip = minecraft.keyboardHandler.getClipboard().trim();
                            if (!clip.isEmpty() && !clip.contains(" ")) c.donutKey = clip;
                            Donut.fetch();
                        });
                        action("No key? Use /bal", "Reads your money from chat", "Check", Donut::checkBalance);
                    }
                } else {
                    field("Background hex", "Six characters", c.sbColor, 7, v -> c.sbColor = v);
                    cycle("Opacity", "Background strength", c.sbOpacity + "%", () -> c.sbOpacity = (c.sbOpacity + 20) % 120);
                    cycle("Move left", "Distance from the edge", String.valueOf(-c.sbX), () -> c.sbX = c.sbX <= -240 ? 0 : c.sbX - 30);
                    cycle("Move up or down", "From the middle", String.valueOf(c.sbY), () -> c.sbY = c.sbY >= 80 ? -80 : c.sbY + 20);
                    cycle("Size", "Scale of the board", c.sbScale + "%", () -> c.sbScale = c.sbScale >= 150 ? 60 : c.sbScale + 15);
                }
            }
            case "Stream" -> {
                pages("Giveaway", "Chat", "Widgets");
                if (page == 0) {
                    field("Prize", "For example $100M", c.prize, 16, v -> c.prize = v);
                    cycle("Timer", "How long entries stay open", Stream.clock(c.seconds), () -> {
                        int[] t = {30, 60, 120, 300, 420, 600};
                        int i = 0;
                        while (i < t.length && t[i] <= c.seconds) i++;
                        c.seconds = t[i % t.length];
                    });
                    field("Join word", "Viewers type this", c.keyword, 16, v -> c.keyword = v);
                    action(Stream.endsAt == 0 ? "Start giveaway" : "Collecting entries", Stream.ENTRIES.size() + " entered",
                            Stream.endsAt == 0 ? "Start" : "Cancel", () -> { if (Stream.endsAt == 0) Stream.start(); else Stream.endsAt = 0; });
                    action("Spin the winner now", "Close entries and pick", "Spin", () -> { if (Stream.endsAt != 0) Stream.draw(); });
                    action("Copy /pay command", Stream.winner.isEmpty() ? "No winner yet" : "Winner: " + Stream.winner, "Copy", () -> {
                        if (!Stream.winner.isEmpty())
                            minecraft.keyboardHandler.setClipboard("/pay " + Stream.winner + " " + c.prize.replace("$", "").replace(" ", ""));
                    });
                } else if (page == 1) {
                    field("Twitch channel", "No login needed", c.twitch, 30, v -> c.twitch = v);
                    action("Connect chat", "Status shows at the bottom", "Connect", () -> { c.chatOverlay = true; Stream.connect(); });
                    toggle("Chat on screen", "Last messages in game", c.chatOverlay, () -> c.chatOverlay ^= true);
                } else {
                    field("YouTube handle", "Shows your sub count", c.handle, 60, v -> c.handle = v);
                    toggle("Sub count", "Now: " + Stream.subs, c.showSubs, () -> { c.showSubs ^= true; Stream.subscribers(); });
                    field("Sub goal", "Fills a bar", String.valueOf(c.goal), 9, v -> c.goal = number(v, c.goal));
                    toggle("Stream timer", "How long you've been live", c.streamTimer, () -> { c.streamTimer ^= true; Stream.startedAt = System.currentTimeMillis(); });
                    toggle("Texture pack card", "Animated pack name", c.packCard, () -> c.packCard ^= true);
                    toggle("Be Right Back screen", "Covers the game", c.brb, () -> c.brb ^= true);
                }
            }
            case "Looks" -> {
                pages("Skin", "Totem");
                if (page == 0) {
                    cycle("Skin", "PNGs from your skins folder", label(c.skin), () -> { c.skin = next(Textures.list("skins"), c.skin); Textures.loadSaved(); });
                    cycle("Arms", "Skin model", c.slim ? "Slim" : "Wide", () -> { c.slim ^= true; Textures.loadSaved(); });
                    cycle("Cape", "Jet logo capes and yours", label(c.cape), () -> { c.cape = next(Textures.list("capes"), c.cape); Textures.loadSaved(); });
                    EditBox name = field("Steal a skin", "Only you see it", "", 16, v -> {});
                    action("Wear that skin", "From the name above", "Steal", () -> Textures.steal(name.getValue().trim()));
                    action("My own skin", "Undo skin changes", "Reset", () -> { c.skin = ""; Textures.loadSaved(); });
                } else {
                    EditBox who = field("Totem player", "Their skin as your totem", "", 16, v -> {});
                    action("Make totem", "Reloads resources", "Apply", () -> Totem.steal(who.getValue().trim()));
                    action("Normal totem", "Put it back", "Reset", () -> Packs.apply("JetTotem", false));
                    toggle("Small totem", "Takes less screen", c.smallTotem, () -> { c.smallTotem ^= true; Packs.smallTotem(c.smallTotem); });
                }
            }
            case "Crosshair" -> {
                cycle("Style", "Built in or your PNGs", label(c.cross), () -> c.cross = next(Extras.choices(Extras.CROSS, "crosshairs"), c.cross));
                cycle("Color", "Crosshair color", JetClient.COLOR_NAMES[c.crossColor], () -> c.crossColor = (c.crossColor + 1) % 7);
                cycle("Size", "Crosshair scale", c.crossSize + "%", () -> c.crossSize = c.crossSize >= 250 ? 50 : c.crossSize + 25);
                action("Export", "Copy as a code", "Copy", Extras::export);
                action("Import", "From a copied code", "Paste", Extras::paste);
            }
            case "World" -> {
                String[] skies = {"Vanilla", "Black", "Purple", "Orange", "Mint", "Rainbow"};
                cycle("Sky color", "Only on your screen", skies[c.sky], () -> c.sky = (c.sky + 1) % skies.length);
                cycle("Weather", "Snow, rain or leaves", Fx.WEATHER[c.weather], () -> c.weather = (c.weather + 1) % 4);
                toggle("Weather in game", "Also while playing", c.weatherInGame, () -> c.weatherInGame ^= true);
            }
            case "PvP" -> {
                pages("Combat", "Highlight");
                if (page == 0) {
                    toggle("Crystal optimizer", "Can get you banned", c.crystalOptimizer, () -> c.crystalOptimizer ^= true);
                    toggle("Anchor optimizer", "Can get you banned", c.anchorOptimizer, () -> c.anchorOptimizer ^= true);
                    toggle("No food particles", "Hides item crumbs", c.noFoodParticles, () -> c.noFoodParticles ^= true);
                    toggle("No explosion particles", "Clearer fights", c.noExplosionParticles, () -> c.noExplosionParticles ^= true);
                } else {
                    toggle("Highlight enemies", "Only ones you can see", c.highlight, () -> c.highlight ^= true);
                    toggle("Players", "Outline players", c.highlightPlayers, () -> c.highlightPlayers ^= true);
                    toggle("Hostile mobs", "Outline monsters", c.highlightMobs, () -> c.highlightMobs ^= true);
                    cycle("Color", "Outline color", JetClient.COLOR_NAMES[c.highlightColor], () -> c.highlightColor = (c.highlightColor + 1) % 7);
                }
            }
            case "Utilities" -> {
                toggle("360 look", "Some servers ban it", c.freelook, () -> c.freelook ^= true);
                cycle("360 mode", "Hold or press", c.lookToggle ? "Press" : "Hold", () -> c.lookToggle ^= true);
                action("360 key", binding ? "Press any key or button" : "Click to change",
                        JetClient.lookKey.getTranslatedKeyMessage().getString(), () -> binding = true);
                toggle("Watch", "Shows the time", c.watch, () -> c.watch ^= true);
                toggle("AirPods", "Chill music", c.airpods, () -> { c.airpods ^= true; Sfx.music(c.airpods); });
                action("Phone", "Camera and games", "Open", () -> minecraft.gui.setScreen(new PhoneScreen()));
            }
            default -> {
                pages("General", "Themes", "Alerts");
                if (page == 0) {
                    toggle("Keyboard sounds", "Aula F75 style", c.keySounds, () -> c.keySounds ^= true);
                    toggle("Click sounds", "Menu clicks", c.sounds, () -> c.sounds ^= true);
                    toggle("Welcome screen", "Says hi when you open Jet", c.welcome, () -> c.welcome ^= true);
                    toggle("Black inventory", "Dark inventory screen", c.blackInventory, () -> c.blackInventory ^= true);
                } else if (page == 1) {
                    for (int i = 0; i < Theme.ALL.length; i++) {
                        int n = i;
                        addRenderableWidget(new JetButton(left + 110 + i % 2 * 154, top + 38 + i / 2 * 29, 150, 26,
                                Theme.ALL[i].name(), c.themeIndex == i, false, () -> {
                            c.themeIndex = n;
                            c.christmas = Theme.ALL[n].name().equals("Christmas");
                            c.save();
                            rebuildWidgets();
                        }).withDot(0xFF000000 | Theme.ALL[i].accent()));
                    }
                } else {
                    toggle("Low health and armor warning", "Red flash and message", c.alerts, () -> c.alerts ^= true);
                    toggle("Totem counter", "How many you carry", c.totems, () -> c.totems ^= true);
                    toggle("Name ping", "Sound when chat says your name", c.namePing, () -> c.namePing ^= true);
                }
            }
        }
    }

    private static int number(String s, int fallback) {
        try { return Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return fallback; }
    }

    private static String label(String s) { return s.isEmpty() ? "Default" : s.replace(".png", ""); }
    private static String next(List<String> list, String current) { return list.get((list.indexOf(current) + 1) % list.size()); }

    private void pages(String... names) {
        for (int i = 0; i < names.length; i++) {
            int n = i;
            addRenderableWidget(new JetButton(left + 414 - (names.length - i) * 56, top + 10, 52, 16, names[i], i == page, false, () -> {
                page = n;
                opened = System.currentTimeMillis() - 90;
                rebuildWidgets();
            }));
        }
    }

    private void card(String title, String desc, Boolean on, String value, Runnable r) {
        addRenderableWidget(new Card(left + 110, row, 304, title, desc, on, value, () -> {
            r.run();
            JetClient.CFG.save();
            rebuildWidgets();
        }));
        row += 29;
    }

    private void toggle(String title, String desc, boolean on, Runnable r) { card(title, desc, on, "", r); }
    private void cycle(String title, String desc, String value, Runnable r) { card(title, desc, null, value, r); }
    private void action(String title, String desc, String button, Runnable r) { card(title, desc, null, button, r); }

    private EditBox field(String title, String desc, String value, int max, Consumer<String> change) {
        labels.add(new String[]{title, desc, String.valueOf(row)});
        EditBox f = new EditBox(font, left + 270, row + 4, 138, 18, Component.literal(title));
        f.setMaxLength(max);
        f.setValue(value);
        f.setResponder(change);
        addRenderableWidget(f);
        row += 29;
        return f;
    }

    private float slide() {
        float p = Math.min(1f, (System.currentTimeMillis() - opened) / 300f);
        return (1 - p) * (1 - p) * (1 - p) * 36;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x70000000);
        g.pose().pushMatrix();
        g.pose().translate(0, slide() / 2);
        JetClient.glass(g, left, top, 104, 236, 0xF4000000 | Theme.current().side(), 0x30FFFFFF);
        JetClient.glass(g, left + 106, top, 314, 236, 0xF4000000 | Theme.current().window(), 0x30FFFFFF);
        Fx.logo(g, left + 8, top + 6, 1);
        g.text(font, JetClient.t("JET"), left + 34, top + 8, 0xFFFFFFFF, false);
        g.text(font, JetClient.t("MODULES"), left + 8, top + 27, 0xFF6C7079, false);
        JetClient.glass(g, left + 5, top + 205, 94, 26, 0x20FFFFFF, 0x20FFFFFF);
        Head.draw(g, left + 10, top + 210, 2);
        g.text(font, JetClient.t(font.plainSubstrByWidth(minecraft.getUser().getName(), 62)), left + 31, top + 214, 0xFFFFFFFF, false);
        if (JetClient.CFG.christmas) {
            Gadgets.santaHat(g, left + 4, top - 3, 1);
            Gadgets.lights(g, left + 110, top + 1, 306);
        }
        g.pose().popMatrix();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.pose().pushMatrix();
        g.pose().translate(slide(), 0);
        for (String[] l : labels) {
            int y = Integer.parseInt(l[2]);
            JetClient.glass(g, left + 110, y, 304, 26, 0x14FFFFFF, 0x18FFFFFF);
            g.text(font, JetClient.t(l[0]), left + 118, y + 4, 0xFFFFFFFF, false);
            g.text(font, JetClient.t(l[1]), left + 118, y + 15, 0xFF8A8F98, false);
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.text(font, JetClient.t(TABS[tab]), left + 114, top + 8, 0xFFFFFFFF, false);
        g.text(font, JetClient.t(ABOUT[tab]), left + 114, top + 20, 0xFF8A8F98, false);
        String status = switch (TABS[tab]) {
            case "Looks" -> page == 0 ? Textures.status : Totem.status;
            case "Crosshair" -> Extras.status;
            case "Scoreboard" -> JetClient.CFG.donutOld ? Donut.status : "";
            case "Stream" -> page == 1 ? TwitchChat.status : Stream.status;
            default -> "";
        };
        g.text(font, JetClient.t(status), left + 114, top + 222, JetClient.accent(), false);
        if (TABS[tab].equals("Crosshair") && !JetClient.CFG.cross.equals("Vanilla")) Extras.crosshair(g, left + 262, top + 204);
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
