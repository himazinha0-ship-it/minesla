package dev.minesla.rpg.mixin;

import dev.minesla.rpg.kingdom.crime.Locks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Uma alavanca do lado de fora não abre o que está trancado. */
@Mixin({DoorBlock.class, TrapDoorBlock.class, FenceGateBlock.class})
abstract class LockedDoorMixin {
    @Inject(method = "neighborChanged", at = @At("HEAD"), cancellable = true)
    private void minesla$locked(BlockState state, Level level, BlockPos pos, Block from, BlockPos fromPos, boolean moved, CallbackInfo info) {
        if (Locks.isLocked(level, pos)) {
            info.cancel();
        }
    }
}
