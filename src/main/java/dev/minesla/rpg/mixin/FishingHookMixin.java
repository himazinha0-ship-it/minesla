package dev.minesla.rpg.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.minesla.rpg.fishing.Angling;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A boia abre o minigame em vez de entregar o peixe na hora, e no Nether ela flutua na lava. */
@Mixin(FishingHook.class)
abstract class FishingHookMixin extends Projectile implements Angling.Bobber {
    @Shadow
    @Final
    private static EntityDataAccessor<Boolean> DATA_BITING;
    @Shadow
    private int nibble;
    @Shadow
    @Final
    private int luck;

    private FishingHookMixin(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Override
    public int minesla$luck() {
        return luck;
    }

    @Override
    public boolean minesla$bite() {
        if (!Angling.isFishable(level().getFluidState(blockPosition()), level())) {
            return false;
        }
        nibble = 100;
        getEntityData().set(DATA_BITING, true);
        return true;
    }

    /** Uma boia não queima, senão pegaria fogo na lava. */
    @Override
    public boolean fireImmune() {
        return true;
    }

    @Inject(method = "retrieve", at = @At("HEAD"), cancellable = true)
    private void minesla$play(ItemStack rod, CallbackInfoReturnable<Integer> info) {
        if (!level().isClientSide) {
            Integer wear = Angling.onRetrieve((FishingHook) (Object) this, rod, nibble);
            if (wear != null) {
                info.setReturnValue(wear);
            }
        }
    }

    /** Durante o minigame o peixe não desiste sozinho. */
    @Inject(method = "catchingFish", at = @At("HEAD"), cancellable = true)
    private void minesla$hold(BlockPos pos, CallbackInfo info) {
        if (Angling.isPlaying((FishingHook) (Object) this)) {
            info.cancel();
        }
    }

    @ModifyExpressionValue(method = {"tick", "getOpenWaterTypeForBlock"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean minesla$lavaFloats(boolean water, @Local FluidState fluid) {
        return water || Angling.isFishable(fluid, level());
    }

    @ModifyExpressionValue(method = "catchingFish", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean minesla$lavaRipples(boolean water) {
        return water || minesla$inLava();
    }

    @ModifyArg(method = "catchingFish", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I"), index = 0)
    private ParticleOptions minesla$lavaSparks(ParticleOptions particle) {
        return minesla$inLava() ? particle == ParticleTypes.FISHING ? ParticleTypes.FLAME : ParticleTypes.SMOKE : particle;
    }

    private boolean minesla$inLava() {
        return level().getFluidState(blockPosition()).is(FluidTags.LAVA) && Angling.isFishable(level().getFluidState(blockPosition()), level());
    }
}
