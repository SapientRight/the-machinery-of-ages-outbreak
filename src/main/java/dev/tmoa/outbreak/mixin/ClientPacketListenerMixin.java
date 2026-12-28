package dev.tmoa.outbreak.mixin;

import dev.tmoa.outbreak.client.QuietChat;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the reply to a typed command through. */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @Inject(method = "sendCommand", at = @At("HEAD"))
    private void tmoa_outbreak$commandSent(String command, CallbackInfo info) {
        QuietChat.commandSent();
    }

    @Inject(method = "sendUnsignedCommand", at = @At("HEAD"))
    private void tmoa_outbreak$commandClicked(String command, CallbackInfoReturnable<Boolean> info) {
        QuietChat.commandSent();
    }
}
