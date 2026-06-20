package com.waddle.waddleaddons.mixin;

import com.waddle.waddleaddons.config.WaConfig;
import net.minecraft.client.particle.BlockDustParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Catch-all: cancels every BlockDustParticle at the single point all block-dust
 * sources funnel through — ParticleManager.addParticle(Particle). Covers the
 * destroy burst, mining hit particles, AND any other source (e.g. blocks
 * snapping back after a DungeonBreaker break). Visual-only, no packets,
 * sound untouched. Ban-safe.
 */
@Mixin(ParticleManager.class)
public abstract class BlockDustFilterMixin {

    @Inject(method = "addParticle(Lnet/minecraft/client/particle/Particle;)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void wa$filterBlockDust(Particle particle, CallbackInfo ci) {
        if (WaConfig.get().hideBlockBreakParticles && particle instanceof BlockDustParticle) {
            ci.cancel();
        }
    }
}