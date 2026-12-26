package dev.minesla.rpg.mixin;

import dev.minesla.rpg.client.kingdom.Cinema;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O evento de câmera do NeoForge só muda os ângulos, e o jogo põe a câmera atrás do jogador depois dele. As cenas mudam o lugar aqui, no fim de tudo. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void minesla$scene(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo info) {
        Cinema.View view = Cinema.view(partialTick);
        if (view != null) {
            setRotation(view.yaw(), view.pitch());
            setPosition(view.eye());
        }
    }
}
