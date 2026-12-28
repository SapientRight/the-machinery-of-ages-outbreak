package dev.tmoa.outbreak.compat;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.config.CompatSettings;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/** Refuses the darkness and blindness of Triage, so that a hurt player still sees the world. The rest is in TriageBlackout. */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class ClearSight {
    private static final StackWalker STACK = StackWalker.getInstance();

    private ClearSight() {
    }

    @SubscribeEvent
    static void refuseBlackout(MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof Player && CompatSettings.CLEAR_SIGHT.get()
                && (event.getEffectInstance().is(MobEffects.DARKNESS) || event.getEffectInstance().is(MobEffects.BLINDNESS))
                && fromTriage()) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    /** The effect carries no source, so ask who is calling. Runs only for these two effects. */
    private static boolean fromTriage() {
        return STACK.walk(frames -> frames.anyMatch(f -> f.getClassName().startsWith("com.claudemods.triage.")));
    }
}
