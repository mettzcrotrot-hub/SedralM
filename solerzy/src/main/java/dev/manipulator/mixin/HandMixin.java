package dev.manipulator.mixin;

import dev.manipulator.Config;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HandMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void manipulator$lower(AbstractClientPlayerEntity p, float tick, float pitch, Hand hand, float swing,
            ItemStack item, float equip, MatrixStack matrices, OrderedRenderCommandQueue q, int light, CallbackInfo ci) {
        matrices.push();
        if (Config.on("Low Shield") && item.isOf(Items.SHIELD)) matrices.translate(0f, -dev.manipulator.Config.INSTANCE.shieldDrop / 100f, 0f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void manipulator$restore(AbstractClientPlayerEntity p, float tick, float pitch, Hand hand, float swing,
            ItemStack item, float equip, MatrixStack matrices, OrderedRenderCommandQueue q, int light, CallbackInfo ci) {
        matrices.pop();
    }
}
