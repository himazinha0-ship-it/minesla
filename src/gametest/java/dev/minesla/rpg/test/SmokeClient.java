package dev.minesla.rpg.test;

import dev.minesla.rpg.client.StatusScreen;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.TitleScreen;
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

/** Roteiro automático: cria um mundo, passa pelas telas do mod, salva imagens e fecha o jogo. */
final class SmokeClient {
    private record Step(int waitTicks, Runnable action) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean worldRequested;
    private static int wait = 100;

    private SmokeClient() {}

    static void start() {
        command(0, "time set noon");
        shot(20, "1-hud-inicial");
        command(5, "minesla xp @s 200");
        shot(20, "2-subiu-de-nivel");
        command(60, "minesla nivel @s 300");
        command(5, "give @s minesla:oblivion_orb 3");
        command(5, "give @s diamond_sword");
        step(80, () -> Minecraft.getInstance().setScreen(new StatusScreen()));
        shot(20, "3-tela-de-status");
        // Botoes na ordem: menos e mais de cada atributo, depois confirmar e desfazer.
        step(5, () -> press(1, 150));
        step(5, () -> { press(3, 148); press(5, 150); press(7, 150); });
        shot(10, "4-pontos-pendentes");
        step(5, () -> press(12, 1));
        shot(20, "5-pontos-confirmados");
        step(5, () -> Minecraft.getInstance().setScreen(null));
        command(5, "give @s minecraft:diamond_chestplate");
        command(5, "effect give @s instant_health 1 10");
        shot(30, "6-hud-com-vida");
        step(5, () -> Minecraft.getInstance().stop());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    private static void step(int waitTicks, Runnable action) {
        STEPS.add(new Step(waitTicks, action));
    }

    private static void command(int waitTicks, String command) {
        step(waitTicks, () -> Minecraft.getInstance().player.connection.sendCommand(command));
    }

    private static void shot(int waitTicks, String name) {
        step(waitTicks, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            Screenshot.grab(minecraft.gameDirectory, name + ".png", minecraft.getMainRenderTarget(),
                    message -> System.out.println("[smoke] " + message.getString()));
        });
    }

    private static void press(int button, int times) {
        var widget = (AbstractButton)
                Minecraft.getInstance().screen.children().get(button);
        for (int i = 0; i < times; i++) {
            widget.onPress();
        }
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!worldRequested) {
            if (minecraft.screen instanceof TitleScreen && minecraft.getOverlay() == null) {
                worldRequested = true;
                minecraft.createWorldOpenFlows().createFreshLevel("smoke-" + System.currentTimeMillis(),
                        new LevelSettings("Smoke", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true,
                                new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1234L, false, false),
                        registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                        minecraft.screen);
            }
            return;
        }
        if (minecraft.player == null || minecraft.getOverlay() != null || wait-- > 0 || STEPS.isEmpty()) {
            return;
        }
        STEPS.poll().action().run();
        wait = STEPS.isEmpty() ? 0 : STEPS.peek().waitTicks();
    }
}
