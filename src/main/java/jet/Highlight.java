package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Outlines enemies you can already see. It never reveals anyone behind walls. */
public class Highlight {
    private static final java.util.Map<Entity, long[]> SEEN = new java.util.WeakHashMap<>();

    public static boolean wants(Entity entity) {
        Config c = JetClient.CFG;
        Minecraft mc = Minecraft.getInstance();
        if (c == null || !c.highlight || mc.player == null || entity == mc.player || entity.isInvisible()) return false;
        boolean target = entity instanceof Player ? c.highlightPlayers : c.highlightMobs && entity instanceof Enemy;
        if (!target) return false;
        long now = System.currentTimeMillis();
        long[] last = SEEN.get(entity);
        if (last == null || now - last[0] > 100) SEEN.put(entity, last = new long[]{now, mc.player.hasLineOfSight(entity) ? 1 : 0});
        return last[1] == 1;
    }
}
