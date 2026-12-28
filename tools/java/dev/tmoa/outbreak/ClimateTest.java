package dev.tmoa.outbreak;

import dev.tmoa.outbreak.climate.ClimateMath.Clothing;
import dev.tmoa.outbreak.climate.ClimateMath.Rules;
import dev.tmoa.outbreak.climate.ClimateMath;
import dev.tmoa.outbreak.config.ClimateSettings;
import dev.tmoa.outbreak.config.OutbreakConfig;

import java.util.Locale;
import java.util.SplittableRandom;

/**
 * Offline test of body temperature. It runs the numbers of the game second by second with the default settings and prints
 * how long a player has. Without winter or heat clothing the results must be those of 1.7.4, which is written down below.
 */
public final class ClimateTest {
    private static final float[] MARKS = {0.25F, 0.55F, 0.85F};
    private static final Clothing NONE = Clothing.NONE, LEATHER = new Clothing(1, 0, 0, 0), WINTER = new Clothing(0, 1, 0, 0),
            HEAT = new Clothing(0, 0, 1, 0), IRON = new Clothing(0, 0, 0, 1);
    private static final int HOUR = 3600;
    private static Rules rules;
    private static int failed;

    /** Where somebody stands. Seconds count from the start of the run. */
    private interface Air {
        float at(int second);
    }

    private record Run(int[] marks, float end, float worst, int dry) {
    }

    public static void main(String[] args) {
        need(OutbreakConfig.COMMON_SPEC != null, "no config");
        rules = ClimateSettings.defaults();
        unchanged();

        float cover = 0;
        for (float part : ClimateMath.COVER) {
            cover += part;
        }
        need(Math.abs(cover - 1) < 1e-6, "the pieces cover " + cover);

        // Snowy plains have a base temperature of 0, a desert 2. Mid winter takes 0.5 off, of which the config uses 0.8.
        float snow = place(0, true, -1, false, false), blizzard = place(0, true, -1, true, true),
                winter = place(-0.4F, true, -1, false, false),
                winterSnow = place(-0.4F, true, -1, true, false), desert = place(2, false, 1, false, false);
        System.out.printf(Locale.ROOT, "snowy midnight %.0f C, blizzard %.0f C, "
                + "mid winter %.0f C with snowfall %.0f C, desert noon %.0f C%n", snow, blizzard, winter, winterSnow, desert);
        System.out.println("| place | clothing | 0.25 | 0.55 | 0.85 | after an hour |\n|---|---|---|---|---|---|");
        Run bare = show("snowy midnight", "nothing", snow, false, false, 0, NONE);
        Run leather = show("snowy midnight", "leather", snow, false, false, 0, LEATHER);
        Run warm = show("snowy midnight", "winter set", snow, false, false, 0, WINTER);
        Run soaked = show("snowy midnight", "winter set, starts soaked", snow, false, false, 1, WINTER);
        show("snowy midnight", "leather, starts soaked", snow, false, false, 1, LEATHER);
        Run bareWater = show("snowy midnight, in water", "nothing", snow, false, true, 1, NONE);
        Run warmWater = show("snowy midnight, in water", "winter set", snow, false, true, 1, WINTER);
        show("snowy midnight", "winter coat only", snow, false, false, 0, new Clothing(0, 0.35F, 0, 0));
        show("snowy midnight", "winter coat and boots, iron rest", snow, false, false, 0, new Clothing(0, 0.5F, 0, 0.5F));
        Run storm = show("blizzard at midnight", "winter set", blizzard, false, false, 0, WINTER);
        show("mid winter midnight", "leather", winter, false, false, 0, LEATHER);
        show("mid winter midnight", "winter set", winter, false, false, 0, WINTER);
        Run deepWinter = show("mid winter midnight, snowfall", "winter set", winterSnow, false, false, 0, WINTER);
        Run nether = show("Nether", "nothing", ClimateMath.NETHER, true, false, 0, NONE);
        Run netherIron = show("Nether", "iron", ClimateMath.NETHER, true, false, 0, IRON);
        Run netherHeat = show("Nether", "heat set", ClimateMath.NETHER, true, false, 0, HEAT);
        Run netherMixed = show("Nether", "heat jacket and hood, iron rest", ClimateMath.NETHER, true, false, 0,
                new Clothing(0, 0, 0.55F, 0.45F));
        show("desert noon", "nothing", desert, false, false, 0, NONE);
        Run desertIron = show("desert noon", "iron", desert, false, false, 0, IRON);
        Run desertHeat = show("desert noon", "heat set", desert, false, false, 0, HEAT);
        show("desert noon", "heat jacket and hood, iron rest", desert, false, false, 0, new Clothing(0, 0, 0.55F, 0.45F));
        Run desertWinter = show("desert noon", "winter set", desert, false, false, 0, WINTER);
        Run desertLeather = show("desert noon", "leather", desert, false, false, 0, LEATHER);

        need(leather.marks[0] > 0 && leather.marks[1] < 0, "leather is not what it was");
        need(warm.worst == 0 && storm.worst == 0, "the winter set does not hold a snowy night");
        need(deepWinter.marks[1] < 0, "hypothermia in the winter set in mid winter");
        need(soaked.marks[1] > 0 && soaked.marks[1] < 600, "no hypothermia in the soaked winter set");
        need(warmWater.marks[1] > 0 && warmWater.marks[1] <= bareWater.marks[1] * 1.2, "the winter set helps in water");
        need(bareWater.marks[1] < bare.marks[1], "water is not worse than air");
        need(Math.abs(nether.end - target(ClimateMath.NETHER, true, NONE)) < 0.001
                && Math.abs(netherHeat.end - nether.end) < 0.03, "the heat set changes the end in the Nether: " + netherHeat.end);
        need(target(ClimateMath.NETHER, true, HEAT) == target(ClimateMath.NETHER, true, NONE),
                "the heat set changes the target in the Nether");
        for (int i = 0; i < 2; i++) {
            double slower = netherHeat.marks[i] / (double) nether.marks[i];
            need(slower > 3 && slower < 4, "slower in the Nether: " + slower);
        }
        need(netherMixed.marks[0] > netherIron.marks[0] * 2, "mixed clothing does not help in the Nether");
        need(desertHeat.worst == 0 && desertIron.marks[2] > 0, "desert");
        need(desertWinter.marks[2] == desertLeather.marks[2], "winter clothing is not the load leather is");

        // Every piece counts for itself, in the cold as in the heat.
        float all = ClimateMath.felt(-40, false, false, 0, false, 0, false, false, WINTER, rules) + 40, parts = 0;
        for (float part : ClimateMath.COVER) {
            parts += ClimateMath.felt(-40, false, false, 0, false, 0, false, false, new Clothing(0, part, 0, 0), rules) + 40;
        }
        need(Math.abs(all - parts) < 0.001 && Math.abs(all - 28) < 0.001, "pieces add up to " + parts + ", the set gives " + all);
        float soakedWarmth = ClimateMath.felt(-40, false, false, 1, false, 0, false, false, WINTER,
                rules) - ClimateMath.felt(-40, false, false, 1, false, 0, false, false, NONE, rules);
        need(Math.abs(soakedWarmth - 5.6) < 0.001, "soaked warmth " + soakedWarmth);
        // Heat clothing cools nobody who is not hot.
        for (float air = -40; air <= 24; air++) {
            need(ClimateMath.felt(air, false, false, 0, false, 0, false, false, HEAT, rules) == air, "heat clothing at " + air);
        }

        // A real night, from dusk to dawn, with the sun moving.
        for (Clothing worn : new Clothing[]{NONE, LEATHER, WINTER}) {
            Run night = run(s -> place(0, true, sun(12000 + 20 * s), false, false), false, false, 0, 0, 0, worn, 600);
            System.out.printf(Locale.ROOT, "a whole snowy night (10 minutes) in %s: worst %.2f, at dawn %.2f%n",
                    worn == NONE ? "nothing" : worn == LEATHER ? "leather" : "the winter set", night.worst, night.end);
            need(worn != WINTER || night.worst == 0, "the night in the winter set");
        }
        // Soaked and freezing in the winter set, with and without a campfire.
        Run fire = run(s -> snow, false, false, 1, 1, -0.7F, WINTER, 300), cold = run(s -> snow, false, false, 1, 0, 0, WINTER, HOUR);
        int back = 0;
        for (float heat = -0.7F, wet = 1; heat < -0.25F; back++) {
            wet = ClimateMath.dry(wet, snow, 1, WINTER, rules);
            heat = step(heat, snow, false, false, wet, 1, WINTER);
        }
        System.out.printf(Locale.ROOT, "soaked winter set: dry after %d s by a fire, %d s without one. "
                + "From -0.7 back above -0.25 by the fire in %d s%n", fire.dry, cold.dry, back);
        need(fire.dry == 30 && cold.dry > 1100 && back < 120, "drying");
        // A minute in icy water, then on land without a fire.
        float swim = run(s -> snow, false, true, 1, 0, 0, WINTER, 60).end;
        Run after = run(s -> snow, false, false, 1, 0, swim, WINTER, 600);
        System.out.printf(Locale.ROOT, "a minute in icy water in the winter set: %.2f, "
                + "then without a fire 0.55 after %s, worst %.2f, after ten minutes %.2f%n",
                swim, time(after.marks[1]), after.worst, after.end);
        need(after.marks[1] > 0, "a swim in the winter set needs no fire");
        System.out.println(failed == 0 ? "climate test passed" : "climate test FAILED");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void need(boolean good, String text) {
        if (!good) {
            failed++;
            System.out.println("ERROR: " + text);
        }
    }

    /** Degrees under the open sky at sea level. */
    private static float place(float base, boolean precipitation, float sun, boolean raining, boolean thundering) {
        return ClimateMath.sky(ClimateMath.degrees(base) - ClimateMath.night(base, precipitation, sun), sun, precipitation,
                raining, thundering);
    }

    /** The height of the sun as the game counts it. */
    private static float sun(int time) {
        double day = (time / 24000.0 - 0.25) % 1, angle = (day * 2 + 0.5 - Math.cos(day * Math.PI) / 2) / 3;
        return (float) Math.cos(angle * 2 * Math.PI);
    }

    private static float target(float air, boolean nether, Clothing worn) {
        return ClimateMath.target(ClimateMath.felt(air, nether, false, 0, false, 0, false, false, worn, rules), rules);
    }

    private static float step(float heat, float air, boolean nether, boolean water, float wet, float fire, Clothing worn) {
        float target = ClimateMath.target(ClimateMath.felt(air, nether, water, wet, false, fire, false, false, worn, rules), rules);
        return ClimateMath.drift(heat, target, nether, water, wet, fire, worn, rules);
    }

    private static Run run(Air air, boolean nether, boolean water, float wet, float fire, float heat, Clothing worn, int seconds) {
        int[] marks = {-1, -1, -1};
        int dry = -1;
        float worst = 0;
        for (int s = 1; s <= seconds; s++) {
            wet = water ? 1 : ClimateMath.dry(wet, air.at(s), fire, worn, rules);
            heat = step(heat, air.at(s), nether, water, wet, fire, worn);
            for (int i = 0; i < 3; i++) {
                if (marks[i] < 0 && Math.abs(heat) >= MARKS[i]) {
                    marks[i] = s;
                }
            }
            worst = Math.abs(heat) > Math.abs(worst) ? heat : worst;
            dry = dry < 0 && wet == 0 ? s : dry;
        }
        return new Run(marks, heat, worst, dry);
    }

    private static Run show(String place, String clothing, float air, boolean nether, boolean water, float wet, Clothing worn) {
        Run run = run(s -> air, nether, water, wet, 0, 0, worn, HOUR);
        System.out.printf(Locale.ROOT, "| %s | %s | %s | %s | %s | %.2f |%n", place, clothing, time(run.marks[0]),
                time(run.marks[1]), time(run.marks[2]), run.end);
        return run;
    }

    private static String time(int seconds) {
        return seconds < 0 ? "never" : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /** Millions of random situations without the new clothing, against the formulas of 1.7.4. */
    private static void unchanged() {
        SplittableRandom random = new SplittableRandom(8);
        for (int i = 0; i < 2_000_000 && failed < 5; i++) {
            float air = (float) random.nextDouble(-50, 60), wet = random.nextInt(3) == 0 ? 0 : (float) random.nextDouble(),
                    fire = random.nextBoolean() ? 0 : (float) random.nextDouble();
            float light = 0, armor = 0;
            for (float part : ClimateMath.COVER) {
                int kind = random.nextInt(3);
                light += kind == 1 ? part : 0;
                armor += kind == 2 ? part : 0;
            }
            boolean nether = random.nextBoolean(), water = random.nextBoolean(), powder = random.nextInt(8) == 0,
                    torch = random.nextBoolean(), ice = random.nextBoolean();
            Clothing worn = new Clothing(light, 0, 0, armor);

            float felt = air - (water ? 6F : 0F) - 8F * wet;
            felt -= powder ? 15F : 0F;
            felt = oldWarm(felt, 24F * fire);
            felt = torch ? oldWarm(felt, 3F) : felt;
            felt = oldWarm(felt, 14F * light * (1F - 0.5F * wet));
            felt += felt > 24F ? 5F * light + 6F * armor - (ice ? 4F : 0F) : 0;
            float target = felt < 8 ? Math.max(-1.5F, (felt - 8) / 16F) : felt > 30 ? Math.min(1.5F, (felt - 30) / 14F) : 0;
            float heat = (float) random.nextDouble(-1, 1), speed = 1;
            if (heat * (target - heat) < 0) {
                speed = heat < 0 && fire > 0.3F || heat > 0 && wet > 0.5F ? 4F : 2.5F;
            } else if (water && target < 0) {
                speed = 2F;
            }
            float next = heat + (target - heat) * speed / 300F;
            next = target == 0 && Math.abs(next) < 0.005F ? 0 : Math.clamp(next, -1F, 1F);
            float dry = Math.max(0F, wet - (fire > 0.3F ? 4F : air > 24F ? 2F : 1F) / 120F);

            float now = ClimateMath.felt(air, nether, water, wet, powder, fire, torch, ice, worn, rules);
            need(Math.abs(now - felt) < 1e-3 && Math.abs(ClimateMath.target(now, rules) - target) < 1e-3
                    && Math.abs(ClimateMath.drift(heat, target, nether, water, wet, fire, worn, rules) - next) < 1e-5
                    && ClimateMath.dry(wet, air, fire, worn, rules) == dry, "not as in 1.7.4: air " + air + ", worn " + worn);
        }
        System.out.println("without the new clothing: as in 1.7.4");
    }

    private static float oldWarm(float felt, float degrees) {
        return Math.max(felt, Math.min(felt + degrees, 22F));
    }
}