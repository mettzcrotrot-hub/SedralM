package dev.manipulator.mixin;

import dev.manipulator.Config;
import dev.manipulator.LagGuard;
import dev.manipulator.FastItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "shouldRender(D)Z", at = @At("HEAD"), cancellable = true)
    private void manipulator$cull(double distanceSq, CallbackInfoReturnable<Boolean> cir) {
        double range = Config.INSTANCE.entityRange;
        if (FastItems.hide((Entity) (Object) this, distanceSq) || LagGuard.hide((Entity) (Object) this, distanceSq)
                || Config.on("Entity Cull") && !((Object) this instanceof PlayerEntity) && distanceSq > range * range)
            cir.setReturnValue(false);
    }
}
