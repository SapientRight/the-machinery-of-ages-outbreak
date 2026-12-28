package dev.tmoa.outbreak.config;

import dev.tmoa.outbreak.OutbreakMod;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Declares settings. Every entry needs a comment, which goes into the file, and gets a translation key of its own from its
 * full path. NeoForge would use the last word alone, so that all entries called "enabled" would share one text.
 */
final class SettingsBuilder {
    private final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
    private final Deque<String> path = new ArrayDeque<>();

    /** Starts a section. Everything until {@link #close} belongs to it. */
    SettingsBuilder open(String name, String comment) {
        path.addLast(name);
        builder.comment(comment).translation(key("")).push(name);
        return this;
    }

    SettingsBuilder close() {
        path.removeLast();
        builder.pop();
        return this;
    }

    BooleanValue flag(String name, boolean normal, String comment) {
        return builder.comment(comment).translation(key(name)).define(name, normal);
    }

    IntValue whole(String name, int normal, int min, int max, String comment) {
        return builder.comment(comment).translation(key(name)).defineInRange(name, normal, min, max);
    }

    DoubleValue decimal(String name, double normal, double min, double max, String comment) {
        return builder.comment(comment).translation(key(name)).defineInRange(name, normal, min, max);
    }

    ModConfigSpec build() {
        return builder.build();
    }

    private String key(String name) {
        String section = String.join(".", path);
        return OutbreakMod.ID + ".configuration." + section + (section.isEmpty() || name.isEmpty() ? "" : ".") + name;
    }
}
