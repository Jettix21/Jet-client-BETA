package jet;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;

public class Config {
    public boolean fps = true, armor = true, saturation = true, keys = true;
    public boolean freelook = true, blackInventory = true;
    public boolean scoreboardHidden = false, showText = false, showSubs = false, showSong = true;
    public int sbX = 0, sbY = 0, sbScale = 100;
    public int keyAlpha = 50, hudOpacity = 55, keyCorner = 0;
    public int sbOpacity = 40;
    public String theme = "B6FF1A";
    public boolean sounds = true, lookToggle = false, ownSlim = false;
    public String cross = "Vanilla", cursor = "Off";
    public int crossColor = 0, crossSize = 100, cursorColor = 0, cursorSize = 100, overlay = 0, overlayStrength = 50, cosmeticColor = 1;
    public java.util.List<String> cosmetics = new java.util.ArrayList<>();
    public boolean donutOld = false;
    public boolean christmas = true, keySounds = false, motionBlur = false, watch = false, airpods = false;
    public int blurStrength = 50;
    public boolean crystalOptimizer = false, anchorOptimizer = false, noFoodParticles = false, noExplosionParticles = false, smallTotem = false;
    public String font = "Minecraft", background = "Glossy black";
    public boolean highlight = false, highlightPlayers = true, highlightMobs = false, fontWholeGame = false;
    public int highlightColor = 3, keyStyle = 0;
    public boolean sbClear = false, streamTimer = false, packCard = false, brb = false;
    public String donutKey = "", handle = "", prize = "$1M", keyword = "!join";
    public int minutes = 5, goal = 1000;
    public boolean ping = true, coords = false, sprint = false, sbHead = true, chatOverlay = false;
    public String twitch = "";
    public int seconds = 120, version = 0;
    public java.util.Map<String, int[]> positions = new java.util.HashMap<>();
    public int themeIndex = 0;
    public boolean welcome = true, totems = true, alerts = true, namePing = false, autoBal = false;
    public boolean sbRound = true, sbThemed = false, seeThrough = false, ambient = true, menuSnow = true, lights = true;
    public String[] custom = {"4C9CFF", "B26CFF", "2FE0C0", "FF6AAE"};
    public String[] plushies = {"DrDonut", "Farex", "Jettism", "Dream", "Technoblade", "GeorgeNotFound", "Skeppy", "ImJettix"};
    public int plushOn = -1;
    public boolean moneyRain = true, moods = true, deathMarker = true;
    public String design = "";
    public boolean privacy = false, compass = false, cps = false, moneyHud = false;
    public String goalMoney = "100M";
    public java.util.List<String> waypoints = new java.util.ArrayList<>();
    public int waypointOn = -1;
    public boolean cockpit = false;
    public int trail = 0;
    public boolean chroma = false, stars = true;
    public int weather = 1;
    public boolean weatherInGame = false;
    public int menuStyle = 0, fpsSize = 100, infoSize = 100, armorSize = 100, keySize = 100;
    public String sbColor = "000000", sbTitleColor = "000000", sbTextColor = "";
    public boolean sbNumbers = true, sbBorder = false;
    public int sky = 0, time = 0, textColor = 0, textSize = 100;
    public String text = "Jet Client", skin = "", cape = "";
    public boolean slim = false;
    public String ytChannel = "", ytKey = "", spotifyId = "", spotifyRefresh = "";

    public static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("jetclient");

    static Config load() {
        try {
            Files.createDirectories(DIR.resolve("skins"));
            Files.createDirectories(DIR.resolve("capes"));
            Files.createDirectories(DIR.resolve("crosshairs"));
            Files.createDirectories(DIR.resolve("cursors"));
            Files.createDirectories(DIR.resolve("sounds"));
            Files.createDirectories(DIR.resolve("backgrounds"));
            Path f = DIR.resolve("config.json");
            if (Files.exists(f)) {
                Config c = new GsonBuilder().create().fromJson(Files.readString(f), Config.class);
                if (c != null) {
                    if (c.version < 28) { // first run of 2.8: keyboard sounds on, removed features off
                        c.keySounds = true;
                        c.keyStyle = 0;
                        c.motionBlur = false;
                        c.showText = false;
                        c.overlay = 0;
                        c.version = 28;
                        c.save();
                    }
                    if (c.version < 29) {
                        c.themeIndex = c.christmas ? 10 : 0;
                        c.keyStyle = 0;
                        c.version = 29;
                        c.save();
                    }
                    if (c.version < 30) {
                        c.themeIndex = c.themeIndex == 10 ? 6 : 2;
                        c.christmas = c.themeIndex == 6;
                        c.version = 30;
                        c.save();
                    }
                    return c;
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
        Config fresh = new Config();
        fresh.keySounds = true;
        fresh.version = 29;
        fresh.themeIndex = 6;
        fresh.version = 30;
        return fresh;
    }

    public void save() {
        try {
            Files.writeString(DIR.resolve("config.json"), new GsonBuilder().setPrettyPrinting().create().toJson(this));
        } catch (Exception e) { e.printStackTrace(); }
    }
}
