package dev.minesla.rpg.command;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.StatService;
import java.util.Collection;
import java.util.function.UnaryOperator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /minesla xp|pontos|nivel|redefinir}, para administradores e testes. */
public final class MineslaCommands {
    private MineslaCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(literal("minesla")
                .requires(source -> source.hasPermission(2))
                .then(literal("xp").then(players().then(amount(1, 10_000_000)
                        .executes(context -> change(context, stats -> stats.withXp(value(context)))))))
                .then(literal("pontos").then(players().then(amount(1, PlayerStats.MAX_BONUS_POINTS)
                        .executes(context -> change(context, stats -> stats.withBonusPoints(value(context)))))))
                .then(literal("nivel").then(players().then(amount(1, PlayerStats.MAX_LEVEL)
                        .executes(context -> change(context, stats -> stats.withLevel(value(context)))))))
                .then(literal("redefinir").then(players()
                        .executes(context -> change(context, stats -> PlayerStats.NEW)))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> players() {
        return argument("jogadores", EntityArgument.players());
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> amount(int min, int max) {
        return argument("valor", IntegerArgumentType.integer(min, max));
    }

    private static int value(CommandContext<CommandSourceStack> context) {
        return IntegerArgumentType.getInteger(context, "valor");
    }

    private static int change(CommandContext<CommandSourceStack> context, UnaryOperator<PlayerStats> change)
            throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "jogadores");
        for (ServerPlayer player : players) {
            StatService.set(player, change.apply(StatService.get(player)));
            PlayerStats stats = StatService.get(player);
            context.getSource().sendSuccess(() -> Component.translatable("command.minesla.result",
                    player.getDisplayName(), stats.level(), stats.xp(), stats.freePoints()), true);
        }
        return players.size();
    }
}
