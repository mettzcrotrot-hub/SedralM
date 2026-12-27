package dev.manipulator.mixin;
import dev.manipulator.Badge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.gui.hud.PlayerListHud")
public class TabBadgeMixin {
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true, require = 0)
    private void manipulator$badge(net.minecraft.client.network.PlayerListEntry entry, CallbackInfoReturnable<net.minecraft.text.Text> cir) { cir.setReturnValue(Badge.tab(entry, cir.getReturnValue())); }
}
