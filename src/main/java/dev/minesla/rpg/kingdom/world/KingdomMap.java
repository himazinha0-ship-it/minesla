package dev.minesla.rpg.kingdom.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * Onde cada coisa dos reinos fica em uma dimensão. Tudo sai da semente, então nada precisa ser salvo e a ordem em que o
 * mundo é explorado não muda o resultado. Cada instância fica presa ao gerador de biomas da dimensão dela: o mundo normal tem os quatro
 * países, e o Nether e o End, uma capital cada um.
 */
public final class KingdomMap {
    /** O gerador de biomas do jogo guarda o mapa por esta interface, posta por um mixin. */
    public interface Holds {
        KingdomMap minesla$map();

        void minesla$setMap(KingdomMap map);
    }

    public static final int CAPITAL_DISTANCE = 5000;
    /** Em volta das capitais do Nether e do End, até onde nada mais nasce: fortalezas, bastiões, dungeons e criaturas. */
    private static final int LONE_MARGIN = Site.MARGIN + 104;
    private static final int CAPITAL_WANDER = 1000;
    private static final int TOWNS = 5;
    private static final int PATCH = 850;
    /** Parte das manchas que fica com biomas do próprio jogo, dos que combinam com o clima do país. */
    private static final double VANILLA_SHARE = 0.15;

    private static List<ResourceKey<Biome>> vanilla(Country country) {
        return switch (country) {
            case NEVARIA -> List.of(Biomes.SNOWY_TAIGA, Biomes.SNOWY_PLAINS, Biomes.TAIGA, Biomes.GROVE);
            case TROVALIA -> List.of(Biomes.PLAINS, Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.CHERRY_GROVE, Biomes.WINDSWEPT_HILLS);
            case SOLARIA -> List.of(Biomes.SAVANNA, Biomes.DESERT, Biomes.JUNGLE, Biomes.BADLANDS, Biomes.SPARSE_JUNGLE);
            case CINDARIA, ESTELARIA -> List.of();
            case UMBRALIA -> List.of(Biomes.DARK_FOREST, Biomes.SWAMP, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.MANGROVE_SWAMP, Biomes.FLOWER_FOREST);
        };
    }

    /** O bioma dos reinos que fica nas montanhas altas daquele país. */
    private static KingdomBiome mountain(Country country) {
        return switch (country) {
            case NEVARIA -> KingdomBiome.NEVARIA_FROZEN_PEAKS;
            case TROVALIA -> KingdomBiome.TROVALIA_STORM_CLIFFS;
            case SOLARIA -> KingdomBiome.SOLARIA_GOLDEN_CANYON;
            case UMBRALIA -> KingdomBiome.UMBRALIA_WILLOW_HILLS;
            default -> throw new IllegalArgumentException(country.id());
        };
    }

    private final long seed;
    private final Holder<Biome>[] biomes;
    private final Holder<Biome>[][] vanilla;
    /** A única capital do Nether ou do End; {@code null} no mundo normal. */
    private final Site lone;
    private final List<Site> sites = new ArrayList<>();
    private final Map<Country, List<Site>> byCountry = new EnumMap<>(Country.class);
    private final List<Outpost> outposts;
    private final List<Route> routes;
    /** As duas estradas de cada posto. */
    private final Map<Integer, Road> borderRoads = new HashMap<>();
    private final Map<Country, List<Road>> roads = new EnumMap<>(Country.class);
    /** Onde os portais de Estelária chegam nas ilhas de fora. */
    private final Map<Direction, BlockPos> landings = new ConcurrentHashMap<>();
    /** Lugares de missão já escolhidos, para reabrir o balcão não medir o terreno de novo. */
    private final Map<String, BlockPos> spots = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    private KingdomMap(MinecraftServer server, long seed, HolderGetter<Biome> lookup, Climate.Sampler sampler) {
        this.seed = Hash.mix(seed, 0x4D696E65L, 0x736C61L);
        biomes = new Holder[KingdomBiome.values().length];
        for (KingdomBiome biome : KingdomBiome.values()) {
            biomes[biome.ordinal()] = biome.country().isLand() ? lookup.getOrThrow(biome.key) : null;
        }
        lone = null;
        vanilla = new Holder[Country.LANDS.size()][];
        for (Country country : Country.LANDS) {
            vanilla[country.ordinal()] = vanilla(country).stream().map(lookup::getOrThrow).toArray(Holder[]::new);
        }
        // Um país não depende do outro, então as quatro contas rodam juntas enquanto o mundo abre.
        List<List<Site>> found = Country.LANDS.parallelStream().map(country -> findSites(sampler, country)).toList()
                .stream().map(cities -> Layouts.settle(server, cities)).toList();
        for (Country country : Country.LANDS) {
            byCountry.put(country, found.get(country.ordinal()));
            sites.addAll(found.get(country.ordinal()));
            roads.put(country, roadsOf(country));
        }
        outposts = java.util.stream.IntStream.range(0, Country.LANDS.size()).parallel().mapToObj(index -> outpost(sampler, index)).toList();
        for (Outpost post : outposts) {
            post.countries().forEach(country -> borderRoads.put(key(post, country), survey(sampler, post, country)));
        }
        routes = outposts.stream().map(post -> new Route(post, sites(post.first()).getFirst(), road(post, post.first()),
                sites(post.second()).getFirst(), road(post, post.second()))).toList();
    }

    /** Da capital até a beira do país e até cada cidade. */
    private List<Road> roadsOf(Country country) {
        List<Site> cities = byCountry.get(country);
        Site from = cities.getFirst();
        List<Road> found = new ArrayList<>();
        for (int i = 0; i < cities.size(); i++) {
            double endX = i == 0 ? country.worldX(Country.NEUTRAL_RADIUS, 0) : cities.get(i).x();
            double endZ = i == 0 ? country.worldZ(Country.NEUTRAL_RADIUS, 0) : cities.get(i).z();
            // Cada estrada faz as próprias curvas.
            found.add(new Road(seed + country.ordinal() * 1000L + i, from.x(), from.z(), endX, endZ));
        }
        return List.copyOf(found);
    }

    /** O lugar mais plano e seco da faixa neutra entre dois vizinhos, mais ou menos no meio das duas capitais. */
    private Outpost outpost(Climate.Sampler sampler, int index) {
        Country first = Country.LANDS.get(index);
        Country second = Country.LANDS.get((index + 1) % Country.LANDS.size());
        int signX = first.dirX + second.dirX;
        int signZ = first.dirZ + second.dirZ;
        int reach = Outpost.HALF + Outpost.MARGIN / 2;
        Outpost best = null;
        double bestScore = Double.MAX_VALUE;
        for (int away = 2000; away <= 3200; away += 40) {
            for (int side = -110; side <= 110; side += 55) {
                int x = signX * (away + side) & ~15;
                int z = signZ * (away - side) & ~15;
                double sum = 0;
                double squares = 0;
                int wet = 0;
                for (int i = -2; i <= 2; i++) {
                    for (int j = -2; j <= 2; j++) {
                        double height = height(sampler, x + i * reach / 2, z + j * reach / 2);
                        wet += height < 63 ? 1 : 0;
                        height = Math.max(height, 58);
                        sum += height;
                        squares += height * height;
                    }
                }
                double mean = sum / 25;
                double score = squares / 25 - mean * mean + wet * 12 + Math.max(0, mean - 95) * 6 + Math.abs(away - 2600) * 0.01;
                if (score < bestScore) {
                    bestScore = score;
                    best = new Outpost(index, x, Mth.clamp((int) Math.round(mean) + 1, 67, 120), z);
                }
            }
        }
        return best;
    }

    /** Os quatro postos de fronteira; nenhum fora do mundo normal. */
    public List<Outpost> outposts() {
        return outposts;
    }

    public static List<Outpost> outposts(ServerLevel level) {
        KingdomMap map = of(level);
        return map == null ? List.of() : map.outposts;
    }

    /** O caminho das caravanas que passa por aquele posto. */
    public Route route(Outpost post) {
        return routes.get(post.index());
    }

    /** As estradas dentro do país. */
    List<Road> roads(Country country) {
        return roads.get(country);
    }

    /** A estrada da capital daquele país até o portão dele no posto. */
    Road road(Outpost post, Country country) {
        return borderRoads.get(key(post, country));
    }

    private static int key(Outpost post, Country country) {
        return post.index() * 10 + country.ordinal();
    }

    private Road survey(Climate.Sampler sampler, Outpost post, Country country) {
        List<Site> cities = sites(country);
        BlockPos gate = post.doorstep(country);
        return new Road(Hash.mix(seed, 900 + post.index(), country.ordinal()), cities.getFirst().x(), cities.getFirst().z(), gate.getX() + 0.5, gate.getZ() + 0.5)
                .graded((x, z) -> {
                    if (post.distance(x, z) <= Outpost.MARGIN) {
                        return post.y();
                    }
                    for (Site site : cities) {
                        if (site.distance(x, z) <= Site.MARGIN) {
                            return site.y();
                        }
                    }
                    return height(sampler, x, z);
                });
    }

    /** O Nether e o End: uma capital só, sempre bem no centro. */
    @SuppressWarnings("unchecked")
    private KingdomMap(MinecraftServer server, long seed, HolderGetter<Biome> lookup, Country country, int y) {
        this.seed = Hash.mix(seed, 0x4D696E65L, 0x736C61L + country.ordinal());
        KingdomBiome city = KingdomBiome.city(country);
        biomes = new Holder[KingdomBiome.values().length];
        biomes[city.ordinal()] = lookup.getOrThrow(city.key);
        vanilla = new Holder[0][];
        outposts = List.of();
        routes = List.of();
        lone = Layouts.settle(server, List.of(new Site(country, 0, 0, y, 0, Hash.mix(this.seed, 20, country.ordinal())))).getFirst();
        sites.add(lone);
        byCountry.put(country, List.of(lone));
    }

    /** Liga cada mapa à dimensão dele, antes de qualquer pedaço ser gerado. Mundos planos e de outros geradores ficam sem reinos. */
    public static void install(MinecraftServer server) {
        Registry<LevelStem> stems = server.registryAccess().registryOrThrow(Registries.LEVEL_STEM);
        LevelStem overworld = stems.get(LevelStem.OVERWORLD);
        if (overworld != null && overworld.generator() instanceof NoiseBasedChunkGenerator generator
                && generator.getBiomeSource() instanceof Holds holder) {
            long seed = server.getWorldData().worldGenOptions().seed();
            RandomState noises = RandomState.create(generator.generatorSettings().value(),
                    server.registryAccess().lookupOrThrow(Registries.NOISE), seed);
            holder.minesla$setMap(new KingdomMap(server, seed, server.registryAccess().lookupOrThrow(Registries.BIOME), noises.sampler()));
        } else {
            return;
        }
        lone(server, stems.get(LevelStem.NETHER), Country.CINDARIA, Cavern.CITY_Y);
        lone(server, stems.get(LevelStem.END), Country.ESTELARIA, Isles.CITY_Y);
    }

    private static void lone(MinecraftServer server, LevelStem stem, Country country, int y) {
        if (stem != null && stem.generator().getBiomeSource() instanceof Holds holder && OldDimensions.settle(server, country)) {
            long seed = server.getWorldData().worldGenOptions().seed();
            holder.minesla$setMap(new KingdomMap(server, seed, server.registryAccess().lookupOrThrow(Registries.BIOME), country, y));
        }
    }

    /** O mapa daquele mundo, ou {@code null} se ele não tem reinos. */
    public static KingdomMap of(ServerLevel level) {
        return level.getChunkSource().getGenerator().getBiomeSource() instanceof Holds holder ? holder.minesla$map() : null;
    }

    public static List<Site> sites(ServerLevel level) {
        KingdomMap map = of(level);
        return map == null ? List.of() : map.sites();
    }

    /** As cidades de todas as dimensões, com as do mundo normal primeiro. */
    public static List<Site> everywhere(MinecraftServer server) {
        List<Site> all = new ArrayList<>();
        for (ResourceKey<Level> dimension : List.of(Level.OVERWORLD, Level.NETHER, Level.END)) {
            ServerLevel level = server.getLevel(dimension);
            if (level != null) {
                all.addAll(sites(level));
            }
        }
        return all;
    }

    /** A capital do Nether ou do End, ou {@code null} se aquele mundo não a tem. */
    public static Site lone(ServerLevel level) {
        KingdomMap map = of(level);
        return map == null ? null : map.lone;
    }

    public Site lone() {
        return lone;
    }

    public List<Holder<Biome>> added() {
        return Arrays.stream(biomes).filter(Objects::nonNull).toList();
    }

    /** O chão do pouso daquele lado do End. */
    public BlockPos landing(ServerLevel level, Direction side) {
        return landings.computeIfAbsent(side, key -> Isles.find(level, key));
    }

    public long seed() {
        return seed;
    }

    /** O bioma dos reinos naquele ponto, ou {@code original} onde nada muda: fora dos países, no mar, nos rios e nas cavernas. */
    public Holder<Biome> biome(int quartX, int quartZ, Holder<Biome> original) {
        int x = QuartPos.toBlock(quartX) + 2;
        int z = QuartPos.toBlock(quartZ) + 2;
        if (lone != null) {
            boolean ours = lone.distance(x, z) < LONE_MARGIN || lone.country() == Country.ESTELARIA && Isles.isEntrance(x, z);
            return ours ? biomes[KingdomBiome.city(lone.country()).ordinal()] : original;
        }
        Country country = Country.at(x, z);
        if (country == null) {
            // Em volta de um posto, cada metade tem o clima do seu país e, como nas cidades, nenhuma árvore.
            for (Outpost post : outposts) {
                if (post.distance(x, z) < Outpost.MARGIN + 12) {
                    return biomes[KingdomBiome.city(post.sideOf(x, z)).ordinal()];
                }
            }
            return original;
        }
        for (Site site : byCountry.get(country)) {
            if (site.distance(x, z) < Site.MARGIN + 24) {
                return biomes[KingdomBiome.city(country).ordinal()];
            }
        }
        if (original.is(Biomes.DRIPSTONE_CAVES) || original.is(Biomes.LUSH_CAVES) || original.is(Biomes.DEEP_DARK)) {
            return original;
        }
        if (original.is(BiomeTags.IS_OCEAN)) {
            return original;
        }
        if (original.is(BiomeTags.IS_BEACH) && country == Country.SOLARIA) {
            return biomes[KingdomBiome.SOLARIA_PALM_COAST.ordinal()];
        }
        if (original.is(BiomeTags.IS_RIVER) || original.is(BiomeTags.IS_BEACH)) {
            return original;
        }
        if (original.is(BiomeTags.IS_MOUNTAIN) && !original.is(Biomes.MEADOW) && !original.is(Biomes.CHERRY_GROVE)
                && !original.is(Biomes.WINDSWEPT_HILLS) && !original.is(Biomes.WINDSWEPT_FOREST)) {
            return biomes[mountain(country).ordinal()];
        }
        return patch(country, x, z);
    }

    /** Manchas irregulares. Vizinhas nunca repetem o bioma, e os oito aparecem em qualquer sequência de oito manchas. */
    private Holder<Biome> patch(Country country, int x, int z) {
        double warpX = x + (Hash.smooth(seed + 1, x, z, 180) - 0.5) * 260 + (Hash.smooth(seed + 2, x, z, 40) - 0.5) * 50;
        double warpZ = z + (Hash.smooth(seed + 3, x, z, 180) - 0.5) * 260 + (Hash.smooth(seed + 4, x, z, 40) - 0.5) * 50;
        long cellX = (long) Math.floor(warpX / PATCH);
        long cellZ = (long) Math.floor(warpZ / PATCH);
        double nearest = Double.MAX_VALUE;
        long bestX = 0;
        long bestZ = 0;
        for (long i = cellX - 1; i <= cellX + 1; i++) {
            for (long j = cellZ - 1; j <= cellZ + 1; j++) {
                double dx = (i + 0.2 + 0.6 * Hash.unit(seed + 5, i, j)) * PATCH - warpX;
                double dz = (j + 0.2 + 0.6 * Hash.unit(seed + 6, i, j)) * PATCH - warpZ;
                if (dx * dx + dz * dz < nearest) {
                    nearest = dx * dx + dz * dz;
                    bestX = i;
                    bestZ = j;
                }
            }
        }
        double roll = Hash.unit(seed + 7, bestX, bestZ);
        if (roll < VANILLA_SHARE) {
            Holder<Biome>[] options = vanilla[country.ordinal()];
            return options[(int) (roll / VANILLA_SHARE * options.length)];
        }
        int index = (int) Math.floorMod(bestX + 3 * bestZ + (seed & 7), KingdomBiome.PATCHES);
        return biomes[KingdomBiome.patch(country, index).ordinal()];
    }

    /** As cidades, país por país: a capital primeiro, depois as cinco menores. */
    public List<Site> sites() {
        return Collections.unmodifiableList(sites);
    }

    public List<Site> sites(Country country) {
        return byCountry.get(country);
    }

    private List<Site> findSites(Climate.Sampler sampler, Country country) {
        List<Site> found = new ArrayList<>();
        found.add(best(sampler, country, 0, country.worldX(CAPITAL_DISTANCE, 0), country.worldZ(CAPITAL_DISTANCE, 0), CAPITAL_WANDER, 125, found));
        Site capital = found.getFirst();
        int salt = country.ordinal() * 100;
        double turn = Hash.unit(seed, salt + 11, 0) * Math.PI * 2;
        for (int i = 1; i <= TOWNS; i++) {
            double angle = turn + Math.PI * 2 * i / TOWNS;
            double reach = 2000 + 1400 * Hash.unit(seed, salt + 12, i);
            double x = capital.x() + Math.cos(angle) * reach;
            double z = capital.z() + Math.sin(angle) * reach;
            // As que cairiam fora do país ou perto demais do centro vão para dentro dele.
            double forward = Math.max(country.forward(x, z), 2100);
            double side = Mth.clamp(country.side(x, z), 1200 - forward, forward - 1200);
            found.add(best(sampler, country, i, country.worldX(forward, side), country.worldZ(forward, side), 450, 75, found));
        }
        return List.copyOf(found);
    }

    /** Procura em volta do ponto o quadrado mais plano, seco e longe das outras cidades. */
    private Site best(Climate.Sampler sampler, Country country, int index, double nearX, double nearZ, int wander, int step, List<Site> others) {
        int size = index == 0 ? Site.CAPITAL_SIZE : Site.TOWN_SIZE;
        double bestScore = Double.MAX_VALUE;
        Site best = null;
        for (int dx = -wander; dx <= wander; dx += step) {
            for (int dz = -wander; dz <= wander; dz += step) {
                int x = Mth.floor(nearX) + dx & ~15;
                int z = Mth.floor(nearZ) + dz & ~15;
                if (!country.contains(x - size, z + size) || !country.contains(x + size, z + size)
                        || !country.contains(x - size, z - size) || !country.contains(x + size, z - size)) {
                    continue;
                }
                double score = 0;
                for (Site other : others) {
                    double gap = Math.hypot(x - other.x(), z - other.z());
                    score += Math.max(0, 1500 - gap) * 4;
                }
                score += Math.hypot(dx, dz) * 0.02;
                if (score >= bestScore) {
                    continue;
                }
                double sum = 0;
                double squares = 0;
                int count = 0;
                int wet = 0;
                // O que já foi medido só pode piorar a nota, então um lugar ruim é largado no meio da conta.
                for (int i = -4; i <= 4 && score + (squares - sum * sum / Math.max(count, 1)) / 81 + wet * 12 < bestScore + 0.01; i++) {
                    for (int j = -4; j <= 4; j++) {
                        double height = height(sampler, x + i * size / 8, z + j * size / 8);
                        if (height < 63) {
                            wet++;
                        }
                        height = Math.max(height, 58);
                        sum += height;
                        squares += height * height;
                        count++;
                    }
                }
                if (count < 81) {
                    continue;
                }
                double mean = sum / count;
                score += (squares / count - mean * mean) + wet * 12 + Math.max(0, mean - 95) * 6;
                if (score < bestScore) {
                    bestScore = score;
                    best = new Site(country, index, x, Mth.clamp((int) Math.round(mean) + 1, 67, 120), z,
                            Hash.mix(seed, 20 + index + country.ordinal() * 100, index));
                }
            }
        }
        if (best == null) {
            throw new IllegalStateException("Nenhum lugar para a cidade " + index);
        }
        return best;
    }

    /** Um ponto seco, plano e fora de qualquer cidade, a uns {@code reach} blocos do centro de {@code site}. */
    public BlockPos wild(ServerLevel level, Site site, int reach, RandomSource random) {
        long pick = random.nextLong();
        return spots.computeIfAbsent(site.key() + "/" + reach + "/" + pick, key -> search(level, site, reach, RandomSource.create(pick)));
    }

    /** Um ponto seco e longe das cidades em qualquer canto do país. Só consulta o clima, então é barato. */
    public BlockPos open(ServerLevel level, Country country, RandomSource random) {
        Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
        List<Site> cities = byCountry.get(country);
        for (int i = 0; i < 40; i++) {
            Site near = cities.get(random.nextInt(cities.size()));
            double angle = random.nextDouble() * Math.PI * 2;
            double away = near.size() / 2.0 + 250 + random.nextInt(900);
            int x = near.x() + (int) (Math.cos(angle) * away);
            int z = near.z() + (int) (Math.sin(angle) * away);
            if (country.contains(x, z) && height(sampler, x, z) > 65 && cities.stream().allMatch(other -> other.distance(x, z) > Site.MARGIN + 60)) {
                return new BlockPos(x, 0, z);
            }
        }
        return cities.getFirst().center().offset(cities.getFirst().size() / 2 + 200, 0, 0);
    }

    private BlockPos search(ServerLevel level, Site site, int reach, RandomSource random) {
        Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
        BlockPos best = site.center();
        double bestScore = Double.MAX_VALUE;
        int measured = 0;
        for (int i = 0; i < 90 && measured < 16 && bestScore > 2; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double away = reach * (0.9 + random.nextDouble() * 0.6);
            int x = site.x() + (int) (Math.cos(angle) * away);
            int z = site.z() + (int) (Math.sin(angle) * away);
            boolean clear = sites.stream().allMatch(other -> other.distance(x, z) > Site.MARGIN + 30);
            if (clear && Country.at(x, z) == site.country() && height(sampler, x, z) > 64) {
                measured++;
                double score = roughness(level, x, z);
                if (score < bestScore) {
                    bestScore = score;
                    best = new BlockPos(x, 0, z);
                }
            }
        }
        return best;
    }

    /** Quanto o terreno sobe e desce em volta do ponto, em blocos. Água pesa muito. Mede sem gerar o pedaço. */
    private static double roughness(ServerLevel level, int x, int z) {
        var generator = level.getChunkSource().getGenerator();
        var noise = level.getChunkSource().randomState();
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        int wet = 0;
        for (int[] at : new int[][] {{0, 0}, {9, 0}, {-9, 0}, {0, 9}, {0, -9}}) {
            int ground = generator.getBaseHeight(x + at[0], z + at[1], Heightmap.Types.OCEAN_FLOOR_WG, level, noise);
            wet += ground < level.getSeaLevel() ? 1 : 0;
            low = Math.min(low, ground);
            high = Math.max(high, ground);
        }
        return high - low + wet * 40;
    }

    /** Altura aproximada do chão, tirada do clima e sem gerar terreno: a profundidade cai 1 a cada 128 blocos. */
    static double height(Climate.Sampler sampler, int x, int z) {
        // Só a profundidade: medir o clima inteiro custaria várias vezes mais. O arredondamento é o mesmo que o jogo faz.
        double depth = sampler.depth().compute(new DensityFunction.SinglePointContext(x >> 2 << 2, 64, z >> 2 << 2));
        return 64 + 128 * Climate.unquantizeCoord(Climate.quantizeCoord((float) depth));
    }
}
