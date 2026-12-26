package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.kingdom.world.Country;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

/** Uma guerra entre dois vizinhos, decidida no posto de fronteira deles em até três batalhas. */
public final class War {
    /** Vitórias que decidem. */
    public static final int WINS = 2;

    private final int post;
    /** Quando a próxima batalha começa, no tempo de {@link BorderData#time}. */
    long battleAt;
    final Map<Country, Integer> wins = new HashMap<>();
    /** Ajuda que chegou por missões, somada na conta das batalhas. */
    final Map<Country, Integer> support = new HashMap<>();
    /** O lado de cada jogador; quem escolheu ficar de fora não tem país. */
    private final Map<UUID, String> sides = new HashMap<>();
    /** Quem lutou em alguma batalha, e quantos venceu. */
    final Map<UUID, Integer> foes = new HashMap<>();
    /** Se alguma batalha já aconteceu; depois disso ninguém muda de lado. */
    boolean begun;

    War(int post, long battleAt) {
        this.post = post;
        this.battleAt = battleAt;
    }

    public int post() {
        return post;
    }

    public Country first() {
        return Country.LANDS.get(post);
    }

    public Country second() {
        return Country.LANDS.get((post + 1) % 4);
    }

    public boolean involves(Country country) {
        return country == first() || country == second();
    }

    public Country against(Country country) {
        return country == first() ? second() : first();
    }

    public int wins(Country country) {
        return wins.getOrDefault(country, 0);
    }

    public int battle() {
        return wins(first()) + wins(second()) + 1;
    }

    public @Nullable Country winner() {
        return wins(first()) >= WINS ? first() : wins(second()) >= WINS ? second() : null;
    }

    public boolean hasChosen(UUID player) {
        return sides.containsKey(player);
    }

    public @Nullable Country side(UUID player) {
        String side = sides.getOrDefault(player, "");
        return first().id().equals(side) ? first() : second().id().equals(side) ? second() : null;
    }

    void choose(UUID player, @Nullable Country side) {
        sides.put(player, side == null ? "" : side.id());
    }

    Map<UUID, String> sides() {
        return sides;
    }

    /** Chance do primeiro país em uma batalha sem jogadores. */
    public float odds() {
        return Math.clamp(0.5F + (support.getOrDefault(first(), 0) - support.getOrDefault(second(), 0)) * 0.05F, 0.2F, 0.8F);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("post", post);
        tag.putLong("battle", battleAt);
        tag.putBoolean("begun", begun);
        for (Country country : new Country[] {first(), second()}) {
            tag.putInt("wins_" + country.id(), wins(country));
            tag.putInt("support_" + country.id(), support.getOrDefault(country, 0));
        }
        CompoundTag chosen = new CompoundTag();
        sides.forEach((player, side) -> chosen.putString(player.toString(), side));
        tag.put("sides", chosen);
        CompoundTag beaten = new CompoundTag();
        foes.forEach((player, count) -> beaten.putInt(player.toString(), count));
        tag.put("foes", beaten);
        return tag;
    }

    static War load(CompoundTag tag) {
        War war = new War(tag.getInt("post"), tag.getLong("battle"));
        war.begun = tag.getBoolean("begun");
        for (Country country : new Country[] {war.first(), war.second()}) {
            war.wins.put(country, tag.getInt("wins_" + country.id()));
            war.support.put(country, tag.getInt("support_" + country.id()));
        }
        CompoundTag chosen = tag.getCompound("sides");
        chosen.getAllKeys().forEach(player -> war.sides.put(UUID.fromString(player), chosen.getString(player)));
        CompoundTag beaten = tag.getCompound("foes");
        beaten.getAllKeys().forEach(player -> war.foes.put(UUID.fromString(player), beaten.getInt(player)));
        return war;
    }
}
