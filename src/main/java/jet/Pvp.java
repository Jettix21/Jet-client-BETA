package jet;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;

/** Crystal and anchor optimizers: hide them on your screen before the server replies. */
public class Pvp {
    private static Entity crystal;
    private static BlockPos anchor;

    public static void init() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && JetClient.CFG.crystalOptimizer
                    && entity.getClass().getSimpleName().equals("EndCrystal")) crystal = entity;
            return InteractionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            var state = level.getBlockState(hit.getBlockPos());
            if (level.isClientSide() && JetClient.CFG.anchorOptimizer && level.dimension() != Level.NETHER
                    && state.getBlock() instanceof RespawnAnchorBlock && state.getValue(RespawnAnchorBlock.CHARGE) > 0
                    && !player.isShiftKeyDown()
                    && !player.getItemInHand(hand).getItem().toString().contains("glowstone")) anchor = hit.getBlockPos();
            return InteractionResult.PASS;
        });
    }

    /** Runs after the attack or click has been sent. */
    public static void tick(Minecraft mc) {
        if (crystal != null) crystal.discard();
        if (anchor != null && mc.level != null) mc.level.setBlock(anchor, Blocks.AIR.defaultBlockState(), 3);
        crystal = null;
        anchor = null;
    }
}
