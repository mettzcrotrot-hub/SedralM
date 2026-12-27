package dev.manipulator.mixin;

import dev.manipulator.Config;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public class FireMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void manipulator$lower(MatrixStack matrices, VertexConsumerProvider v, Sprite s, CallbackInfo ci) {
        matrices.push();
        if (Config.on("Low Fire")) matrices.translate(0f, -dev.manipulator.Config.INSTANCE.fireDrop / 100f, 0f);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void manipulator$restore(MatrixStack matrices, VertexConsumerProvider v, Sprite s, CallbackInfo ci) {
        matrices.pop();
    }
}
