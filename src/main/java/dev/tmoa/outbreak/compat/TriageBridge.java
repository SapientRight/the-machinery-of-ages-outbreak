package dev.tmoa.outbreak.compat;

import com.claudemods.triage.body.Body;
import com.claudemods.triage.body.BodyHealth;
import com.claudemods.triage.body.BodyPart;
import com.claudemods.triage.body.PartState;
import dev.tmoa.outbreak.infection.HitLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * The only class that touches Triage, written against 2.5.0, which has no public API. It may only be
 * called when Triage is installed, and none of its signatures name a Triage class.
 */
public final class TriageBridge {
    private TriageBridge() {
    }

    /** The health of every body part, by its number. */
    public static float[] snapshot(ServerPlayer player) {
        BodyHealth body = Body.of(player);
        float[] health = new float[BodyPart.VALUES.length];
        for (BodyPart part : BodyPart.VALUES) {
            health[part.ordinal()] = body.part(part).health;
        }
        return health;
    }

    /** The part that lost the most health since the snapshot, or null when nothing was hurt. */
    public static HitLocation.Struck struck(ServerPlayer player, float[] before) {
        BodyHealth body = Body.of(player);
        BodyPart struck = null;
        float most = 0.001F;
        for (BodyPart part : BodyPart.VALUES) {
            float lost = before[part.ordinal()] - body.part(part).health;
            if (lost > most && !body.part(part).gone()) {
                most = lost;
                struck = part;
            }
        }
        return struck == null ? null : new HitLocation.Struck(struck.title(), armorSlot(struck), struck.ordinal());
    }

    private static EquipmentSlot armorSlot(BodyPart part) {
        return switch (part) {
            case HEAD -> EquipmentSlot.HEAD;
            case LEFT_LEG, RIGHT_LEG -> EquipmentSlot.LEGS;
            default -> EquipmentSlot.CHEST;
        };
    }

    /** Lets the thermometer and the surgery of Triage know how cold the body is. Below 1 this is a reading, not an illness. */
    public static void chill(ServerPlayer player, float chill) {
        BodyHealth body = Body.of(player);
        float more = chill - body.chill;
        if (more <= 0) {
            return;
        }
        body.chill = chill;
        if (more > 0.1F) {
            body.setDirty(true);
            Body.sync(player);
        }
    }

    /** Triage only ever raises a bleed, so this never eases a worse one. */
    public static void bleed(ServerPlayer player, int part, boolean heavy) {
        BodyHealth body = Body.of(player);
        body.part(BodyPart.VALUES[part]).startBleeding(heavy ? PartState.BLEED_HEAVY : PartState.BLEED_LIGHT, heavy ? 0 : 2400);
        body.setDirty(true);
        Body.sync(player);
    }
}
