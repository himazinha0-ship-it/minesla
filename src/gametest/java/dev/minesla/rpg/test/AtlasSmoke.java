package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.settle;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.client.atlas.AtlasIcon;
import dev.minesla.rpg.client.atlas.AtlasMarkers;
import dev.minesla.rpg.client.atlas.AtlasRecorder;
import dev.minesla.rpg.client.atlas.AtlasScreen;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/** O Atlas longe e perto, com pouca e com muita exploração, nas três dimensões e em janelas pequenas. */
final class AtlasSmoke {
    private static long frames;
    private static long frameStart;
    private static long frameNanos;

    private AtlasSmoke() {}

    static void script() {
        SmokeClient.prepareStudio();
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre event) -> frameStart = System.nanoTime());
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post event) -> {
            frames++;
            frameNanos += System.nanoTime() - frameStart;
        });
        command(1, "difficulty peaceful");
        command(1, "gamemode creative");
        command(1, "give @s minesla:traveler_atlas");
        shot(20, "atlas-00-item-na-mao");
        command(1, "gamemode spectator");
        settle();
        look("atlas-01-comeco", Level.OVERWORLD, null, 4);
        look("atlas-02-mundo-sem-explorar", Level.OVERWORLD, new double[] {0, 0}, 1e9);
        look("atlas-03-centro", Level.OVERWORLD, new double[] {0, 0}, 14);
        close();
        // Uma volta pela capital e pelas cidades.
        for (int i = 0; i < 9; i++) {
            int index = i;
            step(1, () -> fly(site(0).x() + (index % 3 - 1) * 330, site(0).z() + (index / 3 - 1) * 330));
            if (i == 0) {
                step(1, () -> Minecraft.getInstance().options.hideGui = false);
                for (int wait = 0; wait < 4; wait++) {
                    shot(20, "atlas-04-nome-na-tela-" + wait);
                }
            }
            step(120, () -> { });
        }
        settle();
        for (int i = 1; i < 6; i++) {
            int index = i;
            step(1, () -> fly(site(index).x(), site(index).z()));
            step(100, () -> { });
        }
        settle();
        step(1, () -> fly(site(0).x() + 60, site(0).z() + 40));
        step(20, () -> AtlasMarkers.set("teste", List.of(
                new AtlasMarkers.Marker(Component.literal("Lobo Alfa"), site(0).x() + 900, site(0).z() + 700, 0xFF5050, AtlasIcon.TARGET),
                new AtlasMarkers.Marker(Component.literal("Entrega"), site(0).x() - 800, site(0).z() + 760, 0xFFE070, AtlasIcon.QUEST),
                new AtlasMarkers.Marker(Component.literal("Aventureira"), site(0).x() - 900, site(0).z() - 700, 0x80FF90, AtlasIcon.ADVENTURER))));
        settle();
        step(1, () -> System.out.printf(Locale.ROOT, "[atlas] %.1f us por chunk na thread do jogo%n", AtlasRecorder.averageMicros()));
        look("atlas-05-capital", Level.OVERWORLD, null, 5);
        look("atlas-06-bairros", Level.OVERWORLD, null, 2);
        look("atlas-07-perto", Level.OVERWORLD, null, 0.5);
        look("atlas-08-cidades", Level.OVERWORLD, null, 18);
        look("atlas-09-pais", Level.OVERWORLD, null, 100);
        look("atlas-10-mundo", Level.OVERWORLD, new double[] {0, 0}, 1e9);
        measure("perto", 4);
        measure("longe", 1e9);
        window(640, 480, 2);
        look("atlas-11-janela-pequena", Level.OVERWORLD, null, 5);
        look("atlas-12-janela-pequena-mundo", Level.OVERWORLD, new double[] {0, 0}, 1e9);
        window(1280, 720, 4);
        look("atlas-13-gui-grande", Level.OVERWORLD, null, 5);
        window(1280, 720, 2);
        close();
        measure("jogo sem o Atlas", 0);
        command(1, "execute in the_nether run tp @s 100 90 100");
        step(60, () -> { });
        settle();
        look("atlas-14-nether", Level.NETHER, null, 2);
        close();
        command(1, "execute in the_end run tp @s 0 100 0");
        step(60, () -> { });
        settle();
        look("atlas-15-end", Level.END, null, 2);
        look("atlas-16-mundo-visto-do-end", Level.OVERWORLD, new double[] {0, -5000}, 10);
    }

    private static Site site(int index) {
        return AtlasRecorder.sites().get(index);
    }

    private static void fly(double x, double z) {
        Minecraft.getInstance().player.connection.sendCommand(String.format(Locale.ROOT, "tp @s %.0f 190 %.0f 30 80", x, z));
    }

    private static void close() {
        step(1, () -> Minecraft.getInstance().setScreen(null));
    }

    /** @param at o ponto do meio, ou {@code null} para ficar no jogador */
    private static void look(String name, ResourceKey<Level> dimension, double[] at, double scale) {
        step(1, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            AtlasScreen screen = new AtlasScreen();
            minecraft.setScreen(screen);
            screen.show(dimension, at == null ? minecraft.player.getX() : at[0], at == null ? minecraft.player.getZ() : at[1], scale);
        });
        shot(30, name);
    }

    private static void window(int width, int height, int gui) {
        step(5, () -> {
            Minecraft.getInstance().getWindow().setWindowed(width, height);
            Minecraft.getInstance().options.guiScale().set(gui);
        });
        step(20, () -> Minecraft.getInstance().resizeDisplay());
    }

    private static void measure(String name, double scale) {
        step(1, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (scale > 0) {
                AtlasScreen screen = new AtlasScreen();
                minecraft.setScreen(screen);
                screen.show(Level.OVERWORLD, minecraft.player.getX(), minecraft.player.getZ(), scale);
            }
        });
        step(30, () -> {
            frames = 0;
            frameNanos = 0;
        });
        step(60, () -> System.out.printf(Locale.ROOT, "[atlas] %s: %.2f ms por quadro%n", name, frameNanos / 1e6 / frames));
    }
}
