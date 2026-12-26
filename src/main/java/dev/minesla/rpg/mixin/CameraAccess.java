package dev.minesla.rpg.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** O evento de câmera do NeoForge só muda os ângulos; as cenas também precisam mudar o lugar. */
@Mixin(Camera.class)
public interface CameraAccess {
    @Invoker("setPosition")
    void minesla$setPosition(Vec3 position);
}
