package dev.tmoa.outbreak.infection;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.config.InfectionSettings;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Whoever dies infected, of any cause, rises as a zombie on the spot. */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class RisenPlayers {
    private RisenPlayers() {
    }

    /** Runs last, so that a mod which saves the player from death comes first. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !InfectionSettings.RISE_AFTER_DEATH.get()
                || !player.getData(OutbreakMod.SURVIVOR).infected()) {
            return;
        }
        Zombie risen = EntityType.ZOMBIE.spawn(player.serverLevel(), player.blockPosition(), MobSpawnType.CONVERSION);
        if (risen != null) {
            // It must not walk off with the things the player dropped.
            risen.setCanPickUpLoot(false);
            risen.setPersistenceRequired();
            risen.setYRot(player.getYRot());
        }
    }
}
