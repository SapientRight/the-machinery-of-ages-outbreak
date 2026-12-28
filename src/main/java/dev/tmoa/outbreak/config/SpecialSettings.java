package dev.tmoa.outbreak.config;

import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

/** The four special infected. */
public final class SpecialSettings {
    /** When and how often one kind appears. */
    public record Kind(BooleanValue enabled, IntValue fromDay, DoubleValue chance, IntValue maxNear) {
    }

    public static IntValue MAX_NEAR, HORDE_FROM_DAY, HORDE_MAX;
    public static DoubleValue PLACED_FACTOR;
    public static Kind STALKER, SCREAMER, BLOATER, BRUTE;
    public static IntValue SCREAM_COOLDOWN, CALL_MIN, CALL_MAX, ALERT_RADIUS;
    public static DoubleValue BURST_INFECTION, BRUTE_STRENGTH;

    private SpecialSettings() {
    }

    static void define(SettingsBuilder b) {
        b.open("specials", "The special infected. They take the place of an ordinary zombie, so they never add to the crowd.");
        MAX_NEAR = b.whole("maxNearPlayer", 3, 0, 50, "No new special infected while this many of any kind are within 64 blocks of the "
                + "player.");
        PLACED_FACTOR = b.decimal("spawnerFactor", 0.5, 0, 10, "Multiplies the chance of every kind for zombies from spawner blocks and "
                + "city streets. 0.5 is half as often, 0 is never.");
        HORDE_FROM_DAY = b.whole("hordeFromDay", 5, 0, 100000, "Hordes bring special infected from this world day on.");
        HORDE_MAX = b.whole("hordeMaxSpecials", 2, 0, 20, "The most special infected in one horde. Every such horde has at least one if "
                + "any kind is ready. 0 is none.");

        STALKER = kind(b, "stalker", "Crawls through the dark, keeps its distance while you look at it, and leaps when you do not.",
                2, 0.010, 1);
        b.close();

        SCREAMER = kind(b, "screamer", "Weak on its own. Its scream sends everything nearby after you and calls a few more.", 3, 0.007, 1);
        SCREAM_COOLDOWN = b.whole("cooldownTicks", 2400, 100, 1000000, "Ticks between two screams of one screamer. 2400 is two minutes.");
        CALL_MIN = b.whole("callMin", 3, 0, 50, "The fewest zombies a scream calls. The infected cap still counts, and the game rule "
                + "doMobSpawning off means none.");
        CALL_MAX = b.whole("callMax", 5, 0, 50, "The most zombies a scream calls. Below the fewest it has no effect.");
        ALERT_RADIUS = b.whole("alertRadius", 40, 0, 64, "Infected within this many blocks of the screamer come after the player.");
        b.close();

        BLOATER = kind(b, "bloater", "Bursts into a toxic cloud that can also infect you.", 4, 0.009, 2);
        BURST_INFECTION = b.decimal("burstInfectionChance", 0.15, 0, 1, "Chance that a burst infects a player within 4 blocks who has "
                + "nothing solid in between. 0.15 is 15%.");
        b.close();

        BRUTE = kind(b, "brute", "Huge and slow, with a ground slam and a charge.", 6, 0.004, 1);
        BRUTE_STRENGTH = b.decimal("strength", 1.0, 0, 10, "Multiplies the damage of every attack of the brute. 2 is twice as much.");
        b.close();
        b.close();
    }

    /** Leaves the section open for settings of its own. */
    private static Kind kind(SettingsBuilder b, String name, String comment, int fromDay, double chance, int maxNear) {
        b.open(name, comment);
        return new Kind(b.flag("enabled", true, "Whether this kind appears on its own. Spawn eggs and commands always work."),
                b.whole("fromDay", fromDay, 0, 100000, "First world day of this kind, as counted on the F3 screen."),
                b.decimal("chance", chance, 0, 1, "Chance to take the place of a naturally spawned zombie. 0.01 is one in a hundred."),
                b.whole("maxNearPlayer", maxNear, 0, 50, "The most of this kind within 64 blocks of the player."));
    }
}
