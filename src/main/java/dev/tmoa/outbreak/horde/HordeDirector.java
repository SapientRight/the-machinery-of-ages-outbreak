package dev.tmoa.outbreak.horde;

import dev.tmoa.outbreak.config.HordeSettings;
import dev.tmoa.outbreak.survivor.SurvivorState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Decides when the next horde comes for a player. */
public final class HordeDirector {
    /** Ticks until another attempt when no horde could be placed. */
    private static final int RETRY = 1200;

    private HordeDirector() {
    }

    public static void tick(ServerPlayer player, SurvivorState state, ServerLevel level) {
        if (!HordeSettings.ENABLED.get()) {
            return;
        }
        long now = level.getGameTime();
        if (state.nextHorde == 0) {
            state.nextHorde = Math.max(HordeSettings.GRACE_TICKS.get(), now) + interval(level.random);
        } else if (now >= state.nextHorde) {
            // An attempt fails, for example, deep underground.
            state.nextHorde = now + (HordePlacement.send(player, state, level) > 0 ? interval(level.random) : RETRY);
        }
    }

    private static int interval(RandomSource random) {
        int min = HordeSettings.MIN_TICKS.get();
        return Mth.nextInt(random, min, Math.max(min, HordeSettings.MAX_TICKS.get()));
    }
}
