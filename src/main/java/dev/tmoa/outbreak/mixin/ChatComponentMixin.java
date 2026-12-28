package dev.tmoa.outbreak.mixin;

import dev.tmoa.outbreak.client.QuietChat;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every chat line ends up here, including those mods add without any event. */
@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;"
            + "Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            at = @At("HEAD"), cancellable = true)
    private void tmoa_outbreak$quiet(Component message, MessageSignature signature, GuiMessageTag tag, CallbackInfo info) {
        if (QuietChat.hides(message, tag)) {
            info.cancel();
        }
    }
}
