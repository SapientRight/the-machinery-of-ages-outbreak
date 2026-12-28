package dev.tmoa.outbreak.mob;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.config.SpecialSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

import java.util.List;
import java.util.function.Supplier;

/** Lets a special infected take the place of a zombie now and then. */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class SpecialSpawns {
    private static final int RADIUS = 64, DAY = 24000;
    /** Set while a horde is placed. It brings its own special infected. */
    static boolean paused;

    private SpecialSpawns() {
    }

    /** One kind and its settings. */
    record Choice(Supplier<? extends EntityType<? extends SpecialInfected>> type, SpecialSettings.Kind kind) {
        /** Switched on, and its first day has come. */
        boolean ready(long day) {
            return kind.enabled().get() && day >= kind.fromDay().get();
        }
    }

    static List<Choice> choices() {
        return List.of(new Choice(OutbreakMobs.STALKER, SpecialSettings.STALKER),
                new Choice(OutbreakMobs.SCREAMER, SpecialSettings.SCREAMER),
                new Choice(OutbreakMobs.BLOATER, SpecialSettings.BLOATER),
                new Choice(OutbreakMobs.BRUTE, SpecialSettings.BRUTE));
    }

    /** Sleeping moves the clock and /time can set it back, so the larger count wins. */
    static long day(ServerLevel level) {
        return Math.max(level.getDayTime(), level.getGameTime()) / DAY;
    }

    /** How often this way of spawning brings a special infected, compared with a natural spawn. */
    private static double factor(MobSpawnType reason) {
        return switch (reason) {
            case NATURAL -> 1;
            case SPAWNER, EVENT -> SpecialSettings.PLACED_FACTOR.get();
            default -> 0;
        };
    }

    /** Runs last, so a zombie that another rule already refused is left alone. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onSpawn(FinalizeSpawnEvent event) {
        double factor = factor(event.getSpawnType());
        if (paused || factor <= 0 || event.isCanceled() || event.isSpawnCancelled() || !replaceable(event.getEntity().getType())
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        // One roll for all four keeps the usual case free of any search.
        double roll = level.random.nextDouble() / factor;
        long day = day(level);
        for (Choice choice : choices()) {
            if (!choice.ready(day)) {
                continue;
            }
            roll -= choice.kind.chance().get();
            if (roll < 0) {
                double x = event.getX(), y = event.getY(), z = event.getZ();
                if (level.getNearestPlayer(x, y, z, 128, false) instanceof ServerPlayer player
                        && allowed(level, player, choice, new BlockPos.MutableBlockPos(x, y, z))
                        && spawn(level, choice.type.get(), x, y, z) != null) {
                    event.setSpawnCancelled(true);
                }
                return;
            }
        }
    }

    private static boolean replaceable(EntityType<?> type) {
        return type == EntityType.ZOMBIE || type == EntityType.HUSK || type == EntityType.ZOMBIE_VILLAGER;
    }

    /** Within the limits around this player. A stalker also needs the dark, because by day it would only sit there. */
    static boolean allowed(ServerLevel level, ServerPlayer player, Choice choice, BlockPos pos) {
        if (choice.type == OutbreakMobs.STALKER && level.isDay() && level.getMaxLocalRawBrightness(pos) > 7) {
            return false;
        }
        List<SpecialInfected> near = level.getEntitiesOfClass(SpecialInfected.class, player.getBoundingBox().inflate(RADIUS));
        EntityType<?> type = choice.type.get();
        return near.size() < SpecialSettings.MAX_NEAR.get()
                && near.stream().filter(mob -> mob.getType() == type).count() < choice.kind.maxNear().get();
    }

    /** Null where it does not fit. */
    static Mob spawn(ServerLevel level, EntityType<? extends Mob> type, double x, double y, double z) {
        BlockPos pos = BlockPos.containing(x, y, z);
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.noCollision(type.getSpawnAABB(x, y, z))
                || !level.getFluidState(pos).isEmpty()) {
            return null;
        }
        Mob mob = type.create(level);
        if (mob == null) {
            return null;
        }
        mob.moveTo(x, y, z, level.random.nextFloat() * 360F, 0F);
        // Not NATURAL: the zombie it replaces has already been counted against the cap.
        EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        return !mob.isSpawnCancelled() && level.addFreshEntity(mob) ? mob : null;
    }
}
