package dev.minesla.rpg.kingdom.world;

/**
 * O tempo de cada país, que sai só da hora do jogo. Servidor e cliente chegam ao mesmo resultado sem mandar nada, e a chuva do resto do
 * mundo continua como sempre foi.
 */
public final class Weather {
    /** Duração de cada período de tempo aberto ou fechado. */
    private static final int SPELL = 6000;

    private Weather() {}

    /** De 0 a 1: o quanto o céu fecha. Em Nevária neva, em Trovália chove e em Umbrália só escurece. */
    public static float clouds(Country country, long dayTime) {
        double roll = Hash.unit(41 + country.ordinal(), dayTime / SPELL, 3);
        return switch (country) {
            case NEVARIA -> roll < 0.75 ? 0.7F : 0;
            case TROVALIA -> roll < 0.65 ? 1 : 0;
            case SOLARIA, CINDARIA, ESTELARIA -> 0;
            case UMBRALIA -> 0.8F;
        };
    }

    /** Se é hora de raios em Trovália: metade dos períodos de chuva. */
    public static boolean storm(Country country, long dayTime) {
        return country == Country.TROVALIA && clouds(country, dayTime) > 0 && Hash.unit(52, dayTime / SPELL, 3) < 0.6;
    }
}
