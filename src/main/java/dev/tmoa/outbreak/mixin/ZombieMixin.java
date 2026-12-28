package dev.tmoa.outbreak.mixin;

import dev.tmoa.outbreak.config.InfectedSettings;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Daylight is no longer a safe time. */
@Mixin(Zombie.class)
abstract class ZombieMixin {
    @Inject(method = "isSunSensitive", at = @At("HEAD"), cancellable = true)
    private void tmoa_outbreak$surviveSunlight(CallbackInfoReturnable<Boolean> info) {
        if (InfectedSettings.SURVIVE_SUNLIGHT.get()) {
            info.setReturnValue(false);
        }
    }
}
