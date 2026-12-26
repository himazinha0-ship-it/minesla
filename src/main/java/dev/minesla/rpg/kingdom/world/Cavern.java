package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.District;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * A caverna de Cindária, no centro do Nether: um salão de um quilômetro cercado por um lago de lava, com uma ponte em cada portão e
 * túneis até onde saem os portais das capitais do mundo normal.
 */
public final class Cavern {
    static final int CITY_Y = 38;
    /** Teto mais alto; daí até a pedra-mãe a rocha fica inteira. */
    private static final int ROOF = 119;
    private static final int LAVA = 31;
    private static final int LAKE_BED = 23;
    /** Largura do lago de lava, contada da muralha. */
    private static final int LAKE = 44;
    /** Onde o teto encontra a margem. */
    private static final int EDGE = 62;
    /** Até onde vão os túneis: os portais das capitais saem a uns 625 blocos do centro. */
    private static final int TUNNEL = 220;
    private static final int BRIDGE_HALF = 5;

    private Cavern() {}

    static void build(ChunkAccess chunk, KingdomMap map) {
        Site site = map.lone();
        ChunkPos pos = chunk.getPos();
        int distance = site.distance(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
        if (distance > TUNNEL + 16) {
            return;
        }
        CityPlan plan = CityPlan.of(site);
        Brush brush = new Brush(chunk);
        if (distance <= EDGE + 16) {
            for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                    column(brush, map.seed(), plan, x, z, site.distance(x, z));
                }
            }
        }
        int half = site.size() / 2;
        if (Math.min(Math.abs(pos.getMiddleBlockX()), Math.abs(pos.getMiddleBlockZ())) <= BRIDGE_HALF + 16 && distance > 0) {
            for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                    // A avenida tem 12 blocos e vai de -6 a 5; o passo é contado do portão para fora.
                    boolean northSouth = Math.abs(z) > Math.abs(x);
                    int side = northSouth ? x : z;
                    int along = (northSouth ? Math.abs(z) : Math.abs(x)) - half;
                    if (along >= 0 && along <= TUNNEL && Math.abs(side) <= BRIDGE_HALF + 2) {
                        int u = Mth.clamp(x - site.minX(), 0, plan.size() - 1);
                        int v = Mth.clamp(z - site.minZ(), 0, plan.size() - 1);
                        int middle = plan.size() / 2;
                        int deck = site.y() + Mth.floor(plan.height(northSouth ? middle : u, northSouth ? v : middle));
                        road(brush, x, z, side, along, deck);
                    }
                }
            }
        }
    }

    private static void column(Brush brush, long seed, CityPlan plan, int x, int z, int distance) {
        if (distance > EDGE) {
            return;
        }
        Site site = plan.site();
        int u = x - site.minX();
        int v = z - site.minZ();
        int ground = site.y() + Mth.floor(plan.height(u, v));
        double wide = Hash.smooth(seed + 1, x, z, 24);
        int roof = roof(seed, plan, x, z, distance, wide);
        if (distance == 0) {
            for (int y = 5; y <= ground; y++) {
                if (y > ground - 5 || hollow(brush.get(x, y, z))) {
                    brush.set(x, y, z, y > ground - 5 ? Blocks.BLACKSTONE : Blocks.NETHERRACK);
                }
            }
            clear(brush, x, z, ground + 1, roof);
            ceiling(brush, seed, x, z, roof, true);
            return;
        }
        int shore = LAKE + (int) ((Hash.smooth(seed + 2, x, z, 20) - 0.5) * 14);
        int cliff = 2 + (int) (Hash.smooth(seed + 3, x, z, 6) * 3);
        if (distance <= cliff) {
            // O pé da muralha desce em degraus até o lago.
            int top = ground - (distance - 1) * 2;
            for (int y = LAKE_BED; y <= top; y++) {
                brush.set(x, y, z, Hash.unit(seed + 4, x * 31L + y, z) < 0.3 ? Blocks.BASALT : Blocks.BLACKSTONE);
            }
            clear(brush, x, z, top + 1, roof);
        } else if (distance <= shore) {
            double column = Hash.smooth(seed + 5, x, z, 7);
            int rock = column > 0.84 ? LAVA + (int) ((column - 0.84) * 60) : LAKE_BED;
            brush.box(x, LAKE_BED - 3, z, x, LAKE_BED, z, Blocks.BLACKSTONE);
            brush.box(x, LAKE_BED + 1, z, x, Math.max(rock, LAKE_BED), z, Blocks.BASALT);
            for (int y = rock + 1; y <= LAVA; y++) {
                brush.set(x, y, z, Blocks.LAVA);
            }
            clear(brush, x, z, Math.max(rock, LAVA) + 1, roof);
        } else {
            int floor = LAVA + (int) ((distance - shore) * 0.55 + Hash.smooth(seed + 6, x, z, 9) * 3);
            if (floor + 2 >= roof) {
                return;
            }
            for (int y = LAKE_BED; y <= floor; y++) {
                if (y > floor - 2 || hollow(brush.get(x, y, z))) {
                    brush.set(x, y, z, wide > 0.55 ? Blocks.BASALT : Blocks.BLACKSTONE);
                }
            }
            clear(brush, x, z, floor + 1, roof);
        }
        ceiling(brush, seed, x, z, roof, false);
    }

    /** O primeiro bloco de pedra acima do ar. */
    private static int roof(long seed, CityPlan plan, int x, int z, int distance, double wide) {
        double vault = Math.pow((double) distance / EDGE, 3) * 82;
        double height = ROOF + 1 - vault - wide * 5;
        District district = plan.districtAt(x - plan.site().minX(), z - plan.site().minZ());
        boolean tall = distance == 0 && (district == District.CASTLE || district == District.MAGES);
        double spike = Hash.smooth(seed + 7, x, z, 8);
        if (spike > 0.72 && !tall) {
            height -= (spike - 0.72) / 0.28 * 16;
        }
        return tall ? ROOF + 1 - (int) (wide * 2) : Math.max((int) height, LAVA + 4);
    }

    private static boolean hollow(BlockState state) {
        return state.isAir() || !state.getFluidState().isEmpty() || !state.blocksMotion();
    }

    private static void clear(Brush brush, int x, int z, int from, int roof) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int y = from; y < roof; y++) {
            if (!brush.get(x, y, z).isAir()) {
                brush.set(x, y, z, air);
            }
        }
    }

    /** A casca do teto. Em cima da cidade ela é maciça até a pedra-mãe; no lago basta um forro que não deixe lava cair. */
    private static void ceiling(Brush brush, long seed, int x, int z, int roof, boolean solid) {
        int top = solid ? 122 : Math.min(122, roof + 4);
        for (int y = roof; y <= top; y++) {
            if (hollow(brush.get(x, y, z))) {
                brush.set(x, y, z, Blocks.NETHERRACK);
            }
        }
        double grain = Hash.unit(seed + 8, x, z);
        double lights = Hash.smooth(seed + 9, x, z, 6);
        Block face = lights > 0.8 && grain < 0.7 ? Blocks.GLOWSTONE : grain < 0.35 ? Blocks.BASALT : Blocks.BLACKSTONE;
        brush.box(x, roof, z, x, Math.min(roof + 1, 122), z, face);
    }

    /** Ponte sobre o lago e, na rocha, um túnel calçado com muretas e lanternas. */
    private static void road(Brush brush, int x, int z, int side, int along, int deck) {
        int away = Math.abs(side);
        boolean rail = away == BRIDGE_HALF + 1;
        int high = away <= 2 ? 8 : away <= 4 ? 7 : 6;
        boolean open = along <= EDGE;
        if (away == BRIDGE_HALF + 2) {
            // A parede do túnel segura a lava e as cavernas do outro lado.
            for (int y = deck; !open && y <= deck + 6; y++) {
                if (!brush.get(x, y, z).getFluidState().isEmpty()) {
                    brush.set(x, y, z, Blocks.NETHER_BRICKS);
                }
            }
            return;
        }
        for (int y = deck + 1; y <= deck + high; y++) {
            brush.set(x, y, z, Blocks.AIR);
        }
        if (!open && !brush.get(x, deck + high + 1, z).getFluidState().isEmpty()) {
            brush.set(x, deck + high + 1, z, Blocks.NETHER_BRICKS);
        }
        Block floor = away == 0 ? Blocks.GILDED_BLACKSTONE : away == 3 ? Blocks.RED_NETHER_BRICKS : rail ? Blocks.NETHER_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS;
        brush.set(x, deck, z, floor);
        brush.set(x, deck - 1, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
        int step = along % 16;
        if (step <= 2 && !rail) {
            for (int y = deck - 2; y > LAKE_BED && hollow(brush.get(x, y, z)); y--) {
                brush.set(x, y, z, Blocks.BASALT);
            }
        }
        if (rail) {
            brush.set(x, deck + 1, z, Blocks.NETHER_BRICK_WALL);
            if (step == 1) {
                brush.set(x, deck + 2, z, Blocks.NETHER_BRICK_WALL);
                brush.set(x, deck + 3, z, Blocks.LANTERN);
            }
        }
    }
}
