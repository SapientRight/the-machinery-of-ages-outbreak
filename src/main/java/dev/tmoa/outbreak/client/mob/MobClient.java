package dev.tmoa.outbreak.client.mob;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.mob.OutbreakMobs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Models and renderers of the special infected. */
@EventBusSubscriber(modid = OutbreakMod.ID, value = Dist.CLIENT)
public final class MobClient {
    private MobClient() {
    }

    @SubscribeEvent
    static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BruteModel.LAYER, BruteModel::create);
        event.registerLayerDefinition(ScreamerModel.LAYER, ScreamerModel::create);
        event.registerLayerDefinition(StalkerModel.LAYER, StalkerModel::create);
        event.registerLayerDefinition(BloaterModel.LAYER, BloaterModel::create);
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(OutbreakMobs.BRUTE.get(),
                c -> new SpecialRenderer<>(c, new BruteModel(c.bakeLayer(BruteModel.LAYER)), "brute", 1F));
        event.registerEntityRenderer(OutbreakMobs.SCREAMER.get(),
                c -> new SpecialRenderer<>(c, new ScreamerModel(c.bakeLayer(ScreamerModel.LAYER)), "screamer", 0.45F));
        event.registerEntityRenderer(OutbreakMobs.STALKER.get(), StalkerRenderer::new);
        event.registerEntityRenderer(OutbreakMobs.BLOATER.get(), BloaterRenderer::new);
    }
}
