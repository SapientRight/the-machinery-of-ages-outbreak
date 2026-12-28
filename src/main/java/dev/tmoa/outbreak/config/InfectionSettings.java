package dev.tmoa.outbreak.config;

import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

/** Which wounds a hit makes, which of them infect, and how the infection runs. */
public final class InfectionSettings {
    public static IntValue SCRATCH_WEIGHT, LACERATION_WEIGHT, BITE_WEIGHT;
    public static DoubleValue SCRATCH_INFECTION, LACERATION_INFECTION, BITE_INFECTION;
    public static DoubleValue ARMOR_BLOCK_PER_POINT, ARMOR_BLOCK_MAX;
    public static IntValue FATAL_TICKS, CURE_IMMUNITY_TICKS;
    public static BooleanValue RISE_AFTER_DEATH;

    private InfectionSettings() {
    }

    static void define(SettingsBuilder b) {
        b.open("wounds", "What a landed hit from an infected does. With The Machinery of Ages: Vulnus, that mod makes the wounds and asks "
                + "the armor, and only the three infection chances count here. With Triage the wound is on the body part Triage picked.");
        SCRATCH_WEIGHT = b.whole("scratchWeight", 70, 0, 1000, "How often a wound is a scratch, compared with the weights of laceration "
                + "and bite. With 70, 22 and 8 it is 70 of 100 wounds. Not used with Vulnus.");
        LACERATION_WEIGHT = b.whole("lacerationWeight", 22, 0, 1000, "How often a wound is a laceration, compared with the other two "
                + "weights. Not used with Vulnus.");
        BITE_WEIGHT = b.whole("biteWeight", 8, 0, 1000, "How often a wound is a bite, compared with the other two weights. A brute never "
                + "bites. Not used with Vulnus.");
        SCRATCH_INFECTION = b.decimal("scratchInfectionChance", 0.07, 0, 1, "Chance that a scratch infects. 0.07 is 7%, 0 is never, "
                + "1 is always.");
        LACERATION_INFECTION = b.decimal("lacerationInfectionChance", 0.25, 0, 1, "Chance that a laceration infects. Also the chance of a "
                + "deep wound, which only Vulnus makes.");
        BITE_INFECTION = b.decimal("biteInfectionChance", 1.0, 0, 1, "Chance that a bite infects. 1 is always.");
        ARMOR_BLOCK_PER_POINT = b.decimal("armorBlockPerPoint", 0.07, 0, 1, "Chance per armor point of the piece over the hit body part to "
                + "stop the wound. An iron chestplate has 6 points, so 0.07 stops 42%. Not used with Vulnus.");
        ARMOR_BLOCK_MAX = b.decimal("armorBlockMax", 0.75, 0, 1, "The highest chance to stop a wound that armor can reach. Not used with "
                + "Vulnus.");
        b.close();

        b.open("infection", "How the infection runs once a player has it.");
        FATAL_TICKS = b.whole("fatalTicks", 72000, 200, Integer.MAX_VALUE, "Ticks from infection to death. 20 ticks are a second, and "
                + "72000 is three days of play.");
        RISE_AFTER_DEATH = b.flag("riseAfterDeath", true, "An infected player rises as a zombie where they died.");
        CURE_IMMUNITY_TICKS = b.whole("cureImmunityTicks", 24000, 0, Integer.MAX_VALUE, "Ticks without new infections after an item tagged "
                + "tmoa_outbreak:cures. 24000 is one day of play.");
        b.close();
    }
}
