package dev.tmoa.outbreak.survivor;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.climate.Climate;
import dev.tmoa.outbreak.config.SurvivorSettings;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/** Sprinting and fighting tire, standing still helps most. Also turns tiredness, panic and temperature into speed and damage. */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class Endurance {
    private static final float TIRED = 0.25F, EXHAUSTED = 0.1F;
    /** What one blow costs. */
    private static final float BLOW = 0.01F;

    private Endurance() {
    }

    static void tick(ServerPlayer player, SurvivorState state) {
        float strain = Climate.strain(state);
        if (!SurvivorSettings.ENDURANCE.get()) {
            state.endurance = 1F;
        } else if (player.isSprinting() && !player.isPassenger() && !player.isFallFlying()) {
            // From the third stage on the infection tires as well.
            state.endurance -= (state.stage() >= 3 ? 1.6F : 1F) * strain / SurvivorSettings.SPRINT_SECONDS.get();
        } else {
            boolean still = Mth.square(player.getX() - state.lastX) + Mth.square(player.getZ() - state.lastZ) < 0.01;
            state.endurance += (still ? 1F : 0.4F) / (SurvivorSettings.REST_SECONDS.get() * strain);
        }
        state.lastX = player.getX();
        state.lastZ = player.getZ();
        state.endurance = Mth.clamp(state.endurance, 0F, 1F);

        double slow = state.endurance < EXHAUSTED ? -0.35 : state.endurance < TIRED ? -0.15 : 0;
        // Panic counts in quarters, so that the attribute is not sent anew every second.
        double weak = -SurvivorSettings.PANIC_DAMAGE_LOSS.get() * Math.round(state.panic * 4) / 4D
                - (state.endurance < TIRED ? 0.25 : 0) - Climate.weak(state);
        SurvivorModifiers.set(player, Attributes.MOVEMENT_SPEED, (1 + slow) * (1 - Climate.slow(state)) - 1);
        SurvivorModifiers.set(player, Attributes.ATTACK_DAMAGE, weak);
    }

    @SubscribeEvent
    static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isCreative() && SurvivorSettings.ENDURANCE.get()) {
            SurvivorState state = player.getData(OutbreakMod.SURVIVOR);
            state.endurance = Math.max(0F, state.endurance - BLOW);
        }
    }
}
