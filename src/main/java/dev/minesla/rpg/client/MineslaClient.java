package dev.minesla.rpg.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.minesla.rpg.Minesla;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/** Parte do mod que só existe no cliente: teclas, telas e HUD. */
@Mod(value = Minesla.MOD_ID, dist = Dist.CLIENT)
public final class MineslaClient {
    public static final KeyMapping STATUS_KEY = new KeyMapping("key.minesla.status", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.minesla");

    public MineslaClient(IEventBus modBus) {
        LevelHud hud = new LevelHud();
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(STATUS_KEY));
        modBus.addListener((RegisterGuiLayersEvent event) ->
                event.registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, Minesla.id("level"), hud));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            hud.tick();
            openRequestedScreens();
        });
    }

    private static void openRequestedScreens() {
        Minecraft minecraft = Minecraft.getInstance();
        while (STATUS_KEY.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) {
                minecraft.setScreen(new StatusScreen());
            }
        }
    }
}
