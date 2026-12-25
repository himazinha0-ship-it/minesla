package dev.minesla.leve.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.minesla.leve.Ajustes;
import dev.minesla.leve.client.Visao;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** A partícula só muda de bloco no tick, então a luz dela vale para todos os quadros até o próximo. */
@Mixin(Particle.class)
public abstract class ParticleMixin {
    @Unique
    private int leve$tickDaLuz = -1;

    @Unique
    private int leve$luz;

    @WrapMethod(method = "getLightColor")
    private int leve$luzUmaVezPorTick(float parcial, Operation<Integer> original) {
        if (!Ajustes.luzDeParticulas) {
            return original.call(parcial);
        }
        if (leve$tickDaLuz != Visao.tick()) {
            leve$luz = original.call(parcial);
            leve$tickDaLuz = Visao.tick();
        }
        return leve$luz;
    }
}
