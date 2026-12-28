package dev.tmoa.outbreak.client.mob;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.mob.Bloater;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A belly full of gas on short legs, boils all over it and a head that has sunk into the shoulders. */
final class BloaterModel extends SpecialModel<Bloater> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(OutbreakMod.id("bloater"), "main");

    private final ModelPart body, belly, chest, head, jaw, rightArm, leftArm, rightLeg, leftLeg;

    BloaterModel(ModelPart root) {
        super(root);
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        body = root.getChild("body");
        belly = body.getChild("belly");
        chest = body.getChild("chest");
        head = chest.getChild("head");
        jaw = head.getChild("jaw");
        rightArm = chest.getChild("right_arm");
        leftArm = chest.getChild("left_arm");
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 50).addBox("leg_r", -3.5F, 0F, -3.5F, 7F, 9F, 7F), PartPose.offset(-4.5F, 15F, 1F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(28, 50).addBox("leg_l", -3.5F, 0F, -3.5F, 7F, 9F, 7F), PartPose.offset(4.5F, 15F, 1F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0F, 17F, 1F));
        PartDefinition belly = body.addOrReplaceChild("belly", CubeListBuilder.create()
                .texOffs(0, 0).addBox("belly", -8F, -8F, -7F, 16F, 16F, 14F)
                .texOffs(56, 50).addBox("bulge", -7F, -6.5F, -9.5F, 14F, 13F, 3F)
                .texOffs(104, 66).addBox("bulge_b", -5F, -4.5F, -11F, 10F, 9F, 2F)
                .texOffs(90, 50).addBox("back", -7F, -6.5F, 6.5F, 14F, 12F, 3F)
                .texOffs(60, 0).addBox("side_r", -10.5F, -6F, -5F, 3F, 12F, 11F)
                .texOffs(88, 0).addBox("side_l", 7.5F, -6F, -5F, 3F, 12F, 11F)
                .texOffs(56, 30).addBox("sag", -7F, 6.5F, -8.5F, 14F, 4F, 13F)
                .texOffs(112, 81).addBox("boil_a", 3.5F, -5.5F, -11.5F, 3F, 3F, 3F)
                .texOffs(34, 90).addBox("boil_b", -6.5F, 2.5F, -11.4F, 3F, 3F, 2F)
                .texOffs(0, 90).addBox("boil_c", 9.5F, 0F, -3F, 2F, 3F, 3F)
                .texOffs(30, 81).addBox("boil_d", -11.5F, -4F, 0F, 2F, 4F, 4F)
                .texOffs(42, 81).addBox("boil_e", -4F, -4F, 8F, 4F, 4F, 3F)
                .texOffs(44, 90).addBox("boil_f", 3F, 1F, 8F, 3F, 3F, 2F)
                .texOffs(54, 90).addBox("boil_j", -7.5F, -4.5F, -8F, 2F, 2F, 2F), PartPose.offset(0F, -8F, -1F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(0, 30).addBox("chest", -8F, -6F, -6F, 16F, 8F, 12F)
                .texOffs(56, 81).addBox("boil_g", 3.5F, -7F, 1F, 4F, 3F, 4F)
                .texOffs(10, 90).addBox("boil_h", -7F, -7.5F, -3F, 3F, 3F, 3F), PartPose.offset(0F, -16F, 0F));
        PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 66).addBox("head", -4F, -8F, -5F, 8F, 7F, 8F)
                .texOffs(0, 81).addBox("goitre", -4.5F, 0.5F, -4.5F, 9F, 3F, 6F)
                .texOffs(72, 81).addBox("throat", -2.5F, -1.5F, -4F, 5F, 3F, 4F)
                .texOffs(22, 90).addBox("boil_i", 2.5F, -7.5F, -1F, 3F, 3F, 3F), PartPose.offset(0F, -5F, -4F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(90, 81).addBox("jaw", -3F, 0F, -5.5F, 6F, 2F, 5F), PartPose.offset(0F, -1.5F, 0F));
        chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(32, 66).addBox("arm_r", -4.5F, -2F, -2.5F, 5F, 9F, 5F)
                .texOffs(72, 66).addBox("fore_r", -4F, 7F, -2F, 4F, 8F, 4F), PartPose.offset(-8F, -3F, -1F));
        chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(52, 66).addBox("arm_l", -0.5F, -2F, -2.5F, 5F, 9F, 5F)
                .texOffs(88, 66).addBox("fore_l", 0F, 7F, -2F, 4F, 8F, 4F), PartPose.offset(8F, -3F, -1F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(Bloater mob, float swing, float amount, float age, float yaw, float pitch) {
        reset();
        float partial = age - mob.tickCount;
        float step = swing * 0.8F, breath = Mth.sin(age * 0.07F);
        rightLeg.xRot = Mth.cos(step) * 0.9F * amount;
        leftLeg.xRot = -rightLeg.xRot;
        body.zRot = Mth.sin(step) * 0.16F * amount;
        body.y -= Math.abs(Mth.sin(step)) * 1.2F * amount;
        // The belly follows the step a little late.
        belly.zRot = Mth.sin(step - 0.8F) * 0.06F * amount;
        float wobble = Mth.sin(step * 2 - 0.6F) * 0.03F * amount;
        belly.xScale = belly.zScale = 1F + breath * 0.02F + wobble;
        belly.yScale = 1F - breath * 0.012F - wobble;
        head.yRot = yaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot = pitch * Mth.DEG_TO_RAD * 0.5F + 0.1F;
        head.zRot = -0.14F + Mth.sin(age * 0.05F) * 0.05F;
        jaw.xRot = 0.35F + breath * 0.08F;
        float claw = Mth.sin(attackTime * Mth.PI);
        rightArm.xRot = -0.35F - Mth.cos(step) * 0.4F * amount - claw * 1.2F;
        leftArm.xRot = -0.3F + Mth.cos(step) * 0.4F * amount - claw * 1.2F;
        rightArm.zRot = 0.5F + breath * 0.03F;
        leftArm.zRot = -0.5F - breath * 0.03F;

        float t = mob.since(Bloater.SWELL, partial);
        if (t < 0) {
            return;
        }
        float full = Math.min(1F, t / Bloater.SWELL_END);
        float shake = Mth.sin(age * 2.9F) * 0.03F * full;
        float size = 1F + 0.34F * full * full + 0.05F * Mth.sin(t * 0.5F) + shake;
        belly.xScale = belly.zScale = size;
        belly.yScale = 1F + (size - 1F) * 0.7F;
        chest.y -= full * 2.5F;
        chest.xScale = chest.zScale = 1F + 0.12F * full;
        head.xRot -= full * 0.7F;
        head.zRot += shake * 3;
        jaw.xRot += full * 0.6F;
        rightArm.zRot += full * 0.8F + shake * 2;
        leftArm.zRot -= full * 0.8F - shake * 2;
        body.zRot += shake;
    }
}
