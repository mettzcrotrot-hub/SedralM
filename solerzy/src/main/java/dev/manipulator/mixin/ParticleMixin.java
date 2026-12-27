package dev.manipulator.mixin;

import dev.manipulator.Config;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleManager.class)
public class ParticleMixin {
    @Unique private int manipulator$count;

    // keeps 1 particle in 4
    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"), cancellable = true)
    private void manipulator$limit(ParticleEffect effect, double x, double y, double z,
                                   double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        if (Config.on("Low Particles") && Math.floorMod(manipulator$count++, Config.INSTANCE.particleKeep) != 0) cir.setReturnValue(null);
    }
}
