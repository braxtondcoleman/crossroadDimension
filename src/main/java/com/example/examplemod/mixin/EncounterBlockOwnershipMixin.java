package com.example.examplemod.mixin;

import com.example.examplemod.encounter.EncounterManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
abstract class EncounterBlockOwnershipMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void crossroaddimension$releaseReplacedCell(BlockPos pos, BlockState state, int flags,
                                                       CallbackInfoReturnable<BlockState> callback) {
        if (callback.getReturnValue() != null && ((LevelChunk)(Object)this).getLevel() instanceof ServerLevel level) {
            EncounterManager.blockChanged(level, pos, callback.getReturnValue(), state);
            com.example.examplemod.settlement.PartnerService.changed(level,pos);
        }
    }
}
