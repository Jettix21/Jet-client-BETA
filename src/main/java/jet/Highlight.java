package jet;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Outlines enemies you can already see. It never reveals anyone behind walls. */
public class Highlight {
    public static boolean wants(Entity entity) {
        Config c = JetClient.CFG;
        Minecraft mc = Minecraft.getInstance();
        if (c == null || !c.highlight || mc.player == null || entity == mc.player || entity.isInvisible()) return false;
        boolean target = entity instanceof Player ? c.highlightPlayers : c.highlightMobs && entity instanceof Enemy;
        return target && mc.player.hasLineOfSight(entity);
    }
}
