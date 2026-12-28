package dev.tmoa.outbreak.config;

import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;

/** Settings that only matter together with another mod. */
public final class CompatSettings {
    public static BooleanValue CLEAR_SIGHT;

    private CompatSettings() {
    }

    static void define(SettingsBuilder b) {
        CLEAR_SIGHT = b.flag("clearSight", true, "Wounds and illness from Triage never black out the screen. Other sources, such as the "
                + "Warden, still can. Does nothing without Triage.");
    }
}
