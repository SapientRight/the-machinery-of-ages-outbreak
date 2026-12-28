package dev.tmoa.outbreak.config;

import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

/** What one player sees and hears. Nothing here changes the rules. */
public final class ClientSettings {
    public static BooleanValue NIGHT_FOG, HEARTBEAT, DISTANT_SOUNDS, SHOW_MOODLES, SHOW_TEMPERATURE, QUIET_CHAT, QUIET_ACTION_BAR,
            FAST_GLOW;
    public static IntValue NIGHT_FOG_DISTANCE, COMMAND_REPLY_SECONDS;

    private ClientSettings() {
    }

    static void define(SettingsBuilder b) {
        NIGHT_FOG = b.flag("nightFog", true, "Thicker fog in the Overworld at night.");
        NIGHT_FOG_DISTANCE = b.whole("nightFogDistance", 64, 16, 512, "How far you can see on the darkest night, in blocks. Has no effect "
                + "beyond your render distance.");
        HEARTBEAT = b.flag("panicHeartbeat", true, "A heartbeat while you panic. The more infected you see, the faster it beats.");
        DISTANT_SOUNDS = b.flag("distantSounds", true, "Now and then a sound in the dark behind you, with nothing there.");
        SHOW_MOODLES = b.flag("showMoodles", true, "Icons for panic, exhaustion and sickness on the right edge. Off keeps the vanilla "
                + "screen. With Vulnus, sickness is in its row of icons instead.");
        QUIET_CHAT = b.flag("quietChat", false, "Only players write in chat. Everything else, including deaths, joins and the warnings of "
                + "Triage, goes to the log instead.");
        QUIET_ACTION_BAR = b.flag("quietActionBar", false, "Hide wound and illness lines above the hotbar unless you hold a medical item "
                + "or have a menu open. A cough always shows.");
        COMMAND_REPLY_SECONDS = b.whole("commandReplySeconds", 10, 0, 600, "Seconds in which replies stay visible after you run a command, "
                + "while the quiet chat is on.");
        SHOW_TEMPERATURE = b.flag("showTemperature", true, "One small icon while you are cold or hot, and your breath. Works without the "
                + "other icons. Hidden while Vulnus shows it by shivering and sweat.");
        FAST_GLOW = b.flag("fastGlow", true, "Glowing eyes cost less time: parts of a model without glowing pixels are not drawn a second "
                + "time. The picture stays the same. Only with Entity Model Features and Entity Texture Features.");
    }
}
