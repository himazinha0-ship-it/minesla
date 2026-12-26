package dev.minesla.rpg.kingdom.city;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Os bairros. O estilo diz como são as casas; os números, quantas lojas ficam em volta do prédio principal. */
public enum District {
    MAGES(Style.ARCANE, Landmark.MAGE_TOWER, 18, 4), TEMPLE(Style.PALE, Landmark.CATHEDRAL, 18, 1),
    CASTLE(Style.PALE, Landmark.CASTLE, 20, 0), NOBLES(Style.NOBLE, Landmark.STATUE, 24, 3),
    UNIVERSITY(Style.PALE, Landmark.UNIVERSITY, 18, 1), GARDENS(Style.NOBLE, Landmark.GARDEN, 18, 1),
    THEATER(Style.NOBLE, Landmark.THEATER, 17, 0), BARRACKS(Style.STONE, Landmark.BARRACKS, 18, 0),
    CRAFTS(Style.TIMBER, Landmark.WORKSHOP, 15, 5), MARKET(Style.TIMBER, Landmark.MARKET_HALL, 14, 10),
    TAVERNS(Style.TIMBER, Landmark.INN, 14, 4), FORGES(Style.STONE, Landmark.FORGE, 16, 4),
    FARMS(Style.WOOD, Landmark.WINDMILL, 20, 0), COMMON(Style.WOOD, Landmark.BATHHOUSE, 14, 3),
    STATION(Style.STONE, Landmark.STATION, 16, 3), POOR(Style.POOR, Landmark.BONFIRE, 11, 1),
    /** Uma cidade menor inteira; o prédio principal muda de uma para outra. */
    TOWN(Style.WOOD, Landmark.STATUE, 14, 2);

    public enum Style { PALE, NOBLE, ARCANE, STONE, TIMBER, WOOD, POOR }

    /** De norte para sul e de oeste para leste. */
    static final District[][] CAPITAL = {
            {MAGES, TEMPLE, CASTLE, NOBLES}, {UNIVERSITY, GARDENS, THEATER, BARRACKS},
            {CRAFTS, MARKET, TAVERNS, FORGES}, {FARMS, COMMON, STATION, POOR}};

    final Style style;
    final Landmark landmark;
    final int lotWidth;
    final int shops;

    District(Style style, Landmark landmark, int lotWidth, int shops) {
        this.style = style;
        this.landmark = landmark;
        this.lotWidth = lotWidth;
        this.shops = shops;
    }

    public Component displayName() {
        return Component.translatable("district.minesla." + name().toLowerCase(Locale.ROOT));
    }
}
