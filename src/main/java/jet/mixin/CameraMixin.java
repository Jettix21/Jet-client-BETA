package jet.mixin;

import jet.JetClient;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    private boolean jet$inside;

    @Inject(method = "setRotation", at = @At("HEAD"), cancellable = true)
    private void jet$look(float yaw, float pitch, CallbackInfo ci) {
        if (!JetClient.looking || jet$inside) return;
        jet$inside = true;
        setRotation(JetClient.lookYaw, JetClient.lookPitch);
        jet$inside = false;
        ci.cancel();
    }
}
