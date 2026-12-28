package dev.tmoa.outbreak.climate;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.compat.SeasonsBridge;
import dev.tmoa.outbreak.config.ClimateSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.fml.ModList;

/** Degrees of a place in the Overworld: biome, season, height, time of day, rain, wind and shelter. */
final class Weather {
    /** Degrees deep under the ground, whatever happens above. */
    private static final float UNDERGROUND = 14F;
    private static boolean seasons = ModList.get().isLoaded("sereneseasons");

    private Weather() {
    }

    static float degrees(ServerLevel level, BlockPos eyes) {
        Holder<Biome> biome = level.getBiome(eyes);
        boolean precipitation = biome.value().hasPrecipitation();
        float base = biome.value().getBaseTemperature();
        // A savanna shares the base temperature of the desert but is not as hot.
        float degrees = ClimateMath.degrees(base + season(level, biome, eyes)) - (biome.is(BiomeTags.IS_SAVANNA) ? 4F : 0F);
        degrees -= Mth.clamp((eyes.getY() - 100) / 12F, 0F, 15F);
        float sun = Mth.cos(level.getTimeOfDay(1F) * Mth.TWO_PI);
        degrees -= ClimateMath.night(base, precipitation, sun);
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, eyes.getX(), eyes.getZ());
        if (surface <= eyes.getY()) {
            return level.canSeeSky(eyes) ? ClimateMath.sky(degrees, sun, precipitation, level.isRaining(), level.isThundering()) : degrees;
        }
        return Mth.lerp(shelter(level, eyes, surface), degrees, UNDERGROUND);
    }

    /** Walls keep some of the weather out, and deep rock nearly all of it. */
    private static float shelter(ServerLevel level, BlockPos eyes, int surface) {
        int sky = level.getBrightness(LightLayer.SKY, eyes);
        float shelter = 0.4F * Mth.clamp((15 - sky) / 10F, 0.3F, 1F);
        if (sky == 0) {
            float depth = Mth.clamp((surface - eyes.getY() - 6) / 20F, 0F, 1F);
            shelter = Mth.lerp(depth, shelter, eyes.getY() < level.getSeaLevel() ? 0.95F : 0.6F);
        }
        return shelter;
    }

    /** What the season adds to the base temperature. */
    private static float season(ServerLevel level, Holder<Biome> biome, BlockPos pos) {
        if (!seasons) {
            return 0;
        }
        try {
            float offset = SeasonsBridge.offset(level, biome, pos) * ClimateSettings.SEASON_STRENGTH.get().floatValue();
            // Summer is pleasant and winter is the enemy.
            return offset > 0 ? offset * 0.6F : offset;
        } catch (LinkageError error) {
            // That mod has no public API for this, so a later version may lack the method. Weather then goes on without it.
            seasons = false;
            OutbreakMod.LOGGER.warn("This version of Serene Seasons is not supported, so seasons do not change the temperature", error);
            return 0;
        }
    }
}
