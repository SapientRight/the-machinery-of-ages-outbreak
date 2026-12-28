package dev.tmoa.outbreak.client.mob;

import dev.tmoa.outbreak.mob.Bloater;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Flickers faster and faster while it swells. */
final class BloaterRenderer extends SpecialRenderer<Bloater, BloaterModel> {
    BloaterRenderer(EntityRendererProvider.Context context) {
        super(context, new BloaterModel(context.bakeLayer(BloaterModel.LAYER)), "bloater", 0.8F);
    }

    @Override
    protected float getWhiteOverlayProgress(Bloater entity, float partial) {
        float t = entity.since(Bloater.SWELL, partial);
        if (t < 0) {
            return 0F;
        }
        float done = t / Bloater.SWELL_END;
        return (int) (done * done * 14) % 2 == 0 ? 0F : 0.25F + 0.35F * done;
    }
}
