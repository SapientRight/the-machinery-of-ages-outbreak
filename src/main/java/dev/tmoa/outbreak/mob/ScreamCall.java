package dev.tmoa.outbreak.mob;

import dev.tmoa.outbreak.horde.MarchGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The zombies that answer a scream: 18 to 36 blocks away, in the dark, out of the player's sight. Works underground too. */
final class ScreamCall {
    /** From here on a zombie may also appear in plain view, because open ground hides nothing. */
    private static final float FAR = 28;

    private ScreamCall() {
    }

    /** Returns how many came. */
    static int answer(ServerLevel level, ServerPlayer player, int size) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return 0;
        }
        int called = 0;
        for (int tries = 0; tries < 120 && called < size; tries++) {
            BlockPos pos = hidden(level, player);
            if (pos == null) {
                continue;
            }
            Zombie zombie = EntityType.ZOMBIE.spawn(level, pos, MobSpawnType.REINFORCEMENT);
            if (zombie != null && !zombie.isRemoved()) {
                zombie.setTarget(player);
                if (level.canSeeSky(pos)) {
                    zombie.goalSelector.addGoal(1, new MarchGoal(zombie, player));
                }
                called++;
            }
        }
        return called;
    }

    /** One random try. Null when the place is not good. */
    private static BlockPos hidden(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.random;
        float angle = random.nextFloat() * Mth.TWO_PI, distance = 18 + random.nextFloat() * 18;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(player.getX() + Mth.cos(angle) * distance, player.getY() + 6,
                player.getZ() + Mth.sin(angle) * distance);
        if (!level.isPositionEntityTicking(pos)) {
            return null;
        }
        for (int down = 0; down < 14; down++, pos.move(Direction.DOWN)) {
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    || !level.noCollision(EntityType.ZOMBIE.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) {
                continue;
            }
            if (!level.getFluidState(pos).isEmpty() || level.getBrightness(LightLayer.BLOCK, pos) > 0) {
                return null;
            }
            Vec3 head = Vec3.atCenterOf(pos.above());
            boolean seen = level.clip(new ClipContext(player.getEyePosition(), head, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                    player)).getType() == HitResult.Type.MISS;
            return seen && distance < FAR ? null : pos.immutable();
        }
        return null;
    }
}
