package dev.minesla.rpg.command;

import dev.minesla.rpg.kingdom.travel.Arrival;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.minesla.rpg.artifact.Artifacts;
import dev.minesla.rpg.bestiary.Hunting;
import dev.minesla.rpg.enchant.Enchant;
import dev.minesla.rpg.enchant.EnchantBooks;
import dev.minesla.rpg.finale.Alliance;
import dev.minesla.rpg.finale.LastBattle;
import dev.minesla.rpg.fishing.Angling;
import dev.minesla.rpg.fishing.FishKind;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.adventure.Adventures;
import dev.minesla.rpg.kingdom.adventure.Hero;
import dev.minesla.rpg.kingdom.adventure.Outlaw;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.border.Borders;
import dev.minesla.rpg.kingdom.border.Caravan;
import dev.minesla.rpg.kingdom.border.Wars;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.festival.Festival;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.OldDimensions;
import dev.minesla.rpg.kingdom.world.Outpost;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.mount.MountKind;
import dev.minesla.rpg.mount.MountSpawner;
import dev.minesla.rpg.mount.Stables;
import dev.minesla.rpg.mount.Steed;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.StatService;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /minesla xp|pontos|nivel|coroas|guilda|rank|artefatos|livros|reputacao|cidade|posto|caravana|guerra|montaria|festival|batalha|pesca|recriar|aventureiro|procurado|cacadores|redefinir}, para administradores e testes. */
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
                .then(literal("artefatos").then(players().then(amount(0, GuildRank.values().length - 1).executes(MineslaCommands::artifacts))))
                .then(literal("bestiario").then(players().executes(context -> {
                    EntityArgument.getPlayers(context, "jogadores").forEach(Hunting::complete);
                    return 1;
                })))
                .then(literal("livros").then(players().executes(MineslaCommands::books)))
                .then(reputation())
                .then(literal("cidade").then(amount(0, 25).executes(MineslaCommands::visit)))
                .then(literal("posto").then(amount(0, 3).executes(MineslaCommands::outpost)))
                .then(literal("caravana").then(amount(0, Caravan.COUNT - 1).executes(context -> {
                    Borders.visit(context.getSource().getPlayerOrException(), value(context));
                    return 1;
                })).then(literal("emboscada").executes(context -> Borders.ambush(context.getSource().getPlayerOrException()) ? 1 : 0)))
                .then(literal("guerra").then(literal("comecar").then(amount(0, 3).executes(context ->
                                Wars.declare(context.getSource().getServer().overworld(), value(context)) ? 1 : 0)))
                        .then(literal("batalha").executes(context -> Wars.hurry(context.getSource().getServer().overworld()) ? 1 : 0))
                        .then(literal("parar").executes(context -> {
                            Wars.stop(context.getSource().getServer().overworld());
                            return 1;
                        })))
                .then(mounts())
                .then(festival())
                .then(finale())
                .then(fishing())
                .then(recreate())
                .then(person("aventureiro", Hero.values(), Hero::id, Adventures::call))
                .then(person("procurado", Outlaw.values(), Outlaw::id, Adventures::call))
                .then(literal("cacadores").executes(context -> {
                    Adventures.sendHunters(context.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(literal("redefinir").then(players()
                        .executes(context -> change(context, stats -> PlayerStats.NEW)))));
    }

    /** {@code <tipo> <nome>}: traz a pessoa para perto de quem usou o comando. */
    private static <T> LiteralArgumentBuilder<CommandSourceStack> person(String kind, T[] all, Function<T, String> id, BiConsumer<ServerPlayer, T> call) {
        LiteralArgumentBuilder<CommandSourceStack> names = literal(kind);
        for (T each : all) {
            names.then(literal(id.apply(each)).executes(context -> {
                call.accept(context.getSource().getPlayerOrException(), each);
                return 1;
            }));
        }
        return names;
    }

    /** {@code montaria <espécie> <nível>|selvagem}: dá uma já domada ou faz uma selvagem aparecer por perto. */
    private static LiteralArgumentBuilder<CommandSourceStack> mounts() {
        LiteralArgumentBuilder<CommandSourceStack> all = literal("montaria");
        for (MountKind kind : MountKind.values()) {
            all.then(literal(kind.id()).then(amount(1, Steed.MAX_LEVEL).executes(context ->
                    Stables.grant(context.getSource().getPlayerOrException(), kind, value(context)) == null ? 0 : 1)));
        }
        return all.then(literal("selvagem").executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            MountKind kind = MountSpawner.kindAt(player.serverLevel(), player.blockPosition());
            return kind != null && MountSpawner.spawnNear(player, kind) != null ? 1 : 0;
        }));
    }

    /** {@code festival <reino>}: a festa daquele reino passa a ser hoje, e quem usou vai até ela. */
    private static LiteralArgumentBuilder<CommandSourceStack> festival() {
        LiteralArgumentBuilder<CommandSourceStack> all = literal("festival");
        for (Country country : Country.values()) {
            all.then(literal(country.id()).executes(context -> {
                Festival.call(context.getSource().getServer(), country);
                return Festival.visit(context.getSource().getPlayerOrException(), country) ? 1 : 0;
            }));
        }
        return all;
    }

    /** {@code pesca boss|tesouro|<peixe>}: a próxima fisgada é essa e, com a linha na água, acontece na hora. */
    private static LiteralArgumentBuilder<CommandSourceStack> fishing() {
        LiteralArgumentBuilder<CommandSourceStack> all = literal("pesca");
        Stream.concat(Stream.of("boss", "tesouro"), Arrays.stream(FishKind.values()).map(FishKind::id)).forEach(name ->
                all.then(literal(name).executes(context -> Angling.force(context.getSource().getPlayerOrException(), name) ? 1 : 0)));
        return all;
    }

    /** {@code batalha unir|trono|arena|etapa <n>|vencer|parar}: a história dos seis reis e a luta contra o Dragão do Vazio. */
    private static LiteralArgumentBuilder<CommandSourceStack> finale() {
        return literal("batalha")
                .then(literal("unir").executes(context -> {
                    for (Country country : Country.values()) {
                        Alliance.accept(context.getSource().getPlayerOrException(), country);
                    }
                    return 1;
                }))
                .then(literal("trono").executes(context -> Alliance.visit(context.getSource().getPlayerOrException()) ? 1 : 0))
                .then(literal("arena").executes(context -> LastBattle.start(List.of(context.getSource().getPlayerOrException()), null) ? 1 : 0))
                .then(literal("etapa").then(amount(1, 4).executes(context -> LastBattle.advance(value(context)) ? 1 : 0)))
                .then(literal("vencer").executes(context -> LastBattle.advance(5) ? 1 : 0))
                .then(literal("parar").executes(context -> LastBattle.stop() ? 1 : 0));
    }

    /** {@code reputacao <reino> <jogadores> <valor>}: soma ou tira. */
    private static LiteralArgumentBuilder<CommandSourceStack> reputation() {
        LiteralArgumentBuilder<CommandSourceStack> all = literal("reputacao");
        for (Country country : Country.values()) {
            all.then(literal(country.id()).then(players().then(amount(-2000, 2000).executes(context -> {
                Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "jogadores");
                players.forEach(player -> Reputation.add(player, country, value(context)));
                return players.size();
            }))));
        }
        return all;
    }

    /**
     * {@code recriar <cindaria|estelaria> confirmar}: na próxima vez em que o mundo abrir, guarda o Nether ou o End inteiro em uma cópia
     * e o cria de novo, já com o reino.
     */
    private static LiteralArgumentBuilder<CommandSourceStack> recreate() {
        LiteralArgumentBuilder<CommandSourceStack> all = literal("recriar");
        for (Country country : new Country[] {Country.CINDARIA, Country.ESTELARIA}) {
            all.then(literal(country.id()).executes(context -> {
                context.getSource().sendSuccess(() -> Component.translatable("command.minesla.recreate.warning", country.displayName(), country.id()), false);
                return 0;
            }).then(literal("confirmar").executes(context -> {
                OldDimensions.ask(context.getSource().getServer(), country);
                context.getSource().sendSuccess(() -> Component.translatable("command.minesla.recreate.asked", country.displayName()), true);
                return 1;
            })));
        }
        return all;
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

    /** {@code artefatos <jogadores> <rank>}: o mesmo sorteio do fim de uma dungeon de missão, de 0 (F) a 6 (S). */
    private static int artifacts(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "jogadores");
        for (ServerPlayer player : players) {
            Artifacts.forDungeon(player.getRandom(), GuildRank.values()[value(context)]).forEach(stack -> {
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            });
        }
        return players.size();
    }

    /** {@code livros <jogadores>}: os 30 encantamentos do mod, no nível máximo. */
    private static int books(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "jogadores");
        for (ServerPlayer player : players) {
            for (Enchant enchant : Enchant.values()) {
                player.getInventory().placeItemBackInInventory(EnchantBooks.book(player.registryAccess(), enchant, enchant.maxLevel));
            }
        }
        return players.size();
    }

    /** Leva ao portão da estação de uma cidade: de 0 a 23, as dos quatro países; 24 é Cindária e 25, Estelária. */
    private static int visit(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        List<Site> sites = KingdomMap.everywhere(player.server);
        if (value(context) >= sites.size()) {
            return 0;
        }
        Site site = sites.get(value(context));
        CityPlan.Stop stop = CityPlan.of(site).stops().getFirst();
        Vec3 at = stop.pos().getBottomCenter().add(Vec3.atLowerCornerOf(stop.facing().getClockWise().getNormal()).scale(5));
        Arrival.go(player, player.server.getLevel(site.country().dimension), at, stop.facing().getCounterClockWise().toYRot(), site);
        return 1;
    }

    /** Leva à soleira de um posto de fronteira, de 0 a 3 no sentido do relógio a partir do nordeste. */
    private static int outpost(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        List<Outpost> posts = KingdomMap.outposts(player.server.overworld());
        if (posts.isEmpty()) {
            return 0;
        }
        Outpost post = posts.get(value(context));
        Vec3 at = post.doorstep(post.first()).getBottomCenter();
        Arrival.go(player, player.server.overworld(), at, post.turn().rotate(Direction.SOUTH).toYRot(), null);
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
