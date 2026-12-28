package dev.tmoa.outbreak.config;

import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

/** Endurance and panic of a player. */
public final class SurvivorSettings {
    public static BooleanValue ENDURANCE;
    public static IntValue SPRINT_SECONDS, REST_SECONDS;
    public static DoubleValue PANIC_DAMAGE_LOSS;

    private SurvivorSettings() {
    }

    static void define(SettingsBuilder b) {
        b.open("survivor", "Endurance and panic of a player.");
        ENDURANCE = b.flag("endurance", true, "Sprinting and fighting tire. A tired player is slower and hits weaker until they rest. Off "
                + "keeps everybody rested.");
        SPRINT_SECONDS = b.whole("sprintSeconds", 90, 5, 3600, "Seconds of sprinting from rested to exhausted. Illness, cold and heat "
                + "shorten it.");
        REST_SECONDS = b.whole("restSeconds", 45, 5, 3600, "Seconds of standing still from exhausted to rested. Walking takes two and a "
                + "half times as long.");
        PANIC_DAMAGE_LOSS = b.decimal("panicDamageLoss", 0.25, 0, 0.9, "Share of melee damage lost at full panic, with eight infected in "
                + "sight. 0.25 is a quarter, 0 switches it off.");
        b.close();
    }
}
