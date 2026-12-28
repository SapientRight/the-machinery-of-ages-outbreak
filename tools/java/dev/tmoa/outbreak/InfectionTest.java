package dev.tmoa.outbreak;

import com.google.gson.JsonParser;
import dev.tmoa.health.rules.Body;
import dev.tmoa.health.rules.Dressing;
import dev.tmoa.health.rules.Part;
import dev.tmoa.health.rules.Profile;
import dev.tmoa.health.rules.Surroundings;
import dev.tmoa.health.rules.Tuning;
import dev.tmoa.health.rules.Wound;
import dev.tmoa.health.rules.Wounding;
import dev.tmoa.outbreak.config.InfectionSettings;
import dev.tmoa.outbreak.config.OutbreakConfig;
import dev.tmoa.outbreak.infection.InfectionOdds;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.IntStream;

/**
 * Offline test. The three infection chances come from the real config defaults and InfectionOdds, the wounds of the new way
 * from the real rules of Vulnus. The old way is written down here again from WoundEvents, because that needs a player.
 */
public final class InfectionTest {
    private static final int RUNS = 400_000, BLOCKS = 40;
    static {
        // The settings exist once the two files are described.
        Objects.requireNonNull(OutbreakConfig.COMMON_SPEC);
    }

    private static final double SCRATCH = InfectionSettings.SCRATCH_INFECTION.getDefault(),
            LACERATION = InfectionSettings.LACERATION_INFECTION.getDefault(),
            BITE = InfectionSettings.BITE_INFECTION.getDefault();
    /** Iron: helmet, chestplate, leggings, boots. */
    private static final double[] IRON = {2, 6, 5, 2}, NONE = {0, 0, 0, 0};
    private static final Tuning T = new Tuning();
    private static Profile zombie;
    private static int failed;

    public static void main(String[] args) throws Exception {
        zombie = Profile.read("zombie", JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject());
        chance("scratch", 0.07);
        chance("laceration", 0.25);
        chance("deep_wound", 0.25);
        chance("bite", 1);
        for (String other : new String[]{"bruise", "gunshot", "burn", "sprain", "fracture", "embedded_object", "frostbite"}) {
            chance(other, 0);
        }
        onePerHit();
        System.out.println("| hits | armour | damage | old infected | new infected | old bitten | new bitten |\n"
                + "|---|---|---|---|---|---|---|");
        for (double damage : new double[]{3, 4.5}) {
            for (int hits : new int[]{5, 10}) {
                for (double[] armour : new double[][]{NONE, IRON}) {
                    double[] old = many(hits, armour, damage, 0), fight = many(hits, armour, damage, 2);
                    System.out.printf(Locale.ROOT, "| %d | %s | %.1f | %.1f%% | %.1f%% | %.1f%% | %.1f%% |%n", hits,
                            armour == NONE ? "none" : "iron", damage,
                            100 * old[0], 100 * fight[0], 100 * old[1], 100 * fight[1]);
                }
            }
        }
        // Closed form of the old way without armour, as a check of the simulation itself.
        double exact = 1 - Math.pow(1 - (70 * SCRATCH + 22 * LACERATION + 8 * BITE) / 100, 10), seen = many(10, NONE, 3, 0)[0];
        need(Math.abs(exact - seen) < 0.004, "old way: " + seen + " instead of " + exact);
        System.out.println(failed == 0 ? "infection test passed" : "infection test FAILED");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void need(boolean good, String text) {
        if (!good) {
            failed++;
            System.out.println("ERROR: " + text);
        }
    }

    private static void chance(String wound, double expected) {
        double chance = InfectionOdds.of(wound, SCRATCH, LACERATION, BITE);
        int hits = 0, rolls = 2_000_000;
        SplittableRandom random = new SplittableRandom(wound.hashCode());
        for (int i = 0; i < rolls; i++) {
            hits += random.nextDouble() < chance ? 1 : 0;
        }
        double seen = hits / (double) rolls;
        need(chance == expected && Math.abs(seen - expected) < 0.002, wound + ": " + chance + ", rolled " + seen);
        System.out.printf(Locale.ROOT, "%s: %.0f%%, rolled %.2f%%%n", wound, 100 * chance, 100 * seen);
    }

    /**
     * Vulnus reports a wound when a hit returns one. Time and dressings return none, and a deep wound is never renewed by a
     * later hit, so each one is reported once. That nothing else reports wounds is checked in check.py.
     */
    private static void onePerHit() {
        SplittableRandom random = new SplittableRandom(4);
        Set<Wound> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        int deep = 0, infected = 0;
        for (int fight = 0; fight < 200_000; fight++) {
            Body body = new Body();
            for (int i = 0; i < 8; i++) {
                Wound wound = Wounding.hit(body, zombie, zombie.part(random::nextDouble, -1), 6, 0.2, 0, T, random::nextDouble);
                if (wound != null && wound.type.id.equals("deep_wound")) {
                    need(seen.add(wound), "a deep wound was reported twice");
                    deep++;
                    infected += infects(random, wound.type.id) & 1;
                }
                int before = body.wounds.size();
                for (Wound old : body.wounds) {
                    old.dressing = Dressing.BANDAGE;
                }
                body.tick(new Surroundings(false, 20, false), T);
                need(body.wounds.size() <= before, "time made a wound");
            }
        }
        double share = infected / (double) deep;
        need(deep > 5_000 && Math.abs(share - 0.25) < 0.02, "deep wounds of zombies: " + deep + ", infected " + share);
        System.out.printf(Locale.ROOT, "%d deep wounds from hits of a zombie, %.1f%% infected, none rolled twice%n", deep, 100 * share);
    }

    /** Shares of runs with an infection and with a bite. A gap of 0 seconds means the old way. */
    private static double[] many(int hits, double[] armour, double damage, int gap) {
        long[] sum = IntStream.range(0, BLOCKS).parallel().mapToObj(block -> {
            SplittableRandom random = new SplittableRandom(1000L * block + hits);
            long[] found = new long[2];
            for (int i = 0; i < RUNS / BLOCKS; i++) {
                int result = gap == 0 ? old(random, hits, armour) : vulnus(random, hits, armour, damage, gap);
                found[0] += result & 1;
                found[1] += result >> 1;
            }
            return found;
        }).reduce(new long[2], (a, b) -> new long[]{a[0] + b[0], a[1] + b[1]});
        return new double[]{sum[0] / (double) RUNS, sum[1] / (double) RUNS};
    }

    /** As in WoundEvents without another mod. */
    private static int old(SplittableRandom random, int hits, double[] armour) {
        int result = 0;
        for (int i = 0; i < hits; i++) {
            int at = random.nextInt(100), slot = at < 15 ? 0 : at < 75 ? 1 : 2;
            if (random.nextDouble() < Math.min(InfectionSettings.ARMOR_BLOCK_MAX.getDefault(),
                    armour[slot] * InfectionSettings.ARMOR_BLOCK_PER_POINT.getDefault())) {
                continue;
            }
            int scratch = InfectionSettings.SCRATCH_WEIGHT.getDefault(), laceration = InfectionSettings.LACERATION_WEIGHT.getDefault();
            int roll = random.nextInt(scratch + laceration + InfectionSettings.BITE_WEIGHT.getDefault());
            result |= infects(random, roll < scratch ? "scratch" : roll < scratch + laceration ? "laceration" : "bite");
        }
        return result;
    }

    /** One fight: the health falls with every hit, but somebody keeps the player alive at a tenth of it. */
    private static int vulnus(SplittableRandom random, int hits, double[] armour, double damage, int gap) {
        Body body = new Body();
        double lost = 0;
        int result = 0;
        for (int i = 0; i < hits; i++) {
            Part part = zombie.part(random::nextDouble, -1);
            double over = armour[part.slot.ordinal()] * part.cover, points = over / part.slot.share;
            // The armour formula of the game, without toughness.
            double taken = damage * (1 - Math.max(points * 0.2, Math.min(20, points - damage / 2)) / 25);
            lost += taken;
            Wound wound = Wounding.hit(body, zombie, part, taken, Math.max(0.1, 1 - lost / 20), over, T, random::nextDouble);
            if (wound != null) {
                result |= infects(random, wound.type.id);
            }
            for (int s = 0; s < gap; s++) {
                body.tick(new Surroundings(false, 20, false), T);
            }
        }
        return result;
    }

    private static int infects(SplittableRandom random, String wound) {
        return (random.nextDouble() < InfectionOdds.of(wound, SCRATCH, LACERATION, BITE) ? 1 : 0) | (wound.equals("bite") ? 2 : 0);
    }
}