package jet.mixin;

import jet.Highlight;
import jet.JetClient;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class GlowColorMixin {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void jet$color(CallbackInfoReturnable<Integer> cir) {
        if (Highlight.wants((Entity) (Object) this))
            cir.setReturnValue(JetClient.color(JetClient.CFG.highlightColor) & 0xFFFFFF);
    }
}
