package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.kingdom.city.Palette;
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
    /** Buraco mais fundo que isto ganha ponte em vez de aterro. */
    private static final int FILL = 4;

    private Roads() {}

    static void build(ChunkAccess chunk, KingdomMap map, Country country) {
        for (Road road : map.roads(country)) {
            build(chunk, map, Palette.of(country), road);
        }
    }

    /** As duas estradas que saem de um posto de fronteira. Atravessam a faixa neutra, então não dependem do país daquele chunk. */
    static void buildToPosts(ChunkAccess chunk, KingdomMap map) {
        for (Outpost post : map.outposts()) {
            for (Country country : post.countries()) {
                build(chunk, map, Palette.of(country), map.road(post, country));
            }
        }
    }

    private static void build(ChunkAccess chunk, KingdomMap map, Palette palette, Road road) {
        ChunkPos pos = chunk.getPos();
        if (road.offset(pos.getMiddleBlockX(), pos.getMiddleBlockZ()) >= 16) {
            return;
        }
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                double distance = road.offset(x, z);
                if (distance < HALF_WIDTH) {
                    boolean edge = distance > HALF_WIDTH - 0.9;
                    if (road.grade() == null) {
                        pave(chunk, palette, map.seed(), x, z, edge);
                    } else {
                        grade(chunk, palette, map.seed(), x, z, road.grade(x, z), edge);
                    }
                }
            }
        }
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

    /** Uma estrada nivelada: corta o morro, aterra o buraco raso e, sobre água ou vale, vira ponte com pilares. */
    private static void grade(ChunkAccess chunk, Palette palette, long seed, int x, int z, int top, boolean edge) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
        int ground = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15);
        while (ground > SEA - 30 && !solid(chunk.getBlockState(cursor.set(x, ground, z)))) {
            ground--;
        }
        // Onde o terreno já é quase aquele, a estrada segue o chão.
        int bed = Math.abs(ground - top) <= 1 && ground >= SEA ? ground : top;
        for (int y = bed + 1; y <= Math.max(surface, bed + 5); y++) {
            chunk.setBlockState(cursor.set(x, y, z), Blocks.AIR.defaultBlockState(), false);
        }
        if (bed - ground > FILL || ground < SEA - 1) {
            chunk.setBlockState(cursor.set(x, bed, z), palette.apply(edge ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_PLANKS).defaultBlockState(), false);
            if (edge && Math.floorMod(x + z, 9) == 0) {
                for (int y = ground + 1; y < bed; y++) {
                    chunk.setBlockState(cursor.set(x, y, z), palette.apply(Blocks.SPRUCE_LOG).defaultBlockState(), false);
                }
            }
            return;
        }
        for (int y = ground + 1; y < bed; y++) {
            chunk.setBlockState(cursor.set(x, y, z), Blocks.DIRT.defaultBlockState(), false);
        }
        double grain = Hash.unit(seed + 70, x, z);
        chunk.setBlockState(cursor.set(x, bed, z), palette.apply(edge && grain < 0.5 ? Blocks.COARSE_DIRT : grain < 0.25 ? Blocks.GRAVEL
                : grain < 0.4 ? Blocks.COBBLESTONE : Blocks.PACKED_MUD).defaultBlockState(), false);
    }

    private static boolean solid(BlockState state) {
        return state.blocksMotion() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)
                && !state.is(Blocks.SNOW) && !state.is(Blocks.ICE);
    }
}
