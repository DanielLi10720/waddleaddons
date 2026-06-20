package com.waddle.waddleaddons.mixin;

import com.waddle.waddleaddons.feature.dragons.DragonArrowCounter;
import net.minecraft.client.network.ClientCommonNetworkHandler;
import net.minecraft.network.packet.s2c.common.CommonPingS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonNetworkHandler.class)
public abstract class PingTickMixin {

    @Inject(method = "onPing", at = @At("HEAD"), require = 1)
    private void wa$onPing(CommonPingS2CPacket packet, CallbackInfo ci) {
        if (packet.getParameter() != 0) {
            DragonArrowCounter.onServerTick();
        }
    }
}