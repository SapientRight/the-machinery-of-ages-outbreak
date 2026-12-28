package dev.tmoa.outbreak.infection;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.compat.Compat;
import dev.tmoa.outbreak.config.InfectionSettings;
import dev.tmoa.outbreak.mob.Brute;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ArmorItem;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Turns a landed hit from an infected into a scratch, a laceration or a bite. With Vulnus only {@link #expose} is used. */
@EventBusSubscriber(modid = OutbreakMod.ID)
public final class WoundEvents {
    // One hit between the two events below. The server handles one hit at a time, so three fields are enough.
    private static ServerPlayer victim;
    private static float[] before;
    private static boolean teeth;

    private WoundEvents() {
    }

    /** Triage settles the damage at normal priority, so look at the body before and after it. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void beforeTriage(LivingDamageEvent.Pre event) {
        victim = null;
        if (Compat.VULNUS) {
            return;
        }
        Entity attacker = event.getSource().getDirectEntity();
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0
                && attacker != null && attacker.getType().is(OutbreakMod.CARRIERS)) {
            victim = player;
            // A brute only uses its fists.
            teeth = !(attacker instanceof Brute);
            before = HitLocation.snapshot(player);
        }
    }

    /** After every mod had its say, the damage is final and the body part is known. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void afterTriage(LivingDamageEvent.Pre event) {
        if (victim == null || event.getEntity() != victim) {
            return;
        }
        ServerPlayer player = victim;
        victim = null;
        HitLocation.Struck part = event.getNewDamage() > 0 || Compat.TRIAGE ? HitLocation.struck(player, before) : null;
        if (part != null) {
            wound(player, part);
        }
    }

    /** Asks the armor, picks a kind of wound by the weights and lets it infect. */
    private static void wound(ServerPlayer player, HitLocation.Struck part) {
        RandomSource random = player.getRandom();
        if (player.getItemBySlot(part.armor()).getItem() instanceof ArmorItem armor) {
            double block = Math.min(InfectionSettings.ARMOR_BLOCK_MAX.get(),
                    armor.getDefense() * InfectionSettings.ARMOR_BLOCK_PER_POINT.get());
            if (random.nextDouble() < block) {
                armorHeld(player);
                return;
            }
        }
        int scratch = InfectionSettings.SCRATCH_WEIGHT.get();
        int laceration = InfectionSettings.LACERATION_WEIGHT.get();
        int total = scratch + laceration + (teeth ? InfectionSettings.BITE_WEIGHT.get() : 0);
        if (total <= 0) {
            return;
        }
        int roll = random.nextInt(total);
        String name;
        if (roll < scratch) {
            name = "scratch";
        } else if (roll < scratch + laceration) {
            name = "laceration";
            HitLocation.bleed(player, part, false);
        } else {
            name = "bite";
            HitLocation.bleed(player, part, true);
        }
        // The player learns about the wound, never about the infection. Without Triage there is no wound to treat.
        if (Compat.TRIAGE) {
            player.displayClientMessage(Component.translatable("tmoa_outbreak.wound." + name, part.name())
                    .withStyle(name.equals("scratch") ? ChatFormatting.GOLD : ChatFormatting.RED), true);
        }
        expose(player, name, part.armor());
    }

    /** The sound of armor that stopped a wound. */
    public static void armorHeld(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    /** One roll for a wound that an infected made. */
    public static void expose(ServerPlayer player, String wound, Object where) {
        double chance = InfectionOdds.of(wound, InfectionSettings.SCRATCH_INFECTION.get(), InfectionSettings.LACERATION_INFECTION.get(),
                InfectionSettings.BITE_INFECTION.get());
        boolean infects = player.getRandom().nextDouble() < chance;
        OutbreakMod.LOGGER.debug("{} on {}, infects: {}", wound, where, infects);
        if (infects) {
            player.getData(OutbreakMod.SURVIVOR).infect();
        }
    }
}
