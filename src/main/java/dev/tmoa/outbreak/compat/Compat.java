package dev.tmoa.outbreak.compat;

import net.neoforged.fml.ModList;

/**
 * Which optional mods are here. Classes that name one of them, the bridges, may only be called behind these flags: Java loads
 * a class on first use, so the others never notice a missing mod.
 */
public final class Compat {
    /** The Machinery of Ages: Vulnus. It makes the wounds, and this mod only decides which of them infect. */
    public static final boolean VULNUS = ModList.get().isLoaded("tmoa_health");
    /** Two mods for wounds would hurt twice, so Vulnus comes first. */
    public static final boolean TRIAGE = !VULNUS && ModList.get().isLoaded("triage");

    private Compat() {
    }
}
