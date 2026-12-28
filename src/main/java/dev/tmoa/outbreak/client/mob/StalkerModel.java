package dev.tmoa.outbreak.client.mob;

import dev.tmoa.outbreak.OutbreakMod;
import dev.tmoa.outbreak.mob.Stalker;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Something human once, now on all fours with elbows and knees above its back. */
final class StalkerModel extends SpecialModel<Stalker> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(OutbreakMod.id("stalker"), "main");
    /** Elbow to the ground when the limb hangs straight. */
    private static final float REACH = 19F;
    private static final String[] LIMBS = {"front_right", "front_left", "hind_right", "hind_left"};

    private final ModelPart body, waist, neck, head, jaw;
    private final ModelPart[] upper = new ModelPart[4], lower = new ModelPart[4], hand = new ModelPart[4];

    StalkerModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        waist = body.getChild("waist");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < 4; i++) {
            upper[i] = (i < 2 ? body : waist).getChild(LIMBS[i]);
            lower[i] = upper[i].getChild("lower");
            hand[i] = lower[i].getChild("hand");
        }
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(32, 0).addBox("chest", -4.5F, -3.5F, -8F, 9F, 7F, 10F)
                .texOffs(24, 22).addBox("spine", -0.5F, -5.5F, -7F, 1F, 2F, 9F), PartPose.offset(0F, 13F, 0F));
        PartDefinition waist = body.addOrReplaceChild("waist", CubeListBuilder.create()
                .texOffs(44, 22).addBox("waist", -2.5F, -2F, 0F, 5F, 4F, 7F)
                .texOffs(92, 22).addBox("spine_b", -0.5F, -3.5F, 0F, 1F, 2F, 7F)
                .texOffs(68, 22).addBox("hips", -3.5F, -2.5F, 6F, 7F, 5F, 5F), PartPose.offset(0F, -0.5F, 1.5F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(108, 22).addBox("neck", -1.5F, -1.5F, -5F, 3F, 3F, 6F), PartPose.offset(0F, -1F, -8F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(94, 0).addBox("head", -3F, -4F, -7F, 6F, 5F, 9F), PartPose.offset(0F, 0F, -4F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 36).addBox("jaw", -2.5F, 0F, -7F, 5F, 2F, 7F), PartPose.offset(0F, 1F, 0.5F));
        limb(body, LIMBS[0], -3.5F, -1F, -6F, CubeListBuilder.create()
                .texOffs(70, 0).addBox("arm_r", -1.5F, -11F, -1.5F, 3F, 12F, 3F), CubeListBuilder.create()
                .texOffs(0, 0).addBox("fore_r", -1F, -1F, -1F, 2F, 20F, 2F), CubeListBuilder.create()
                .texOffs(24, 36).addBox("hand_r", -2F, -1F, -6F, 4F, 1F, 7F));
        limb(body, LIMBS[1], 3.5F, -1F, -6F, CubeListBuilder.create()
                .texOffs(82, 0).addBox("arm_l", -1.5F, -11F, -1.5F, 3F, 12F, 3F), CubeListBuilder.create()
                .texOffs(8, 0).addBox("fore_l", -1F, -1F, -1F, 2F, 20F, 2F), CubeListBuilder.create()
                .texOffs(46, 36).addBox("hand_l", -2F, -1F, -6F, 4F, 1F, 7F));
        limb(waist, LIMBS[2], -3F, 0F, 8.5F, CubeListBuilder.create()
                .texOffs(0, 22).addBox("thigh_r", -1.5F, -10F, -1.5F, 3F, 11F, 3F), CubeListBuilder.create()
                .texOffs(16, 0).addBox("shin_r", -1F, -1F, -1F, 2F, 20F, 2F), CubeListBuilder.create()
                .texOffs(68, 36).addBox("toes_r", -2F, -1F, -5F, 4F, 1F, 6F));
        limb(waist, LIMBS[3], 3F, 0F, 8.5F, CubeListBuilder.create()
                .texOffs(12, 22).addBox("thigh_l", -1.5F, -10F, -1.5F, 3F, 11F, 3F), CubeListBuilder.create()
                .texOffs(24, 0).addBox("shin_l", -1F, -1F, -1F, 2F, 20F, 2F), CubeListBuilder.create()
                .texOffs(88, 36).addBox("toes_l", -2F, -1F, -5F, 4F, 1F, 6F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private static void limb(PartDefinition parent, String name, float x, float y, float z,
                             CubeListBuilder upper, CubeListBuilder lower, CubeListBuilder hand) {
        parent.addOrReplaceChild(name, upper, PartPose.offset(x, y, z)).addOrReplaceChild("lower", lower, PartPose.offset(0F, -10F, 0F))
                .addOrReplaceChild("hand", hand, PartPose.offset(0F, REACH, 0F));
    }

    @Override
    public void setupAnim(Stalker mob, float swing, float amount, float age, float yaw, float pitch) {
        reset();
        float partial = age - mob.tickCount;
        float step = swing * 0.9F, breath = Mth.sin(age * 0.09F);
        amount = Math.min(1F, amount * 1.6F);
        float crouch = hold(mob.since(Stalker.CROUCH, partial), 0, 8, 40, 41);
        float leap = hold(mob.since(Stalker.LEAP, partial), 0, 2, 12, 20);
        // Pressed to the ground the elbows go further out.
        float low = 2.2F + crouch * 2.8F + Math.abs(Mth.sin(step)) * 0.7F * amount - breath * 0.25F;
        body.y += low;
        body.zRot = Mth.sin(step) * 0.07F * amount;
        body.xRot = leap * -0.35F + crouch * 0.12F;
        waist.xRot = leap * 0.3F;
        waist.yRot = Mth.sin(step) * 0.12F * amount;
        for (int i = 0; i < 4; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            boolean front = i < 2;
            float phase = step + (i == 0 || i == 3 ? 0F : Mth.PI);
            float reach = Mth.cos(phase) * amount, lift = Math.max(0F, -Mth.sin(phase)) * amount;
            float out = 0.72F + crouch * 0.25F + lift * 0.12F;
            // Fore limbs lean ahead, hind limbs back, the lower part stays close to upright.
            float ahead = (front ? 0.3F : -0.25F) * (1 - crouch * 0.7F) - reach * 0.35F;
            upper[i].zRot = side * out;
            upper[i].xRot = ahead;
            lower[i].xRot = -ahead * 1.2F + reach * -0.35F - lift * 0.3F;
            // Just enough outward lean for the hand to touch the ground, less when it is lifted.
            float elbow = (front ? 12F : 12.5F) + low - 10F * Mth.cos(out) * Mth.cos(ahead);
            float down = (24F - elbow - lift * 4F - crouch * 2.6F) / Mth.cos(ahead + lower[i].xRot);
            float lean = (float) Math.acos(Mth.clamp(down / REACH, 0.2F, 1F));
            lower[i].zRot = -side * (out + lean);
            hand[i].zRot = side * lean;
            hand[i].xRot = -(ahead + lower[i].xRot) + lift * 0.5F;
            if (leap > 0) {
                bend(upper[i], leap, front ? 1.5F : -1.3F, 0F, side * 0.45F);
                bend(lower[i], leap, front ? -2.55F : 2.6F, 0F, side * -0.35F);
                bend(hand[i], leap, front ? 0.6F : -0.6F, 0F, 0F);
            }
        }
        float twitch = (age + mob.getId() * 13) % 90F;
        float tilt = twitch < 6 ? Mth.sin(twitch * 1.1F) * 0.5F : 0F;
        neck.xRot = -0.25F - crouch * 0.2F + body.xRot * -1F;
        neck.yRot = yaw * Mth.DEG_TO_RAD * 0.4F;
        head.yRot = yaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot = pitch * Mth.DEG_TO_RAD + 0.2F;
        head.zRot = 0.15F + tilt;
        jaw.xRot = 0.16F + breath * 0.04F + crouch * 0.45F + leap * 0.9F + Mth.sin(attackTime * Mth.PI) * 0.8F;
        neck.z -= Mth.sin(attackTime * Mth.PI) * 2F;
    }
}
