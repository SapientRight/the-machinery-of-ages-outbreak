package dev.tmoa.outbreak.survivor;

import dev.tmoa.outbreak.OutbreakMod;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** The one modifier this mod puts on an attribute of a player. It is never saved, because the next second sets it anew. */
public final class SurvivorModifiers {
    private static final ResourceLocation ID = OutbreakMod.id("survivor");

    private SurvivorModifiers() {
    }

    /** Changes an attribute by a share of its value. 0 removes the change. Does nothing, and sends nothing, if it is already so. */
    public static void set(ServerPlayer player, Holder<Attribute> attribute, double share) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(ID);
        if ((current == null ? 0 : current.amount()) == share) {
            return;
        }
        instance.removeModifier(ID);
        if (share != 0) {
            instance.addTransientModifier(new AttributeModifier(ID, share, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    static void clear(ServerPlayer player) {
        set(player, Attributes.MOVEMENT_SPEED, 0);
        set(player, Attributes.ATTACK_DAMAGE, 0);
        set(player, Attributes.BLOCK_BREAK_SPEED, 0);
    }
}
