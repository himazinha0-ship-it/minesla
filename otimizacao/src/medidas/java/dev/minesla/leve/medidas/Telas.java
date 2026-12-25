package dev.minesla.leve.medidas;

import static dev.minesla.leve.medidas.Roteiro.comando;
import static dev.minesla.leve.medidas.Roteiro.foto;
import static dev.minesla.leve.medidas.Roteiro.passo;

import com.mojang.blaze3d.platform.InputConstants;
import dev.minesla.leve.Ajustes;
import dev.minesla.leve.client.Perfil;
import dev.minesla.leve.client.TelaLeve;
import java.util.Locale;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import org.lwjgl.glfw.GLFW;

/** Passa pelas telas do mod e tira fotos. */
final class Telas {
    private Telas() {}

    static void montar() {
        Minecraft jogo = Minecraft.getInstance();
        passo(200, () -> {
            jogo.options.guiScale().set(1);
            jogo.resizeDisplay();
        });
        passo(5, () -> jogo.setScreen(new OptionsScreen(null, jogo.options)));
        foto(10, "tela-opcoes");
        passo(5, () -> jogo.setScreen(new VideoSettingsScreen(null, jogo, jogo.options)));
        foto(10, "tela-video");
        passo(5, () -> jogo.setScreen(new TelaLeve(null)));
        foto(10, "tela-leve");
        passo(1, () -> Ajustes.contador = Ajustes.Contador.FPS_E_MEMORIA);
        for (Perfil perfil : Perfil.values()) {
            passo(1, () -> {
                perfil.aplicar();
                jogo.setScreen(new TelaLeve(null));
            });
            passo(5, () -> jogo.setScreen(null));
            foto(120, "perfil-" + perfil.name().toLowerCase(Locale.ROOT));
        }
        passo(1, () -> tecla(true));
        foto(20, "zoom");
        passo(1, () -> tecla(false));
        foto(20, "zoom-solto");
        comando(1, "give @s stone");
    }

    private static void tecla(boolean apertada) {
        KeyMapping.set(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_Z), apertada);
    }

    static void folhas(Ajuste ajuste) {
        Minecraft jogo = Minecraft.getInstance();
        jogo.options.graphicsMode().set(GraphicsStatus.FAST);
        jogo.options.cloudStatus().set(CloudStatus.OFF);
        ajuste.aplicar();
        jogo.levelRenderer.allChanged();
    }

    /** "atual" repete as opções de vídeo que estavam no computador do Ever em 25/12/2026. */
    static void perfil(String nome) {
        Minecraft jogo = Minecraft.getInstance();
        if (!nome.equals("atual")) {
            Perfil.valueOf(nome.toUpperCase(Locale.ROOT)).aplicar();
            return;
        }
        Options opcoes = jogo.options;
        opcoes.graphicsMode().set(GraphicsStatus.FANCY);
        opcoes.renderDistance().set(8);
        opcoes.simulationDistance().set(12);
        opcoes.cloudStatus().set(CloudStatus.FANCY);
        opcoes.particles().set(ParticleStatus.ALL);
        opcoes.entityShadows().set(true);
        opcoes.biomeBlendRadius().set(2);
        opcoes.entityDistanceScaling().set(1.0);
        Ajuste.DESLIGADO.aplicar();
        jogo.levelRenderer.allChanged();
    }
}
