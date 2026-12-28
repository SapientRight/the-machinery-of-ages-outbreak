package dev.tmoa.outbreak.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The two config files. The settings themselves are in one class per topic. Names and places in the files are fixed, because
 * players and modpacks already have files with them.
 */
public final class OutbreakConfig {
    /** config/tmoa_outbreak-common.toml: the rules. In multiplayer the file of the server counts. */
    public static final ModConfigSpec COMMON_SPEC;
    /** config/tmoa_outbreak-client.toml: what one player sees and hears. */
    public static final ModConfigSpec CLIENT_SPEC;

    static {
        SettingsBuilder common = new SettingsBuilder();
        CompatSettings.define(common);
        InfectionSettings.define(common);
        InfectedSettings.define(common);
        HordeSettings.define(common);
        SurvivorSettings.define(common);
        SpecialSettings.define(common);
        ClimateSettings.define(common);
        COMMON_SPEC = common.build();

        SettingsBuilder client = new SettingsBuilder();
        ClientSettings.define(client);
        CLIENT_SPEC = client.build();
    }

    private OutbreakConfig() {
    }
}
