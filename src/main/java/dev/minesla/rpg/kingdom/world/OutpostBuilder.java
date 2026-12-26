package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.decor.DecorBlock;
import dev.minesla.rpg.decor.DecorBlocks;
import dev.minesla.rpg.kingdom.city.Palette;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * Constrói os postos de fronteira: muralha com quatro torres, um portão e um quartel de cada país, a feira das caravanas e, no meio, o
 * mastro com a bandeira de quem manda ali. Metade do forte é feita com os materiais de um país e metade com os do outro.
 */
public final class OutpostBuilder {
    private static final int H = Outpost.HALF;
    private static final int WALL = 6;
    private static final int TOWER = 12;
    private static final int POLE = 16;
    private static final int SEA = 62;

    private final Outpost post;
    private final BiConsumer<BlockPos, BlockState> put;
    private Palette palette;

    private OutpostBuilder(Outpost post, BiConsumer<BlockPos, BlockState> put) {
        this.post = post;
        this.put = put;
        palette = Palette.of(post.first());
    }

    /** @param holder o país que venceu a última guerra dali, ou {@code null} */
    static void build(ChunkAccess chunk, Outpost post, @Nullable Country holder) {
        ChunkPos pos = chunk.getPos();
        if (post.distance(pos.getMiddleBlockX(), pos.getMiddleBlockZ()) > Outpost.MARGIN + 10) {
            return;
        }
        level(chunk, post);
        OutpostBuilder builder = new OutpostBuilder(post, (at, state) -> {
            if (at.getX() >> 4 == pos.x && at.getZ() >> 4 == pos.z) {
                Brush.put(chunk, at, state);
            }
        });
        builder.everything(holder);
    }

    /** Troca as bandeiras de um forte que já existe. Os blocos em volta precisam estar carregados. */
    public static void raise(ServerLevel level, Outpost post, @Nullable Country holder) {
        OutpostBuilder builder = new OutpostBuilder(post, (at, state) -> {
            if (level.getBlockState(at) != state) {
                level.setBlock(at, state, Block.UPDATE_CLIENTS);
            }
        });
        builder.flags(holder);
    }

    /** Se a bandeira do meio já é a daquele país: a cor dele com uma faixa branca. */
    public static boolean flies(ServerLevel level, Outpost post, Country holder) {
        return level.getBlockState(post.at(2, POLE, 0)).is(wool(holder)) && level.getBlockState(post.at(2, POLE - 2, 0)).is(Blocks.WHITE_WOOL);
    }

    public static Block wool(@Nullable Country country) {
        return country == null ? Blocks.WHITE_WOOL : switch (country) {
            case NEVARIA -> Blocks.LIGHT_BLUE_WOOL;
            case TROVALIA -> Blocks.ORANGE_WOOL;
            case SOLARIA -> Blocks.YELLOW_WOOL;
            case UMBRALIA -> Blocks.PURPLE_WOOL;
            case CINDARIA -> Blocks.RED_WOOL;
            case ESTELARIA -> Blocks.BLUE_WOOL;
        };
    }

    // O terreno

    private static void level(ChunkAccess chunk, Outpost post) {
        ChunkPos pos = chunk.getPos();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                int distance = post.distance(x, z);
                if (distance > Outpost.MARGIN) {
                    continue;
                }
                int natural = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
                int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                int target = distance <= 4 ? post.y() : Mth.floor(Hash.lerp(Hash.ease((distance - 4.0) / (Outpost.MARGIN - 4)), post.y(), natural));
                for (int y = target + 1; y <= Math.max(surface, natural) + 1; y++) {
                    chunk.setBlockState(cursor.set(x, y, z), target < SEA && y <= SEA ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), false);
                }
                for (int y = Math.min(natural, target - 6); y <= target; y++) {
                    BlockState here = chunk.getBlockState(cursor.set(x, y, z));
                    if (y > target - 4 || !here.getFluidState().isEmpty() || !here.blocksMotion()) {
                        chunk.setBlockState(cursor, (y == target ? Blocks.GRASS_BLOCK : y > target - 4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState(), false);
                    }
                }
            }
        }
    }

    // Desenho

    private void raw(int a, int y, int b, BlockState state) {
        put.accept(post.at(a, y, b), state.rotate(post.turn()));
    }

    private void set(int a, int y, int b, BlockState state) {
        raw(a, y, b, palette.apply(state));
    }

    private void set(int a, int y, int b, Block block) {
        set(a, y, b, block.defaultBlockState());
    }

    private void box(int a0, int y0, int b0, int a1, int y1, int b1, Block block) {
        for (int a = a0; a <= a1; a++) {
            for (int b = b0; b <= b1; b++) {
                for (int y = y0; y <= y1; y++) {
                    set(a, y, b, block);
                }
            }
        }
    }

    private void decor(String piece, int a, int y, int b, Direction facing) {
        String own = palette.country().id() + "_" + piece;
        if (DecorBlocks.get(DecorBlocks.has(own) ? own : piece) instanceof DecorBlock block) {
            block.build(new BlockPos(a, y, b), block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing),
                    (at, state) -> raw(at.getX(), at.getY(), at.getZ(), state));
        }
    }

    /** O lado de cada país: a divisa corta o forte na diagonal, de um canto ao outro. */
    private void side(int a, int b) {
        palette = Palette.of(-b > a ? post.first() : post.second());
    }

    private void everything(@Nullable Country holder) {
        floor();
        wall();
        for (int a : new int[] {-H + 3, H - 3}) {
            for (int b : new int[] {-H + 3, H - 3}) {
                tower(a, b);
            }
        }
        palette = Palette.of(post.first());
        gate(true);
        palette = Palette.of(post.second());
        gate(false);
        palette = Palette.of(post.first());
        barracks(-23, -15, 14, 10, Direction.EAST);
        palette = Palette.of(post.second());
        barracks(4, 13, 14, 10, Direction.NORTH);
        fair();
        yard();
        flags(holder);
    }

    private void floor() {
        for (int a = -H; a <= H; a++) {
            for (int b = -H; b <= H; b++) {
                side(a, b);
                double middle = Math.hypot(a, b);
                boolean lane = Math.abs(a) <= 2 && b <= 0 || Math.abs(b) <= 2 && a >= 0;
                double grain = Hash.unit(post.x() * 31L + post.z(), a, b);
                Block block = middle < 8.5 ? middle > 7 ? Blocks.STONE_BRICKS : (a + b & 1) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS
                        : lane ? grain < 0.5 ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS
                        : grain < 0.45 ? Blocks.PACKED_MUD : grain < 0.7 ? Blocks.COARSE_DIRT : grain < 0.85 ? Blocks.GRAVEL : Blocks.COBBLESTONE;
                set(a, 0, b, block);
            }
        }
        // As duas estradas continuam pela soleira até os portões.
        for (int step = H + 1; step <= Outpost.DOORSTEP + 2; step++) {
            for (int wide = -2; wide <= 2; wide++) {
                palette = Palette.of(post.first());
                set(wide, 0, -step, Blocks.COBBLESTONE);
                palette = Palette.of(post.second());
                set(step, 0, wide, Blocks.COBBLESTONE);
            }
        }
    }

    private void wall() {
        for (int i = -H; i <= H; i++) {
            for (int depth = 0; depth < 3; depth++) {
                for (int[] at : new int[][] {{i, -H + depth}, {i, H - depth}, {-H + depth, i}, {H - depth, i}}) {
                    side(at[0], at[1]);
                    int high = depth == 0 ? WALL : WALL - 1;
                    for (int y = 1; y <= high; y++) {
                        set(at[0], y, at[1], y == 1 ? Blocks.COBBLESTONE : y == high ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS);
                    }
                    if (depth == 0 && Math.floorMod(i, 3) != 2) {
                        set(at[0], WALL + 1, at[1], Blocks.STONE_BRICKS);
                    }
                }
            }
        }
        // Escadas de mão que levam à ronda.
        side(-H + 3, -4);
        for (int[] ladder : new int[][] {{-H + 3, -18}, {-H + 3, 2}}) {
            for (int y = 1; y < WALL; y++) {
                set(ladder[0], y, ladder[1], Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            }
        }
        side(H - 3, 18);
        for (int y = 1; y < WALL; y++) {
            set(H - 3, y, 18, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        }
    }

    /** Uma torre de 7 por 7, com um mirante coberto. */
    private void tower(int a, int b) {
        side(a, b == a ? b - 1 : b);
        if (a > 0 && b < 0) {
            // A do canto da divisa é meio a meio, e quem a paga é o primeiro.
            palette = Palette.of(post.first());
        }
        for (int da = -3; da <= 3; da++) {
            for (int db = -3; db <= 3; db++) {
                boolean edge = Math.abs(da) == 3 || Math.abs(db) == 3;
                boolean corner = Math.abs(da) == 3 && Math.abs(db) == 3;
                for (int y = 1; y <= TOWER; y++) {
                    if (corner) {
                        set(a + da, y, b + db, Blocks.SPRUCE_LOG);
                    } else if (edge) {
                        boolean slit = (da == 0 || db == 0) && (y == 4 || y == 8);
                        if (y <= TOWER - 4) {
                            set(a + da, y, b + db, slit ? Blocks.GLASS_PANE : y % 4 == 1 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS);
                        } else if (y == TOWER - 3) {
                            set(a + da, y, b + db, Blocks.SPRUCE_PLANKS);
                        } else if (y == TOWER - 2) {
                            set(a + da, y, b + db, Blocks.SPRUCE_FENCE);
                        }
                    } else if (y == TOWER - 3) {
                        set(a + da, y, b + db, Blocks.SPRUCE_PLANKS);
                    } else {
                        set(a + da, y, b + db, Blocks.AIR);
                    }
                }
            }
        }
        for (int layer = 0; layer <= 3; layer++) {
            int reach = 4 - layer;
            for (int da = -reach; da <= reach; da++) {
                for (int db = -reach; db <= reach; db++) {
                    if (layer == 3 || Math.max(Math.abs(da), Math.abs(db)) > reach - 2) {
                        set(a + da, TOWER + 1 + layer, b + db, Blocks.DEEPSLATE_TILES);
                    }
                }
            }
        }
        set(a, TOWER, b, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        box(a, TOWER + 1, b, a, TOWER + 4, b, Blocks.SPRUCE_LOG);
        box(a, TOWER + 5, b, a, TOWER + 9, b, Blocks.SPRUCE_FENCE);
        // Por dentro: porta para o pátio e escada até o mirante.
        int inA = a > 0 ? -1 : 1;
        int inB = b > 0 ? -1 : 1;
        for (int y = 1; y <= 2; y++) {
            set(a + inA * 3, y, b + inB, Blocks.AIR);
        }
        for (int y = 1; y <= TOWER - 3; y++) {
            set(a - inA * 2, y, b, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, inA > 0 ? Direction.EAST : Direction.WEST));
        }
    }

    /** Um portão com arco e duas torrinhas. O primeiro país fica com o do norte, e o segundo, com o do leste. */
    private void gate(boolean north) {
        for (int wide = -6; wide <= 6; wide++) {
            for (int depth = -1; depth < 4; depth++) {
                boolean post = Math.abs(wide) >= 4;
                for (int y = 1; y <= (post ? WALL + 4 : WALL + 2); y++) {
                    int a = north ? wide : H - depth;
                    int b = north ? -H + depth : wide;
                    boolean open = Math.abs(wide) <= 2 && y <= 4 || Math.abs(wide) <= 1 && y == 5;
                    if (open) {
                        set(a, y, b, Blocks.AIR);
                    } else if (!post && (depth == -1 || depth == 3) && y > WALL) {
                        set(a, y, b, Math.floorMod(wide, 2) == 0 ? Blocks.STONE_BRICKS : Blocks.AIR);
                    } else if (post && y == WALL + 4) {
                        set(a, y, b, Math.floorMod(wide + depth, 2) == 0 ? Blocks.STONE_BRICKS : Blocks.AIR);
                    } else {
                        set(a, y, b, post && (Math.abs(wide) == 4 || Math.abs(wide) == 6) && (depth == -1 || depth == 3) ? Blocks.SPRUCE_LOG
                                : y == 5 || y == WALL + 2 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS);
                    }
                }
            }
        }
        for (int wide : new int[] {-5, 5}) {
            for (int depth : new int[] {-2, 4}) {
                int a = north ? wide : H - depth;
                int b = north ? -H + depth : wide;
                Direction out = north ? depth < 0 ? Direction.NORTH : Direction.SOUTH : depth < 0 ? Direction.EAST : Direction.WEST;
                decor("wall_lantern", a, 3, b, out);
                // Um pano comprido com a cor do país.
                for (int y = 5; y <= 8; y++) {
                    raw(a, y, b, wool(palette.country()).defaultBlockState());
                }
            }
        }
    }

    /** Um quartel com telhado de duas águas, camas, armas e uma mesa. A porta dá para {@code front}. */
    private void barracks(int a0, int b0, int wide, int deep, Direction front) {
        boolean east = front == Direction.EAST;
        int a1 = a0 + (east ? deep : wide);
        int b1 = b0 + (east ? wide : deep);
        for (int a = a0; a <= a1; a++) {
            for (int b = b0; b <= b1; b++) {
                boolean edgeA = a == a0 || a == a1;
                boolean edgeB = b == b0 || b == b1;
                set(a, 0, b, edgeA || edgeB ? Blocks.STONE_BRICKS : Blocks.SPRUCE_PLANKS);
                for (int y = 1; y <= 5; y++) {
                    boolean beam = edgeA && edgeB || (edgeA || edgeB) && ((edgeA ? b - b0 : a - a0) % 5 == 0);
                    set(a, y, b, !edgeA && !edgeB ? Blocks.AIR : y == 5 || beam ? Blocks.SPRUCE_LOG : y == 1 ? Blocks.STONE_BRICKS
                            : (y == 3) && ((edgeA ? b - b0 : a - a0) % 5 == 2 || (edgeA ? b - b0 : a - a0) % 5 == 3) ? Blocks.GLASS_PANE : Blocks.WHITE_TERRACOTTA);
                }
            }
        }
        // Telhado: a cumeeira acompanha o lado mais comprido.
        int half = deep / 2 + 1;
        for (int layer = 0; layer <= half; layer++) {
            for (int along = -1; along <= wide + 1; along++) {
                for (int end : new int[] {-1 + layer, deep + 1 - layer}) {
                    int a = east ? a0 + end : a0 + along;
                    int b = east ? b0 + along : b0 + end;
                    boolean low = end == -1 + layer;
                    if (layer == half) {
                        set(a, 5 + layer, b, Blocks.DEEPSLATE_TILES);
                        continue;
                    }
                    Direction up = east ? low ? Direction.EAST : Direction.WEST : low ? Direction.SOUTH : Direction.NORTH;
                    set(a, 5 + layer, b, Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up));
                    if (along == 0 || along == wide) {
                        // Fecha o oitão embaixo da água do telhado.
                        for (int y = 6; y < 5 + layer; y++) {
                            set(a, y, b, Blocks.SPRUCE_PLANKS);
                        }
                    }
                }
            }
        }
        // Porta no meio da frente.
        int doorA = east ? a1 : (a0 + a1) / 2;
        int doorB = east ? (b0 + b1) / 2 : b0;
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, front.getOpposite());
        for (int side : new int[] {-1, 1}) {
            for (int y = 1; y <= 4; y++) {
                set(east ? doorA : doorA + side, y, east ? doorB + side : doorB, Blocks.SPRUCE_LOG);
            }
        }
        set(doorA, 1, doorB, door);
        set(doorA, 2, doorB, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        set(doorA, 3, doorB, Blocks.SPRUCE_PLANKS);
        decor("standard", doorA + (east ? 1 : -3), 1, doorB + (east ? -3 : -1), front);
        decor("standard", doorA + (east ? 1 : 3), 1, doorB + (east ? 3 : -1), front);
        // Camas encostadas no fundo.
        Direction back = front.getOpposite();
        for (int along = 2; along <= wide - 2; along += 2) {
            int a = east ? a0 + 2 : a0 + along;
            int b = east ? b0 + along : b1 - 2;
            BlockState bed = Blocks.BLUE_BED.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, back);
            set(a, 1, b, bed.setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
            set(a + back.getStepX(), 1, b + back.getStepZ(), bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
        }
        int middleA = (a0 + a1) / 2;
        int middleB = (b0 + b1) / 2;
        set(middleA, 5, middleB, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, east ? Direction.Axis.X : Direction.Axis.Z));
        set(middleA, 4, middleB, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        decor("armor_display", east ? a1 - 1 : a0 + 1, 1, b0 + 1, east ? Direction.SOUTH : Direction.EAST);
        decor("armor_display", a1 - 1, 1, east ? b1 - 1 : b0 + 1, east ? Direction.NORTH : Direction.WEST);
        for (int[] at : new int[][] {{a1 - 3, b1 - 2}, {a1 - 3, b0 + 2}}) {
            if (east) {
                set(at[0], 1, at[1], Blocks.BARREL);
                decor("open_map", at[0], 2, at[1], front);
            }
        }
    }

    /** A feira onde as caravanas descarregam, no canto que não é de nenhum portão. */
    private void fair() {
        String[] awnings = {"red_awning", "white_awning", "green_awning"};
        for (int i = 0; i < 3; i++) {
            int a = -23 + i * 8;
            int b = 19;
            side(a, b);
            String color = awnings[i];
            for (int da = 1; da < 5; da++) {
                decor(color, a + da, 4, b + 1, Direction.NORTH);
                decor(color, a + da, 4, b + 2, Direction.NORTH);
                decor(color + "_edge", a + da, 4, b, Direction.NORTH);
                decor(color + "_edge", a + da, 4, b + 3, Direction.SOUTH);
                decor("stall_counter", a + da, 1, b, Direction.NORTH);
            }
            for (int db = 1; db < 3; db++) {
                decor(color + "_edge", a, 4, b + db, Direction.WEST);
                decor(color + "_edge", a + 5, 4, b + db, Direction.EAST);
            }
            decor(color + "_corner", a, 4, b, Direction.NORTH);
            decor(color + "_corner", a + 5, 4, b, Direction.EAST);
            decor(color + "_corner", a + 5, 4, b + 3, Direction.SOUTH);
            decor(color + "_corner", a, 4, b + 3, Direction.WEST);
            for (int da : new int[] {0, 5}) {
                for (int db : new int[] {0, 3}) {
                    for (int y = 1; y <= 3; y++) {
                        decor("stall_post", a + da, y, b + db, Direction.NORTH);
                    }
                }
            }
            String[] crates = {"crate_of_fruit", "crate_of_vegetables", "crate_of_fish", "crate_of_bread", "crate_of_flowers"};
            decor(crates[i], a + 1, 2, b, Direction.NORTH);
            decor(crates[i + 2], a + 4, 2, b, Direction.NORTH);
            decor("crate", a + 2, 1, b + 2, Direction.NORTH);
            decor("sacks", a + 4, 1, b + 2, Direction.NORTH);
        }
        side(-20, 12);
        decor("cart", -22, 1, 9, Direction.EAST);
        box(-14, 1, 10, -12, 1, 10, Blocks.HAY_BLOCK);
        set(-13, 2, 10, Blocks.HAY_BLOCK);
        decor("well", -8, 1, 11, Direction.NORTH);
    }

    /** O pátio: alvos de treino, armas e postes de luz. O meio fica livre, porque é ali que se luta. */
    private void yard() {
        palette = Palette.of(post.first());
        for (int a = 13; a <= 19; a += 3) {
            decor("training_target", a, 1, -23, Direction.SOUTH);
        }
        decor("weapon_rack", 9, 1, -24, Direction.SOUTH);
        palette = Palette.of(post.second());
        decor("weapon_rack", 24, 1, 9, Direction.WEST);
        for (int[] lamp : new int[][] {{-10, -10}, {10, -10}, {10, 10}, {-10, 7}, {-5, -21}, {21, 5}}) {
            side(lamp[0], lamp[1]);
            decor("street_lamp", lamp[0], 1, lamp[1], Direction.NORTH);
        }
        // O pé do mastro.
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                side(a, b);
                boolean core = Math.abs(a) <= 1 && Math.abs(b) <= 1;
                set(a, 1, b, core ? Blocks.POLISHED_DIORITE : Blocks.STONE_BRICK_SLAB);
            }
        }
        palette = Palette.of(post.first());
        box(0, 2, 0, 0, POLE, 0, Blocks.SPRUCE_FENCE);
        box(0, 2, 0, 0, 4, 0, Blocks.SPRUCE_LOG);
        set(0, POLE + 1, 0, Blocks.GOLD_BLOCK);
        for (int[] at : new int[][] {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
            set(at[0], 2, at[1], Blocks.LANTERN);
        }
    }

    /** A bandeira grande do meio e as das quatro torres. */
    private void flags(@Nullable Country holder) {
        for (int a = 1; a <= 7; a++) {
            for (int down = 0; down < 5; down++) {
                boolean tail = a == 7 && down == 2 || a == 7 && (down == 1 || down == 3) || a == 6 && down == 2;
                // Uma onda leve: o pano recua um bloco no meio.
                int b = a >= 3 && a <= 5 ? 1 : 0;
                raw(a, POLE - down, b, (tail ? Blocks.AIR : holder == null && down >= 2 ? wool(post.second()) : holder == null ? wool(post.first())
                        : down == 2 ? Blocks.WHITE_WOOL : wool(holder)).defaultBlockState());
            }
        }
        for (int a : new int[] {-H + 3, H - 3}) {
            for (int b : new int[] {-H + 3, H - 3}) {
                Country owner = holder != null ? holder : -b >= a ? post.first() : post.second();
                for (int out = 1; out <= 4; out++) {
                    for (int down = 0; down < 3; down++) {
                        if (out < 4 || down != 1) {
                            raw(a + out, TOWER + 9 - down, b, wool(owner).defaultBlockState());
                        }
                    }
                }
            }
        }
    }
}
