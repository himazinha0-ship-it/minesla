package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.kingdom.world.Brush;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Isles;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/** O que só as praças de Cindária e Estelária têm: os portais do mundo normal, os ossos do dragão e os portais de estrelas. */
public final class Plazas {
    /** Distância do meio da praça até cada portal de Cindária. */
    private static final int NETHER_GATE = 38;
    private static final int NETHER_GATE_Z = 6;
    /** Distância do meio da Praça dos Portais até cada um dos quatro. */
    public static final int STAR_GATE = 18;

    private Plazas() {}

    static void build(ChunkAccess chunk, CityPlan plan) {
        Site site = plan.site();
        ChunkPos pos = chunk.getPos();
        if (site.center().distManhattan(new BlockPos(pos.getMiddleBlockX(), site.y(), pos.getMiddleBlockZ())) > 140) {
            return;
        }
        Brush brush = new Brush(chunk);
        if (site.country() == Country.CINDARIA) {
            netherGate(brush, plan, -1);
            netherGate(brush, plan, 1);
        } else {
            dragon(brush, plan);
        }
    }

    private static int floor(CityPlan plan, int x, int z) {
        return plan.site().y() + plan.streetY(x - plan.site().minX(), z - plan.site().minZ());
    }

    /** Um portal do Nether de 7 por 9, já aceso, virado para o meio da praça. */
    private static void netherGate(Brush brush, CityPlan plan, int side) {
        int x = plan.site().x() + side * NETHER_GATE;
        int z = plan.site().z() + NETHER_GATE_Z;
        int y = floor(plan, x, z);
        brush.box(x - 3, y - 2, z - 8, x + 3, y, z + 8, Blocks.POLISHED_BLACKSTONE_BRICKS);
        brush.box(x - 3, y + 1, z - 8, x + 3, y + 11, z + 8, Blocks.AIR);
        brush.box(x - 1, y, z - 5, x + 1, y, z + 5, Blocks.GILDED_BLACKSTONE);
        for (int dz = -4; dz <= 4; dz++) {
            for (int dy = 0; dy <= 10; dy++) {
                boolean frame = Math.abs(dz) == 4 || dy == 0 || dy == 10;
                BlockState state = frame ? ((dz + dy) % 4 == 0 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState()
                        : Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, Direction.Axis.Z);
                brush.set(x, y + dy, z + dz, state);
            }
        }
        for (int dz : new int[] {-6, 6}) {
            brush.box(x, y + 1, z + dz, x, y + 7, z + dz, Blocks.POLISHED_BLACKSTONE);
            brush.set(x, y + 8, z + dz, Blocks.SHROOMLIGHT);
            brush.set(x, y + 9, z + dz, Blocks.POLISHED_BLACKSTONE_SLAB);
        }
    }

    /** Onde aparece quem chega do mundo normal: na frente do portal do oeste, olhando para a praça. */
    public static BlockPos netherArrival(Site site) {
        int x = site.x() - NETHER_GATE + 3;
        int z = site.z() + NETHER_GATE_Z;
        return new BlockPos(x, floor(CityPlan.of(site), x - 3, z) + 1, z);
    }

    /** O esqueleto do dragão atravessa a praça de oeste a leste, por cima de quem passa, entre a guilda e o banco. */
    private static void dragon(Brush brush, CityPlan plan) {
        int cx = plan.site().x();
        int cz = plan.site().z() + 7;
        int y = floor(plan, cx, cz);
        BlockState spine = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState();
        for (int dx = -30; dx <= 46; dx++) {
            int high = y + spine(dx);
            int sway = (int) Math.round(Math.sin(dx / 12.0) * 2);
            brush.box(cx + dx, high, cz + sway - (Math.abs(dx) < 24 ? 1 : 0), cx + dx, high + (dx < 34 ? 1 : 0), cz + sway + (Math.abs(dx) < 24 ? 1 : 0), spine);
            if (dx % 4 == 0 && dx < 40) {
                brush.box(cx + dx, high + 2, cz + sway, cx + dx, high + 3, cz + sway, bone);
            }
        }
        for (int dx : new int[] {-16, -9, -2, 5, 12, 19}) {
            int sway = (int) Math.round(Math.sin(dx / 12.0) * 2);
            double high = spine(dx);
            double reach = 13 - Math.abs(dx - 1) * 0.12;
            for (int i = 0; i <= 60; i++) {
                double angle = Math.PI * i / 60;
                int z = cz + (int) Math.round(Math.cos(angle) * reach) + (i > 20 && i < 40 ? sway : 0);
                int rise = (int) Math.round(Math.pow(Math.sin(angle), 0.6) * high);
                brush.box(cx + dx, y + Math.max(rise - 1, 0), z, cx + dx, y + rise, z, bone);
            }
        }
        skull(brush, cx - 38, y, cz);
        // As asas caídas, só a armação.
        for (int side : new int[] {-1, 1}) {
            for (int i = 0; i < 16; i++) {
                int z = cz + side * (6 + i);
                if (Math.abs(z - cz) < 15) {
                    brush.box(cx - 6 - i, y + spine(-6) + i / 2, z, cx - 5 - i, y + spine(-6) + i / 2, z, bone);
                }
            }
        }
    }

    /** Altura da espinha: arqueada no peito e descendo até o chão na ponta do rabo e no pescoço. */
    private static int spine(int dx) {
        double t = dx < 0 ? (dx + 2) / 34.0 : (dx - 2) / 45.0;
        return (int) Math.round(19 - Math.abs(t) * Math.abs(t) * 17);
    }

    private static void skull(Brush brush, int x, int y, int z) {
        Block bone = Blocks.BONE_BLOCK;
        brush.box(x - 2, y + 1, z - 5, x + 7, y + 9, z + 5, bone);
        brush.box(x - 1, y + 2, z - 4, x + 6, y + 8, z + 4, Blocks.AIR);
        brush.box(x - 9, y + 4, z - 3, x - 2, y + 6, z + 3, bone);
        brush.box(x - 9, y + 1, z - 3, x - 2, y + 1, z + 3, bone);
        for (int side : new int[] {-1, 1}) {
            // Olhos acesos, dentes, narinas e chifres.
            brush.box(x - 2, y + 6, z + side * 3, x - 2, y + 7, z + side * 4, Blocks.PEARLESCENT_FROGLIGHT);
            for (int tooth = 0; tooth < 4; tooth++) {
                brush.set(x - 8 + tooth * 2, y + 3, z + side * 3, Blocks.QUARTZ_BRICKS);
                brush.set(x - 7 + tooth * 2, y + 2, z + side * 3, Blocks.QUARTZ_BRICKS);
            }
            brush.set(x - 9, y + 6, z + side * 2, Blocks.BLACK_CONCRETE);
            for (int i = 0; i < 6; i++) {
                brush.box(x + 6 + i, y + 9 + i / 2, z + side * 4, x + 7 + i, y + 10 + i / 2, z + side * 4, bone);
            }
        }
        // Passagem por dentro da cabeça.
        brush.box(x + 7, y + 1, z - 1, x + 7, y + 4, z + 1, Blocks.AIR);
        brush.box(x - 2, y + 2, z - 1, x - 2, y + 3, z + 1, Blocks.AIR);
    }

    /** A Praça dos Portais: um portal de estrelas para cada lado e um globo do céu no meio. */
    static void starGates(Canvas c) {
        int m = c.w / 2;
        c.box(0, -3, 0, c.w - 1, 0, c.d - 1, Blocks.STONE_BRICKS);
        for (double radius : new double[] {26, 14, 6}) {
            c.cylinder(m, m, radius, 0, 0, Blocks.POLISHED_ANDESITE, false);
        }
        c.box(m - 1, 0, 2, m + 1, 0, c.d - 3, Blocks.DARK_PRISMARINE);
        c.box(2, 0, m - 1, c.w - 3, 0, m + 1, Blocks.DARK_PRISMARINE);
        c.cylinder(m, m, 3.4, 1, 1, Blocks.POLISHED_DIORITE, true);
        c.box(m, 2, m, m, 4, m, Blocks.QUARTZ_PILLAR);
        for (int a = -3; a <= 3; a++) {
            for (int y = -3; y <= 3; y++) {
                for (int b = -3; b <= 3; b++) {
                    double away = Math.sqrt(a * a + y * y + b * b);
                    if (away <= 3.2 && away > 2.2) {
                        c.raw(m + a, 8 + y, m + b, (a == 0 || b == 0 || y == 0 ? Blocks.AMETHYST_BLOCK : Blocks.PURPLE_STAINED_GLASS).defaultBlockState());
                    }
                }
            }
        }
        c.raw(m, 8, m, Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
        for (int side : new int[] {-1, 1}) {
            starGate(c, m, m + side * STAR_GATE, true);
            starGate(c, m + side * STAR_GATE, m, false);
            for (int other : new int[] {-1, 1}) {
                Houses.tree(c, m + side * 19, 1, m + other * 19, 9);
                Landmarks.lamp(c, m + side * 10, 1, m + other * 10);
                c.cylinder(m + side * 23, m + other * 23, 2.2, 1, 1, Blocks.POLISHED_DIORITE, false);
            }
        }
    }

    /** O mesmo anel de {@link Isles#gate}, em coordenadas do prédio. */
    private static void starGate(Canvas c, int a, int b, boolean wideA) {
        for (int s = -3; s <= 3; s++) {
            for (int y = 0; y <= 6; y++) {
                double away = Math.hypot(s, y - 3);
                if (away <= 3.7) {
                    c.raw(wideA ? a + s : a, 1 + y, wideA ? b : b + s, away <= 2.4
                            ? ModBlocks.STAR_GATE.get().facing(wideA ? Direction.Axis.X : Direction.Axis.Z)
                            : ((s + y & 1) == 0 ? Blocks.CRYING_OBSIDIAN : Blocks.QUARTZ_BRICKS).defaultBlockState());
                }
            }
        }
        c.raw(a, 8, b, Blocks.END_ROD.defaultBlockState());
    }
}
