package dev.tmoa.outbreak.loot;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

import java.util.ArrayList;
import java.util.List;

/** Applies the rules to structures while the world generates: items saved in their files and valuable blocks. */
public final class StructureScarcity {
    private StructureScarcity() {
    }

    /** Called for each structure piece while the world generates, never for blueprints or commands. */
    public static List<StructureBlockInfo> thin(List<StructureBlockInfo> placed, HolderLookup.Provider registries) {
        ScarcityRules rules = Scarcity.rules();
        if (rules == null) {
            return placed;
        }
        List<StructureBlockInfo> result = new ArrayList<>(placed.size());
        for (StructureBlockInfo info : placed) {
            Block poor = rules.poorer(info.state().getBlock());
            if (poor != null) {
                result.add(new StructureBlockInfo(info.pos(), poor.withPropertiesOf(info.state()), null));
            } else if (info.nbt() != null && info.nbt().contains("Items", Tag.TAG_LIST)) {
                result.add(thinContainer(rules, info, registries));
            } else {
                result.add(info);
            }
        }
        return result;
    }

    private static StructureBlockInfo thinContainer(ScarcityRules rules, StructureBlockInfo info, HolderLookup.Provider registries) {
        ListTag saved = info.nbt().getList("Items", Tag.TAG_COMPOUND);
        if (saved.isEmpty()) {
            return info;
        }
        // The shelf's block state shows which slots are filled, so a book has to stay a book.
        boolean shelf = info.state().is(Blocks.CHISELED_BOOKSHELF);
        // By position, so that a world of the same seed holds the same loot.
        RandomSource random = RandomSource.create(Mth.getSeed(info.pos()));
        ListTag left = new ListTag();
        for (Tag tag : saved) {
            CompoundTag entry = (CompoundTag) tag;
            ItemStack stack = ItemStack.parseOptional(registries, entry);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack kept = !shelf ? rules.thin(stack, random) : stack.is(Items.ENCHANTED_BOOK) ? new ItemStack(Items.BOOK) : stack;
            if (!kept.isEmpty()) {
                CompoundTag slot = new CompoundTag();
                slot.put("Slot", entry.get("Slot") == null ? ByteTag.valueOf((byte) left.size()) : entry.get("Slot").copy());
                left.add(kept.save(registries, slot));
            }
        }
        CompoundTag nbt = info.nbt().copy();
        nbt.put("Items", left);
        return new StructureBlockInfo(info.pos(), info.state(), nbt);
    }
}
