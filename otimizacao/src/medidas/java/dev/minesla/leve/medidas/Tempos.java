package dev.minesla.leve.medidas;

import com.sun.management.GarbageCollectionNotificationInfo;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.management.NotificationEmitter;
import javax.management.openmbean.CompositeData;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Guarda o tempo de cada quadro e de cada tick do servidor, separado por etapa. */
final class Tempos {
    private static final class Etapa {
        private long[] quadros = new long[4096];
        private int total;
        private final long[] ticks = new long[20_000];
        private int totalTicks;
        private int limpezas;
        private long tempoLimpando;
        private long piorLimpeza;
    }

    private static final Map<String, Etapa> ETAPAS = new LinkedHashMap<>();
    private static volatile Etapa atual;
    private static long quadroAnterior;
    private static long inicioTick;

    private Tempos() {}

    static void iniciar() {
        vigiarLimpezas();
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> {
            long agora = System.nanoTime();
            Etapa etapa = atual;
            if (etapa != null && quadroAnterior != 0) {
                if (etapa.total == etapa.quadros.length) {
                    etapa.quadros = Arrays.copyOf(etapa.quadros, etapa.total * 2);
                }
                etapa.quadros[etapa.total++] = agora - quadroAnterior;
            }
            quadroAnterior = agora;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre event) -> inicioTick = System.nanoTime());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            Etapa etapa = atual;
            if (etapa != null && inicioTick != 0 && etapa.totalTicks < etapa.ticks.length) {
                etapa.ticks[etapa.totalTicks++] = System.nanoTime() - inicioTick;
            }
        });
    }

    /** Pausas do coletor de lixo do Java, em que o jogo inteiro para. As fases que rodam junto com o jogo não contam. */
    private static void vigiarLimpezas() {
        for (GarbageCollectorMXBean coletor : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (coletor.getName().contains("Concurrent") || coletor.getName().contains("Cycles")) {
                continue;
            }
            ((NotificationEmitter) coletor).addNotificationListener((aviso, extra) -> {
                Etapa etapa = atual;
                if (etapa != null && aviso.getType().equals(GarbageCollectionNotificationInfo.GARBAGE_COLLECTION_NOTIFICATION)) {
                    long tempo = GarbageCollectionNotificationInfo.from((CompositeData) aviso.getUserData()).getGcInfo().getDuration();
                    etapa.limpezas++;
                    etapa.tempoLimpando += tempo;
                    etapa.piorLimpeza = Math.max(etapa.piorLimpeza, tempo);
                }
            }, null, null);
        }
    }

    private static long acima(long[] quadros, int milissegundos) {
        return Arrays.stream(quadros).filter(tempo -> tempo > milissegundos * 1_000_000L).count();
    }

    /** Passa a contar na etapa indicada; {@code null} para de contar. Etapas repetidas somam. */
    static void etapa(String nome) {
        atual = nome == null ? null : ETAPAS.computeIfAbsent(nome, chave -> new Etapa());
        quadroAnterior = 0;
    }

    static void relatorio() {
        ETAPAS.forEach((nome, etapa) -> {
            long[] quadros = Arrays.copyOf(etapa.quadros, etapa.total);
            long[] ticks = Arrays.copyOf(etapa.ticks, etapa.totalTicks);
            Arrays.sort(quadros);
            Arrays.sort(ticks);
            System.out.printf("[quedas] %-30s acima de 25 ms %4d, 50 ms %4d, 100 ms %3d, pior %6.1f ms | limpezas de memoria %3d, somam %5d ms, pior %4d ms%n",
                    nome, acima(quadros, 25), acima(quadros, 50), acima(quadros, 100), em(quadros, 1), etapa.limpezas, etapa.tempoLimpando, etapa.piorLimpeza);
            System.out.printf("[medida] %-44s quadros %5d media %6.2f mediana %6.2f p99 %6.2f ms | ticks %4d media %6.2f mediana %6.2f p99 %6.2f ms%n",
                    nome, quadros.length, media(quadros), em(quadros, 0.5), em(quadros, 0.99),
                    ticks.length, media(ticks), em(ticks, 0.5), em(ticks, 0.99));
        });
    }

    private static double media(long[] valores) {
        return Arrays.stream(valores).average().orElse(0) / 1e6;
    }

    private static double em(long[] ordenados, double parte) {
        return ordenados.length == 0 ? 0 : ordenados[(int) ((ordenados.length - 1) * parte)] / 1e6;
    }
}
