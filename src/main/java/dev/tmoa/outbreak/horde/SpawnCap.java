package dev.tmoa.outbreak.horde;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.config.InfectedSettings;
import dev.tmoa.outbreak.survivor.SurvivorState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/** Keeps the number of infected around a player under control, which is what the server tick depends on most. */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class SpawnCap {
    private static final int RADIUS = 64, COUNT_PERIOD = 100;
    private static int refused;

    private SpawnCap() {
    }

    /** Counts anew every five seconds. Also runs for creative players, whose surroundings fill up too. */
    public static void count(ServerPlayer player, SurvivorState state) {
        if (player.tickCount % COUNT_PERIOD == 0) {
            state.infectedNearby = player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RADIUS),
                    mob -> mob.getType().is(OutbreakMod.CARRIERS)).size();
        }
    }

    /** Between two counts every natural spawn is added, so a burst of them cannot run past the cap. */
    @SubscribeEvent
    static void onSpawn(FinalizeSpawnEvent event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL || !event.getEntity().getType().is(OutbreakMod.CARRIERS)
                || !(event.getEntity().level() instanceof ServerLevel level)
                || !(nearest(level, event.getX(), event.getY(), event.getZ()) instanceof ServerPlayer player)) {
            return;
        }
        SurvivorState state = player.getData(OutbreakMod.SURVIVOR);
        if (full(level, state, event.getX(), event.getY(), event.getZ())) {
            event.setSpawnCancelled(true);
            countRefused();
        } else {
            state.infectedNearby++;
        }
    }

    /** What the event above will say to a natural spawn of this kind at this place. Changes nothing. */
    static boolean refuses(ServerLevel level, EntityType<?> type, double x, double y, double z) {
        return type.is(OutbreakMod.CARRIERS) && nearest(level, x, y, z) instanceof ServerPlayer player
                && full(level, player.getData(OutbreakMod.SURVIVOR), x, y, z);
    }

    private static Player nearest(ServerLevel level, double x, double y, double z) {
        return level.getNearestPlayer(x, y, z, 128, false);
    }

    private static boolean full(ServerLevel level, SurvivorState state, double x, double y, double z) {
        // The search for a structure is only worth it once the ordinary cap is full.
        return state.infectedNearby >= InfectedSettings.CAP.get()
                && (state.infectedNearby >= InfectedSettings.INFESTED_CAP.get() || !level.structureManager()
                .getStructureWithPieceAt(BlockPos.containing(x, y, z), OutbreakMod.INFESTED).isValid());
    }

    static void countRefused() {
        refused++;
    }

    /** Natural spawns refused since the game started, for tools/game/spawn_rounds.js. */
    public static int refused() {
        return refused;
    }
}