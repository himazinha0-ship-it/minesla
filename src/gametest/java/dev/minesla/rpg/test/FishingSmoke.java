package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.click;
import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.firstPerson;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.client.fishing.FishingHud;
import dev.minesla.rpg.fishing.FishKind;
import dev.minesla.rpg.fishing.FishingGame;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Pesca de verdade em um lago: lança, fisga, joga a barra sozinho e, no fim, puxa o boss. */
final class FishingSmoke {
    private static boolean playing;

    private FishingSmoke() {}

    static void script() {
        SmokeClient.prepareStudio();
        KeyMapping use = Minecraft.getInstance().options.keyUse;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> {
            FishingGame game = FishingHud.game();
            if (game != null) {
                playing = true;
                use.setDown(game.fish() > game.bar() + game.rules().bar() / 2 + game.barSpeed() * 9);
            } else if (playing) {
                playing = false;
                use.setDown(false);
            }
        });
        command(1, "gamemode survival");
        command(1, "fill -14 -63 2 14 -61 30 water");
        command(1, "fill -15 -64 1 15 -64 31 sand");
        command(1, "tp @s 0.5 -60 0.5 0 12");
        for (FishKind kind : FishKind.values()) {
            command(0, "give @s minesla:" + kind.id());
        }
        command(1, "clear @s");
        command(1, "item replace entity @s weapon.mainhand with fishing_rod");
        firstPerson();
        catchOne(use, "aurora_trout", "1-incomum", true);
        catchOne(use, "tesouro", "2-tesouro", false);
        catchOne(use, "sun_arowana", "3-lendario", false);
        command(1, "effect give @s resistance infinite 4 true");
        catchOne(use, "boss", "4-boss", false);
        for (int i = 0; i < 6; i++) {
            shot(18, "5-almirante-" + (char) ('a' + i));
        }
        command(1, "kill @e[type=minesla:drowned_admiral]");
        // A habilidade da âncora, em terra firme.
        command(1, "time set noon");
        command(1, "fill -14 -63 -20 14 -61 0 stone");
        SmokeClient.scene(0.5, "minesla:wreck_anchor", "air");
        command(1, "tp @s 0.5 -60 -14 0 5");
        for (String at : new String[] {"-2 -60 -6", "2.5 -60 -5", "0.5 -60 -4"}) {
            command(1, "summon husk " + at + " {Silent:1b,Rotation:[180f,0f]}");
        }
        SmokeClient.camera(7.5, -56.6, -4, 140);
        SmokeClient.burst("7-ressaca", 12, () -> click(dev.minesla.rpg.client.combat.ClientCombat.SKILL_KEY));
        firstPerson();
        // Os itens na mochila do jogador.
        command(1, "clear @s");
        for (FishKind kind : FishKind.values()) {
            command(0, "give @s minesla:" + kind.id());
        }
        for (String country : new String[] {"nevaria", "trovalia", "solaria", "umbralia", "cindaria", "estelaria"}) {
            command(0, "give @s minesla:grilled_" + country + "_fish");
        }
        command(0, "give @s minesla:abyssal_bait");
        command(0, "give @s minesla:wreck_anchor");
        step(20, () -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
        shot(10, "6-inventario");
        step(1, () -> Minecraft.getInstance().setScreen(null));
    }

    private static void catchOne(KeyMapping use, String what, String name, boolean start) {
        step(20, () -> click(use));
        command(45, "minesla pesca " + what);
        step(8, () -> click(use));
        shot(start ? 14 : 30, name + "-a");
        shot(75, name + "-b");
        SmokeClient.until(() -> FishingHud.game() == null);
        shot(2, name + "-c");
    }
}
