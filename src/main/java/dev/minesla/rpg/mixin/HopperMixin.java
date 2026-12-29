package dev.minesla.rpg.mixin;

import dev.minesla.rpg.kingdom.crime.Locks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Um funil por baixo não esvazia um baú trancado. */
@Mixin(HopperBlockEntity.class)
abstract class HopperMixin {
    @Inject(method = "suckInItems", at = @At("HEAD"), cancellable = true)
    private static void minesla$locked(Level level, Hopper hopper, CallbackInfoReturnable<Boolean> info) {
        if (Locks.isLocked(level, BlockPos.containing(hopper.getLevelX(), hopper.getLevelY() + 1, hopper.getLevelZ()))) {
            info.setReturnValue(false);
        }
    }
}
