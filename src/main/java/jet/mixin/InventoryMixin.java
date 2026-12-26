package jet.mixin;

import jet.JetClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public class InventoryMixin {
    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void jet$black(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!JetClient.CFG.blackInventory) return;
        int x = ((ContainerAccessor) this).jet$left(), y = ((ContainerAccessor) this).jet$top();
        int bg = 0xFF07080A;
        // leave the player preview box (26,8)-(75,78) uncovered
        g.fill(x, y, x + 26, y + 166, bg);
        g.fill(x + 75, y, x + 176, y + 166, bg);
        g.fill(x + 26, y, x + 75, y + 8, bg);
        g.fill(x + 26, y + 78, x + 75, y + 166, bg);
        g.outline(x, y, 176, 166, JetClient.accent());
        var player = Minecraft.getInstance().player;
        for (Slot s : player.inventoryMenu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF17181D);
            g.outline(x + s.x - 1, y + s.y - 1, 18, 18, 0x30FFFFFF);
        }
    }
}
