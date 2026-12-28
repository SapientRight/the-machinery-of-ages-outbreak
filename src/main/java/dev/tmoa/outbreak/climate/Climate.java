package dev.tmoa.outbreak.climate;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.compat.Compat;
import dev.tmoa.outbreak.compat.TriageBridge;
import dev.tmoa.outbreak.compat.VulnusBridge;
import dev.tmoa.outbreak.config.ClimateSettings;
import dev.tmoa.outbreak.survivor.SurvivorModifiers;
import dev.tmoa.outbreak.survivor.SurvivorState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Body temperature of a player. The surroundings give degrees Celsius, clothing changes how they feel, and the body slowly
 * follows. The numbers are in {@link ClimateMath}, the effects in {@link HeatEffects}.
 */
public final class Climate {
    private static final ResourceKey<DamageType> COLD = ResourceKey.create(Registries.DAMAGE_TYPE, OutbreakMod.id("cold"));
    private static final ResourceKey<DamageType> HEAT = ResourceKey.create(Registries.DAMAGE_TYPE, OutbreakMod.id("heat"));
    /** Degrees of a place about which this mod knows nothing. */
    private static final float MILD = 14F;
    /** Saved with the player: how wet the clothes are and how close the last fire was, both 0 to 1. */
    private static final String WET = "tmoa_outbreak_wet", FIRE = "tmoa_outbreak_fire";
    /** Ticks between two searches for a fire, and between two breaths or two times of damage. */
    private static final int FIRE_PERIOD = 60, HARM_PERIOD = 80;

    private Climate() {
    }

    /** What the last look at the surroundings found. Air is the place, felt is what reaches the skin. */
    public record Reading(float air, float felt, float target, float wet, float fire, boolean nether, ClimateMath.Clothing worn) {
    }

    /** One second of a living survival player. May kill. */
    public static void tick(ServerPlayer player, SurvivorState state) {
        if (!ClimateSettings.ENABLED.get()) {
            state.bodyHeat = 0;
            SurvivorModifiers.set(player, Attributes.BLOCK_BREAK_SPEED, 0);
            return;
        }
        ResourceKey<Level> dimension = player.level().dimension();
        boolean known = dimension == Level.OVERWORLD || dimension == Level.NETHER || dimension == Level.END;
        // Elsewhere, for example on the planets of Ad Astra, another mod decides.
        Reading now = known ? read(player, true) : new Reading(MILD, MILD, 0, 0, 0, false, ClimateMath.Clothing.NONE);
        state.bodyHeat = ClimateMath.drift(state.bodyHeat, now.target, now.nether, player.isInWater(), now.wet, now.fire, now.worn,
                ClimateSettings.rules());
        if (Compat.VULNUS) {
            VulnusBridge.climate(player, state.bodyHeat, now.wet);
        }
        if (now.air < 5 && !player.isUnderWater() && player.tickCount % HARM_PERIOD == 0) {
            ColdBreath.show(player);
        }
        punish(player, state);
    }

    private static void punish(ServerPlayer player, SurvivorState state) {
        int stage = own(state);
        boolean cold = state.bodyHeat < 0;
        SurvivorModifiers.set(player, Attributes.BLOCK_BREAK_SPEED, -HeatEffects.mining(stage, cold));
        if (HeatEffects.hunger(stage, cold) > 0) {
            player.causeFoodExhaustion(HeatEffects.hunger(stage, cold));
        }
        if (Compat.TRIAGE && cold && stage >= 2) {
            TriageBridge.chill(player, Mth.clamp((-state.bodyHeat - 0.45F) / 0.5F, 0F, 0.95F));
        }
        int harm = HeatEffects.harm(stage, state.bodyHeat);
        if (harm > 0 && player.tickCount % HARM_PERIOD == 0 && ClimateSettings.DAMAGE.get() > 0) {
            float damage = ClimateSettings.DAMAGE.get().floatValue() * harm;
            player.hurt(new DamageSource(player.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(cold ? COLD : HEAT)), damage);
        }
    }

    /**
     * Whether Vulnus shows and punishes this side now. Its config can change while the game runs, so ask every time. Works on
     * both sides.
     */
    private static boolean handled(boolean cold) {
        return Compat.VULNUS && VulnusBridge.handles(cold);
    }

    /** The stage for icon and breath sound, from the tenths of body heat the server sends. */
    public static int shown(int tenths) {
        return HeatEffects.shown(tenths, tenths != 0 && handled(tenths < 0));
    }

    /** The stage this mod acts on. */
    private static int own(SurvivorState state) {
        return HeatEffects.own(state.bodyHeat, state.bodyHeat != 0 && handled(state.bodyHeat < 0));
    }

    /** How much faster cold or heat tires. */
    public static float strain(SurvivorState state) {
        return HeatEffects.strain(own(state));
    }

    /** Share of speed that cold or heat takes. */
    public static double slow(SurvivorState state) {
        return HeatEffects.slow(own(state), state.bodyHeat < 0);
    }

    /** Share of melee damage that cold or heat takes. */
    public static double weak(SurvivorState state) {
        return HeatEffects.weak(own(state), state.bodyHeat < 0);
    }

    /** Looks at the surroundings. With advance, a second passes for wet clothes and the search for fires. */
    public static Reading read(ServerPlayer player, boolean advance) {
        ServerLevel level = player.serverLevel();
        BlockPos eyes = BlockPos.containing(player.getEyePosition());
        CompoundTag memory = player.getPersistentData();
        boolean nether = level.dimension() == Level.NETHER;
        if (advance && player.tickCount % FIRE_PERIOD == 0) {
            // In the Nether fires are everywhere and warm nobody any further.
            memory.putFloat(FIRE, nether ? 0 : HeatSources.nearest(level, player));
        }
        float fire = memory.getFloat(FIRE), wet = memory.getFloat(WET);
        ClimateMath.Clothing worn = Clothes.of(player);
        ClimateMath.Rules rules = ClimateSettings.rules();
        float air = nether ? ClimateMath.NETHER : level.dimension() == Level.END ? ClimateMath.END : Weather.degrees(level, eyes);
        if (advance) {
            if (player.isInWater()) {
                wet = 1F;
            } else if (level.isRainingAt(eyes)) {
                // Rain never soaks as much as a river.
                wet = Math.max(wet, Math.min(0.6F, wet + 0.01F));
            } else {
                wet = ClimateMath.dry(wet, air, fire, worn, rules);
            }
            memory.putFloat(WET, wet);
        }

        float felt = ClimateMath.felt(air, nether, player.isInWater(), wet, player.isInPowderSnow && player.canFreeze(), fire,
                Clothes.holdsWarmth(player), Clothes.holdsCooling(player), worn, rules);
        float target = ClimateMath.target(felt, rules);
        if (target > 0 && player.hasEffect(MobEffects.FIRE_RESISTANCE)) {
            target = 0;
        }
        return new Reading(air, felt, target, wet, fire, nether, worn);
    }
}
