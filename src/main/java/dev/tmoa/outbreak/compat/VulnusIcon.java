package dev.tmoa.outbreak.compat;

import dev.tmoa.health.api.StatusIcons;
import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.network.OutbreakNetwork;
import net.minecraft.resources.ResourceLocation;

/** Puts the virus into the row of icons of Vulnus. Client only, and only when Vulnus is installed. */
public final class VulnusIcon {
    /** By stage. The infection stays hidden until it can be heard: the first two stages have no picture. */
    private static final ResourceLocation[] PICTURES = {null, null,
            OutbreakMod.id("virus_1"), OutbreakMod.id("virus_2"), OutbreakMod.id("virus_3")};

    private VulnusIcon() {
    }

    public static void register() {
        StatusIcons.register(() -> PICTURES[OutbreakNetwork.current.stage()]);
    }
}
