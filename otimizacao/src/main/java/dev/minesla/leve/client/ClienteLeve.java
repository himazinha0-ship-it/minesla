package dev.minesla.leve.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.minesla.leve.MineslaLeve;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

@Mod(value = MineslaLeve.ID, dist = Dist.CLIENT)
public final class ClienteLeve {
    static final KeyMapping TECLA_ZOOM = new KeyMapping("key.minesla_leve.zoom", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.minesla_leve");

    public ClienteLeve(IEventBus bus, ModContainer mod) {
        mod.registerExtensionPoint(IConfigScreenFactory.class, (conteiner, anterior) -> new TelaLeve(anterior));
        bus.addListener((RegisterKeyMappingsEvent event) -> event.register(TECLA_ZOOM));
        bus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(MineslaLeve.ID, "contador"), ContadorDeFps::desenhar));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> Visao.novoTick());
        // O céu é a primeira coisa desenhada, com a câmera do quadro já no lugar.
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
                Visao.novoQuadro(event.getCamera().getPosition());
            }
        });
        NeoForge.EVENT_BUS.addListener(ClienteLeve::botaoNasOpcoes);
        ContadorDeFps.iniciar();
        Zoom.iniciar();
    }

    private static void botaoNasOpcoes(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof OptionsScreen || event.getScreen() instanceof VideoSettingsScreen) {
            event.addListener(Button.builder(Component.translatable("gui.minesla_leve.botao"),
                    botao -> Minecraft.getInstance().setScreen(new TelaLeve(event.getScreen()))).bounds(6, 6, 80, 20).build());
        }
    }
}
