package dev.minesla.leve.mixin.client;

import dev.minesla.leve.Ajustes;
import java.util.Map;
import java.util.Queue;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Limita as partículas. Da metade do limite em diante entra uma a cada duas, para o efeito afinar em vez de sumir. */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
    @Shadow
    @Final
    private Map<ParticleRenderType, Queue<Particle>> particles;

    @Unique
    private int leve$total;

    @Unique
    private boolean leve$pular;

    @Inject(method = "tick", at = @At("TAIL"))
    private void leve$contar(CallbackInfo info) {
        int total = 0;
        for (Queue<Particle> fila : particles.values()) {
            total += fila.size();
        }
        leve$total = total;
    }

    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void leve$limitar(Particle particula, CallbackInfo info) {
        int maximo = Ajustes.maximoDeParticulas;
        if (maximo < Ajustes.PARTICULAS_SEM_LIMITE && (leve$total >= maximo || leve$total >= maximo / 2 && (leve$pular = !leve$pular))) {
            info.cancel();
            return;
        }
        leve$total++;
    }
}
