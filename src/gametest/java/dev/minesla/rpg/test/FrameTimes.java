package dev.minesla.rpg.test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Tempo dos quadros e dos ticks por etapa de um roteiro. Um quadro muito lento mostra o que estava rodando. */
final class FrameTimes {
    private static final long SLOW = 60_000_000L;

    private static final class Phase {
        private long[] frames = new long[1024];
        private int count;
        private long slowestTick;
    }

    private static final Map<String, Phase> PHASES = new LinkedHashMap<>();
    private static volatile Phase current = new Phase();
    private static volatile String name = "";
    private static volatile long frameStart;
    private static volatile long tickStart;
    private static volatile Thread render;
    private static volatile Thread server;

    private FrameTimes() {}

    static void start() {
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> {
            render = Thread.currentThread();
            long now = System.nanoTime();
            if (frameStart != 0) {
                Phase phase = current;
                if (phase.count == phase.frames.length) {
                    phase.frames = Arrays.copyOf(phase.frames, phase.count * 2);
                }
                phase.frames[phase.count++] = now - frameStart;
            }
            frameStart = now;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre event) -> {
            server = Thread.currentThread();
            tickStart = System.nanoTime();
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            current.slowestTick = Math.max(current.slowestTick, System.nanoTime() - tickStart);
            tickStart = 0;
        });
        Thread watcher = new Thread(FrameTimes::watch, "minesla-quadros");
        watcher.setDaemon(true);
        watcher.start();
    }

    private static void watch() {
        long frame = 0;
        long tick = 0;
        while (true) {
            try {
                Thread.sleep(3);
            } catch (InterruptedException exception) {
                return;
            }
            frame = check("quadro", render, frameStart, frame);
            tick = check("tick", server, tickStart, tick);
        }
    }

    private static long check(String what, Thread thread, long start, long reported) {
        if (thread == null || start == 0 || start == reported || System.nanoTime() - start < SLOW) {
            return reported;
        }
        System.out.println("[lento] " + what + ", " + name + "\n    " + String.join("\n    ",
                Arrays.stream(thread.getStackTrace()).limit(45).map(StackTraceElement::toString).toList()));
        return start;
    }

    static void phase(String next) {
        name = next;
        current = PHASES.computeIfAbsent(next, key -> new Phase());
    }

    static void report() {
        PHASES.forEach((key, phase) -> {
            long[] sorted = Arrays.copyOf(phase.frames, phase.count);
            Arrays.sort(sorted);
            if (sorted.length > 0) {
                System.out.printf("[tempo] %-45s quadros %5d  mediana %6.1f ms  p99 %6.1f ms  pior %6.1f ms  pior tick %6.1f ms%n", key,
                        sorted.length, sorted[sorted.length / 2] / 1e6, sorted[(int) (sorted.length * 0.99)] / 1e6,
                        sorted[sorted.length - 1] / 1e6, phase.slowestTick / 1e6);
            }
        });
    }
}
