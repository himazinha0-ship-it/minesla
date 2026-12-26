package dev.minesla.rpg.kingdom.fame;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.stats.Stat;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * O nome que um jogador fez: reputação em cada reino, títulos e feitos. Imutável, dentro de {@link dev.minesla.rpg.kingdom.Journey}.
 *
 * @param worn  os títulos em uso, até {@link Title#WORN}
 * @param feats contagens que nunca zeram, como contratos cumpridos e bosses vencidos
 * @param day   último dia em que a reputação negativa se recuperou
 */
public record Fame(Map<Country, Integer> reputation, Set<Title> titles, List<Title> worn, Map<String, Integer> feats, long day) {
    public static final int LOWEST = -300;
    public static final int HIGHEST = 1000;
    /** Quanto a reputação negativa sobe sozinha por dia do jogo. */
    public static final int DAILY_PARDON = 10;
    public static final Fame NONE = new Fame(Map.of(), Set.of(), List.of(), Map.of(), 0);

    public static final Codec<Fame> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Country.CODEC, Codec.intRange(LOWEST, HIGHEST)).optionalFieldOf("reputation", Map.of()).forGetter(Fame::reputation),
            Title.CODEC.listOf().<Set<Title>>xmap(Set::copyOf, List::copyOf).optionalFieldOf("titles", Set.of()).forGetter(Fame::titles),
            // Até a versão 0.9.3 era um título só.
            Codec.withAlternative(Title.CODEC.listOf(), Title.CODEC, List::of).optionalFieldOf("title", List.of()).forGetter(Fame::worn),
            Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("feats", Map.of()).forGetter(Fame::feats),
            Codec.LONG.optionalFieldOf("day", 0L).forGetter(Fame::day)).apply(instance, Fame::new));

    public Fame {
        reputation = Map.copyOf(reputation);
        titles = Set.copyOf(titles);
        feats = Map.copyOf(feats);
        worn = worn.stream().filter(titles::contains).distinct().limit(Title.WORN).toList();
    }

    public int in(Country country) {
        return reputation.getOrDefault(country, 0);
    }

    public Standing standing(Country country) {
        return Standing.of(in(country));
    }

    public long wantedIn() {
        return reputation.values().stream().filter(points -> points < 0).count();
    }

    /** Os títulos do reino chegam com a reputação e só vão embora quando ela cai abaixo de 0. */
    public Fame with(Country country, int points) {
        Map<Country, Integer> changed = new HashMap<>(reputation);
        changed.put(country, Math.clamp(points, LOWEST, HIGHEST));
        Set<Title> kept = copy(titles);
        for (Title each : Title.values()) {
            if (each.country == country) {
                if (points >= each.standing.from) {
                    kept.add(each);
                } else if (points < 0) {
                    kept.remove(each);
                }
            }
        }
        Fame fame = new Fame(changed, kept, worn, feats, day);
        return fame.wantedIn() >= Title.WANTED_IN ? fame.with(Title.PUBLIC_ENEMY) : fame;
    }

    private static Set<Title> copy(Set<Title> titles) {
        Set<Title> copy = EnumSet.noneOf(Title.class);
        copy.addAll(titles);
        return copy;
    }

    public Fame with(Title earned) {
        Set<Title> more = copy(titles);
        more.add(earned);
        return new Fame(reputation, more, worn, feats, day);
    }

    /** Passa a usar um título. Se já não couber mais um, sai o mais antigo. */
    public Fame wearing(Title chosen) {
        if (worn.contains(chosen) || !titles.contains(chosen)) {
            return this;
        }
        List<Title> next = new ArrayList<>(worn);
        if (next.size() >= Title.WORN) {
            next.removeFirst();
        }
        next.add(chosen);
        return new Fame(reputation, titles, next, feats, day);
    }

    public Fame without(Title dropped) {
        return new Fame(reputation, titles, worn.stream().filter(each -> each != dropped).toList(), feats, day);
    }

    public int feat(String what) {
        return feats.getOrDefault(what, 0);
    }

    public Fame withFeat(String what, int value) {
        Map<String, Integer> changed = new HashMap<>(feats);
        changed.put(what, value);
        return new Fame(reputation, titles, worn, changed, day);
    }

    /** Passa os dias desde a última conta: quem é procurado vai sendo esquecido. */
    public Fame on(long today) {
        if (day == today) {
            return this;
        }
        long days = day == 0 ? 0 : Math.clamp(today - day, 0, 100);
        Map<Country, Integer> changed = new HashMap<>(reputation);
        changed.replaceAll((country, points) -> points < 0 ? (int) Math.min(0, points + days * DAILY_PARDON) : points);
        return new Fame(changed, titles, worn, feats, today);
    }

    /** Quanto os títulos em uso multiplicam um status, somados, em %. */
    public int percent(Stat stat) {
        return worn.stream().filter(used -> used.stats.contains(stat)).mapToInt(used -> used.percent).sum();
    }

    public int hearts() {
        return worn.stream().mapToInt(used -> used.hearts).sum();
    }
}
