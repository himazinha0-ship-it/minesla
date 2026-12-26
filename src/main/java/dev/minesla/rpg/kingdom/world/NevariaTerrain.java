package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.kingdom.city.CityBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** O que cada bioma de Nevária tem no chão além das árvores, e as cidades e estradas. */
public final class NevariaTerrain {
    private NevariaTerrain() {}

    public static void decorate(WorldGenLevel level, ChunkAccess chunk, KingdomMap map) {
        ChunkPos pos = chunk.getPos();
        if (!Country.NEVARIA.contains(pos.getMiddleBlockX(), pos.getMiddleBlockZ())) {
            return;
        }
        int city = map.sites().stream().mapToInt(site -> site.distance(pos.getMiddleBlockX(), pos.getMiddleBlockZ())).min().orElse(Integer.MAX_VALUE);
        if (city > Site.MARGIN + 16) {
            ground(level, chunk, map.seed());
        }
        Roads.build(chunk, map);
        if (city < Site.MARGIN + 40) {
            CityBuilder.build(chunk, map.sites());
        }
    }

    private static void ground(WorldGenLevel level, ChunkAccess chunk, long seed) {
        ChunkPos pos = chunk.getPos();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                int y = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15);
                Holder<Biome> biome = level.getBiome(cursor.set(x, y, z));
                BlockState top = chunk.getBlockState(cursor.set(x, y, z));
                boolean grass = top.is(Blocks.GRASS_BLOCK);
                boolean open = chunk.getBlockState(cursor.set(x, y + 1, z)).is(Blocks.SNOW) || chunk.getBlockState(cursor).isAir();
                if (!open) {
                    continue;
                }
                double patch = Hash.smooth(seed + 30, x, z, 14);
                double grain = Hash.unit(seed + 31, x, z);
                if (biome.is(NevariaBiome.FROST_FIELD.key) && grass) {
                    int layers = 1 + (int) (Hash.smooth(seed + 32, x, z, 9) * 4.5);
                    chunk.setBlockState(cursor.set(x, y + 1, z), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers), false);
                } else if (biome.is(NevariaBiome.CRYSTAL_TUNDRA.key) && grass && patch > 0.45) {
                    chunk.setBlockState(cursor.set(x, y, z), (grain < 0.12 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK).defaultBlockState(), false);
                } else if (biome.is(NevariaBiome.FROZEN_PEAKS.key) && (grass || top.is(Blocks.STONE)) && patch > 0.3) {
                    chunk.setBlockState(cursor.set(x, y, z), (grain < 0.08 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK).defaultBlockState(), false);
                } else if (biome.is(NevariaBiome.ANCESTRAL_FOREST.key) && grass && patch > 0.55) {
                    chunk.setBlockState(cursor.set(x, y, z), (grain < 0.5 ? Blocks.PODZOL : Blocks.MOSS_BLOCK).defaultBlockState(), false);
                } else if (biome.is(NevariaBiome.FROZEN_MARSH.key) && grass) {
                    if (patch > 0.52) {
                        chunk.setBlockState(cursor.set(x, y, z), Blocks.ICE.defaultBlockState(), false);
                        chunk.setBlockState(cursor.set(x, y - 1, z), Blocks.WATER.defaultBlockState(), false);
                        chunk.setBlockState(cursor.set(x, y - 2, z), Blocks.MUD.defaultBlockState(), false);
                        chunk.setBlockState(cursor.set(x, y + 1, z), Blocks.AIR.defaultBlockState(), false);
                    } else if (patch > 0.44) {
                        chunk.setBlockState(cursor.set(x, y, z), Blocks.MUD.defaultBlockState(), false);
                    }
                }
            }
        }
        RandomSource random = RandomSource.create(Hash.mix(seed + 40, pos.x, pos.z));
        int x = pos.getMinBlockX() + 7;
        int z = pos.getMinBlockZ() + 7;
        int y = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, 7, 7);
        Holder<Biome> biome = level.getBiome(cursor.set(x, y, z));
        BlockState top = chunk.getBlockState(cursor.set(x, y, z));
        if (!top.is(Blocks.GRASS_BLOCK) && !top.is(Blocks.SNOW_BLOCK) && !top.is(Blocks.PACKED_ICE)) {
            return;
        }
        if (biome.is(NevariaBiome.CRYSTAL_TUNDRA.key) && random.nextInt(3) == 0) {
            crystals(chunk, random, x, z);
        } else if (biome.is(NevariaBiome.HOT_SPRINGS_VALE.key) && random.nextInt(3) == 0) {
            spring(chunk, random, x, y, z);
        } else if (biome.is(NevariaBiome.ANCESTRAL_FOREST.key) && random.nextInt(7) == 0) {
            stones(chunk, random, x, z);
        }
    }

    private static void set(ChunkAccess chunk, int x, int y, int z, Block block) {
        if (x >> 4 == chunk.getPos().x && z >> 4 == chunk.getPos().z) {
            chunk.setBlockState(new BlockPos(x, y, z), block.defaultBlockState(), false);
        }
    }

    private static int floor(ChunkAccess chunk, int x, int z) {
        return chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15);
    }

    /** Um maço de cristais de gelo inclinados. */
    private static void crystals(ChunkAccess chunk, RandomSource random, int x, int z) {
        int count = 3 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            double leanX = (random.nextDouble() - 0.5) * 0.9;
            double leanZ = (random.nextDouble() - 0.5) * 0.9;
            int length = 4 + random.nextInt(8);
            int base = floor(chunk, x, z) - 1;
            Block block = random.nextInt(4) == 0 ? Blocks.AMETHYST_BLOCK : random.nextBoolean() ? Blocks.BLUE_ICE : Blocks.PACKED_ICE;
            for (int j = 0; j < length; j++) {
                int cx = x + (int) Math.round(leanX * j);
                int cz = z + (int) Math.round(leanZ * j);
                set(chunk, cx, base + j, cz, block);
                if (j < length * 0.6) {
                    set(chunk, cx + 1, base + j, cz, block);
                    set(chunk, cx, base + j, cz + 1, block);
                }
            }
        }
    }

    /** Fonte termal: bacia de calcita com magma no fundo, que solta bolhas e vapor. */
    private static void spring(ChunkAccess chunk, RandomSource random, int x, int y, int z) {
        int radius = 3 + random.nextInt(4);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (Math.hypot(dx, dz) <= radius && Math.abs(floor(chunk, x + dx, z + dz) - y) > 2) {
                    return;
                }
            }
        }
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = Math.hypot(dx, dz) + random.nextDouble() * 0.8;
                if (distance > radius) {
                    continue;
                }
                for (int dy = 1; dy <= 4; dy++) {
                    set(chunk, x + dx, y + dy, z + dz, Blocks.AIR);
                }
                boolean rim = distance > radius - 1.3;
                set(chunk, x + dx, y - 3, z + dz, Blocks.CALCITE);
                set(chunk, x + dx, y - 2, z + dz, rim ? Blocks.CALCITE : random.nextInt(4) == 0 ? Blocks.MAGMA_BLOCK : Blocks.CALCITE);
                set(chunk, x + dx, y - 1, z + dz, rim ? Blocks.CALCITE : Blocks.WATER);
                set(chunk, x + dx, y, z + dz, rim ? random.nextInt(3) == 0 ? Blocks.SMOOTH_BASALT : Blocks.CALCITE : Blocks.WATER);
            }
        }
    }

    /** Pedras em pé, cobertas de musgo. */
    private static void stones(ChunkAccess chunk, RandomSource random, int x, int z) {
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3;
            int sx = x + (int) Math.round(Math.cos(angle) * 5);
            int sz = z + (int) Math.round(Math.sin(angle) * 5);
            int base = floor(chunk, sx, sz);
            int height = 2 + random.nextInt(3);
            for (int j = 0; j < height; j++) {
                set(chunk, sx, base + 1 + j, sz, random.nextInt(3) == 0 ? Blocks.MOSS_BLOCK : Blocks.MOSSY_COBBLESTONE);
            }
        }
    }
}
