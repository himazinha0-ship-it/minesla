package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.Minesla;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/**
 * Os biomas dos quatro países, com o país no começo do nome. A ordem é a que as manchas seguem pelo terreno. Cada país tem ainda um
 * bioma para as cidades, sem árvores. Cindária e Estelária, no fim, só têm esse.
 */
public enum KingdomBiome {
    NEVARIA_BOREAL_GROVE, NEVARIA_CRYSTAL_TUNDRA, NEVARIA_HOT_SPRINGS_VALE, NEVARIA_BLUE_TAIGA, NEVARIA_FROZEN_PEAKS, NEVARIA_FROST_FIELD,
    NEVARIA_FROZEN_MARSH, NEVARIA_ANCESTRAL_FOREST, NEVARIA_CITY,
    TROVALIA_THUNDER_FIELDS, TROVALIA_SILVER_PLATEAU, TROVALIA_WIND_HILLS, TROVALIA_COPPER_WOODS, TROVALIA_RAIN_VALE, TROVALIA_STORM_CLIFFS,
    TROVALIA_HIGH_PRAIRIE, TROVALIA_LIGHTNING_GROVE, TROVALIA_CITY,
    SOLARIA_EMBER_SAVANNA, SOLARIA_RED_DUNES, SOLARIA_OASIS, SOLARIA_GOLDEN_CANYON, SOLARIA_WHEAT_FIELDS, SOLARIA_RUBY_WOODS,
    SOLARIA_GLASS_DESERT, SOLARIA_PALM_COAST, SOLARIA_CITY,
    UMBRALIA_VIOLET_WOODS, UMBRALIA_MIST_SWAMP, UMBRALIA_MUSHROOM_GROVE, UMBRALIA_WHISPERING_FOREST, UMBRALIA_LANTERN_VALE,
    UMBRALIA_BLACK_MARSH, UMBRALIA_WILLOW_HILLS, UMBRALIA_NIGHT_GARDEN, UMBRALIA_CITY,
    CINDARIA_CITY, ESTELARIA_CITY;

    /** Biomas de terreno de cada país, sem contar o das cidades. */
    static final int PATCHES = 8;
    private static final Map<ResourceKey<Biome>, KingdomBiome> BY_KEY = new HashMap<>();

    static {
        Arrays.stream(values()).forEach(biome -> BY_KEY.put(biome.key, biome));
    }

    public final ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, Minesla.id(name().toLowerCase(Locale.ROOT)));

    public Country country() {
        int lands = Country.LANDS.size();
        int row = ordinal() / (PATCHES + 1);
        return Country.values()[row < lands ? row : ordinal() - lands * PATCHES];
    }

    public boolean isCity() {
        return this == city(country());
    }

    static KingdomBiome patch(Country country, int index) {
        return values()[country.ordinal() * (PATCHES + 1) + index];
    }

    static KingdomBiome city(Country country) {
        return country.isLand() ? patch(country, PATCHES) : values()[Country.LANDS.size() * PATCHES + country.ordinal()];
    }

    /** O bioma dos reinos, ou {@code null} se for um do próprio jogo. */
    public static KingdomBiome of(Holder<Biome> biome) {
        return biome.unwrapKey().map(BY_KEY::get).orElse(null);
    }
}
