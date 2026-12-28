package dev.tmoa.outbreak.compat;

import dev.tmoa.outbreak.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import sereneseasons.season.SeasonHooks;

/** The only class that touches Serene Seasons, written against 10.1.0.3. Only called when it is installed. */
public final class SeasonsBridge {
    private SeasonsBridge() {
    }

    /** What the season adds to the base temperature of a biome. Read at sea level, because the climate handles altitude. */
    public static float offset(Level level, Holder<Biome> biome, BlockPos pos) {
        return SeasonHooks.getBiomeTemperature(level, biome, pos.atY(level.getSeaLevel())) - biome.value().getBaseTemperature();
    }
}
