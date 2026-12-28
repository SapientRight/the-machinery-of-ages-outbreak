package dev.tmoa.outbreak.config;

import dev.tmoa.outbreak.climate.ClimateMath;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

import java.util.function.ToDoubleFunction;

/** Body temperature. All degrees are Celsius. */
public final class ClimateSettings {
    public static BooleanValue ENABLED;
    public static IntValue ADAPT_SECONDS;
    public static DoubleValue DAMAGE, COLD_BELOW, HOT_ABOVE, CLOTHING_WARMTH, SEASON_STRENGTH;
    public static DoubleValue WINTER_WARMTH, WINTER_SOAKED_LOSS, WINTER_DRY_TIME, HEAT_COOLING, HEAT_SLOWDOWN;

    private ClimateSettings() {
    }

    static void define(SettingsBuilder b) {
        b.open("climate", "Body temperature in the Overworld, the Nether and the End. Other dimensions are left to their own mods.");
        ENABLED = b.flag("enabled", true, "Cold and heat change the temperature of a player. Off keeps everybody comfortable.");
        ADAPT_SECONDS = b.whole("adaptSeconds", 300, 5, 36000, "How slowly a body follows the weather, in seconds. Higher is slower. At "
                + "300 a snowy night without warm clothing hurts after about 6 minutes.");
        DAMAGE = b.decimal("damage", 1.0, 0, 100, "Damage every 4 seconds while freezing or overheating, doubled at the very end. 1 is "
                + "half a heart, 0 never hurts. With Vulnus its illnesses take this place.");
        COLD_BELOW = b.decimal("coldBelow", 8.0, -50, 20, "A body without warm clothing cools below this many degrees Celsius.");
        HOT_ABOVE = b.decimal("hotAbove", 30.0, 21, 100, "A body heats up above this many degrees Celsius.");
        CLOTHING_WARMTH = b.decimal("clothingWarmth", 14.0, 0, 100, "Degrees a full set tagged tmoa_outbreak:warm_clothing, such as "
                + "leather, adds in the cold. Half when soaked.");
        WINTER_WARMTH = b.decimal("winterClothingWarmth", 28.0, 0, 100, "Degrees a full winter set, tagged tmoa_outbreak:winter_clothing, "
                + "adds in the cold. Each piece counts by how much it covers: head 20%, chest 35%, legs 30%, feet 15%.");
        WINTER_SOAKED_LOSS = b.decimal("winterClothingSoakedLoss", 0.8, 0, 1, "Share of its warmth soaked winter clothing loses. 0.8 "
                + "leaves a fifth.");
        WINTER_DRY_TIME = b.decimal("winterClothingDryTime", 10.0, 1, 100, "How many times longer a full winter set stays wet in cold air "
                + "without a fire. At 10 it takes 20 minutes, longer than a night. By a fire it always dries in half a minute.");
        HEAT_COOLING = b.decimal("heatClothingCooling", 12.0, 0, 100, "Degrees a full heat set, tagged tmoa_outbreak:heat_clothing, takes "
                + "off in hot places outside the Nether. Pieces count by how much they cover.");
        HEAT_SLOWDOWN = b.decimal("heatClothingNetherSlowdown", 3.5, 1, 100, "How many times slower a body heats up in the Nether in a "
                + "full heat set. It still gets just as hot in the end. 1 is no help.");
        SEASON_STRENGTH = b.decimal("seasonStrength", 0.8, 0, 2, "How much Serene Seasons changes the temperature. 1 is all of it, 0 "
                + "ignores the season. Does nothing without that mod.");
        b.close();
    }

    /** The numbers as they are set now. */
    public static ClimateMath.Rules rules() {
        return rules(DoubleValue::get, ADAPT_SECONDS.get());
    }

    /** The numbers before anybody changes the config, for the offline test. */
    public static ClimateMath.Rules defaults() {
        return rules(DoubleValue::getDefault, ADAPT_SECONDS.getDefault());
    }

    private static ClimateMath.Rules rules(ToDoubleFunction<DoubleValue> read, int adaptSeconds) {
        return new ClimateMath.Rules(adaptSeconds, (float) read.applyAsDouble(COLD_BELOW), (float) read.applyAsDouble(HOT_ABOVE),
                (float) read.applyAsDouble(CLOTHING_WARMTH), (float) read.applyAsDouble(WINTER_WARMTH),
                (float) read.applyAsDouble(WINTER_SOAKED_LOSS), (float) read.applyAsDouble(WINTER_DRY_TIME),
                (float) read.applyAsDouble(HEAT_COOLING), (float) read.applyAsDouble(HEAT_SLOWDOWN));
    }
}
