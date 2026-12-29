package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.kingdom.world.Country;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Casas e lojas. O modelo, o tamanho, os andares e os materiais são sorteados, então duas vizinhas quase nunca são iguais. */
final class Houses {
    static final int FLOOR = 4;

    /** Os modelos de casa. Os prédios únicos estão em {@link Landmarks}. */
    enum Model { COTTAGE, TOWNHOUSE, TALL, OVERHANG, LONGHOUSE, WING, TOWER, MANSION, SHACK, PORCH }

    private Houses() {}

    static void build(Canvas c, Lot lot) {
        RandomSource random = c.random();
        District.Style style = lot.district().style;
        Look look = Look.pick(style, random, c.palette.country);
        if (lot.shop() != null) {
            Shops.build(c, lot, look, random);
            return;
        }
        Shape shape = shape(lot, random);
        Model model = shape.model;
        int a0 = shape.a0;
        int a1 = shape.a1;
        int b0 = shape.b0;
        int b1 = shape.b1;
        int floors = shape.floors;
        yard(c, random, a0, b0, a1, b1, look);
        boolean along = (a1 - a0 >= b1 - b0) != (random.nextInt(5) == 0);
        int span = along ? b1 - b0 : a1 - a0;
        boolean steep = span <= 9 && model != Model.SHACK;
        int spacing = shell(c, random, look, a0, b0, a1, b1, floors, model == Model.OVERHANG);
        int over = model == Model.OVERHANG && b0 > 0 ? 1 : 0;
        int y = floors * FLOOR;
        int top = c.gable(a0, b0 - over, a1, b1, y, along, steep, look.stairs(), look.roof(), look.upper(), a0 > 0 && b0 > 0 ? 1 : 0);
        if (model == Model.TOWER) {
            tower(c, random, look, a1 - 5, b1 - 5, a1, b1, top + 3);
        } else if (model == Model.MANSION) {
            c.box((a0 + a1) / 2 - 2, 0, b0 - 2, (a0 + a1) / 2 + 2, 0, b0 - 1, look.base());
            for (int a : new int[] {(a0 + a1) / 2 - 2, (a0 + a1) / 2 + 2}) {
                c.box(a, 1, b0 - 2, a, 3, b0 - 2, Blocks.QUARTZ_PILLAR);
            }
            c.box((a0 + a1) / 2 - 2, 4, b0 - 2, (a0 + a1) / 2 + 2, 4, b0 - 1, look.roof());
        } else if (model == Model.PORCH) {
            c.box(a0, 0, b0 - 2, a1, 0, b0 - 1, look.plank());
            for (int a : new int[] {a0, a1}) {
                c.box(a, 1, b0 - 2, a, 2, b0 - 2, look.fence());
            }
            for (int a = a0; a <= a1; a++) {
                c.slab(a, 3, b0 - 2, look.slab(), false);
                c.slab(a, 3, b0 - 1, look.slab(), true);
            }
        }
        front(c, random, look, a0, b0, a1);
        c.path((a0 + a1) / 2);
        int hearth = chimney(c, random, look, a0, b0, a1, b1, top, model != Model.SHACK && random.nextInt(3) == 0);
        Homes home = new Homes(c, lot.district().style, look);
        home.inside(a0, b0, a1, b1, floors, spacing, hearth, over);
        home.outside(a0, b0, a1, b1, floors, spacing, over);
    }

    /** O modelo e as medidas de uma casa: o que {@link #build} vai erguer naquele terreno. */
    record Shape(Model model, int a0, int b0, int a1, int b1, int floors) {}

    /** O mesmo que {@link #build} escolhe, sem construir nada. */
    static Shape shape(Lot lot, Country country) {
        RandomSource random = RandomSource.create(lot.seed());
        Look.pick(lot.district().style, random, country);
        return shape(lot, random);
    }

    private static Shape shape(Lot lot, RandomSource random) {
        int w = lot.width();
        int d = lot.depth();
        Model model = switch (lot.district().style) {
            case PALE -> pick(random, Model.TOWNHOUSE, Model.TALL, Model.WING, Model.COTTAGE);
            case NOBLE -> pick(random, Model.MANSION, Model.MANSION, Model.TOWER, Model.WING);
            case ARCANE -> pick(random, Model.TOWER, Model.TALL, Model.TOWNHOUSE);
            case STONE -> pick(random, Model.TOWNHOUSE, Model.LONGHOUSE, Model.COTTAGE);
            case TIMBER -> pick(random, Model.OVERHANG, Model.TALL, Model.TOWNHOUSE, Model.OVERHANG);
            case WOOD -> pick(random, Model.COTTAGE, Model.LONGHOUSE, Model.PORCH, Model.TOWNHOUSE, Model.WING);
            case POOR -> pick(random, Model.SHACK, Model.SHACK, Model.COTTAGE, Model.PORCH);
        };
        if (w < 9 || d < 9) {
            model = w < 8 || d < 8 ? Model.SHACK : Model.COTTAGE;
        }
        int front = model == Model.PORCH ? 4 : model == Model.MANSION ? 3 : random.nextInt(2);
        int back = Math.max(1, d - front - (model == Model.MANSION ? 14 : 11 + random.nextInt(3)));
        int side = w > 17 ? (w - 15) / 2 + 1 : w > 12 ? 1 : 0;
        int b1 = Math.min(Math.max(front + 6, d - 1 - back), d - 1);
        int floors = switch (model) {
            case COTTAGE, SHACK, PORCH, LONGHOUSE -> 1;
            case TOWNHOUSE, OVERHANG, WING, MANSION, TOWER -> 2;
            case TALL -> 3;
        };
        return new Shape(model, side, front, w - 1 - side, b1, floors);
    }

    private static Model pick(RandomSource random, Model... models) {
        return models[random.nextInt(models.length)];
    }

    /** Piso, paredes com postes, janelas com venezianas, forros e a porta no meio da frente. Devolve a distância entre as janelas. */
    static int shell(Canvas c, RandomSource random, Look look, int a0, int b0, int a1, int b1, int floors, boolean overhang) {
        c.foundation(a0, b0, a1, b1, look.base());
        c.box(a0, 0, b0, a1, 0, b1, look.plank());
        c.walls(a0, 0, b0, a1, 0, b1, look.base());
        c.box(a0 + 1, 1, b0 + 1, a1 - 1, floors * FLOOR - 1, b1 - 1, Blocks.AIR);
        int spacing = 3 + random.nextInt(2);
        boolean shutters = random.nextInt(3) > 0;
        int door = (a0 + a1) / 2;
        for (int floor = 0; floor < floors; floor++) {
            int y = floor * FLOOR + 1;
            int bf = overhang && floor > 0 && b0 > 0 ? b0 - 1 : b0;
            Block wall = floor == 0 ? look.wall() : look.upper();
            c.walls(a0, y, bf, a1, y + 2, b1, wall);
            // Viga e piso do andar de cima.
            c.box(a0 + 1, y + 3, bf + 1, a1 - 1, y + 3, b1 - 1, look.plank());
            for (int a = a0; a <= a1; a++) {
                c.log(a, y + 3, bf, look.post(), Direction.Axis.X);
                c.log(a, y + 3, b1, look.post(), Direction.Axis.X);
            }
            for (int b = bf; b <= b1; b++) {
                c.log(a0, y + 3, b, look.post(), Direction.Axis.Z);
                c.log(a1, y + 3, b, look.post(), Direction.Axis.Z);
            }
            for (int a : new int[] {a0, a1}) {
                for (int b : new int[] {bf, b1}) {
                    c.box(a, y, b, a, y + 2, b, look.post());
                }
            }
            if (bf < b0) {
                c.box(a0 + 1, y, b0, a1 - 1, y + 2, b0, Blocks.AIR);
                for (int a = a0; a <= a1; a++) {
                    c.log(a, y - 1, bf, look.post(), Direction.Axis.X);
                }
            }
            for (int a = a0 + 2; a <= a1 - 2; a += spacing) {
                if (floor > 0 || Math.abs(a - door) > 1) {
                    window(c, look, a, y + 1, bf, Direction.NORTH, shutters && bf > 0);
                    if (floor > 0 && bf > 0 && a % 2 == 0) {
                        c.decor("flower_box", a, y, bf - 1, Direction.NORTH);
                    }
                }
                window(c, look, a, y + 1, b1, Direction.SOUTH, false);
            }
            for (int b = b0 + 2; b <= b1 - 2; b += spacing + 1) {
                window(c, look, a0, y + 1, b, Direction.WEST, false);
                window(c, look, a1, y + 1, b, Direction.EAST, false);
            }
        }
        c.door(door, 1, b0, look.door(), Direction.SOUTH);
        if (b0 > 0) {
            c.stair(door, 0, b0 - 1, Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, false);
        }
        c.set(door, 3, b0, look.post().defaultBlockState());
        if (b0 > 0 && random.nextInt(3) > 0) {
            c.set(door + 1, 3, b0 - 1, look.fence());
            c.lantern(door + 1, 2, b0 - 1, true);
        }
        return spacing;
    }

    /** O detalhe que cada país põe na frente das casas. */
    private static void front(Canvas c, RandomSource random, Look look, int a0, int b0, int a1) {
        if (b0 < 1) {
            return;
        }
        int door = (a0 + a1) / 2;
        switch (c.palette.country) {
            case SOLARIA -> {
                String[] colors = {"red", "orange", "yellow", "lime", "magenta", "pink"};
                String color = colors[random.nextInt(colors.length)];
                for (int a = door - 2; a <= door + 2; a++) {
                    c.decor(color + "_awning_edge", a, 4, b0 - 1, Direction.NORTH);
                }
            }
            case UMBRALIA -> {
                for (int a : new int[] {a0, a1}) {
                    c.set(a, 3, b0 - 1, look.fence());
                    c.lantern(a, 2, b0 - 1, true);
                }
            }
            case TROVALIA -> {
                for (int a : new int[] {a0, a1}) {
                    c.box(a, 1, b0 - 1, a, 3, b0 - 1, Blocks.CHAIN);
                }
            }
            default -> { }
        }
    }

    static void window(Canvas c, Look look, int a, int y, int b, Direction out, boolean shutters) {
        c.set(a, y, b, look.glass());
        if (shutters) {
            c.shutter(a - 1, y, b - 1, look.trapdoor(), out);
            c.shutter(a + 1, y, b - 1, look.trapdoor(), out);
        }
    }

    private static void tower(Canvas c, RandomSource random, Look look, int a0, int b0, int a1, int b1, int height) {
        c.box(a0 + 1, 2 * FLOOR + 1, b0 + 1, a1 - 1, height, b1 - 1, Blocks.AIR);
        c.walls(a0, 2 * FLOOR, b0, a1, height, b1, look.wall());
        c.box(a0, height + 1, b0, a1, height + 1, b1, look.roof());
        for (int[] corner : new int[][] {{a0, b0}, {a0, b1}, {a1, b0}, {a1, b1}}) {
            c.box(corner[0], 2 * FLOOR, corner[1], corner[0], height, corner[1], look.post());
        }
        int middle = (a0 + a1) / 2;
        c.box(middle, height - 2, b0, middle + 1, height - 1, b0, look.glass());
        c.box(middle, height - 2, b1, middle + 1, height - 1, b1, look.glass());
        int tip = c.hip(a0, b0, a1, b1, height + 2, 2, look.stairs(), look.roof());
        c.set(middle, tip, (b0 + b1) / 2, Blocks.LIGHTNING_ROD);
        c.lantern(middle, height, middle > 0 ? (b0 + b1) / 2 : b0 + 1, true);
    }

    /** Uma chaminé encostada na lateral, com fumaça em algumas casas. Devolve de que lado ela ficou. */
    private static int chimney(Canvas c, RandomSource random, Look look, int a0, int b0, int a1, int b1, int top, boolean smoke) {
        int a = random.nextBoolean() ? a0 + 1 : a1 - 1;
        int b = b1 - 2;
        c.box(a, 1, b, a, top + 1, b, Blocks.BRICKS);
        c.hearth(a, 1, b);
        c.set(a, 2, b, Blocks.AIR);
        if (smoke) {
            c.set(a, top + 2, b, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
            for (Direction side : Direction.Plane.HORIZONTAL) {
                c.shutter(a + side.getStepX(), top + 2, b + side.getStepZ(), look.trapdoor(), side);
            }
        } else {
            c.set(a, top + 2, b, Blocks.BRICK_WALL);
        }
        return a;
    }

    /** Quintal com cerca, lenha, horta ou um pinheirinho, no que sobra atrás da casa. */
    private static void yard(Canvas c, RandomSource random, int a0, int b0, int a1, int b1, Look look) {
        if (c.d - 1 - b1 < 3) {
            return;
        }
        for (int a = 0; a < c.w; a++) {
            c.set(a, 1, c.d - 1, look.fence());
        }
        int kind = random.nextInt(4);
        int b = b1 + 2;
        if (kind == 0) {
            for (int a = a0 + 1; a < a1 - 1; a++) {
                c.log(a, 1, b, Blocks.SPRUCE_LOG, Direction.Axis.Z);
                if (a % 3 != 0) {
                    c.log(a, 2, b, Blocks.SPRUCE_LOG, Direction.Axis.Z);
                }
            }
        } else if (kind == 1) {
            tree(c, (a0 + a1) / 2, 1, b, 5 + random.nextInt(3));
        } else if (kind == 2) {
            for (int a = a0 + 1; a < a1; a++) {
                c.set(a, 1, b, a % 2 == 0 ? Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(BlockStateProperties.AGE_3, 3)
                        : Blocks.FERN.defaultBlockState());
                c.set(a, 0, b, Blocks.GRASS_BLOCK);
            }
        } else {
            c.set(a0 + 1, 1, b, Blocks.HAY_BLOCK);
            c.decor("crate", a0 + 2, 1, b, Direction.NORTH);
            c.set(a0 + 3, 1, b, Blocks.COMPOSTER);
            c.decor("sacks", a0 + 4, 1, b, Direction.NORTH);
        }
    }

    /** A árvore que o país planta nas cidades. */
    static void tree(Canvas c, int a, int y, int b, int height) {
        Trees.grow((da, dy, db, state) -> c.raw(a + da, y + dy, b + db, state), c.palette.tree, height);
    }
}
