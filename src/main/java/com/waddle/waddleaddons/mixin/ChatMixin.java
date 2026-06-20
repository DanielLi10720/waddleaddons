package com.waddle.waddleaddons.mixin;

import com.waddle.waddleaddons.feature.dragons.DragonArrowCounter;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reads chat to pick up Odin's priority-dragon announcement. Odin injects its
 * message client-side via ChatHud.addMessage(Text) (confirmed: its
 * addClientSystemMessage call maps to this single-arg overload in Yarn). No
 * packet is involved, so this must hook ChatHud, not the packet handler.
 * Read-only; never cancels.
 */
@Mixin(ChatHud.class)
public abstract class ChatMixin {

    @Inject(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), require = 1)
    private void wa$addMessage(Text message, CallbackInfo ci) {
        DragonArrowCounter.handleChat(message.getString());
    }
}