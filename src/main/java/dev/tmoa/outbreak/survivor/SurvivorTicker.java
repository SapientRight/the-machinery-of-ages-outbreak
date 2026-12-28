package dev.tmoa.outbreak.survivor;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.climate.Climate;
import dev.tmoa.outbreak.horde.HordeDirector;
import dev.tmoa.outbreak.horde.SpawnCap;
import dev.tmoa.outbreak.infection.Infection;
import dev.tmoa.outbreak.network.OutbreakNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * The heartbeat of the mod: one pass per player per second, which calls every system in a fixed order. Doing it all in one
 * place needs a single search for nearby mobs and keeps the cost per player easy to see.
 */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class SurvivorTicker {
    /** Ticks between two passes. */
    public static final int PERIOD = 20;

    private SurvivorTicker() {
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % PERIOD != 0 || !player.isAlive()) {
            return;
        }
        SurvivorState state = player.getData(OutbreakMod.SURVIVOR);
        SpawnCap.count(player, state);
        if (player.isCreative() || player.isSpectator()) {
            // The infection stays as it is, so that a short change of game mode cures nobody.
            state.panic = 0;
            state.endurance = 1;
            state.bodyHeat = 0;
            SurvivorModifiers.clear(player);
            OutbreakNetwork.sync(player, state);
            return;
        }
        List<Mob> close = player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24, 10, 24),
                mob -> mob.getType().is(OutbreakMod.CARRIERS));
        Panic.tick(player, state, close);
        Endurance.tick(player, state);
        state.immuneTicks = Math.max(0, state.immuneTicks - PERIOD);
        Climate.tick(player, state);
        // Cold, heat and the infection can each kill. A dead player gets no horde.
        if (!player.isAlive()) {
            return;
        }
        if (state.infected()) {
            Infection.tick(player, state, close);
            if (!player.isAlive()) {
                return;
            }
        }
        HordeDirector.tick(player, state, player.serverLevel());
        OutbreakNetwork.sync(player, state);
    }

    /** The client forgets its status when it leaves, so the next pass has to send it again. */
    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        event.getEntity().getData(OutbreakMod.SURVIVOR).sent = null;
    }
}
