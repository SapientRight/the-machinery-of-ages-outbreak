package dev.tmoa.outbreak.infection;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.compat.Compat;
import dev.tmoa.outbreak.compat.VulnusBridge;
import dev.tmoa.outbreak.config.InfectionSettings;
import dev.tmoa.outbreak.survivor.SurvivorState;
import dev.tmoa.outbreak.survivor.SurvivorTicker;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;

import java.util.List;

/** The course of the infection, second by second. The player is never told about it and has to read the symptoms. */
public final class Infection {
    /** Squared distance in blocks at which a cough is heard. */
    private static final double HEARD = 16 * 16;

    private Infection() {
    }

    /** One second of an infected player. May kill. */
    public static void tick(ServerPlayer player, SurvivorState state, List<Mob> close) {
        state.infectedTicks += SurvivorTicker.PERIOD;
        if (state.infectedTicks >= InfectionSettings.FATAL_TICKS.get()) {
            player.hurt(new DamageSource(player.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(OutbreakMod.INFECTION)), Float.MAX_VALUE);
            return;
        }
        int stage = state.stage();
        if (stage >= 2) {
            symptom(player, MobEffects.WEAKNESS);
            if (player.getRandom().nextInt(stage >= 4 ? 25 : 50) == 0) {
                cough(player, close);
            }
        }
        if (stage >= 3) {
            symptom(player, MobEffects.HUNGER);
        }
        if (stage >= 4) {
            symptom(player, MobEffects.MOVEMENT_SLOWDOWN);
        }
    }

    /** Gives the player away to everything nearby. */
    private static void cough(ServerPlayer player, List<Mob> close) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, 1F, 0.6F);
        if (Compat.VULNUS) {
            VulnusBridge.coughed(player);
        }
        player.displayClientMessage(Component.translatable("tmoa_outbreak.cough"), true);
        for (Mob mob : close) {
            if (mob.getTarget() == null && mob.distanceToSqr(player) < HEARD) {
                mob.setTarget(player);
            }
        }
    }

    /** Lasts longer than a second, so that it never flickers, and shows neither particles nor an icon. */
    private static void symptom(ServerPlayer player, Holder<MobEffect> effect) {
        player.addEffect(new MobEffectInstance(effect, 60, 0, true, false, false));
    }
}
