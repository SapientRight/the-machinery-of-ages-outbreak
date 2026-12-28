package dev.tmoa.outbreak.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.tmoa.outbreak.horde.RefusedSpawns;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Asks the cap before the game builds a mob. Only saves time, so a game where it does not fit still starts. */
@Mixin(NaturalSpawner.class)
abstract class NaturalSpawnerMixin {
    private static final String SPAWN = "spawnCategoryForPosition(Lnet/minecraft/world/entity/MobCategory;"
            + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/NaturalSpawner$SpawnPredicate;Lnet/minecraft/world/level/NaturalSpawner$AfterSpawnCallback;)V";

    @WrapOperation(method = SPAWN, require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/NaturalSpawner;"
            + "getMobForSpawn(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/EntityType;)"
            + "Lnet/minecraft/world/entity/Mob;"))
    private static Mob tmoa_outbreak$standIn(ServerLevel level, EntityType<?> type, Operation<Mob> original,
                                             @Local BlockPos.MutableBlockPos pos) {
        // The game puts the mob in the middle of this block.
        return RefusedSpawns.create(level, type, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, () -> original.call(level, type));
    }

    @WrapOperation(method = SPAWN, require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;"
            + "addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private static void tmoa_outbreak$keepOut(ServerLevel level, Entity entity, Operation<Void> original) {
        if (!RefusedSpawns.isStandIn(entity)) {
            original.call(level, entity);
        }
    }
}