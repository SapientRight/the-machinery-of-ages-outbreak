package dev.tmoa.outbreak.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/** Runs the rules of {@link Scarcity} on rolled loot. The pack lists it last, so additions by other mods are covered. */
public final class ScarcityModifier extends LootModifier {
    public static final MapCodec<ScarcityModifier> CODEC =
            RecordCodecBuilder.mapCodec(i -> codecStart(i).apply(i, ScarcityModifier::new));

    public ScarcityModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        Scarcity.thinLoot(context.getQueriedLootTableId(), loot, context.getRandom());
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}