package dev.minesla.rpg.kingdom.fame;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.stats.Stat;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Títulos. O jogador junta quantos quiser, mas só os que está usando dão bônus. Nenhum dá Defesa. */
public enum Title implements StringRepresentable {
    NEVARIA_FRIEND(Country.NEVARIA, Standing.FRIEND, 10), NEVARIA_KNIGHT(Country.NEVARIA, Standing.KNIGHT, 20),
    NEVARIA_LORD(Country.NEVARIA, Standing.LORD, 50),
    TROVALIA_FRIEND(Country.TROVALIA, Standing.FRIEND, 10), TROVALIA_KNIGHT(Country.TROVALIA, Standing.KNIGHT, 20),
    TROVALIA_LORD(Country.TROVALIA, Standing.LORD, 50),
    SOLARIA_FRIEND(Country.SOLARIA, Standing.FRIEND, 10), SOLARIA_KNIGHT(Country.SOLARIA, Standing.KNIGHT, 20),
    SOLARIA_LORD(Country.SOLARIA, Standing.LORD, 50),
    UMBRALIA_FRIEND(Country.UMBRALIA, Standing.FRIEND, 10), UMBRALIA_KNIGHT(Country.UMBRALIA, Standing.KNIGHT, 20),
    UMBRALIA_LORD(Country.UMBRALIA, Standing.LORD, 50),
    CINDARIA_FRIEND(Country.CINDARIA, Standing.FRIEND, 10), CINDARIA_KNIGHT(Country.CINDARIA, Standing.KNIGHT, 20),
    CINDARIA_LORD(Country.CINDARIA, Standing.LORD, 50),
    ESTELARIA_FRIEND(Country.ESTELARIA, Standing.FRIEND, 10), ESTELARIA_KNIGHT(Country.ESTELARIA, Standing.KNIGHT, 20),
    ESTELARIA_LORD(Country.ESTELARIA, Standing.LORD, 50),
    BOUNTY_HUNTER(30, 0, Stat.STRENGTH),
    PUBLIC_ENEMY(30, 0, Stat.DEXTERITY),
    CARAVAN_GUARDIAN(30, 0, Stat.VIGOR),
    DUNGEON_LORD(45, 2, Stat.STRENGTH, Stat.DEXTERITY, Stat.VITALITY, Stat.MAGIC, Stat.VIGOR),
    HERO_OF_SIX(30, 4, Stat.STRENGTH, Stat.DEXTERITY, Stat.VITALITY, Stat.MAGIC, Stat.VIGOR);

    public static final Codec<Title> CODEC = StringRepresentable.fromEnum(Title::values);
    /** Quantos podem ser usados ao mesmo tempo. */
    public static final int WORN = 2;
    /** Contratos cumpridos para {@link #BOUNTY_HUNTER}. */
    public static final int CONTRACTS = 20;
    /** Caravanas salvas para {@link #CARAVAN_GUARDIAN}. */
    public static final int CARAVANS = 10;
    /** Reinos em que é preciso ser procurado para {@link #PUBLIC_ENEMY}. */
    public static final int WANTED_IN = 3;

    /** O reino que dá o título, ou {@code null}. */
    public final Country country;
    public final Standing standing;
    /** Quanto multiplica o valor final de cada um de {@link #stats}, em %. */
    public final int percent;
    public final int hearts;
    /** Nunca a Defesa (pedido do Ever): ela já se multiplica com o rank e com o corte da armadura. */
    public final Set<Stat> stats;

    Title(Country country, Standing standing, int percent) {
        this.country = country;
        this.standing = standing;
        this.percent = percent;
        this.hearts = 0;
        this.stats = EnumSet.complementOf(EnumSet.of(Stat.DEFENSE));
    }

    Title(int percent, int hearts, Stat... stats) {
        this.country = null;
        this.standing = null;
        this.percent = percent;
        this.hearts = hearts;
        this.stats = Set.copyOf(List.of(stats));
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

    /** Por exemplo "+30% de Força". */
    public Component effect() {
        return country != null ? Component.translatable("title.minesla.effect_every", percent) : stats.size() == 1 ? Component.translatable("title.minesla.effect", percent, stats.iterator().next().displayName())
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
