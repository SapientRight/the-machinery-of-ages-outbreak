package dev.tmoa.outbreak.mob;

import dev.tmoa.outbreak.OutbreakMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** Registers the special infected with their sounds and spawn eggs. The names are in saved worlds and must stay. */
public final class OutbreakMobs {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OutbreakMod.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, OutbreakMod.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(OutbreakMod.ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Brute>> BRUTE = type("brute", Brute::new, 1.4F, 2.6F, 2.1F);
    public static final DeferredHolder<EntityType<?>, EntityType<Screamer>> SCREAMER = type("screamer", Screamer::new, 0.6F, 1.95F, 1.75F);
    public static final DeferredHolder<EntityType<?>, EntityType<Stalker>> STALKER = type("stalker", Stalker::new, 0.95F, 0.95F, 0.7F);
    public static final DeferredHolder<EntityType<?>, EntityType<Bloater>> BLOATER = type("bloater", Bloater::new, 0.98F, 1.95F, 1.65F);

    public static final Supplier<SoundEvent> BRUTE_AMBIENT = sound("brute.ambient"), BRUTE_HURT = sound("brute.hurt"),
            BRUTE_DEATH = sound("brute.death"), BRUTE_ROAR = sound("brute.roar"), BRUTE_SLAM = sound("brute.slam"),
            BRUTE_SWING = sound("brute.swing"), BRUTE_STEP = sound("brute.step");
    public static final Supplier<SoundEvent> SCREAMER_AMBIENT = sound("screamer.ambient"), SCREAMER_HURT = sound("screamer.hurt"),
            SCREAMER_DEATH = sound("screamer.death"), SCREAMER_INHALE = sound("screamer.inhale"),
            SCREAMER_SCREAM = sound("screamer.scream");
    public static final Supplier<SoundEvent> STALKER_HURT = sound("stalker.hurt"), STALKER_DEATH = sound("stalker.death"),
            STALKER_HISS = sound("stalker.hiss"), STALKER_LEAP = sound("stalker.leap");
    public static final Supplier<SoundEvent> BLOATER_AMBIENT = sound("bloater.ambient"), BLOATER_HURT = sound("bloater.hurt"),
            BLOATER_DEATH = sound("bloater.death"), BLOATER_SWELL = sound("bloater.swell"), BLOATER_BURST = sound("bloater.burst");

    static {
        egg("brute", BRUTE, 0x6B574A, 0x7A2E28);
        egg("screamer", SCREAMER, 0x9AA39A, 0x3A1414);
        egg("stalker", STALKER, 0x231F26, 0x9C8B62);
        egg("bloater", BLOATER, 0x82854C, 0x5A3350);
    }

    private OutbreakMobs() {
    }

    private static <T extends SpecialInfected> DeferredHolder<EntityType<?>, EntityType<T>> type(
            String name, EntityType.EntityFactory<T> factory, float width, float height, float eyes) {
        return TYPES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MONSTER).sized(width, height).eyeHeight(eyes)
                .clientTrackingRange(8).build(OutbreakMod.id(name).toString()));
    }

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register("entity." + name, id -> SoundEvent.createVariableRangeEvent(id));
    }

    private static void egg(String name, Supplier<? extends EntityType<? extends SpecialInfected>> type, int back, int spots) {
        ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        SOUNDS.register(bus);
        ITEMS.register(bus);
        bus.addListener(OutbreakMobs::attributes);
        bus.addListener(OutbreakMobs::placements);
        bus.addListener(OutbreakMobs::tab);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(BRUTE.get(), Brute.attributes().build());
        event.put(SCREAMER.get(), Screamer.attributes().build());
        event.put(STALKER.get(), Stalker.attributes().build());
        event.put(BLOATER.get(), Bloater.attributes().build());
    }

    /** The mod itself replaces zombies instead. This keeps spawners and biome entries of data packs honest. */
    private static void placements(RegisterSpawnPlacementsEvent event) {
        place(event, BRUTE.get());
        place(event, SCREAMER.get());
        place(event, STALKER.get());
        place(event, BLOATER.get());
    }

    private static <T extends SpecialInfected> void place(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().location().equals(ResourceLocation.withDefaultNamespace("spawn_eggs"))) {
            ITEMS.getEntries().forEach(item -> event.accept(item.get()));
        }
    }
}
