package dev.tmoa.outbreak.config;

import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

/** When a horde comes and how large it is. */
public final class HordeSettings {
    public static BooleanValue ENABLED;
    public static IntValue GRACE_TICKS, MIN_TICKS, MAX_TICKS, MIN_SIZE, MAX_SIZE;

    private HordeSettings() {
    }

    static void define(SettingsBuilder b) {
        b.open("hordes", "Crowds of infected that come for a player. Each player has a clock of their own.");
        ENABLED = b.flag("enabled", true, "Hordes come on their own. Off leaves only the command /outbreak horde.");
        GRACE_TICKS = b.whole("graceTicks", 72000, 0, Integer.MAX_VALUE, "No horde before this world age in ticks. 72000 is three days. "
                + "The first time is planned when a player joins, so a change does not move a horde that is already planned.");
        MIN_TICKS = b.whole("minIntervalTicks", 24000, 200, Integer.MAX_VALUE, "The shortest time between two hordes in ticks. 24000 is "
                + "one day.");
        MAX_TICKS = b.whole("maxIntervalTicks", 60000, 200, Integer.MAX_VALUE, "The longest time between two hordes in ticks. 60000 is two "
                + "and a half days. Below the shortest time it has no effect.");
        MIN_SIZE = b.whole("minSize", 12, 1, 200, "The fewest infected in a horde. Fewer come when there is no dark, free "
                + "ground for them.");
        MAX_SIZE = b.whole("maxSize", 20, 1, 200, "The most infected in a horde. Below the fewest it has no effect.");
        b.close();
    }
}
