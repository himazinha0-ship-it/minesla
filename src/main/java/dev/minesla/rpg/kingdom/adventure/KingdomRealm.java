package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.dungeon.DungeonStructure;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** O mundo de verdade, consultado pela semente. */
final class KingdomRealm implements Realm {
    /** Uma dungeon que pode aparecer no mundo normal. */
    private record Den(DungeonTheme theme, DungeonStructure structure, RandomSpreadStructurePlacement placement) {}

    private final ServerLevel level;
    private final BiomeSource biomes;
    private final Climate.Sampler sampler;
    private final List<Den> dens = new ArrayList<>();

    KingdomRealm(ServerLevel level) {
        this.level = level;
        biomes = level.getChunkSource().getGenerator().getBiomeSource();
        sampler = level.getChunkSource().randomState().sampler();
        for (Holder<StructureSet> set : level.getChunkSource().getGeneratorState().possibleStructureSets()) {
            if (set.value().placement() instanceof RandomSpreadStructurePlacement placement) {
                set.value().structures().forEach(entry -> {
                    if (entry.structure().value() instanceof DungeonStructure dungeon && dungeon.theme().isDungeon()) {
                        dens.add(new Den(dungeon.theme(), dungeon, placement));
                    }
                });
            }
        }
    }

    private Holder<Biome> biome(double x, int y, double z) {
        return biomes.getNoiseBiome(QuartPos.fromBlock((int) x), QuartPos.fromBlock(y), QuartPos.fromBlock((int) z), sampler);
    }

    @Override
    public boolean isSea(double x, double z) {
        return biome(x, 64, z).is(BiomeTags.IS_OCEAN);
    }

    private Site nearest(double x, double z) {
        return KingdomMap.sites(level).stream().min(Comparator.comparingDouble(site -> Math.hypot(site.x() - x, site.z() - z))).orElseThrow();
    }

    /** O centro da cidade: quem aparece por perto é levado para a frente do prédio certo. */
    @Override
    public Place guild(double x, double z) {
        Site site = nearest(x, z);
        return Place.of(site.center(), "city.minesla." + site.key().replace(':', '.'));
    }

    @Override
    public Place inn(double x, double z) {
        return guild(x, z);
    }

    @Override
    public Place dungeon(double x, double z, RandomSource random) {
        if (dens.isEmpty()) {
            return null;
        }
        Den den = dens.get(random.nextInt(dens.size()));
        return near(den, x, z, random.nextInt(3));
    }

    /** A dungeon daquele tema mais próxima, ou {@code null}. */
    Place dungeon(DungeonTheme theme, double x, double z) {
        return dens.stream().filter(den -> den.theme == theme).findFirst().map(den -> near(den, x, z, 0)).orElse(null);
    }

    private Place near(Den den, double x, double z, int skip) {
        int spacing = den.placement.spacing();
        ChunkPos here = new ChunkPos(BlockPos.containing(x, 0, z));
        List<Place> found = new ArrayList<>();
        for (int i = -4; i <= 4; i++) {
            for (int j = -4; j <= 4; j++) {
                ChunkPos chunk = den.placement.getPotentialStructureChunk(level.getChunkSource().getGeneratorState().getLevelSeed(),
                        here.x + i * spacing, here.z + j * spacing);
                int blockX = chunk.getMiddleBlockX();
                int blockZ = chunk.getMiddleBlockZ();
                if (den.structure.biomes().contains(biome(blockX, 64, blockZ))) {
                    found.add(new Place(blockX, blockZ, "dungeon.minesla." + den.theme.getSerializedName()));
                }
            }
        }
        found.sort(Comparator.comparingDouble(place -> Math.hypot(place.x() - x, place.z() - z)));
        return found.isEmpty() ? null : found.get(Math.min(skip, found.size() - 1));
    }

    @Override
    public Place wild(Country country, RandomSource random) {
        return Place.of(KingdomMap.of(level).open(level, country, random), "wild.minesla." + country.id());
    }
}
