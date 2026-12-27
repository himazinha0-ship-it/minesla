package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.kingdom.city.Trees;
import dev.minesla.rpg.kingdom.world.KingdomTerrain.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;

/** Solária: areia, terracota e campos dourados. */
final class SolariaTerrain implements KingdomTerrain.Land {
    private static final Block[] BANDS = {Blocks.ORANGE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.TERRACOTTA,
            Blocks.WHITE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.YELLOW_TERRACOTTA};

    @Override
    public void column(Spot s, KingdomBiome biome) {
        boolean natural = s.grass() || s.top.is(Blocks.DIRT) || s.top.is(Blocks.STONE) || s.top.is(Blocks.SAND) || s.top.is(Blocks.GRAVEL)
                || s.top.is(Blocks.SNOW_BLOCK) || s.top.is(Blocks.COARSE_DIRT);
        if (!natural) {
            return;
        }
        switch (biome) {
            case SOLARIA_EMBER_SAVANNA -> {
                if (s.patch > 0.58) {
                    s.soil(1, s.grain < 0.5 ? Blocks.RED_SAND : Blocks.COARSE_DIRT, Blocks.DIRT);
                }
            }
            case SOLARIA_RED_DUNES -> dunes(s, Blocks.RED_SAND, Blocks.RED_SANDSTONE, 6);
            case SOLARIA_GLASS_DESERT -> dunes(s, Blocks.SAND, Blocks.SANDSTONE, 3);
            case SOLARIA_OASIS -> {
                if (s.patch < 0.62) {
                    s.soil(4, Blocks.SAND, Blocks.SANDSTONE);
                    if (s.grain < 0.012) {
                        s.put(1, Blocks.DEAD_BUSH);
                    }
                }
            }
            case SOLARIA_PALM_COAST -> {
                if (s.patch < 0.55 || s.y < 65) {
                    s.soil(3, Blocks.SAND, Blocks.SANDSTONE);
                }
            }
            case SOLARIA_GOLDEN_CANYON -> {
                s.clear();
                int shift = (int) (Hash.smooth(s.seed + 33, s.x, s.z, 90) * 4);
                for (int i = 0; i < 14; i++) {
                    if (i < 4 || s.chunk.getBlockState(s.at(-i)).is(Blocks.STONE)) {
                        s.put(-i, BANDS[Math.floorMod(s.y - i + shift, BANDS.length)]);
                    }
                }
                if (s.patch > 0.6) {
                    s.put(0, Blocks.SMOOTH_SANDSTONE);
                }
            }
            case SOLARIA_WHEAT_FIELDS -> {
                // Talhões retangulares de trigo, com caminhos entre eles.
                int plotX = Math.floorDiv(s.x, 26);
                int plotZ = Math.floorDiv(s.z, 20);
                int inX = Math.floorMod(s.x, 26);
                int inZ = Math.floorMod(s.z, 20);
                if (!s.grass() || Hash.unit(s.seed + 34, plotX, plotZ) > 0.5) {
                    return;
                }
                if (inX == 0 || inZ == 0) {
                    s.soil(1, Blocks.DIRT_PATH, Blocks.DIRT);
                } else if (inX > 1 && inZ > 1 && inX < 25 && inZ < 19) {
                    if (inX == 13 && inZ % 6 == 0) {
                        s.pool(Blocks.DIRT);
                    } else {
                        s.clear();
                        s.put(0, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                        s.put(1, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, s.grain < 0.8 ? 7 : 5));
                    }
                }
            }
            case SOLARIA_RUBY_WOODS -> {
                if (s.patch > 0.66) {
                    s.soil(1, s.grain < 0.6 ? Blocks.PODZOL : Blocks.RED_SAND, Blocks.DIRT);
                }
            }
            default -> { }
        }
    }

    /** Areia em ondas compridas, atravessadas pelo vento. */
    private static void dunes(Spot s, Block sand, Block under, int height) {
        s.soil(4, sand, under);
        double bend = Hash.smooth(s.seed + 35, s.x, s.z, 70) * 50;
        double wave = 0.5 + 0.5 * Math.sin((s.x * 0.8 + s.z * 0.45 + bend) / 11);
        int extra = (int) (wave * wave * height * Hash.smooth(s.seed + 36, s.x, s.z, 60));
        for (int i = 1; i <= extra; i++) {
            s.put(i, sand);
        }
        if (s.grain < 0.004) {
            s.put(extra + 1, Blocks.DEAD_BUSH);
        }
    }

    @Override
    public void feature(Spot s, RandomSource random, KingdomBiome biome) {
        switch (biome) {
            case SOLARIA_EMBER_SAVANNA -> {
                if (random.nextInt(9) == 0) {
                    vent(s, random);
                }
            }
            case SOLARIA_RED_DUNES -> {
                if (random.nextInt(12) == 0) {
                    s.spike(random, 4 + random.nextInt(5), 0.4, Blocks.RED_SANDSTONE, Blocks.CUT_RED_SANDSTONE);
                }
            }
            case SOLARIA_GLASS_DESERT -> {
                if (random.nextInt(4) == 0) {
                    int count = 2 + random.nextInt(4);
                    for (int i = 0; i < count; i++) {
                        s.spike(random, 3 + random.nextInt(8), 0.9, Blocks.YELLOW_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS, Blocks.WHITE_STAINED_GLASS,
                                Blocks.LIGHT_BLUE_STAINED_GLASS);
                    }
                }
            }
            case SOLARIA_OASIS -> {
                if (random.nextInt(5) == 0 && s.pond(random, 5, Blocks.GRASS_BLOCK, Blocks.SAND)) {
                    for (int[] at : new int[][] {{-4, -4}, {5, 3}, {-3, 5}}) {
                        palm(s, random, s.x + at[0], s.z + at[1]);
                    }
                } else if (random.nextInt(3) == 0) {
                    palm(s, random, s.x, s.z);
                }
            }
            case SOLARIA_PALM_COAST -> {
                if (random.nextInt(3) > 0) {
                    palm(s, random, s.x - 2 + random.nextInt(3), s.z - 2 + random.nextInt(3));
                }
            }
            case SOLARIA_GOLDEN_CANYON -> {
                if (random.nextInt(5) == 0) {
                    pillar(s, random);
                }
            }
            default -> { }
        }
    }

    private static void palm(Spot s, RandomSource random, int x, int z) {
        int y = s.floor(x, z);
        if (y < 62 || s.chunk.getBlockState(new BlockPos(x, y + 1, z)).liquid()) {
            return;
        }
        Trees.palm((dx, dy, dz, state) -> s.set(x + dx, y + 1 + dy, z + dz, state), 6 + random.nextInt(4));
    }

    /** Fenda com brasa, cercada de pedra queimada. */
    private static void vent(Spot s, RandomSource random) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                double distance = Math.hypot(dx * 0.7, dz) + random.nextDouble() * 0.6;
                if (distance < 2.4) {
                    int y = s.floor(s.x + dx, s.z + dz);
                    s.set(s.x + dx, y, s.z + dz, distance < 1.2 ? Blocks.MAGMA_BLOCK : random.nextBoolean() ? Blocks.SMOOTH_BASALT : Blocks.BLACKSTONE);
                }
            }
        }
    }

    /** Coluna de terracota em faixas, mais larga no alto. */
    private static void pillar(Spot s, RandomSource random) {
        int high = 7 + random.nextInt(12);
        for (int j = -1; j <= high; j++) {
            double radius = j > high - 3 ? 2.6 : j < 2 ? 2.3 : 1.5;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.hypot(dx, dz) <= radius) {
                        s.set(s.x + dx, s.y + j, s.z + dz, random.nextInt(60) == 0 ? Blocks.GOLD_ORE : BANDS[Math.floorMod(s.y + j, BANDS.length)]);
                    }
                }
            }
        }
    }
}
