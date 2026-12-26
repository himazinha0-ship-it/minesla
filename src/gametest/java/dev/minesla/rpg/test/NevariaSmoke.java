package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.burst;
import static dev.minesla.rpg.test.SmokeClient.camera;
import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.scene;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.client.combat.ClientCombat;
import dev.minesla.rpg.kingdom.wild.Wild;
import dev.minesla.rpg.kingdom.wild.WildAttack;
import dev.minesla.rpg.kingdom.wild.WildAttacks;
import dev.minesla.rpg.kingdom.wild.WildKind;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Os bichos, as comidas, as armas e a armadura de Nevária. Com {@code nevaria:itens} ou {@code nevaria:mobs}, só uma das partes. */
final class NevariaSmoke {
    private static final String[][] GUARD = {{"head", "helmet"}, {"chest", "chestplate"}, {"legs", "leggings"}, {"feet", "boots"}};

    private NevariaSmoke() {}

    private static final List<WildKind> KINDS = List.copyOf(EnumSet.range(WildKind.MOOSE, WildKind.ICE_SPIDER));

    static void script(String name) {
        SmokeClient.prepareStudio();
        command(1, "fill -20 -61 -20 100 -61 20 snow_block");
        if (!name.endsWith(":itens")) {
            lineUp("1-animais", animals(KINDS));
            lineUp("2-monstros", monsters(KINDS));
            command(1, "gamemode survival");
            command(1, "effect give @s resistance infinite 4 true");
            monsters(KINDS).forEach(NevariaSmoke::attacks);
            attacks(WildKind.MOOSE);
        }
        if (!name.endsWith(":mobs")) {
            items("nevaria_guard", new String[] {"frostfang", "glacier_halberd"}, new String[] {"hot_tea", "northern_stew", "honey_bread"}, "warmth", KINDS);
        }
    }

    static List<WildKind> animals(List<WildKind> kinds) {
        return kinds.stream().filter(kind -> kind.temper().isAnimal()).toList();
    }

    static List<WildKind> monsters(List<WildKind> kinds) {
        return kinds.stream().filter(kind -> !kind.temper().isAnimal()).toList();
    }

    /** Todos parados, com um filhote na frente de cada animal. */
    static void lineUp(String name, List<WildKind> kinds) {
        command(1, "kill @e[type=!player]");
        look();
        for (int i = 0; i < kinds.size(); i++) {
            WildKind kind = kinds.get(i);
            double x = i * 2.6 - (kinds.size() - 1) * 1.3 + 0.5;
            command(1, "summon minesla:" + kind.id() + " " + x + " -60 4 {NoAI:1b,OnGround:1b,Rotation:[205f,0f]}");
            if (kind.temper().isAnimal()) {
                command(1, "summon minesla:" + kind.id() + " " + (x - 1.3) + " -60 0.4 {NoAI:1b,OnGround:1b,Age:-24000,Rotation:[205f,0f]}");
            }
        }
        step(1, () -> SmokeClient.view(new Vec3(0.5, -57.6, -3.2), new BlockPos(0, -59, 4)));
        shot(40, name + "-frente");
        // De perto, um a um.
        for (int i = 0; i < kinds.size(); i++) {
            double x = i * 2.6 - (kinds.size() - 1) * 1.3 + 0.5;
            double far = kinds.get(i).height() * 0.7 + 1.6;
            step(1, () -> SmokeClient.view(new Vec3(x + 0.8, -59 + far * 0.45, 4 - far), BlockPos.containing(x, -59.6 + far * 0.2, 4)));
            shot(8, name + "-" + kinds.get(i).id());
        }
    }

    /** Câmera livre: as cenas sem o jogador usam os olhos dele. */
    static void look() {
        SmokeClient.firstPerson();
        command(1, "gamemode spectator");
    }

    static void attacks(WildKind kind) {
        List<WildAttack> attacks = WildAttacks.of(kind);
        for (WildAttack attack : attacks) {
            scene(0.5, "air", "air");
            double away = Math.min(attack.min() + 1.2, attack.max()) + kind.width() / 2;
            command(1, "summon minesla:" + kind.id() + " 0.5 -60 " + (0.5 + away) + " {Rotation:[180f,0f]}");
            camera(5.5, -57.8, 0.5 + away / 2 - 0.8, 82);
            step(4, () -> onWild(mob -> {
                mob.setTarget(mob.level().getNearestPlayer(mob, 20));
                ((Wild) mob).fight().begin(attack);
            }));
            int[] waits = {5, 4, 3, 6, 11};
            for (int i = 0; i < waits.length; i++) {
                shot(waits[i], "3-" + kind.id() + "-" + attacks.indexOf(attack) + "-" + (char) ('a' + i));
            }
        }
    }

    static void onWild(Consumer<Mob> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> server.getPlayerList().getPlayers().getFirst().serverLevel().getAllEntities().forEach(entity -> {
            if (entity instanceof Wild) {
                action.accept((Mob) entity);
            }
        }));
    }

    /** Armas em uso, a armadura vestida, tudo na mão em primeira pessoa e no inventário. */
    static void items(String set, String[] weapons, String[] foods, String effect, List<WildKind> kinds) {
        command(1, "gamemode survival");
        command(1, "effect clear @s");
        KeyMapping attack = Minecraft.getInstance().options.keyAttack;
        for (int i = 0; i < weapons.length; i++) {
            scene(30.5 + i * 12, "minesla:" + weapons[i], "air", "~ ~ ~3", "~1.4 ~ ~3.4");
            for (String[] piece : GUARD) {
                command(1, "item replace entity @s armor." + piece[0] + " with minesla:" + set + "_" + piece[1]);
            }
            shot(15, "4-" + weapons[i] + "-parado");
            burst("4-" + weapons[i] + "-golpe", 3, () -> SmokeClient.click(attack));
            burst("4-" + weapons[i] + "-habilidade", 5, () -> SmokeClient.click(ClientCombat.SKILL_KEY));
        }
        scene(60.5, "minesla:" + foods[0], "air");
        for (int i = 0; i < 3; i++) {
            StringBuilder armor = new StringBuilder();
            for (int piece = GUARD.length - 1; piece >= 0; piece--) {
                armor.append(armor.isEmpty() ? "" : ",").append("{id:\"minesla:" + set + "_").append(GUARD[piece][1]).append("\",count:1}");
            }
            command(1, "summon armor_stand " + (58.7 + i * 1.8) + " -60 4 {Rotation:[" + (180 + i * 90) + "f,0f],ShowArms:1b,NoBasePlate:1b,ArmorItems:["
                    + armor + "]}");
        }
        look();
        step(1, () -> SmokeClient.view(new Vec3(60.5, -58.6, 0.8), new BlockPos(60, -59, 4)));
        shot(20, "5-armadura");
        command(1, "gamemode survival");
        step(1, () -> Minecraft.getInstance().options.hideGui = false);
        command(1, "clear @s");
        List<String> hand = new ArrayList<>(List.of(foods));
        hand.addAll(List.of(weapons));
        hand.forEach(item -> command(1, "give @s minesla:" + item));
        for (String[] piece : GUARD) {
            command(1, "give @s minesla:" + set + "_" + piece[1]);
        }
        command(1, "effect give @s minesla:" + effect + " 300 2");
        for (int i = 0; i < hand.size(); i++) {
            int slot = i;
            step(1, () -> Minecraft.getInstance().player.getInventory().selected = slot);
            shot(15, "6-mao-" + hand.get(i));
        }
        for (WildKind kind : kinds) {
            command(1, "give @s minesla:" + kind.id() + "_spawn_egg");
        }
        step(10, () -> Minecraft.getInstance().setScreen(
                new InventoryScreen(Minecraft.getInstance().player)));
        shot(10, "7-inventario");
    }
}
