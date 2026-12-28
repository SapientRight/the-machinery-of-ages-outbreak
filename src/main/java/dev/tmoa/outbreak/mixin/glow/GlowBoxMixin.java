package dev.tmoa.outbreak.mixin.glow;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.tmoa.outbreak.client.GlowingParts;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import traben.entity_model_features.models.parts.EMFModelPart;

/** Entity Model Features: leaves out boxes that show nothing. Applied only when GlowPlugin agrees. */
@Mixin(value = EMFModelPart.class, remap = false)
abstract class GlowBoxMixin {
    @WrapWithCondition(method = "compile", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/"
            + "ModelPart$Cube;compile(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private boolean tmoa_outbreak$glowBox(ModelPart.Cube box, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay,
                                          int color) {
        return GlowingParts.visible(box);
    }
}