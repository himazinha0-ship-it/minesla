package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.kingdom.wild.Wild;
import dev.minesla.rpg.kingdom.wild.WildAttacks;
import dev.minesla.rpg.kingdom.wild.WildKind;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Os bichos, as comidas, as armas e a armadura de Cindária. Com {@code cindaria:fila}, {@code :lava}, {@code :golpes} ou {@code :itens}, só uma das partes. */
final class CindariaSmoke {
    private static final List<WildKind> KINDS = List.copyOf(EnumSet.range(WildKind.BASALT_ARMADILLO, WildKind.LAVA_SERPENT));

    private CindariaSmoke() {}

    static void script(String name) {
        SmokeClient.prepareStudio();
        command(1, "fill -20 -61 -20 100 -61 20 smooth_basalt");
        boolean all = !name.contains(":");
        if (all || name.endsWith(":fila")) {
            NevariaSmoke.lineUp("1-bichos", KINDS);
            moving();
        }
        if (all || name.endsWith(":lava")) {
            lava();
        }
        if (all || name.endsWith(":golpes")) {
            command(1, "fill -20 -61 -20 20 -61 20 smooth_basalt");
            command(1, "gamemode survival");
            command(1, "effect give @s resistance infinite 4 true");
            command(1, "effect give @s fire_resistance infinite 0 true");
            NevariaSmoke.of(KINDS, false).forEach(NevariaSmoke::attacks);
        }
        if (all || name.endsWith(":itens")) {
            NevariaSmoke.items("cindaria_guard", new String[] {"cinder_blade", "forge_hammer"}, new String[] {"ember_steak", "stuffed_pepper", "charcoal_bread"},
                    "ashen_skin", KINDS);
        }
    }

    /** O tatu enrolado e o morcego voando. */
    private static void moving() {
        command(1, "kill @e[type=!player]");
        NevariaSmoke.look();
        // Quem morreu na cena anterior ainda leva um segundo para sumir.
        command(30, "kill @e[type=item]");
        command(1, "summon minesla:basalt_armadillo 0.5 -60 3 {Rotation:[205f,0f]}");
        step(1, () -> SmokeClient.view(new Vec3(1.6, -58.9, 0.8), new BlockPos(0, -60, 3)));
        command(1, "damage @e[type=minesla:basalt_armadillo,limit=1] 1 minecraft:player_attack by @s");
        shot(4, "2-tatu-enrolando");
        shot(16, "2-tatu-enrolado");
        command(1, "kill @e[type=!player]");
        command(30, "kill @e[type=item]");
        for (int i = 0; i < 4; i++) {
            command(1, "summon minesla:ash_bat " + (i * 1.5 - 1.7) + " " + (-58 + i % 2) + " 4 {Rotation:[205f,0f]}");
        }
        step(1, () -> SmokeClient.view(new Vec3(0.5, -57.3, -1), new BlockPos(0, -58, 4)));
        for (int i = 0; i < 4; i++) {
            shot(3, "2-morcegos-" + i);
        }
        command(1, "kill @e[type=!player]");
    }

    /** Em um lago de verdade: à toa, na margem e saltando sobre o jogador. */
    private static void lava() {
        command(1, "kill @e[type=!player]");
        command(1, "fill -9 -64 1 9 -62 18 blackstone");
        command(1, "fill -8 -63 2 8 -61 17 lava");
        NevariaSmoke.look();
        command(1, "summon minesla:lava_serpent 0.5 -62 8");
        step(1, () -> SmokeClient.view(new Vec3(5, -57, 1), new BlockPos(0, -61, 8)));
        shot(40, "2-serpente-nadando-a");
        shot(30, "2-serpente-nadando-b");
        command(1, "kill @e[type=!player]");
        for (String attack : new String[] {"leap", "bite", "swipe"}) {
            SmokeClient.scene(0.5, "air", "air");
            command(1, "gamemode survival");
            command(1, "effect give @s resistance infinite 4 true");
            command(1, "effect give @s fire_resistance infinite 0 true");
            command(1, "summon minesla:lava_serpent 0.5 -61.5 " + (attack.equals("leap") ? 6.5 : 3.4) + " {Rotation:[180f,0f]}");
            SmokeClient.camera(7, -57, 2, 82);
            step(6, () -> NevariaSmoke.onWild(mob -> {
                mob.setTarget(mob.level().getNearestPlayer(mob, 20));
                ((Wild) mob).fight().begin(WildAttacks.of(WildKind.LAVA_SERPENT).stream().filter(each -> each.animation().equals(attack)).findFirst().orElseThrow());
            }));
            int[] waits = {6, 4, 4, 5, 6, 10};
            for (int i = 0; i < waits.length; i++) {
                shot(waits[i], "2-lava-" + attack + "-" + (char) ('a' + i));
            }
            command(1, "kill @e[type=!player]");
        }
    }
}
