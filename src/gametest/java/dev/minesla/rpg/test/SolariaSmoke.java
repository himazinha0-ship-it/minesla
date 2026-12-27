package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.burst;
import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.scene;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.client.combat.ClientCombat;
import dev.minesla.rpg.kingdom.wild.WildKind;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Os bichos, as comidas, as armas e a armadura de Solária. Com {@code solaria:itens}, {@code :fila} ou {@code :golpes}, só uma das partes. */
final class SolariaSmoke {
    private static final List<WildKind> KINDS = List.copyOf(EnumSet.range(WildKind.PACK_CAMEL, WildKind.DUNE_SPIDER));
    private static final String[][] GUARD = {{"feet", "boots"}, {"legs", "leggings"}, {"chest", "chestplate"}, {"head", "helmet"}};

    private SolariaSmoke() {}

    static void script(String name) {
        SmokeClient.prepareStudio();
        command(1, "fill -20 -61 -20 100 -61 20 smooth_sandstone");
        boolean all = !name.contains(":");
        if (all || name.endsWith(":fila")) {
            NevariaSmoke.lineUp("1-animais", NevariaSmoke.of(KINDS, true));
            NevariaSmoke.lineUp("2-monstros", NevariaSmoke.of(KINDS, false));
            moving();
        }
        if (all || name.endsWith(":golpes")) {
            command(1, "gamemode survival");
            command(1, "effect give @s resistance infinite 4 true");
            NevariaSmoke.of(KINDS, false).forEach(NevariaSmoke::attacks);
        }
        if (all || name.endsWith(":itens")) {
            items();
        }
    }

    /** O que só se vê com a IA ligada: o voo, a corrida e a aranha enterrada. */
    private static void moving() {
        command(1, "kill @e[type=!player]");
        NevariaSmoke.look();
        command(1, "summon minesla:toucan 0.5 -57 3 {Motion:[0.0,0.5,0.0]}");
        step(1, () -> SmokeClient.view(new Vec3(0.5, -57, -0.5), new BlockPos(0, -58, 3)));
        for (int i = 0; i < 4; i++) {
            shot(3, "3-tucano-voando-" + i);
        }
        command(1, "kill @e[type=!player]");
        command(1, "summon minesla:toucan 0.5 -60 3 {Rotation:[205f,0f]}");
        step(1, () -> SmokeClient.view(new Vec3(1.3, -59.2, 0.9), new BlockPos(0, -60, 3)));
        shot(8, "3-tucano-pousado");
        command(1, "kill @e[type=!player]");
        command(1, "fill -4 -61 0 6 -61 8 sand");
        command(1, "summon minesla:dune_spider 0.5 -60 4 {Rotation:[205f,0f]}");
        step(1, () -> SmokeClient.view(new Vec3(1.5, -58.2, 0.5), new BlockPos(0, -60, 4)));
        shot(12, "3-aranha-enterrada");
        command(1, "kill @e[type=!player]");
        for (String kind : new String[] {"antelope", "pack_camel", "meerkat"}) {
            command(1, "summon minesla:" + kind + " 0.5 -60 5 {Rotation:[90f,0f]}");
            step(1, () -> SmokeClient.view(new Vec3(0.5, -57.5, -3), new BlockPos(0, -59, 5)));
            command(8, "damage @e[type=minesla:" + kind + ",limit=1] 1 minecraft:player_attack by @s");
            shot(6, "3-" + kind + "-fugindo-a");
            shot(3, "3-" + kind + "-fugindo-b");
            command(1, "kill @e[type=!player]");
        }
    }

    private static void items() {
        command(1, "gamemode survival");
        command(1, "effect clear @s");
        KeyMapping attack = Minecraft.getInstance().options.keyAttack;
        String[] weapons = {"solar_scimitar", "ember_glaive"};
        for (int i = 0; i < weapons.length; i++) {
            scene(30.5 + i * 12, "minesla:" + weapons[i], "air", "~ ~ ~3", "~1.4 ~ ~3.4");
            for (String[] piece : GUARD) {
                command(1, "item replace entity @s armor." + piece[0] + " with minesla:solaria_guard_" + piece[1]);
            }
            shot(15, "4-" + weapons[i] + "-parado");
            burst("4-" + weapons[i] + "-golpe", 3, () -> SmokeClient.click(attack));
            burst("4-" + weapons[i] + "-habilidade", 5, () -> SmokeClient.click(ClientCombat.SKILL_KEY));
        }
        scene(60.5, "minesla:date_sweet", "air");
        StringBuilder armor = new StringBuilder();
        for (String[] piece : GUARD) {
            armor.append(armor.isEmpty() ? "" : ",").append("{id:\"minesla:solaria_guard_").append(piece[1]).append("\",count:1}");
        }
        for (int i = 0; i < 3; i++) {
            command(1, "summon armor_stand " + (58.7 + i * 1.8) + " -60 4 {Rotation:[" + (180 + i * 90) + "f,0f],ShowArms:1b,NoBasePlate:1b,ArmorItems:["
                    + armor + "]}");
        }
        NevariaSmoke.look();
        step(1, () -> SmokeClient.view(new Vec3(60.5, -58.6, 0.8), new BlockPos(60, -59, 4)));
        shot(20, "5-armadura");
        command(1, "gamemode survival");
        step(1, () -> Minecraft.getInstance().options.hideGui = false);
        command(1, "clear @s");
        String[] hand = {"spiced_skewer", "golden_rice", "date_sweet", "solar_scimitar", "ember_glaive"};
        for (String item : hand) {
            command(1, "give @s minesla:" + item);
        }
        for (String[] piece : GUARD) {
            command(1, "give @s minesla:solaria_guard_" + piece[1]);
        }
        command(1, "effect give @s minesla:zest 300 2");
        for (int i = 0; i < hand.length; i++) {
            int slot = i;
            step(1, () -> Minecraft.getInstance().player.getInventory().selected = slot);
            shot(15, "6-mao-" + hand[i]);
        }
        for (WildKind kind : KINDS) {
            command(1, "give @s minesla:" + kind.id() + "_spawn_egg");
        }
        step(10, () -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player)));
        shot(10, "7-inventario");
    }
}
