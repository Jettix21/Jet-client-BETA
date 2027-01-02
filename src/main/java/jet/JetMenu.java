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
    private static final String[] TABS = {"Home", "HUD", "Scoreboard", "Stream", "Looks", "Plushies", "Themes", "Crosshair", "World", "PvP", "Utilities", "Extras", "Tools", "Settings"};
    private static final String[] ABOUT = {"Welcome back", "What you see while playing", "Your sidebar, your way", "Tools for going live",
            "Skins, capes and totem", "Soft toys from any skin", "Colors and effects", "Aim in style", "Sky and weather", "Check server rules first", "Gadgets and 360 look", "Fun things to make yours", "Things that help you play", "Theme and sounds"};
    private static final String[][] ICONS = {
            ic("...#...", "..###..", ".#####.", "#######", ".##.##."),
            ic("#######", "#.....#", "#.....#", "#######", "..###.."), ic("#.#####", ".......", "#.#####", ".......", "#.#####"),
            ic("#.....#", "#.###.#", "#.###.#", "#.###.#", "#.....#"), ic("#######", "#######", ".#####.", ".#####.", ".##.##."),
            ic(".#...#.", "#######", "#.###.#", "#######", ".#...#."), ic(".####..", "#.#..#.", "###.###", "#....#.", ".####.."),
            ic("...#...", "...#...", "##...##", "...#...", "...#..."), ic("..##...", ".####..", "######.", "#######", "......."),
            ic("#....##", ".#..##.", "..###..", "..###..", ".#...#."), ic("#######", "#.#.#.#", "#######", "#.#.#.#", "#######"),
            ic("...#...", "..###..", "#######", ".#####.", ".##.##."),
            ic("##...##", "###.###", ".#####.", "..###..", ".##.##."),
            ic("..###..", ".#.#.#.", "###.###", ".#.#.#.", "..###..")};

    private static String[] ic(String... rows) { return rows; }

    private static int tab = 0, page = 0;
    /** When the current tab appeared, for the card entrance. */
    public static long shownAt;
    private final long born = System.currentTimeMillis();
    private final Screen parent;
    private long opened = System.currentTimeMillis();
    private int left, top, row;
    private boolean binding;
    private final List<String[]> labels = new ArrayList<>();

    public JetMenu(Screen parent) {
        super(Component.literal("Jet Menu"));
        this.parent = parent;
    }

    private float k = 1;
    private int vw, vh, pw, ph, cx, cw;
    private Widgets.Slider held;
    private int mouse, mouseDown;
    private final boolean[] cells = new boolean[225];

    @Override
    protected void init() {
        k = Math.max(0.45f, Math.min(1f, height / 380f)); // draw finer than the game's GUI scale
        vw = (int) (width / k);
        vh = (int) (height / k);
        pw = Math.min(vw - 16, 620);
        ph = Math.min(vh - 16, 350);
        left = (vw - pw) / 2;
        top = (vh - ph) / 2;
        cx = left + 138;
        cw = pw - 146;
        row = top + 72;
        held = null;
        labels.clear();
        shownAt = opened;
        String saved = JetClient.CFG.design;
        for (int i = 0; i < 225; i++) cells[i] = saved.length() == 225 && saved.charAt(i) == '1';
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            addRenderableWidget(new JetButton(left + 8, top + 50 + i * 18, 118, 16, TABS[i], i == tab, true, () -> {
                tab = n;
                page = 0;
                binding = false;
                Textures.status = Extras.status = "";
                opened = System.currentTimeMillis();
                rebuildWidgets();
            }).withIcon(ICONS[i]));
        }
        addRenderableWidget(new JetButton(left + pw - 92, top + 12, 80, 18, "Move HUD", false, false,
                () -> minecraft.gui.setScreen(new HudEditScreen(this))));
        Config c = JetClient.CFG;
        switch (TABS[tab]) {
            case "Home" -> {
                String[] names = {"Keystrokes", "FPS", "Compass", "Cockpit", "Privacy", "Key sounds", "Money rain", "CPS"};
                boolean[] states = {c.keys, c.fps, c.compass, c.cockpit, c.privacy, c.keySounds, c.moneyRain, c.cps};
                Runnable[] flips = {() -> c.keys ^= true, () -> c.fps ^= true, () -> c.compass ^= true, () -> c.cockpit ^= true,
                        () -> c.privacy ^= true, () -> c.keySounds ^= true, () -> c.moneyRain ^= true, () -> c.cps ^= true};
                int each = cw / 4;
                for (int i = 0; i < names.length; i++) {
                    Runnable flip = flips[i];
                    addRenderableWidget(new JetButton(cx + i % 4 * each, top + 202 + i / 4 * 28, each - 6, 24,
                            names[i] + (states[i] ? "  ON" : ""), states[i], false, () -> {
                        flip.run();
                        c.save();
                        rebuildWidgets();
                    }));
                }
                EditBox search = new EditBox(font, cx, top + 266, cw - 80, 20, Component.literal("Search"));
                search.setMaxLength(30);
                search.setHint(JetClient.t("Search: cape, sky, giveaway..."));
                addRenderableWidget(search);
                addRenderableWidget(new JetButton(cx + cw - 74, top + 266, 74, 20, "Go", false, false, () -> {
                    String found = Home.find(search.getValue());
                    for (int i = 0; i < TABS.length; i++)
                        if (TABS[i].equals(found)) {
                            tab = i;
                            page = 0;
                            opened = System.currentTimeMillis();
                            rebuildWidgets();
                        }
                }));
            }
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
                pages("Style", "Connect", "Layout");
                cw = cw - 170;
                if (page == 0) {
                    toggle("Donut SMP scoreboard", "Money, shards, kills and more", c.donutOld, () -> c.donutOld ^= true);
                    slider("Size", "Bigger or smaller", 60, 160, c.sbScale, v -> c.sbScale = v);
                    toggle("Rounded corners", "Smooth box", c.sbRound, () -> c.sbRound ^= true);
                    toggle("Player head", "Your head by your name", c.sbHead, () -> c.sbHead ^= true);
                    cycle("Background", "Default, theme or clear", c.sbClear ? "Clear" : c.sbThemed ? "Theme" : "Default", () -> {
                        if (c.sbClear) { c.sbClear = false; c.sbThemed = false; }
                        else if (c.sbThemed) c.sbClear = true;
                        else c.sbThemed = true;
                    });
                    toggle("Hide scoreboard", "Turn the sidebar off", c.scoreboardHidden, () -> c.scoreboardHidden ^= true);
                } else if (page == 1) {
                    action("Get key", "Runs /api on Donut SMP", "Get", Donut::requestKey);
                    action(c.donutKey.isEmpty() ? "Paste key" : "Key saved", "Never show it on stream", "Paste", () -> {
                        String clip = minecraft.keyboardHandler.getClipboard().trim();
                        if (!clip.isEmpty() && !clip.contains(" ")) c.donutKey = clip;
                        Donut.fetch();
                    });
                    action("Refresh now", "Ask Donut for your stats", "Refresh", Donut::fetch);
                    action("No key? Use /bal", "Money only", "Check", Donut::checkBalance);
                    action("Scoreboard text", "Copy it if something is missing", "Copy", () -> minecraft.keyboardHandler.setClipboard(Donut.lastRaw));
                } else {
                    slider("Opacity", "Background strength", 0, 100, c.sbOpacity, v -> c.sbOpacity = v);
                    slider("Left and right", "Distance from the edge", -300, 0, c.sbX, v -> c.sbX = v);
                    slider("Up and down", "From the middle", -100, 100, c.sbY, v -> c.sbY = v);
                    field("Background hex", "For Default", c.sbColor, 7, v -> c.sbColor = v);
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
            case "Plushies" -> {
                int each = cw / 4;
                for (int i = 0; i < c.plushies.length; i++) {
                    int n = i, x = cx + i % 4 * each, y = top + 150 + i / 4 * 104;
                    EditBox box = new EditBox(font, x + 6, y, each - 14, 16, Component.literal("Username"));
                    box.setMaxLength(16);
                    box.setValue(c.plushies[i]);
                    box.setResponder(v -> { if (v.matches("[A-Za-z0-9_]{3,16}")) c.plushies[n] = v; });
                    addRenderableWidget(box);
                    addRenderableWidget(new JetButton(x + 6, y + 18, each - 14, 14, c.plushOn == i ? "On screen" : "Show",
                            c.plushOn == i, false, () -> {
                        c.plushOn = c.plushOn == n ? -1 : n;
                        c.save();
                        rebuildWidgets();
                    }));
                }
            }
            case "Themes" -> {
                pages("Colors", "Effects");
                if (page == 0) {
                    int each = cw / 4;
                    for (int i = 0; i < Theme.COUNT; i++) {
                        int n = i;
                        addRenderableWidget(new Widgets.ThemeTile(cx + i % 4 * each, top + 72 + i / 4 * 62, each - 6, 56, i, () -> {
                            c.themeIndex = n;
                            c.christmas = Theme.get(n).name().equals("Christmas");
                            c.save();
                            rebuildWidgets();
                        }));
                    }
                    if (c.themeIndex >= 8) {
                        row = top + 262;
                        field("Custom color", "Hex, e.g. 4C9CFF", c.custom[c.themeIndex - 8], 7, v -> c.custom[c.themeIndex - 8] = v);
                    }
                } else {
                    toggle("See-through menu", "Show the game behind", c.seeThrough, () -> c.seeThrough ^= true);
                    toggle("Ambient background", "Slow glowing colors", c.ambient, () -> c.ambient ^= true);
                    toggle("Falling snow", "Inside the menu", c.menuSnow, () -> c.menuSnow ^= true);
                    toggle("String lights", "Along the top and bottom", c.lights, () -> c.lights ^= true);
                    toggle("Constellation", "Drifting stars behind the menu", c.stars, () -> c.stars ^= true);
                    toggle("Rainbow accent", "Colors that slowly change", c.chroma, () -> c.chroma ^= true);
                }
            }
            case "Extras" -> {
                pages("Living", "Draw");
                if (page == 0) {
                    toggle("Plushie moods", "Jumps, trembles and dances", c.moods, () -> c.moods ^= true);
                    cycle("Plushie on screen", "Your little buddy", c.plushOn < 0 ? "Off" : c.plushies[c.plushOn],
                            () -> c.plushOn = c.plushOn >= c.plushies.length - 1 ? -1 : c.plushOn + 1);
                    toggle("Money rain", "Coins fall when you earn", c.moneyRain, () -> c.moneyRain ^= true);
                    toggle("Death finder", "Where you last died", c.deathMarker, () -> c.deathMarker ^= true);
                    toggle("Jet cockpit", "Speed, height and elytra", c.cockpit, () -> c.cockpit ^= true);
                    cycle("Jet trail", "Behind you, only you see it", Flight.TRAILS[c.trail], () -> c.trail = (c.trail + 1) % Flight.TRAILS.length);
                } else {
                    addRenderableWidget(new Widgets.Painter(cx, top + 72, cells,
                            () -> new int[]{mouse, mouseDown}, () -> Extras.saveDesign(cells)));
                    addRenderableWidget(new JetButton(cx + 180, top + 72, 110, 20, "Color: " + JetClient.COLOR_NAMES[c.crossColor], false, false, () -> {
                        c.crossColor = (c.crossColor + 1) % 7;
                        Extras.saveDesign(cells);
                        rebuildWidgets();
                    }));
                    addRenderableWidget(new JetButton(cx + 180, top + 96, 110, 20, "Clear", false, false, () -> {
                        java.util.Arrays.fill(cells, false);
                        Extras.saveDesign(cells);
                    }));
                }
            }
            case "Tools" -> {
                pages("Map", "Money", "Profiles", "Recap");
                if (page == 0) {
                    EditBox name = field("New waypoint", "Name it, then save", "", 20, v -> {});
                    action("Save where you stand", "Adds a waypoint here", "Save", () -> Tools.addWaypoint(name.getValue()));
                    cycle("Follow", "Arrow on screen", Tools.waypointName(), Tools::nextWaypoint);
                    action("Delete the followed one", "Removes it for good", "Delete", Tools::removeWaypoint);
                    toggle("Compass bar", "Top of the screen", c.compass, () -> c.compass ^= true);
                    toggle("CPS counter", "Clicks per second", c.cps, () -> c.cps ^= true);
                    toggle("Privacy mode", "Hides coordinates on screen", c.privacy, () -> c.privacy ^= true);
                } else if (page == 1) {
                    field("Savings goal", "For example 500M", c.goalMoney, 10, v -> c.goalMoney = v);
                    toggle("Goal bar on screen", "Needs your money read", c.moneyHud, () -> c.moneyHud ^= true);
                } else if (page == 2) {
                    for (String profile : Tools.PROFILES) {
                        addRenderableWidget(new JetButton(cx + cw - 130, row + 7, 60, 18, "Save", false, false, () -> {
                            Tools.save(profile);
                            rebuildWidgets();
                        }));
                        addRenderableWidget(new JetButton(cx + cw - 66, row + 7, 58, 18, "Load", false, false, () -> {
                            Tools.load(profile);
                            JetClient.CFG.save();
                            rebuildWidgets();
                        }));
                        labels.add(new String[]{profile, Tools.saved(profile) ? "Saved" : "Empty", String.valueOf(row), String.valueOf(cw)});
                        row += 36;
                    }
                }
            }
            default -> {
                pages("General", "Alerts");
                if (page == 0) {
                    toggle("Keyboard sounds", "Aula F75", c.keySounds, () -> c.keySounds ^= true);
                    toggle("Click sounds", "Menu clicks", c.sounds, () -> c.sounds ^= true);
                    toggle("Welcome screen", "Says hi when you open Jet", c.welcome, () -> c.welcome ^= true);
                    toggle("Black inventory", "Dark inventory screen", c.blackInventory, () -> c.blackInventory ^= true);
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
            addRenderableWidget(new JetButton(left + pw - 8 - (names.length - i) * 62, top + 46, 58, 18, names[i], i == page, false, () -> {
                page = n;
                opened = System.currentTimeMillis() - 90;
                rebuildWidgets();
            }));
        }
    }

    private void card(String title, String desc, Boolean on, String value, Runnable r) {
        addRenderableWidget(new Card(cx, row, cw, title, desc, on, value, () -> {
            r.run();
            JetClient.CFG.save();
            rebuildWidgets();
        }));
        row += 36;
    }

    private void toggle(String title, String desc, boolean on, Runnable r) { card(title, desc, on, "", r); }
    private void cycle(String title, String desc, String value, Runnable r) { card(title, desc, null, value, r); }
    private void action(String title, String desc, String button, Runnable r) { card(title, desc, null, button, r); }

    private void slider(String title, String desc, int min, int max, int value, java.util.function.IntConsumer set) {
        addRenderableWidget(new Widgets.Slider(cx, row, cw, title, desc, min, max, value, set, s -> {
            held = s;
            s.drag(mouse);
        }));
        row += 36;
    }

    private EditBox field(String title, String desc, String value, int max, Consumer<String> change) {
        labels.add(new String[]{title, desc, String.valueOf(row), String.valueOf(cw)});
        EditBox f = new EditBox(font, cx + cw - 128, row + 7, 120, 18, Component.literal(title));
        f.setMaxLength(max);
        f.setValue(value);
        f.setResponder(change);
        addRenderableWidget(f);
        row += 36;
        return f;
    }

    private float slide() {
        float p = Math.min(1f, (System.currentTimeMillis() - opened) / 300f);
        return (1 - p) * (1 - p) * (1 - p) * 36;
    }

    private void text(GuiGraphicsExtractor g, String s, int x, int y, int color) {
        g.text(font, JetClient.t(s), x, y, color, false);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Config c = JetClient.CFG;
        Theme t = Theme.current();
        g.fill(0, 0, width, height, c.seeThrough ? 0x30000000 : 0x90000000);
        g.pose().pushMatrix();
        g.pose().scale(k, k);
        JetClient.uiScale = k;
        float in = Math.min(1f, (System.currentTimeMillis() - born) / 260f);
        float pop = 0.92f + 0.08f * (1 - (1 - in) * (1 - in) * (1 - in));
        g.pose().translate(left + pw / 2f, top + ph / 2f);
        g.pose().scale(pop, pop);
        g.pose().translate(-(left + pw / 2f), -(top + ph / 2f));
        int alpha = (c.seeThrough ? 0xB0 : 0xFA) << 24;
        JetClient.round(g, left, top, pw, ph, 14, alpha | t.window(), 0x28FFFFFF);
        if (c.ambient) { // soft breathing glow
            int glow = (int) (22 + 10 * Math.sin(System.currentTimeMillis() / 1500.0));
            g.fillGradient(left + 10, top + 10, left + pw - 10, top + ph / 2, glow << 24 | t.accent(), t.accent());
            g.fillGradient(left + 10, top + ph / 2, left + pw - 10, top + ph - 10, t.deep(), glow << 24 | t.deep());
        }
        if (c.stars) Home.constellation(g, left + 134, top + 40, pw - 140, ph - 48);
        JetClient.round(g, left + 4, top + 4, 126, ph - 8, 11, 0xC0000000 | t.side(), 0x20FFFFFF);
        JetClient.round(g, cx - 2, top + 8, cw + 4, 28, 9, 0x70000000 | t.side(), 0x30000000 | t.accent());
        text(g, "Hello, " + minecraft.getUser().getName(), cx + 10, top + 18, 0xFFFFFFFF);
        Fx.logo(g, left + 14, top + 12, 1);
        text(g, "JET", left + 42, top + 17, 0xFFFFFFFF);
        text(g, "MODULES", left + 14, top + 40, 0xFF7C8294);
        JetClient.round(g, left + 10, top + ph - 40, 114, 32, 8, 0x1CFFFFFF, 0x20FFFFFF);
        Head.draw(g, left + 16, top + ph - 33, 2);
        text(g, font.plainSubstrByWidth(minecraft.getUser().getName(), 70), left + 38, top + ph - 34, 0xFFFFFFFF);
        text(g, "Member", left + 38, top + ph - 22, 0xFF7C8294);
        JetClient.round(g, left + 111, top + ph - 27, 6, 6, 3, 0xFF3BE38A, 0);
        if (c.christmas) Gadgets.santaHat(g, left + 9, top + 5, 1);
        JetClient.uiScale = 1;
        g.pose().popMatrix();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Config c = JetClient.CFG;
        int mx = (int) (mouseX / k), my = (int) (mouseY / k);
        mouse = mx;
        if (held != null) held.drag(mx);
        g.pose().pushMatrix();
        g.pose().scale(k, k);
        JetClient.uiScale = k;
        g.pose().pushMatrix();
        g.pose().translate(slide(), 0);
        for (String[] l : labels) {
            int y = Integer.parseInt(l[2]);
            JetClient.round(g, cx, y, Integer.parseInt(l[3]), 32, 7, 0x18FFFFFF, 0x1CFFFFFF);
            text(g, l[0], cx + 9, y + 6, 0xFFFFFFFF);
            text(g, l[1], cx + 9, y + 19, 0xFF8A90A0);
        }
        super.extractRenderState(g, mx, my, delta);
        text(g, TABS[tab], cx + 2, top + 44, 0xFFFFFFFF);
        text(g, ABOUT[tab], cx + 2, top + 57, 0xFF8A90A0);
        if (TABS[tab].equals("Home")) Home.draw(g, cx, top + 72, cw);
        if (TABS[tab].equals("Scoreboard")) {
            int px = left + pw - 172;
            JetClient.round(g, px, top + 72, 164, ph - 100, 9, 0x50000000, 0x28FFFFFF);
            text(g, "Preview", px + 8, top + 79, 0xFFD8DCE4);
            Donut.preview(g, px + 82, top + 72 + (ph - 100) / 2 + 6);
        }
        if (TABS[tab].equals("Tools") && page == 1) Tools.graph(g, cx, top + 150, cw, Math.min(130, ph - 175));
        if (TABS[tab].equals("Tools") && page == 3) Tools.recap(g, cx + cw / 2 - 110, top + 76, 220);
        if (TABS[tab].equals("Plushies")) {
            int each = cw / 4;
            for (int i = 0; i < c.plushies.length; i++) {
                int x = cx + i % 4 * each, y = top + 72 + i / 4 * 104;
                JetClient.round(g, x, y, each - 6, 114 - 14, 9, c.plushOn == i ? 0x30FFFFFF : 0x14FFFFFF, 0x20FFFFFF);
                float bob = (float) Math.sin(System.currentTimeMillis() / 380.0 + i) * 2;
                Plushie.draw(g, c.plushies[i], x + (each - 6) / 2f - 21, y + 8 + bob, 1.8f);
                String state = Plushie.state(c.plushies[i]);
                if (!state.isEmpty()) text(g, state, x + 8, y + 64, 0xFFB0B6C4);
            }
        }
        String status = switch (TABS[tab]) {
            case "Looks" -> page == 0 ? Textures.status : Totem.status;
            case "Plushies" -> "Type any username. Plushies show only on your screen.";
            case "Crosshair", "Extras" -> Extras.status;
            case "Tools" -> Tools.status;
            case "Scoreboard" -> Donut.status;
            case "Stream" -> page == 1 ? TwitchChat.status : Stream.status;
            default -> "";
        };
        text(g, status, cx + 2, top + ph - 18, JetClient.accent());
        if (TABS[tab].equals("Crosshair") && !c.cross.equals("Vanilla")) Extras.crosshair(g, cx + cw - 30, top + ph - 30);
        g.pose().popMatrix();
        if (c.lights) {
            Gadgets.lights(g, left + 6, top - 2, pw - 12);
            Gadgets.lights(g, left + 6, top + ph - 5, pw - 12);
        }
        if (c.menuSnow) {
            double time = System.currentTimeMillis() % 600000 / 1000.0;
            for (int i = 0; i < 30; i++) {
                int sx = left + Math.floorMod((int) (i * 149 + Math.sin(time + i) * 8), pw), sy = top + (int) ((time * (10 + i % 9) + i * 83) % ph);
                g.fill(sx, sy, sx + 2, sy + 2, 0x90FFFFFF);
            }
        }
        JetClient.uiScale = 1;
        g.pose().popMatrix();
    }

    private MouseButtonEvent scaled(MouseButtonEvent e) {
        return new MouseButtonEvent(e.x() / k, e.y() / k, e.buttonInfo());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (held != null) {
            held = null;
            JetClient.CFG.save();
        }
        return super.mouseReleased(scaled(event));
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
        if (!binding) {
            mouse = (int) (event.x() / k);
            mouseDown = (int) (event.y() / k);
            return super.mouseClicked(scaled(event), doubleClick);
        }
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
