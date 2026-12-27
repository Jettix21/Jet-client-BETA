package jet.mixin;

import jet.JetClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public class ParticleMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void jet$filter(ParticleOptions options, double x, double y, double z, double dx, double dy, double dz,
                            CallbackInfoReturnable<Particle> cir) {
        var type = options.getType();
        if ((JetClient.CFG.noFoodParticles && type == ParticleTypes.ITEM)
                || (JetClient.CFG.noExplosionParticles && (type == ParticleTypes.EXPLOSION || type == ParticleTypes.EXPLOSION_EMITTER)))
            cir.setReturnValue(null);
    }
}
