package dev.tmoa.outbreak.infection;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.config.InfectionSettings;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/** Eating or drinking an item tagged tmoa_outbreak:cures ends the infection. The mod itself has no such item. */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class CureEvents {
    public static final TagKey<Item> CURES = TagKey.create(Registries.ITEM, OutbreakMod.id("cures"));

    private CureEvents() {
    }

    @SubscribeEvent
    static void onFinish(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().is(CURES)) {
            player.getData(OutbreakMod.SURVIVOR).cure(InfectionSettings.CURE_IMMUNITY_TICKS.get());
            player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.6F);
        }
    }
}