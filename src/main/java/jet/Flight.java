package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.EquipmentSlot;

/** Jet's signature: a cockpit gauge and a trail behind you. */
public class Flight {
    public static final String[] TRAILS = {"Off", "Jet smoke", "Flames", "Blue fire", "Hearts", "Snow"};
    private static double lastX, lastY, lastZ, speed, climb;

    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
        double moved = Math.sqrt((x - lastX) * (x - lastX) + (z - lastZ) * (z - lastZ)) * 20; // blocks a second
        double rise = (y - lastY) * 20;
        if (moved < 200) { // ignore teleports
            speed = speed * 0.7 + moved * 0.3;
            climb = climb * 0.7 + rise * 0.3;
        }
        lastX = x;
        lastY = y;
        lastZ = z;

        int trail = JetClient.CFG.trail;
        if (trail > 0 && moved > 2 && moved < 200 && !mc.player.isInvisible()) {
            SimpleParticleType type = switch (trail) {
                case 1 -> ParticleTypes.CLOUD;
                case 2 -> ParticleTypes.FLAME;
                case 3 -> ParticleTypes.SOUL_FIRE_FLAME;
                case 4 -> ParticleTypes.HEART;
                default -> ParticleTypes.SNOWFLAKE;
            };
            mc.level.addParticle(type, x - mc.player.getLookAngle().x * 0.6, y + 0.2,
                    z - mc.player.getLookAngle().z * 0.6, 0, 0.01, 0);
        }
    }

    /** A speed dial with altitude and climb, like a cockpit. */
    public static void cockpit(GuiGraphicsExtractor g, Minecraft mc, int w, int h) {
        JetClient.glass(g, 0, 0, w, h, JetClient.argb(0x101114, JetClient.CFG.hudOpacity), 0x30FFFFFF);
        float full = (float) Math.min(1, speed / 40);
        for (int i = 0; i <= 24; i++) {
            double a = Math.PI * (0.8 + 1.4 * i / 24.0);
            int x = 34 + (int) (Math.cos(a) * 26), y = 34 + (int) (Math.sin(a) * 26);
            g.fill(x - 1, y - 1, x + 2, y + 2, i <= full * 24 ? (i > 18 ? 0xFFFF5A5A : JetClient.accent()) : 0x40FFFFFF);
        }
        g.centeredText(mc.font, JetClient.t(String.format("%.0f", speed)), 34, 27, 0xFFFFFFFF);
        g.centeredText(mc.font, JetClient.t("m/s"), 34, 38, 0xFF8A90A0);
        g.text(mc.font, JetClient.t("ALT " + (int) mc.player.getY()), 68, 9, 0xFFFFFFFF, true);
        g.text(mc.font, JetClient.t(String.format("V/S %+.0f", climb)), 68, 23, climb < -12 ? 0xFFFF5A5A : 0xFFB8BEC8, true);
        var chest = mc.player.getItemBySlot(EquipmentSlot.CHEST);
        String wing = chest.isDamageableItem() && chest.getItem().toString().contains("elytra")
                ? "Elytra " + (chest.getMaxDamage() - chest.getDamageValue()) : "No elytra";
        g.text(mc.font, JetClient.t(wing), 68, 37, 0xFF8A90A0, true);
    }
}
