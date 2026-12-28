package dev.tmoa.outbreak.client.mob;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.mob.Brute;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Shoulders wider than a door, a small head hanging between them and one arm grown into a club. tools/mob_textures.py reads the boxes. */
final class BruteModel extends SpecialModel<Brute> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(OutbreakMod.id("brute"), "main");

    private final ModelPart body, chest, head, jaw, rightArm, rightFore, leftArm, leftFore, rightLeg, leftLeg;

    BruteModel(ModelPart root) {
        super(root);
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
        body = root.getChild("body");
        chest = body.getChild("chest");
        head = chest.getChild("head");
        jaw = head.getChild("jaw");
        rightArm = chest.getChild("right_arm");
        rightFore = rightArm.getChild("right_fore");
        leftArm = chest.getChild("left_arm");
        leftFore = leftArm.getChild("left_fore");
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 29).addBox("leg_r", -4F, 0F, -4F, 8F, 14F, 8F)
                .texOffs(94, 51).addBox("foot_r", -4.5F, 11F, -6.5F, 9F, 3F, 4F), PartPose.offset(-5.5F, 10F, 2F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(32, 29).addBox("leg_l", -4F, 0F, -4F, 8F, 14F, 8F)
                .texOffs(120, 51).addBox("foot_l", -4.5F, 11F, -6.5F, 9F, 3F, 4F), PartPose.offset(5.5F, 10F, 2F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(170, 0).addBox("belly", -9F, -11F, -6F, 18F, 12F, 12F), PartPose.offset(0F, 11F, 2F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(0, 0).addBox("chest", -12F, -14F, -8F, 24F, 15F, 14F)
                .texOffs(152, 29).addBox("hump", -10F, -19F, -3F, 17F, 6F, 11F)
                .texOffs(154, 51).addBox("rib_a", 1F, -8F, -9F, 9F, 1F, 1F)
                .texOffs(174, 51).addBox("rib_b", 2F, -5.5F, -9F, 8F, 1F, 1F)
                .texOffs(192, 51).addBox("rib_c", 3F, -3F, -9F, 6F, 1F, 1F), PartPose.offsetAndRotation(0F, -9F, 0F, 0.35F, 0F, 0F));
        chest.addOrReplaceChild("spur_a", CubeListBuilder.create().texOffs(238, 29).addBox("spur_a", -1.5F, -9F, -1.5F, 3F, 9F, 3F),
                PartPose.offsetAndRotation(-9F, -17F, 2F, -0.5F, 0F, -0.45F));
        chest.addOrReplaceChild("spur_b", CubeListBuilder.create().texOffs(86, 51).addBox("spur_b", -1F, -6F, -1F, 2F, 6F, 2F),
                PartPose.offsetAndRotation(-4F, -18F, 5F, -0.8F, 0F, -0.1F));
        chest.addOrReplaceChild("spur_c", CubeListBuilder.create().texOffs(146, 51).addBox("spur_c", -1F, -5F, -1F, 2F, 5F, 2F),
                PartPose.offsetAndRotation(-13F, -13F, -2F, -0.2F, 0F, -0.9F));
        PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(116, 29).addBox("head", -4.5F, -7F, -8F, 9F, 9F, 9F), PartPose.offsetAndRotation(1F, -11F, -7F, -0.35F, 0F, 0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 51).addBox("jaw", -4F, 0F, -7.5F, 8F, 3F, 7F), PartPose.offset(0F, 1.5F, -0.5F));
        PartDefinition right = chest.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(128, 0).addBox("arm_r", -9F, -5F, -5.5F, 10F, 17F, 11F),
                PartPose.offsetAndRotation(-12F, -9F, -1F, -0.35F, 0F, 0.08F));
        PartDefinition fore = right.addOrReplaceChild("right_fore", CubeListBuilder.create()
                .texOffs(76, 0).addBox("fore_r", -6.5F, 0F, -6.5F, 13F, 16F, 13F)
                .texOffs(30, 51).addBox("knuckle", -7.5F, 11F, -8F, 4F, 6F, 4F)
                .texOffs(46, 51).addBox("knuckle_b", -2F, 12F, -8.5F, 4F, 6F, 4F)
                .texOffs(62, 51).addBox("knuckle_c", 3.5F, 11F, -8F, 4F, 6F, 4F), PartPose.offset(-4F, 10F, 0F));
        fore.addOrReplaceChild("spur_d", CubeListBuilder.create().texOffs(78, 51).addBox("spur_d", -1F, -7F, -1F, 2F, 7F, 2F),
                PartPose.offsetAndRotation(-6F, 5F, 3F, -0.5F, 0F, -1.1F));
        PartDefinition left = chest.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(64, 29).addBox("arm_l", 0F, -3F, -3.5F, 7F, 14F, 7F),
                PartPose.offsetAndRotation(12F, -10F, -1F, -0.35F, 0F, -0.12F));
        left.addOrReplaceChild("left_fore", CubeListBuilder.create()
                .texOffs(92, 29).addBox("fore_l", -3F, 0F, -3F, 6F, 13F, 6F)
                .texOffs(208, 29).addBox("hand_l", -4F, 12F, -4F, 7F, 5F, 8F), PartPose.offset(3.5F, 10F, 0F));
        return LayerDefinition.create(mesh, 256, 64);
    }

    @Override
    public void setupAnim(Brute brute, float swing, float amount, float age, float yaw, float pitch) {
        reset();
        float partial = age - brute.tickCount;
        float step = swing * 0.6F, breath = Mth.sin(age * 0.08F);
        rightLeg.xRot = Mth.cos(step) * 1.1F * amount;
        leftLeg.xRot = -rightLeg.xRot;
        body.zRot = Mth.sin(step) * 0.14F * amount;
        body.yRot = Mth.cos(step) * 0.12F * amount;
        body.y += Math.abs(Mth.sin(step)) * 1.5F * amount;
        chest.xRot += breath * 0.025F;
        head.yRot = yaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot += pitch * Mth.DEG_TO_RAD * 0.6F;
        head.zRot = 0.12F + Mth.sin(age * 0.05F) * 0.05F;
        jaw.xRot = 0.25F + breath * 0.08F;
        // The club drags behind the step and barely swings.
        rightArm.xRot += -Mth.cos(step) * 0.35F * amount + breath * 0.02F;
        rightFore.xRot = -0.18F;
        leftArm.xRot += Mth.cos(step) * 0.8F * amount;
        leftArm.zRot += breath * 0.02F;
        leftFore.xRot = -0.35F - 0.2F * amount;

        float t = brute.since(Brute.BLOW, partial);
        float up = hold(t, 0, 7, 7, 10), down = hold(t, 7, 10, 13, Brute.BLOW_END);
        bend(rightArm, up, -2.7F, 0.2F, 0.3F);
        bend(rightArm, down, -1.1F, -0.4F, 0F);
        body.xRot += down * 0.45F - up * 0.2F;
        body.yRot += down * 0.5F - up * 0.4F;
        head.xRot -= down * 0.3F;

        t = brute.since(Brute.SLAM, partial);
        up = hold(t, 0, 14, Brute.SLAM_HIT - 4, Brute.SLAM_HIT);
        down = hold(t, Brute.SLAM_HIT - 4, Brute.SLAM_HIT, 38, Brute.SLAM_END);
        float shake = up * Mth.sin(age * 2.6F) * 0.04F;
        bend(rightArm, up, -2.75F + shake, 0F, -0.2F);
        bend(leftArm, up, -2.75F - shake, 0F, 0.2F);
        bend(rightArm, down, -1.5F, 0F, -0.15F);
        bend(leftArm, down, -1.5F, 0F, 0.15F);
        rightFore.xRot *= 1 - up;
        body.xRot += down * 0.75F - up * 0.3F;
        head.xRot -= down * 0.5F - up * 0.25F;
        jaw.xRot += up * 0.7F;

        t = brute.since(Brute.CHARGE, partial);
        float low = ramp(t, 0, 16);
        body.xRot += low * 0.5F;
        head.xRot -= low * 0.35F;
        body.yRot += low * 0.3F;
        bend(rightArm, low * 0.8F, 0.5F, 0F, 0.35F);
        bend(leftArm, low * 0.6F, -1.4F, 0.3F, 0F);
        jaw.xRot += low * 0.5F;
        if (t > 0 && t < Brute.CHARGE_GO) {
            rightLeg.xRot += low * Math.max(0F, Mth.sin(age * 0.7F)) * 0.6F;
        }

        t = brute.since(Brute.STAGGER, partial);
        float dazed = hold(t, 0, 5, Brute.STAGGER_END - 12, Brute.STAGGER_END);
        body.xRot += dazed * 0.35F;
        body.zRot += dazed * Mth.sin(age * 0.25F) * 0.16F;
        head.xRot += dazed * 0.5F;
        head.zRot += dazed * Mth.sin(age * 0.4F) * 0.35F;
        bend(leftArm, dazed * 0.7F, -1.9F, -0.5F, 0F);
    }
}
