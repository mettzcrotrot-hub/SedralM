package dev.manipulator.mixin;
import dev.manipulator.Badge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.entity.player.PlayerEntity")
public class NameBadgeMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true, require = 0)
    private void manipulator$badge(CallbackInfoReturnable<net.minecraft.text.Text> cir) {
        cir.setReturnValue(Badge.nametag((net.minecraft.entity.player.PlayerEntity) (Object) this, cir.getReturnValue()));
    }
}
