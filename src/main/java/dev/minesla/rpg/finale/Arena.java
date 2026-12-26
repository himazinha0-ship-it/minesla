package dev.minesla.rpg.finale;

import dev.minesla.rpg.Minesla;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A arena, sozinha em uma dimensão vazia. É construída por código antes de cada luta, algumas colunas por tick, e refeita na luta
 * seguinte, porque a borda cai na terceira etapa.
 */
public final class Arena {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Minesla.id("void_arena"));
    public static final int RADIUS = 64;
    /** O que sobra depois que a borda cai. */
    public static final int CORE = 48;
    static final int FLOOR = 64;
    /** Onde se pisa, no meio. */
    public static final Vec3 CENTER = new Vec3(0.5, FLOOR + 1, 0.5);
    /** Até onde vão as ruínas em volta. */
    private static final int EDGE = RADIUS + 22;
    private static final int CHUNKS = 6;
    private static final int COLUMNS_PER_TICK = 420;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** A cor de cada reino, na ordem deles, na estrela de seis pontas do chão. */
    private static final Block[] RAYS = {Blocks.LIGHT_BLUE_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE,
            Blocks.RED_CONCRETE, Blocks.MAGENTA_CONCRETE};

    private final ServerLevel level;
    private int built;
    private boolean forced;
    private List<BlockPos> falling = List.of();
    private int fallen;

    Arena(ServerLevel level) {
        this.level = level;
    }

    static ServerLevel level(MinecraftServer server) {
        return server.getLevel(DIMENSION);
    }

    boolean isReady() {
        return built >= side() * side();
    }

    private static int side() {
        return EDGE * 2 + 1;
    }

    /** Mais um pedaço. @return se terminou */
    boolean build() {
        if (!forced) {
            forced = true;
            hold(true);
        }
        for (int i = 0; i < COLUMNS_PER_TICK && !isReady(); i++, built++) {
            column(built % side() - EDGE, built / side() - EDGE);
        }
        return isReady();
    }

    void hold(boolean on) {
        for (int x = -CHUNKS; x < CHUNKS; x++) {
            for (int z = -CHUNKS; z < CHUNKS; z++) {
                level.setChunkForced(x, z, on);
            }
        }
    }

    private void put(int x, int y, int z, Block block) {
        BlockState state = block.defaultBlockState();
        BlockPos pos = new BlockPos(x, y, z);
        if (level.getBlockState(pos) != state) {
            level.setBlock(pos, state, FLAGS);
        }
    }

    private static double noise(int x, int z, int salt) {
        return dev.minesla.rpg.kingdom.world.Hash.unit(x * 73856093L ^ z * 19349663L, salt, 11);
    }

    /** Ondulação larga, para as bordas e as rochas não parecerem feitas de pontos soltos. */
    private static double swell(double x, double z) {
        return Math.sin(x * 0.21 + 1.3) * Math.cos(z * 0.17) + 0.5 * Math.sin(x * 0.43 - z * 0.39);
    }

    private void column(int x, int z) {
        double away = Math.sqrt(x * x + z * z);
        double edge = RADIUS + swell(x, z) * 1.4;
        if (away > edge) {
            ruins(x, z, away);
            return;
        }
        put(x, FLOOR, z, tile(x, z, away));
        // Por baixo, uma rocha que afina até a ponta.
        int deep = 3 + (int) ((1 - away / RADIUS) * 34 + swell(x * 1.7, z * 1.7) * 3);
        for (int i = 1; i <= deep; i++) {
            put(x, FLOOR - i, z, i < 3 ? Blocks.OBSIDIAN : noise(x + i, z - i, i) > 0.93 ? Blocks.CRYING_OBSIDIAN : swell(x + i, z + i * 2) > 0.5 ? Blocks.BLACKSTONE : Blocks.DEEPSLATE);
        }
        for (int y = 1; y < 14; y++) {
            put(x, FLOOR + y, z, Blocks.AIR);
        }
    }

    /** Anéis de pedra, seis raios com a cor de cada reino e o olho do dragão no meio. */
    private static Block tile(int x, int z, double away) {
        double angle = Math.atan2(z, x) + Math.PI;
        double sector = angle / (Math.PI / 3);
        int ray = (int) Math.floor(sector + 0.5) % 6;
        double side = Math.abs(sector - Math.floor(sector + 0.5)) * (Math.PI / 3) * away;
        if (away < 6) {
            return away < 2.5 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN;
        }
        if (away > RADIUS - 3) {
            return noise(x, z, 1) > 0.5 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS;
        }
        for (int ring : new int[] {9, 24, CORE, RADIUS - 5}) {
            if (Math.abs(away - ring) < 0.8) {
                return (x * 7 + z * 13) % 11 == 0 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.PURPUR_BLOCK;
            }
        }
        if (side < 0.7 && away < CORE) {
            return Blocks.SEA_LANTERN;
        }
        if (side < 1.8 && away < CORE) {
            return RAYS[ray];
        }
        if (away > CORE) {
            return swell(x * 2, z * 2) > 0.4 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES;
        }
        return ((int) Math.floor(away / 5) + ray) % 2 == 0 ? swell(x, z) > 0.5 ? Blocks.TUFF_BRICKS : Blocks.POLISHED_TUFF : swell(x * 2, z * 2) > 0.2 ? Blocks.DEEPSLATE_BRICKS : Blocks.POLISHED_DEEPSLATE;
    }

    /** Doze pilares partidos e ilhas de pedra do End flutuam em volta. */
    private void ruins(int x, int z, double away) {
        double angle = Math.atan2(z, x);
        int index = Math.floorMod(Math.round((float) (angle / (Math.PI / 6))), 12);
        double at = index * Math.PI / 6;
        double reach = RADIUS + 9;
        double dx = x - Math.cos(at) * reach;
        double dz = z - Math.sin(at) * reach;
        double from = Math.max(Math.abs(dx), Math.abs(dz));
        if (from < 3.6) {
            int tall = 13 + index * 7 % 11;
            int bottom = -5 - (int) ((3.6 - from) * 3);
            for (int y = bottom; y < 30; y++) {
                boolean cap = y == tall - 1 || y == 0;
                boolean in = y < 0 || y < tall - (int) (noise(x, z, index) * 4) && (cap ? from < 3.2 : from < 2.4);
                put(x, FLOOR + y, z, !in ? Blocks.AIR : y == 6 ? Blocks.SEA_LANTERN : cap ? Blocks.PURPUR_BLOCK : y < 0 ? Blocks.END_STONE : Blocks.OBSIDIAN);
            }
            return;
        }
        double island = swell(x * 0.7 + 40, z * 0.7 - 12);
        if (away > RADIUS + 13 && away < EDGE - 1 && island > 0.62) {
            int top = FLOOR - 4 + (int) (swell(x * 0.2, z * 0.2) * 6);
            for (int y = 0; y < 2 + (island - 0.62) * 14; y++) {
                put(x, top - y, z, Blocks.END_STONE);
            }
        }
    }

    // A borda

    /** Começa a derrubar a borda, de fora para dentro e em ordem embaralhada. */
    void crumble() {
        List<BlockPos> outer = new ArrayList<>();
        for (int x = -EDGE; x <= EDGE; x++) {
            for (int z = -EDGE; z <= EDGE; z++) {
                double away = Math.sqrt(x * x + z * z);
                if (away > CORE + 1.5 + swell(x, z) && away < RADIUS + 4) {
                    outer.add(new BlockPos(x, FLOOR, z));
                }
            }
        }
        Collections.shuffle(outer, new Random(level.getGameTime()));
        outer.sort(java.util.Comparator.comparingInt(pos -> -(int) (Math.sqrt(pos.distSqr(BlockPos.ZERO.atY(FLOOR))) / 6)));
        falling = outer;
        fallen = 0;
    }

    boolean isCrumbling() {
        return fallen < falling.size();
    }

    void crumbleMore() {
        for (int i = 0; i < 90 && isCrumbling(); i++, fallen++) {
            BlockPos top = falling.get(fallen);
            if (i % 9 == 0) {
                level.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_DESTROY_BLOCK, top, Block.getId(level.getBlockState(top)));
            }
            for (int y = 0; y < 34; y++) {
                BlockPos pos = top.below(y);
                if (level.getBlockState(pos).isAir()) {
                    break;
                }
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
            }
        }
    }

    /** O chão da borda ainda pode faltar para quem está de pé: o ponto seguro mais perto. */
    static Vec3 inside(Vec3 point, double limit) {
        Vec3 out = point.subtract(CENTER).multiply(1, 0, 1);
        double away = Mth.clamp(out.length(), 0, limit);
        return CENTER.add(out.lengthSqr() < 0.01 ? Vec3.ZERO : out.normalize().scale(away));
    }
}
