package dev.tmoa.outbreak;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import dev.tmoa.outbreak.compat.Compat;
import dev.tmoa.outbreak.compat.VulnusBridge;
import dev.tmoa.outbreak.config.OutbreakConfig;
import dev.tmoa.outbreak.loot.ScarcityModifier;
import dev.tmoa.outbreak.mob.OutbreakMobs;
import dev.tmoa.outbreak.survivor.SurvivorState;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;

import java.util.function.Supplier;

/**
 * Entry point on both sides. Holds what every topic shares: the mod id, the tags of the infected and the state of a player.
 * Test scripts and other mods reach the state through {@link #SURVIVOR}, so its name and this class stay where they are.
 */
@Mod(OutbreakMod.ID)
public final class OutbreakMod {
    public static final String ID = "tmoa_outbreak";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** Creatures that carry the infection, crowd the cap and cause panic. */
    public static final TagKey<EntityType<?>> CARRIERS = TagKey.create(Registries.ENTITY_TYPE, id("carriers"));
    /** Structures that hold more infected than open country. Cities of other mods join by tag. */
    public static final TagKey<Structure> INFESTED = TagKey.create(Registries.STRUCTURE, id("infested"));
    /** Death at the end of an infection. */
    public static final ResourceKey<DamageType> INFECTION = ResourceKey.create(Registries.DAMAGE_TYPE, id("infection"));

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ID);
    /** Not copied on death, so a new life always starts clean. */
    public static final Supplier<AttachmentType<SurvivorState>> SURVIVOR = ATTACHMENTS.register("survivor",
            () -> AttachmentType.builder(SurvivorState::new).serialize(SurvivorState.CODEC).build());

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ID);

    static {
        LOOT_MODIFIERS.register("scarcity", () -> ScarcityModifier.CODEC);
    }

    public OutbreakMod(IEventBus bus, ModContainer container) {
        ATTACHMENTS.register(bus);
        LOOT_MODIFIERS.register(bus);
        OutbreakMobs.register(bus);
        if (Compat.VULNUS) {
            VulnusBridge.register();
        }
        container.registerConfig(ModConfig.Type.COMMON, OutbreakConfig.COMMON_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, OutbreakConfig.CLIENT_SPEC);
    }

    /** A name of this mod, for example tmoa_outbreak:infected. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
