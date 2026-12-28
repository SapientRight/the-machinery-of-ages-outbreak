package dev.tmoa.outbreak.client;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.config.CompatSettings;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;

/** Triage paints the whole screen black when a player faints or nods off. The fall stays, the paint does not. */
@EventBusSubscriber(modid = OutbreakMod.ID, value = Dist.CLIENT)
public final class TriageBlackout {
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath("triage", "symptoms");

    private TriageBlackout() {
    }

    @SubscribeEvent
    static void onLayer(RenderGuiLayerEvent.Pre event) {
        if (event.getName().equals(LAYER) && CompatSettings.CLEAR_SIGHT.get()) {
            event.setCanceled(true);
        }
    }
}
