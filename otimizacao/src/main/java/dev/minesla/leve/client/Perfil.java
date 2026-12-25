package dev.minesla.leve.client;

import dev.minesla.leve.Ajustes;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;
import net.minecraft.network.chat.Component;

/** Conjuntos prontos de opções, do mod e do próprio jogo. Só mudam algo quando o jogador clica. */
public enum Perfil {
    LEVE("leve", GraphicsStatus.FAST, 6, 5, CloudStatus.OFF, ParticleStatus.DECREASED, false, 1, 0.5, 1000),
    EQUILIBRADO("equilibrado", GraphicsStatus.FAST, 8, 6, CloudStatus.FAST, ParticleStatus.ALL, true, 2, 0.75, 4000),
    BONITO("bonito", GraphicsStatus.FANCY, 12, 8, CloudStatus.FANCY, ParticleStatus.ALL, true, 5, 1, Ajustes.PARTICULAS_SEM_LIMITE);

    final String id;
    private final GraphicsStatus graficos;
    private final int distancia;
    private final int simulacao;
    private final CloudStatus nuvens;
    private final ParticleStatus particulas;
    private final boolean sombras;
    private final int misturaDeBioma;
    private final double distanciaDeMobs;
    private final int maximoDeParticulas;

    Perfil(String id, GraphicsStatus graficos, int distancia, int simulacao, CloudStatus nuvens, ParticleStatus particulas, boolean sombras,
            int misturaDeBioma, double distanciaDeMobs, int maximoDeParticulas) {
        this.id = id;
        this.graficos = graficos;
        this.distancia = distancia;
        this.simulacao = simulacao;
        this.nuvens = nuvens;
        this.particulas = particulas;
        this.sombras = sombras;
        this.misturaDeBioma = misturaDeBioma;
        this.distanciaDeMobs = distanciaDeMobs;
        this.maximoDeParticulas = maximoDeParticulas;
    }

    Component nome() {
        return Component.translatable("gui.minesla_leve.perfil." + id);
    }

    Component detalhes() {
        return Component.translatable("gui.minesla_leve.perfil." + id + ".dica", distancia, simulacao);
    }

    public void aplicar() {
        Minecraft jogo = Minecraft.getInstance();
        Options opcoes = jogo.options;
        opcoes.graphicsMode().set(graficos);
        opcoes.renderDistance().set(distancia);
        opcoes.simulationDistance().set(simulacao);
        opcoes.cloudStatus().set(nuvens);
        opcoes.particles().set(particulas);
        opcoes.entityShadows().set(sombras);
        opcoes.biomeBlendRadius().set(misturaDeBioma);
        opcoes.entityDistanceScaling().set(distanciaDeMobs);
        opcoes.save();
        Ajustes.maximoDeParticulas = maximoDeParticulas;
        Ajustes.ocultarMobs = true;
        Ajustes.ocultarBlocos = true;
        Ajustes.folhasEconomicas = true;
        Ajustes.luzDeParticulas = true;
        Ajustes.salvar();
        if (jogo.level != null) {
            jogo.levelRenderer.allChanged();
        }
    }
}
