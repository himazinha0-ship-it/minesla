package dev.minesla.rpg.kingdom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.minesla.rpg.kingdom.fame.Fame;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.trade.Bank;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.stats.StatService;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * O que um jogador construiu nos reinos. Imutável, como {@link dev.minesla.rpg.stats.PlayerStats}, e só o servidor muda.
 *
 * @param day   dia a que {@code today} se refere
 * @param today contagens que zeram a cada dia: missões pegas, prêmios, compras e vendas
 * @param week  semana de 7 dias a que {@code sold} se refere
 * @param sold  o que cada guilda já comprou nesta semana
 */
public record Journey(int coins, int points, int rank, List<Quest> quests, long day, Map<String, Integer> today, Bank.Account bank,
        Fame fame, long week, Map<String, Integer> sold) {
    public static final int MAX_QUESTS = 5;
    public static final int MAX_COINS = 99_999_999;
    public static final Journey NEW = new Journey(0, 0, 0, List.of(), 0, Map.of(), Bank.Account.NONE, Fame.NONE, 0, Map.of());

    public static final Codec<Journey> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, MAX_COINS).optionalFieldOf("coins", 0).forGetter(Journey::coins),
            Codec.INT.optionalFieldOf("points", 0).forGetter(Journey::points),
            Codec.intRange(0, GuildRank.values().length - 1).optionalFieldOf("rank", 0).forGetter(Journey::rank),
            Quest.CODEC.listOf().optionalFieldOf("quests", List.of()).forGetter(Journey::quests),
            Codec.LONG.optionalFieldOf("day", 0L).forGetter(Journey::day),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("today", Map.of()).forGetter(Journey::today),
            Bank.Account.CODEC.optionalFieldOf("bank", Bank.Account.NONE).forGetter(Journey::bank),
            Fame.CODEC.optionalFieldOf("fame", Fame.NONE).forGetter(Journey::fame),
            Codec.LONG.optionalFieldOf("week", 0L).forGetter(Journey::week),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("sold", Map.of()).forGetter(Journey::sold)
    ).apply(instance, Journey::new));
    public static final StreamCodec<ByteBuf, Journey> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public Journey {
        quests = List.copyOf(quests);
        today = Map.copyOf(today);
        sold = Map.copyOf(sold);
    }

    public static Journey get(Player player) {
        return player.getData(ModAttachments.JOURNEY);
    }

    public static void change(ServerPlayer player, UnaryOperator<Journey> change) {
        Journey before = get(player);
        Journey after = change.apply(before);
        if (!after.equals(before)) {
            player.setData(ModAttachments.JOURNEY, after);
            if (after.rank != before.rank) {
                StatService.applyModifiers(player);
            }
        }
    }

    /** O dia do mundo. Vira ao amanhecer, no tick 0. */
    public static long today(ServerPlayer player) {
        return player.server.overworld().getDayTime() / 24000;
    }

    public GuildRank guildRank() {
        return GuildRank.values()[rank];
    }

    public Journey withCoins(long amount) {
        return new Journey((int) Math.clamp(coins + amount, 0, MAX_COINS), points, rank, quests, day, today, bank, fame, week, sold);
    }

    public Journey withBank(Bank.Account account) {
        return new Journey(coins, points, rank, quests, day, today, account, fame, week, sold);
    }

    public Journey withFame(Fame changed) {
        return new Journey(coins, points, rank, quests, day, today, bank, changed, week, sold);
    }

    public Journey withPoints(int amount) {
        return new Journey(coins, points + amount, rank, quests, day, today, bank, fame, week, sold);
    }

    public Journey withRank(GuildRank reached) {
        return new Journey(coins, points, Math.max(rank, reached.ordinal()), quests, day, today, bank, fame, week, sold);
    }

    public Journey withQuests(List<Quest> list) {
        return new Journey(coins, points, rank, list, day, today, bank, fame, week, sold);
    }

    public Journey with(Quest quest) {
        List<Quest> list = new ArrayList<>(quests);
        list.add(quest);
        return withQuests(list);
    }

    public Journey without(Quest quest) {
        List<Quest> list = new ArrayList<>(quests);
        list.remove(quest);
        return withQuests(list);
    }

    public Journey replace(Quest old, Quest updated) {
        List<Quest> list = new ArrayList<>(quests);
        int at = list.indexOf(old);
        if (at >= 0) {
            list.set(at, updated);
        }
        return withQuests(list);
    }

    public int count(String what, long now) {
        return day == now ? today.getOrDefault(what, 0) : 0;
    }

    public Journey counted(String what, int amount, long now) {
        Map<String, Integer> counts = day == now ? new HashMap<>(today) : new HashMap<>();
        counts.merge(what, amount, Integer::sum);
        return new Journey(coins, points, rank, quests, now, counts, bank, fame, week, sold);
    }

    public int weekly(String what, long now) {
        return week == now ? sold.getOrDefault(what, 0) : 0;
    }

    public Journey countedWeekly(String what, int amount, long now) {
        Map<String, Integer> counts = week == now ? new HashMap<>(sold) : new HashMap<>();
        counts.merge(what, amount, Integer::sum);
        return new Journey(coins, points, rank, quests, day, today, bank, fame, now, counts);
    }
}
