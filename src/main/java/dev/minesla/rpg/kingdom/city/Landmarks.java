package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.decor.DecorBlocks;
import dev.minesla.rpg.decor.Drink;
import dev.minesla.rpg.decor.KegBlock;
import dev.minesla.rpg.kingdom.world.Country;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Os prédios únicos: castelo, catedral, universidade, guildas, estação e os que cada cidade tem de só dela. */
public final class Landmarks {
    private static final Look R = Look.ROYAL;
    private static final Drink[] KEGS = {Drink.BEER, Drink.MEAD, Drink.CIDER, Drink.RED_WINE, Drink.WHITE_WINE};
    private static final String[] STUDY = {"book_pile", "scrolls", "quill", "open_map"};

    private Landmarks() {}

    /** Onde o banqueiro fica, a partir da frente do banco. */
    public static final int BANK_KEEPER_B = 12;

    /** Uma cadeira de taverna: onde fica, no desenho do prédio, e para que lado olha quem senta. */
    public record Chair(int a, int b, Direction facing) {}

    /** As mesas da estalagem e das guildas, como (a, b). Cada uma tem uma cadeira de cada lado. */
    private static List<int[]> tables(Landmark kind, int w, int d) {
        List<int[]> tables = new ArrayList<>();
        if (kind == Landmark.INN) {
            for (int a = 7; a < w - 9; a += 5) {
                for (int b = 8; b < d - 11; b += 5) {
                    tables.add(new int[] {a, b});
                }
            }
            return tables;
        }
        boolean headquarters = kind == Landmark.GUILD_HQ;
        int a1 = w - 2;
        for (int a : headquarters ? new int[] {6, 11, a1 - 11, a1 - 6} : new int[] {5, a1 - 4}) {
            for (int b = 7; b < d - 8; b += 5) {
                // Os dois cantos da frente da sede são torres.
                if (!headquarters || b > 7 || a == 11 || a == a1 - 11) {
                    tables.add(new int[] {a, b});
                }
            }
        }
        return tables;
    }

    /** Os lugares de um prédio em que alguém pode passar a tarde sentado. */
    public static List<Chair> chairs(Lot lot) {
        if (lot.landmark() != Landmark.INN && lot.landmark() != Landmark.GUILD && lot.landmark() != Landmark.GUILD_HQ) {
            return List.of();
        }
        return tables(lot.landmark(), lot.width(), lot.depth()).stream()
                .flatMap(at -> Stream.of(new Chair(at[0] - 1, at[1], Direction.EAST), new Chair(at[0] + 1, at[1], Direction.WEST))).toList();
    }

    /** Uma mesa posta, com as duas cadeiras. */
    private static void table(Canvas c, RandomSource taste, int a, int b) {
        String[] served = {"beer", "beer", "mead", "cider", "red_wine", "bread_basket", "cheese_board", "wooden_mug", "candelabra", "fruit_bowl"};
        c.decor("table", a, 1, b, Direction.NORTH);
        c.decor(served[taste.nextInt(served.length)], a, 2, b, taste.nextBoolean() ? Direction.EAST : Direction.WEST);
        c.decor("chair", a - 1, 1, b, Direction.EAST);
        c.decor("chair", a + 1, 1, b, Direction.WEST);
    }

    /** Um barril cheio, deitado, com a torneira para {@code facing}. */
    private static void keg(Canvas c, int a, int y, int b, Direction facing, Drink drink) {
        KegBlock keg = (KegBlock) DecorBlocks.get("keg");
        c.raw(a, y, b, keg.with(keg.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing), drink, KegBlock.CAPACITY));
    }

    static void build(Canvas c, Lot lot) {
        RandomSource random = c.random();
        switch (lot.landmark()) {
            case CASTLE -> castle(c);
            case CATHEDRAL -> cathedral(c);
            case MAGE_TOWER -> mageTower(c);
            case STATUE -> statue(c);
            case UNIVERSITY -> university(c);
            case GARDEN -> garden(c, random);
            case THEATER -> theater(c);
            case BARRACKS -> barracks(c);
            case WORKSHOP -> workshop(c, random);
            case MARKET_HALL -> market(c);
            case INN -> inn(c, random);
            case FORGE -> forge(c);
            case WINDMILL -> windmill(c);
            case BATHHOUSE -> bathhouse(c);
            case STATION -> station(c);
            case BONFIRE -> bonfire(c, random);
            case GUILD_HQ -> guild(c, 3, true);
            case GUILD -> guild(c, 2, false);
            case MINE -> mine(c, random);
            case HARBOR -> harbor(c, random);
            case SAWMILL -> sawmill(c, random);
            case HOT_SPRINGS -> hotSprings(c, random);
            case LODGE -> lodge(c, random);
            case PEARL_HARBOR -> harbor(c, random);
            case BANK -> bank(c);
            case WALL_TOWER -> roundTower(c, 8, 8, 7, 21, Blocks.POLISHED_DIORITE, R);
            case GATE -> gate(c);
            case PORTAL_SQUARE -> Plazas.starGates(c);
            default -> TownSpecials.build(c, lot, random);
        }
    }

    /** Um salão grande: paredes, janelas altas, colunas por dentro e telhado íngreme. Devolve a altura da cumeeira. */
    static int hall(Canvas c, Look look, int a0, int b0, int a1, int b1, int height, boolean along, boolean steep) {
        c.foundation(a0, b0, a1, b1, look.base());
        c.box(a0, 0, b0, a1, 0, b1, look.plank());
        c.walls(a0, 0, b0, a1, 1, b1, look.base());
        c.box(a0 + 1, 1, b0 + 1, a1 - 1, height, b1 - 1, Blocks.AIR);
        c.walls(a0, 2, b0, a1, height, b1, look.wall());
        for (int a = a0; a <= a1; a += 5) {
            c.box(a, 1, b0, a, height, b0, look.post());
            c.box(a, 1, b1, a, height, b1, look.post());
        }
        for (int b = b0; b <= b1; b += 5) {
            c.box(a0, 1, b, a0, height, b, look.post());
            c.box(a1, 1, b, a1, height, b, look.post());
        }
        c.box(a1, 1, b0, a1, height, b0, look.post());
        c.box(a1, 1, b1, a1, height, b1, look.post());
        for (int a = a0 + 2; a < a1 - 1; a += 5) {
            c.box(a, 3, b0, a + 1, height - 1, b0, look.glass());
            c.box(a, 3, b1, a + 1, height - 1, b1, look.glass());
        }
        for (int b = b0 + 2; b < b1 - 1; b += 5) {
            c.box(a0, 3, b, a0, height - 1, b + 1, look.glass());
            c.box(a1, 3, b, a1, height - 1, b + 1, look.glass());
        }
        // Tesouras do telhado com luminárias, para o salão não ficar escuro.
        for (int s = (along ? a0 : b0) + 5; s < (along ? a1 : b1) - 1; s += 6) {
            for (int p = (along ? b0 : a0) + 1; p < (along ? b1 : a1); p++) {
                if (along) {
                    c.log(s, height + 1, p, look.post(), Direction.Axis.Z);
                } else {
                    c.log(p, height + 1, s, look.post(), Direction.Axis.X);
                }
            }
            int middle = ((along ? b0 : a0) + (along ? b1 : a1)) / 2;
            for (int p : new int[] {middle - 4, middle + 4}) {
                if (along) {
                    c.lantern(s, height, p, true);
                } else {
                    c.lantern(p, height, s, true);
                }
            }
        }
        return c.gable(a0, b0, a1, b1, height + 1, along, steep, look.stairs(), look.roof(), look.wall(), 1);
    }

    static void doubleDoor(Canvas c, Look look, int middle, int b) {
        c.box(middle - 2, 1, b, middle + 3, 4, b, look.post());
        c.door(middle, 1, b, look.door(), Direction.SOUTH);
        c.set(middle + 1, 1, b, look.door().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                .setValue(BlockStateProperties.DOOR_HINGE, DoorHingeSide.RIGHT));
        c.set(middle + 1, 2, b, look.door().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                .setValue(BlockStateProperties.DOOR_HINGE, DoorHingeSide.RIGHT)
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        for (int a = middle - 1; a <= middle + 2; a++) {
            c.stair(a, 0, b - 1, Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false);
        }
    }

    static void roundTower(Canvas c, int a, int b, double radius, int height, Block wall, Look look) {
        c.cylinder(a, b, radius, -4, 0, Blocks.STONE_BRICKS, true);
        c.cylinder(a, b, radius, 1, height, wall, false);
        c.cylinder(a, b, radius - 1, 1, height, Blocks.AIR, true);
        c.cylinder(a, b, radius, 1, height, wall, false);
        for (int y = 5; y < height; y += 6) {
            c.cylinder(a, b, radius - 1, y, y, look.plank(), true);
            c.lantern(a, y - 1, b, true);
            int reach = (int) Math.floor(radius);
            c.box(a, y + 2, b - reach, a, y + 3, b - reach, look.glass());
            c.box(a, y + 2, b + reach, a, y + 3, b + reach, look.glass());
            c.box(a - reach, y + 2, b, a - reach, y + 3, b, look.glass());
            c.box(a + reach, y + 2, b, a + reach, y + 3, b, look.glass());
        }
        c.cylinder(a, b, radius + 1, height + 1, height + 1, Blocks.STONE_BRICKS, true);
        int tip = c.cone(a, b, radius + 1, height + 2, 2, look.roof());
        c.box(a, tip, b, a, tip + 2, b, look.fence());
        if (c.palette.roof == Palette.Roof.RODS) {
            c.set(a, tip + 3, b, Blocks.LIGHTNING_ROD);
        }
        c.box(a + 1, tip + 1, b, a + 3, tip + 2, b, Blocks.LIGHT_BLUE_WOOL);
    }

    static void battlements(Canvas c, int a0, int b0, int a1, int b1, int y, Block block) {
        for (int a = a0; a <= a1; a++) {
            if ((a - a0) % 3 != 2) {
                c.set(a, y, b0, block);
                c.set(a, y, b1, block);
            }
        }
        for (int b = b0; b <= b1; b++) {
            if ((b - b0) % 3 != 2) {
                c.set(a0, y, b, block);
                c.set(a1, y, b, block);
            }
        }
    }

    /** Muralha interna, quatro torres, pátio, alas laterais e a sala do trono no fundo. */
    /** Distância da frente do castelo até o trono. */
    public static int throne(int depth) {
        return depth - 20;
    }

    private static void castle(Canvas c) {
        int a1 = c.w - 1;
        int b1 = c.d - 1;
        int middle = c.w / 2;
        c.box(0, -4, 0, a1, -1, b1, Blocks.STONE_BRICKS);
        c.box(0, 0, 0, a1, 0, b1, Blocks.POLISHED_ANDESITE);
        for (int thick = 6; thick < 10; thick++) {
            c.walls(thick, 1, thick, a1 - thick, 13, b1 - thick, thick == 6 ? Blocks.POLISHED_DIORITE : Blocks.STONE_BRICKS);
        }
        battlements(c, 6, 6, a1 - 6, b1 - 6, 14, Blocks.POLISHED_DIORITE);
        for (int a = 14; a < a1 - 8; a += 12) {
            c.box(a, 1, 5, a + 1, 15, 5, Blocks.STONE_BRICKS);
            c.box(a, 6, 4, a, 11, 4, Blocks.BLUE_WOOL);
        }
        for (int[] corner : new int[][] {{8, 8}, {a1 - 8, 8}, {8, b1 - 8}, {a1 - 8, b1 - 8}}) {
            roundTower(c, corner[0], corner[1], 8, 26, Blocks.POLISHED_DIORITE, R);
        }
        // Portão principal, entre duas torres.
        roundTower(c, middle - 9, 7, 5, 20, Blocks.CALCITE, R);
        roundTower(c, middle + 9, 7, 5, 20, Blocks.CALCITE, R);
        c.box(middle - 4, 1, 5, middle + 4, 16, 10, Blocks.CALCITE);
        c.box(middle - 3, 1, 4, middle + 3, 7, 11, Blocks.AIR);
        c.box(middle - 3, 7, 6, middle + 3, 7, 6, Blocks.IRON_BARS);
        c.box(middle - 2, 0, 0, middle + 2, 0, 44, Blocks.SMOOTH_QUARTZ);
        // Pátio com fonte congelada, pinheiros e luminárias.
        c.cylinder(middle, 28, 7, 0, 1, Blocks.POLISHED_DIORITE, false);
        c.cylinder(middle, 28, 5.8, 0, 0, c.palette.country == Country.NEVARIA ? Blocks.BLUE_ICE : Blocks.WATER, true);
        c.box(middle, 1, 28, middle, 5, 28, Blocks.PACKED_ICE);
        c.cylinder(middle, 28, 1.5, 6, 6, Blocks.BLUE_ICE, true);
        for (int side : new int[] {-1, 1}) {
            for (int b = 18; b <= 38; b += 10) {
                Houses.tree(c, middle + side * 22, 1, b, 9);
                lamp(c, middle + side * 12, 1, b);
            }
        }
        // Alas laterais: criados e guardas de um lado, biblioteca do outro.
        int west = hall(c, R, 12, 46, 34, b1 - 14, 9, false, false);
        hall(c, R, a1 - 34, 46, a1 - 12, b1 - 14, 9, false, false);
        for (int b = 50; b < b1 - 18; b += 4) {
            c.bed(14, 1, b, R.bed(), Direction.WEST);
            c.box(a1 - 32, 1, b, a1 - 22, 3, b, Blocks.BOOKSHELF);
        }
        c.door(34, 1, 60, R.door(), Direction.WEST);
        c.door(a1 - 34, 1, 60, R.door(), Direction.EAST);
        // A torre de menagem com a sala do trono.
        int k0 = middle - 19;
        int k1 = middle + 19;
        int kb = 44;
        int top = hall(c, R, k0, kb, k1, b1 - 14, 16, false, true);
        doubleDoor(c, R, middle, kb);
        for (int[] corner : new int[][] {{k0, kb}, {k1, kb}, {k0, b1 - 14}, {k1, b1 - 14}}) {
            roundTower(c, corner[0], corner[1], 4, Math.max(34, west), Blocks.CALCITE, R);
        }
        for (int b = kb + 7; b < b1 - 20; b += 7) {
            for (int a : new int[] {middle - 10, middle + 10}) {
                c.box(a, 1, b, a, 16, b, Blocks.QUARTZ_PILLAR);
                c.box(a, 9, b - 1, a, 13, b - 1, Blocks.BLUE_WOOL);
            }
        }
        for (int b = kb + 1; b < b1 - 22; b++) {
            for (int a = middle - 2; a <= middle + 2; a++) {
                c.decor("runner", a, 1, b, Direction.NORTH);
            }
        }
        for (int b = kb + 10; b < b1 - 22; b += 7) {
            c.decor("armor_display", middle - 10, 1, b, Direction.EAST);
            c.decor("armor_display", middle + 10, 1, b, Direction.WEST);
        }
        c.box(middle - 1, 10, b1 - 14, middle + 1, 13, b1 - 14, Blocks.AIR);
        for (int a = middle - 1; a <= middle + 1; a++) {
            for (int y = 10; y <= 13; y++) {
                c.decor("crest_glass", a, y, b1 - 14, Direction.NORTH);
            }
        }
        int throne = throne(c.d);
        c.box(middle - 6, 1, throne - 2, middle + 6, 1, throne + 3, Blocks.SMOOTH_QUARTZ);
        c.box(middle - 4, 2, throne, middle + 4, 2, throne + 3, Blocks.POLISHED_DIORITE);
        for (int a = middle - 4; a <= middle + 4; a++) {
            c.stair(a, 2, throne - 1, Blocks.QUARTZ_STAIRS, Direction.SOUTH, false);
        }
        for (int a = middle - 6; a <= middle + 6; a++) {
            c.stair(a, 1, throne - 3, Blocks.QUARTZ_STAIRS, Direction.SOUTH, false);
        }
        c.box(middle - 1, 3, throne + 2, middle + 1, 7, throne + 2, Blocks.BLUE_ICE);
        c.decor("throne", middle, 3, throne + 1, Direction.NORTH);
        c.decor("standard", middle - 1, 5, throne + 1, Direction.NORTH);
        c.decor("standard", middle + 1, 5, throne + 1, Direction.NORTH);
        c.decor("candelabra", middle - 3, 3, throne + 1, Direction.NORTH);
        c.decor("candelabra", middle + 3, 3, throne + 1, Direction.NORTH);
        c.set(middle, 8, throne + 2, Blocks.SEA_LANTERN);
        for (int a : new int[] {middle - 5, middle + 5}) {
            c.box(a, 2, throne + 1, a, 4, throne + 1, Blocks.PACKED_ICE);
            c.lantern(a, 5, throne + 1, false);
        }
        // Pináculo sobre a cumeeira.
        c.box(middle, top + 1, (kb + b1 - 14) / 2, middle, top + 9, (kb + b1 - 14) / 2, Blocks.CALCITE);
        c.set(middle, top + 10, (kb + b1 - 14) / 2, Blocks.LIGHTNING_ROD);
    }

    /** Portão da muralha: duas torres e uma passagem alta entre elas. */
    private static void gate(Canvas c) {
        int m = c.w / 2;
        c.box(m - 8, 9, 2, m + 7, 16, 14, Blocks.POLISHED_DIORITE);
        battlements(c, m - 8, 2, m + 7, 14, 17, Blocks.POLISHED_DIORITE);
        for (int side : new int[] {m - 8, m + 7}) {
            c.box(side, -2, 2, side, 9, 14, Blocks.STONE_BRICKS);
        }
        for (int a = m - 7; a <= m + 6; a++) {
            if (a < m - 4 || a > m + 3) {
                c.box(a, 8, 2, a, 8, 14, Blocks.STONE_BRICKS);
            }
            c.set(a, 9, 1, Blocks.IRON_BARS);
        }
        for (int b = 4; b < 14; b += 4) {
            c.lantern(m - 5, 7, b, true);
            c.lantern(m + 4, 7, b, true);
        }
        roundTower(c, m - 13, 8, 5.5, 25, Blocks.CALCITE, R);
        roundTower(c, m + 12, 8, 5.5, 25, Blocks.CALCITE, R);
        c.box(m - 2, 11, 1, m + 1, 15, 1, Blocks.BLUE_WOOL);
    }

    static void lamp(Canvas c, int a, int y, int b) {
        c.decor("street_lamp", a, y, b, Direction.NORTH);
    }

    private static void cathedral(Canvas c) {
        int middle = c.w / 2;
        int a0 = middle - 12;
        int a1 = middle + 12;
        int b1 = c.d - 4;
        int top = hall(c, R, a0, 8, a1, b1, 15, false, true);
        hall(c, R, middle - 22, 42, middle + 22, 60, 11, true, true);
        c.box(a0 + 1, 1, 42, a1 - 1, 12, 60, Blocks.AIR);
        doubleDoor(c, R, middle, 8);
        for (int a : new int[] {a0, a1}) {
            roundTower(c, a, 8, 5, 34, Blocks.CALCITE, R);
        }
        // Rosácea e contrafortes.
        for (int a = -3; a <= 3; a++) {
            for (int y = -3; y <= 3; y++) {
                if (a * a + y * y <= 10) {
                    c.set(middle + a, 13 + y, 8, a * a + y * y <= 3 ? Blocks.YELLOW_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS);
                }
            }
        }
        for (int b = 14; b < 40; b += 6) {
            for (int side : new int[] {a0 - 2, a1 + 2}) {
                c.box(side, 0, b, side, 9, b, Blocks.STONE_BRICKS);
                c.box(Math.min(side, side < middle ? a0 - 1 : a1 + 1), 9, b, Math.max(side, side < middle ? a0 - 1 : a1 + 1), 10, b, Blocks.STONE_BRICKS);
            }
            for (int i = 0; i < 8; i += 2) {
                for (int a : new int[] {a0 + 4 + i, middle + 3 + i}) {
                    c.decor("bench", a, 1, b, Direction.SOUTH);
                    c.decor("bench", a, 1, b + 3, Direction.SOUTH);
                }
            }
        }
        c.box(middle - 4, 1, b1 - 8, middle + 4, 1, b1 - 3, Blocks.SMOOTH_QUARTZ);
        c.box(middle - 1, 2, b1 - 5, middle + 1, 2, b1 - 5, Blocks.QUARTZ_PILLAR);
        c.box(middle, 3, b1 - 3, middle, 9, b1 - 3, Blocks.BLUE_ICE);
        c.box(middle - 2, 7, b1 - 3, middle + 2, 7, b1 - 3, Blocks.BLUE_ICE);
        for (int a : new int[] {middle - 3, middle + 3}) {
            c.set(a, 2, b1 - 5, Blocks.SEA_LANTERN);
            c.decor("candelabra", a, 3, b1 - 5, Direction.NORTH);
        }
        c.box(middle, top + 1, 51, middle, top + 8, 51, Blocks.CALCITE);
    }

    private static void mageTower(Canvas c) {
        int m = c.w / 2;
        roundTower(c, m, m, 9, 46, Blocks.CALCITE, new Look(Blocks.STONE_BRICKS, Blocks.CALCITE, Blocks.CALCITE, Blocks.WARPED_STEM,
                Blocks.WARPED_STAIRS, Blocks.WARPED_PLANKS, Blocks.WARPED_SLAB, Blocks.WARPED_PLANKS, Blocks.WARPED_TRAPDOOR, Blocks.WARPED_DOOR,
                Blocks.WARPED_FENCE, Blocks.PURPLE_STAINED_GLASS_PANE, Blocks.PURPLE_CARPET, Blocks.PURPLE_BED));
        for (int y = 9; y < 44; y += 11) {
            c.cylinder(m, m, 9, y, y, Blocks.AMETHYST_BLOCK, false);
        }
        c.box(m - 1, 1, m - 9, m + 1, 3, m - 8, Blocks.AIR);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            int a = m + (int) Math.round(Math.cos(angle) * 17);
            int b = m + (int) Math.round(Math.sin(angle) * 17);
            c.box(a, 0, b, a, 3 + i % 3, b, Blocks.AMETHYST_BLOCK);
            c.set(a, 4 + i % 3, b, Blocks.SEA_LANTERN);
            c.box(m + (a - m) / 3, 1, m + (b - m) / 3, m + (a - m) / 3, 3, m + (b - m) / 3, Blocks.BOOKSHELF);
        }
        // Escada em caracol até o alto.
        for (int y = 1; y < 42; y++) {
            double angle = y * 0.35;
            int a = m + (int) Math.round(Math.cos(angle) * 6);
            int b = m + (int) Math.round(Math.sin(angle) * 6);
            c.box(a - 1, y + 1, b - 1, a + 1, y + 3, b + 1, Blocks.AIR);
            c.slab(a, y, b, Blocks.WARPED_SLAB, true);
            c.slab(a + (a > m ? -1 : 1), y, b, Blocks.WARPED_SLAB, true);
        }
        c.set(m, 1, m, Blocks.ENCHANTING_TABLE);
    }

    private static void statue(Canvas c) {
        int m = c.w / 2;
        c.box(m - 7, 0, m - 7, m + 7, 0, m + 7, Blocks.POLISHED_DIORITE);
        c.box(m - 3, 1, m - 3, m + 3, 3, m + 3, Blocks.STONE_BRICKS);
        c.box(m - 2, 4, m - 1, m - 1, 9, m, Blocks.CALCITE);
        c.box(m + 1, 4, m - 1, m + 2, 9, m, Blocks.CALCITE);
        c.box(m - 2, 9, m - 1, m + 2, 15, m + 1, Blocks.CALCITE);
        c.box(m - 4, 13, m - 1, m - 3, 15, m, Blocks.CALCITE);
        c.box(m - 1, 16, m - 1, m + 1, 18, m + 1, Blocks.POLISHED_DIORITE);
        c.set(m, 19, m, Blocks.GOLD_BLOCK);
        c.box(m + 3, 9, m - 1, m + 4, 15, m, Blocks.CALCITE);
        c.box(m + 4, 4, m - 3, m + 4, 20, m - 3, Blocks.BLUE_ICE);
        c.box(m + 3, 9, m - 3, m + 5, 9, m - 3, Blocks.POLISHED_ANDESITE);
        for (int a : new int[] {3, c.w - 4}) {
            for (int b : new int[] {3, c.d - 4}) {
                lamp(c, a, 1, b);
                Houses.tree(c, a == 3 ? a + 4 : a - 4, 1, b, 7);
            }
        }
        for (int side : new int[] {-1, 1}) {
            c.decor("bench", m, 1, m + side * 9, side < 0 ? Direction.NORTH : Direction.SOUTH);
        }
    }

    private static void university(Canvas c) {
        int a1 = c.w - 3;
        int b1 = c.d - 3;
        hall(c, R, 2, 6, 20, b1, 10, false, true);
        hall(c, R, a1 - 18, 6, a1, b1, 10, false, true);
        hall(c, R, 20, b1 - 20, a1 - 18, b1, 12, true, true);
        c.box(20, 1, b1 - 14, 20, 3, b1 - 12, Blocks.AIR);
        c.box(a1 - 18, 1, b1 - 14, a1 - 18, 3, b1 - 12, Blocks.AIR);
        int middle = c.w / 2;
        doubleDoor(c, R, middle, b1 - 20);
        roundTower(c, middle, b1 - 4, 5, 30, Blocks.CALCITE, R);
        for (int b = 10; b < b1 - 4; b += 4) {
            c.box(5, 1, b, 15, 4, b, Blocks.BOOKSHELF);
            for (int a = a1 - 14; a < a1 - 4; a += 3) {
                c.decor("chair", a, 1, b, Direction.SOUTH);
                c.decor("table", a, 1, b + 1, Direction.SOUTH);
                c.decor(STUDY[(a + b) % STUDY.length], a, 2, b + 1, Direction.NORTH);
            }
        }
        c.box(22, 0, 2, a1 - 20, 0, b1 - 21, Blocks.GRASS_BLOCK);
        c.box(middle - 1, 0, 0, middle + 2, 0, b1 - 21, Blocks.POLISHED_ANDESITE);
        for (int b = 8; b < b1 - 24; b += 10) {
            Houses.tree(c, middle - 9, 1, b, 8);
            Houses.tree(c, middle + 9, 1, b, 8);
            lamp(c, middle - 4, 1, b);
        }
        c.door(11, 1, 6, R.door(), Direction.SOUTH);
        c.door(a1 - 9, 1, 6, R.door(), Direction.SOUTH);
    }

    /** Estufa de vidro, lago congelado e canteiros. */
    private static void garden(Canvas c, RandomSource random) {
        int m = c.w / 2;
        c.box(0, 0, 0, c.w - 1, 0, c.d - 1, Blocks.GRASS_BLOCK);
        for (int a = 0; a < c.w; a++) {
            for (int b = 0; b < c.d; b++) {
                double lake = Math.hypot((a - m) / 1.5, b - 30.0);
                if (lake < 13) {
                    c.set(a, 0, b, lake > 11.8 ? Blocks.STONE_BRICKS : Blocks.ICE);
                    if (lake <= 11.8) {
                        c.set(a, -1, b, Blocks.WATER);
                    }
                } else if (Math.abs(a - m) < 3 || Math.abs(b - 50) < 3 || Math.abs(lake - 16) < 1.6) {
                    c.set(a, 0, b, Blocks.POLISHED_ANDESITE);
                }
            }
        }
        c.box(m - 19, 1, 62, m + 19, 11, 88, Blocks.AIR);
        c.walls(m - 19, 1, 62, m + 19, 6, 88, Blocks.GLASS);
        for (int a = m - 19; a <= m + 19; a += 6) {
            c.box(a, 1, 62, a, 6, 62, Blocks.STRIPPED_SPRUCE_LOG);
            c.box(a, 1, 88, a, 6, 88, Blocks.STRIPPED_SPRUCE_LOG);
        }
        for (int i = 0; i <= 13; i++) {
            int y = 7 + i / 2;
            c.box(m - 19, y, 62 + i, m + 19, y, 62 + i, Blocks.GLASS);
            c.box(m - 19, y, 88 - i, m + 19, y, 88 - i, Blocks.GLASS);
            c.box(m - 19, 7, 62 + i, m - 19, y, 62 + i, Blocks.GLASS);
            c.box(m + 19, 7, 62 + i, m + 19, y, 62 + i, Blocks.GLASS);
            c.box(m - 19, 7, 88 - i, m - 19, y, 88 - i, Blocks.GLASS);
            c.box(m + 19, 7, 88 - i, m + 19, y, 88 - i, Blocks.GLASS);
        }
        c.box(m - 1, 1, 62, m + 1, 3, 62, Blocks.AIR);
        Block[] flowers = {Blocks.BLUE_ORCHID, Blocks.CORNFLOWER, Blocks.ALLIUM, Blocks.WHITE_TULIP, Blocks.OXEYE_DAISY, Blocks.LILY_OF_THE_VALLEY};
        for (int a = m - 17; a <= m + 17; a++) {
            for (int b = 64; b <= 86; b++) {
                boolean path = Math.abs(a - m) < 2 || b == 75;
                c.set(a, 0, b, path ? Blocks.POLISHED_ANDESITE : Blocks.GRASS_BLOCK);
                int flower = random.nextInt(flowers.length * 2);
                if (!path && flower < flowers.length) {
                    c.set(a, 1, b, flowers[(a / 4 + b / 4 & 7) % flowers.length]);
                }
                if (a % 8 == 0 && b % 8 == 4) {
                    lamp(c, a, 1, b);
                }
            }
        }
        for (int i = 0; i < 34; i++) {
            int a = 4 + random.nextInt(c.w - 8);
            int b = 4 + random.nextInt(c.d - 8);
            int height = 6 + random.nextInt(6);
            boolean free = Math.hypot((a - m) / 1.5, b - 30.0) > 19 && Math.abs(a - m) > 6 && Math.abs(b - 50) > 6
                    && !(Math.abs(a - m) < 23 && b > 58 && b < 92);
            if (free) {
                Houses.tree(c, a, 1, b, height);
            }
        }
        for (int b = 6; b < c.d; b += 11) {
            lamp(c, m - 4, 1, b);
            lamp(c, m + 4, 1, b);
            if (b < c.d - 6) {
                c.decor("bench", m - 4, 1, b + 4, Direction.EAST);
                c.decor("bench", m + 4, 1, b + 5, Direction.WEST);
            }
        }
    }

    private static void theater(Canvas c) {
        int m = c.w / 2;
        c.box(2, -3, 2, c.w - 3, 0, c.d - 3, Blocks.STONE_BRICKS);
        c.cylinder(m, m, 25, 0, 14, Blocks.CALCITE, false);
        c.cylinder(m, m, 24, 1, 16, Blocks.AIR, true);
        c.cylinder(m, m, 25, 1, 14, Blocks.CALCITE, false);
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12;
            int a = m + (int) Math.round(Math.cos(angle) * 25);
            int b = m + (int) Math.round(Math.sin(angle) * 25);
            c.box(a, 0, b, a, 15, b, Blocks.QUARTZ_PILLAR);
        }
        c.cylinder(m, m, 26, 15, 15, Blocks.POLISHED_DIORITE, false);
        c.cone(m, m, 26, 16, 0.42, Blocks.DARK_PRISMARINE);
        // Arquibancada em volta do palco, com corredor no meio.
        for (int row = 0; row < 6; row++) {
            double radius = 11 + row * 2.2;
            for (int a = -24; a <= 24; a++) {
                for (int b = -24; b <= 6; b++) {
                    double distance = Math.hypot(a, b);
                    if (distance >= radius && distance < radius + 2.2 && Math.abs(a) > 2) {
                        c.box(m + a, 1, m + b, m + a, 1 + row / 2, m + b, Blocks.SPRUCE_PLANKS);
                        c.stair(m + a, 2 + row / 2, m + b, Blocks.DARK_OAK_STAIRS, Direction.NORTH, false);
                    }
                }
            }
        }
        c.box(m - 13, 1, m + 9, m + 13, 2, m + 18, Blocks.DARK_OAK_PLANKS);
        c.box(m - 13, 3, m + 18, m + 13, 11, m + 18, Blocks.RED_WOOL);
        c.box(m - 13, 3, m + 10, m - 11, 11, m + 10, Blocks.RED_WOOL);
        c.box(m + 11, 3, m + 10, m + 13, 11, m + 10, Blocks.RED_WOOL);
        for (int a = m - 10; a <= m + 10; a += 5) {
            c.lantern(a, 3, m + 9, false);
        }
        c.box(m - 2, 1, 2, m + 2, 5, 5, Blocks.AIR);
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            c.set(m + (int) Math.round(Math.cos(angle) * 23), 9, m + (int) Math.round(Math.sin(angle) * 23), Blocks.SEA_LANTERN);
        }
    }

    private static void barracks(Canvas c) {
        int a1 = c.w - 1;
        c.box(0, 0, 0, a1, 0, c.d - 1, Blocks.GRAVEL);
        c.walls(0, 1, 0, a1, 4, c.d - 1, Blocks.STONE_BRICKS);
        battlements(c, 0, 0, a1, c.d - 1, 5, Blocks.STONE_BRICKS);
        int m = c.w / 2;
        c.box(m - 3, 1, 0, m + 3, 4, 0, Blocks.AIR);
        Look look = new Look(Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.DARK_OAK_LOG, Blocks.DEEPSLATE_TILE_STAIRS,
                Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_SLAB, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_TRAPDOOR, Blocks.SPRUCE_DOOR,
                Blocks.SPRUCE_FENCE, Blocks.IRON_BARS, Blocks.GRAY_CARPET, Blocks.GRAY_BED);
        hall(c, look, 4, c.d - 20, a1 - 4, c.d - 4, 7, true, false);
        doubleDoor(c, look, m, c.d - 20);
        for (int a = 8; a < a1 - 8; a += 3) {
            c.bed(a, 1, c.d - 7, look.bed(), Direction.SOUTH);
        }
        for (int a : new int[] {m - 5, m + 6}) {
            c.decor("armor_display", a, 1, c.d - 19, Direction.SOUTH);
        }
        for (int a : new int[] {7, a1 - 7}) {
            roundTower(c, a, 7, 5, 14, Blocks.STONE_BRICKS, look);
        }
        for (int a = 18; a < a1 - 16; a += 7) {
            c.box(a, 1, 14, a, 2, 14, Blocks.HAY_BLOCK);
            c.set(a, 3, 14, Blocks.CARVED_PUMPKIN);
            c.decor("training_target", a, 1, 30, Direction.NORTH);
        }
        lamp(c, m - 6, 1, 6);
        lamp(c, m + 6, 1, 6);
        lamp(c, 16, 1, 22);
        lamp(c, a1 - 16, 1, 22);
    }

    static Look timber(Block roofStairs, Block roof, Block slab) {
        return new Look(Blocks.COBBLESTONE, Blocks.WHITE_TERRACOTTA, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_LOG, roofStairs, roof, slab,
                Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_TRAPDOOR, Blocks.SPRUCE_DOOR, Blocks.SPRUCE_FENCE, Blocks.GLASS_PANE, Blocks.RED_CARPET, Blocks.RED_BED);
    }

    private static void workshop(Canvas c, RandomSource random) {
        Look look = timber(Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_SLAB);
        hall(c, look, 3, 5, c.w - 4, c.d - 4, 7, true, true);
        doubleDoor(c, look, c.w / 2, 5);
        Block[] benches = {Blocks.LOOM, Blocks.CARTOGRAPHY_TABLE, Blocks.STONECUTTER, Blocks.FLETCHING_TABLE, Blocks.CRAFTING_TABLE, Blocks.BARREL};
        for (int a = 7; a < c.w - 7; a += 3) {
            c.set(a, 1, 12, benches[random.nextInt(benches.length)]);
            c.set(a, 1, 20, benches[random.nextInt(benches.length)]);
            c.set(a, 1, c.d - 6, Blocks.BOOKSHELF);
        }
    }

    /** Salão aberto sobre pilares, com barracas listradas. */
    private static void market(Canvas c) {
        int a1 = c.w - 1;
        int b1 = c.d - 1;
        c.box(0, -3, 0, a1, 0, b1, Blocks.POLISHED_ANDESITE);
        c.box(1, 1, 1, a1 - 1, 9, b1 - 1, Blocks.AIR);
        for (int a = 3; a <= a1 - 3; a += 8) {
            for (int b : new int[] {15, 29, 44}) {
                c.box(a, 1, b, a, 8, b, Blocks.STRIPPED_SPRUCE_LOG);
                c.lantern(a + 1, 5, b, true);
                c.set(a + 1, 6, b, Blocks.SPRUCE_FENCE);
            }
        }
        c.box(2, 9, 14, a1 - 2, 9, 14, Blocks.SPRUCE_PLANKS);
        c.box(2, 9, 45, a1 - 2, 9, 45, Blocks.SPRUCE_PLANKS);
        c.gable(3, 14, a1 - 3, 45, 9, true, false, Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE, Blocks.SPRUCE_PLANKS, 2);
        Block[] wools = {Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.GREEN_WOOL, Blocks.YELLOW_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.ORANGE_WOOL};
        Block[] goods = {Blocks.MELON, Blocks.PUMPKIN, Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.DRIED_KELP_BLOCK, Blocks.WHITE_WOOL};
        int index = 0;
        for (int b : new int[] {5, 20, 36, 52}) {
            for (int a = 6; a < a1 - 8; a += 11) {
                stall(c, a, b, wools[index % wools.length], goods[index % goods.length]);
                index++;
            }
        }
    }

    /** Barraca de 6 por 4, montada com as mesmas peças que o jogador pode comprar. */
    static void stall(Canvas c, int a, int b, Block wool, Block goods) {
        String color = BuiltInRegistries.BLOCK.getKey(c.palette.apply(wool)).getPath().replace("_wool", "_awning");
        for (int da = 1; da < 5; da++) {
            c.decor(color, a + da, 4, b + 1, Direction.NORTH);
            c.decor(color, a + da, 4, b + 2, Direction.NORTH);
            c.decor(color + "_edge", a + da, 4, b, Direction.NORTH);
            c.decor(color + "_edge", a + da, 4, b + 3, Direction.SOUTH);
            c.decor("stall_counter", a + da, 1, b, Direction.NORTH);
        }
        for (int db = 1; db < 3; db++) {
            c.decor(color + "_edge", a, 4, b + db, Direction.WEST);
            c.decor(color + "_edge", a + 5, 4, b + db, Direction.EAST);
        }
        c.decor(color + "_corner", a, 4, b, Direction.NORTH);
        c.decor(color + "_corner", a + 5, 4, b, Direction.EAST);
        c.decor(color + "_corner", a + 5, 4, b + 3, Direction.SOUTH);
        c.decor(color + "_corner", a, 4, b + 3, Direction.WEST);
        for (int da : new int[] {0, 5}) {
            for (int db : new int[] {0, 3}) {
                for (int y = 1; y <= 3; y++) {
                    c.decor("stall_post", a + da, y, b + db, Direction.NORTH);
                }
            }
        }
        String[] crates = {"crate_of_fruit", "crate_of_vegetables", "crate_of_fish", "crate_of_bread", "crate_of_flowers"};
        int first = Math.floorMod(a * 3 + b, crates.length);
        c.decor(crates[first], a + 1, 2, b, Direction.NORTH);
        c.decor(crates[(first + 1) % crates.length], a + 2, 2, b, Direction.NORTH);
        c.decor("price_sign", a + 4, 2, b, Direction.NORTH);
        c.decor(first % 2 == 0 ? "hanging_food" : "hanging_herbs", a + 1, 3, b + 2, Direction.NORTH);
        c.set(a + 1, 1, b + 3, goods);
        c.decor("sacks", a + 3, 1, b + 3, Direction.NORTH);
        c.decor("crate", a + 4, 1, b + 3, Direction.NORTH);
        c.lantern(a + 3, 3, b + 1, true);
    }

    private static void inn(Canvas c, RandomSource random) {
        Look look = timber(Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_SLAB);
        int a1 = c.w - 3;
        int b1 = c.d - 3;
        Houses.shell(c, random, look, 2, 3, a1, b1, 3, true);
        int top = c.gable(2, 2, a1, b1, 12, true, false, look.stairs(), look.roof(), look.upper(), 1);
        for (int a : new int[] {6, a1 - 4}) {
            c.box(a, 1, b1 - 1, a + 1, top + 3, b1 - 1, Blocks.BRICKS);
            c.set(a, 1, b1 - 2, Blocks.CAMPFIRE);
        }
        RandomSource taste = c.taste();
        for (int[] at : tables(Landmark.INN, c.w, c.d)) {
            table(c, taste, at[0], at[1]);
            c.decor("chandelier", at[0], 3, at[1], Direction.NORTH);
        }
        c.decor("sign_tavern", (2 + a1) / 2 - 2, 3, 2, Direction.NORTH);
        for (int a = 7; a < a1 - 6; a += 5) {
            // O bar: balcão e bancos na frente, barris e garrafas no fundo.
            for (int i = 0; i < 4; i++) {
                c.decor("counter", a + i, 1, b1 - 5, Direction.NORTH);
            }
            c.decor("stool", a, 1, b1 - 6, Direction.SOUTH);
            c.decor("stool", a + 2, 1, b1 - 6, Direction.SOUTH);
            keg(c, a + 1, 2, b1 - 5, Direction.NORTH, KEGS[(a / 5) % KEGS.length]);
            c.decor(a % 2 == 0 ? "wooden_mug" : "bottles", a + 3, 2, b1 - 5, Direction.NORTH);
            c.decor("wine_rack", a, 1, b1 - 1, Direction.NORTH);
            c.decor("crate", a + 1, 1, b1 - 1, Direction.NORTH);
            for (int y : new int[] {5, 9}) {
                c.decor("dresser", a + 1, y, b1 - 1, Direction.NORTH);
            }
            c.bed(a, 5, b1 - 3, look.bed(), Direction.SOUTH);
            c.bed(a, 9, b1 - 3, look.bed(), Direction.SOUTH);
            c.lantern(a, 7, b1 - 6, true);
            c.lantern(a, 11, b1 - 6, true);
        }
        if (c.palette.country == Country.CINDARIA) {
            // A cama de quem viaja pelo Nether: uma âncora já carregada, ao lado da entrada.
            c.box(a1 - 5, 0, 5, a1 - 2, 0, 8, Blocks.GILDED_BLACKSTONE);
            c.raw(a1 - 3, 1, 6, Blocks.RESPAWN_ANCHOR.defaultBlockState().setValue(BlockStateProperties.RESPAWN_ANCHOR_CHARGES, 4));
            c.lantern(a1 - 3, 3, 6, true);
        }
        for (int y = 1; y <= 8; y++) {
            c.set(3, y, 5, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        }
    }

    private static void forge(Canvas c) {
        Look look = new Look(Blocks.COBBLED_DEEPSLATE, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.DARK_OAK_LOG, Blocks.DEEPSLATE_TILE_STAIRS,
                Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_SLAB, Blocks.POLISHED_ANDESITE, Blocks.DARK_OAK_TRAPDOOR, Blocks.DARK_OAK_DOOR,
                Blocks.DARK_OAK_FENCE, Blocks.IRON_BARS, Blocks.GRAY_CARPET, Blocks.GRAY_BED);
        int top = hall(c, look, 4, 6, c.w - 5, c.d - 6, 9, true, false);
        c.box(c.w / 2 - 4, 1, 6, c.w / 2 + 4, 5, 6, Blocks.AIR);
        for (int a = 11; a < c.w - 8; a += 14) {
            c.box(a - 2, 1, c.d - 10, a + 2, 5, c.d - 7, Blocks.BRICKS);
            c.box(a - 1, 2, c.d - 10, a + 1, 3, c.d - 9, Blocks.AIR);
            c.box(a - 1, 1, c.d - 9, a + 1, 1, c.d - 9, Blocks.MAGMA_BLOCK);
            c.box(a - 1, 6, c.d - 9, a + 1, top + 8, c.d - 7, Blocks.BRICKS);
            c.set(a, top + 9, c.d - 8, Blocks.CAMPFIRE);
            c.set(a, 1, 18, Blocks.ANVIL);
            c.set(a + 2, 1, 18, Blocks.SMITHING_TABLE);
            c.set(a - 2, 1, 18, Blocks.GRINDSTONE);
            c.set(a + 4, 1, 22, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        }
        c.box(6, 1, 9, 8, 2, 11, Blocks.COAL_BLOCK);
        c.decor("crate", 9, 1, 9, Direction.NORTH);
        c.decor("sacks", 9, 1, 10, Direction.NORTH);
    }

    private static void windmill(Canvas c) {
        int m = c.w / 2;
        c.box(0, 0, 0, c.w - 1, 0, c.d - 1, Blocks.GRASS_BLOCK);
        c.cylinder(m, m, 6, 0, 8, Blocks.COBBLESTONE, false);
        c.cylinder(m, m, 5, 0, 0, Blocks.SPRUCE_PLANKS, true);
        c.cylinder(m, m, 5, 9, 18, Blocks.WHITE_TERRACOTTA, false);
        c.cylinder(m, m, 5, 9, 9, Blocks.SPRUCE_PLANKS, true);
        c.cone(m, m, 6, 19, 1, Blocks.SPRUCE_PLANKS);
        c.box(m, 1, m - 6, m, 2, m - 5, Blocks.AIR);
        c.log(m, 15, m - 6, Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z);
        for (int i = 1; i <= 10; i++) {
            for (int[] arm : new int[][] {{1, 1}, {-1, -1}, {1, -1}, {-1, 1}}) {
                int a = m + arm[0] * i * 7 / 10;
                int y = 15 + arm[1] * i * 7 / 10;
                c.set(a, y, m - 7, Blocks.SPRUCE_FENCE);
                c.set(a + arm[1], y, m - 7, Blocks.WHITE_WOOL);
            }
        }
        for (int a = 2; a < 12; a += 3) {
            c.box(a, 1, c.d - 5, a + 1, 2, c.d - 4, Blocks.HAY_BLOCK);
        }
        c.lantern(m, 8, m, true);
        c.decor("well", c.w - 7, 1, 6, Direction.NORTH);
        c.decor("cart", 4, 1, 5, Direction.NORTH);
        c.decor("sacks", 8, 1, 5, Direction.NORTH);
    }

    private static void bathhouse(Canvas c) {
        int top = hall(c, R, 3, 5, c.w - 4, c.d - 4, 8, true, false);
        doubleDoor(c, R, c.w / 2, 5);
        for (int a0 : new int[] {8, c.w / 2 + 5}) {
            pool(c, a0, 12, a0 + 11, c.d - 9);
        }
        c.box(6, 1, c.d - 6, 7, top + 3, c.d - 6, Blocks.BRICKS);
    }

    /** Tanque de água quente com luz por baixo e vapor. */
    private static void pool(Canvas c, int a0, int b0, int a1, int b1) {
        c.box(a0 - 1, -3, b0 - 1, a1 + 1, 0, b1 + 1, Blocks.SMOOTH_QUARTZ);
        c.box(a0, -1, b0, a1, 0, b1, Blocks.WATER);
        for (int a = a0 + 1; a <= a1; a += 4) {
            for (int b = b0 + 1; b <= b1; b += 4) {
                c.set(a, -2, b, Blocks.SEA_LANTERN);
            }
        }
    }

    /** Estação das carruagens: cocheira coberta, baias e a plataforma onde a carruagem espera. */
    private static void station(Canvas c) {
        int a1 = c.w - 1;
        Look look = timber(Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB);
        c.box(0, -3, 0, a1, -1, c.d - 1, Blocks.STONE);
        c.box(0, 0, 0, a1, 0, c.d - 1, Blocks.COBBLESTONE);
        int m = c.w / 2;
        int hall = Math.max(20, c.d - 24);
        hall(c, look, 3, hall, a1 - 3, c.d - 3, 6, true, false);
        c.box(m - 5, 1, hall, m + 5, 5, hall, Blocks.AIR);
        for (int a = 6; a < a1 - 6; a += 6) {
            c.box(a, 1, c.d - 9, a, 2, c.d - 4, Blocks.SPRUCE_FENCE);
            c.set(a + 2, 1, c.d - 4, Blocks.HAY_BLOCK);
            c.set(a + 3, 1, c.d - 4, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        }
        // Plataforma coberta à frente.
        c.box(m - 12, 0, 4, m + 12, 0, 15, Blocks.POLISHED_ANDESITE);
        for (int a : new int[] {m - 12, m + 12}) {
            for (int b : new int[] {4, 15}) {
                c.box(a, 1, b, a, 6, b, Blocks.STRIPPED_SPRUCE_LOG);
                c.lantern(a > m ? a - 1 : a + 1, 5, b, true);
            }
        }
        c.box(m - 13, 7, 3, m + 13, 7, 16, Blocks.DARK_OAK_PLANKS);
        c.hip(m - 13, 3, m + 13, 16, 8, 1, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS);
        for (int a = m - 13; a <= m + 13; a++) {
            c.set(a, 6, 3, a % 2 == 0 ? Blocks.BLUE_WOOL : Blocks.WHITE_WOOL);
        }
    }

    private static void bonfire(Canvas c, RandomSource random) {
        int m = c.w / 2;
        for (int a = 0; a < c.w; a++) {
            for (int b = 0; b < c.d; b++) {
                c.set(a, 0, b, random.nextInt(3) == 0 ? Blocks.COARSE_DIRT : Blocks.GRAVEL);
            }
        }
        c.box(m - 1, 0, m - 1, m + 1, 0, m + 1, Blocks.COBBLESTONE);
        c.box(m - 1, 1, m - 1, m + 1, 1, m + 1, Blocks.CAMPFIRE);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            c.log(m + (int) Math.round(Math.cos(angle) * 5), 1, m + (int) Math.round(Math.sin(angle) * 5), Blocks.SPRUCE_LOG,
                    i % 4 < 2 ? Direction.Axis.Z : Direction.Axis.X);
        }
        for (int[] at : new int[][] {{3, 3}, {c.w - 10, 3}, {3, c.d - 8}, {c.w - 10, c.d - 8}}) {
            stall(c, at[0], at[1], Blocks.BROWN_WOOL, Blocks.HAY_BLOCK);
        }
    }

    /** A guilda: bandeiras, balcão no fundo, mural de missões e mesas para os aventureiros. */
    private static void guild(Canvas c, int floors, boolean headquarters) {
        RandomSource random = c.random();
        Look look = new Look(Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.WHITE_TERRACOTTA, Blocks.DARK_OAK_LOG, Blocks.DARK_PRISMARINE_STAIRS,
                Blocks.DARK_PRISMARINE, Blocks.DARK_PRISMARINE_SLAB, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_TRAPDOOR, Blocks.DARK_OAK_DOOR,
                Blocks.DARK_OAK_FENCE, Blocks.GLASS_PANE, Blocks.RED_CARPET, Blocks.RED_BED);
        int a1 = c.w - 2;
        int b1 = c.d - 2;
        int m = (1 + a1) / 2;
        Houses.shell(c, random, look, 1, 2, a1, b1, floors, false);
        int top = c.gable(1, 2, a1, b1, floors * 4, c.w > c.d, false, look.stairs(), look.roof(), look.upper(), 1);
        for (int a : new int[] {m - 4, m + 4}) {
            c.box(a, 2, 1, a, floors * 4 - 2, 1, Blocks.RED_WOOL);
            c.set(a, floors * 4 - 1, 1, Blocks.GOLD_BLOCK);
        }
        for (int floor = 0; floor < floors; floor++) {
            for (int a = 5; a < a1 - 2; a += 6) {
                for (int b = 6; b < b1 - 2; b += 6) {
                    c.lantern(a, floor * 4 + 3, b, true);
                }
            }
            for (int i = 0; i < 4 && floor < floors - 1; i++) {
                c.set(2, floor * 4 + 1 + i, 4, Blocks.LADDER.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            }
        }
        // Balcão com o mestre da guilda e o mural atrás dele.
        for (int a = m - 4; a <= m + 4; a++) {
            c.decor("counter", a, 1, b1 - 4, Direction.NORTH);
            c.box(a, 1, b1 - 1, a, 3, b1 - 1, Math.abs(a - m) == 4 ? Blocks.BOOKSHELF : Blocks.STRIPPED_DARK_OAK_WOOD);
        }
        c.lantern(m - 4, 2, b1 - 4, false);
        c.lantern(m + 4, 2, b1 - 4, false);
        for (int b = 3; b < b1 - 5; b++) {
            c.decor("runner", m, 1, b, Direction.NORTH);
        }
        RandomSource taste = c.taste();
        for (int[] at : tables(headquarters ? Landmark.GUILD_HQ : Landmark.GUILD, c.w, c.d)) {
            table(c, taste, at[0], at[1]);
        }
        // O quadro que abre as missões, os troféus atrás do balcão e o canto da bebida.
        c.decor("quest_board", m + 4, 1, 3, Direction.SOUTH);
        c.decor("sign_guild", m - 2, 3, 1, Direction.NORTH);
        List<String> trophies = DecorBlocks.ids().stream().filter(id -> id.startsWith("trophy_")).toList();
        for (int a = m - 2; a <= m + 2; a += 2) {
            c.decor(trophies.get(taste.nextInt(trophies.size())), a, 3, b1 - 2, Direction.NORTH);
        }
        c.decor("quill", m + 2, 2, b1 - 4, Direction.NORTH);
        int corner = headquarters ? 13 : 10;
        c.decor("counter", a1 - 1, 1, corner, Direction.WEST);
        keg(c, a1 - 1, 2, corner, Direction.WEST, KEGS[taste.nextInt(KEGS.length)]);
        c.decor("counter", a1 - 1, 1, corner + 1, Direction.WEST);
        c.decor("wooden_mug", a1 - 1, 2, corner + 1, Direction.WEST);
        c.decor("fireplace", 2, 1, headquarters ? 13 : 8, Direction.EAST);
        for (int a : new int[] {m - 6, m + 6}) {
            c.decor("armor_display", a, 1, b1 - 1, Direction.NORTH);
        }
        if (headquarters) {
            roundTower(c, 3, 5, 3.5, top + 6, Blocks.STONE_BRICKS, look);
            roundTower(c, a1 - 2, 5, 3.5, top + 6, Blocks.STONE_BRICKS, look);
        }
    }

    /** Banco: colunas na frente, balcão gradeado e o cofre no fundo. */
    private static void bank(Canvas c) {
        int a1 = c.w - 2;
        int b1 = c.d - 2;
        int m = c.w / 2;
        int top = hall(c, R, 1, 4, a1, b1, 8, true, false);
        doubleDoor(c, R, m, 4);
        c.box(1, 0, 1, a1, 0, 3, Blocks.SMOOTH_QUARTZ);
        for (int a = 2; a <= a1 - 1; a += (a1 - 3) / 5) {
            c.box(a, 1, 1, a, 7, 1, Blocks.QUARTZ_PILLAR);
        }
        c.box(1, 8, 1, a1, 8, 4, Blocks.SMOOTH_QUARTZ);
        c.box(m - 1, 9, 1, m + 1, Math.min(top, 11), 1, Blocks.GOLD_BLOCK);
        for (int a = 3; a <= a1 - 2; a++) {
            c.decor("counter", a, 1, BANK_KEEPER_B - 1, Direction.NORTH);
            if (Math.abs(a - m) > 2) {
                c.box(a, 2, BANK_KEEPER_B - 1, a, 3, BANK_KEEPER_B - 1, Blocks.IRON_BARS);
            }
        }
        c.box(m - 6, 1, b1 - 2, m + 6, 4, b1 - 2, Blocks.IRON_BLOCK);
        c.box(m - 1, 1, b1 - 2, m + 1, 3, b1 - 2, Blocks.IRON_BARS);
        c.box(m - 5, 1, b1 - 1, m + 5, 2, b1 - 1, Blocks.GOLD_BLOCK);
        c.decor("coin_pile", m + 2, 2, BANK_KEEPER_B - 1, Direction.NORTH);
        c.decor("coin_hoard", m - 4, 1, b1 - 3, Direction.NORTH);
        c.decor("open_treasure", m + 4, 1, b1 - 3, Direction.NORTH);
        c.decor("wall_clock", m, 4, b1 - 3, Direction.NORTH);
        lamp(c, 3, 1, 2);
        lamp(c, a1 - 2, 1, 2);
    }

    private static void mine(Canvas c, RandomSource random) {
        int m = c.w / 2;
        c.box(0, 0, 0, c.w - 1, 0, c.d - 1, Blocks.GRAVEL);
        for (int a = 6; a < c.w - 6; a++) {
            for (int b = 16; b < c.d - 2; b++) {
                double hill = 17 * (1 - Math.hypot((a - m) / 19.0, (b - 34) / 15.0)) + random.nextInt(2);
                for (int y = 0; y < hill; y++) {
                    int ore = random.nextInt(40);
                    c.set(a, y, b, y + 1 >= hill ? Blocks.SNOW_BLOCK : ore == 0 ? Blocks.COAL_ORE : ore == 1 ? Blocks.IRON_ORE
                            : ore < 8 ? Blocks.ANDESITE : Blocks.STONE);
                }
            }
        }
        // Galeria escorada que desce para dentro do morro.
        for (int i = 0; i < 26; i++) {
            int b = 16 + i;
            int y = -Math.max(0, i - 8) / 2;
            c.box(m - 2, y + 1, b, m + 2, y + 4, b, Blocks.AIR);
            c.box(m - 2, y, b, m + 2, y, b, Blocks.COBBLESTONE);
            if (i % 4 == 0) {
                c.box(m - 2, y + 1, b, m - 2, y + 3, b, Blocks.SPRUCE_LOG);
                c.box(m + 2, y + 1, b, m + 2, y + 3, b, Blocks.SPRUCE_LOG);
                c.box(m - 2, y + 4, b, m + 2, y + 4, b, Blocks.SPRUCE_PLANKS);
                c.lantern(m + 1, y + 3, b, true);
            } else if (i <= 8) {
                c.set(m, y + 1, b, Blocks.RAIL);
            }
        }
        for (int b = 4; b < 16; b++) {
            c.set(m, 1, b, Blocks.RAIL);
        }
        c.box(6, 1, 6, 9, 2, 8, Blocks.COAL_BLOCK);
        c.box(c.w - 10, 1, 6, c.w - 7, 2, 8, Blocks.RAW_IRON_BLOCK);
        lamp(c, m - 5, 1, 13);
        lamp(c, m + 5, 1, 13);
    }

    private static void harbor(Canvas c, RandomSource random) {
        c.box(0, -5, 0, c.w - 1, 0, c.d - 1, Blocks.STONE_BRICKS);
        c.box(3, -4, 14, c.w - 4, 0, c.d - 4, Blocks.WATER);
        c.box(3, 0, 14, c.w - 4, 0, c.d - 4, Blocks.AIR);
        for (int a0 : new int[] {12, 30, 48}) {
            c.box(a0, 0, 14, a0 + 3, 0, c.d - 12, Blocks.SPRUCE_PLANKS);
            for (int b = 16; b < c.d - 11; b += 6) {
                c.box(a0, -4, b, a0, 1, b, Blocks.SPRUCE_LOG);
            }
            c.lantern(a0, 2, 16, false);
            boat(c, a0 + 6, 18 + random.nextInt(5));
        }
        for (int a = 4; a < c.w - 8; a += 9) {
            stall(c, a, 4, a % 2 == 0 ? Blocks.CYAN_WOOL : Blocks.LIGHT_BLUE_WOOL, Blocks.DRIED_KELP_BLOCK);
        }
    }

    private static void boat(Canvas c, int a, int b) {
        for (int i = 0; i < 13; i++) {
            int half = i < 2 || i > 11 ? 1 : 2;
            c.box(a + 3 - half, -1, b + i, a + 3 + half, -1, b + i, Blocks.DARK_OAK_PLANKS);
            c.set(a + 3 - half, 0, b + i, Blocks.SPRUCE_PLANKS);
            c.set(a + 3 + half, 0, b + i, Blocks.SPRUCE_PLANKS);
        }
        c.box(a + 3, 0, b + 6, a + 3, 9, b + 6, Blocks.SPRUCE_LOG);
        c.box(a + 1, 4, b + 6, a + 5, 8, b + 6, Blocks.WHITE_WOOL);
    }

    private static void sawmill(Canvas c, RandomSource random) {
        Look look = timber(Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_SLAB);
        c.box(0, 0, 0, c.w - 1, 0, c.d - 1, Blocks.COARSE_DIRT);
        hall(c, look, 4, c.d - 20, c.w - 5, c.d - 4, 7, true, false);
        c.box(c.w / 2 - 6, 1, c.d - 20, c.w / 2 + 6, 5, c.d - 20, Blocks.AIR);
        for (int a = 8; a < c.w - 8; a += 8) {
            c.facing(a, 1, c.d - 12, Blocks.STONECUTTER, Direction.NORTH);
            c.log(a + 1, 1, c.d - 12, Blocks.SPRUCE_LOG, Direction.Axis.X);
            c.log(a + 2, 1, c.d - 12, Blocks.SPRUCE_LOG, Direction.Axis.X);
        }
        for (int pile = 0; pile < 4; pile++) {
            int a = 4 + pile * 11;
            for (int row = 0; row < 4; row++) {
                for (int i = row / 2; i < 6 - (row + 1) / 2; i++) {
                    for (int b = 4; b < 11; b++) {
                        c.log(a + i, 1 + row, b, pile % 2 == 0 ? Blocks.SPRUCE_LOG : Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Z);
                    }
                }
            }
        }
        lamp(c, 2, 1, 14);
        lamp(c, c.w - 3, 1, 14);
    }

    private static void hotSprings(Canvas c, RandomSource random) {
        c.box(0, 0, 0, c.w - 1, 0, c.d - 1, Blocks.SNOW_BLOCK);
        for (int[] at : new int[][] {{12, 14, 8}, {33, 16, 10}, {17, 32, 9}, {38, 34, 7}}) {
            for (int a = -at[2] - 2; a <= at[2] + 2; a++) {
                for (int b = -at[2] - 2; b <= at[2] + 2; b++) {
                    double distance = Math.hypot(a, b) + random.nextDouble();
                    if (distance <= at[2] - 1.5) {
                        c.box(at[0] + a, -2, at[1] + b, at[0] + a, -2, at[1] + b, distance < 3 ? Blocks.MAGMA_BLOCK : Blocks.CALCITE);
                        c.box(at[0] + a, -1, at[1] + b, at[0] + a, 0, at[1] + b, Blocks.WATER);
                    } else if (distance <= at[2]) {
                        c.box(at[0] + a, -2, at[1] + b, at[0] + a, 0, at[1] + b, Blocks.CALCITE);
                    }
                }
            }
        }
        for (int[] at : new int[][] {{2, 2}, {c.w - 3, 2}, {2, c.d - 3}, {c.w - 3, c.d - 3}, {24, 24}}) {
            lamp(c, at[0], 1, at[1]);
        }
    }

    /** Pavilhão dos caçadores, com canil e peles no varal. */
    private static void lodge(Canvas c, RandomSource random) {
        Look look = timber(Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB);
        c.box(0, 0, 0, c.w - 1, 0, c.d - 1, Blocks.PODZOL);
        hall(c, look, 5, 14, c.w - 6, c.d - 4, 7, true, true);
        doubleDoor(c, look, c.w / 2, 14);
        for (int a = 9; a < c.w - 9; a += 4) {
            c.set(a, 1, c.d - 6, random.nextBoolean() ? Blocks.FLETCHING_TABLE : Blocks.BARREL);
            c.box(a, 4, c.d - 5, a, 4, c.d - 5, Blocks.SKELETON_SKULL);
        }
        for (int a = 4; a < c.w - 6; a += 7) {
            c.box(a, 1, 5, a, 3, 5, Blocks.SPRUCE_FENCE);
            c.box(a + 1, 3, 5, a + 4, 3, 5, Blocks.SPRUCE_FENCE);
            c.box(a + 2, 1, 5, a + 3, 2, 5, a % 2 == 0 ? Blocks.BROWN_WOOL : Blocks.WHITE_WOOL);
            c.box(a + 5, 1, 5, a + 5, 3, 5, Blocks.SPRUCE_FENCE);
        }
        lamp(c, c.w / 2 - 4, 1, 10);
        lamp(c, c.w / 2 + 5, 1, 10);
    }

    /** Uma plantação, usada nos parques do bairro das fazendas. */
    static BlockState crop(Country country, int u, int v) {
        if (country == Country.CINDARIA) {
            return Blocks.NETHER_WART.defaultBlockState().setValue(BlockStateProperties.AGE_3, 3);
        }
        if (country == Country.ESTELARIA) {
            // Flor de coro já madura não cresce mais, então o canteiro fica sempre do mesmo tamanho.
            return Blocks.CHORUS_FLOWER.defaultBlockState().setValue(BlockStateProperties.AGE_5, 5);
        }
        return switch (Math.floorMod(u / 9 + v / 9, 3)) {
            case 0 -> Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7);
            case 1 -> Blocks.CARROTS.defaultBlockState().setValue(CropBlock.AGE, 7);
            default -> Blocks.POTATOES.defaultBlockState().setValue(CropBlock.AGE, 7);
        };
    }

    static BlockState soil(Country country) {
        if (!country.isLand()) {
            return (country == Country.CINDARIA ? Blocks.SOUL_SAND : Blocks.END_STONE).defaultBlockState();
        }
        return Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
    }
}
