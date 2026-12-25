package dev.minesla.leve.medidas;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexBuffer;
import dev.minesla.leve.client.Ocultavel;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;

/** Confere que as melhorias não mudam o resultado: mesmos blocos e mesma imagem. */
final class Conferencia {
    private static NativeImage antes;
    private static int fotos;
    private static int diferentes;
    private static int escondidos;

    private Conferencia() {}

    /** Troca cada propriedade de cada estado de bloco e de fluido e confere o estado que volta. */
    static void estados() {
        int[] trocas = {0};
        BuiltInRegistries.BLOCK.forEach(bloco -> trocas[0] += conferir(bloco.getStateDefinition()));
        BuiltInRegistries.FLUID.forEach(fluido -> trocas[0] += conferir(fluido.getStateDefinition()));
        System.out.println("[conta] estados: " + trocas[0] + " trocas de propriedade conferidas, todas certas");
    }

    private static <S extends StateHolder<?, S>> int conferir(StateDefinition<?, S> definicao) {
        int trocas = 0;
        for (S estado : definicao.getPossibleStates()) {
            for (Property<?> propriedade : definicao.getProperties()) {
                trocas += conferir(estado, propriedade);
            }
        }
        return trocas;
    }

    private static <S extends StateHolder<?, S>, T extends Comparable<T>> int conferir(S estado, Property<T> propriedade) {
        for (T valor : propriedade.getPossibleValues()) {
            Map<Property<?>, Comparable<?>> esperado = new HashMap<>(estado.getValues());
            esperado.put(propriedade, valor);
            S novo = estado.setValue(propriedade, valor);
            if (!esperado.equals(new HashMap<>(novo.getValues())) || novo != estado.trySetValue(propriedade, valor)) {
                throw new IllegalStateException("Estado errado: " + estado + " com " + propriedade + "=" + valor + " deu " + novo);
            }
        }
        return propriedade.getPossibleValues().size();
    }

    /** Faces do terreno visível que vão para a placa de vídeo a cada quadro. Não depende da velocidade da máquina. */
    static void contarFaces(String nome) {
        try {
            Field visiveis = LevelRenderer.class.getDeclaredField("visibleSections");
            Field indices = VertexBuffer.class.getDeclaredField("indexCount");
            visiveis.setAccessible(true);
            indices.setAccessible(true);
            long total = 0;
            int partes = 0;
            for (Object item : (List<?>) visiveis.get(Minecraft.getInstance().levelRenderer)) {
                SectionRenderDispatcher.RenderSection parte = (SectionRenderDispatcher.RenderSection) item;
                for (RenderType tipo : RenderType.chunkBufferLayers()) {
                    if (!parte.getCompiled().isEmpty(tipo)) {
                        total += indices.getInt(parte.getBuffer(tipo));
                        partes++;
                    }
                }
            }
            System.out.println("[conta] faces, " + nome + ": " + total / 6 + " em " + partes + " partes");
        } catch (ReflectiveOperationException erro) {
            throw new IllegalStateException(erro);
        }
    }

    static void fotografar() {
        antes = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());
    }

    static void comparar(String nome) {
        Minecraft jogo = Minecraft.getInstance();
        NativeImage depois = Screenshot.takeScreenshot(jogo.getMainRenderTarget());
        int pixels = 0;
        for (int x = 0; x < antes.getWidth(); x++) {
            for (int y = 0; y < antes.getHeight(); y++) {
                pixels += diferente(antes.getPixelRGBA(x, y), depois.getPixelRGBA(x, y)) ? 1 : 0;
            }
        }
        int ocultos = 0;
        for (Entity entidade : jogo.level.entitiesForRendering()) {
            ocultos += ((Ocultavel) entidade).leve$oculto() ? 1 : 0;
        }
        fotos++;
        escondidos += ocultos;
        if (pixels > 0) {
            diferentes++;
            Screenshot.grab(jogo.gameDirectory, nome + "-ligado.png", jogo.getMainRenderTarget(), texto -> {});
            System.out.println("[conta] " + nome + ": " + pixels + " pixels diferentes, " + ocultos + " mobs pulados");
        }
        antes.close();
        depois.close();
    }

    /** O jogador balança de leve mesmo parado, então mudanças pequenas de tom não contam. */
    private static boolean diferente(int a, int b) {
        for (int bits = 0; bits < 24; bits += 8) {
            if (Math.abs((a >> bits & 255) - (b >> bits & 255)) > 24) {
                return true;
            }
        }
        return false;
    }

    static void relatorio() {
        System.out.println("[conta] imagem: " + fotos + " posicoes, " + diferentes + " com diferenca, media de " + escondidos / Math.max(1, fotos) + " mobs pulados");
    }
}
