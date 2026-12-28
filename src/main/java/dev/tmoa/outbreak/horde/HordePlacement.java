package dev.tmoa.outbreak.horde;

import dev.tmoa.outbreak.config.HordeSettings;
import dev.tmoa.outbreak.config.InfectedSettings;
import dev.tmoa.outbreak.mob.HordeSpecials;
import dev.tmoa.outbreak.survivor.SurvivorState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;

/** Finds dark, free ground for a horde and puts it there. */
public final class HordePlacement {
    /** Blocks below the surface from which on a player counts as underground, out of reach for a horde. */
    private static final int DEEP = 12;

    private HordePlacement() {
    }

    /** Spawns a horde 40 to 56 blocks away and returns its size, 0 when there is no place for one. */
    public static int send(ServerPlayer player, SurvivorState state, ServerLevel level) {
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ());
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || !level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling() || player.getY() < surface - DEEP) {
            return 0;
        }
        RandomSource random = level.random;
        int min = HordeSettings.MIN_SIZE.get();
        int size = Math.min(Mth.nextInt(random, min, Math.max(min, HordeSettings.MAX_SIZE.get())),
                InfectedSettings.INFESTED_CAP.get() - state.infectedNearby);
        for (int attempt = 0; attempt < 8 && size > 0; attempt++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float distance = 40 + random.nextFloat() * 16;
            int x = Mth.floor(player.getX() + Mth.cos(angle) * distance);
            int z = Mth.floor(player.getZ() + Mth.sin(angle) * distance);
            int spawned = 0, special = HordeSpecials.count(level);
            for (int tries = 0; tries < size * 3 && spawned < size; tries++) {
                if (place(level, player, x + random.nextInt(13) - 6, z + random.nextInt(13) - 6, spawned < special)) {
                    spawned++;
                }
            }
            if (spawned > 0) {
                state.infectedNearby += spawned;
                warn(player, level, x, z);
                return spawned;
            }
        }
        return 0;
    }

    /** Only the player hears this. A real sound would draw the horde back to where it started. */
    private static void warn(ServerPlayer player, ServerLevel level, int x, int z) {
        BlockPos centre = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.ZOMBIE_AMBIENT),
                SoundSource.HOSTILE, centre.getX(), centre.getY(), centre.getZ(), 5F, 0.5F, level.random.nextLong()));
    }

    private static boolean place(ServerLevel level, ServerPlayer player, int x, int z, boolean special) {
        BlockPos probe = new BlockPos(x, player.getBlockY(), z);
        // Never loads a chunk for a horde.
        if (!level.isPositionEntityTicking(probe)) {
            return false;
        }
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, probe);
        // Lit ground stays safe, so lighting a base still matters.
        if (level.getBrightness(LightLayer.BLOCK, pos) > 0 || !level.getFluidState(pos.below()).isEmpty()
                || !level.noCollision(EntityType.ZOMBIE.getSpawnAABB(x + 0.5, pos.getY(), z + 0.5))) {
            return false;
        }
        if (!(HordeSpecials.place(level, player, pos, special) instanceof PathfinderMob mob)) {
            return false;
        }
        mob.goalSelector.addGoal(1, new MarchGoal(mob, player));
        return true;
    }
}
