package dev.minesla.leve.medidas;

import java.lang.management.ManagementFactory;
import java.util.ArrayDeque;
import java.util.Deque;
import javax.management.ObjectName;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Abre um mundo de semente fixa, monta cenas iguais em toda execução, mede e fecha o jogo. */
final class Roteiro {
    private record Passo(int espera, Runnable acao) {}

    private static final Deque<Passo> PASSOS = new ArrayDeque<>();
    private static boolean pediuMundo;
    private static int espera = 200;

    private Roteiro() {}

    static void iniciar() {
        Tempos.iniciar();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    /** Só depois de o jogo abrir, porque as cenas consultam os mobs registrados. */
    private static void montar() {
        String roteiro = System.getProperty("minesla_leve.medir");
        passo(0, () -> {
            Minecraft jogo = Minecraft.getInstance();
            jogo.options.tutorialStep = TutorialSteps.NONE;
            jogo.getTutorial().setStep(TutorialSteps.NONE);
            jogo.options.pauseOnLostFocus = false;
        });
        comando(1, "gamerule doDaylightCycle false");
        comando(1, "gamerule doWeatherCycle false");
        comando(1, "gamerule doMobSpawning false");
        comando(1, "gamerule sendCommandFeedback false");
        comando(1, "time set noon");
        comando(1, "weather clear");
        comando(1, "kill @e[type=!player]");
        Cenas.montar(roteiro);
        passo(5, Tempos::relatorio);
        // Sem desenho, o driver quebra ao fechar o jogo; sair direto basta para uma medição.
        passo(5, () -> new Thread(() -> System.exit(0)).start());
    }

    static void passo(int espera, Runnable acao) {
        PASSOS.add(new Passo(espera, acao));
    }

    static void comando(int espera, String texto) {
        passo(espera, () -> Minecraft.getInstance().player.connection.sendCommand(texto));
    }

    static void foto(int espera, String nome) {
        passo(espera, () -> {
            Minecraft jogo = Minecraft.getInstance();
            Screenshot.grab(jogo.gameDirectory, nome + ".png", jogo.getMainRenderTarget(), texto -> {});
        });
    }

    /** Memória que sobra depois de uma coleta completa, e o que mais ocupa espaço. */
    static void memoria(String nome) {
        System.gc();
        System.gc();
        Runtime vm = Runtime.getRuntime();
        System.out.printf("[memoria] %s: %.1f MB em uso%n", nome, (vm.totalMemory() - vm.freeMemory()) / 1048576.0);
        try {
            String lista = (String) ManagementFactory.getPlatformMBeanServer().invoke(new ObjectName("com.sun.management:type=DiagnosticCommand"),
                    "gcClassHistogram", new Object[] {new String[0]}, new String[] {String[].class.getName()});
            lista.lines().limit(45).forEach(linha -> System.out.println("[memoria] " + linha));
        } catch (Exception erro) {
            throw new IllegalStateException(erro);
        }
    }

    private static void tick() {
        Minecraft jogo = Minecraft.getInstance();
        if (!pediuMundo) {
            if (jogo.screen instanceof TitleScreen && jogo.getOverlay() == null) {
                pediuMundo = true;
                montar();
                jogo.createWorldOpenFlows().createFreshLevel("medir-" + System.currentTimeMillis(),
                        new LevelSettings("Medir", GameType.CREATIVE, false, Difficulty.HARD, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1234L, true, false),
                        registros -> registros.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(),
                        jogo.screen);
            }
            return;
        }
        if (jogo.player != null) {
            Cenas.Particulas.tick(jogo);
            Cenas.voar(jogo);
        }
        if (jogo.player == null || jogo.getOverlay() != null || espera-- > 0 || PASSOS.isEmpty()) {
            return;
        }
        PASSOS.poll().acao().run();
        espera = PASSOS.isEmpty() ? 0 : PASSOS.peek().espera();
    }
}
