package dev.minesla.leve.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Aproxima a visão enquanto a tecla está apertada; a roda do mouse muda o quanto. */
final class Zoom {
    private static final double PADRAO = 4;
    private static final double MAXIMO = 20;

    private static double alvo = PADRAO;
    private static double atual = 1;
    private static long ultimo;

    private Zoom() {}

    static void iniciar() {
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov event) -> {
            // O campo de visão da mão é calculado à parte, com valor fixo, e não deve mudar.
            if (event.usedConfiguredFov()) {
                avancar();
                event.setFOV(event.getFOV() / atual);
            }
        });
        NeoForge.EVENT_BUS.addListener((CalculatePlayerTurnEvent event) -> {
            if (atual > 1) {
                // O jogo eleva (0,6 s + 0,2) ao cubo; a conta inversa deixa o giro proporcional ao zoom.
                event.setMouseSensitivity(((event.getMouseSensitivity() * 0.6 + 0.2) / Math.cbrt(atual) - 0.2) / 0.6);
            }
        });
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent event) -> {
            if (ativo()) {
                alvo = Mth.clamp(alvo * Math.pow(1.25, event.getScrollDeltaY()), 1.5, MAXIMO);
                event.setCanceled(true);
            }
        });
    }

    private static boolean ativo() {
        return ClienteLeve.TECLA_ZOOM.isDown() && Minecraft.getInstance().screen == null;
    }

    private static void avancar() {
        long agora = System.nanoTime();
        double segundos = Math.min(0.1, (agora - ultimo) / 1e9);
        ultimo = agora;
        boolean ativo = ativo();
        if (!ativo) {
            alvo = PADRAO;
        }
        double fim = ativo ? alvo : 1;
        atual += (fim - atual) * (1 - Math.exp(-segundos * 18));
        if (Math.abs(fim - atual) < 0.005) {
            atual = fim;
        }
    }
}
