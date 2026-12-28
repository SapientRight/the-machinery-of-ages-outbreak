package dev.tmoa.outbreak.climate;

import dev.tmoa.outbreak.OutbreakMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** What a player wears and holds against cold and heat. Everything goes by item tags, so modpacks can add their own. */
final class Clothes {
    private static final TagKey<Item> WARM = tag("warm_clothing"), WINTER = tag("winter_clothing"), HEAT = tag("heat_clothing");
    private static final TagKey<Item> HELD_WARMTH = tag("held_warmth"), HELD_COOLING = tag("held_cooling");
    /** In the order of {@link ClimateMath#COVER}. */
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private Clothes() {
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, OutbreakMod.id(name));
    }

    /** Every piece counts by how much of the body it covers, so that mixed clothing works. */
    static ClimateMath.Clothing of(ServerPlayer player) {
        float light = 0, winter = 0, heat = 0, armor = 0;
        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack worn = player.getItemBySlot(SLOTS[i]);
            float cover = ClimateMath.COVER[i];
            // The better clothing first, in case a mod gives a piece more than one tag.
            if (worn.is(WINTER)) {
                winter += cover;
            } else if (worn.is(HEAT)) {
                heat += cover;
            } else if (worn.is(WARM)) {
                light += cover;
            } else if (worn.getItem() instanceof ArmorItem) {
                armor += cover;
            }
        }
        return new ClimateMath.Clothing(light, winter, heat, armor);
    }

    static boolean holdsWarmth(ServerPlayer player) {
        return holds(player, HELD_WARMTH);
    }

    static boolean holdsCooling(ServerPlayer player) {
        return holds(player, HELD_COOLING);
    }

    private static boolean holds(ServerPlayer player, TagKey<Item> tag) {
        return player.getMainHandItem().is(tag) || player.getOffhandItem().is(tag);
    }
}
