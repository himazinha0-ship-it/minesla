package dev.minesla.rpg.dungeon;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** As duas torres: andares redondos ligados por uma escada junto da parede, com o boss no topo. */
final class Towers {
    /** Altura de um andar. */
    static final int FLOOR = 8;
    static final double RADIUS = 16.4;
    /** Onde começa a parede. */
    static final double INNER = RADIUS - 1.2;
    private static final int REACH = 17;
    private static final double TOP = 17.4;
    private static final int ARENA_RADIUS = 14;
    private static final int ARENA_HEIGHT = 14;
    private static final double STAIR_INNER = 11.4;
    private static final double STAIR_OUTER = 14.4;
    private static final double STAIR_SPAN = 1.5;
    /** Quanto a escada de um andar gira em relação à do anterior. */
    private static final double TURN = 2.4;

    private Towers() {}

    static void floor(DungeonBrush brush, DungeonTheme theme, int floor, RandomSource random) {
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > RADIUS) {
                    continue;
                }
                boolean wall = distance > INNER;
                if (wall) {
                    brush.wall(x, -1, z);
                } else {
                    brush.floor(x, -1, z);
                }
                if (floor == 0) {
                    brush.foundation(x, -2, z, 24);
                }
                double angle = Math.atan2(z, x) * 6 + floor;
                boolean window = Math.abs(Math.sin(angle)) < 0.22;
                boolean column = Math.abs(Math.cos(angle)) < 0.16;
                for (int y = 0; y < FLOOR - 1; y++) {
                    if (!wall) {
                        brush.air(x, y, z);
                    } else if (window && y >= 2 && y <= 4) {
                        brush.set(x, y, z, glass(theme));
                    } else if (column) {
                        brush.set(x, y, z, y == 4 ? brush.solidLight() : brush.palette.accent());
                    } else {
                        brush.wall(x, y, z);
                    }
                }
            }
        }
        if (floor > 0) {
            stairwell(brush, floor);
        } else {
            door(brush);
        }
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                double progress = stairProgress(floor, x, z);
                if (onStairPath(x, z) && progress < 1) {
                    brush.halfStep(x, z, (int) (progress * FLOOR * 2) + 1);
                }
            }
        }
        alongTheWall(brush, floor, random);
        brush.seal(RoomShape.WIDE_TOWER, false);
        // Do terceiro andar em diante, um dos dois baús é de tesouro.
        boolean treasure = floor >= 2;
        switch (random.nextInt(4)) {
            case 0 -> library(brush, random, treasure);
            case 1 -> chambers(brush, random, treasure);
            case 2 -> columns(brush, random, treasure);
            default -> ritual(brush, random, treasure);
        }
    }

    private static Block glass(DungeonTheme theme) {
        return theme == DungeonTheme.BROKEN_OBSERVATORY ? Blocks.BLUE_STAINED_GLASS : Blocks.PURPLE_STAINED_GLASS;
    }

    // Escada

    private static double stairProgress(int floor, int x, int z) {
        double turn = (Math.atan2(z, x) - floor * TURN) % (Math.PI * 2);
        return (turn < 0 ? turn + Math.PI * 2 : turn) / STAIR_SPAN;
    }

    private static boolean onStairPath(int x, int z) {
        double distance = Math.sqrt(x * x + z * z);
        return distance >= STAIR_INNER && distance < STAIR_OUTER;
    }

    /** O vão por onde chega a escada do andar de baixo. */
    private static void stairwell(DungeonBrush brush, int floor) {
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                double progress = stairProgress(floor - 1, x, z);
                if (onStairPath(x, z) && progress > 0.45 && progress < 1) {
                    int step = (int) (progress * FLOOR * 2) + 1;
                    for (int y = -4; y < 0; y++) {
                        if (y * 2 + FLOOR * 2 >= step) {
                            brush.air(x, y, z);
                        }
                    }
                    brush.halfStep(x, z, step - FLOOR * 2);
                }
            }
        }
    }

    /** A porta do térreo, a oeste. */
    private static void door(DungeonBrush brush) {
        for (int x = -REACH; x <= -REACH + 3; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x == -REACH) {
                    brush.wall(x, -1, z);
                    brush.foundation(x, -2, z, 24);
                }
                for (int y = 0; y <= 4; y++) {
                    if (Math.abs(z) < 2 && y < 4) {
                        brush.air(x, y, z);
                    } else if (x == -REACH) {
                        brush.set(x, y, z, brush.palette.accent());
                    }
                }
            }
        }
    }

    // Dentro de cada andar, tudo a menos de 11 blocos do centro, para não fechar a escada

    /** Pilhas encostadas na parede, no trecho sem escada. */
    private static void alongTheWall(DungeonBrush brush, int floor, RandomSource random) {
        for (int i = 0; i < 9; i++) {
            double angle = floor * TURN + 1.9 + i * 0.29;
            int x = Mth.floor(Math.cos(angle) * 13.6 + 0.5);
            int z = Mth.floor(Math.sin(angle) * 13.6 + 0.5);
            int tall = 1 + random.nextInt(4);
            // O térreo tem a porta deste lado.
            if (floor > 0 || Math.abs(z) > 3) {
                for (int y = 0; y < tall; y++) {
                    brush.prop(x, y, z, random);
                }
            }
        }
    }

    private static void middle(DungeonBrush brush) {
        for (int y = 0; y < FLOOR - 1; y++) {
            brush.set(0, y, 0, y == 3 ? brush.solidLight() : brush.palette.accent());
        }
    }

    /** Duas voltas de estantes com passagens nos quatro lados. */
    private static void library(DungeonBrush brush, RandomSource random, boolean treasure) {
        middle(brush);
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                double distance = Math.sqrt(x * x + z * z);
                boolean way = Math.min(Math.abs(x), Math.abs(z)) <= 1;
                boolean diagonal = Math.abs(Math.abs(x) - Math.abs(z)) <= 1;
                if (distance >= 8.5 && distance < 9.5 && !way) {
                    int tall = 3 + (brush.noise(x, 7, z) < 0.3 ? 1 : 0);
                    for (int y = 0; y < tall; y++) {
                        brush.prop(x, y, z, random);
                    }
                } else if (distance >= 4.5 && distance < 5.5 && !diagonal) {
                    for (int y = 0; y < 2; y++) {
                        brush.prop(x, y, z, random);
                    }
                    brush.set(x, 2, z, brush.palette.slab());
                }
            }
        }
        brush.chest(2, 0, 2, random, treasure);
        brush.chest(-5, 0, -5, random, false);
    }

    /** Quatro aposentos separados por paredes, cada um com a sua passagem. */
    private static void chambers(DungeonBrush brush, RandomSource random, boolean treasure) {
        middle(brush);
        for (int along = -10; along <= 10; along++) {
            int from = Math.abs(along);
            if (from < 3) {
                continue;
            }
            boolean way = from >= 6 && from <= 7;
            for (int y = 0; y < FLOOR - 1; y++) {
                if (way && y < 3) {
                    continue;
                }
                boolean frame = from == 5 || from == 8 || way && y == 3 || from == 3 || from == 10;
                for (int side = 0; side < 2; side++) {
                    int x = side == 0 ? along : 0;
                    int z = side == 0 ? 0 : along;
                    if (frame) {
                        brush.set(x, y, z, brush.palette.accent());
                    } else {
                        brush.wall(x, y, z);
                    }
                }
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                if (sx == sz) {
                    // Mesa de pedra com luz em cima.
                    for (int i = 3; i <= 5; i++) {
                        brush.set(sx * i, 0, sz * 4, brush.palette.wall());
                        brush.set(sx * i, 1, sz * 4, brush.palette.slab());
                    }
                    brush.set(sx * 4, 1, sz * 4, brush.palette.accent());
                    brush.lamp(sx * 4, 2, sz * 4);
                } else {
                    for (int i = 3; i <= 7; i++) {
                        int tall = 1 + random.nextInt(3);
                        for (int y = 0; y < tall; y++) {
                            brush.prop(sx * i, y, sz * 7, random);
                        }
                    }
                }
            }
        }
        brush.chest(4, 0, 6, random, treasure);
        brush.chest(-3, 0, 5, random, false);
    }

    /** Um salão de colunas grossas em volta de um estrado. */
    private static void columns(DungeonBrush brush, RandomSource random, boolean treasure) {
        dais(brush, 3.4);
        for (int i = 0; i < 8; i++) {
            double angle = (i + 0.5) * Math.PI / 4;
            int x = Mth.floor(Math.cos(angle) * 8.6);
            int z = Mth.floor(Math.sin(angle) * 8.6);
            // Uma em cada quatro caiu.
            int tall = random.nextInt(4) == 0 ? 1 + random.nextInt(3) : FLOOR - 1;
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    for (int y = 0; y < tall; y++) {
                        brush.set(x + dx, y, z + dz, y == 0 || y == FLOOR - 2 ? brush.palette.accent()
                                : y == 4 ? brush.solidLight() : brush.palette.wall());
                    }
                }
            }
        }
        brush.chest(0, 1, 2, random, treasure);
        brush.chest(-6, 0, 0, random, false);
    }

    /** Quatro obeliscos acesos em volta de um círculo no chão. */
    private static void ritual(DungeonBrush brush, RandomSource random, boolean treasure) {
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (Math.abs(distance - 6.5) < 0.55 || Math.abs(distance - 3) < 0.55 || (x == 0 || z == 0) && distance > 3 && distance < 6.5) {
                    brush.set(x, -1, z, brush.palette.accent());
                }
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int tall = 3 + random.nextInt(2);
                for (int y = 0; y < tall; y++) {
                    brush.set(sx * 5, y, sz * 5, brush.palette.accent());
                }
                brush.lamp(sx * 5, tall, sz * 5);
                for (int i = 0; i < 3; i++) {
                    int pile = 1 + random.nextInt(2);
                    for (int y = 0; y < pile; y++) {
                        brush.prop(sx * (6 + i), y, sz * (8 - i), random);
                    }
                }
            }
        }
        brush.chest(0, 0, 8, random, treasure);
        brush.chest(0, 0, -8, random, false);
        brush.rubble(random, 6);
    }

    private static void dais(DungeonBrush brush, double radius) {
        int reach = Mth.ceil(radius) + 1;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance < radius) {
                    brush.set(x, 0, z, brush.palette.wall());
                } else if (distance < radius + 1) {
                    brush.set(x, 0, z, brush.palette.slab());
                }
            }
        }
    }

    // Topo

    static void top(DungeonBrush brush, DungeonTheme theme, int floor, RandomSource random) {
        for (int x = -18; x <= 18; x++) {
            for (int z = -18; z <= 18; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > TOP) {
                    continue;
                }
                brush.floor(x, -1, z);
                // Uma beirada curta marca o topo por fora.
                if (distance > INNER) {
                    brush.wall(x, -2, z);
                }
                for (int y = 0; y < 17; y++) {
                    brush.air(x, y, z);
                }
                if (distance > 16.2) {
                    boolean merlon = Math.sin(Math.atan2(z, x) * 14) > 0;
                    int tall = merlon ? 3 : 1;
                    for (int y = 0; y < tall; y++) {
                        brush.wall(x, y, z);
                    }
                }
            }
        }
        DungeonPiece.rings(brush);
        if (theme == DungeonTheme.BROKEN_OBSERVATORY) {
            // Só metade da cúpula ainda está de pé.
            for (int x = -17; x <= 17; x++) {
                for (int z = -17; z <= 17; z++) {
                    for (int y = 1; y <= 17; y++) {
                        double distance = Math.sqrt(x * x + y * y + z * z);
                        if (distance > 16.3 && distance < 17.4 && x + z * 0.4 + brush.noise(x, y, z) * 8 > 7) {
                            brush.set(x, y, z, brush.noise(z, y, x) > 0.8 ? Blocks.BLUE_STAINED_GLASS : brush.palette.wall());
                        }
                    }
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3 + 0.3;
            int x = Mth.floor(Math.cos(angle) * 14.6 + 0.5);
            int z = Mth.floor(Math.sin(angle) * 14.6 + 0.5);
            int tall = 3 + random.nextInt(5);
            for (int y = 0; y < tall; y++) {
                brush.set(x, y, z, brush.palette.accent());
            }
            brush.lamp(x, tall, z);
        }
        stairwell(brush, floor);
        brush.altar(theme.boss, ARENA_RADIUS, ARENA_HEIGHT);
    }
}
