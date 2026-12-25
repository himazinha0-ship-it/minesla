package dev.minesla.leve.medidas;

import net.neoforged.fml.common.Mod;

@Mod("minesla_leve_medidas")
public final class Medidas {
    public Medidas() {
        if (System.getProperty("minesla_leve.medir") != null) {
            Roteiro.iniciar();
        }
    }
}
