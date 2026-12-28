package dev.tmoa.outbreak.horde;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.config.InfectedSettings;
import dev.tmoa.outbreak.mob.SpecialInfected;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Makes the ordinary infected slow and tough, and a few of them runners. */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class InfectedTraits {
    private static final ResourceLocation MODIFIER = OutbreakMod.id("infected");
    /** Saved with the mob, so that a runner stays one. */
    private static final String RUNNER = "tmoa_outbreak_runner";

    private InfectedTraits() {
    }

    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mob mob)
                || !mob.getType().is(OutbreakMod.CARRIERS) || mob instanceof SpecialInfected) {
            // The special infected come with their final health and speed.
            return;
        }
        if (mob.isBaby() && !InfectedSettings.BABIES.get()) {
            mob.setBaby(false);
        }
        if (!mob.getPersistentData().contains(RUNNER)) {
            mob.getPersistentData().putBoolean(RUNNER, mob.getRandom().nextDouble() < InfectedSettings.RUNNER_CHANCE.get());
        }
        boolean runner = mob.getPersistentData().getBoolean(RUNNER);
        boolean tuned = modify(mob.getAttribute(Attributes.MAX_HEALTH), InfectedSettings.HEALTH_BONUS.get());
        modify(mob.getAttribute(Attributes.MOVEMENT_SPEED),
                runner ? InfectedSettings.RUNNER_SPEED_CHANGE.get() : InfectedSettings.SPEED_CHANGE.get());
        AttributeInstance reinforcements = mob.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
        if (reinforcements != null) {
            // Zombies that call others when hit would get around the cap.
            reinforcements.setBaseValue(0);
        }
        if (tuned && !event.loadedFromDisk()) {
            mob.setHealth(mob.getMaxHealth());
        }
    }

    /** Replaced on every load, so changed settings reach old mobs too. */
    private static boolean modify(AttributeInstance instance, double share) {
        if (instance == null) {
            return false;
        }
        instance.addOrReplacePermanentModifier(new AttributeModifier(MODIFIER, share, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        return true;
    }
}
