package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.kingdom.city.CityBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** O último passo da geração de um pedaço dentro de um país: o chão de cada bioma, as estradas e as cidades. */
public final class KingdomTerrain {
    /** O que cada país faz com o próprio chão. */
    interface Land {
        /** Uma coluna a céu aberto, com chão firme em cima. */
        void column(Spot spot, KingdomBiome biome);

        /** Um enfeite maior, sorteado uma vez por chunk. Não pode passar da beira dele. */
        void feature(Spot spot, RandomSource random, KingdomBiome biome);
    }

    private KingdomTerrain() {}

    public static void decorate(WorldGenLevel level, ChunkAccess chunk, KingdomMap map) {
        if (map.lone() != null) {
            if (map.lone().country() == Country.CINDARIA) {
                Cavern.build(chunk, map);
            } else {
                Isles.build(level, chunk, map);
            }
            CityBuilder.build(chunk, map.sites());
            return;
        }
        ChunkPos pos = chunk.getPos();
        Country country = Country.at(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
        if (country == null) {
            for (Outpost post : map.outposts()) {
                OutpostBuilder.build(chunk, post, null);
            }
            Roads.buildToPosts(chunk, map);
            return;
        }
        int city = Integer.MAX_VALUE;
        for (Site site : map.sites(country)) {
            city = Math.min(city, site.distance(pos.getMiddleBlockX(), pos.getMiddleBlockZ()));
        }
        if (city > Site.MARGIN + 16) {
            ground(level, chunk, map.seed(), switch (country) {
                case NEVARIA -> new NevariaTerrain();
                case TROVALIA -> new TrovaliaTerrain();
                case SOLARIA -> new SolariaTerrain();
                case UMBRALIA -> new UmbraliaTerrain();
                default -> throw new IllegalStateException(country.id());
            });
        }
        Roads.build(chunk, map, country);
        Roads.buildToPosts(chunk, map);
        if (city < Site.MARGIN + 40) {
            CityBuilder.build(chunk, map.sites(country));
        }
    }

    private static void ground(WorldGenLevel level, ChunkAccess chunk, long seed, Land land) {
        ChunkPos pos = chunk.getPos();
        Spot spot = new Spot(level, chunk, seed);
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                spot.move(x, z);
                KingdomBiome biome = spot.open() ? KingdomBiome.of(level.getBiome(spot.at(0))) : null;
                if (biome != null) {
                    land.column(spot, biome);
                }
            }
        }
        spot.move(pos.getMinBlockX() + 7, pos.getMinBlockZ() + 7);
        KingdomBiome biome = KingdomBiome.of(level.getBiome(spot.at(0)));
        if (biome != null && spot.open()) {
            land.feature(spot, RandomSource.create(Hash.mix(seed + 40, pos.x, pos.z)), biome);
        }
    }

    /** Uma coluna do chunk, com o chão e os ruídos daquele ponto. */
    static final class Spot {
        private final WorldGenLevel level;
        final ChunkAccess chunk;
        final long seed;
        /** O chão como era antes dos enfeites. */
        private final int[] heights = new int[256];
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int x;
        int y;
        int z;
        BlockState top;
        /** Manchas de uns 14 blocos, de 0 a 1. */
        double patch;
        /** Um número solto por coluna, de 0 a 1. */
        double grain;

        private Spot(WorldGenLevel level, ChunkAccess chunk, long seed) {
            this.level = level;
            this.chunk = chunk;
            this.seed = seed;
            for (int i = 0; i < 256; i++) {
                heights[i] = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, i >> 4, i & 15);
            }
        }

        /** Se nenhum vizinho é mais baixo. No chunk ao lado, que talvez já tenha as poças dele, um bloco a menos não conta. */
        private boolean level() {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int nextX = x + side.getStepX();
                int nextZ = z + side.getStepZ();
                boolean here = nextX >> 4 == chunk.getPos().x && nextZ >> 4 == chunk.getPos().z;
                if (here ? heights[(nextX & 15) << 4 | nextZ & 15] < y : level.getHeight(Heightmap.Types.OCEAN_FLOOR, nextX, nextZ) < y) {
                    return false;
                }
            }
            return true;
        }

        private void move(int x, int z) {
            this.x = x;
            this.z = z;
            y = floor(x, z);
            top = chunk.getBlockState(at(0));
            patch = Hash.smooth(seed + 30, x, z, 14);
            grain = Hash.unit(seed + 31, x, z);
        }

        BlockPos.MutableBlockPos at(int dy) {
            return cursor.set(x, y + dy, z);
        }

        BlockState above() {
            return chunk.getBlockState(at(1));
        }

        /** Chão de verdade com só ar, neve ou plantas em cima. */
        private boolean open() {
            BlockState above = above();
            return (above.isAir() || above.getFluidState().isEmpty() && !above.blocksMotion())
                    && !top.is(BlockTags.LEAVES) && !top.is(BlockTags.LOGS)
                    && !(top.getBlock() instanceof LiquidBlock);
        }

        boolean grass() {
            return top.is(Blocks.GRASS_BLOCK);
        }

        /** Troca o bloco a {@code dy} do chão. */
        void put(int dy, Block block) {
            put(dy, block.defaultBlockState());
        }

        void put(int dy, BlockState state) {
            chunk.setBlockState(at(dy), state, false);
        }

        /** Troca o chão até {@code depth} blocos de fundo e tira a planta que ficaria sem apoio. */
        void soil(int depth, Block surface, Block under) {
            clear();
            put(0, surface);
            for (int i = 1; i < depth; i++) {
                put(-i, under);
            }
        }

        /** Tira a planta de cima, inclusive as de dois blocos. */
        void clear() {
            for (int i = 1; i <= 2; i++) {
                BlockState here = chunk.getBlockState(at(i));
                if (!here.isAir() && !here.blocksMotion()) {
                    put(i, Blocks.AIR);
                }
            }
        }

        /** Uma poça rasa no lugar do chão. Em ladeira não faz nada, porque a água escorreria. */
        boolean pool(Block bottom) {
            if (!level()) {
                return false;
            }
            clear();
            put(0, Blocks.WATER);
            put(-1, bottom);
            put(-2, bottom);
            return true;
        }

        /** Qualquer bloco do mesmo chunk; fora dele não faz nada. */
        void set(int blockX, int blockY, int blockZ, BlockState state) {
            if (blockX >> 4 == chunk.getPos().x && blockZ >> 4 == chunk.getPos().z) {
                chunk.setBlockState(new BlockPos(blockX, blockY, blockZ), state, false);
            }
        }

        void set(int blockX, int blockY, int blockZ, Block block) {
            set(blockX, blockY, blockZ, block.defaultBlockState());
        }

        int floor(int blockX, int blockZ) {
            return chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, blockX & 15, blockZ & 15);
        }

        /** Quanto o chão varia em volta, até {@code radius} blocos, sem sair do chunk. */
        int slope(int radius) {
            int low = y;
            int high = y;
            for (int dx = -radius; dx <= radius; dx += radius) {
                for (int dz = -radius; dz <= radius; dz += radius) {
                    int here = floor(x + dx, z + dz);
                    low = Math.min(low, here);
                    high = Math.max(high, here);
                }
            }
            return high - low;
        }

        /** Um pilar inclinado que afina para cima. */
        void spike(RandomSource random, int length, double lean, Block... blocks) {
            double leanX = (random.nextDouble() - 0.5) * lean;
            double leanZ = (random.nextDouble() - 0.5) * lean;
            Block block = blocks[random.nextInt(blocks.length)];
            for (int j = -1; j < length; j++) {
                int cx = x + (int) Math.round(leanX * j);
                int cz = z + (int) Math.round(leanZ * j);
                set(cx, y + j, cz, block);
                if (j < length * 0.6) {
                    set(cx + 1, y + j, cz, block);
                    set(cx, y + j, cz + 1, block);
                }
            }
        }

        /** Um lago redondo com beira de {@code rim}. Não aparece em ladeira. */
        boolean pond(RandomSource random, int radius, Block rim, Block bottom) {
            if (slope(radius) > 2) {
                return false;
            }
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double distance = Math.hypot(dx, dz) + random.nextDouble() * 0.8;
                    if (distance > radius) {
                        continue;
                    }
                    for (int dy = 1; dy <= 4; dy++) {
                        set(x + dx, y + dy, z + dz, Blocks.AIR);
                    }
                    boolean edge = distance > radius - 1.3;
                    set(x + dx, y - 2, z + dz, bottom);
                    set(x + dx, y - 1, z + dz, edge ? rim : distance < radius * 0.6 ? Blocks.WATER : bottom);
                    set(x + dx, y, z + dz, edge ? rim : Blocks.WATER);
                }
            }
            return true;
        }

        /** Uma pedra arredondada, meio enterrada. */
        void boulder(RandomSource random, int radius, Block... blocks) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -1; dy <= radius; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.sqrt(dx * dx + dy * dy * 1.6 + dz * dz) + random.nextDouble() * 0.7 <= radius) {
                            set(x + dx, y + dy, z + dz, blocks[random.nextInt(blocks.length)]);
                        }
                    }
                }
            }
        }
    }
}
