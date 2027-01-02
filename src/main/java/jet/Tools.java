package jet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.lang.reflect.Modifier;
import java.nio.file.*;
import java.util.*;

/** Waypoints, compass, CPS, money graph, profiles and the session recap. */
public class Tools {
    public static final String[] PROFILES = {"PvP", "Streaming", "Building", "Chill"};
    public static String status = "";
    public static int deaths;
    public static final long STARTED = System.currentTimeMillis();
    private static final Deque<Long> CLICKS = new ArrayDeque<>();
    private static boolean wasAttack, wasUse, wasDead;

    public static void tick(Minecraft mc) {
        boolean dead = mc.player != null && mc.player.getHealth() <= 0;
        if (dead && !wasDead) deaths++;
        wasDead = dead;
    }

    // ---- waypoints, stored as name;x;y;z;dimension ----
    public static void addWaypoint(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { status = "Join a world first"; return; }
        Config c = JetClient.CFG;
        String clean = name.isBlank() ? "Point " + (c.waypoints.size() + 1) : name.replace(";", "").trim();
        c.waypoints.add(clean + ";" + (int) Math.floor(mc.player.getX()) + ";" + (int) Math.floor(mc.player.getY()) + ";"
                + (int) Math.floor(mc.player.getZ()) + ";" + mc.level.dimension());
        c.waypointOn = c.waypoints.size() - 1;
        status = "Saved " + clean;
    }

    public static String waypointName() {
        Config c = JetClient.CFG;
        return c.waypointOn < 0 || c.waypointOn >= c.waypoints.size() ? "Off" : c.waypoints.get(c.waypointOn).split(";")[0];
    }

    public static void nextWaypoint() {
        Config c = JetClient.CFG;
        c.waypointOn = c.waypointOn >= c.waypoints.size() - 1 ? -1 : c.waypointOn + 1;
    }

    public static void removeWaypoint() {
        Config c = JetClient.CFG;
        if (c.waypointOn >= 0 && c.waypointOn < c.waypoints.size()) c.waypoints.remove(c.waypointOn);
        c.waypointOn = -1;
    }

    /** An arrow that turns towards the chosen waypoint. */
    public static void waypoint(GuiGraphicsExtractor g, Minecraft mc, int w) {
        Config c = JetClient.CFG;
        boolean chosen = c.waypointOn >= 0 && c.waypointOn < c.waypoints.size();
        String[] p = chosen ? c.waypoints.get(c.waypointOn).split(";") : new String[]{"Waypoint", "0", "64", "0", ""};
        double dx = Integer.parseInt(p[1]) + 0.5 - mc.player.getX(), dz = Integer.parseInt(p[3]) + 0.5 - mc.player.getZ();
        double turn = Math.toRadians(Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot());
        JetClient.glass(g, 0, 0, w, 28, JetClient.argb(0x101114, c.hudOpacity), 0x30FFFFFF);
        g.pose().pushMatrix();
        g.pose().translate(15, 14);
        g.pose().rotate((float) turn);
        for (int i = 0; i < 7; i++) g.fill(-i, -8 + i, i + 1, -7 + i, JetClient.accent());
        g.fill(-2, -1, 3, 8, JetClient.accent());
        g.pose().popMatrix();
        boolean here = !chosen || p[4].equals(mc.level.dimension().toString());
        g.text(mc.font, JetClient.t(p[0]), 30, 4, 0xFFFFFFFF, true);
        g.text(mc.font, JetClient.t(here ? (int) Math.hypot(dx, dz) + " blocks" : "Other dimension"), 30, 16, 0xFFB8BEC8, true);
    }

    public static void compass(GuiGraphicsExtractor g, Minecraft mc, int w) {
        String[] names = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        JetClient.glass(g, 0, 0, w, 18, JetClient.argb(0x101114, JetClient.CFG.hudOpacity), 0x30FFFFFF);
        float yaw = ((mc.player.getYRot() % 360) + 360) % 360;
        for (int deg = 0; deg < 360; deg += 15) {
            float diff = ((deg - yaw + 540) % 360) - 180;
            if (Math.abs(diff) > 75) continue;
            int x = w / 2 + (int) (diff * (w / 2 - 8) / 75);
            if (deg % 45 == 0) g.centeredText(mc.font, JetClient.t(names[deg / 45]), x, 5, deg % 90 == 0 ? 0xFFFFFFFF : 0xFF8A90A0);
            else g.fill(x, 7, x + 1, 11, 0x60FFFFFF);
        }
        g.fill(w / 2, 1, w / 2 + 1, 4, JetClient.accent());
    }

    public static void cps(GuiGraphicsExtractor g, Minecraft mc, int w) {
        boolean attack = mc.options.keyAttack.isDown(), use = mc.options.keyUse.isDown();
        long now = System.currentTimeMillis();
        if (attack && !wasAttack) CLICKS.add(now);
        if (use && !wasUse) CLICKS.add(now);
        wasAttack = attack;
        wasUse = use;
        while (!CLICKS.isEmpty() && now - CLICKS.peek() > 1000) CLICKS.poll();
        JetClient.glass(g, 0, 0, w, 14, JetClient.argb(0x101114, JetClient.CFG.hudOpacity), 0x30FFFFFF);
        g.text(mc.font, JetClient.t("CPS  " + CLICKS.size()), 6, 3, 0xFFFFFFFF, true);
    }

    /** Line graph of your money this session, with the savings goal underneath. */
    public static void graph(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        var font = Minecraft.getInstance().font;
        JetClient.round(g, x, y, w, h, 7, 0x40000000, 0x24FFFFFF);
        List<double[]> points = Money.history();
        double now = Money.current(), goal = Money.parse(JetClient.CFG.goalMoney);
        g.text(font, JetClient.t(now < 0 ? "No money read yet" : "$" + Money.format(now)), x + 8, y + 7, 0xFF4CE08A, false);
        g.text(font, JetClient.t(Money.session()), x + 8, y + 19, 0xFFB8BEC8, false);
        if (points.size() > 1) {
            double low = points.stream().mapToDouble(p -> p[1]).min().orElse(0), high = points.stream().mapToDouble(p -> p[1]).max().orElse(1);
            int base = y + h - 24, tall = h - 56, each = Math.max(1, (w - 16) / points.size());
            for (int i = 0; i < points.size() && 8 + i * each < w - 8; i++) {
                int bar = (int) ((points.get(i)[1] - low) / Math.max(1, high - low) * tall);
                g.fill(x + 8 + i * each, base - bar - 2, x + 8 + i * each + Math.max(1, each - 1), base, 0x504CE08A);
                g.fill(x + 8 + i * each, base - bar - 2, x + 8 + i * each + Math.max(1, each - 1), base - bar, 0xFF4CE08A);
            }
        }
        if (goal > 0) goalBar(g, x + 8, y + h - 16, w - 16, now, goal);
    }

    public static void goalBar(GuiGraphicsExtractor g, int x, int y, int w, double now, double goal) {
        float done = (float) Math.max(0, Math.min(1, now / goal));
        g.fill(x, y + 10, x + w, y + 13, 0x40FFFFFF);
        g.fill(x, y + 10, x + (int) (w * done), y + 13, 0xFF4CE08A);
        g.text(Minecraft.getInstance().font, JetClient.t("Goal $" + Money.format(goal) + "  " + (int) (done * 100) + "%"), x, y, 0xFFD8DCE4, false);
    }

    public static void recap(GuiGraphicsExtractor g, int x, int y, int w) {
        var font = Minecraft.getInstance().font;
        JetClient.round(g, x, y, w, 150, 10, 0x50000000, JetClient.accent());
        Head.draw(g, x + 12, y + 12, 3);
        g.text(font, JetClient.t(Minecraft.getInstance().getUser().getName()), x + 44, y + 14, 0xFFFFFFFF, false);
        g.text(font, JetClient.t("Session recap"), x + 44, y + 26, JetClient.accent(), false);
        long minutes = (System.currentTimeMillis() - STARTED) / 60000;
        String[][] rows = {{"Played", minutes / 60 + "h " + minutes % 60 + "m"}, {"Deaths", String.valueOf(deaths)},
                {"Money", Money.current() < 0 ? "not read" : "$" + Money.format(Money.current())},
                {"Made", Money.session().replace("Session ", "")}, {"Waypoints", String.valueOf(JetClient.CFG.waypoints.size())}};
        for (int i = 0; i < rows.length; i++) {
            int ry = y + 48 + i * 19;
            g.fill(x + 12, ry + 13, x + w - 12, ry + 14, 0x20FFFFFF);
            g.text(font, JetClient.t(rows[i][0]), x + 12, ry + 2, 0xFF9AA0AC, false);
            g.text(font, JetClient.t(rows[i][1]), x + w - 12 - font.width(JetClient.t(rows[i][1])), ry + 2, 0xFFFFFFFF, false);
        }
    }

    // ---- profiles: your setup, never your API key ----
    private static Path file(String name) { return Config.DIR.resolve("profiles").resolve(name + ".json"); }

    public static boolean saved(String name) { return Files.exists(file(name)); }

    public static void save(String name) {
        try {
            Gson gson = new GsonBuilder().create();
            var json = gson.toJsonTree(JetClient.CFG).getAsJsonObject();
            json.remove("donutKey");
            Files.createDirectories(file(name).getParent());
            Files.writeString(file(name), json.toString());
            status = "Saved " + name;
        } catch (Exception e) { status = "Could not save " + name; }
    }

    public static void load(String name) {
        try {
            Config from = new Gson().fromJson(Files.readString(file(name)), Config.class);
            for (var field : Config.class.getFields()) {
                String f = field.getName();
                if (Modifier.isStatic(field.getModifiers()) || f.equals("donutKey") || f.equals("version") || f.equals("waypoints")) continue;
                field.set(JetClient.CFG, field.get(from));
            }
            Textures.loadSaved();
            status = name + " loaded";
        } catch (Exception e) { status = "Save " + name + " first"; }
    }
}
