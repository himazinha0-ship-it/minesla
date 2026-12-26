package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.settle;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.dungeon.DungeonPiece;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.dungeon.quest.QuestDungeon;
import dev.minesla.rpg.dungeon.quest.QuestDungeons;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * As dungeons das missões da guilda em um mundo normal: a entrada, as salas e a sala do boss de cada uma. {@code missao:goblin_den} mostra
 * só uma, e {@code missao:fuga:goblin_den} mostra o fim dela: o boss cai, a cena da fuga e o saque.
 */
final class DungeonSmoke {
    private static QuestDungeon dungeon;
    private static List<BlockPos> seals = List.of();

    private DungeonSmoke() {}

    static void script(String name) {
        SmokeClient.prepareStudio();
        command(1, "gamemode spectator");
        command(1, "effect give @s night_vision infinite 0 true");
        boolean escape = name.startsWith("missao:fuga");
        List<String> only = List.of(name.substring(name.lastIndexOf(':') + 1).split(","));
        List<DungeonTheme> themes = Arrays.stream(DungeonTheme.values()).filter(DungeonTheme::isQuest)
                .filter(theme -> !name.contains(":") || only.contains(theme.getSerializedName())).toList();
        for (DungeonTheme theme : themes) {
            appear(theme);
            if (escape) {
                escape(theme.getSerializedName());
            } else {
                tour(theme.getSerializedName());
            }
        }
    }

    private static void appear(DungeonTheme theme) {
        command(1, "gamemode spectator");
        command(1, "tp @s " + (2000 + theme.ordinal() * 300) + " 110 1200 -90 30");
        settle();
        // A dungeon só surge para quem está jogando de verdade.
        command(1, "gamemode creative");
        command(1, "minesla dungeon " + theme.getSerializedName());
        SmokeClient.until(() -> {
            var server = Minecraft.getInstance().getSingleplayerServer();
            dungeon = QuestDungeons.of(server.overworld()).all().stream()
                    .filter(each -> each.theme() == theme && each.state() == QuestDungeon.State.OPEN).findFirst().orElse(null);
            return dungeon != null;
        });
        command(1, "gamemode spectator");
    }

    private static void tour(String name) {
        step(5, () -> SmokeClient.view(dungeon.exit().add(-9, 6, 9), BlockPos.containing(dungeon.door().add(3, 1, 0))));
        settle();
        shot(20, name + "-1-entrada");
        step(1, () -> SmokeClient.view(dungeon.door().add(-4, 2, 0), BlockPos.containing(dungeon.door().add(6, 0, 0))));
        shot(10, name + "-2-porta");
        step(1, () -> {
            seals = List.of();
            var server = Minecraft.getInstance().getSingleplayerServer();
            server.execute(() -> {
                seals = QuestDungeonTests.seals(server.overworld(), dungeon).stream().map(BlockPos::above)
                        .sorted(Comparator.comparingInt(at -> -at.getY())).toList();
            });
        });
        SmokeClient.until(() -> !seals.isEmpty());
        for (int i = 0; i < 4; i++) {
            int part = i;
            // Espalhadas do andar de cima ao de baixo.
            step(5, () -> look(seals.get(part * (seals.size() - 1) / 3), 2.6));
            settle();
            shot(25, name + "-3-sala-" + i);
        }
        step(5, () -> look(stairs(), 3.4));
        shot(25, name + "-3-escada-baixo");
        step(5, () -> look(stairs().above(12), 4.4));
        shot(25, name + "-3-escada-cima");
        step(5, () -> SmokeClient.view(dungeon.arena().add(-10, 6, -9), BlockPos.containing(dungeon.arena().add(2, 1, 2))));
        settle();
        step(5, () -> SmokeClient.view(dungeon.arena().add(-10, 6, -9), BlockPos.containing(dungeon.arena().add(2, 1, 2))));
        shot(25, name + "-4-boss");
        step(5, () -> SmokeClient.view(dungeon.arena().add(9, 3, 8), BlockPos.containing(dungeon.arena().add(-3, 1, -2))));
        shot(20, name + "-5-boss");
    }

    private static void look(BlockPos room, double high) {
        SmokeClient.view(Vec3.atCenterOf(room).add(-4.9, high, -4.7), room.offset(1, 0, 1));
    }

    private static BlockPos stairs() {
        return dungeon.pieces().stream().filter(DungeonPiece::isStairs).findFirst().orElseThrow().center();
    }

    private static void escape(String name) {
        command(1, "effect give @s resistance infinite 4 true");
        command(1, "item replace entity @s weapon.mainhand with minesla:voidite_greatsword");
        for (String[] piece : new String[][] {{"head", "helmet"}, {"chest", "chestplate"}, {"legs", "leggings"}, {"feet", "boots"}}) {
            command(1, "item replace entity @s armor." + piece[0] + " with minesla:mithril_war_" + piece[1]);
        }
        step(1, () -> SmokeClient.view(dungeon.arena().add(-7, 1.6, 0), BlockPos.containing(dungeon.arena().add(0, 2, 0))));
        settle();
        command(1, "gamemode survival");
        step(1, () -> Minecraft.getInstance().options.hideGui = false);
        shot(60, name + "-fuga-00-boss");
        shot(40, name + "-fuga-01-boss");
        step(1, () -> Minecraft.getInstance().player.connection.sendCommand("kill @e[type=minesla:" + dungeon.theme().boss().id() + "]"));
        for (int i = 0; i < 74; i++) {
            shot(i >= 50 && i < 62 ? 1 : 5, name + "-fuga-" + (i + 10));
        }
        SmokeClient.until(() -> Minecraft.getInstance().screen != null);
        shot(5, name + "-saque");
        step(5, () -> Minecraft.getInstance().player.closeContainer());
        shot(20, name + "-saque-fechado");
        SmokeClient.until(() -> dungeon.state() == QuestDungeon.State.RUINS);
        shot(20, name + "-ruina");
    }
}
