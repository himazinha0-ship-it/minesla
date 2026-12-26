package dev.minesla.leve.medidas;

import static dev.minesla.leve.medidas.Roteiro.comando;
import static dev.minesla.leve.medidas.Roteiro.foto;
import static dev.minesla.leve.medidas.Roteiro.passo;

import dev.minesla.leve.Ajustes;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.fml.ModList;

/** Cenas iguais em toda execução. Cada uma é medida com a melhoria desligada e ligada, em rodadas alternadas. */
final class Cenas {
    private static final int RODADAS = 3;
    private static final int TICKS = 60;

    private Cenas() {}

    static void montar(String roteiro) {
        comando(1, "tp @s -402 110 -61 45 25");
        passo(1, () -> {
            Minecraft.getInstance().player.getAbilities().flying = true;
            Minecraft.getInstance().player.onUpdateAbilities();
        });
        if (roteiro.equals("memoria")) {
            passo(300, () -> Roteiro.memoria("mundo carregado"));
            return;
        }
        if (roteiro.equals("conferir")) {
            passo(20, Conferencia::estados);
            imagens();
            return;
        }
        if (roteiro.equals("quadros")) {
            foto(300, "mundo");
            medir("mundo aberto", Ajuste.DESLIGADO, Ajuste.LIGADO);
            sala();
            foto(80, "sala");
            medir("sala escondida", Ajuste.DESLIGADO, Ajuste.LIGADO);
            comando(0, "kill @e[type=!player]");
            particulas();
        }
        if (roteiro.equals("folhas")) {
            comando(1, "gamemode spectator");
            comando(1, "tick freeze");
            passo(0, () -> Ajustes.contador = Ajustes.Contador.DESLIGADO);
            for (int rodada = 0; rodada < 2; rodada++) {
                for (Ajuste ajuste : new Ajuste[] {Ajuste.DESLIGADO, Ajuste.LIGADO}) {
                    passo(0, () -> Telas.folhas(ajuste));
                    passo(rodada == 0 && ajuste == Ajuste.DESLIGADO ? 500 : 200, () -> Tempos.etapa("floresta, " + ajuste.nome));
                    passo(80, () -> Tempos.etapa(null));
                    passo(0, () -> {
                        Conferencia.contarFaces(ajuste.nome);
                        if (ajuste == Ajuste.DESLIGADO) {
                            Conferencia.fotografar();
                        } else {
                            Conferencia.comparar("floresta");
                        }
                    });
                    foto(0, "floresta-" + ajuste.name().toLowerCase(Locale.ROOT));
                }
            }
            passo(0, Conferencia::relatorio);
        }
        if (roteiro.equals("quedas")) {
            quedas();
        }
        if (roteiro.equals("telas")) {
            Telas.montar();
        }
        if (roteiro.equals("perfis")) {
            passo(300, () -> {});
            for (int rodada = 0; rodada < 2; rodada++) {
                for (String perfil : new String[] {"atual", "equilibrado", "leve"}) {
                    passo(0, () -> Telas.perfil(perfil));
                    passo(200, () -> Tempos.etapa("perfil " + perfil));
                    passo(80, () -> {
                        Tempos.etapa(null);
                        Conferencia.contarFaces(perfil);
                    });
                }
            }
        }
    }

    /** Como se joga: FPS limitado a 60, um voo de 1 minuto por terreno que ainda não existe e depois 300 mobs por perto. */
    private static void quedas() {
        passo(0, () -> {
            Minecraft.getInstance().options.framerateLimit().set(60);
            if (ModList.get().isLoaded("minesla_leve")) {
                Ajuste.LIGADO.aplicar();
            }
        });
        comando(1, "gamemode spectator");
        comando(1, "tp @s -402 140 -61 -90 20");
        passo(200, () -> {
            Tempos.etapa("voo por terreno novo");
            voando = true;
        });
        passo(1200, () -> {
            voando = false;
            Tempos.etapa(null);
            System.out.println("[conta] voou ate x " + Minecraft.getInstance().player.getX());
        });
        comando(1, "gamemode creative");
        comando(1, "tp @s -400 200 -60 0 10");
        comando(100, "gamerule maxEntityCramming 0");
        comando(1, "fill -430 199 -70 -370 199 -10 grass_block");
        comando(1, "time set midnight");
        String[] tipos = {"zombie", "cow", "sheep", "skeleton", "pig", "villager"};
        for (int i = 0; i < 300; i++) {
            comando(i % 10 == 0 ? 1 : 0, "summon " + tipos[i % 6] + " " + (-428 + i % 30 * 1.9) + " 200 " + (-55 + i / 30 * 4)
                    + " {Silent:1b,PersistenceRequired:1b}");
        }
        passo(100, () -> Tempos.etapa("300 mobs por perto"));
        passo(300, () -> Tempos.etapa(null));
        passo(5, () -> Roteiro.memoria("no fim"));
    }

    private static boolean voando;

    /** 12 blocos por segundo, um pouco mais rápido que a cavalo. */
    static void voar(Minecraft jogo) {
        if (voando) {
            jogo.player.setPos(jogo.player.getX() + 0.6, 140, -61);
        }
    }

    private static void medir(String cena, Ajuste... ajustes) {
        for (int rodada = 0; rodada < RODADAS; rodada++) {
            for (Ajuste ajuste : ajustes) {
                passo(0, () -> {
                    Tempos.etapa(null);
                    ajuste.aplicar();
                });
                passo(10, () -> Tempos.etapa(cena + ", " + ajuste.nome));
                passo(TICKS, () -> Tempos.etapa(null));
            }
        }
    }

    /** Sala fechada de pedra em frente ao jogador, com baús, placas e mobs parados que ele não vê. */
    private static void sala() {
        comando(1, "tp @s -400 200 -60 0 0");
        comando(60, "fill -414 198 -50 -386 206 -26 stone");
        comando(1, "fill -413 199 -49 -387 205 -27 air");
        for (int y = 199; y <= 201; y += 2) {
            for (int z = -36; z <= -28; z += 2) {
                comando(0, "fill -412 " + y + " " + z + " -388 " + y + " " + z + " chest");
            }
        }
        for (int i = 0; i < 100; i++) {
            comando(0, "summon " + new String[] {"zombie", "cow", "villager", "skeleton"}[i % 4] + " " + (-412 + i % 25) + " 199 " + (-48 + i / 25 * 3)
                    + " {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
        }
    }

    private static void particulas() {
        comando(5, "tp @s -400 230 -60 0 0");
        passo(20, () -> Particulas.ligar(true));
        foto(80, "particulas");
        medir("muitas particulas", Ajuste.values());
        passo(0, () -> Particulas.ligar(false));
    }

    /** Casa com portas, janelas e frestas, vista de vários lugares: a imagem tem de ser a mesma com e sem as melhorias. */
    private static void imagens() {
        comando(1, "gamerule randomTickSpeed 0");
        comando(1, "tp @s -400 201 -64 0 0");
        comando(60, "fill -420 199 -70 -380 199 -20 smooth_stone");
        comando(1, "fill -412 200 -56 -388 206 -32 stone_bricks hollow");
        comando(1, "fill -400 200 -56 -400 206 -32 stone_bricks");
        comando(1, "fill -406 201 -56 -406 202 -56 air");
        comando(1, "fill -394 202 -56 -392 203 -56 glass");
        comando(1, "fill -412 201 -46 -412 201 -46 air");
        comando(1, "fill -400 201 -40 -400 202 -40 air");
        comando(1, "fill -388 202 -48 -388 202 -44 oak_leaves[persistent=true]");
        comando(1, "fill -404 206 -44 -402 206 -42 air");
        String[] mobs = {"zombie", "cow", "villager", "skeleton", "creeper", "item_frame", "armor_stand", "chicken"};
        // Com o RPG instalado, a casa se enche dos mobs das dungeons dele.
        List<String> dungeons = BuiltInRegistries.ENTITY_TYPE.holders().filter(tipo -> tipo.key().location().getNamespace().equals("minesla")
                && tipo.value().canSummon() && tipo.value().getCategory() == MobCategory.MONSTER).map(tipo -> tipo.key().location().toString()).toList();
        String[] blocos = {"chest", "red_bed", "white_banner", "oak_sign", "shulker_box", "skeleton_skull", "ender_chest", "bell"};
        for (int i = 0; i < 64; i++) {
            int x = -410 + i % 8 * 3 - (i % 8 > 3 ? 1 : 0);
            int z = -54 + i / 8 * 3;
            String mob = dungeons.isEmpty() ? mobs[i % 8] : dungeons.get(i % dungeons.size());
            comando(0, "summon " + mob + " " + x + ".5 201 " + z + ".5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[" + i * 37 % 360 + "f,0f]}");
            comando(0, "setblock " + (x + 1) + " 201 " + (z + 1) + " " + blocos[(i / 8 + i) % 8]);
        }
        comando(20, "tick freeze");
        // No modo criativo, os mobs empurrariam o jogador e a imagem mudaria sozinha.
        comando(1, "gamemode spectator");
        Random sorte = new Random(7);
        for (int i = 0; i < 60; i++) {
            // Metade de fora da casa, metade de dentro, sempre olhando mais ou menos para o meio.
            double raio = i % 2 == 0 ? 14 + sorte.nextDouble() * 10 : 3 + sorte.nextDouble() * 6;
            double angulo = sorte.nextDouble() * Math.PI * 2;
            double x = -400 + Math.cos(angulo) * raio;
            double z = -44 + Math.sin(angulo) * raio;
            double y = 200.5 + sorte.nextDouble() * (i % 4 == 0 ? 9 : 3);
            String nome = "conferir-" + i;
            comando(1, String.format(Locale.ROOT, "tp @s %.3f %.3f %.3f facing -400 201 -44", x, y, z));
            passo(0, Ajuste.DESLIGADO::aplicar);
            passo(12, Conferencia::fotografar);
            foto(0, nome);
            passo(0, Ajuste.LIGADO::aplicar);
            passo(14, () -> Conferencia.comparar(nome));
        }
        passo(1, Conferencia::relatorio);
    }

    static final class Particulas {
        private static boolean ligadas;
        private static BiConsumer<Integer, Minecraft> gerar = (i, jogo) -> jogo.level.addParticle(
                i % 3 == 0 ? ParticleTypes.FLAME : i % 3 == 1 ? ParticleTypes.CRIT : ParticleTypes.CLOUD,
                jogo.player.getX() + jogo.level.random.nextGaussian() * 12, jogo.player.getY() + jogo.level.random.nextGaussian() * 6,
                jogo.player.getZ() + 14 + jogo.level.random.nextGaussian() * 12, 0, 0.02, 0);

        private Particulas() {}

        static void ligar(boolean valor) {
            ligadas = valor;
        }

        static void tick(Minecraft jogo) {
            for (int i = 0; ligadas && i < 300; i++) {
                gerar.accept(i, jogo);
            }
        }
    }
}
