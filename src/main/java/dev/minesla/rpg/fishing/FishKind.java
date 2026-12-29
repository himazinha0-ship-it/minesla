package dev.minesla.rpg.fishing;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.world.Country;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** Os peixes dos reinos, quatro em cada, do comum ao lendário. Desenhos, textos e receitas em {@code tools/pesca.py}. */
public enum FishKind {
    FROST_SMELT(Country.NEVARIA, FishRarity.COMMON),
    AURORA_TROUT(Country.NEVARIA, FishRarity.UNCOMMON),
    CRYSTAL_PIKE(Country.NEVARIA, FishRarity.RARE),
    WINTER_STURGEON(Country.NEVARIA, FishRarity.LEGENDARY),
    COPPER_CARP(Country.TROVALIA, FishRarity.COMMON),
    GALE_PERCH(Country.TROVALIA, FishRarity.UNCOMMON),
    THUNDER_EEL(Country.TROVALIA, FishRarity.RARE),
    STORM_MARLIN(Country.TROVALIA, FishRarity.LEGENDARY),
    DUNE_TILAPIA(Country.SOLARIA, FishRarity.COMMON),
    GOLDEN_DORADO(Country.SOLARIA, FishRarity.UNCOMMON),
    MIRAGE_RAY(Country.SOLARIA, FishRarity.RARE),
    SUN_AROWANA(Country.SOLARIA, FishRarity.LEGENDARY),
    MURK_CATFISH(Country.UMBRALIA, FishRarity.COMMON),
    GHOST_KOI(Country.UMBRALIA, FishRarity.UNCOMMON),
    DREAM_ANGLER(Country.UMBRALIA, FishRarity.RARE),
    MIDNIGHT_OARFISH(Country.UMBRALIA, FishRarity.LEGENDARY),
    EMBER_SARDINE(Country.CINDARIA, FishRarity.COMMON),
    MAGMA_PUFFER(Country.CINDARIA, FishRarity.UNCOMMON),
    OBSIDIAN_GROUPER(Country.CINDARIA, FishRarity.RARE),
    PHOENIX_SALMON(Country.CINDARIA, FishRarity.LEGENDARY),
    STAR_MINNOW(Country.ESTELARIA, FishRarity.COMMON),
    COMET_TETRA(Country.ESTELARIA, FishRarity.UNCOMMON),
    NEBULA_MOONFISH(Country.ESTELARIA, FishRarity.RARE),
    CONSTELLATION_KOI(Country.ESTELARIA, FishRarity.LEGENDARY);

    public final Country country;
    public final FishRarity rarity;

    FishKind(Country country, FishRarity rarity) {
        this.country = country;
        this.rarity = rarity;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Item item() {
        return BuiltInRegistries.ITEM.get(Minesla.id(id()));
    }

    public static List<FishKind> of(Country country) {
        return Arrays.stream(values()).filter(kind -> kind.country == country).toList();
    }
}
