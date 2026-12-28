package dev.tmoa.outbreak.config;

import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

/** The ordinary infected: how tough, how fast and how many. */
public final class InfectedSettings {
    public static DoubleValue HEALTH_BONUS, SPEED_CHANGE, RUNNER_CHANCE, RUNNER_SPEED_CHANGE;
    public static BooleanValue SURVIVE_SUNLIGHT, BABIES;
    public static IntValue CAP, INFESTED_CAP;

    private InfectedSettings() {
    }

    static void define(SettingsBuilder b) {
        b.open("infected", "The ordinary infected: every mob tagged tmoa_outbreak:carriers except the special ones. Health and speed reach "
                + "mobs that already exist when their chunk loads again.");
        HEALTH_BONUS = b.decimal("healthBonus", 0.75, -0.9, 20, "Change of health as a share. 0.75 means 75% more, 0 is vanilla, -0.5 is "
                + "half.");
        SPEED_CHANGE = b.decimal("speedChange", -0.25, -0.9, 2, "Change of walking speed as a share. -0.25 means a quarter slower, 0 is "
                + "vanilla.");
        RUNNER_CHANCE = b.decimal("runnerChance", 0.05, 0, 1, "Chance that a new infected is a runner. 0.05 is one in twenty. Decided once "
                + "for each mob.");
        RUNNER_SPEED_CHANGE = b.decimal("runnerSpeedChange", 0.2, -0.9, 2, "Change of walking speed of a runner as a share. 0.2 means 20% "
                + "faster than a vanilla zombie.");
        SURVIVE_SUNLIGHT = b.flag("surviveSunlight", true, "Zombies do not burn in daylight. Off is vanilla.");
        BABIES = b.flag("babies", false, "Allows baby zombies. Off turns them into grown ones.");
        CAP = b.whole("capPerPlayer", 40, 0, 500, "Natural spawning stops once this many infected are within 64 blocks of the player. "
                + "0 means none spawn naturally. Higher numbers cost performance.");
        INFESTED_CAP = b.whole("infestedCapPerPlayer", 60, 0, 500, "The same limit inside structures tagged tmoa_outbreak:infested. "
                + "A horde also stops growing at this number.");
        b.close();
    }
}
