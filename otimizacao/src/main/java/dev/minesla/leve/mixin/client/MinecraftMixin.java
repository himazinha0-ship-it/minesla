package dev.minesla.leve.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.minesla.leve.client.SegundoPlano;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"))
    private int leve$segundoPlano(int limite) {
        return SegundoPlano.limitar(limite);
    }
}
