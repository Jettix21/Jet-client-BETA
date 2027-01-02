package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Every on-screen element. Each one can be dragged in the position editor. */
public class Hud {
    public static final String[] IDS = {"stats", "food", "coords", "armor", "keys", "chat", "subs", "clock", "totems", "plush", "death", "waypoint", "compass", "cps", "money", "cockpit"};
    public static int[] lastDeath;
    /** Last drawn area of each element: x, y, width, height. */
    public static final Map<String, int[]> BOUNDS = new HashMap<>();

    private static boolean on(String id) {
        Config c = JetClient.CFG;
        return switch (id) {
            case "stats" -> c.fps || c.ping;
            case "food" -> c.saturation;
            case "coords" -> c.coords && !c.privacy;
            case "armor" -> c.armor;
            case "keys" -> c.keys;
            case "chat" -> c.chatOverlay && !c.twitch.isBlank();
            case "subs" -> c.showSubs;
            case "totems" -> c.totems;
            case "plush" -> c.plushOn >= 0;
            case "death" -> c.deathMarker && lastDeath != null && !c.privacy;
            case "waypoint" -> c.waypointOn >= 0 && c.waypointOn < c.waypoints.size();
            case "compass" -> c.compass;
            case "cps" -> c.cps;
            case "cockpit" -> c.cockpit;
            case "money" -> c.moneyHud && Money.current() >= 0;
            default -> c.streamTimer;
        };
    }

    private static int[] size(String id) {
        return switch (id) {
            case "stats" -> new int[]{104, 30};
            case "food" -> new int[]{96, 14};
            case "coords" -> new int[]{130, 14};
            case "armor" -> new int[]{44, 72};
            case "keys" -> new int[]{64, 86};
            case "chat" -> new int[]{150, 72};
            case "subs" -> new int[]{92, 26};
            case "totems" -> new int[]{36, 20};
            case "plush" -> new int[]{60, 68};
            case "death" -> new int[]{150, 26};
            case "waypoint" -> new int[]{110, 28};
            case "compass" -> new int[]{160, 18};
            case "cps" -> new int[]{48, 14};
            case "cockpit" -> new int[]{134, 54};
            case "money" -> new int[]{120, 26};
            default -> new int[]{62, 14};
        };
    }

    private static int[] spot(String id) {
        return switch (id) { // default position in thousandths of the screen
            case "stats" -> new int[]{8, 10};
            case "food" -> new int[]{8, 150};
            case "coords" -> new int[]{8, 220};
            case "armor" -> new int[]{8, 320};
            case "keys" -> new int[]{990, 800};
            case "chat" -> new int[]{8, 700};
            case "subs" -> new int[]{990, 20};
            case "totems" -> new int[]{640, 930};
            case "plush" -> new int[]{300, 900};
            case "death" -> new int[]{8, 550};
            case "waypoint" -> new int[]{500, 90};
            case "compass" -> new int[]{310, 5};
            case "cps" -> new int[]{8, 270};
            case "cockpit" -> new int[]{220, 820};
            case "money" -> new int[]{8, 470};
            default -> new int[]{990, 170};
        };
    }

    private static int percent(String id) {
        Config c = JetClient.CFG;
        return switch (id) {
            case "keys" -> c.keySize;
            case "armor" -> c.armorSize;
            case "stats" -> c.fpsSize;
            default -> 100;
        };
    }

    public static void draw(GuiGraphicsExtractor g, boolean editing) {
        Minecraft mc = Minecraft.getInstance();
        for (String id : IDS) {
            if (!on(id) && !editing) continue;
            int[] at = JetClient.CFG.positions.getOrDefault(id, spot(id)), s = size(id);
            float scale = percent(id) / 100f;
            int w = Math.round(s[0] * scale), h = Math.round(s[1] * scale);
            int x = Math.max(0, Math.min(g.guiWidth() - w, at[0] * g.guiWidth() / 1000));
            int y = Math.max(0, Math.min(g.guiHeight() - h, at[1] * g.guiHeight() / 1000));
            BOUNDS.put(id, new int[]{x, y, w, h});
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().scale(scale, scale);
            element(g, mc, id, s[0], s[1]);
            g.pose().popMatrix();
        }
    }

    /** Coins fall whenever your money goes up. */
    public static void moneyRain(GuiGraphicsExtractor g) {
        long age = Money.gainAge();
        if (!JetClient.CFG.moneyRain || age > 2600) return;
        int w = g.guiWidth(), h = g.guiHeight();
        for (int i = 0; i < 36; i++) {
            int x = i * 137 % w, y = (int) (age * (0.07 + (i % 5) * 0.018)) - i * 11 % 60;
            if (y < 0 || y > h) continue;
            int wide = 3 + (int) (Math.abs(Math.sin(age / 90.0 + i)) * 5); // spinning coin
            JetClient.round(g, x - wide / 2, y, wide, 8, 4, 0xFFFFC93A, 0xFFB8860B);
        }
    }

    /** Red edges and a message when health or armor gets low. */
    public static void alerts(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!JetClient.CFG.alerts || mc.player == null) return;
        String warning = "";
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack item = mc.player.getItemBySlot(slot);
            if (item.isDamageableItem() && item.getMaxDamage() - item.getDamageValue() < item.getMaxDamage() / 10) warning = "Armor about to break";
        }
        if (mc.player.getHealth() <= 8 && mc.player.getHealth() > 0) {
            warning = "Low health";
            int alpha = (int) (50 + 40 * Math.sin(System.currentTimeMillis() / 150.0));
            g.fillGradient(0, 0, g.guiWidth(), 36, alpha << 24 | 0xFF2030, 0x00FF2030);
            g.fillGradient(0, g.guiHeight() - 36, g.guiWidth(), g.guiHeight(), 0x00FF2030, alpha << 24 | 0xFF2030);
        }
        if (!warning.isEmpty()) g.centeredText(mc.font, JetClient.t(warning), g.guiWidth() / 2, g.guiHeight() / 2 + 24, 0xFFFF6A70);
    }

    private static void panel(GuiGraphicsExtractor g, int w, int h) {
        JetClient.glass(g, 0, 0, w, h, JetClient.argb(0x101114, JetClient.CFG.hudOpacity), 0x30FFFFFF);
    }

    private static void text(GuiGraphicsExtractor g, String s, int x, int y, int color) {
        g.text(Minecraft.getInstance().font, JetClient.t(s), x, y, color, true);
    }

    private static int grade(int value, int good, int ok, boolean higherIsBetter) {
        boolean g1 = higherIsBetter ? value >= good : value <= good, g2 = higherIsBetter ? value >= ok : value <= ok;
        return g1 ? 0xFF4CE08A : g2 ? 0xFFFFC94A : 0xFFFF5A5A;
    }

    private static void element(GuiGraphicsExtractor g, Minecraft mc, String id, int w, int h) {
        Config c = JetClient.CFG;
        switch (id) {
            case "stats" -> {
                panel(g, w, h);
                int fps = mc.getFps(), ping = 0;
                if (mc.getConnection() != null) {
                    var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                    if (info != null) ping = info.getLatency();
                }
                text(g, "FPS", 9, 5, 0xFF9AA0A8);
                text(g, c.fps ? String.valueOf(fps) : "-", 9, 17, grade(fps, 60, 30, true));
                g.fill(52, 6, 53, h - 6, 0x40FFFFFF);
                text(g, "PING", 61, 5, 0xFF9AA0A8);
                text(g, c.ping ? ping + " ms" : "-", 61, 17, grade(ping, 80, 150, false));
            }
            case "food" -> {
                panel(g, w, h);
                text(g, String.format("Food %d  Sat %.1f", mc.player.getFoodData().getFoodLevel(),
                        mc.player.getFoodData().getSaturationLevel()), 5, 3, 0xFFFFFFFF);
            }
            case "coords" -> {
                panel(g, w, h);
                text(g, String.format("%.0f  %.0f  %.0f  %s", mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                        mc.player.getDirection().getName()), 5, 3, 0xFFFFFFFF);
            }
            case "armor" -> {
                int y = 0;
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack item = mc.player.getItemBySlot(slot);
                    if (!item.isEmpty()) {
                        g.item(item, 0, y);
                        if (item.isDamageableItem()) text(g, String.valueOf(item.getMaxDamage() - item.getDamageValue()), 19, y + 5, 0xFFFFFFFF);
                    }
                    y += 18;
                }
            }
            case "keys" -> {
                var o = mc.options;
                key(g, 22, 0, 20, "W", o.keyUp.isDown());
                key(g, 0, 22, 20, "A", o.keyLeft.isDown());
                key(g, 22, 22, 20, "S", o.keyDown.isDown());
                key(g, 44, 22, 20, "D", o.keyRight.isDown());
                key(g, 0, 44, 31, "LMB", o.keyAttack.isDown());
                key(g, 33, 44, 31, "RMB", o.keyUse.isDown());
                key(g, 0, 66, 64, "SPACE", o.keyJump.isDown());
            }
            case "chat" -> {
                panel(g, w, h);
                text(g, "Twitch chat", 5, 3, 0xFFB98CFF);
                int y = 15;
                for (String line : Stream.recentChat()) {
                    text(g, mc.font.plainSubstrByWidth(line, 138), 5, y, 0xFFFFFFFF);
                    y += 11;
                }
            }
            case "subs" -> {
                panel(g, w, h);
                text(g, "Subs " + Stream.subs, 6, 5, 0xFFFFFFFF);
                if (c.goal > 0) {
                    g.fill(6, 17, w - 6, 21, 0xFF30343C);
                    g.fill(6, 17, 6 + (int) ((w - 12) * Math.min(1, Stream.subNumber() / c.goal)), 21, 0xFFFF3B46);
                }
            }
            case "plush" -> {
                if (c.plushOn < 0) break;
                double t = System.currentTimeMillis() / 1000.0;
                float dx = 0, dy = (float) Math.sin(t * 2.6) * 2;
                String says = "";
                if (c.moods && Money.gainAge() < 3000) { // jumps when you earn
                    dy = (float) -Math.abs(Math.sin(t * 9)) * 9;
                    says = "cha-ching!";
                } else if (c.moods && mc.player.getHealth() <= 8) { // trembles when you're hurt
                    dx = (float) Math.sin(t * 45) * 1.5f;
                    says = "careful!";
                } else if (c.moods && c.airpods) { // dances to your music
                    dx = (float) Math.sin(t * 3.7) * 5;
                    dy = (float) -Math.abs(Math.sin(t * 7.4)) * 3;
                }
                Plushie.draw(g, c.plushies[c.plushOn], 12 + dx, 16 + dy, 1.5f);
                if (!says.isEmpty()) {
                    JetClient.round(g, 2, 0, 56, 13, 6, 0xF0FFFFFF, 0);
                    g.centeredText(mc.font, JetClient.t(says), 30, 3, 0xFF15161C);
                }
            }
            case "death" -> {
                int[] d = lastDeath == null ? new int[]{0, 64, 0} : lastDeath;
                panel(g, w, h);
                double away = Math.sqrt(Math.pow(mc.player.getX() - d[0], 2) + Math.pow(mc.player.getZ() - d[2], 2));
                text(g, "Last death  " + d[0] + "  " + d[1] + "  " + d[2], 6, 4, 0xFFFF8A90);
                text(g, (int) away + " blocks away", 6, 15, 0xFFB8BEC8);
            }
            case "waypoint" -> Tools.waypoint(g, mc, w);
            case "compass" -> Tools.compass(g, mc, w);
            case "cps" -> Tools.cps(g, mc, w);
            case "cockpit" -> Flight.cockpit(g, mc, w, h);
            case "money" -> {
                panel(g, w, h);
                double goal = Money.parse(c.goalMoney), now = Money.current();
                if (goal > 0 && now >= 0) Tools.goalBar(g, 6, 5, w - 12, now, goal);
            }
            case "totems" -> {
                int count = 0;
                var inv = mc.player.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++)
                    if (inv.getItem(i).is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)) count += inv.getItem(i).getCount();
                panel(g, w, h);
                g.item(new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING), 2, 2);
                text(g, String.valueOf(count), 22, 6, count == 0 ? 0xFFFF5A5A : 0xFFFFFFFF);
            }
            default -> {
                panel(g, w, h);
                long s = (System.currentTimeMillis() - Stream.startedAt) / 1000;
                if (s % 2 == 0) g.fill(5, 4, 10, 9, 0xFFFF3B46);
                text(g, String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60), 14, 3, 0xFFFFFFFF);
            }
        }
    }

    private static final Map<String, Float> PRESS = new HashMap<>();

    private static void key(GuiGraphicsExtractor g, int x, int y, int w, String label, boolean down) {
        float p = PRESS.getOrDefault(label, 0f);
        p += ((down ? 1 : 0) - p) * 0.35f; // fade in and out
        PRESS.put(label, p);
        JetClient.glass(g, x, y, w, 20, JetClient.argb(0x101114, JetClient.CFG.keyAlpha), 0x30FFFFFF);
        if (p > 0.02f) JetClient.glass(g, x, y, w, 20, (int) (p * 220) << 24 | 0xFFFFFF, 0);
        g.centeredText(Minecraft.getInstance().font, JetClient.t(label), x + w / 2, y + 6, p > 0.5f ? 0xFF101114 : 0xFFFFFFFF);
    }
}
