package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.kingdom.world.Country;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A maior casa à venda: três andares, duas alas, varanda, jardim com fonte e piscina. Fica em um parque e é erguida no mundo já pronto,
 * na primeira vez que alguém a visita, então também existe em cidades construídas antes dela.
 */
public final class Mansion {
    static final int WIDTH = 35;
    static final int DEPTH = 33;
    /** Até onde o prédio sobe, com folga para as árvores do parque. */
    private static final int HEIGHT = 26;
    /** Copas de árvores do parque que passam por cima do muro. */
    private static final int FRINGE = 5;

    private static final int MIDDLE = 17;
    private static final int BODY_A0 = 9;
    private static final int BODY_A1 = 25;
    private static final int BODY_B0 = 12;
    private static final int WING_B0 = 14;
    private static final int BACK = 24;
    private static final int WING = 8;
    private static final int F = Houses.FLOOR;

    private final Canvas c;
    private final Look look;
    private final Homes homes;
    private final RandomSource taste;
    private int spacing;

    private Mansion(Canvas c, Look look) {
        this.c = c;
        this.look = look;
        homes = new Homes(c, District.Style.NOBLE, look);
        taste = RandomSource.create(c.random().nextLong() + 5);
    }

    /** Metros quadrados de piso, somando os andares. */
    static int area() {
        return (BODY_A1 - BODY_A0 - 1) * (BACK - BODY_B0 - 1) * 3 + 2 * (WING - 1) * (BACK - WING_B0 - 1) * 2;
    }

    /** Os pedaços do mundo em que a mansão mexe. */
    public static List<ChunkPos> chunks(CityPlan plan, Lot lot) {
        int x = plan.site().minX() + lot.u();
        int z = plan.site().minZ() + lot.v();
        return ChunkPos.rangeClosed(new ChunkPos(x - FRINGE >> 4, z - FRINGE >> 4),
                new ChunkPos(x + lot.sizeU() + FRINGE >> 4, z + lot.sizeV() + FRINGE >> 4)).toList();
    }

    /** Constrói a parte que cai em um chunk. */
    public static void build(ServerLevel level, CityPlan plan, Lot lot, ChunkPos chunk, Collection<BlockPos> joins) {
        prune(level, plan, lot, chunk);
        Canvas canvas = new Canvas(level, chunk, plan, lot, joins);
        new Mansion(canvas, Look.pick(District.Style.NOBLE, canvas.random(), plan.site().country())).build();
    }

    /** Depois de todos os chunks: cercas e vidros se ligam e, em Nevária, a neve cobre o que ficou ao ar livre. */
    public static void finish(ServerLevel level, CityPlan plan, Lot lot, Collection<BlockPos> joins) {
        for (BlockPos pos : joins) {
            BlockState state = level.getBlockState(pos);
            level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        if (plan.site().country() != Country.NEVARIA) {
            return;
        }
        for (int a = 0; a < lot.width(); a++) {
            for (int b = 0; b < lot.depth(); b++) {
                BlockPos top = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, lot.at(plan, a, 0, b));
                BlockState below = level.getBlockState(top.below());
                if (below.isSolidRender(level, top.below()) && !below.is(Blocks.ICE) && level.isEmptyBlock(top)) {
                    level.setBlock(top, Blocks.SNOW.defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (below.hasProperty(BlockStateProperties.SNOWY)) {
                        level.setBlock(top.below(), below.setValue(BlockStateProperties.SNOWY, true), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    /** Tira as árvores do parque que cresceram ali, com as copas que passariam da cerca. */
    private static void prune(ServerLevel level, CityPlan plan, Lot lot, ChunkPos chunk) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int minX = plan.site().minX() + lot.u();
        int minZ = plan.site().minZ() + lot.v();
        int ground = plan.site().y() + lot.level();
        for (int x = Math.max(chunk.getMinBlockX(), minX - FRINGE); x <= Math.min(chunk.getMaxBlockX(), minX + lot.sizeU() + FRINGE); x++) {
            for (int z = Math.max(chunk.getMinBlockZ(), minZ - FRINGE); z <= Math.min(chunk.getMaxBlockZ(), minZ + lot.sizeV() + FRINGE); z++) {
                if (plan.ground(x - plan.site().minX(), z - plan.site().minZ()) != CityPlan.Ground.PARK) {
                    continue;
                }
                for (int y = ground + 1; y <= ground + HEIGHT; y++) {
                    BlockState state = level.getBlockState(cursor.set(x, y, z));
                    if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(Blocks.SNOW)) {
                        level.setBlock(cursor, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    }
                }
            }
        }
    }

    private void build() {
        c.box(0, 1, 0, WIDTH - 1, HEIGHT, DEPTH - 1, Blocks.AIR);
        c.foundation(0, 0, WIDTH - 1, DEPTH - 1, look.base());
        for (int a = 0; a < WIDTH; a++) {
            for (int b = 0; b < DEPTH; b++) {
                c.raw(a, 0, b, c.palette.soil.defaultBlockState());
            }
        }
        for (int side = 0; side < 2; side++) {
            int a0 = side == 0 ? 1 : BODY_A1;
            shell(a0, WING_B0, a0 + WING, 2);
            // No lugar da porta que toda casa tem na frente, uma janela.
            int door = a0 + WING / 2;
            c.box(door, 0, WING_B0, door, 3, WING_B0, look.wall());
            c.box(door, 0, WING_B0 - 1, door + 1, 3, WING_B0 - 1, Blocks.AIR);
            c.raw(door, 0, WING_B0 - 1, c.palette.soil.defaultBlockState());
            c.raw(door + 1, 0, WING_B0 - 1, c.palette.soil.defaultBlockState());
            Houses.window(c, look, door, 2, WING_B0, Direction.NORTH, false);
            c.gable(a0, WING_B0, a0 + WING, BACK, 2 * F, true, false, look.stairs(), look.roof(), look.upper(), 1);
        }
        shell(BODY_A0, BODY_B0, BODY_A1, 3);
        int top = c.gable(BODY_A0, BODY_B0, BODY_A1, BACK, 3 * F, true, false, look.stairs(), look.roof(), look.upper(), 1);
        for (int a : new int[] {BODY_A0 + 3, BODY_A1 - 3}) {
            c.box(a, 3 * F + 1, BACK - 3, a, top + 1, BACK - 3, Blocks.BRICKS);
            c.set(a, top + 2, BACK - 3, Blocks.BRICK_WALL);
        }
        passages();
        stairs();
        portico();
        rooms();
        garden();
        backyard();
    }

    private void shell(int a0, int b0, int a1, int floors) {
        // O mesmo sorteio nas três partes, para as janelas combinarem.
        spacing = Houses.shell(c, RandomSource.create(c.random().nextLong()), look, a0, b0, a1, BACK, floors, false);
    }

    /** As paredes entre o corpo da casa e as alas não têm janelas, só passagens largas. */
    private void passages() {
        for (int a : new int[] {BODY_A0, BODY_A1}) {
            for (int floor = 0; floor < 2; floor++) {
                int y = floor * F + 1;
                c.box(a, y, WING_B0 + 1, a, y + 2, BACK - 1, floor == 0 ? look.wall() : look.upper());
                c.box(a, y, 15, a, y + 1, 16, Blocks.AIR);
            }
        }
    }

    private void stairs() {
        // A escadaria do salão, de três blocos de largura, sobe para o fundo.
        c.box(MIDDLE - 1, F, 18, MIDDLE + 1, F, 22, Blocks.AIR);
        for (int i = 0; i < F; i++) {
            for (int a = MIDDLE - 1; a <= MIDDLE + 1; a++) {
                c.stair(a, i + 1, 19 + i, look.stairs(), Direction.SOUTH, false);
                if (i > 0) {
                    c.box(a, 1, 19 + i, a, i, 19 + i, look.base());
                }
            }
        }
        // A do último andar fica junto à parede da esquerda e sobe para a frente.
        c.box(BODY_A0 + 1, 2 * F, 18, BODY_A0 + 2, 2 * F, 21, Blocks.AIR);
        for (int i = 0; i < F; i++) {
            for (int a = BODY_A0 + 1; a <= BODY_A0 + 2; a++) {
                c.stair(a, F + 1 + i, 21 - i, look.stairs(), Direction.NORTH, false);
                if (i > 0) {
                    c.box(a, F + 1, 21 - i, a, F + i, 21 - i, look.base());
                }
            }
        }
        for (int b = 17; b <= 21; b++) {
            c.set(MIDDLE - 2, F + 1, b, look.fence());
            c.set(MIDDLE + 2, F + 1, b, look.fence());
        }
        c.box(MIDDLE - 1, F + 1, 17, MIDDLE + 1, F + 1, 17, look.fence());
        c.box(BODY_A0 + 3, 2 * F + 1, 19, BODY_A0 + 3, 2 * F + 1, 22, look.fence());
        c.box(BODY_A0 + 1, 2 * F + 1, 22, BODY_A0 + 2, 2 * F + 1, 22, look.fence());
    }

    /** Colunas de dois andares na entrada, com uma varanda entre elas. */
    private void portico() {
        c.box(13, 0, 9, 21, 0, 11, look.base());
        c.box(MIDDLE, 1, 9, MIDDLE, 3, 11, Blocks.AIR);
        c.box(13, F, 9, 21, F, 11, look.plank());
        for (int a = 13; a <= 21; a++) {
            c.log(a, F, 9, look.post(), Direction.Axis.X);
            c.set(a, F + 1, 9, look.fence());
        }
        for (int b = 10; b <= 11; b++) {
            c.set(13, F + 1, b, look.fence());
            c.set(21, F + 1, b, look.fence());
        }
        for (int a : new int[] {13, 15, 19, 21}) {
            c.box(a, 1, 9, a, F - 1, 9, Blocks.QUARTZ_PILLAR);
            c.box(a, F + 1, 9, a, 2 * F - 1, 9, Blocks.QUARTZ_PILLAR);
        }
        c.box(12, 2 * F, 8, 22, 2 * F, 11, look.roof());
        for (int a = 12; a <= 22; a++) {
            c.stair(a, 2 * F + 1, 8, look.stairs(), Direction.SOUTH, false);
            c.slab(a, 2 * F + 1, 9, look.slab(), false);
            c.slab(a, 2 * F + 1, 10, look.slab(), false);
            c.slab(a, 2 * F + 1, 11, look.slab(), false);
        }
        c.lantern(MIDDLE, F - 1, 10, true);
        c.lantern(MIDDLE - 3, 2 * F - 1, 10, true);
        c.lantern(MIDDLE + 3, 2 * F - 1, 10, true);
        // Porta dupla embaixo e a da varanda em cima.
        for (int y : new int[] {1, F + 1}) {
            c.door(MIDDLE, y, BODY_B0, look.door(), Direction.SOUTH);
            c.set(MIDDLE, y + 2, BODY_B0, look.post());
        }
        c.decor("standard", MIDDLE - 3, F + 1, 11, Direction.NORTH);
        c.decor("standard", MIDDLE + 3, F + 1, 11, Direction.NORTH);
    }

    private Room room(int a0, int b0, int a1, int floor, boolean west, boolean east) {
        Room room = new Room(c, taste, a0 + 1, b0 + 1, a1 - 1, BACK - 1, floor * F + 1);
        for (int a = a0 + 2; a <= a1 - 2; a += spacing) {
            room.window(a, room.b0, Direction.NORTH);
            room.window(a, room.b1, Direction.SOUTH);
            if (floor > 0 || a != MIDDLE) {
                room.curtain(a, room.b0, Direction.NORTH);
            }
        }
        for (int b = b0 + 2; b <= BACK - 2; b += spacing + 1) {
            if (west) {
                room.window(room.a0, b, Direction.WEST);
            }
            if (east) {
                room.window(room.a1, b, Direction.EAST);
            }
        }
        return room;
    }

    private void rooms() {
        hall();
        for (int floor = 0; floor < 2; floor++) {
            Room left = room(1, WING_B0, BODY_A0, floor, true, false);
            Room right = room(BODY_A1, WING_B0, WIDTH - 2, floor, false, true);
            for (int b = 15; b <= 16; b++) {
                left.keep(left.a1, b);
                right.keep(right.a0, b);
            }
            if (floor == 0) {
                // Portas para o quintal.
                left.keep(5, BACK - 1);
                right.keep(29, BACK - 1);
                homes.living(left, left.a1);
                homes.study(right);
            } else {
                homes.bedroom(left, false);
                homes.bedroom(right, false);
                right.stand("minecraft:chest");
            }
            c.decor("chandelier", 5, left.y + 2, 19, Direction.NORTH);
            c.decor("chandelier", 29, left.y + 2, 19, Direction.NORTH);
        }
        for (int a : new int[] {5, 29}) {
            c.door(a, 1, BACK, look.door(), Direction.NORTH);
            c.set(a, 3, BACK, look.wall());
        }
        gallery();
        master();
    }

    private void hall() {
        Room hall = room(BODY_A0, BODY_B0, BODY_A1, 0, false, false);
        for (int b = 13; b <= 18; b++) {
            for (int a = MIDDLE - 1; a <= MIDDLE + 1; a++) {
                hall.keep(a, b);
            }
        }
        for (int b = 19; b <= 23; b++) {
            for (int a = MIDDLE - 1; a <= MIDDLE + 1; a++) {
                hall.block(a, b);
            }
        }
        for (int b = 15; b <= 16; b++) {
            hall.keep(hall.a0, b);
            hall.keep(hall.a1, b);
        }
        // Tapete da porta à escada.
        for (int b = 13; b <= 18; b++) {
            c.set(MIDDLE, 1, b, look.carpet());
        }
        for (String piece : new String[] {"fireplace", "statue", "statue", "armchair", "armchair", "bookcase", "armor_display", "vase", "vase", "bench", "dresser"}) {
            hall.stand(piece);
        }
        hall.hang("mirror");
        hall.hang("standard");
        hall.hang("standard");
        c.decor("chandelier", MIDDLE - 4, 3, 17, Direction.NORTH);
        c.decor("chandelier", MIDDLE + 4, 3, 17, Direction.NORTH);
        c.lantern(MIDDLE, 3, 14, true);
    }

    private void gallery() {
        Room gallery = room(BODY_A0, BODY_B0, BODY_A1, 1, false, false);
        for (int b = 17; b <= 22; b++) {
            for (int a = MIDDLE - 2; a <= MIDDLE + 2; a++) {
                if (b < 22) {
                    gallery.block(a, b);
                } else {
                    gallery.keep(a, b);
                }
            }
            for (int a = gallery.a0; a <= gallery.a0 + 1; a++) {
                if (b >= 18 && b <= 21) {
                    gallery.block(a, b);
                }
            }
        }
        for (int a = gallery.a0; a <= gallery.a0 + 2; a++) {
            gallery.keep(a, 22);
        }
        for (int b = 15; b <= 16; b++) {
            gallery.keep(gallery.a0, b);
            gallery.keep(gallery.a1, b);
        }
        gallery.keep(MIDDLE, 13);
        gallery.keep(MIDDLE, 14);
        for (String piece : new String[] {"armchair", "bookcase", "armchair", "statue", "vase", "bookcase", "armor_display", "vase", "minecraft:lectern"}) {
            gallery.stand(piece);
        }
        gallery.hang("wall_clock");
        gallery.hang("weapon_rack");
        gallery.hang("standard");
        c.decor("chandelier", MIDDLE - 5, F + 3, 15, Direction.NORTH);
        c.decor("chandelier", MIDDLE + 5, F + 3, 17, Direction.NORTH);
        c.lantern(MIDDLE, F + 3, 15, true);
    }

    private void master() {
        Room master = room(BODY_A0, BODY_B0, BODY_A1, 2, true, true);
        for (int b = 18; b <= 22; b++) {
            for (int a = master.a0; a <= master.a0 + 2; a++) {
                if (b > 18) {
                    master.block(a, b);
                } else {
                    master.keep(a, b);
                }
            }
        }
        for (int a = master.a0; a <= master.a0 + 2; a++) {
            master.block(a, 23);
        }
        homes.bedroom(master, false);
        for (String piece : new String[] {"wardrobe", "minecraft:chest", "minecraft:chest", "armchair", "armchair", "bookcase", "minecraft:enchanting_table", "statue", "vase", "fireplace"}) {
            master.stand(piece);
        }
        master.desk("quill");
        c.decor("chandelier", MIDDLE - 3, 2 * F + 3, 17, Direction.NORTH);
        c.decor("chandelier", MIDDLE + 4, 2 * F + 3, 18, Direction.NORTH);
    }

    private void garden() {
        for (int a = 0; a < WIDTH; a++) {
            fence(a, 0);
            fence(a, DEPTH - 1);
        }
        for (int b = 0; b < DEPTH; b++) {
            fence(0, b);
            fence(WIDTH - 1, b);
        }
        c.box(MIDDLE - 1, 0, 0, MIDDLE + 1, 0, 8, Blocks.POLISHED_ANDESITE);
        c.box(MIDDLE - 1, 1, 0, MIDDLE + 1, 2, 0, Blocks.AIR);
        for (int a : new int[] {MIDDLE - 2, MIDDLE + 2}) {
            c.box(a, 1, 0, a, 3, 0, Blocks.QUARTZ_PILLAR);
            c.lantern(a, 4, 0, false);
        }
        // A fonte fica no meio do caminho, que dá a volta nela.
        c.cylinder(MIDDLE, 5, 4.3, 0, 0, Blocks.POLISHED_ANDESITE, true);
        c.cylinder(MIDDLE, 5, 2.6, 1, 1, look.wall(), true);
        c.cylinder(MIDDLE, 5, 1.6, 1, 1, pool(), true);
        c.box(MIDDLE, 1, 5, MIDDLE, 3, 5, Blocks.QUARTZ_PILLAR);
        c.set(MIDDLE, 4, 5, Blocks.SEA_LANTERN);
        for (int side = -1; side <= 1; side += 2) {
            Houses.tree(c, MIDDLE + side * 12, 1, 6, 8);
            c.decor("street_lamp", MIDDLE + side * 6, 1, 2, Direction.NORTH);
            c.decor("bench", MIDDLE + side * 6, 1, 7, Direction.NORTH);
            c.decor("statue", MIDDLE + side * 6, 1, 10, Direction.NORTH);
            // Canteiros junto à cerca da frente e às alas.
            for (int i = 0; i < 6; i++) {
                flower(MIDDLE + side * (8 + i), 2);
                flower(MIDDLE + side * (9 + i), WING_B0 - 2);
            }
        }
    }

    private Block pool() {
        // Em Nevária a água vira gelo; em Cindária não há água, e a paleta põe magma.
        return c.palette.country == Country.NEVARIA ? Blocks.ICE : Blocks.WATER;
    }

    private void flower(int a, int b) {
        Block[] flowers = c.palette.country.isLand() ? new Block[] {Blocks.AZURE_BLUET, Blocks.CORNFLOWER, Blocks.WHITE_TULIP, Blocks.ALLIUM}
                : new Block[] {Blocks.WARPED_ROOTS, Blocks.CRIMSON_ROOTS, Blocks.WARPED_FUNGUS, Blocks.CRIMSON_FUNGUS};
        c.raw(a, 0, b, (c.palette.country.isLand() ? Blocks.GRASS_BLOCK : Blocks.WARPED_NYLIUM).defaultBlockState());
        c.raw(a, 1, b, flowers[Mth.positiveModulo(a * 3 + b, flowers.length)].defaultBlockState());
    }

    private void fence(int a, int b) {
        boolean post = (a == 0 || a == WIDTH - 1) && (b == 0 || b == DEPTH - 1 || b % 8 == 0) || (b == 0 || b == DEPTH - 1) && (a - MIDDLE) % 5 == 0;
        c.set(a, 0, b, look.base());
        c.set(a, 1, b, look.wall());
        if (post) {
            c.set(a, 2, b, look.wall());
            c.lantern(a, 3, b, false);
        } else {
            c.set(a, 2, b, look.fence());
        }
    }

    private void backyard() {
        c.box(2, 0, 26, 13, 0, 31, Blocks.SMOOTH_QUARTZ);
        c.box(3, -1, 27, 12, 0, 30, pool());
        c.decor("bench", 14, 1, 28, Direction.WEST);
        // Um caramanchão com mesa, para comer ao ar livre.
        c.box(22, 0, 26, 31, 0, 31, look.plank());
        for (int a : new int[] {22, 31}) {
            for (int b : new int[] {26, 31}) {
                c.box(a, 1, b, a, 3, b, look.fence());
            }
        }
        for (int a = 22; a <= 31; a++) {
            for (int b = 26; b <= 31; b++) {
                if (a == 22 || a == 31 || b == 26 || b == 31 || a % 2 == 0) {
                    c.slab(a, 4, b, look.slab(), false);
                }
            }
        }
        for (int a = 25; a <= 28; a++) {
            c.decor("table", a, 1, 28, Direction.NORTH);
            c.decor("chair", a, 1, 27, Direction.SOUTH);
            c.decor("chair", a, 1, 29, Direction.NORTH);
        }
        c.decor("fruit_bowl", 25, 2, 28, Direction.NORTH);
        c.decor("candelabra", 26, 2, 28, Direction.NORTH);
        c.decor("cheese_board", 28, 2, 28, Direction.NORTH);
        c.lantern(26, 3, 28, true);
        c.set(26, 4, 28, look.slab());
        c.box(4, 0, 25, 30, 0, 25, Blocks.POLISHED_ANDESITE);
        c.box(16, 0, 26, 18, 0, 31, Blocks.POLISHED_ANDESITE);
        c.decor("well", MIDDLE, 1, 30, Direction.NORTH);
        c.decor("minecraft:crafting_table", 20, 1, 25, Direction.SOUTH);
    }
}
