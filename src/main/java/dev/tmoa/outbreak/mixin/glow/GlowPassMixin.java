package dev.tmoa.outbreak.mixin.glow;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.tmoa.outbreak.client.GlowingParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import traben.entity_texture_features.features.texture_handlers.ETFTexture;
import traben.entity_texture_features.utils.ETFUtils2;

/** Entity Texture Features: marks the second drawing and its texture. Applied only when GlowPlugin agrees. */
@Mixin(value = ETFUtils2.class, remap = false)
abstract class GlowPassMixin {
    @WrapOperation(method = "renderEmissive", require = 0, at = @At(value = "INVOKE", target = "Ltraben/entity_texture_features/utils/"
            + "ETFUtils2$RenderMethodForOverlay;render(Lcom/mojang/blaze3d/vertex/VertexConsumer;I)V"))
    private static void tmoa_outbreak$glowPass(ETFUtils2.RenderMethodForOverlay drawing, VertexConsumer buffer, int light,
                                              Operation<Void> original, @Local(argsOnly = true) ETFTexture texture) {
        GlowingParts.draw(texture.getEmissiveIdentifierOfCurrentState(), () -> original.call(drawing, buffer, light));
    }
}