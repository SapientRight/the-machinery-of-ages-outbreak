package dev.tmoa.outbreak.client.mob;

import dev.tmoa.outbreak.mob.SpecialInfected;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** What the four models share: moving smoothly in and out of a pose. */
abstract class SpecialModel<T extends SpecialInfected> extends HierarchicalModel<T> {
    private final ModelPart root;

    SpecialModel(ModelPart root) {
        this.root = root;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    final void reset() {
        root.getAllParts().forEach(ModelPart::resetPose);
    }

    /** 0 before one moment, 1 after the other, smooth in between. A time below 0 means the action is not running. */
    static float ramp(float time, float from, float to) {
        if (time < 0) {
            return 0F;
        }
        float t = Mth.clamp((time - from) / (to - from), 0F, 1F);
        return t * t * (3 - 2 * t);
    }

    /** Rises between a and b, holds, and falls between c and d. */
    static float hold(float time, float a, float b, float c, float d) {
        return ramp(time, a, b) - ramp(time, c, d);
    }

    static void bend(ModelPart part, float amount, float x, float y, float z) {
        part.xRot = Mth.lerp(amount, part.xRot, x);
        part.yRot = Mth.lerp(amount, part.yRot, y);
        part.zRot = Mth.lerp(amount, part.zRot, z);
    }
}
