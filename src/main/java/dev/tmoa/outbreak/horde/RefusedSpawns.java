package dev.tmoa.outbreak.horde;

import dev.tmoa.outbreak.OutbreakMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Saves the server from building an infected that {@link SpawnCap} is going to refuse. One stand-in per kind walks through
 * the natural spawning in its place, again and again. The game must not skip these steps: a refused mob still uses up a
 * place in its pack and in the mob cap of this tick, and without that more skeletons and creepers would appear.
 */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class RefusedSpawns {
    /** Never in a world, never equipped. Touched by the server thread only. */
    private static final Map<EntityType<?>, Mob> STAND_INS = new IdentityHashMap<>();
    private static boolean enabled = true;

    private RefusedSpawns() {
    }

    /** Off means the old way: build the mob, then refuse it. Only tools/game/spawn_rounds.js uses this, to compare both. */
    public static void setEnabled(boolean on) {
        enabled = on;
    }

    /** The mob for this place: a new one, or the stand-in where the cap is full. */
    public static Mob create(ServerLevel level, EntityType<?> type, double x, double y, double z, Supplier<Mob> game) {
        if (!enabled || !SpawnCap.refuses(level, type, x, y, z)) {
            return game.get();
        }
        Mob mob = STAND_INS.get(type);
        if (mob == null || mob.level() != level || mob.isRemoved()) {
            mob = game.get();
            if (mob != null) {
                STAND_INS.put(type, mob);
            }
        }
        return mob;
    }

    public static boolean isStandIn(Entity entity) {
        return STAND_INS.get(entity.getType()) == entity;
    }

    /** Runs first and ends the event: no equipment, no mount, and no other rule has to look at it. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onSpawn(FinalizeSpawnEvent event) {
        if (isStandIn(event.getEntity())) {
            SpawnCap.countRefused();
            // The game itself keeps a mob with this mark out of the world, should the mixin not have been applied.
            event.setSpawnCancelled(true);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onUnload(LevelEvent.Unload event) {
        if (!event.getLevel().isClientSide()) {
            STAND_INS.clear();
        }
    }
}