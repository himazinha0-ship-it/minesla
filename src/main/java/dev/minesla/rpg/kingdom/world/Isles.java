package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * As ilhas de Estelária: a da capital, no lugar da ilha do dragão, a de entrada, ao sul, com a ponte entre as duas, e os quatro pousos
 * nas ilhas de fora, onde saem os portais da praça.
 */
public final class Isles {
    static final int CITY_Y = 80;
    /** O meio da ilha de entrada, em z; em x é sempre 0. */
    public static final int ENTRY_Z = 690;
    private static final int ENTRY_RADIUS = 46;
    /** Onde o jogador aparece, olhando para a cidade. */
    private static final int ARRIVAL_Z = ENTRY_Z + 8;
    /** O portal de saída, atrás de quem chega. */
    public static final int EXIT_Z = ENTRY_Z + 24;
    private static final int BRIDGE_HALF = 5;
    private static final int RIM = 56;

    private Isles() {}

    /** A ilha de entrada e a ponte, que ficam fora do quadrado da cidade. */
    public static boolean isEntrance(int x, int z) {
        return Math.abs(x) < 90 && z > 500 && z < ENTRY_Z + 90;
    }

    /** Se o ponto fica em cima da ponte ou na cabeceira dela. */
    public static boolean isBridge(int x, int z) {
        return Math.abs(x) <= BRIDGE_HALF + 2 && z >= 500 && z < ENTRY_Z - 16;
    }

    /** Onde fica o emissário: no pavilhão do leste da ilha de entrada. */
    public static BlockPos pavilion(Site site) {
        return new BlockPos(24, deck(site) + 1, ARRIVAL_Z - 4);
    }

    /** A altura do piso na ponte e na ilha de entrada: a mesma do portão sul. */
    public static int deck(Site site) {
        CityPlan plan = CityPlan.of(site);
        return site.y() + Mth.floor(plan.height(plan.size() / 2, plan.size() - 1));
    }

    public static BlockPos arrival(Site site) {
        return new BlockPos(0, deck(site) + 1, ARRIVAL_Z);
    }

    static void build(WorldGenLevel level, ChunkAccess chunk, KingdomMap map) {
        Site site = map.lone();
        ChunkPos pos = chunk.getPos();
        Brush brush = new Brush(chunk);
        if (site.distance(pos.getMiddleBlockX(), pos.getMiddleBlockZ()) <= RIM + 16) {
            CityPlan plan = CityPlan.of(site);
            for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                    island(brush, map.seed(), plan, x, z);
                }
            }
        }
        if (brush.touches(-90, 500, 90, ENTRY_Z + 90)) {
            entrance(brush, map.seed(), site);
        }
        if (Math.max(Math.abs(pos.x), Math.abs(pos.z)) > 60) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos landing = map.landing(level.getLevel(), side);
                if (brush.touches(landing.getX() - 10, landing.getZ() - 10, landing.getX() + 10, landing.getZ() + 10)) {
                    landing(brush, landing, side);
                }
            }
        }
    }

    private static void island(Brush brush, long seed, CityPlan plan, int x, int z) {
        Site site = plan.site();
        int distance = site.distance(x, z);
        double rim = 24 + 22 * Hash.smooth(seed + 1, x, z, 60) + (Hash.smooth(seed + 2, x, z, 14) - 0.5) * 12;
        if (distance > rim) {
            return;
        }
        double level = site.y() + plan.height(x - site.minX(), z - site.minZ());
        double out = distance / rim;
        int top = Mth.floor(level - out * out * 9 - (distance > 0 ? Hash.smooth(seed + 3, x, z, 8) * 2 : 0));
        // Fina na beira e funda no meio, com pontas de rocha penduradas.
        double inward = (site.size() / 2.0 + rim - Math.max(Math.abs(x), Math.abs(z))) / 380;
        double hang = Math.pow(Hash.smooth(seed + 4, x, z, 13), 3) * 22;
        int thick = (int) (4 + 50 * Hash.ease(Mth.clamp(inward, 0, 1)) + (Hash.smooth(seed + 5, x, z, 30)) * 10 + hang);
        int bottom = Math.max(3, top - thick);
        for (int y = bottom; y <= top; y++) {
            if (!brush.get(x, y, z).is(Blocks.END_STONE)) {
                brush.set(x, y, z, Blocks.END_STONE);
            }
        }
        if (Hash.unit(seed + 6, x, z) < 0.012) {
            brush.set(x, bottom - 1, z, Blocks.PEARLESCENT_FROGLIGHT);
        }
        int natural = brush.chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
        for (int y = top + 1; y <= natural + 1; y++) {
            brush.set(x, y, z, Blocks.AIR);
        }
        if (distance > 2 && distance < rim - 4) {
            shrub(brush, seed, x, top, z, 0.014);
        }
    }

    /** Coro, cristais e pedras soltas na beira das ilhas. */
    private static void shrub(Brush brush, long seed, int x, int top, int z, double chance) {
        double roll = Hash.unit(seed + 7, x, z);
        if (roll < chance * 0.45) {
            int high = 2 + (int) (Hash.unit(seed + 8, x, z) * 4);
            for (int i = 1; i <= high; i++) {
                brush.set(x, top + i, z, i == high ? Blocks.AMETHYST_CLUSTER : Blocks.AMETHYST_BLOCK);
            }
        } else if (roll < chance) {
            brush.set(x, top + 1, z, Blocks.END_STONE_BRICK_WALL);
            brush.set(x, top + 2, z, Blocks.END_ROD);
        }
    }

    private static void entrance(Brush brush, long seed, Site site) {
        int deck = deck(site);
        ChunkPos pos = brush.chunk.getPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                double angle = Math.atan2(z - ENTRY_Z, x);
                double away = Math.hypot(x, z - ENTRY_Z);
                double edge = ENTRY_RADIUS * (0.84 + 0.3 * Hash.smooth(seed + 11, Math.cos(angle) * 40, Math.sin(angle) * 40, 16));
                if (away <= edge) {
                    entryColumn(brush, seed, x, z, deck, away, edge);
                }
                if (Math.abs(x) <= BRIDGE_HALF + 1 && z >= 500 && z < ENTRY_Z - 16) {
                    bridge(brush, x, z, deck);
                }
            }
        }
        decorate(brush, deck);
    }

    private static void entryColumn(Brush brush, long seed, int x, int z, int deck, double away, double edge) {
        double slope = Math.sqrt(1 - away / edge);
        int bottom = deck - 3 - (int) (30 * slope + Hash.smooth(seed + 12, x, z, 9) * 12 * slope);
        for (int y = bottom; y <= deck; y++) {
            brush.set(x, y, z, Blocks.END_STONE);
        }
        double plaza = Math.hypot(x, z - ARRIVAL_Z + 2);
        if (plaza < 17) {
            boolean ring = plaza > 15.5 || plaza > 8 && plaza < 9.2;
            brush.set(x, deck, z, ring ? Blocks.PURPUR_BLOCK : (x + z & 3) == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.END_STONE_BRICKS);
        } else if (Math.abs(x) <= 3 && z > ARRIVAL_Z) {
            brush.set(x, deck, z, Blocks.END_STONE_BRICKS);
        } else if (away < edge - 5) {
            brush.set(x, deck, z, Hash.smooth(seed + 13, x, z, 11) > 0.45 ? Blocks.MYCELIUM : Blocks.END_STONE);
            if (Math.abs(x) > BRIDGE_HALF + 3) {
                shrub(brush, seed, x, deck, z, 0.03);
            }
        }
    }

    /** Uma ponte larga, com muretas de quartzo e luzes, em arcos por baixo. */
    private static void bridge(Brush brush, int x, int z, int deck) {
        int away = Math.abs(x);
        int step = Math.floorMod(z, 14);
        boolean rail = away == BRIDGE_HALF + 1;
        for (int y = deck + 1; y <= deck + 6; y++) {
            brush.set(x, y, z, Blocks.AIR);
        }
        brush.set(x, deck, z, rail ? Blocks.QUARTZ_BRICKS : away == 0 ? Blocks.AMETHYST_BLOCK : away == 3 ? Blocks.PURPUR_BLOCK : Blocks.END_STONE_BRICKS);
        int arch = 1 + (int) (Math.pow(Math.abs(step - 7) / 7.0, 2) * 5);
        for (int y = 1; y <= arch; y++) {
            brush.set(x, deck - y, z, away == BRIDGE_HALF + 1 ? Blocks.PURPUR_BLOCK : Blocks.END_STONE_BRICKS);
        }
        if (rail) {
            brush.set(x, deck + 1, z, step == 0 ? Blocks.QUARTZ_PILLAR : Blocks.END_STONE_BRICK_WALL);
            if (step == 0) {
                brush.set(x, deck + 2, z, Blocks.QUARTZ_PILLAR);
                brush.set(x, deck + 3, z, Blocks.QUARTZ_PILLAR);
                brush.set(x, deck + 4, z, Blocks.PEARLESCENT_FROGLIGHT);
                brush.set(x, deck + 5, z, Blocks.END_ROD);
            }
        }
    }

    private static void decorate(Brush brush, int deck) {
        // Arco na cabeceira da ponte.
        int gate = ENTRY_Z - 26;
        arch(brush, 0, deck, gate, 8, 13, Blocks.QUARTZ_BRICKS, Blocks.PURPUR_BLOCK);
        arch(brush, 0, deck, gate - 2, 8, 13, Blocks.PURPUR_PILLAR, Blocks.QUARTZ_BRICKS);
        // O portal de saída fica em uma bacia rasa, embaixo de um arco com cristais.
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int far = Math.max(Math.abs(dx), Math.abs(dz));
                boolean corner = Math.abs(dx) + Math.abs(dz) > 4;
                brush.set(dx, deck, EXIT_Z + dz, Blocks.END_STONE_BRICKS);
                if (far == 3 || corner) {
                    brush.set(dx, deck + 1, EXIT_Z + dz, dz == -3 && Math.abs(dx) < 2 ? Blocks.PURPUR_SLAB : Blocks.QUARTZ_BRICKS);
                } else {
                    brush.set(dx, deck + 1, EXIT_Z + dz, Blocks.END_PORTAL);
                }
            }
        }
        arch(brush, 0, deck, EXIT_Z + 4, 6, 12, Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN);
        // Dois pavilhões: um do emissário, outro para quem espera.
        for (int side : new int[] {-1, 1}) {
            int cx = side * 24;
            int cz = ARRIVAL_Z - 4;
            brush.disc(cx, deck, cz, 6.4, 0, Blocks.END_STONE_BRICKS);
            for (int[] post : new int[][] {{-4, -4}, {-4, 4}, {4, -4}, {4, 4}}) {
                brush.box(cx + post[0], deck + 1, cz + post[1], cx + post[0], deck + 5, cz + post[1], Blocks.PURPUR_PILLAR);
            }
            for (int i = 0; i <= 5; i++) {
                brush.disc(cx, deck + 6 + i, cz, 6.6 - i * 1.25, i == 0 ? 0 : 5.0 - i * 1.25, i % 2 == 0 ? Blocks.PURPUR_BLOCK : Blocks.QUARTZ_BRICKS);
            }
            brush.set(cx, deck + 5, cz, Blocks.PEARLESCENT_FROGLIGHT);
            brush.set(cx, deck + 12, cz, Blocks.END_ROD);
        }
        for (int[] at : new int[][] {{-14, -14}, {14, -14}, {-17, 14}, {17, 14}}) {
            obelisk(brush, at[0], deck, ARRIVAL_Z + at[1]);
        }
    }

    private static void obelisk(Brush brush, int x, int deck, int z) {
        brush.box(x - 1, deck + 1, z - 1, x + 1, deck + 1, z + 1, Blocks.END_STONE_BRICKS);
        brush.box(x, deck + 2, z, x, deck + 7, z, Blocks.QUARTZ_PILLAR);
        brush.set(x, deck + 8, z, Blocks.PEARLESCENT_FROGLIGHT);
        brush.set(x, deck + 9, z, Blocks.AMETHYST_CLUSTER);
    }

    /** Um arco de leste a oeste, com a luz no fecho. */
    static void arch(Brush brush, int cx, int deck, int z, int half, int high, Block post, Block trim) {
        int spring = high - half;
        for (int side : new int[] {-1, 1}) {
            brush.box(cx + side * half, deck + 1, z, cx + side * half, deck + spring, z, upright(post));
            brush.set(cx + side * half, deck + 1, z, trim);
        }
        for (int i = 0; i <= 90; i++) {
            double angle = Math.PI * i / 90;
            int x = cx + (int) Math.round(Math.cos(angle) * half);
            int y = deck + spring + (int) Math.round(Math.sin(angle) * half);
            brush.set(x, y, z, i % 18 < 5 ? trim.defaultBlockState() : upright(post));
        }
        brush.set(cx, deck + high + 1, z, Blocks.PEARLESCENT_FROGLIGHT);
        brush.set(cx, deck + high + 2, z, Blocks.END_ROD);
    }

    private static BlockState upright(Block block) {
        BlockState state = block.defaultBlockState();
        return state.hasProperty(RotatedPillarBlock.AXIS) ? state.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y) : state;
    }

    /** O bloco do chão no meio do pouso de um lado, em terra firme das ilhas de fora. */
    static BlockPos find(ServerLevel level, Direction side) {
        var generator = level.getChunkSource().getGenerator();
        var noise = level.getChunkSource().randomState();
        for (int reach = 1150; reach < 2400; reach += 40) {
            for (int turn = 0; turn < 9; turn++) {
                int off = (turn + 1) / 2 * (turn % 2 == 0 ? 60 : -60);
                int x = side.getStepX() * reach + side.getStepZ() * off;
                int z = side.getStepZ() * reach + side.getStepX() * off;
                List<Integer> heights = new ArrayList<>();
                for (int[] at : new int[][] {{0, 0}, {8, 0}, {-8, 0}, {0, 8}, {0, -8}}) {
                    heights.add(generator.getBaseHeight(x + at[0], z + at[1], Heightmap.Types.WORLD_SURFACE_WG, level, noise));
                    if (heights.getLast() < 50) {
                        break;
                    }
                }
                int low = heights.stream().min(Integer::compare).orElseThrow();
                int high = heights.stream().max(Integer::compare).orElseThrow();
                if (low >= 50 && high - low <= 5) {
                    return new BlockPos(x, high - 1, z);
                }
            }
        }
        // Sem ilha por perto, o pouso é uma ilhota própria.
        return new BlockPos(side.getStepX() * 1300, 66, side.getStepZ() * 1300);
    }

    private static void landing(Brush brush, BlockPos at, Direction side) {
        for (int i = 0; i < 7; i++) {
            brush.disc(at.getX(), at.getY() - i, at.getZ(), 9.4 - i * 0.7, 0, i == 0 ? Blocks.END_STONE_BRICKS : Blocks.END_STONE);
        }
        brush.disc(at.getX(), at.getY(), at.getZ(), 6.4, 5.4, Blocks.PURPUR_BLOCK);
        for (int i = 1; i <= 12; i++) {
            brush.disc(at.getX(), at.getY() + i, at.getZ(), 9.4, 0, Blocks.AIR);
        }
        gate(brush, at.above(), side.getAxis());
        for (Direction each : Direction.Plane.HORIZONTAL) {
            BlockPos post = at.relative(each, 7).relative(each.getClockWise(), 3);
            brush.set(post.getX(), post.getY() + 1, post.getZ(), Blocks.END_STONE_BRICK_WALL);
            brush.set(post.getX(), post.getY() + 2, post.getZ(), Blocks.PEARLESCENT_FROGLIGHT);
        }
    }

    /** Um portal de estrelas: anel de obsidiana e quartzo com a película no meio. {@code across} é o eixo por onde se atravessa. */
    public static void gate(Brush brush, BlockPos foot, Direction.Axis across) {
        Direction wide = across == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        BlockState film = ModBlocks.STAR_GATE.get().facing(wide.getAxis());
        for (int s = -3; s <= 3; s++) {
            for (int y = 0; y <= 6; y++) {
                double away = Math.hypot(s, y - 3);
                if (away > 3.7) {
                    continue;
                }
                BlockPos at = foot.relative(wide, s).above(y);
                brush.set(at.getX(), at.getY(), at.getZ(), away <= 2.4 ? film : (s + y & 1) == 0
                        ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.QUARTZ_BRICKS.defaultBlockState());
            }
        }
        BlockPos top = foot.above(7);
        brush.set(top.getX(), top.getY(), top.getZ(), Blocks.END_ROD);
    }
}
