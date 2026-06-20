package com.waddle.waddleaddons.mixin;

import com.waddle.waddleaddons.config.WaConfig;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Suppresses the fire overlay drawn on burning entities (including the local
 * player) by reporting "no fire render" to the renderer only.
 *
 * Entity#doesRenderOnFire() is read by EntityRenderer to decide whether to draw
 * the flame quads. Overriding the *render-time* answer leaves all gameplay state
 * untouched: fire damage, fire ticks, and every packet are unaffected. This is
 * client-side cosmetic only and is ban-safe.
 *
 * Verify the method name against your Yarn build (doesRenderOnFire in current
 * mappings; was isOnFire-derived in older ones).
 */
@Mixin(Entity.class)
public abstract class EntityFireMixin {

    @Inject(method = "doesRenderOnFire", at = @At("HEAD"), cancellable = true)
    private void wa$hideFire(CallbackInfoReturnable<Boolean> cir) {
        if (WaConfig.get().hideEntityFire) {
            cir.setReturnValue(false);
        }
    }
}
