package dev.minesla.rpg.kingdom.guild;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Ranks da guilda. Um só para todos os reinos, e nunca cai. */
public enum GuildRank {
    F(0, 0, 0), E(100, 10, 5), D(300, 20, 10), C(700, 35, 15), B(1500, 50, 20), A(3000, 75, 25), S(6000, 100, 30);

    /** Pontos de guilda para fazer o teste. */
    public final int points;
    /** Quanto multiplica o valor final de todos os status, em %. Passa do teto dos pontos. */
    public final int bonus;
    /** Coroas a mais por missão, em %. */
    public final int extraCoins;

    GuildRank(int points, int bonus, int extraCoins) {
        this.points = points;
        this.bonus = bonus;
        this.extraCoins = extraCoins;
    }

    public GuildRank next() {
        return this == S ? null : values()[ordinal() + 1];
    }

    public Component displayName() {
        return Component.translatable("guild_rank.minesla." + name().toLowerCase(Locale.ROOT));
    }
}
