package dev.tmoa.outbreak.climate;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Breath that shows in cold air. */
final class ColdBreath {
    private ColdBreath() {
    }

    static void show(ServerPlayer player) {
        Vec3 look = player.getViewVector(1F);
        for (ServerPlayer viewer : player.serverLevel().players()) {
            // Your own breath starts further away and lower, so that it stays small and off the crosshair.
            boolean own = viewer == player;
            double ahead = own ? 1.1 : 0.45, speed = own ? 0.08 : 0.04;
            Vec3 start = player.getEyePosition().add(look.x * ahead, look.y * ahead - (own ? 0.5 : 0.22), look.z * ahead);
            // A count of 0 makes the last numbers a direction.
            player.serverLevel().sendParticles(viewer, ParticleTypes.WHITE_SMOKE, false, start.x, start.y, start.z, 0,
                    look.x * speed, look.y * speed - (own ? 0.01 : 0), look.z * speed, 1);
        }
    }
}
