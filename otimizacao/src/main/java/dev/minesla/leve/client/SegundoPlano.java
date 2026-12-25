package dev.minesla.leve.client;

import dev.minesla.leve.Ajustes;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Baixa o FPS quando ninguém está olhando para o jogo. */
public final class SegundoPlano {
    private SegundoPlano() {}

    public static int limitar(int limite) {
        Minecraft jogo = Minecraft.getInstance();
        // O jogo só fica sabendo do foco quando ele muda; se a janela já abriu em foco, é preciso perguntar ao sistema.
        if (jogo.isWindowActive()) {
            return limite;
        }
        long janela = jogo.getWindow().getWindow();
        if (GLFW.glfwGetWindowAttrib(janela, GLFW.GLFW_ICONIFIED) == GLFW.GLFW_TRUE) {
            return Math.min(limite, Ajustes.fpsMinimizado);
        }
        return GLFW.glfwGetWindowAttrib(janela, GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE ? limite : Math.min(limite, Ajustes.fpsSemFoco);
    }
}
