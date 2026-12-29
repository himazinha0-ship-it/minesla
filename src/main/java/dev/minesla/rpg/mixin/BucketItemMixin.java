package dev.minesla.rpg.mixin;

import dev.minesla.rpg.kingdom.KingdomEvents;
import dev.minesla.rpg.kingdom.court.LordHouses;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Água e lava escorrem e estragariam a cidade: nela, só o criativo e o dono de uma casa esvaziam baldes. */
@Mixin(BucketItem.class)
abstract class BucketItemMixin {
    @Inject(method = "emptyContents(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void minesla$city(Player player, Level level, BlockPos pos, BlockHitResult hit, ItemStack container, CallbackInfoReturnable<Boolean> info) {
        boolean allowed = player != null && player.isCreative() || player instanceof ServerPlayer server && LordHouses.isOwner(server, pos);
        if (!allowed && KingdomEvents.isCity(level, pos)) {
            info.setReturnValue(false);
            if (player instanceof ServerPlayer server) {
                server.inventoryMenu.sendAllDataToRemote();
            }
        }
    }
}
