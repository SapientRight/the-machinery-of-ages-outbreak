package dev.tmoa.outbreak.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import dev.tmoa.outbreak.config.ClientSettings;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.Reference2BooleanOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;

import java.io.InputStream;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Entity Texture Features draws a whole model a second time to make a few pixels glow. This finds the boxes on which that
 * second drawing leaves nothing, because every pixel of the glow texture they could show is fully transparent. When in doubt
 * a box is drawn. Only the render thread comes here, through the mixins in mixin.glow.
 */
public final class GlowingParts {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** The only kind of box looked at. It draws exactly the corners it was built with. */
    private static final String BOX = "traben.entity_model_features.models.parts.EMFModelPartCustom$EMFCube";
    private static final Map<ResourceLocation, Optional<Glow>> GLOWS = new HashMap<>();
    private static Glow current;

    private GlowingParts() {
    }

    /** Runs the second drawing with this glow texture. */
    public static void draw(ResourceLocation texture, Runnable drawing) {
        Glow before = current;
        current = texture != null && ClientSettings.FAST_GLOW.get()
                ? GLOWS.computeIfAbsent(texture, GlowingParts::read).orElse(null) : null;
        try {
            drawing.run();
        } finally {
            current = before;
        }
    }

    /** False while the second drawing runs and this box would add nothing to it. */
    public static boolean visible(ModelPart.Cube box) {
        Glow glow = current;
        if (glow == null) {
            return true;
        }
        if (!glow.boxes.containsKey(box)) {
            glow.boxes.put(box, glow.touches(box));
        }
        return glow.boxes.getBoolean(box);
    }

    /** Textures and models are new after a resource reload. */
    static void clear() {
        GLOWS.clear();
    }

    /** Empty for a texture whose pixels on the screen may differ from its file: moving, blurred or made by another mod. */
    private static Optional<Glow> read(ResourceLocation texture) {
        Minecraft minecraft = Minecraft.getInstance();
        try {
            Optional<Resource> file = minecraft.getResourceManager().getResource(texture);
            if (file.isEmpty() || minecraft.getTextureManager().getTexture(texture).getClass() != SimpleTexture.class
                    || file.get().metadata().getSection(AnimationMetadataSection.SERIALIZER).isPresent()
                    || file.get().metadata().getSection(TextureMetadataSection.SERIALIZER)
                            .filter(TextureMetadataSection::isBlur).isPresent()) {
                return Optional.empty();
            }
            try (InputStream in = file.get().open(); NativeImage image = NativeImage.read(in)) {
                int width = image.getWidth(), height = image.getHeight();
                BitSet pixels = new BitSet(width * height);
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        pixels.set(y * width + x, image.getPixelRGBA(x, y) >>> 24 != 0);
                    }
                }
                return Optional.of(new Glow(width, height, pixels, new Reference2BooleanOpenHashMap<>()));
            }
        } catch (Exception e) {
            LOGGER.debug("Cannot read the glow texture {}, so models with it are drawn twice as a whole", texture, e);
            return Optional.empty();
        }
    }

    /** The pixels of one glow texture that can be seen, and what was found out about each box so far. */
    private record Glow(int width, int height, BitSet pixels, Reference2BooleanOpenHashMap<ModelPart.Cube> boxes) {
        boolean touches(ModelPart.Cube box) {
            if (!box.getClass().getName().equals(BOX)) {
                return true;
            }
            Corners corners = new Corners();
            try {
                box.compile(new PoseStack().last(), corners, 0, 0, -1);
            } catch (RuntimeException | LinkageError e) {
                LOGGER.debug("Cannot read a box of a model, so it is always drawn", e);
                return true;
            }
            FloatArrayList found = corners.places;
            // Four corners of two numbers make one side. Anything else is not understood, nor is a box that names no corners:
            // another mod may send them a way of its own.
            if (found.isEmpty() || found.size() % 8 != 0) {
                return true;
            }
            for (int i = 0; i < found.size(); i += 8) {
                if (touches(found, i)) {
                    return true;
                }
            }
            return false;
        }

        /** Looks one pixel further than the side reaches, because the graphics card rounds at the edges. */
        private boolean touches(FloatArrayList found, int start) {
            float left = 1, right = 0, top = 1, bottom = 0;
            for (int i = start; i < start + 8; i += 2) {
                float u = found.getFloat(i), v = found.getFloat(i + 1);
                // Outside of the texture, or not a number.
                if (!(u >= 0 && u <= 1 && v >= 0 && v <= 1)) {
                    return true;
                }
                left = Math.min(left, u);
                right = Math.max(right, u);
                top = Math.min(top, v);
                bottom = Math.max(bottom, v);
            }
            for (int y = (int) (top * height) - 1; y <= (int) (bottom * height) + 1; y++) {
                for (int x = (int) (left * width) - 1; x <= (int) (right * width) + 1; x++) {
                    // Textures repeat beyond their edges.
                    if (pixels.get(Math.floorMod(y, height) * width + Math.floorMod(x, width))) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    /** Takes the place of the screen and only writes down which places of the texture a box shows. */
    private static final class Corners implements VertexConsumer {
        final FloatArrayList places = new FloatArrayList();

        @Override
        public VertexConsumer setUv(float u, float v) {
            places.add(u);
            places.add(v);
            return this;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}