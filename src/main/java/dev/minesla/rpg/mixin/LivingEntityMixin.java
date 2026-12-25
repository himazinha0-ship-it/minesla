package dev.minesla.rpg.mixin;

import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Quem está atordoado não anda nem pensa, mas continua caindo e sendo empurrado. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "isImmobile", at = @At("RETURN"), cancellable = true)
    private void minesla$stunned(CallbackInfoReturnable<Boolean> info) {
        if (!info.getReturnValue() && ((LivingEntity) (Object) this).hasEffect(ModEffects.STUNNED)) {
            info.setReturnValue(true);
        }
    }
}
