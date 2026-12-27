package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.kingdom.world.KingdomTerrain.Spot;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;

/** Nevária: neve em camadas, cristais de gelo, fontes termais e círculos de pedra. */
final class NevariaTerrain implements KingdomTerrain.Land {
    @Override
    public void column(Spot s, KingdomBiome biome) {
        if (!s.above().isAir() && !s.above().is(Blocks.SNOW)) {
            return;
        }
        boolean grass = s.grass();
        switch (biome) {
            case NEVARIA_FROST_FIELD -> {
                if (grass) {
                    int layers = 1 + (int) (Hash.smooth(s.seed + 32, s.x, s.z, 9) * 4.5);
                    s.put(1, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers));
                }
            }
            case NEVARIA_CRYSTAL_TUNDRA -> {
                if (grass && s.patch > 0.45) {
                    s.put(0, s.grain < 0.12 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK);
                }
            }
            case NEVARIA_FROZEN_PEAKS -> {
                if ((grass || s.top.is(Blocks.STONE)) && s.patch > 0.3) {
                    s.put(0, s.grain < 0.08 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK);
                }
            }
            case NEVARIA_ANCESTRAL_FOREST -> {
                if (grass && s.patch > 0.55) {
                    s.put(0, s.grain < 0.5 ? Blocks.PODZOL : Blocks.MOSS_BLOCK);
                }
            }
            case NEVARIA_FROZEN_MARSH -> {
                if (grass && s.patch > 0.52) {
                    s.put(0, Blocks.ICE);
                    s.put(-1, Blocks.WATER);
                    s.put(-2, Blocks.MUD);
                    s.put(1, Blocks.AIR);
                } else if (grass && s.patch > 0.44) {
                    s.put(0, Blocks.MUD);
                }
            }
            default -> { }
        }
    }

    @Override
    public void feature(Spot s, RandomSource random, KingdomBiome biome) {
        if (!s.top.is(Blocks.GRASS_BLOCK) && !s.top.is(Blocks.SNOW_BLOCK) && !s.top.is(Blocks.PACKED_ICE)) {
            return;
        }
        if (biome == KingdomBiome.NEVARIA_CRYSTAL_TUNDRA && random.nextInt(3) == 0) {
            crystals(s, random);
        } else if (biome == KingdomBiome.NEVARIA_HOT_SPRINGS_VALE && random.nextInt(3) == 0) {
            spring(s, random);
        } else if (biome == KingdomBiome.NEVARIA_ANCESTRAL_FOREST && random.nextInt(7) == 0) {
            stones(s, random);
        }
    }

    /** Um maço de cristais de gelo inclinados. */
    private static void crystals(Spot s, RandomSource random) {
        int count = 3 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            Block block = random.nextInt(4) == 0 ? Blocks.AMETHYST_BLOCK : random.nextBoolean() ? Blocks.BLUE_ICE : Blocks.PACKED_ICE;
            s.spike(random, 4 + random.nextInt(8), 0.9, block);
        }
    }

    /** Fonte termal: bacia de calcita com magma no fundo, que solta bolhas e vapor. */
    private static void spring(Spot s, RandomSource random) {
        int radius = 3 + random.nextInt(4);
        if (!s.pond(random, radius, Blocks.CALCITE, Blocks.CALCITE)) {
            return;
        }
        for (int dx = -radius / 2; dx <= radius / 2; dx++) {
            for (int dz = -radius / 2; dz <= radius / 2; dz++) {
                if (random.nextInt(3) == 0) {
                    s.set(s.x + dx, s.y - 2, s.z + dz, Blocks.MAGMA_BLOCK);
                }
            }
        }
    }

    /** Pedras em pé, cobertas de musgo. */
    private static void stones(Spot s, RandomSource random) {
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3;
            int x = s.x + (int) Math.round(Math.cos(angle) * 5);
            int z = s.z + (int) Math.round(Math.sin(angle) * 5);
            int base = s.floor(x, z);
            int height = 2 + random.nextInt(3);
            for (int j = 0; j < height; j++) {
                s.set(x, base + 1 + j, z, random.nextInt(3) == 0 ? Blocks.MOSS_BLOCK : Blocks.MOSSY_COBBLESTONE);
            }
        }
    }
}
