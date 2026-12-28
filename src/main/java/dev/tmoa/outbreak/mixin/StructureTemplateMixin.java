package dev.tmoa.outbreak.mixin;

import dev.tmoa.outbreak.loot.StructureScarcity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Structures come out of world generation already looted. Placement in a finished world is left alone. */
@Mixin(StructureTemplate.class)
abstract class StructureTemplateMixin {
    @Inject(method = "processBlockInfos(Lnet/minecraft/world/level/ServerLevelAccessor;"
            + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;"
            + "Ljava/util/List;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;)Ljava/util/List;",
            at = @At("RETURN"), cancellable = true)
    private static void tmoa_outbreak$scarcity(ServerLevelAccessor level, BlockPos offset, BlockPos pos, StructurePlaceSettings settings,
                                               List<StructureBlockInfo> infos, StructureTemplate template,
                                               CallbackInfoReturnable<List<StructureBlockInfo>> info) {
        if (level instanceof WorldGenRegion) {
            info.setReturnValue(StructureScarcity.thin(info.getReturnValue(), level.registryAccess()));
        }
    }
}