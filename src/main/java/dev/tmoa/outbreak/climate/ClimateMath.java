package dev.tmoa.outbreak.climate;



/**
 * The numbers behind body temperature: weather and clothing to degrees, degrees to the pace of the body. Free of Minecraft,
 * so that the offline test runs the code of the game.
 */
public final class ClimateMath {
    /** Biome base temperature to the degrees of a clear noon. */
    private static final float[] BIOME = {-1F, 0F, 0.25F, 0.5F, 0.8F, 1.2F, 2F}, DEGREES = {-22F, -2F, 8F, 15F, 22F, 27F, 36F};
    /** Share of the body each armor piece covers: head, chest, legs, feet. */
    public static final float[] COVER = {0.2F, 0.35F, 0.3F, 0.15F};
    /** The air of the two other dimensions, by day and by night. */
    public static final float NETHER = 38F, END = -8F;
    /** A fire never makes the surroundings hotter than this. */
    private static final float COZY = 22F;
    /** From here on clothing is a load, and heat clothing never cools below it. */
    private static final float WARM = 24F;
    /** Seconds until soaked clothes are dry without any help. */
    private static final float DRY_SECONDS = 120F;

    private ClimateMath() {
    }

    /** The settings used here, so that a test can pass the defaults. */
    public record Rules(float adaptSeconds, float coldBelow, float hotAbove, float clothingWarmth, float winterWarmth,
                        float winterSoakedLoss,
                 float winterDryTime, float heatCooling, float heatSlowdown) {
    }

    /** Share of the body under each kind of clothing. Armor means everything else in an armor slot. */
    public record Clothing(float light, float winter, float heat, float armor) {
        public static final Clothing NONE = new Clothing(0, 0, 0, 0);
    }

    public static float degrees(float temperature) {
        int i = 1;
        while (i < BIOME.length - 1 && temperature > BIOME[i]) {
            i++;
        }
        float share = Math.clamp((temperature - BIOME[i - 1]) / (BIOME[i] - BIOME[i - 1]), 0F, 1F);
        return DEGREES[i - 1] + share * (DEGREES[i] - DEGREES[i - 1]);
    }

    /** What the night takes. The sun goes from 1 at noon to -1 at midnight. Dry places lose far more. */
    public static float night(float base, boolean precipitation, float sun) {
        return (base > 1.2F && !precipitation ? 18F : 8F) * (1F - sun) / 2F;
    }

    /** Sun, rain and wind on somebody under the open sky. */
    public static float sky(float degrees, float sun, boolean precipitation, boolean raining, boolean thundering) {
        if (!raining) {
            degrees += 4F * Math.max(0F, sun);
        } else if (precipitation) {
            degrees -= thundering ? 5F : 2F;
        }
        // Wind.
        return degrees < 10F ? degrees - 2F : degrees;
    }

    /** Degrees that reach the skin. */
    public static float felt(float air, boolean nether, boolean water, float wet, boolean powderSnow, float fire, boolean heldWarmth,
                      boolean heldCooling, Clothing worn, Rules rules) {
        float felt = air - (water ? 6F : 0F) - 8F * wet - (powderSnow ? 15F : 0F);
        felt = warm(felt, 24F * fire);
        if (heldWarmth) {
            felt = warm(felt, 3F);
        }
        // Thin clothing loses half of its warmth when soaked, winter clothing nearly all.
        float light = rules.clothingWarmth * worn.light * (1F - 0.5F * wet);
        float winter = rules.winterWarmth * worn.winter * (1F - rules.winterSoakedLoss * wet);
        felt = warm(felt, light + winter);
        if (felt > WARM) {
            felt += 5F * (worn.light + worn.winter) + 6F * worn.armor - (heldCooling ? 4F : 0F);
            if (!nether) {
                felt = Math.max(Math.min(felt, WARM), felt - rules.heatCooling * worn.heat);
            }
        }
        return felt;
    }

    /** Warmth helps against the cold and never overheats. */
    private static float warm(float felt, float degrees) {
        return Math.max(felt, Math.min(felt + degrees, COZY));
    }

    /** The body heat these degrees lead to in the end. */
    public static float target(float felt, Rules rules) {
        // Beyond 1 the end stays the same, but the body gets there faster.
        if (felt < rules.coldBelow) {
            return Math.max(-1.5F, (felt - rules.coldBelow) / 16F);
        }
        return felt > rules.hotAbove ? Math.min(1.5F, (felt - rules.hotAbove) / 14F) : 0;
    }

    /** Body heat after one more second. In the Nether heat clothing only wins time. */
    public static float drift(float heat, float target, boolean nether, boolean water, float wet, float fire, Clothing worn, Rules rules) {
        float speed = 1F;
        if (heat * (target - heat) < 0) {
            // On the way back to comfortable.
            speed = heat < 0 && fire > 0.3F || heat > 0 && wet > 0.5F ? 4F : 2.5F;
        } else if (water && target < 0) {
            speed = 2F;
        } else if (nether && target > 0) {
            speed = 1F / (1F + (rules.heatSlowdown - 1F) * worn.heat);
        }
        float next = heat + (target - heat) * Math.min(1F, speed / rules.adaptSeconds);
        return target == 0 && Math.abs(next) < 0.005F ? 0 : Math.clamp(next, -1F, 1F);
    }

    /** Wetness after one more second out of water and rain. Thick winter clothing hardly dries in cold air without a fire. */
    public static float dry(float wet, float air, float fire, Clothing worn, Rules rules) {
        float speed = fire > 0.3F ? 4F : air > 24F ? 2F : air < rules.coldBelow ? 1F / (1F + (rules.winterDryTime - 1F) * worn.winter) : 1F;
        return Math.max(0F, wet - speed / DRY_SECONDS);
    }
}