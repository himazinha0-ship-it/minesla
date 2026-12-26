package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.kingdom.world.Country;

/** Prédios únicos, com o tamanho do terreno: largura da frente e profundidade. */
public enum Landmark {
    CASTLE(132, 116), CATHEDRAL(48, 80), MAGE_TOWER(44, 44), STATUE(34, 34), UNIVERSITY(76, 62), GARDEN(100, 100),
    THEATER(56, 56), BARRACKS(80, 64), WORKSHOP(52, 38), MARKET_HALL(80, 60), INN(44, 34), FORGE(52, 44), WINDMILL(40, 40),
    BATHHOUSE(46, 38), STATION(72, 52), BONFIRE(36, 36), GUILD_HQ(40, 34), GUILD(22, 20),
    MINE(48, 48), HARBOR(64, 48), SAWMILL(48, 40), HOT_SPRINGS(48, 44), LODGE(46, 40),
    COPPER_FOUNDRY(50, 44), STORM_TOWER(40, 40), WIND_FARM(54, 48), WATER_MILL(48, 44), HORSE_TRACK(64, 48),
    CARAVANSERAI(52, 48), PYRAMID(49, 49), GLASSWORKS(48, 40), PEARL_HARBOR(64, 48), ARENA(56, 56),
    MUSHROOM_FARM(48, 48), OBSERVATORY(42, 42), NIGHT_MARKET(56, 44), CAULDRONS(46, 42), GREAT_TREE(46, 46), BANK(27, 20), WALL_TOWER(17, 17), GATE(38, 17),
    PORTAL_SQUARE(56, 56);

    /** O que cada uma das cinco cidades tem de só dela. */
    public static Landmark ofTown(Country country, int index) {
        return (switch (country) {
            case CINDARIA, ESTELARIA -> throw new IllegalArgumentException(country.id());
            case NEVARIA -> new Landmark[] {MINE, HARBOR, SAWMILL, HOT_SPRINGS, LODGE};
            case TROVALIA -> new Landmark[] {COPPER_FOUNDRY, STORM_TOWER, WIND_FARM, WATER_MILL, HORSE_TRACK};
            case SOLARIA -> new Landmark[] {CARAVANSERAI, PYRAMID, GLASSWORKS, PEARL_HARBOR, ARENA};
            case UMBRALIA -> new Landmark[] {MUSHROOM_FARM, OBSERVATORY, NIGHT_MARKET, CAULDRONS, GREAT_TREE};
        })[index - 1];
    }

    final int width;
    final int depth;

    Landmark(int width, int depth) {
        this.width = width;
        this.depth = depth;
    }
}
