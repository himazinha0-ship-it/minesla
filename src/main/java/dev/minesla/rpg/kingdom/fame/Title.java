package dev.minesla.rpg.kingdom.fame;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.stats.Stat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Títulos. O jogador junta quantos quiser, mas só o que está usando dá bônus. */
public enum Title implements StringRepresentable {
    NEVARIA_FRIEND(Country.NEVARIA, Standing.FRIEND, 10), NEVARIA_KNIGHT(Country.NEVARIA, Standing.KNIGHT, 20),
    NEVARIA_LORD(Country.NEVARIA, Standing.LORD, 50),
    TROVALIA_FRIEND(Country.TROVALIA, Standing.FRIEND, 10), TROVALIA_KNIGHT(Country.TROVALIA, Standing.KNIGHT, 20),
    TROVALIA_LORD(Country.TROVALIA, Standing.LORD, 50),
    SOLARIA_FRIEND(Country.SOLARIA, Standing.FRIEND, 10), SOLARIA_KNIGHT(Country.SOLARIA, Standing.KNIGHT, 20),
    SOLARIA_LORD(Country.SOLARIA, Standing.LORD, 50),
    UMBRALIA_FRIEND(Country.UMBRALIA, Standing.FRIEND, 10), UMBRALIA_KNIGHT(Country.UMBRALIA, Standing.KNIGHT, 20),
    UMBRALIA_LORD(Country.UMBRALIA, Standing.LORD, 50),
    BOUNTY_HUNTER(30, 0, Stat.STRENGTH),
    PUBLIC_ENEMY(30, 0, Stat.DEXTERITY),
    DUNGEON_LORD(15, 2, Stat.STRENGTH, Stat.DEFENSE, Stat.DEXTERITY, Stat.MAGIC, Stat.VIGOR);

    public static final Codec<Title> CODEC = StringRepresentable.fromEnum(Title::values);
    /** Contratos cumpridos para {@link #BOUNTY_HUNTER}. */
    public static final int CONTRACTS = 20;
    /** Reinos em que é preciso ser procurado para {@link #PUBLIC_ENEMY}. */
    public static final int WANTED_IN = 3;

    /** O reino que dá o título, ou {@code null}. */
    public final Country country;
    public final Standing standing;
    /** Pontos percentuais a mais em cada um de {@link #stats}. */
    public final int percent;
    public final int hearts;
    public final Set<Stat> stats;

    Title(Country country, Standing standing, int percent) {
        this.country = country;
        this.standing = standing;
        this.percent = percent;
        this.hearts = 0;
        this.stats = Set.of(statOf(country));
    }

    Title(int percent, int hearts, Stat... stats) {
        this.country = null;
        this.standing = null;
        this.percent = percent;
        this.hearts = hearts;
        this.stats = Set.copyOf(List.of(stats));
    }

    /** O que cada reino ensina melhor. */
    public static Stat statOf(Country country) {
        return switch (country) {
            case NEVARIA -> Stat.DEFENSE;
            case TROVALIA -> Stat.DEXTERITY;
            case SOLARIA -> Stat.STRENGTH;
            case UMBRALIA -> Stat.MAGIC;
        };
    }

    public static Title of(Country country, Standing standing) {
        for (Title title : values()) {
            if (title.country == country && title.standing == standing) {
                return title;
            }
        }
        return null;
    }

    public Component displayName() {
        return Component.translatable("title.minesla." + getSerializedName());
    }

    /** Por exemplo "+20% de Defesa". */
    public Component effect() {
        return stats.size() == 1 ? Component.translatable("title.minesla.effect", percent, stats.iterator().next().displayName())
                : Component.translatable("title.minesla.effect_all", percent, hearts);
    }

    public Component howTo() {
        return country == null ? Component.translatable("title.minesla." + getSerializedName() + ".how")
                : Component.translatable("title.minesla.how", standing.from, country.displayName());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
