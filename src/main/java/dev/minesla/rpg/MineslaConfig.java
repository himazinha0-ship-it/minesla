package dev.minesla.rpg;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Opções do servidor, em {@code config/minesla-server.toml}. */
public final class MineslaConfig {
    public static final ModConfigSpec.DoubleValue XP_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue DUEL_DAMAGE;
    public static final ModConfigSpec.IntValue NEARBY_PEOPLE;
    public static final ModConfigSpec.BooleanValue PROTECT_CITIES;
    public static final ModConfigSpec.IntValue WAR_CHANCE;
    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        XP_MULTIPLIER = builder
                .comment("Multiplica todo o XP de RPG ganho com mobs e minerios. 0 desliga o ganho.")
                .defineInRange("multiplicadorDeXp", 1.0, 0.0, 100.0);
        DUEL_DAMAGE = builder
                .comment("Quanto do dano vale em lutas entre jogadores, aventureiros e procurados. 1 e o dano inteiro.")
                .defineInRange("danoEmDuelos", 0.5, 0.0, 5.0);
        NEARBY_PEOPLE = builder
                .comment("Quantos moradores aparecem ao mesmo tempo perto de cada jogador nas cidades. Menos gente pesa menos.")
                .defineInRange("moradoresPorPerto", 28, 0, 80);
        PROTECT_CITIES = builder
                .comment("Se ninguem pode quebrar nem colocar blocos nas cidades dos reinos, fora do modo criativo.")
                .define("protegerCidades", true);
        WAR_CHANCE = builder
                .comment("Chance, em %, de dois paises vizinhos entrarem em guerra a cada 7 dias do jogo. 0 desliga as guerras.")
                .defineInRange("chanceDeGuerra", 15, 0, 100);
        SPEC = builder.build();
    }

    private MineslaConfig() {}
}
