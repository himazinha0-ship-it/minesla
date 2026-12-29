package dev.minesla.rpg.mixin;

import dev.minesla.rpg.kingdom.gateway.Gateways;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Perto do centro do mundo, o jogo abriria um portal no meio das casas de Cindária. Na volta, os de lá perguntam para qual reino ir. */
@Mixin(NetherPortalBlock.class)
abstract class NetherPortalBlockMixin {
    @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
    private void minesla$toPlaza(ServerLevel level, Entity entity, BlockPos pos, CallbackInfoReturnable<DimensionTransition> info) {
        DimensionTransition ours = Gateways.nether(level, entity, pos);
        if (ours != null) {
            info.setReturnValue(ours);
        }
    }

    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void minesla$askWhere(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo info) {
        if (level instanceof ServerLevel server && Gateways.touch(server, entity, pos)) {
            info.cancel();
        }
    }
}
