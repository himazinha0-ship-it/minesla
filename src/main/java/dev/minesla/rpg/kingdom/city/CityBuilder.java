package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.kingdom.city.CityPlan.Ground;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Hash;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Constrói o pedaço de cidade que cai em um chunk, depois que o jogo já fez o terreno e os minérios. Só mexe no próprio chunk,
 * então a ordem em que os pedaços são gerados não importa.
 */
public final class CityBuilder {
    private static final int SEA = 62;

    private CityBuilder() {}

    public static void build(ChunkAccess chunk, List<Site> sites) {
        ChunkPos pos = chunk.getPos();
        for (Site site : sites) {
            int distance = site.distance(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
            if (distance > Site.MARGIN + 40) {
                continue;
            }
            CityPlan plan = CityPlan.of(site);
            if (distance > Site.MARGIN + 16) {
                dress(chunk, plan);
                return;
            }
            for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                    column(chunk, plan, x, z);
                }
            }
            for (Lot lot : plan.lotsIn(pos.x, pos.z)) {
                Canvas canvas = new Canvas(chunk, plan, lot);
                if (lot.landmark() != null) {
                    Landmarks.build(canvas, lot);
                } else {
                    Houses.build(canvas, lot);
                }
            }
            if (site.country().isLand()) {
                newsBoard(chunk, plan);
            } else {
                Plazas.build(chunk, plan);
            }
            dress(chunk, plan);
            return;
        }
    }

    /** O quadro de notícias: três painéis entre dois postes, com um telhadinho, virados para o sul. */
    private static void newsBoard(ChunkAccess chunk, CityPlan plan) {
        BlockPos ground = plan.newsBoard();
        Palette palette = Palette.of(plan.site().country());
        for (int side = -2; side <= 2; side++) {
            BlockPos foot = ground.east(side);
            if (foot.getX() >> 4 != chunk.getPos().x || foot.getZ() >> 4 != chunk.getPos().z) {
                continue;
            }
            boolean post = Math.abs(side) == 2;
            Canvas.put(chunk, foot, palette.apply(Blocks.STONE_BRICKS.defaultBlockState()));
            for (int y = 1; y <= 3; y++) {
                Canvas.put(chunk, foot.above(y), post ? palette.apply(Blocks.SPRUCE_LOG.defaultBlockState())
                        : y == 1 ? Blocks.AIR.defaultBlockState() : ModBlocks.NEWS_BOARD.get().defaultBlockState());
            }
            Canvas.put(chunk, foot.above(4), palette.apply(Blocks.SPRUCE_SLAB.defaultBlockState()));
            if (post) {
                Canvas.put(chunk, foot.above(5), palette.apply(Blocks.LANTERN.defaultBlockState()));
            }
        }
    }

    private static void column(ChunkAccess chunk, CityPlan plan, int x, int z) {
        Site site = plan.site();
        int distance = site.distance(x, z);
        // No Nether e no End o chão já veio pronto da caverna ou da ilha, e não há margem para alisar.
        boolean land = site.country().isLand();
        if (distance > (land ? Site.MARGIN : 0)) {
            return;
        }
        int u = x - site.minX();
        int v = z - site.minZ();
        int natural = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
        int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
        double level = site.y() + plan.height(u, v);
        Palette palette = Palette.of(site.country());
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        if (distance > 0) {
            int target = Mth.floor(Hash.lerp(Hash.ease((double) distance / Site.MARGIN), level, natural));
            level(chunk, cursor, x, z, natural, surface, target, palette);
            if (target < SEA && surface > natural) {
                for (int y = target + 1; y <= SEA; y++) {
                    chunk.setBlockState(cursor.set(x, y, z), Blocks.WATER.defaultBlockState(), false);
                }
            }
            return;
        }
        int ground = Mth.floor(level);
        if (land) {
            level(chunk, cursor, x, z, natural, surface, ground, palette);
        }
        Ground kind = plan.ground(u, v);
        BlockState top = switch (kind) {
            case AVENUE -> avenue(plan, u, v);
            case STREET -> mix(site.seed(), u, v, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.GRAVEL);
            case PLAZA -> (u / 3 + v / 3) % 2 == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState();
            case LOT, WALL -> Blocks.STONE_BRICKS.defaultBlockState();
            case YARD -> palette.soil.defaultBlockState();
            case PARK -> Blocks.GRASS_BLOCK.defaultBlockState();
        };
        chunk.setBlockState(cursor.set(x, ground, z), palette.apply(top), false);
        switch (kind) {
            case WALL -> wall(chunk, cursor, x, z, u, v, ground, plan);
            case AVENUE, STREET, PLAZA -> {
                if (level - ground >= 0.5) {
                    Block slab = kind == Ground.STREET ? Blocks.COBBLESTONE_SLAB : Blocks.STONE_BRICK_SLAB;
                    chunk.setBlockState(cursor.set(x, ground + 1, z), palette.apply(slab.defaultBlockState()), false);
                } else {
                    lamp(chunk, cursor, plan, kind, x, z, u, v, ground);
                }
            }
            case PARK -> park(chunk, cursor, plan, x, z, u, v, ground);
            default -> { }
        }
    }

    /** Corta ou aterra a coluna até {@code target} e deixa por cima terra e grama. */
    private static void level(ChunkAccess chunk, BlockPos.MutableBlockPos cursor, int x, int z, int natural, int surface, int target,
            Palette palette) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int y = target + 1; y <= Math.max(surface, natural) + 1; y++) {
            chunk.setBlockState(cursor.set(x, y, z), air, false);
        }
        // Cavernas rasas embaixo das ruas também são fechadas.
        for (int y = Math.min(natural, target - 6); y <= target; y++) {
            BlockState here = chunk.getBlockState(cursor.set(x, y, z));
            if (y > target - 4 || here.isAir() || !here.getFluidState().isEmpty() || !here.blocksMotion()) {
                chunk.setBlockState(cursor, (y == target ? palette.soil : y > target - 4 ? palette.under : Blocks.STONE).defaultBlockState(), false);
            }
        }
    }

    private static BlockState avenue(CityPlan plan, int u, int v) {
        boolean edge = plan.ground(u - 2, v) != Ground.AVENUE || plan.ground(u + 2, v) != Ground.AVENUE
                || plan.ground(u, v - 2) != Ground.AVENUE || plan.ground(u, v + 2) != Ground.AVENUE;
        return edge ? Blocks.STONE_BRICKS.defaultBlockState()
                : mix(plan.site().seed(), u, v, Blocks.POLISHED_ANDESITE, Blocks.POLISHED_ANDESITE, Blocks.COBBLESTONE, Blocks.STONE_BRICKS);
    }

    private static BlockState mix(long seed, int u, int v, Block... options) {
        return options[(int) (Hash.unit(seed, u, v) * options.length)].defaultBlockState();
    }

    private static void wall(ChunkAccess chunk, BlockPos.MutableBlockPos cursor, int x, int z, int u, int v, int ground, CityPlan plan) {
        int edge = Math.min(Math.min(u, v), Math.min(plan.size() - 1 - u, plan.size() - 1 - v));
        Palette palette = Palette.of(plan.site().country());
        if (edge < CityPlan.WALL_OUTER || edge > CityPlan.WALL_INNER) {
            chunk.setBlockState(cursor.set(x, ground, z), palette.soil.defaultBlockState(), false);
            return;
        }
        int high = 12;
        boolean face = edge == CityPlan.WALL_OUTER || edge == CityPlan.WALL_INNER;
        for (int y = 1; y <= high; y++) {
            Block block = !face ? Blocks.COBBLESTONE : y < 4 ? Blocks.STONE_BRICKS : y == high ? Blocks.POLISHED_ANDESITE : Blocks.POLISHED_DIORITE;
            chunk.setBlockState(cursor.set(x, ground + y, z), palette.apply(block.defaultBlockState()), false);
        }
        if (face && (u + v) % 3 != 2) {
            chunk.setBlockState(cursor.set(x, ground + high + 1, z), palette.apply(Blocks.POLISHED_DIORITE.defaultBlockState()), false);
            if (edge == CityPlan.WALL_INNER && (u + v) % 18 == 0) {
                chunk.setBlockState(cursor.set(x, ground + high + 2, z), palette.apply(Blocks.LANTERN.defaultBlockState()), false);
            }
        }
    }

    /** Postes na beira das ruas. */
    private static void lamp(ChunkAccess chunk, BlockPos.MutableBlockPos cursor, CityPlan plan, Ground kind, int x, int z, int u, int v, int ground) {
        boolean sideU = plan.ground(u - 1, v) != kind || plan.ground(u + 1, v) != kind;
        boolean sideV = plan.ground(u, v - 1) != kind || plan.ground(u, v + 1) != kind;
        if (sideU == sideV || plan.ground(u - 1, v) == Ground.LOT && plan.ground(u + 1, v) == Ground.LOT) {
            return;
        }
        int along = sideU ? v : u;
        int spacing = kind == Ground.STREET ? 17 : 13;
        int offset = (sideU ? u : v) * 5;
        if (Math.floorMod(along + offset, spacing) != 0) {
            return;
        }
        Palette palette = Palette.of(plan.site().country());
        Canvas.put(chunk, cursor.set(x, ground + 1, z), palette.apply(Blocks.STONE_BRICK_WALL.defaultBlockState()));
        Canvas.put(chunk, cursor.set(x, ground + 2, z), palette.apply(Blocks.SPRUCE_FENCE.defaultBlockState()));
        Canvas.put(chunk, cursor.set(x, ground + 3, z), palette.apply(Blocks.SPRUCE_FENCE.defaultBlockState()));
        Canvas.put(chunk, cursor.set(x, ground + 4, z), palette.apply(Blocks.LANTERN.defaultBlockState()));
    }

    private static void park(ChunkAccess chunk, BlockPos.MutableBlockPos cursor, CityPlan plan, int x, int z, int u, int v, int ground) {
        if (plan.districtAt(u, v) != District.FARMS) {
            return;
        }
        boolean border = plan.ground(u - 1, v) != Ground.PARK || plan.ground(u + 1, v) != Ground.PARK
                || plan.ground(u, v - 1) != Ground.PARK || plan.ground(u, v + 1) != Ground.PARK;
        if (border || u % 9 == 4) {
            chunk.setBlockState(cursor.set(x, ground, z), Palette.of(plan.site().country())
                    .apply(border ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH).defaultBlockState(), false);
        } else {
            Country country = plan.site().country();
            chunk.setBlockState(cursor.set(x, ground, z), Landmarks.soil(country), false);
            chunk.setBlockState(cursor.set(x, ground + 1, z), Landmarks.crop(country, u, v), false);
        }
    }

    /** Árvores nos parques e, em Nevária, neve no que não é rua. */
    private static void dress(ChunkAccess chunk, CityPlan plan) {
        Site site = plan.site();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        ChunkPos pos = chunk.getPos();
        for (int cellX = (pos.getMinBlockX() - 4) / 8 - 1; cellX <= (pos.getMaxBlockX() + 4) / 8 + 1; cellX++) {
            for (int cellZ = (pos.getMinBlockZ() - 4) / 8 - 1; cellZ <= (pos.getMaxBlockZ() + 4) / 8 + 1; cellZ++) {
                int x = cellX * 8 + (int) (Hash.unit(site.seed() + 1, cellX, cellZ) * 7);
                int z = cellZ * 8 + (int) (Hash.unit(site.seed() + 2, cellX, cellZ) * 7);
                int u = x - site.minX();
                int v = z - site.minZ();
                if (plan.ground(u, v) == Ground.PARK && plan.districtAt(u, v) != District.FARMS && plan.districtAt(u, v) != District.GARDENS
                        && plan.ground(u - 2, v) == Ground.PARK && plan.ground(u + 2, v) == Ground.PARK
                        && plan.ground(u, v - 2) == Ground.PARK && plan.ground(u, v + 2) == Ground.PARK
                        && Hash.unit(site.seed() + 3, cellX, cellZ) < 0.6) {
                    Trees.plant(chunk, x, site.y() + plan.streetY(u, v) + 1, z, Palette.of(site.country()).tree, 7 + (int) (Hash.unit(site.seed() + 4, cellX, cellZ) * 5));
                }
            }
        }
        if (site.country() != Country.NEVARIA) {
            return;
        }
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                int distance = site.distance(x, z);
                Ground kind = plan.ground(x - site.minX(), z - site.minZ());
                if (distance > Site.MARGIN || distance == 0 && (kind == Ground.STREET || kind == Ground.AVENUE || kind == Ground.PLAZA)) {
                    continue;
                }
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                BlockState below = chunk.getBlockState(cursor.set(x, top, z));
                if (below.is(Blocks.GRASS_BLOCK)) {
                    chunk.setBlockState(cursor, below.setValue(BlockStateProperties.SNOWY, true), false);
                }
                if (below.isSolidRender(EmptyBlockGetter.INSTANCE, cursor) && !below.is(Blocks.ICE)) {
                    chunk.setBlockState(cursor.set(x, top + 1, z), Blocks.SNOW.defaultBlockState(), false);
                }
            }
        }
    }
}
