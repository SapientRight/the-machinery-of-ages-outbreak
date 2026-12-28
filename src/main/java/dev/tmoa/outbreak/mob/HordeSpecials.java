package dev.tmoa.outbreak.mob;

import dev.tmoa.outbreak.config.SpecialSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;

import java.util.List;

/** The special infected that come with a horde. */
public final class HordeSpecials {
    private HordeSpecials() {
    }

    /** How many places of a horde are for special infected: none before the configured day, then one or more. */
    public static int count(ServerLevel level) {
        int most = SpecialSettings.HORDE_MAX.get();
        return most <= 0 || SpecialSpawns.day(level) < SpecialSettings.HORDE_FROM_DAY.get() ? 0 : 1 + level.random.nextInt(most);
    }

    /** Places one member of a horde. A zombie comes where no special infected is wanted or fits. */
    public static Mob place(ServerLevel level, ServerPlayer player, BlockPos pos, boolean special) {
        SpecialSpawns.paused = true;
        try {
            Mob mob = special ? special(level, player, pos) : null;
            return mob != null ? mob : EntityType.ZOMBIE.spawn(level, pos, MobSpawnType.EVENT);
        } finally {
            SpecialSpawns.paused = false;
        }
    }

    /** One of the kinds that are ready, the common ones more often. */
    private static Mob special(ServerLevel level, ServerPlayer player, BlockPos pos) {
        long day = SpecialSpawns.day(level);
        List<SpecialSpawns.Choice> ready = SpecialSpawns.choices().stream()
                .filter(c -> c.ready(day) && c.kind().chance().get() > 0 && SpecialSpawns.allowed(level, player, c, pos)).toList();
        double roll = level.random.nextDouble() * ready.stream().mapToDouble(c -> c.kind().chance().get()).sum();
        for (SpecialSpawns.Choice choice : ready) {
            roll -= choice.kind().chance().get();
            if (roll < 0) {
                return SpecialSpawns.spawn(level, choice.type().get(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            }
        }
        return null;
    }
}
