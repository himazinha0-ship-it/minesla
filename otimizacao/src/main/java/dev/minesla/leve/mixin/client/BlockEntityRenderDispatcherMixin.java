package dev.minesla.leve.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.minesla.leve.client.Visao;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;shouldRender(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/phys/Vec3;)Z"))
    private <T extends BlockEntity> boolean leve$atrasDaParede(BlockEntityRenderer<T> desenhista, T bloco, Vec3 camera, Operation<Boolean> original) {
        return original.call(desenhista, bloco, camera)
                && (desenhista.shouldRenderOffScreen(bloco) || !Visao.oculto(bloco, () -> desenhista.getRenderBoundingBox(bloco)));
    }
}
