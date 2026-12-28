package dev.tmoa.outbreak.horde;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Walks a horde member towards a player in short hops until its own senses take over. */
public final class MarchGoal extends Goal {
    private final PathfinderMob mob;
    private final ServerPlayer player;
    private final int giveUp;
    private int nextPath;

    public MarchGoal(PathfinderMob mob, ServerPlayer player) {
        this.mob = mob;
        this.player = player;
        // Three minutes, so that lost members of a horde do not walk forever.
        this.giveUp = mob.tickCount + 3600;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return mob.getTarget() == null && mob.tickCount < giveUp && player.isAlive() && !player.isRemoved()
                && player.level() == mob.level() && mob.distanceToSqr(player) > 64;
    }

    @Override
    public void tick() {
        if (mob.tickCount < nextPath || !mob.getNavigation().isDone()) {
            return;
        }
        nextPath = mob.tickCount + 10 + mob.getRandom().nextInt(10);
        // Straight for the player, 16 blocks at a time. Around obstacles, any hop that helps.
        Vec3 way = player.position().subtract(mob.position());
        Vec3 ahead = mob.position().add(way.normalize().scale(Math.min(16, way.length())));
        BlockPos ground = mob.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(ahead));
        if (!mob.getNavigation().moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 1.0)) {
            Vec3 step = DefaultRandomPos.getPosTowards(mob, 14, 7, player.position(), Math.PI / 2);
            if (step != null) {
                mob.getNavigation().moveTo(step.x, step.y, step.z, 1.0);
            }
        }
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }
}
