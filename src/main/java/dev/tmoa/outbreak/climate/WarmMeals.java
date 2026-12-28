package dev.tmoa.outbreak.climate;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.survivor.SurvivorState;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/** Hot meals warm and cold drinks cool, by item tag. */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class WarmMeals {
    private static final TagKey<Item> WARMING = TagKey.create(Registries.ITEM, OutbreakMod.id("warming_food"));
    private static final TagKey<Item> COOLING = TagKey.create(Registries.ITEM, OutbreakMod.id("cooling_food"));
    /** Body heat of one meal. */
    private static final float STEP = 0.15F;

    private WarmMeals() {
    }

    @SubscribeEvent
    static void onFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        SurvivorState state = player.getData(OutbreakMod.SURVIVOR);
        // A meal or drink never carries the body past comfortable.
        if (event.getItem().is(WARMING)) {
            state.bodyHeat = Math.max(state.bodyHeat, Math.min(0, state.bodyHeat + STEP));
        } else if (event.getItem().is(COOLING)) {
            state.bodyHeat = Math.min(state.bodyHeat, Math.max(0, state.bodyHeat - STEP));
        }
    }
}
