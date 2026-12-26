package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.MineslaConfig;
import dev.minesla.rpg.finale.Alliance;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.fame.Standing;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.trade.Market;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Outpost;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

/** As guerras entre vizinhos: quando começam, quem está de que lado, as batalhas e a paz. */
public final class Wars {
    /** Missão de levar a carta de paz ao outro rei. */
    public static final String TRUCE = "war_truce";
    /** Nenhuma guerra antes disso, para o jogador conhecer o mundo primeiro. */
    static final int FIRST_DAY = 14;
    private static final int WEEK = 7;
    /** Se quem escolheu um lado não está no posto, a batalha espera este tanto. */
    private static final int GRACE = 2400;
    private static final int NEAR = 96;
    private static final int MOOD_DAYS = 10;
    private static final float WINNER_PRICES = -0.1F;
    private static final float LOSER_PRICES = 0.1F;

    private static final int CHOSE_AGAINST = -15;
    private static final int VICTORY_COINS = 600;
    private static final int DEFEAT_COINS = 200;
    private static final int VICTORY_FAME = 40;
    private static final int DEFEAT_FAME = 25;
    private static final int PEACE_FAME = 60;
    private static final int PEACE_COINS = 500;
    private static final int PER_FOE = 15;
    private static final int PAID_FOES = 30;

    private static @Nullable Battle battle;
    private static int waited;

    private Wars() {}

    static void clear() {
        if (battle != null) {
            battle.close();
        }
        battle = null;
        waited = 0;
        Messengers.clear();
    }

    static boolean isAt(ServerLevel level, int post) {
        War war = BorderData.of(level).war;
        return war != null && war.post() == post;
    }

    static boolean isFighting(int post) {
        return battle != null && battle.post().index() == post;
    }

    public static @Nullable Battle battle() {
        return battle;
    }

    public static boolean involves(ServerLevel level, Country country) {
        War war = BorderData.of(level).war;
        return war != null && war.involves(country);
    }

    static void tick(ServerLevel level, BorderData data) {
        if (battle != null) {
            Country winner = battle.tick();
            if (winner != null) {
                battle.close();
                battle = null;
                won(level, data, winner);
            }
            return;
        }
        if (level.getGameTime() % 20 != 3) {
            return;
        }
        War war = data.war;
        if (war == null) {
            long day = data.time / Borders.DAY;
            if (day / WEEK > data.week) {
                data.week = day / WEEK;
                if (day >= FIRST_DAY && !data.truce && level.random.nextInt(100) < MineslaConfig.WAR_CHANCE.get()) {
                    declare(level, level.random.nextInt(4));
                }
            }
            return;
        }
        Messengers.tick(level, war);
        if (data.time < war.battleAt) {
            waited = 0;
            return;
        }
        Outpost post = KingdomMap.outposts(level).get(war.post());
        List<ServerPlayer> near = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator()
                && Convoys.flat(player, post.x(), post.z()) < NEAR).toList();
        if (!near.isEmpty() && level.isPositionEntityTicking(post.at(-Outpost.HALF, 1, Outpost.HALF))
                && level.isPositionEntityTicking(post.at(Outpost.HALF, 1, -Outpost.HALF))) {
            start(level, war, post, near);
            return;
        }
        List<ServerPlayer> called = level.getServer().getPlayerList().getPlayers().stream().filter(player -> war.side(player.getUUID()) != null).toList();
        if (!called.isEmpty() && waited < GRACE) {
            if (waited == 0) {
                called.forEach(player -> note(player, Component.translatable("message.minesla.battle_soon", post.displayName(), GRACE / 1200), ChatFormatting.YELLOW));
            }
            waited += 20;
            return;
        }
        war.begun = true;
        won(level, data, level.random.nextFloat() < war.odds() ? war.first() : war.second());
    }

    /** Começa uma guerra naquele posto, se não houver outra. */
    public static boolean declare(ServerLevel level, int post) {
        BorderData data = BorderData.of(level);
        if (data.war != null) {
            return false;
        }
        War war = new War(post, data.time + Borders.DAY);
        data.war = war;
        data.setDirty();
        herald(level, "war_declared", ChatFormatting.RED, Borders.name(war.first()), Borders.name(war.second()), "#outpost.minesla." + post);
        Messengers.call(level);
        return true;
    }

    private static void start(ServerLevel level, War war, Outpost post, List<ServerPlayer> near) {
        war.begun = true;
        waited = 0;
        Garrisons.leave(post.index());
        int strength = near.stream().mapToInt(Soldier::levelFor).max().orElse(20);
        battle = new Battle(level, war, post, strength);
        BorderData.of(level).setDirty();
    }

    /** Começa a próxima batalha agora mesmo, para administradores e testes. */
    public static boolean hurry(ServerLevel level) {
        BorderData data = BorderData.of(level);
        if (data.war == null) {
            return false;
        }
        data.war.battleAt = data.time;
        return true;
    }

    /** O fim de uma batalha. */
    public static void won(ServerLevel level, BorderData data, Country winner) {
        War war = data.war;
        if (war == null) {
            return;
        }
        waited = 0;
        war.wins.merge(winner, 1, Integer::sum);
        war.battleAt = data.time + Borders.DAY;
        data.setDirty();
        if (war.winner() == null) {
            herald(level, "battle_won", ChatFormatting.GOLD, Borders.name(winner), "#outpost.minesla." + war.post(), String.valueOf(war.wins(war.first())),
                    String.valueOf(war.wins(war.second())));
        } else {
            finish(level, data, war, winner);
        }
    }

    private static void finish(ServerLevel level, BorderData data, War war, Country winner) {
        Country loser = war.against(winner);
        data.war = null;
        data.hold(war.post(), winner);
        data.rebuilding = loser;
        data.rebuildingUntil = data.time + (long) MOOD_DAYS * Borders.DAY;
        Market market = Market.of(level);
        market.setMood(winner, WINNER_PRICES, MOOD_DAYS);
        market.setMood(loser, LOSER_PRICES, MOOD_DAYS);
        herald(level, "war_won", ChatFormatting.GOLD, Borders.name(winner), Borders.name(loser), "#outpost.minesla." + war.post());
        for (UUID id : war.sides().keySet()) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            Country side = war.side(id);
            if (player != null && side != null) {
                boolean victory = side == winner;
                int foes = Math.min(PAID_FOES, war.foes.getOrDefault(id, 0));
                int coins = (victory ? VICTORY_COINS : DEFEAT_COINS) + foes * PER_FOE;
                Journey.change(player, before -> before.withCoins(coins));
                Reputation.add(player, side, victory ? VICTORY_FAME : DEFEAT_FAME);
                note(player, Component.translatable(victory ? "message.minesla.war_won" : "message.minesla.war_lost", side.displayName(), coins,
                        war.foes.getOrDefault(id, 0)), victory ? ChatFormatting.GOLD : ChatFormatting.YELLOW);
                player.playNotifySound(victory ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.8F, 1);
            }
        }
        dropLetters(level);
    }

    // Escolher um lado

    static boolean canChoose(ServerPlayer player, War war, Country side) {
        return !war.begun && !Reputation.isWanted(player, side) && war.side(player.getUUID()) != side;
    }

    /** @param side {@code null} para ficar de fora */
    public static void choose(ServerPlayer player, @Nullable Country side) {
        BorderData data = BorderData.of(player.serverLevel());
        War war = data.war;
        if (war == null || side != null && (!war.involves(side) || !canChoose(player, war, side)) || side == null && war.begun) {
            return;
        }
        war.choose(player.getUUID(), side);
        data.setDirty();
        if (side == null) {
            note(player, Component.translatable("message.minesla.war_neutral"), ChatFormatting.GRAY);
            return;
        }
        // Mudar de ideia não custa a mesma reputação duas vezes.
        long day = Journey.today(player);
        String counter = "sided:" + war.against(side).id();
        if (Journey.get(player).count(counter, day) == 0) {
            Journey.change(player, before -> before.counted(counter, 1, day));
            Reputation.add(player, war.against(side), CHOSE_AGAINST);
        }
        KingdomMap.outposts(player.server.overworld()).stream().filter(post -> post.index() == war.post()).forEach(post ->
                note(player, Component.translatable("message.minesla.war_side", side.displayName(), post.displayName(), post.x(), post.z()), ChatFormatting.GOLD));
    }

    /** Uma missão de guerra cumprida fortalece aquele país nas batalhas. */
    public static void helped(ServerPlayer player, Country country) {
        BorderData data = BorderData.of(player.serverLevel());
        if (data.war != null && data.war.involves(country)) {
            data.war.support.merge(country, 1, Integer::sum);
            data.setDirty();
            note(player, Component.translatable("message.minesla.war_helped", country.displayName()), ChatFormatting.AQUA);
        }
    }

    // Paz

    static boolean canNegotiate(ServerPlayer player, War war) {
        boolean lord = Reputation.standing(player, war.first()).atLeast(Standing.LORD) || Reputation.standing(player, war.second()).atLeast(Standing.LORD);
        return (lord || Alliance.isUniting(player) || BorderData.of(player.serverLevel()).truce) && Guild.find(player, TRUCE).isEmpty();
    }

    /** Entrega a carta: é para o rei do outro lado de onde o jogador está, ou para o mais distante dele. */
    static void negotiate(ServerPlayer player, Country from) {
        War war = BorderData.of(player.serverLevel()).war;
        if (war == null || !war.involves(from) || !canNegotiate(player, war) || QuestDef.get(TRUCE) == null) {
            return;
        }
        Site capital = KingdomMap.of(player.server.overworld()).sites(war.against(from)).getFirst();
        Resident ruler = Residents.of(capital).stream().filter(person -> person.job() == Job.RULER).findFirst().orElse(null);
        if (ruler != null) {
            Quest quest = new Quest(TRUCE, QuestType.PARCEL, QuestDef.get(TRUCE).rank().ordinal(), ruler.key(), true, ruler.work().getX(), ruler.work().getZ(),
                    ruler.key(), 0, 1, 0, 0, 0);
            Journey.change(player, before -> before.with(quest));
            note(player, Component.translatable("message.minesla.truce_letter", war.against(from).displayName()), ChatFormatting.AQUA);
        }
    }

    /** A carta chegou: a guerra acaba sem vencedor. */
    public static void agree(ServerPlayer player) {
        ServerLevel level = player.server.overworld();
        BorderData data = BorderData.of(level);
        War war = data.war;
        if (war == null || isFighting(war.post())) {
            return;
        }
        data.war = null;
        data.setDirty();
        herald(level, "war_truce", ChatFormatting.GREEN, player.getGameProfile().getName(), Borders.name(war.first()), Borders.name(war.second()));
        Journey.change(player, before -> before.withCoins(PEACE_COINS));
        Reputation.add(player, war.first(), PEACE_FAME);
        Reputation.add(player, war.second(), PEACE_FAME);
        note(player, Component.translatable("message.minesla.peace", PEACE_COINS), ChatFormatting.GOLD);
        dropLetters(level);
    }

    /** Sem guerra, as cartas de paz não servem mais. */
    private static void dropLetters(ServerLevel level) {
        level.getServer().getPlayerList().getPlayers().forEach(Wars::dropLetter);
    }

    public static void dropLetter(ServerPlayer player) {
        if (BorderData.of(player.serverLevel()).war == null) {
            Guild.find(player, TRUCE).ifPresent(quest -> Journey.change(player, before -> before.without(quest)));
        }
    }

    /** Encerra tudo sem vencedor, para administradores e testes. */
    public static void stop(ServerLevel level) {
        if (battle != null) {
            battle.close();
            battle = null;
        }
        BorderData data = BorderData.of(level);
        data.war = null;
        data.setDirty();
        dropLetters(level);
    }

    // Avisos

    /** No mural e no chat de todos. */
    private static void herald(ServerLevel level, String key, ChatFormatting color, String... args) {
        Borders.tell(level, key, args);
        Component text = new dev.minesla.rpg.kingdom.adventure.News(0, key, List.of(args)).text();
        level.getServer().getPlayerList().getPlayers().forEach(player -> player.sendSystemMessage(text.copy().withStyle(color)));
    }

    private static void note(ServerPlayer player, Component text, ChatFormatting color) {
        player.sendSystemMessage(text.copy().withStyle(color));
    }
}
