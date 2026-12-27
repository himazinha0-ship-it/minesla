package dev.minesla.rpg.kingdom.city;

import static dev.minesla.rpg.kingdom.city.ShopKind.*;

import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec2;

/** Os bairros. O estilo diz como são as casas; os números, quantas lojas ficavam em volta do
 * prédio principal na primeira planta. */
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

    /** Largura da muralha com a rua de dentro, como em {@link CityPlan}. */
    private static final int INSIDE = 18;

    final Style style;
    final Landmark landmark;
    final int lotWidth;
    final int shops;

    public Style style() {
        return style;
    }

    District(Style style, Landmark landmark, int lotWidth, int shops) {
        this.style = style;
        this.landmark = landmark;
        this.lotWidth = lotWidth;
        this.shops = shops;
    }

    /** As lojas do bairro na planta atual, da mais perto do prédio principal para a mais longe. */
    List<ShopKind> stores() {
        return switch (this) {
            case MAGES -> List.of(MAGIC, POTIONS, BAKERY, MAGIC, POTIONS);
            case TEMPLE -> List.of(BAKERY, FARM, POTIONS);
            case CASTLE -> List.of();
            case NOBLES -> List.of(JEWELS, BAKERY, ARMOR, JEWELS, FOOD);
            case UNIVERSITY -> List.of(MAGIC, BAKERY, TRAVEL);
            case GARDENS -> List.of(FARM, BAKERY);
            case THEATER -> List.of(FOOD, BAKERY);
            case BARRACKS -> List.of(WEAPONS, ARMOR, FOOD);
            case CRAFTS -> List.of(TOOLS, BUILDING, BAKERY, UTILITY, WEAPONS, BUILDING);
            case MARKET -> List.of(FOOD, BAKERY, FARM, HUNTER, UTILITY, JEWELS, POTIONS, TRAVEL, ARMOR, TOOLS, FOOD);
            case TAVERNS -> List.of(FOOD, BAKERY, UTILITY, FOOD, BAKERY);
            case FORGES -> List.of(WEAPONS, ARMOR, TOOLS, WEAPONS);
            case FARMS -> List.of(FARM, BAKERY);
            case COMMON -> List.of(BAKERY, FOOD, HUNTER, BUILDING);
            case STATION -> List.of(TRAVEL, BAKERY, HUNTER, UTILITY);
            case POOR -> List.of(FOOD, UTILITY);
            case TOWN -> List.of(BAKERY, UTILITY, FOOD);
        };
    }

    /** O meio do bairro, em x e z, ou {@code null} se ele não existe na capital. */
    public Vec2 center(Site capital) {
        float cell = (capital.size() - 2 * INSIDE) / 4F;
        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 4; column++) {
                if (CAPITAL[row][column] == this) {
                    return new Vec2(capital.minX() + INSIDE + (column + 0.5F) * cell, capital.minZ() + INSIDE + (row + 0.5F) * cell);
                }
            }
        }
        return null;
    }

    /** O bairro do teatro, em Estelária, é o dos portais. */
    public Component displayName(Country country) {
        return this == THEATER && country == Country.ESTELARIA ? Component.translatable("district.minesla.portals") : displayName();
    }

    public Component displayName() {
        return Component.translatable("district.minesla." + name().toLowerCase(Locale.ROOT));
    }
}
