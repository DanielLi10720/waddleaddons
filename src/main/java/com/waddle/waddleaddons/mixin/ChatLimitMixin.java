package com.waddle.waddleaddons.mixin;

import com.waddle.waddleaddons.config.WaConfig;
import net.minecraft.client.gui.hud.ChatHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;


@Mixin(ChatHud.class)
public abstract class ChatLimitMixin {

    @ModifyConstant(
            method = {
                    "addVisibleMessage",
                    "addMessage(Lnet/minecraft/client/gui/hud/ChatHudLine;)V"
            },
            constant = @Constant(intValue = 100),
            require = 0
    )
    private int wa$chatLimit(int original) {
        WaConfig c = WaConfig.get();
        return c.chatLimitBypass ? c.chatLengthLimit : original;
    }
}