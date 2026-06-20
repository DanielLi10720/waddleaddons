package com.waddle.waddleaddons.mixin;

import com.waddle.waddleaddons.feature.dragons.DragonArrowCounter;
import com.waddle.waddleaddons.feature.dragons.F7Phase;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Read-only taps on incoming packets to drive the M7 arrow counter. NEVER
 * cancels and NEVER sends anything — these are HEAD injects that only read the
 * packet and update local state. Ban-safe.
 *
 * Gated by F7Phase.inDragonsPhase() so it's a no-op everywhere except M7
 * phase 5.
 *
 * ============ VERIFY THE HANDLER METHOD NAMES IN INTELLIJ ============
 * ClientPlayNetworkHandler packet handlers (Ctrl+click ClientPlayNetworkHandler,
 * filter each name):
 *   - onParticle(ParticleS2CPacket)
 *   - onEntitySpawn(EntitySpawnS2CPacket)
 *   - onPlaySound(PlaySoundS2CPacket)
 * If a name differs, fix the `method =` string. require=1 => loud crash if not
 * found, so you'll know immediately.
 * =====================================================================
 */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class DragonPacketMixin {

    @Inject(method = "onParticle", at = @At("HEAD"), require = 1)
    private void wa$onParticle(ParticleS2CPacket packet, CallbackInfo ci) {
        if (F7Phase.inDragonsPhase()) DragonArrowCounter.handleParticle(packet);
    }

    @Inject(method = "onEntitySpawn", at = @At("HEAD"), require = 1)
    private void wa$onEntitySpawn(EntitySpawnS2CPacket packet, CallbackInfo ci) {
        if (F7Phase.inDragonsPhase()) DragonArrowCounter.handleEntitySpawn(packet);
    }

    @Inject(method = "onPlaySound", at = @At("HEAD"), require = 1)
    private void wa$onPlaySound(PlaySoundS2CPacket packet, CallbackInfo ci) {
        if (F7Phase.inDragonsPhase()) DragonArrowCounter.handleSound(packet);
    }
}