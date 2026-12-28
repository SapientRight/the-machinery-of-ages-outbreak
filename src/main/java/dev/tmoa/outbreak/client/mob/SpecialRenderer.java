package dev.tmoa.outbreak.client.mob;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.mob.SpecialInfected;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a special infected with one texture named after it. */
class SpecialRenderer<T extends SpecialInfected, M extends SpecialModel<T>> extends MobRenderer<T, M> {
    private final ResourceLocation texture;

    SpecialRenderer(EntityRendererProvider.Context context, M model, String name, float shadow) {
        super(context, model, shadow);
        texture = OutbreakMod.id("textures/entity/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
