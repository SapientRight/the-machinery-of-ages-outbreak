package dev.tmoa.outbreak.mixin;

import dev.tmoa.outbreak.client.QuietChat;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The line above the hotbar. */
@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method = "setOverlayMessage", at = @At("HEAD"), cancellable = true)
    private void tmoa_outbreak$quiet(Component message, boolean animate, CallbackInfo info) {
        if (QuietChat.hidesOverlay(message)) {
            info.cancel();
        }
    }
}
