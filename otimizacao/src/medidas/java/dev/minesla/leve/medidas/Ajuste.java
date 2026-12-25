package dev.minesla.leve.medidas;

import dev.minesla.leve.Ajustes;
import net.neoforged.fml.ModList;

/** O que fica ligado em cada medição. Sem o mod instalado, nada muda. */
enum Ajuste {
    DESLIGADO("desligado", false, Ajustes0.SEM_LIMITE),
    SEM_CORTE("ligado, sem cortar partículas", true, Ajustes0.SEM_LIMITE),
    LIGADO("ligado", true, 4000);

    /** Repetido aqui para esta classe funcionar sem o mod. */
    private static final class Ajustes0 {
        static final int SEM_LIMITE = 16_384;
    }

    final String nome;
    private final boolean ligado;
    private final int particulas;

    Ajuste(String nome, boolean ligado, int particulas) {
        this.nome = nome;
        this.ligado = ligado;
        this.particulas = particulas;
    }

    void aplicar() {
        if (ModList.get().isLoaded("minesla_leve")) {
            ComMod.aplicar(ligado, particulas);
        }
    }

    private static final class ComMod {
        static void aplicar(boolean ligado, int particulas) {
            Ajustes.ocultarMobs = ligado;
            Ajustes.ocultarBlocos = ligado;
            Ajustes.folhasEconomicas = ligado;
            Ajustes.luzDeParticulas = ligado;
            Ajustes.maximoDeParticulas = particulas;
            Ajustes.fpsSemFoco = Ajustes.FPS_SEM_LIMITE;
            Ajustes.fpsMinimizado = Ajustes.FPS_SEM_LIMITE;
        }
    }
}
