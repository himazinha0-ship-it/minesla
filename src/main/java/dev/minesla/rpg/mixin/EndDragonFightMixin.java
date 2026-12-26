package dev.minesla.rpg.mixin;

import dev.minesla.rpg.kingdom.world.KingdomMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Estelária venceu o dragão há muito tempo: a luta nunca começa e a fonte dele não nasce no meio da cidade. */
@Mixin(EndDragonFight.class)
abstract class EndDragonFightMixin {
    @Shadow
    @Final
    private ServerLevel level;

    @Inject(method = {"tick", "tryRespawn"}, at = @At("HEAD"), cancellable = true)
    private void minesla$noDragon(CallbackInfo info) {
        if (KingdomMap.lone(level) != null) {
            info.cancel();
        }
    }
}
