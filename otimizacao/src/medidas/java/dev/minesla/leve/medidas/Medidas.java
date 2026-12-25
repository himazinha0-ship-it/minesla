package dev.minesla.leve.medidas;

import net.neoforged.fml.common.Mod;

@Mod("minesla_leve_medidas")
public final class Medidas {
    public Medidas() {
        String roteiro = System.getProperty("minesla_leve.medir");
        if (roteiro != null) {
            Roteiro.iniciar(roteiro);
        }
    }
}
