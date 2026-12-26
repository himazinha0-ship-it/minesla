package dev.minesla.rpg.kingdom.guild;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Ranks da guilda. Um só para todos os reinos, e nunca cai. */
public enum GuildRank {
    F(0, 0, 0, 0), E(100, 3, 0, 5), D(300, 6, 1, 10), C(700, 10, 1, 15), B(1500, 15, 2, 20), A(3000, 20, 2, 25), S(6000, 30, 4, 30);

    /** Pontos de guilda para fazer o teste. */
    public final int points;
    /** Pontos percentuais a mais em Força, Defesa, Destreza, Magia e Vigor. */
    public final int bonus;
    public final int hearts;
    /** Coroas a mais por missão, em %. */
    public final int extraCoins;

    GuildRank(int points, int bonus, int hearts, int extraCoins) {
        this.points = points;
        this.bonus = bonus;
        this.hearts = hearts;
        this.extraCoins = extraCoins;
    }

    public GuildRank next() {
        return this == S ? null : values()[ordinal() + 1];
    }

    public Component displayName() {
        return Component.translatable("guild_rank.minesla." + name().toLowerCase(Locale.ROOT));
    }
}
