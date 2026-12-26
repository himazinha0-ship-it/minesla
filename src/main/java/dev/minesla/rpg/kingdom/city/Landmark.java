package dev.minesla.rpg.kingdom.city;

/** Prédios únicos, com o tamanho do terreno: largura da frente e profundidade. */
public enum Landmark {
    CASTLE(132, 116), CATHEDRAL(48, 80), MAGE_TOWER(44, 44), STATUE(34, 34), UNIVERSITY(76, 62), GARDEN(100, 100),
    THEATER(56, 56), BARRACKS(80, 64), WORKSHOP(52, 38), MARKET_HALL(80, 60), INN(44, 34), FORGE(52, 44), WINDMILL(40, 40),
    BATHHOUSE(46, 38), STATION(72, 52), BONFIRE(36, 36), GUILD_HQ(40, 34), GUILD(22, 20),
    MINE(48, 48), HARBOR(64, 48), SAWMILL(48, 40), HOT_SPRINGS(48, 44), LODGE(46, 40), WALL_TOWER(17, 17), GATE(38, 17);

    /** O que cada uma das cinco cidades tem de só dela. */
    public static final Landmark[] TOWNS = {MINE, HARBOR, SAWMILL, HOT_SPRINGS, LODGE};

    final int width;
    final int depth;

    Landmark(int width, int depth) {
        this.width = width;
        this.depth = depth;
    }
}
