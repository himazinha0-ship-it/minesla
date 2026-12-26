package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.Minesla;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/** Os biomas de Nevária, na ordem em que as manchas se alternam pelo país. A cidade tem um bioma só dela, sem árvores. */
public enum NevariaBiome {
    BOREAL_GROVE, CRYSTAL_TUNDRA, HOT_SPRINGS_VALE, BLUE_TAIGA, FROZEN_PEAKS, FROST_FIELD, FROZEN_MARSH, ANCESTRAL_FOREST, CITY;

    static final int PATCHES = 8;
    public final ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, Minesla.id("nevaria_" + name().toLowerCase(Locale.ROOT)));
}
