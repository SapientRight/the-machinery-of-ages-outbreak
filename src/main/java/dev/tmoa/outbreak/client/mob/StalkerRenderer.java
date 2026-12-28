package dev.tmoa.outbreak.client.mob;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.mob.Stalker;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.EyesLayer;

/** Two dim eyes are often all that is seen of it at night. */
final class StalkerRenderer extends SpecialRenderer<Stalker, StalkerModel> {
    private static final RenderType EYES = RenderType.eyes(OutbreakMod.id("textures/entity/stalker_eyes.png"));

    StalkerRenderer(EntityRendererProvider.Context context) {
        super(context, new StalkerModel(context.bakeLayer(StalkerModel.LAYER)), "stalker", 0.6F);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    protected float getFlipDegrees(Stalker entity) {
        return 180F;
    }
}
