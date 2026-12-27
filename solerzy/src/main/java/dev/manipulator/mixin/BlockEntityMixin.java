package dev.manipulator.mixin;

import dev.manipulator.Config;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityRenderManager.class)
public class BlockEntityMixin {
    @Inject(method = "getRenderState", at = @At("HEAD"), cancellable = true)
    private void manipulator$cull(BlockEntity be, float tickProgress, @Coerce Object crumbling,
                                  CallbackInfoReturnable<BlockEntityRenderState> cir) {
        var player = MinecraftClient.getInstance().player;
        if (Config.on("Block Entity Cull") && player != null && !(be instanceof BeaconBlockEntity)
                && player.squaredDistanceTo(Vec3d.ofCenter(be.getPos())) > (double) Config.INSTANCE.blockRange * Config.INSTANCE.blockRange)
            cir.setReturnValue(null);
    }
}
