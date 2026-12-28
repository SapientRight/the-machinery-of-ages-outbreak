package dev.tmoa.outbreak.climate;

import dev.tmoa.outbreak.OutbreakMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;

/** Finds the fire that warms a player. The search covers about 700 blocks, which is why it runs only every few seconds. */
final class HeatSources {
    private static final TagKey<Block> TAG = TagKey.create(Registries.BLOCK, OutbreakMod.id("heat_sources"));
    private static final int REACH = 5;

    private HeatSources() {
    }

    /** 1 within two blocks of the nearest burning heat source, 0 from seven blocks. */
    static float nearest(ServerLevel level, ServerPlayer player) {
        BlockPos centre = player.blockPosition();
        Vec3 body = player.position().add(0, 1, 0);
        double nearest = 49;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-REACH, -2, -REACH), centre.offset(REACH, 3, REACH))) {
            double distance = pos.distToCenterSqr(body);
            if (distance < nearest && burns(level.getBlockState(pos))) {
                nearest = distance;
            }
        }
        return Mth.clamp((7F - (float) Math.sqrt(nearest)) / 5F, 0F, 1F);
    }

    /** Furnaces and campfires say lit, machines say active, and the burners of Create name their flame. */
    private static boolean burns(BlockState state) {
        if (state.isAir() || !state.is(TAG)) {
            return false;
        }
        for (Property<?> property : state.getProperties()) {
            Object value = state.getValue(property);
            String name = property.getName();
            boolean off = value == Boolean.FALSE && (name.equals("lit") || name.equals("active"));
            boolean noFlame = name.equals("blaze") && value instanceof StringRepresentable flame
                    && flame.getSerializedName().equals("none");
            if (off || noFlame) {
                return false;
            }
        }
        return true;
    }
}
