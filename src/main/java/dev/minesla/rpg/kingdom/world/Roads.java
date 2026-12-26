package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.kingdom.city.Palette;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Estradas de terra batida da capital até cada cidade e até a beira do país, com pontes de madeira sobre a água. */
public final class Roads {
    private static final double HALF_WIDTH = 2.6;
    private static final int SEA = 62;

    private Roads() {}

    static void build(ChunkAccess chunk, KingdomMap map, Country country) {
        List<Site> sites = map.sites(country);
        Palette palette = Palette.of(country);
        // Cada país faz as próprias curvas.
        long seed = map.seed() + country.ordinal() * 1000L;
        ChunkPos pos = chunk.getPos();
        for (int i = 0; i < sites.size(); i++) {
            Site from = sites.getFirst();
            double endX = i == 0 ? country.worldX(Country.NEUTRAL_RADIUS, 0) : sites.get(i).x();
            double endZ = i == 0 ? country.worldZ(Country.NEUTRAL_RADIUS, 0) : sites.get(i).z();
            if (offset(seed + i, from, endX, endZ, pos.getMiddleBlockX(), pos.getMiddleBlockZ()) < 16) {
                for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                    for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                        double distance = offset(seed + i, from, endX, endZ, x, z);
                        if (distance < HALF_WIDTH) {
                            pave(chunk, palette, map.seed(), x, z, distance > HALF_WIDTH - 0.9);
                        }
                    }
                }
            }
        }
    }

    /** Distância de um ponto até a estrada. A linha faz curvas largas, que somem perto das duas pontas. */
    private static double offset(long seed, Site from, double endX, double endZ, double x, double z) {
        double dx = endX - from.x();
        double dz = endZ - from.z();
        double length = Math.hypot(dx, dz);
        double along = ((x - from.x()) * dx + (z - from.z()) * dz) / length;
        if (along < 0 || along > length) {
            return Double.MAX_VALUE;
        }
        double side = ((x - from.x()) * -dz + (z - from.z()) * dx) / length;
        double calm = Math.min(1, Math.min(along, length - along) / 500);
        double bend = ((Hash.smooth(seed + 50, along, 0, 260) - 0.5) * 150 + (Hash.smooth(seed + 60, along, 0, 70) - 0.5) * 30) * calm;
        return Math.abs(side - bend);
    }

    private static void pave(ChunkAccess chunk, Palette palette, long seed, int x, int z, boolean edge) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int y = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15);
        // O chão de verdade fica embaixo de troncos e copas.
        while (y > SEA - 20 && !solid(chunk.getBlockState(cursor.set(x, y, z)))) {
            y--;
        }
        boolean bridge = y < SEA;
        int top = bridge ? SEA + 1 : y;
        for (int clear = 1; clear <= 5; clear++) {
            chunk.setBlockState(cursor.set(x, top + clear, z), Blocks.AIR.defaultBlockState(), false);
        }
        if (bridge) {
            chunk.setBlockState(cursor.set(x, top, z), palette.apply(edge ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_PLANKS).defaultBlockState(), false);
            return;
        }
        double grain = Hash.unit(seed + 70, x, z);
        chunk.setBlockState(cursor.set(x, top, z), palette.apply(edge && grain < 0.5 ? Blocks.COARSE_DIRT : grain < 0.25 ? Blocks.GRAVEL
                : grain < 0.4 ? Blocks.COBBLESTONE : Blocks.PACKED_MUD).defaultBlockState(), false);
    }

    private static boolean solid(BlockState state) {
        return state.blocksMotion() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)
                && !state.is(Blocks.SNOW) && !state.is(Blocks.ICE);
    }
}
