package dev.minesla.rpg.stats;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Progresso de um jogador. Imutável: cada mudança devolve um novo valor.
 *
 * @param xp          XP dentro do nível atual
 * @param bonusPoints pontos dados por comando, além dos ganhos por nível
 */
public record PlayerStats(int level, int xp, int bonusPoints, Map<Stat, Integer> allocated) {
    public static final int MAX_LEVEL = 100;
    public static final int POINTS_PER_LEVEL = 2;
    public static final int MAX_BONUS_POINTS = 10_000;
    public static final PlayerStats NEW = new PlayerStats(1, 0, 0, Map.of());

    public static final Codec<Map<Stat, Integer>> ALLOCATION_CODEC =
            Codec.unboundedMap(Stat.CODEC, Codec.intRange(0, Stat.MAX_POINTS));

    public static final Codec<PlayerStats> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, MAX_LEVEL).fieldOf("level").forGetter(PlayerStats::level),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("xp").forGetter(PlayerStats::xp),
            Codec.intRange(0, MAX_BONUS_POINTS).optionalFieldOf("bonus_points", 0).forGetter(PlayerStats::bonusPoints),
            ALLOCATION_CODEC.fieldOf("allocated").forGetter(PlayerStats::allocated)
    ).apply(instance, PlayerStats::new));

    public static final StreamCodec<ByteBuf, PlayerStats> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public PlayerStats {
        allocated = Map.copyOf(allocated);
    }

    /** XP necessário para sair de {@code level} e chegar ao próximo. */
    public static int xpToNext(int level) {
        return 25 + 5 * level + 3 * level * level / 20;
    }

    public boolean isMaxLevel() {
        return level >= MAX_LEVEL;
    }

    public int points(Stat stat) {
        return allocated.getOrDefault(stat, 0);
    }

    public int spentPoints() {
        return allocated.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** Nunca é negativo, mesmo que um comando reduza o nível de quem já gastou pontos. */
    public int freePoints() {
        return Math.max(0, (level - 1) * POINTS_PER_LEVEL + bonusPoints - spentPoints());
    }

    public PlayerStats withXp(int amount) {
        int newLevel = level;
        long newXp = (long) xp + Math.max(0, amount);
        while (newLevel < MAX_LEVEL && newXp >= xpToNext(newLevel)) {
            newXp -= xpToNext(newLevel);
            newLevel++;
        }
        return new PlayerStats(newLevel, newLevel == MAX_LEVEL ? 0 : (int) newXp, bonusPoints, allocated);
    }

    /** Muda o nível. Se os pontos gastos não couberem mais nele, todos são devolvidos. */
    public PlayerStats withLevel(int newLevel) {
        PlayerStats changed = new PlayerStats(newLevel, 0, bonusPoints, allocated);
        boolean overspent = (newLevel - 1) * POINTS_PER_LEVEL + bonusPoints < spentPoints();
        return overspent ? changed.withoutAllocation() : changed;
    }

    public PlayerStats withBonusPoints(int amount) {
        int total = (int) Math.clamp((long) bonusPoints + amount, 0, MAX_BONUS_POINTS);
        return new PlayerStats(level, xp, total, allocated);
    }

    public PlayerStats withoutAllocation() {
        return new PlayerStats(level, xp, bonusPoints, Map.of());
    }

    /** Aplica o pedido inteiro, ou devolve {@code this} se alguma parte dele for inválida. */
    public PlayerStats spend(Map<Stat, Integer> request) {
        Map<Stat, Integer> result = new EnumMap<>(Stat.class);
        result.putAll(allocated);
        long cost = 0;
        for (Map.Entry<Stat, Integer> entry : request.entrySet()) {
            int amount = entry.getValue();
            if (amount < 0 || amount > Stat.MAX_POINTS - points(entry.getKey())) {
                return this;
            }
            cost += amount;
            result.merge(entry.getKey(), amount, Integer::sum);
        }
        return cost == 0 || cost > freePoints() ? this : new PlayerStats(level, xp, bonusPoints, result);
    }
}
