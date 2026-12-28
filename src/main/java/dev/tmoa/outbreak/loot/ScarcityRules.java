package dev.tmoa.outbreak.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.tmoa.outbreak.OutbreakMod;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** The content of one scarcity.json, with a memory of what each item and table came to. */
final class ScarcityRules {
    private static final Codec<Pattern> PATTERN = Codec.STRING.xmap(Pattern::compile, Pattern::pattern);

    /** The first rule that matches an item decides. An item without a rule stays as it was. */
    record Rule(Pattern items, boolean enchanted, float keep, int max) {
        static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                PATTERN.optionalFieldOf("items", Pattern.compile(".*")).forGetter(Rule::items),
                Codec.BOOL.optionalFieldOf("enchanted", false).forGetter(Rule::enchanted),
                Codec.floatRange(0, 1).fieldOf("keep").forGetter(Rule::keep),
                Codec.intRange(1, 64).optionalFieldOf("max", 64).forGetter(Rule::max)).apply(i, Rule::new));
        static final Rule UNCHANGED = new Rule(Pattern.compile(".*"), false, 1, 64);
    }

    /** The file as it is written. */
    record Data(List<Pattern> tables, List<Pattern> except, List<Rule> rules, Map<ResourceLocation, ResourceLocation> blocks) {
        static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
                PATTERN.listOf().fieldOf("tables").forGetter(Data::tables),
                PATTERN.listOf().optionalFieldOf("except_tables", List.of()).forGetter(Data::except),
                Rule.CODEC.listOf().fieldOf("items").forGetter(Data::rules),
                Codec.unboundedMap(ResourceLocation.CODEC, ResourceLocation.CODEC).optionalFieldOf("blocks", Map.of())
                        .forGetter(Data::blocks)).apply(i, Data::new));
    }

    private final Data data;
    private final Map<Block, Block> blocks = new HashMap<>();
    // World generation asks from several threads.
    private final Map<String, Rule> ruleOfItem = new ConcurrentHashMap<>();
    private final Map<ResourceLocation, Boolean> searched = new ConcurrentHashMap<>();

    ScarcityRules(Data data) {
        this.data = data;
        data.blocks().forEach((from, to) -> {
            Optional<Block> old = BuiltInRegistries.BLOCK.getOptional(from), poor = BuiltInRegistries.BLOCK.getOptional(to);
            if (old.isPresent() && poor.isPresent()) {
                blocks.put(old.get(), poor.get());
            } else {
                OutbreakMod.LOGGER.warn("Scarcity: unknown block in {} -> {}", from, to);
            }
        });
    }

    int itemRules() {
        return data.rules().size();
    }

    int replacedBlocks() {
        return blocks.size();
    }

    /** Whether loot of this table belongs to a container that others have searched before. */
    boolean covers(ResourceLocation table) {
        return searched.computeIfAbsent(table, id -> matches(data.tables(), id) && !matches(data.except(), id));
    }

    private static boolean matches(List<Pattern> patterns, ResourceLocation id) {
        return patterns.stream().anyMatch(p -> p.matcher(id.toString()).matches());
    }

    /** The cheap block that stands in for a valuable one, or null. */
    Block poorer(Block block) {
        return blocks.get(block);
    }

    /** What is left of a stack; empty when somebody else was here first. */
    ItemStack thin(ItemStack stack, RandomSource random) {
        Rule rule = ruleFor(stack);
        if (random.nextFloat() >= rule.keep()) {
            return ItemStack.EMPTY;
        }
        return stack.getCount() > rule.max() ? stack.copyWithCount(1 + random.nextInt(rule.max())) : stack;
    }

    private Rule ruleFor(ItemStack stack) {
        boolean enchanted = stack.isEnchanted()
                || !stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty();
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return ruleOfItem.computeIfAbsent(enchanted ? id + '+' : id, key -> {
            for (Rule rule : data.rules()) {
                if ((enchanted || !rule.enchanted()) && rule.items().matcher(id).matches()) {
                    return rule;
                }
            }
            return Rule.UNCHANGED;
        });
    }
}
