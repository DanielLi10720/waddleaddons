package com.waddle.waddleaddons.mixin;

import com.waddle.waddleaddons.config.WaConfig;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hides arrows stuck in entities by reporting a stuck-arrow count of 0 to the
 * renderer. Client-side cosmetic only: no packets, no game-state change, and
 * the real arrow count on the server is untouched. Ban-safe.
 *
 * This hooks the *data source* rather than the feature renderer, which is more
 * stable across mappings.
 */
@Mixin(LivingEntity.class)
public abstract class StuckArrowMixin {

    @Inject(method = "getStuckArrowCount", at = @At("HEAD"), cancellable = true, require = 1)
    private void wa$hideStuckArrows(CallbackInfoReturnable<Integer> cir) {
        if (WaConfig.get().hideStuckArrows) {
            cir.setReturnValue(0);
        }
    }
}