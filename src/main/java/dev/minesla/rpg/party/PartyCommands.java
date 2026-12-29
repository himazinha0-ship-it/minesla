package dev.minesla.rpg.party;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /grupo convidar|aceitar|recusar|sair|expulsar|lider|missao}, para todos. A tela faz o mesmo; os botões do chat usam isto. */
public final class PartyCommands {
    static final String NAME = "grupo";

    private PartyCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(literal(NAME)
                .then(literal("convidar").then(argument("jogador", EntityArgument.player()).executes(context -> {
                    Parties.invite(context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "jogador"));
                    return 1;
                })))
                .then(person("aceitar", Parties::accept))
                .then(person("recusar", Parties::refuse))
                .then(person("expulsar", Parties::kick))
                .then(person("lider", Parties::promote))
                .then(literal("sair").executes(context -> run(context.getSource(), Parties::leave)))
                .then(literal("missao").then(argument("missao", StringArgumentType.word()).executes(context ->
                        run(context.getSource(), player -> SharedQuests.join(player, StringArgumentType.getString(context, "missao")))))));
    }

    private static int run(CommandSourceStack source, Consumer<ServerPlayer> action) throws CommandSyntaxException {
        action.accept(source.getPlayerOrException());
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> person(String name, BiConsumer<ServerPlayer, UUID> action) {
        return literal(name).then(argument("jogador", EntityArgument.player()).executes(context -> {
            UUID other = EntityArgument.getPlayer(context, "jogador").getUUID();
            return run(context.getSource(), player -> action.accept(player, other));
        }));
    }
}
