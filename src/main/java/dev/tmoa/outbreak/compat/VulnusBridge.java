package dev.tmoa.outbreak.compat;

import dev.tmoa.health.api.BodyHeatTreatedEvent;
import dev.tmoa.health.api.TraumaApi;
import dev.tmoa.health.api.WoundMadeEvent;
import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.infection.WoundEvents;
import dev.tmoa.outbreak.survivor.SurvivorState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The only class that touches The Machinery of Ages: Vulnus, and only its public API. It may only be called when Vulnus is
 * installed, and none of the signatures used from outside name one of its classes.
 */
public final class VulnusBridge {
    private VulnusBridge() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(WoundMadeEvent.class, VulnusBridge::onWound);
        NeoForge.EVENT_BUS.addListener(BodyHeatTreatedEvent.class, VulnusBridge::onTreated);
        TraumaApi.onWoundStopped(VulnusBridge::onStopped);
    }

    private static boolean carrier(Entity attacker) {
        return attacker != null && attacker.getType().is(OutbreakMod.CARRIERS);
    }

    /** Vulnus has already asked the armor and told the player about the wound. What is left is the infection. */
    private static void onWound(WoundMadeEvent event) {
        if (carrier(event.getDirectAttacker())) {
            WoundEvents.expose(event.getServerPlayer(), event.getWound(), event.getPart());
        }
    }

    private static void onStopped(ServerPlayer player, String part, DamageSource source) {
        if (carrier(source.getDirectEntity())) {
            WoundEvents.armorHeld(player);
        }
    }

    /** A heat pack or cooling cloth. Without this the next call of {@link #climate} would undo it. */
    private static void onTreated(BodyHeatTreatedEvent event) {
        SurvivorState state = event.getServerPlayer().getData(OutbreakMod.SURVIVOR);
        state.bodyHeat = Mth.clamp(state.bodyHeat + (float) event.getChange(), -1F, 1F);
    }

    /** Vulnus forgets both when it hears nothing for ten seconds. */
    public static void climate(ServerPlayer player, float bodyHeat, float wetness) {
        TraumaApi.setBodyHeat(player, bodyHeat);
        TraumaApi.setWetness(player, wetness);
    }

    /** The virus has just made the player cough. The cough of a cold then waits, so that the two do not add up. */
    public static void coughed(ServerPlayer player) {
        TraumaApi.coughed(player);
    }

    /** Whether Vulnus makes ill from cold or from heat. False when that illness is switched off in its config. */
    public static boolean handles(boolean cold) {
        return cold ? TraumaApi.handlesCold() : TraumaApi.handlesHeat();
    }
}