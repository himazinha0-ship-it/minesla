package dev.minesla.leve.client;

import dev.minesla.leve.Ajustes;
import java.util.Arrays;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Mostra o FPS e o "mínimo": o FPS do 1% de quadros mais lentos dos últimos segundos, que é o que se sente como travada. */
final class ContadorDeFps {
    private static final int[] TEMPOS = new int[1024];
    private static int posicao;
    private static int guardados;
    private static long anterior;
    private static long proximoTexto;
    private static Component texto = Component.empty();

    private ContadorDeFps() {}

    static void iniciar() {
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> {
            if (Ajustes.contador == Ajustes.Contador.DESLIGADO) {
                guardados = 0;
                anterior = 0;
                return;
            }
            long agora = System.nanoTime();
            if (anterior != 0) {
                TEMPOS[posicao] = (int) Math.min(Integer.MAX_VALUE, agora - anterior);
                posicao = (posicao + 1) % TEMPOS.length;
                guardados = Math.min(TEMPOS.length, guardados + 1);
            }
            anterior = agora;
        });
    }

    static void desenhar(GuiGraphics tela, DeltaTracker tempo) {
        Minecraft jogo = Minecraft.getInstance();
        if (Ajustes.contador == Ajustes.Contador.DESLIGADO || jogo.getDebugOverlay().showDebugScreen()) {
            return;
        }
        long agora = System.nanoTime();
        if (agora >= proximoTexto && guardados > 0) {
            proximoTexto = agora + 500_000_000L;
            texto = montarTexto(jogo.getFps());
        }
        int largura = jogo.font.width(texto);
        int x = tela.guiWidth() - largura - 4;
        tela.fill(x - 2, 2, x + largura + 2, 13, 0x70000000);
        tela.drawString(jogo.font, texto, x, 4, 0xFFFFFF);
    }

    private static Component montarTexto(int fps) {
        // Com a fila parcial, os tempos válidos estão nas posições mais recentes.
        int[] ordenados = new int[guardados];
        for (int i = 0; i < guardados; i++) {
            ordenados[i] = TEMPOS[Math.floorMod(posicao - 1 - i, TEMPOS.length)];
        }
        Arrays.sort(ordenados);
        long minimo = Math.round(1e9 / ordenados[(int) ((guardados - 1) * 0.99)]);
        if (Ajustes.contador == Ajustes.Contador.FPS) {
            return Component.translatable("gui.minesla_leve.contador.texto", fps, minimo);
        }
        Runtime vm = Runtime.getRuntime();
        return Component.translatable("gui.minesla_leve.contador.memoria", fps, minimo, vm.totalMemory() - vm.freeMemory() >> 20, vm.maxMemory() >> 20);
    }
}
