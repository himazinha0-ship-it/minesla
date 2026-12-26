package dev.minesla.rpg.command;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.StatService;
import java.util.Collection;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /minesla xp|pontos|nivel|coroas|guilda|rank|cidade|redefinir}, para administradores e testes. */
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
                .then(literal("coroas").then(players().then(amount(1, Journey.MAX_COINS)
                        .executes(context -> journey(context, before -> before.withCoins(value(context)))))))
                .then(literal("guilda").then(players().then(amount(1, 100_000)
                        .executes(context -> journey(context, before -> before.withPoints(value(context)))))))
                .then(literal("rank").then(players().then(amount(0, GuildRank.values().length - 1)
                        .executes(context -> journey(context, before -> before.withRank(GuildRank.values()[value(context)]))))))
                .then(literal("cidade").then(amount(0, 23).executes(MineslaCommands::visit)))
                .then(literal("redefinir").then(players()
                        .executes(context -> change(context, stats -> PlayerStats.NEW)))));
    }

    private static int journey(CommandContext<CommandSourceStack> context, UnaryOperator<Journey> change) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "jogadores");
        for (ServerPlayer player : players) {
            Journey.change(player, change);
            Journey journey = Journey.get(player);
            context.getSource().sendSuccess(() -> Component.translatable("command.minesla.journey", player.getDisplayName(), journey.coins(),
                    journey.guildRank().displayName(), journey.points()), true);
        }
        return players.size();
    }

    /** Leva ao portão da estação de uma cidade: 0 é a capital. */
    private static int visit(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel overworld = player.server.overworld();
        List<Site> sites = KingdomMap.sites(overworld);
        if (value(context) >= sites.size()) {
            return 0;
        }
        CityPlan.Stop stop = CityPlan.of(sites.get(value(context))).stops().getFirst();
        Vec3 at = stop.pos().getBottomCenter().add(Vec3.atLowerCornerOf(stop.facing().getClockWise().getNormal()).scale(5));
        player.teleportTo(overworld, at.x, at.y, at.z, stop.facing().getCounterClockWise().toYRot(), 0);
        return 1;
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
