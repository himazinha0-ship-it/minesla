package dev.minesla.rpg.dungeon;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** As seis ruínas pequenas. */
final class Ruins {
    private Ruins() {}

    static void build(DungeonBrush brush, DungeonTheme theme, RandomSource random) {
        switch (theme) {
            case RUINED_SHRINE -> shrine(brush, random);
            case LOST_CAMP -> camp(brush, random);
            case CRACKED_OBELISK -> obelisk(brush, random);
            case ASH_OUTPOST -> outpost(brush, random);
            case BROKEN_GATE -> gate(brush, random);
            case CRYSTAL_GARDEN -> garden(brush, random);
            default -> throw new IllegalArgumentException(theme + " não é uma ruína");
        }
    }

    /** Piso irregular com base até o terreno e espaço livre em cima. */
    private static void platform(DungeonBrush brush, double radius, int clear) {
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                if (Math.sqrt(x * x + z * z) + brush.noise(x, 3, z) * 1.6 > radius) {
                    continue;
                }
                brush.wall(x, -1, z);
                brush.foundation(x, -2, z, 10);
                for (int y = 0; y < clear; y++) {
                    brush.air(x, y, z);
                }
            }
        }
    }

    private static void column(DungeonBrush brush, int x, int z, int tall, Block block) {
        for (int y = 0; y < tall; y++) {
            brush.set(x, y, z, block);
        }
    }

    private static void shrine(DungeonBrush brush, RandomSource random) {
        platform(brush, 8, 9);
        for (int i = 0; i < 8; i++) {
            int x = (int) Math.round(Math.cos(i * Math.PI / 4) * 6);
            int z = (int) Math.round(Math.sin(i * Math.PI / 4) * 6);
            int tall = random.nextInt(3) == 0 ? 6 : 2 + random.nextInt(4);
            column(brush, x, z, tall, Blocks.CHISELED_STONE_BRICKS);
            if (tall == 6) {
                brush.set(x, 6, z, Blocks.MOSSY_STONE_BRICKS);
                brush.set(x + (x > 0 ? -1 : 1), 6, z, Blocks.MOSSY_STONE_BRICK_SLAB);
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                brush.set(x, 0, z, Math.abs(x) == 2 || Math.abs(z) == 2 ? Blocks.STONE_BRICK_SLAB : Blocks.MOSSY_STONE_BRICKS);
            }
        }
        brush.chest(0, 1, 0, random, false);
        brush.set(-1, 1, 1, Blocks.SOUL_LANTERN);
        brush.set(1, 1, -1, Blocks.SOUL_LANTERN);
        brush.spawner(4, 0, 0, random);
        brush.rubble(random, 5);
    }

    private static void camp(DungeonBrush brush, RandomSource random) {
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                if (Math.sqrt(x * x + z * z) + brush.noise(x, 3, z) * 2 < 7.5) {
                    brush.set(x, -1, z, brush.noise(x, 5, z) < 0.5 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH);
                    brush.foundation(x, -2, z, 8);
                    for (int y = 0; y < 6; y++) {
                        brush.air(x, y, z);
                    }
                }
            }
        }
        brush.set(0, 0, 0, Blocks.CAMPFIRE);
        brush.set(-2, 0, 0, Blocks.STRIPPED_SPRUCE_LOG);
        brush.set(0, 0, -2, Blocks.STRIPPED_SPRUCE_LOG);
        Block[] cloths = {Blocks.RED_WOOL, Blocks.LIGHT_GRAY_WOOL, Blocks.BROWN_WOOL};
        int[][] tents = {{4, 3}, {-4, 4}, {3, -4}};
        for (int i = 0; i < tents.length; i++) {
            // Tendas em A: duas abas de lã e o pano rasgado em alguns pontos.
            for (int z = -2; z <= 2; z++) {
                for (int side = -2; side <= 2; side++) {
                    int y = 2 - Math.abs(side);
                    if (brush.noise(side + i * 9, 7, z) > 0.14) {
                        brush.set(tents[i][0] + side, y, tents[i][1] + z, cloths[i]);
                    }
                }
            }
        }
        brush.chest(4, 0, 3, random, false);
        brush.spawner(-4, 0, 4, random);
        brush.set(3, 0, -4, Blocks.CRAFTING_TABLE);
        brush.set(-3, 0, -3, Blocks.HAY_BLOCK);
        brush.set(-4, 0, -3, Blocks.BARREL);
    }

    private static void obelisk(DungeonBrush brush, RandomSource random) {
        platform(brush, 7.5, 15);
        for (int y = 0; y < 14; y++) {
            int half = y < 4 ? 2 : y < 11 ? 1 : 0;
            // A metade de cima escorregou para o lado.
            int slip = y >= 7 ? 1 : 0;
            for (int x = -half; x <= half; x++) {
                for (int z = -half; z <= half; z++) {
                    double noise = brush.noise(x, y, z);
                    brush.set(x + slip, y, z, noise > 0.9 ? Blocks.GILDED_BLACKSTONE : noise > 0.78 ? Blocks.MAGMA_BLOCK
                            : Blocks.POLISHED_BLACKSTONE_BRICKS);
                }
            }
        }
        brush.set(1, 14, 0, Blocks.SHROOMLIGHT);
        for (int i = 0; i < 4; i++) {
            int x = i < 2 ? -5 : 5;
            int z = i % 2 == 0 ? -4 : 4;
            column(brush, x, z, 1 + random.nextInt(4), Blocks.POLISHED_BASALT);
        }
        for (int x = -5; x <= -4; x++) {
            for (int z = -1; z <= 1; z++) {
                brush.set(x, -1, z, Blocks.LAVA);
                brush.wall(x, -2, z);
            }
        }
        brush.chest(4, 0, 0, random, false);
        brush.spawner(0, 0, 4, random);
    }

    private static void outpost(DungeonBrush brush, RandomSource random) {
        platform(brush, 8, 12);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                boolean edge = Math.abs(x) == 4 || Math.abs(z) == 4;
                int tall = 5 + (int) (brush.noise(x, 9, z) * 5);
                boolean door = x == -4 && Math.abs(z) <= 1;
                for (int y = 0; edge && y < tall; y++) {
                    if (!(door && y < 3)) {
                        brush.wall(x, y, z);
                    }
                }
                if (!edge && brush.noise(x, 11, z) > 0.35) {
                    brush.set(x, 4, z, Blocks.CRIMSON_PLANKS);
                }
            }
        }
        for (int y = 0; y < 8; y++) {
            brush.set(3, y, 3, Blocks.CHISELED_NETHER_BRICKS);
        }
        brush.set(3, 8, 3, Blocks.OCHRE_FROGLIGHT);
        brush.chest(2, 0, -3, random, false);
        brush.spawner(0, 0, 0, random);
        brush.set(-3, 0, 3, Blocks.SOUL_CAMPFIRE);
    }

    private static void gate(DungeonBrush brush, RandomSource random) {
        platform(brush, 7.5, 14);
        for (int z = -6; z <= 6; z++) {
            for (int y = 0; y <= 12; y++) {
                double distance = Math.sqrt(z * z + (y - 6) * (y - 6));
                boolean missing = z > 1 && y > 7 || brush.noise(0, y, z) < 0.1;
                if (distance > 4.6 && distance < 6.3 && !missing) {
                    brush.set(0, y, z, brush.noise(1, y, z) > 0.7 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN);
                    if (brush.noise(2, y, z) > 0.75) {
                        brush.set(-1, y, z, Blocks.PURPUR_BLOCK);
                    }
                }
            }
        }
        // O pedaço que falta está no chão.
        for (int i = 0; i < 6; i++) {
            brush.set(2 + i / 3, 0, 1 + i % 3 + i / 3, i % 2 == 0 ? Blocks.OBSIDIAN : Blocks.CRYING_OBSIDIAN);
        }
        brush.set(-4, 0, -4, Blocks.PURPUR_PILLAR);
        brush.set(-4, 1, -4, Blocks.PEARLESCENT_FROGLIGHT);
        brush.set(-4, 0, 4, Blocks.PURPUR_PILLAR);
        brush.set(-4, 1, 4, Blocks.PEARLESCENT_FROGLIGHT);
        brush.chest(-4, 0, 0, random, false);
        brush.spawner(4, 0, -2, random);
    }

    private static void garden(DungeonBrush brush, RandomSource random) {
        platform(brush, 8, 10);
        Block[] crystals = {Blocks.AMETHYST_BLOCK, Blocks.BLUE_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS};
        for (int i = 0; i < 9; i++) {
            double angle = i * Math.PI * 2 / 9;
            double distance = 4 + random.nextDouble() * 2.5;
            int x = (int) Math.round(Math.cos(angle) * distance);
            int z = (int) Math.round(Math.sin(angle) * distance);
            int tall = 2 + random.nextInt(5);
            Block crystal = crystals[random.nextInt(crystals.length)];
            // Inclinados para fora, como se tivessem brotado do centro.
            for (int y = 0; y < tall; y++) {
                int lean = y / 3;
                brush.set(x + (int) Math.signum(x) * lean, y, z + (int) Math.signum(z) * lean, crystal);
            }
            brush.set(x + 1, 0, z, Blocks.CALCITE);
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                brush.set(x, -1, z, x == 0 && z == 0 ? Blocks.VERDANT_FROGLIGHT : Blocks.CALCITE);
            }
        }
        brush.chest(0, 0, 0, random, false);
        brush.spawner(2, 0, 2, random);
    }
}
