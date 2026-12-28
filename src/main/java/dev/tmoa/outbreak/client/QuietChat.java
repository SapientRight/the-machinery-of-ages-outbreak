package dev.tmoa.outbreak.client;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.config.ClientSettings;
import net.minecraft.Util;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Keeps the chat for players. Mods, tips and announcements are written to the log. */
public final class QuietChat {
    /** Speech without a signed player behind it, failed deliveries, and answers to a key press. */
    private static final String[] ALLOWED = {
            "chat.type.announcement", "chat.type.emote", "chat.type.text", "chat.type.team.", "commands.message.display.",
            "chat.disabled.", "multiplayer.message_not_delivered", "commands.publish.", "debug.", "screenshot."};
    private static long repliesUntil;

    private QuietChat() {
    }

    /** Opens the chat for the replies of a command. */
    public static void commandSent() {
        repliesUntil = Util.getMillis() + ClientSettings.COMMAND_REPLY_SECONDS.get() * 1000L;
    }

    /** Vanilla marks everything that no player wrote with one of these two tags. Answers to a key press stay. */
    public static boolean hides(Component message, GuiMessageTag tag) {
        if (tag != GuiMessageTag.system() && tag != GuiMessageTag.systemSinglePlayer()
                || !ClientSettings.QUIET_CHAT.get() || Util.getMillis() < repliesUntil
                || startsWith(message, ALLOWED)
                || message.getSiblings().stream().anyMatch(part -> startsWith(part, "debug."))) {
            return false;
        }
        OutbreakMod.LOGGER.info("[Hidden from chat] {}", message.getString());
        return true;
    }

    /** Wounds show on the body chart. The line above the hotbar only answers a treatment, or warns of a cough. */
    public static boolean hidesOverlay(Component message) {
        Minecraft game = Minecraft.getInstance();
        if (!startsWith(message, "triage.", "tmoa_outbreak.") || !ClientSettings.QUIET_ACTION_BAR.get()
                || game.player == null || game.screen != null) {
            return false;
        }
        // A cough draws the infected, so the player has to know about it.
        if (startsWith(message, "tmoa_outbreak.cough")) {
            return false;
        }
        if (BuiltInRegistries.ITEM.getKey(game.player.getMainHandItem().getItem()).getNamespace().equals("triage")) {
            return false;
        }
        OutbreakMod.LOGGER.debug("[Hidden from screen] {}", message.getString());
        return true;
    }

    private static boolean startsWith(Component message, String... prefixes) {
        if (message.getContents() instanceof TranslatableContents text) {
            for (String prefix : prefixes) {
                if (text.getKey().startsWith(prefix)) {
                    return true;
                }
            }
        }
        return false;
    }
}
