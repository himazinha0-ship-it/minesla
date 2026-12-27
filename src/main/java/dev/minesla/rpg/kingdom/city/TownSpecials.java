package dev.minesla.rpg.kingdom.city;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** O que cada cidade pequena de Trovália, Solária e Umbrália tem de só dela. Os de Nevária estão em {@link Landmarks}. */
final class TownSpecials {
    private static final Look R = Look.ROYAL;

    private TownSpecials() {}

    static void build(Canvas c, Lot lot, RandomSource random) {
        switch (lot.landmark()) {
            case COPPER_FOUNDRY -> foundry(c);
            case STORM_TOWER -> stormTower(c);
            case WIND_FARM -> windFarm(c);
            case WATER_MILL -> waterMill(c);
            case HORSE_TRACK -> horseTrack(c);
            case CARAVANSERAI -> caravanserai(c);
            case PYRAMID -> pyramid(c);
            case GLASSWORKS -> glassworks(c, random);
            case ARENA -> arena(c);
            case MUSHROOM_FARM -> mushrooms(c, random);
            case OBSERVATORY -> observatory(c);
            case NIGHT_MARKET -> nightMarket(c);
            case CAULDRONS -> cauldrons(c, random);
            case GREAT_TREE -> greatTree(c, random);
            default -> { }
        }
    }

    private static void ground(Canvas c, Block block) {
        c.box(0, 0, 0, c.w - 1, 0, c.d - 1, block);
    }

    private static void cornerLamps(Canvas c) {
        for (int a : new int[] {2, c.w - 3}) {
            for (int b : new int[] {2, c.d - 3}) {
                Landmarks.lamp(c, a, 1, b);
            }
        }
    }

    /** Um ponto da roda de {@code radius}, em volta do centro. */
    private static int spin(int center, double radius, double angle, boolean sine) {
        return center + (int) Math.round((sine ? Math.sin(angle) : Math.cos(angle)) * radius);
    }

    // Trovália

    /** Fundição de cobre: três fornos altos e canaletas de metal derretido. */
    private static void foundry(Canvas c) {
        ground(c, Blocks.COBBLESTONE);
        int hall = Landmarks.hall(c, R, 4, 16, c.w - 5, c.d - 5, 9, true, false);
        c.box(c.w / 2 - 5, 1, 16, c.w / 2 + 5, 6, 16, Blocks.AIR);
        for (int a = 11; a < c.w - 8; a += 14) {
            c.cylinder(a, c.d - 11, 4, 1, hall + 5, Blocks.BRICKS, false);
            c.cylinder(a, c.d - 11, 3, 1, 1, Blocks.MAGMA_BLOCK, true);
            c.box(a - 1, 1, c.d - 15, a + 1, 3, c.d - 14, Blocks.AIR);
            c.set(a, hall + 6, c.d - 11, Blocks.CAMPFIRE);
            c.box(a, 0, 20, a, 0, c.d - 15, Blocks.MAGMA_BLOCK);
            c.set(a + 3, 1, 20, Blocks.ANVIL);
            c.box(a - 4, 1, 19, a - 3, 2, 20, Blocks.WAXED_COPPER_BLOCK);
        }
        for (int a = 6; a < c.w - 8; a += 9) {
            c.box(a, 1, 5, a + 2, 2, 7, a % 2 == 0 ? Blocks.RAW_COPPER_BLOCK : Blocks.WAXED_OXIDIZED_COPPER);
        }
        cornerLamps(c);
    }

    /** Torre dos raios, com anéis de cobre e para-raios de todos os lados. */
    private static void stormTower(Canvas c) {
        int m = c.w / 2;
        ground(c, Blocks.POLISHED_ANDESITE);
        c.cylinder(m, m, 8, 1, 6, Blocks.STONE_BRICKS, false);
        Landmarks.roundTower(c, m, m, 6, 44, Blocks.CALCITE, R);
        c.box(m - 1, 1, m - 8, m + 1, 3, m - 5, Blocks.AIR);
        for (int y = 14; y <= 42; y += 9) {
            c.cylinder(m, m, 9, y, y, Blocks.WAXED_EXPOSED_CUT_COPPER, false);
            for (int i = 0; i < 4; i++) {
                double angle = i * Math.PI / 2;
                for (int r = 7; r <= 9; r++) {
                    c.set(spin(m, r, angle, false), y, spin(m, r, angle, true), Blocks.WAXED_COPPER_BLOCK);
                }
                c.set(spin(m, 9, angle, false), y + 1, spin(m, 9, angle, true), Blocks.LIGHTNING_ROD);
            }
        }
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4 + 0.4;
            int a = spin(m, 16, angle, false);
            int b = spin(m, 16, angle, true);
            c.box(a, 1, b, a, 5 + i % 2 * 3, b, Blocks.WAXED_OXIDIZED_CUT_COPPER);
            c.set(a, 6 + i % 2 * 3, b, Blocks.LIGHTNING_ROD);
        }
        cornerLamps(c);
    }

    /** Quatro cataventos altos sobre um campo de trigo. */
    private static void windFarm(Canvas c) {
        ground(c, Blocks.GRASS_BLOCK);
        for (int a = 3; a < c.w - 3; a++) {
            for (int b = 3; b < c.d - 3; b++) {
                if (a % 9 == 0) {
                    c.set(a, 0, b, Blocks.DIRT_PATH);
                } else {
                    c.set(a, 0, b, Landmarks.soil(c.palette.country));
                    c.set(a, 1, b, Landmarks.crop(c.palette.country, 0, 0));
                }
            }
        }
        int turn = 0;
        for (int a : new int[] {13, c.w - 14}) {
            for (int b : new int[] {13, c.d - 12}) {
                c.cylinder(a, b, 3.2, 0, 0, Blocks.STONE_BRICKS, true);
                c.box(a - 3, 1, b - 3, a + 3, 1, b + 3, Blocks.AIR);
                c.cylinder(a, b, 2.2, 1, 5, Blocks.STONE_BRICKS, false);
                c.box(a, 1, b, a, 20, b, Blocks.STRIPPED_SPRUCE_LOG);
                c.cylinder(a, b, 1.5, 6, 19, Blocks.WHITE_TERRACOTTA, false);
                c.box(a - 1, 20, b - 2, a + 1, 22, b + 2, Blocks.WAXED_CUT_COPPER);
                for (int i = 1; i <= 9; i++) {
                    for (int blade = 0; blade < 3; blade++) {
                        double angle = blade * Math.PI * 2 / 3 + turn * 0.5;
                        int x = spin(a, i, angle, false);
                        int y = spin(21, i, angle, true);
                        c.set(x, y, b - 3, i < 3 ? Blocks.WAXED_COPPER_BLOCK : Blocks.WHITE_WOOL);
                    }
                }
                turn++;
            }
        }
    }

    /** Moinho de água: uma roda grande girando em um canal. */
    private static void waterMill(Canvas c) {
        ground(c, Blocks.GRASS_BLOCK);
        Look look = Landmarks.timber(Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE, Blocks.DARK_PRISMARINE_SLAB);
        c.box(2, -4, 0, 12, 0, c.d - 1, Blocks.STONE_BRICKS);
        c.box(4, -3, 0, 10, 0, c.d - 1, Blocks.WATER);
        Landmarks.hall(c, look, 15, 8, c.w - 4, c.d - 8, 9, false, true);
        Landmarks.doubleDoor(c, look, (15 + c.w - 4) / 2, 8);
        int b0 = c.d / 2;
        for (int a = 5; a <= 9; a += 4) {
            for (int i = 0; i < 40; i++) {
                double angle = i * Math.PI / 20;
                c.set(a, spin(5, 7, angle, false), spin(b0, 7, angle, true), Blocks.SPRUCE_PLANKS);
            }
        }
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            c.box(5, spin(5, 6, angle, false), spin(b0, 6, angle, true), 9, spin(5, 6, angle, false), spin(b0, 6, angle, true), Blocks.SPRUCE_PLANKS);
            for (int r = 1; r < 6; r++) {
                c.set(7, spin(5, r, angle, false), spin(b0, r, angle, true), Blocks.STRIPPED_SPRUCE_LOG);
            }
        }
        for (int a = 7; a <= 16; a++) {
            c.log(a, 5, b0, Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X);
        }
        for (int b = 14; b < c.d - 12; b += 4) {
            c.box(c.w - 8, 1, b, c.w - 7, 2, b + 1, Blocks.HAY_BLOCK);
        }
        cornerLamps(c);
    }

    /** Pista oval para os cavalos, com cocheiras e arquibancada. */
    private static void horseTrack(Canvas c) {
        ground(c, Blocks.GRASS_BLOCK);
        double ma = (c.w - 1) / 2.0;
        double mb = c.d / 2.0 + 5;
        for (int a = 0; a < c.w; a++) {
            for (int b = 8; b < c.d; b++) {
                double far = Math.hypot((a - ma) / 30, (b - mb) / 17);
                if (far < 1 && far > 0.6) {
                    c.set(a, 0, b, Blocks.PACKED_MUD);
                } else if (far <= 0.6 && far > 0.55 || far >= 1 && far < 1.06) {
                    c.set(a, 1, b, Blocks.SPRUCE_FENCE);
                }
            }
        }
        c.box((int) ma - 1, 1, 8, (int) ma + 2, 1, 16, Blocks.AIR);
        for (int a = 4; a < c.w - 8; a += 7) {
            c.box(a, 1, 5, a + 5, 3, 5, Blocks.SPRUCE_PLANKS);
            c.box(a, 1, 1, a, 3, 5, Blocks.SPRUCE_PLANKS);
            c.box(a + 6, 1, 1, a + 6, 3, 5, Blocks.SPRUCE_PLANKS);
            c.box(a, 4, 0, a + 6, 4, 5, Blocks.DARK_PRISMARINE);
            c.set(a + 2, 1, 4, Blocks.HAY_BLOCK);
            c.set(a + 4, 1, 4, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
            c.lantern(a + 3, 3, 3, true);
        }
        for (int a : new int[] {(int) ma - 6, (int) ma + 6}) {
            Landmarks.lamp(c, a, 1, (int) mb);
            Houses.tree(c, a, 1, (int) mb + 5, 8);
        }
    }

    // Solária

    /** Pouso das caravanas: quatro alas em volta de um pátio com poço. */
    private static void caravanserai(Canvas c) {
        int a1 = c.w - 3;
        int b1 = c.d - 3;
        c.box(2, -3, 2, a1, 0, b1, Blocks.STONE_BRICKS);
        c.walls(2, 1, 2, a1, 9, b1, Blocks.POLISHED_DIORITE);
        c.walls(11, 1, 11, a1 - 9, 8, b1 - 9, Blocks.POLISHED_DIORITE);
        for (int s = 2; s <= a1; s++) {
            for (int t = 2; t <= b1; t++) {
                boolean wing = s < 12 || s > a1 - 10 || t < 12 || t > b1 - 10;
                if (wing) {
                    c.set(s, 5, t, Blocks.SPRUCE_PLANKS);
                    c.set(s, 9, t, Blocks.POLISHED_DIORITE);
                }
            }
        }
        // Arcos virados para o pátio, nos dois andares.
        for (int y : new int[] {1, 6}) {
            for (int s = 13; s < a1 - 11; s += 4) {
                c.box(s, y, 11, s + 2, y + 2, 11, Blocks.AIR);
                c.box(s, y, b1 - 9, s + 2, y + 2, b1 - 9, Blocks.AIR);
            }
            for (int t = 13; t < b1 - 11; t += 4) {
                c.box(11, y, t, 11, y + 2, t + 2, Blocks.AIR);
                c.box(a1 - 9, y, t, a1 - 9, y + 2, t + 2, Blocks.AIR);
            }
            for (int s = 6; s < a1 - 4; s += 7) {
                c.lantern(s, y + 3, 7, true);
                c.lantern(s, y + 3, b1 - 5, true);
                c.bed(s, y, b1 - 2, R.bed(), Direction.SOUTH);
                c.set(s + 2, y, 3, Blocks.BARREL);
            }
        }
        Landmarks.battlements(c, 2, 2, a1, b1, 10, Blocks.POLISHED_DIORITE);
        int m = (2 + a1) / 2;
        c.box(m - 2, 1, 2, m + 2, 4, 11, Blocks.AIR);
        c.box(m - 2, 5, 1, m + 2, 5, 1, Blocks.RED_WOOL);
        int mb = (2 + b1) / 2;
        c.cylinder(m, mb, 3, 0, 1, Blocks.STONE_BRICKS, false);
        c.cylinder(m, mb, 2, -2, 0, Blocks.WATER, true);
        for (int side : new int[] {-1, 1}) {
            Houses.tree(c, m + side * 8, 1, mb - 6, 7);
            Houses.tree(c, m + side * 8, 1, mb + 6, 8);
            Landmarks.lamp(c, m + side * 5, 1, mb);
        }
        for (int[] corner : new int[][] {{3, 3}, {a1 - 1, 3}, {3, b1 - 1}, {a1 - 1, b1 - 1}}) {
            c.dome(corner[0], corner[1], 2.5, 10, Blocks.DARK_PRISMARINE);
        }
    }

    /** Pirâmide em degraus, com uma câmara iluminada por dentro. */
    private static void pyramid(Canvas c) {
        int n = c.w - 5;
        for (int i = 0; i <= n / 2; i++) {
            c.box(2 + i, i, 2 + i, 2 + n - i, i, 2 + n - i, i % 6 == 5 ? Blocks.POLISHED_ANDESITE : Blocks.POLISHED_DIORITE);
        }
        int m = c.w / 2;
        c.box(m - 7, 1, m - 7, m + 7, 8, m + 7, Blocks.AIR);
        c.box(m - 1, 1, 0, m + 1, 3, m, Blocks.AIR);
        c.box(m - 2, 0, 0, m + 2, 0, m + 7, Blocks.STONE_BRICKS);
        for (int a : new int[] {m - 6, m + 6}) {
            for (int b : new int[] {m - 6, m, m + 6}) {
                c.box(a, 1, b, a, 7, b, Blocks.QUARTZ_PILLAR);
                c.lantern(a, 8, b, true);
            }
            Landmarks.lamp(c, a, 1, 1);
        }
        c.box(m - 2, 1, m + 3, m + 2, 1, m + 6, Blocks.SMOOTH_QUARTZ);
        c.box(m, 2, m + 5, m, 4, m + 5, Blocks.GOLD_BLOCK);
        c.set(m, n / 2 + 1, m, Blocks.GOLD_BLOCK);
        c.set(m, n / 2 + 2, m, Blocks.SEA_LANTERN);
    }

    /** Vidraria: fornos de um lado, vitrines e torres de vidro colorido do outro. */
    private static void glassworks(Canvas c, RandomSource random) {
        ground(c, Blocks.STONE_BRICKS);
        Landmarks.hall(c, R, 4, 15, c.w - 5, c.d - 4, 8, true, false);
        c.box(c.w / 2 - 4, 1, 15, c.w / 2 + 4, 5, 15, Blocks.AIR);
        Block[] glass = {Blocks.RED_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.LIME_STAINED_GLASS,
                Blocks.PINK_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS};
        for (int a = 8; a < c.w - 7; a += 5) {
            c.set(a, 1, c.d - 6, Blocks.BLAST_FURNACE);
            c.set(a + 1, 1, c.d - 6, Blocks.BARREL);
            c.box(a, 1, 21, a, 2 + random.nextInt(3), 21, glass[random.nextInt(glass.length)]);
        }
        for (int i = 0; i < 5; i++) {
            int a = 6 + i * 9;
            int high = 5 + random.nextInt(7);
            for (int y = 1; y <= high; y++) {
                c.cylinder(a, 7, y > high - 2 ? 0.5 : 1.5, y, y, glass[(i + y / 2) % glass.length], true);
            }
            c.set(a, 1, 7, Blocks.SEA_LANTERN);
            c.set(a, Math.max(2, high - 3), 7, Blocks.SEA_LANTERN);
        }
        cornerLamps(c);
    }

    /** Coliseu: arquibancadas em volta de um chão de areia. */
    private static void arena(Canvas c) {
        int m = c.w / 2;
        c.cylinder(m, m, 27, -2, 0, Blocks.STONE_BRICKS, true);
        for (int row = 0; row < 6; row++) {
            for (int a = -27; a <= 27; a++) {
                for (int b = -27; b <= 27; b++) {
                    double far = Math.hypot(a, b);
                    if (far >= 15 + row * 1.8 && far < 15 + (row + 1) * 1.8) {
                        c.box(m + a, 1, m + b, m + a, 3 + row, m + b, row % 2 == 0 ? Blocks.POLISHED_DIORITE : Blocks.STONE_BRICKS);
                    }
                }
            }
        }
        c.cylinder(m, m, 27, 1, 14, Blocks.POLISHED_DIORITE, false);
        for (int i = 0; i < 32; i++) {
            double angle = i * Math.PI / 16;
            int a = spin(m, 26, angle, false);
            int b = spin(m, 26, angle, true);
            c.box(a, 10, b, a, 12, b, Blocks.AIR);
            if (i % 4 == 0) {
                c.box(a, 15, b, a, 17, b, Blocks.QUARTZ_PILLAR);
                c.set(a, 18, b, i % 8 == 0 ? Blocks.SEA_LANTERN : Blocks.RED_WOOL);
            }
        }
        c.cylinder(m, m, 14.5, 0, 0, Blocks.SAND, true);
        for (int[] way : new int[][] {{0, -1}, {0, 1}}) {
            c.box(m - 2, 1, way[1] < 0 ? 0 : m + 13, m + 2, 5, way[1] < 0 ? m - 13 : c.d - 1, Blocks.AIR);
        }
        for (int a : new int[] {m - 4, m + 4}) {
            c.set(a, 1, m, Blocks.TARGET);
            Landmarks.lamp(c, a * 2 - m, 1, m - 8);
            Landmarks.lamp(c, a * 2 - m, 1, m + 8);
        }
    }

    // Umbrália

    /** Cogumelos gigantes plantados em canteiros de micélio. */
    private static void mushrooms(Canvas c, RandomSource random) {
        ground(c, Blocks.MYCELIUM);
        c.box(c.w / 2 - 1, 0, 0, c.w / 2 + 1, 0, c.d - 1, Blocks.POLISHED_ANDESITE);
        c.box(0, 0, c.d / 2 - 1, c.w - 1, 0, c.d / 2 + 1, Blocks.POLISHED_ANDESITE);
        for (int i = 0; i < 9; i++) {
            int a = 8 + i % 3 * 16;
            int b = 8 + i / 3 * 16;
            int high = 7 + random.nextInt(8);
            int reach = 4 + random.nextInt(2);
            Block cap = i % 2 == 0 ? Blocks.RED_MUSHROOM_BLOCK : Blocks.BROWN_MUSHROOM_BLOCK;
            boolean middle = i == 4;
            c.cylinder(a, b, middle ? 2 : 1, 1, high + (middle ? 5 : 0), Blocks.MUSHROOM_STEM, true);
            int top = high + (middle ? 6 : 1);
            c.cylinder(a, b, reach + (middle ? 2 : 0), top, top, cap, true);
            c.cylinder(a, b, reach + (middle ? 2 : 0), top - 1, top - 1, cap, false);
            c.cylinder(a, b, reach - 1.5, top + 1, top + 1, cap, true);
            for (int side : new int[] {-2, 2}) {
                c.set(a + side, top - 1, b, Blocks.SHROOMLIGHT);
            }
        }
        for (int i = 0; i < 40; i++) {
            c.set(2 + random.nextInt(c.w / 2 - 5), 1, 2 + random.nextInt(c.d - 4), random.nextBoolean() ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM);
        }
        for (int b = 4; b < c.d; b += 8) {
            Landmarks.lamp(c, c.w / 2 + 3, 1, b);
        }
    }

    /** Observatório com uma cúpula aberta e a luneta apontada para o céu. */
    private static void observatory(Canvas c) {
        int m = c.w / 2;
        ground(c, Blocks.GRASS_BLOCK);
        c.cylinder(m, m, 14, -3, 0, Blocks.STONE_BRICKS, true);
        c.cylinder(m, m, 13, 1, 14, Blocks.POLISHED_DIORITE, false);
        c.cylinder(m, m, 12, 7, 7, Blocks.SPRUCE_PLANKS, true);
        c.cylinder(m, m, 14, 15, 15, Blocks.STONE_BRICKS, false);
        for (int i = 0; i <= 13; i++) {
            c.cylinder(m, m, Math.sqrt(13.0 * 13 - i * i), 15 + i, 15 + i, Blocks.PRISMARINE_BRICKS, false);
        }
        // A fresta da cúpula, virada para a frente.
        c.box(m - 2, 16, 0, m + 2, 29, m - 1, Blocks.AIR);
        for (int i = 0; i < 14; i++) {
            c.box(m - 1, 11 + i, m + 5 - i, m + 1, 12 + i, m + 6 - i, i > 10 ? Blocks.GOLD_BLOCK : Blocks.WAXED_COPPER_BLOCK);
        }
        c.box(m - 1, 8, m + 4, m + 1, 11, m + 6, Blocks.STONE_BRICKS);
        c.box(m - 2, 1, 0, m + 2, 5, m - 10, Blocks.AIR);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4 + 0.4;
            int a = spin(m, 10, angle, false);
            int b = spin(m, 10, angle, true);
            c.box(a, 1, b, a, 3, b, Blocks.BOOKSHELF);
            c.lantern(spin(m, 7, angle, false), 6, spin(m, 7, angle, true), true);
            c.lantern(a, 8, b, false);
        }
        for (int y = 1; y <= 7; y++) {
            c.set(m + 11, y, m, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        }
        cornerLamps(c);
    }

    /** Feira noturna: barracas embaixo de varais de lanternas. */
    private static void nightMarket(Canvas c) {
        ground(c, Blocks.POLISHED_ANDESITE);
        Block[] wools = {Blocks.PURPLE_WOOL, Blocks.MAGENTA_WOOL, Blocks.BLACK_WOOL, Blocks.PINK_WOOL};
        Block[] goods = {Blocks.BOOKSHELF, Blocks.AMETHYST_BLOCK, Blocks.BARREL, Blocks.JACK_O_LANTERN, Blocks.BREWING_STAND};
        int index = 0;
        for (int b : new int[] {4, 16, 28, 38}) {
            for (int a = 4; a < c.w - 8; a += 10) {
                Landmarks.stall(c, a, b, wools[index % wools.length], goods[index % goods.length]);
                index++;
            }
        }
        for (int b = 11; b < c.d - 6; b += 12) {
            for (int a = 2; a < c.w; a += 13) {
                c.box(a, 1, b, a, 7, b, Blocks.SPRUCE_LOG);
            }
            for (int a = 2; a <= 2 + 13 * ((c.w - 3) / 13); a++) {
                if ((a - 2) % 13 != 0) {
                    int sag = 7 - (int) Math.round(Math.sin(((a - 2) % 13) / 13.0 * Math.PI) * 1.6);
                    c.log(a, sag, b, Blocks.CHAIN, Direction.Axis.X);
                    if (a % 3 == 0) {
                        c.lantern(a, sag - 1, b, true);
                    }
                }
            }
        }
    }

    /** Casas de alquimia em volta de caldeirões enormes. */
    private static void cauldrons(Canvas c, RandomSource random) {
        ground(c, Blocks.MUD_BRICKS);
        for (int[] at : new int[][] {{12, 12}, {c.w - 13, 12}, {c.w / 2, 23}}) {
            c.cylinder(at[0], at[1], 6, 0, 0, Blocks.MAGMA_BLOCK, false);
            c.cylinder(at[0], at[1], 5, 1, 1, Blocks.POLISHED_BLACKSTONE, true);
            c.cylinder(at[0], at[1], 6, 2, 5, Blocks.POLISHED_BLACKSTONE, false);
            c.cylinder(at[0], at[1], 5, 2, 4, Blocks.WATER, true);
            c.cylinder(at[0], at[1], 6.6, 6, 6, Blocks.POLISHED_BLACKSTONE_BRICKS, false);
            for (int i = 0; i < 5; i++) {
                c.set(at[0] + random.nextInt(7) - 3, 4, at[1] + random.nextInt(7) - 3, Blocks.PEARLESCENT_FROGLIGHT);
            }
        }
        Look look = Landmarks.timber(Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE, Blocks.DARK_PRISMARINE_SLAB);
        for (int a0 : new int[] {3, c.w - 14}) {
            Houses.shell(c, random, look, a0, c.d - 12, a0 + 10, c.d - 3, 2, false);
            c.gable(a0, c.d - 12, a0 + 10, c.d - 3, 8, false, true, look.stairs(), look.roof(), look.upper(), 1);
            for (int a = a0 + 2; a < a0 + 9; a++) {
                c.set(a, 1, c.d - 4, a % 2 == 0 ? Blocks.BREWING_STAND : Blocks.BOOKSHELF);
            }
        }
        cornerLamps(c);
    }

    /** Uma árvore gigante com uma casa no meio dos galhos. */
    private static void greatTree(Canvas c, RandomSource random) {
        int m = c.w / 2;
        ground(c, Blocks.MOSS_BLOCK);
        for (int i = 0; i < 9; i++) {
            double angle = i * Math.PI * 2 / 9;
            for (int r = 4; r < 13; r++) {
                int bend = (int) Math.round(Math.sin(r * 0.5 + i) * 1.4);
                c.box(spin(m, r, angle, false) + bend, 0, spin(m, r, angle, true), spin(m, r, angle, false) + bend,
                        Math.max(0, 4 - (r - 4) / 2), spin(m, r, angle, true), Blocks.SPRUCE_LOG);
            }
        }
        for (int y = 0; y <= 34; y++) {
            c.cylinder(m, m, 5.4 - y * 0.07, y, y, Blocks.SPRUCE_LOG, false);
        }
        c.cylinder(m, m, 4, 1, 12, Blocks.AIR, true);
        c.box(m - 1, 1, 0, m + 1, 3, m - 3, Blocks.AIR);
        for (int level = 0; level < 3; level++) {
            int y = 20 + level * 7;
            for (int i = 0; i < 6; i++) {
                double angle = i * Math.PI / 3 + level * 0.6;
                int length = 13 - level * 2;
                for (int r = 3; r < length; r++) {
                    c.box(spin(m, r, angle, false), y + r / 3, spin(m, r, angle, true), spin(m, r, angle, false), y + r / 3, spin(m, r, angle, true),
                            Blocks.SPRUCE_WOOD);
                }
                blob(c, spin(m, length, angle, false), y + length / 3 + 1, spin(m, length, angle, true), 5);
            }
        }
        blob(c, m, 40, m, 7);
        // Mirante em volta do tronco, com escada por dentro.
        for (int y = 1; y <= 13; y++) {
            c.set(m, y, m + 3, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
            c.set(m, y, m + 4, Blocks.SPRUCE_LOG);
        }
        c.cylinder(m, m, 10, 13, 13, Blocks.SPRUCE_PLANKS, true);
        c.set(m, 13, m + 3, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        c.cylinder(m, m, 10, 14, 14, Blocks.SPRUCE_FENCE, false);
        c.cylinder(m, m, 4, 14, 17, Blocks.AIR, true);
        c.box(m - 1, 14, m - 6, m + 1, 16, m - 3, Blocks.AIR);
        for (int i = 0; i < 10; i++) {
            double angle = i * Math.PI / 5;
            c.lantern(spin(m, 8, angle, false), 12, spin(m, 8, angle, true), true);
        }
        cornerLamps(c);
    }

    private static void blob(Canvas c, int a, int y, int b, int radius) {
        for (int i = -radius / 2; i <= radius / 2; i++) {
            double ring = Math.sqrt(Math.max(1, radius * radius - i * i * 4.0));
            for (int da = -radius; da <= radius; da++) {
                for (int db = -radius; db <= radius; db++) {
                    if (Math.hypot(da, db) <= ring) {
                        c.raw(a + da, y + i, b + db, Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true));
                    }
                }
            }
        }
        c.lantern(a, y - radius / 2 - 1, b, true);
    }
}
