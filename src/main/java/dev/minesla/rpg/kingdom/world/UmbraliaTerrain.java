package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.kingdom.city.Trees;
import dev.minesla.rpg.kingdom.world.KingdomTerrain.Spot;
import dev.minesla.rpg.registry.ModBlocks;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;

/** Umbrália: charcos escuros, cogumelos e luzes violetas no meio da névoa. */
final class UmbraliaTerrain implements KingdomTerrain.Land {
    private static final Block[] FLOWERS = {Blocks.ALLIUM, Blocks.BLUE_ORCHID, Blocks.CORNFLOWER, Blocks.PINK_TULIP, Blocks.FERN, Blocks.AZURE_BLUET};

    @Override
    public void column(Spot s, KingdomBiome biome) {
        if (!s.grass() && !s.top.is(Blocks.STONE) && !s.top.is(Blocks.SNOW_BLOCK)) {
            return;
        }
        switch (biome) {
            case UMBRALIA_VIOLET_WOODS -> {
                if (s.patch > 0.62) {
                    s.soil(1, s.grain < 0.6 ? Blocks.PODZOL : Blocks.MOSS_BLOCK, Blocks.DIRT);
                }
            }
            case UMBRALIA_MIST_SWAMP -> swamp(s, 0.56, Blocks.CLAY);
            case UMBRALIA_BLACK_MARSH -> swamp(s, 0.5, Blocks.MUD);
            case UMBRALIA_MUSHROOM_GROVE -> {
                if (s.patch > 0.35) {
                    s.clear();
                    s.put(0, Blocks.MYCELIUM);
                    if (s.grain < 0.03) {
                        s.put(1, s.grain < 0.015 ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM);
                    }
                }
            }
            case UMBRALIA_WHISPERING_FOREST -> {
                if (s.patch > 0.5) {
                    s.soil(1, s.grain < 0.7 ? Blocks.PODZOL : Blocks.ROOTED_DIRT, Blocks.DIRT);
                }
            }
            case UMBRALIA_LANTERN_VALE -> {
                if (s.patch > 0.6) {
                    s.soil(1, Blocks.MOSS_BLOCK, Blocks.DIRT);
                    if (s.grain < 0.25) {
                        s.put(1, Blocks.MOSS_CARPET);
                    }
                }
            }
            case UMBRALIA_NIGHT_GARDEN -> {
                s.soil(1, s.patch > 0.6 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK, Blocks.DIRT);
                if (s.grain < 0.3) {
                    // Canteiros de uma flor só, que mudam de um lugar para o outro.
                    int kind = (int) (Hash.smooth(s.seed + 37, s.x, s.z, 11) * FLOWERS.length * 1.6) % FLOWERS.length;
                    s.put(1, FLOWERS[kind]);
                }
            }
            default -> { }
        }
    }

    private static void swamp(Spot s, double water, Block bottom) {
        if (s.patch > water) {
            if (s.pool(bottom) && s.grain < 0.06) {
                s.put(1, Blocks.LILY_PAD);
            }
        } else if (s.patch > water - 0.12) {
            s.soil(2, Blocks.MUD, Blocks.MUD);
        }
    }

    @Override
    public void feature(Spot s, RandomSource random, KingdomBiome biome) {
        if (s.top.is(Blocks.WATER)) {
            return;
        }
        switch (biome) {
            case UMBRALIA_LANTERN_VALE -> {
                if (random.nextInt(3) == 0) {
                    lanternTree(s, random);
                }
            }
            case UMBRALIA_WILLOW_HILLS -> {
                if (random.nextInt(5) < 2) {
                    Trees.willow((dx, dy, dz, state) -> s.set(s.x + dx, s.y + 1 + dy, s.z + dz, state), 6 + random.nextInt(4));
                }
            }
            case UMBRALIA_NIGHT_GARDEN -> {
                if (random.nextInt(4) == 0) {
                    s.spike(random, 2 + random.nextInt(5), 0.8, Blocks.AMETHYST_BLOCK, Blocks.PURPUR_BLOCK, Blocks.PEARLESCENT_FROGLIGHT);
                }
            }
            case UMBRALIA_MUSHROOM_GROVE -> {
                if (random.nextInt(6) == 0) {
                    glowingMushroom(s, random);
                }
            }
            case UMBRALIA_BLACK_MARSH -> {
                if (random.nextInt(4) == 0) {
                    s.spike(random, 4 + random.nextInt(5), 0.7, Blocks.DARK_OAK_WOOD, Blocks.STRIPPED_DARK_OAK_WOOD);
                }
            }
            case UMBRALIA_WHISPERING_FOREST -> {
                if (random.nextInt(8) == 0) {
                    faces(s, random);
                }
            }
            default -> { }
        }
    }

    /** Salgueiro com lanternas violetas penduradas na copa. */
    private static void lanternTree(Spot s, RandomSource random) {
        int height = 6 + random.nextInt(3);
        Trees.willow((dx, dy, dz, state) -> s.set(s.x + dx, s.y + 1 + dy, s.z + dz, state), height);
        for (int[] at : new int[][] {{2, 1}, {-2, 2}, {1, -2}, {-1, -3}, {3, -1}}) {
            if (random.nextInt(3) > 0) {
                s.set(s.x + at[0], s.y + height - 2, s.z + at[1], ModBlocks.VIOLET_LANTERN.get().defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
        }
    }

    private static void glowingMushroom(Spot s, RandomSource random) {
        int high = 5 + random.nextInt(6);
        for (int j = 1; j <= high; j++) {
            s.set(s.x, s.y + j, s.z, Blocks.MUSHROOM_STEM);
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double distance = Math.hypot(dx, dz);
                if (distance <= 3.3) {
                    s.set(s.x + dx, s.y + high + (distance < 2 ? 1 : 0), s.z + dz, distance < 1.2 ? Blocks.SHROOMLIGHT : Blocks.PURPLE_TERRACOTTA);
                }
            }
        }
    }

    /** Troncos com rostos entalhados, em roda. */
    private static void faces(Spot s, RandomSource random) {
        for (int i = 0; i < 5; i++) {
            double angle = i * Math.PI * 2 / 5;
            int x = s.x + (int) Math.round(Math.cos(angle) * 4);
            int z = s.z + (int) Math.round(Math.sin(angle) * 4);
            int y = s.floor(x, z);
            int high = 2 + random.nextInt(2);
            for (int j = 1; j <= high; j++) {
                s.set(x, y + j, z, Blocks.DARK_OAK_LOG);
            }
            s.set(x, y + high + 1, z, random.nextInt(3) == 0 ? Blocks.JACK_O_LANTERN : Blocks.CARVED_PUMPKIN);
        }
    }
}
