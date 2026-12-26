package dev.minesla.rpg.mixin;

import dev.minesla.rpg.kingdom.gateway.Gateways;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Com Estelária no End, o portal leva à ilha de entrada, e sair por ele não mostra os créditos do jogo. */
@Mixin(EndPortalBlock.class)
abstract class EndPortalBlockMixin {
    @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
    private void minesla$toEntrance(ServerLevel level, Entity entity, BlockPos pos, CallbackInfoReturnable<DimensionTransition> info) {
        DimensionTransition ours = Gateways.end(level, entity);
        if (ours != null) {
            info.setReturnValue(ours);
        }
    }

    @Inject(method = "entityInside", at = @At("HEAD"))
    private void minesla$skipCredits(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo info) {
        if (entity instanceof ServerPlayer player && KingdomMap.lone(player.serverLevel()) != null) {
            player.seenCredits = true;
        }
    }
}
