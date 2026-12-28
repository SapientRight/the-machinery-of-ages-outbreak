package dev.tmoa.outbreak.client.mob;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.mob.Screamer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A starved patient in a torn gown: arms to the knees, hair over the face and a jaw that opens far too wide. */
final class ScreamerModel extends SpecialModel<Screamer> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(OutbreakMod.id("screamer"), "main");

    private final ModelPart body, neck, head, jaw, skirt, rightArm, rightFore, leftArm, leftFore, rightLeg, leftLeg;

    ScreamerModel(ModelPart root) {
        super(root);
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        body = root.getChild("body");
        skirt = body.getChild("skirt");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        rightArm = body.getChild("right_arm");
        rightFore = rightArm.getChild("right_fore");
        leftArm = body.getChild("left_arm");
        leftFore = leftArm.getChild("left_fore");
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(32, 0).addBox("leg_r", -1.5F, 0F, -1.5F, 3F, 15F, 3F)
                .texOffs(62, 36).addBox("foot_r", -1.5F, 14F, -4F, 3F, 1F, 3F), PartPose.offset(-2.2F, 9F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(44, 0).addBox("leg_l", -1.5F, 0F, -1.5F, 3F, 15F, 3F)
                .texOffs(74, 36).addBox("foot_l", -1.5F, 14F, -4F, 3F, 1F, 3F), PartPose.offset(2.2F, 9F, 0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(56, 0).addBox("torso", -4F, -13F, -2.5F, 8F, 13F, 5F)
                .texOffs(82, 0).addBox("gown", -4F, -13F, -2.5F, 8F, 13F, 5F, new CubeDeformation(0.4F)), PartPose.offset(0F, 9.5F, 0F));
        body.addOrReplaceChild("skirt", CubeListBuilder.create()
                .texOffs(0, 19).addBox("skirt", -4.5F, 0F, -3F, 9F, 11F, 6F, new CubeDeformation(0.2F)), PartPose.offset(0F, -1F, 0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(110, 19).addBox("neck", -1.5F, -5F, -1.5F, 3F, 6F, 3F), PartPose.offset(0F, -13F, 0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(46, 19).addBox("head", -3.5F, -7F, -4.5F, 7F, 6F, 7F)
                .texOffs(26, 36).addBox("throat", -3F, -1.5F, -2F, 6F, 4F, 4F)
                .texOffs(0, 0).addBox("hair", -4F, -7.6F, -4.9F, 8F, 11F, 8F), PartPose.offset(0F, -4F, 0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 36).addBox("jaw", -3.5F, 0F, -6F, 7F, 3F, 6F), PartPose.offset(0F, -1F, 1.4F));
        PartDefinition right = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(30, 19).addBox("arm_r", -1F, -1F, -1F, 2F, 12F, 2F)
                .texOffs(46, 36).addBox("sleeve_r", -1F, -1F, -1F, 2F, 5F, 2F, new CubeDeformation(0.6F)),
                PartPose.offset(-5F, -11.5F, 0F));
        right.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(74, 19).addBox("fore_r", -1F, 0F, -1F, 2F, 10F, 2F)
                .texOffs(90, 19).addBox("hand_r", -0.5F, 9.5F, -2F, 1F, 7F, 4F), PartPose.offset(0F, 11F, 0F));
        PartDefinition left = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(38, 19).addBox("arm_l", -1F, -1F, -1F, 2F, 12F, 2F)
                .texOffs(54, 36).addBox("sleeve_l", -1F, -1F, -1F, 2F, 5F, 2F, new CubeDeformation(0.6F)), PartPose.offset(5F, -11.5F, 0F));
        left.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(82, 19).addBox("fore_l", -1F, 0F, -1F, 2F, 10F, 2F)
                .texOffs(100, 19).addBox("hand_l", -0.5F, 9.5F, -2F, 1F, 7F, 4F), PartPose.offset(0F, 11F, 0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(Screamer mob, float swing, float amount, float age, float yaw, float pitch) {
        reset();
        float partial = age - mob.tickCount;
        float step = swing * 0.7F, breath = Mth.sin(age * 0.11F);
        // Now and then the whole body jerks.
        float beat = (age + mob.getId() * 17) % 70F;
        float jerk = beat < 5 ? Mth.sin(beat * 1.9F) * 0.35F : 0F;
        rightLeg.xRot = Mth.cos(step) * 0.9F * amount;
        leftLeg.xRot = -rightLeg.xRot;
        skirt.xRot = Math.abs(Mth.cos(step)) * -0.1F * amount;
        body.xRot = 0.16F + breath * 0.015F;
        body.zRot = Mth.sin(step) * 0.08F * amount;
        neck.xRot = 0.3F + jerk * 0.3F;
        head.yRot = yaw * Mth.DEG_TO_RAD;
        head.xRot = pitch * Mth.DEG_TO_RAD - 0.4F;
        head.zRot = 0.22F + jerk;
        jaw.xRot = 0.14F + breath * 0.05F;
        rightArm.xRot = -0.3F - Mth.cos(step) * 0.5F * amount;
        leftArm.xRot = -0.22F + Mth.cos(step) * 0.5F * amount;
        rightArm.zRot = 0.1F + breath * 0.02F;
        leftArm.zRot = -0.1F - breath * 0.02F + jerk * 0.4F;
        rightFore.xRot = -0.35F;
        leftFore.xRot = -0.25F;
        float claw = Mth.sin(attackTime * Mth.PI);
        rightArm.xRot -= claw * 1.7F;
        rightFore.xRot -= claw * 0.4F;
        body.yRot += claw * 0.35F;

        float t = mob.since(Screamer.SCREAM, partial);
        if (t < 0) {
            return;
        }
        float draw = hold(t, 0, 30, Screamer.SCREAM_AT - 3, Screamer.SCREAM_AT + 2);
        float loud = hold(t, Screamer.SCREAM_AT - 3, Screamer.SCREAM_AT + 2, Screamer.SCREAM_END - 12, Screamer.SCREAM_END);
        float shake = Mth.sin(age * 3.1F) * (draw * 0.03F + loud * 0.09F);
        body.xRot += draw * -0.4F + loud * 0.3F;
        neck.xRot += draw * -0.6F - loud * 0.1F;
        neck.xScale = neck.zScale = 1F + draw * 0.9F + loud * (0.5F + shake);
        head.xRot += draw * -0.65F - loud * 0.35F;
        head.zRot = Mth.lerp(Math.max(draw, loud), head.zRot, shake);
        head.yRot += shake;
        jaw.xRot = Mth.lerp(draw, jaw.xRot, 0.65F);
        jaw.xRot = Mth.lerp(loud, jaw.xRot, 1.25F + shake);
        jaw.y += loud * 1F;
        bend(rightArm, draw, 0.5F, 0F, 0.75F);
        bend(leftArm, draw, 0.5F, 0F, -0.75F);
        bend(rightArm, loud, 0.35F + shake, 0F, 1.05F);
        bend(leftArm, loud, 0.35F - shake, 0F, -1.05F);
        rightFore.xRot = Mth.lerp(loud, rightFore.xRot, -0.8F);
        leftFore.xRot = Mth.lerp(loud, leftFore.xRot, -0.8F);
    }
}
