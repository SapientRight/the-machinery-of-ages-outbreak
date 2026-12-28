package dev.tmoa.outbreak.survivor;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

import java.util.List;

/** Panic follows the number of infected in sight: up within seconds, down much more slowly. */
final class Panic {
    /** This many in sight are full panic. */
    private static final int CROWD = 8;
    /** Lines of sight are not cheap, so a crowd is judged by its first members. */
    private static final int MOST_LOOKS = 12;

    private Panic() {
    }

    static void tick(ServerPlayer player, SurvivorState state, List<Mob> close) {
        int seen = 0;
        for (int i = 0; i < close.size() && i < MOST_LOOKS && seen < CROWD; i++) {
            if (player.hasLineOfSight(close.get(i))) {
                seen++;
            }
        }
        float target = seen / (float) CROWD;
        state.panic = target > state.panic ? Math.min(target, state.panic + 0.2F) : Math.max(target, state.panic - 0.04F);
    }
}
