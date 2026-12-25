package dev.minesla.leve.client;

import com.mojang.serialization.Codec;
import dev.minesla.leve.Ajustes;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Opções do mod, abertas pelo botão no canto da tela de Opções ou de Configurações de vídeo. */
public final class TelaLeve extends OptionsSubScreen {
    private final boolean folhasAntes = Ajustes.folhasEconomicas;

    public TelaLeve(Screen anterior) {
        super(anterior, Minecraft.getInstance().options, Component.translatable("gui.minesla_leve.titulo"));
    }

    @Override
    protected void addOptions() {
        list.addSmall(botao(Perfil.LEVE), botao(Perfil.EQUILIBRADO));
        list.addSmall(botao(Perfil.BONITO), Button.builder(Component.translatable("options.video"),
                clicado -> minecraft.setScreen(new VideoSettingsScreen(this, minecraft, options)))
                .size(150, 20).build());
        list.addSmall(
                liga("ocultar_mobs", Ajustes.ocultarMobs, valor -> Ajustes.ocultarMobs = valor),
                liga("ocultar_blocos", Ajustes.ocultarBlocos, valor -> Ajustes.ocultarBlocos = valor),
                liga("folhas_economicas", Ajustes.folhasEconomicas, valor -> Ajustes.folhasEconomicas = valor),
                liga("luz_de_particulas", Ajustes.luzDeParticulas, valor -> Ajustes.luzDeParticulas = valor),
                numero("maximo_de_particulas", 1, 33, Math.min(33, Ajustes.maximoDeParticulas / 250), 250, valor ->
                        Ajustes.maximoDeParticulas = valor == 33 ? Ajustes.PARTICULAS_SEM_LIMITE : valor * 250),
                numero("fps_sem_foco", 1, 26, Ajustes.fpsSemFoco / 10, 10, valor -> Ajustes.fpsSemFoco = valor * 10),
                numero("fps_minimizado", 1, 26, Ajustes.fpsMinimizado / 10, 10, valor -> Ajustes.fpsMinimizado = valor * 10),
                contador());
    }

    private Button botao(Perfil perfil) {
        return Button.builder(Component.translatable("gui.minesla_leve.perfil", perfil.nome()), clicado -> {
            perfil.aplicar();
            minecraft.setScreen(new TelaLeve(lastScreen));
        }).size(150, 20).tooltip(Tooltip.create(perfil.detalhes())).build();
    }

    private static OptionInstance<Boolean> liga(String id, boolean valor, Consumer<Boolean> mudar) {
        return OptionInstance.createBoolean(chave(id), OptionInstance.cachedConstantTooltip(dica(id)), valor, mudar);
    }

    /** Controle deslizante; o último valor significa "sem limite". */
    private static OptionInstance<Integer> numero(String id, int minimo, int maximo, int valor, int vezes, Consumer<Integer> mudar) {
        return new OptionInstance<>(chave(id), OptionInstance.cachedConstantTooltip(dica(id)),
                (nome, atual) -> CommonComponents.optionNameValue(nome, atual == maximo
                        ? Component.translatable("gui.minesla_leve.sem_limite") : Component.literal(String.valueOf(atual * vezes))),
                new OptionInstance.IntRange(minimo, maximo), Math.clamp(valor, minimo, maximo), mudar);
    }

    private static OptionInstance<Ajustes.Contador> contador() {
        List<Ajustes.Contador> valores = List.of(Ajustes.Contador.values());
        return new OptionInstance<>(chave("contador"), OptionInstance.cachedConstantTooltip(dica("contador")),
                (nome, valor) -> Component.translatable("gui.minesla_leve.contador." + valor.name().toLowerCase(Locale.ROOT)),
                new OptionInstance.Enum<>(valores, Codec.INT.xmap(valores::get, valores::indexOf)), Ajustes.contador, valor -> Ajustes.contador = valor);
    }

    private static String chave(String id) {
        return "gui.minesla_leve." + id;
    }

    private static Component dica(String id) {
        return Component.translatable(chave(id) + ".dica");
    }

    @Override
    public void removed() {
        Ajustes.salvar();
        if (folhasAntes != Ajustes.folhasEconomicas && minecraft.level != null) {
            // As folhas fazem parte do terreno já montado, que precisa ser refeito.
            minecraft.levelRenderer.allChanged();
        }
        super.removed();
    }
}
