package dev.minesla.rpg.mixin;

import dev.minesla.rpg.dungeon.DungeonStructure;
import net.minecraft.world.level.levelgen.feature.BasaltColumnsFeature;
import net.minecraft.world.level.levelgen.feature.DeltaFeature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.HugeFungusFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Colunas de basalto, deltas e fungos gigantes de um chunk vizinho, gerado depois, atravessariam as salas de uma dungeon. */
@Mixin({BasaltColumnsFeature.class, DeltaFeature.class, HugeFungusFeature.class})
abstract class NetherFeatureMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void minesla$spareDungeons(FeaturePlaceContext<?> context, CallbackInfoReturnable<Boolean> result) {
        if (DungeonStructure.isNear(context.level(), context.origin())) {
            result.setReturnValue(false);
        }
    }
}
