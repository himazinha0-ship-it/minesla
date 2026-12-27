package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.kingdom.wild.WildKind;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Como o roteiro de Nevária, para Umbrália: {@code umbralia}, {@code umbralia:itens}, {@code umbralia:mobs} ou {@code umbralia:escondidos}. */
final class UmbraliaSmoke {
    private static final List<WildKind> KINDS = List.copyOf(EnumSet.range(WildKind.VIOLET_DEER, WildKind.MARSH_WITCH));

    private UmbraliaSmoke() {}

    static void script(String name) {
        SmokeClient.prepareStudio();
        command(1, "fill -20 -61 -20 100 -61 20 podzol");
        if (name.endsWith(":escondidos")) {
            hiding();
            NevariaSmoke.attacks(WildKind.AWAKENED_TREE);
            NevariaSmoke.attacks(WildKind.SHADOW_SPIDER);
            return;
        }
        if (!name.endsWith(":itens")) {
            NevariaSmoke.lineUp("1-animais", NevariaSmoke.of(KINDS, true));
            NevariaSmoke.lineUp("2-monstros", NevariaSmoke.of(KINDS, false));
            hiding();
            NevariaSmoke.of(KINDS, false).forEach(NevariaSmoke::attacks);
        }
        if (!name.endsWith(":mobs")) {
            NevariaSmoke.items("umbralia_guard", new String[] {"umbral_scythe", "nightfang"}, new String[] {"berry_wine", "mushroom_soup", "purple_jelly"},
                    "lucidity", KINDS);
        }
    }

    /** A coruja voando, o caracol na casca e todos à noite, com o que brilha. */
    private static void hiding() {
        command(1, "kill @e[type=!player]");
        NevariaSmoke.look();
        command(1, "summon minesla:owl 0.5 -58.6 4 {NoAI:1b,NoGravity:1b,Rotation:[235f,0f]}");
        command(1, "summon minesla:owl 2 -60 3 {NoAI:1b,OnGround:1b,Rotation:[205f,0f]}");
        command(1, "summon minesla:giant_snail 3.5 -60 4 {Rotation:[205f,0f]}");
        command(10, "damage @e[type=minesla:giant_snail,limit=1] 1");
        step(1, () -> SmokeClient.view(new Vec3(2, -58.2, 0.4), new BlockPos(1, -59, 4)));
        for (int i = 0; i < 3; i++) {
            shot(i == 0 ? 20 : 4, "2-voo-e-casca-" + (char) ('a' + i));
        }
        command(1, "kill @e[type=!player]");
        command(1, "time set 18000");
        for (int i = 0; i < KINDS.size(); i++) {
            command(1, "summon minesla:" + KINDS.get(i).id() + " " + (i * 2.2 - 8.3) + " -60 5 {NoAI:1b,Rotation:[180f,0f]}");
        }
        step(1, () -> SmokeClient.view(new Vec3(0.5, -57, -5), new BlockPos(0, -59, 5)));
        shot(40, "2-noite");
        command(1, "time set 1000");
        command(1, "gamemode survival");
        command(1, "effect give @s resistance infinite 4 true");
        SmokeClient.scene(0.5, "air", "air");
        command(1, "summon minesla:awakened_tree 0.5 -60 6 {Rotation:[180f,0f]}");
        SmokeClient.camera(-3, -57.5, -2.5, -22);
        shot(12, "2-arvore-a");
        shot(20, "2-arvore-b");
        shot(10, "2-arvore-c");
    }
}
