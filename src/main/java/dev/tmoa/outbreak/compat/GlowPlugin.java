package dev.tmoa.outbreak.compat;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.util.List;
import java.util.Set;

/**
 * Decides whether the mixins in mixin.glow may touch Entity Model Features and Entity Texture Features. They may only when
 * both mods are here and their code still looks as expected. After an update that changes it, both draw as they always did.
 */
public final class GlowPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String PASS = "traben.entity_texture_features.utils.ETFUtils2",
            TEXTURE = "traben.entity_texture_features.features.texture_handlers.ETFTexture",
            PART = "traben.entity_model_features.models.parts.EMFModelPart";
    private static final String BUFFER = "Lcom/mojang/blaze3d/vertex/VertexConsumer;",
            BOX = "(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;" + BUFFER + "III)V";
    private Boolean fits;

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        if (fits == null) {
            fits = fits();
        }
        return fits;
    }

    private static boolean fits() {
        ClassNode pass = find(PASS), texture = find(TEXTURE), part = find(PART);
        // Shader packs decide for themselves what a transparent pixel does.
        if (pass == null || part == null || find("net.irisshaders.iris.Iris") != null) {
            return false;
        }
        boolean known = texture != null
                && method(texture, "getEmissiveIdentifierOfCurrentState", "()Lnet/minecraft/resources/ResourceLocation;") != null
                && callsOnce(pass, "renderEmissive", "(Ltraben/entity_texture_features/features/texture_handlers/ETFTexture;"
                        + "Ltraben/entity_texture_features/utils/URenderTypeToVertexConsumer;"
                        + "Ltraben/entity_texture_features/utils/ETFUtils2$RenderMethodForOverlay;)Z",
                "traben/entity_texture_features/utils/ETFUtils2$RenderMethodForOverlay", "render", "(" + BUFFER + "I)V")
                && callsOnce(part, "compile", BOX, "net/minecraft/client/model/geom/ModelPart$Cube", "compile", BOX);
        if (!known) {
            LOGGER.info("This version of Entity Model Features or Entity Texture Features is new to Outbreak. "
                    + "Glowing eyes stay as they are");
        }
        return known;
    }

    /** Null without the mod. */
    private static ClassNode find(String name) {
        try {
            return MixinService.getService().getBytecodeProvider().getClassNode(name);
        } catch (Exception | LinkageError missing) {
            return null;
        }
    }

    private static MethodNode method(ClassNode node, String name, String kind) {
        return node.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(kind)).findFirst().orElse(null);
    }

    /** There is one method of this name, and it makes this call in one place. */
    private static boolean callsOnce(ClassNode node, String name, String kind, String owner, String call, String callKind) {
        MethodNode method = method(node, name, kind);
        if (method == null || node.methods.stream().filter(m -> m.name.equals(name)).count() != 1) {
            return false;
        }
        int calls = 0;
        for (var step : method.instructions) {
            if (step instanceof MethodInsnNode c && c.owner.equals(owner) && c.name.equals(call) && c.desc.equals(callKind)) {
                calls++;
            }
        }
        return calls == 1;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> mine, Set<String> others) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
    }

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
    }
}