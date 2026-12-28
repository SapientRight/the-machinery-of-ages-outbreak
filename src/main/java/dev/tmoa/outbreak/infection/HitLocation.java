package dev.tmoa.outbreak.infection;

import dev.tmoa.outbreak.compat.Compat;
import dev.tmoa.outbreak.compat.TriageBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;

/** Where a hit lands. With Triage it is a real body part; without it health stays vanilla and only the armor matters. */
public final class HitLocation {
    private HitLocation() {
    }

    /** Name and index belong to Triage and are unused without it. */
    public record Struck(Object name, EquipmentSlot armor, int index) {
    }

    /** The health of every body part, or null without Triage. */
    static float[] snapshot(ServerPlayer player) {
        return Compat.TRIAGE ? TriageBridge.snapshot(player) : null;
    }

    /** The part that was hurt since the snapshot. Without Triage one by chance, the chest most often. */
    static Struck struck(ServerPlayer player, float[] before) {
        return Compat.TRIAGE ? TriageBridge.struck(player, before) : new Struck("", anySlot(player.getRandom()), -1);
    }

    private static EquipmentSlot anySlot(RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 15 ? EquipmentSlot.HEAD : roll < 75 ? EquipmentSlot.CHEST : EquipmentSlot.LEGS;
    }

    static void bleed(ServerPlayer player, Struck part, boolean heavy) {
        if (Compat.TRIAGE) {
            TriageBridge.bleed(player, part.index(), heavy);
        }
    }
}
