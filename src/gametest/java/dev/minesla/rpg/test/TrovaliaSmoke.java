package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.burst;
import static dev.minesla.rpg.test.SmokeClient.camera;
import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.scene;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.client.combat.ClientCombat;
import dev.minesla.rpg.kingdom.wild.WildKind;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Os bichos, as comidas, as armas e a armadura de Trovália. Com {@code trovalia:itens} ou {@code trovalia:mobs}, só uma das partes. */
final class TrovaliaSmoke {
    private static final String[][] GUARD = {{"head", "helmet"}, {"chest", "chestplate"}, {"legs", "leggings"}, {"feet", "boots"}};

    private TrovaliaSmoke() {}

    static void script(String name) {
        SmokeClient.prepareStudio();
        command(1, "gamerule mobGriefing false");
        if (!name.endsWith(":itens")) {
            List<WildKind> kinds = TrovaliaTests.KINDS;
            NevariaSmoke.lineUp("t1-animais", kinds.stream().filter(kind -> kind.temper().isAnimal()).toList());
            NevariaSmoke.lineUp("t2-monstros", kinds.stream().filter(kind -> !kind.temper().isAnimal()).toList());
            flight();
            command(1, "gamemode survival");
            command(1, "effect give @s resistance infinite 4 true");
            kinds.forEach(NevariaSmoke::attacks);
            ride();
        }
        if (!name.endsWith(":mobs")) {
            items();
        }
    }

    /** A garça e o falcão no ar. */
    private static void flight() {
        command(1, "kill @e[type=!player]");
        NevariaSmoke.look();
        command(1, "summon minesla:silver_heron -1.5 -52 4 {Rotation:[205f,0f]}");
        command(1, "summon minesla:storm_falcon 3 -57.5 4 {NoAI:1b,Rotation:[205f,0f]}");
        step(1, () -> SmokeClient.view(new Vec3(0.5, -56.5, -2), new BlockPos(0, -58, 4)));
        for (int i = 0; i < 5; i++) {
            shot(4, "t2-voo-" + (char) ('a' + i));
        }
    }

    private static void ride() {
        scene(0.5, "air", "air");
        command(1, "summon minesla:wind_horse 0.5 -60 0.5 {Tame:1b,SaddleItem:{id:\"minecraft:saddle\",count:1},Rotation:[0f,0f]}");
        command(3, "ride @s mount @e[type=minesla:wind_horse,limit=1]");
        camera(5.2, -57.6, 4.4, 128);
        shot(20, "t3-montado");
        KeyMapping forward = Minecraft.getInstance().options.keyUp;
        camera(6.5, -57.6, 8, 90);
        step(1, () -> forward.setDown(true));
        for (int i = 0; i < 6; i++) {
            shot(3, "t3-galope-" + (char) ('a' + i));
        }
        step(1, () -> forward.setDown(false));
        command(5, "ride @s dismount");
    }

    private static void items() {
        command(1, "gamemode survival");
        command(1, "effect clear @s");
        KeyMapping attack = Minecraft.getInstance().options.keyAttack;
        String[] weapons = {"stormneedle", "lightning_spear"};
        for (int i = 0; i < weapons.length; i++) {
            scene(30.5 + i * 12, "minesla:" + weapons[i], "air", "~ ~ ~3", "~1.4 ~ ~3.4");
            for (String[] piece : GUARD) {
                command(1, "item replace entity @s armor." + piece[0] + " with minesla:trovalia_guard_" + piece[1]);
            }
            shot(15, "t4-" + weapons[i] + "-parado");
            burst("t4-" + weapons[i] + "-golpe", 3, () -> SmokeClient.click(attack));
            burst("t4-" + weapons[i] + "-habilidade", 5, () -> SmokeClient.click(ClientCombat.SKILL_KEY));
        }
        scene(60.5, "air", "air");
        for (int i = 0; i < 3; i++) {
            StringBuilder armor = new StringBuilder();
            for (int piece = GUARD.length - 1; piece >= 0; piece--) {
                armor.append(armor.isEmpty() ? "" : ",").append("{id:\"minesla:trovalia_guard_").append(GUARD[piece][1]).append("\",count:1}");
            }
            command(1, "summon armor_stand " + (58.7 + i * 1.8) + " -60 4 {Rotation:[" + (180 + i * 90) + "f,0f],ShowArms:1b,NoBasePlate:1b,ArmorItems:["
                    + armor + "]}");
        }
        NevariaSmoke.look();
        step(1, () -> SmokeClient.view(new Vec3(60.5, -58.6, 0.8), new BlockPos(60, -59, 4)));
        shot(20, "t5-armadura");
        command(1, "gamemode survival");
        step(1, () -> Minecraft.getInstance().options.hideGui = false);
        command(1, "clear @s");
        for (String item : new String[] {"meat_pie", "silver_cheese", "fruit_juice", "stormneedle", "lightning_spear", "trovalia_guard_helmet",
                "trovalia_guard_chestplate", "trovalia_guard_leggings", "trovalia_guard_boots"}) {
            command(1, "give @s minesla:" + item);
        }
        command(1, "effect give @s minesla:second_wind 300 2");
        String[] hand = {"torta", "queijo", "suco", "agulha", "lanca"};
        for (int i = 0; i < hand.length; i++) {
            int slot = i;
            step(1, () -> Minecraft.getInstance().player.getInventory().selected = slot);
            shot(15, "t6-mao-" + hand[i]);
        }
        for (WildKind kind : TrovaliaTests.KINDS) {
            command(1, "give @s minesla:" + kind.id() + "_spawn_egg");
        }
        step(10, () -> Minecraft.getInstance().setScreen(new InventoryScreen(Minecraft.getInstance().player)));
        shot(10, "t7-inventario");
    }
}
