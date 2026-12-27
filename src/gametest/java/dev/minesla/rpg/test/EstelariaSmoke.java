package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.kingdom.wild.Wild;
import dev.minesla.rpg.kingdom.wild.WildAttack;
import dev.minesla.rpg.kingdom.wild.WildAttacks;
import dev.minesla.rpg.kingdom.wild.WildKind;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Os bichos e itens de Estelária: {@code estelaria}, {@code estelaria:mobs}, {@code estelaria:golpes} ou {@code estelaria:itens}. */
final class EstelariaSmoke {
    private static final List<WildKind> KINDS = List.copyOf(EnumSet.range(WildKind.DRIFTING_JELLYFISH, WildKind.STAR_WHALE));
    /** Ticks entre as imagens de cada golpe da baleia, que são bem mais longos que os outros. */
    private static final int[] WHALE_SHOTS = {8, 8, 6, 8, 14, 22, 18};

    private EstelariaSmoke() {}

    static void script(String name) {
        SmokeClient.prepareStudio();
        command(1, "fill -20 -61 -20 100 -61 30 end_stone");
        boolean all = !name.contains(":");
        if (all || name.endsWith(":mobs")) {
            NevariaSmoke.lineUp("1-medusa", List.of(WildKind.DRIFTING_JELLYFISH));
            NevariaSmoke.lineUp("2-cacador", List.of(WildKind.ECLIPSE_HUNTER));
            whale();
            alive();
        }
        if (all || name.endsWith(":golpes")) {
            command(1, "gamemode survival");
            command(1, "effect give @s resistance infinite 4 true");
            NevariaSmoke.attacks(WildKind.ECLIPSE_HUNTER);
            whaleAttacks();
        }
        if (all || name.endsWith(":itens")) {
            NevariaSmoke.items("estelaria_guard", new String[] {"astral_rapier", "eclipse_scythe"}, new String[] {"nectar", "star_fruit", "moon_cake"},
                    "minecraft:slow_falling", KINDS);
        }
    }

    private static void whale() {
        command(1, "kill @e[type=!player]");
        NevariaSmoke.look();
        command(1, "summon minesla:star_whale 0.5 -58 8 {NoAI:1b,NoGravity:1b,Rotation:[180f,0f]}");
        // Um esqueleto do lado, para comparar o tamanho.
        command(1, "summon skeleton -5.5 -60 8 {NoAI:1b,Rotation:[180f,0f]}");
        Vec3[] from = {new Vec3(-9, -54, -3), new Vec3(-12, -56.5, 8), new Vec3(0.5, -56, -3), new Vec3(9, -51, 18), new Vec3(6, -59, 1)};
        for (int i = 0; i < from.length; i++) {
            Vec3 eye = from[i];
            step(1, () -> SmokeClient.view(eye, new BlockPos(0, -57, 8)));
            shot(i == 0 ? 30 : 8, "2-baleia-" + (char) ('a' + i));
        }
    }

    /** Com a IA ligada, de dia e de noite: a medusa subindo, o caçador andando e a baleia passeando. */
    private static void alive() {
        command(1, "kill @e[type=!player]");
        command(1, "time set 18000");
        for (int i = 0; i < 4; i++) {
            command(1, "summon minesla:drifting_jellyfish " + (i * 2 - 3) + " -59 5");
        }
        step(1, () -> SmokeClient.view(new Vec3(0.5, -57.5, -4), new BlockPos(0, -57, 5)));
        for (int i = 0; i < 3; i++) {
            shot(i == 0 ? 40 : 14, "3-medusas-noite-" + (char) ('a' + i));
        }
        command(1, "summon minesla:star_whale 0.5 -54 14 {Rotation:[90f,0f]}");
        for (int i = 0; i < 3; i++) {
            shot(30, "3-baleia-noite-" + (char) ('a' + i));
        }
        command(1, "time set 1000");
    }

    private static void whaleAttacks() {
        List<WildAttack> attacks = WildAttacks.of(WildKind.STAR_WHALE);
        for (WildAttack attack : attacks) {
            SmokeClient.scene(0.5, "air", "air");
            double away = attack.min() + 7;
            command(1, "summon minesla:star_whale 0.5 -56 " + (0.5 + away) + " {Rotation:[180f,0f]}");
            SmokeClient.camera(16, -54, 0.5 + away / 2 - 6, 65);
            step(4, () -> NevariaSmoke.onWild(mob -> {
                mob.setTarget(mob.level().getNearestPlayer(mob, 40));
                ((Wild) mob).fight().begin(attack);
            }));
            for (int i = 0; i < WHALE_SHOTS.length; i++) {
                shot(WHALE_SHOTS[i], "3-baleia-" + attack.animation() + "-" + (char) ('a' + i));
            }
        }
    }
}
