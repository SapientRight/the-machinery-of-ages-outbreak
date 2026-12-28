package dev.tmoa.outbreak.client;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.climate.Climate;
import dev.tmoa.outbreak.compat.Compat;
import dev.tmoa.outbreak.config.ClientSettings;
import dev.tmoa.outbreak.network.OutbreakNetwork;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;

/** The icons on the right edge. Each stands on a plate whose color goes from grey to red in four levels. */
final class StatusIcons {
    private static final int FRAME = 0xC0101014;
    private static final int[] PLATE = {0xB0585346, 0xB0806020, 0xB0A04818, 0xB0A01C1C};

    private StatusIcons() {
    }

    static void draw(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isCreative() || player.isSpectator()) {
            return;
        }
        OutbreakNetwork.Status status = OutbreakNetwork.current;
        int y = graphics.guiHeight() / 2 - 40;
        if (ClientSettings.SHOW_MOODLES.get()) {
            y = icon(graphics, "panic", level(status.panic(), 2, 6, 12, 18), y);
            // Endurance counts down, so its thresholds are read from the other end.
            y = icon(graphics, "exhausted", level(20 - status.endurance(), 7, 11, 15, 18), y);
            // Vulnus has a row of icons, and the virus stands there instead.
            y = icon(graphics, "sick", Compat.VULNUS ? 0 : status.stage(), y);
        }
        if (ClientSettings.SHOW_TEMPERATURE.get()) {
            icon(graphics, status.heat() < 0 ? "cold" : "hot", Climate.shown(status.heat()), y);
        }
    }

    /** How many of the rising thresholds a value has reached, 0 to 4. */
    private static int level(int value, int... from) {
        int level = 0;
        while (level < from.length && value >= from[level]) {
            level++;
        }
        return level;
    }

    /** Draws one icon and returns where the next one goes. Level 0 takes no room. */
    private static int icon(GuiGraphics graphics, String name, int level, int y) {
        if (level == 0) {
            return y;
        }
        int x = graphics.guiWidth() - 24;
        graphics.fill(x - 1, y - 1, x + 19, y + 19, FRAME);
        graphics.fill(x, y, x + 18, y + 18, PLATE[level - 1]);
        ResourceLocation texture = OutbreakMod.id("textures/gui/moodle/" + name + ".png");
        graphics.blit(texture, x + 1, y + 1, 0, 0, 16, 16, 16, 16);
        return y + 23;
    }
}
