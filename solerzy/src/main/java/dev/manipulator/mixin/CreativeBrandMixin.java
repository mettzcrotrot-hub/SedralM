package dev.manipulator.mixin;
import dev.manipulator.Brand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen")
public class CreativeBrandMixin {
    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void manipulator$brand(net.minecraft.client.gui.DrawContext g, int x, int y, float d, CallbackInfo ci) { Brand.inventory(g); }
}
