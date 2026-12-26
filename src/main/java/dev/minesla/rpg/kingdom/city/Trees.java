package dev.minesla.rpg.kingdom.city;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Pinheiros da cidade, que não tem árvores geradas pelo jogo. Cada chunk desenha só a parte dele. */
final class Trees {
    interface Placer {
        void set(int dx, int dy, int dz, BlockState state);
    }

    private Trees() {}

    static void pine(ChunkAccess chunk, int x, int y, int z, int height) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        pine((dx, dy, dz, state) -> {
            if (x + dx >> 4 == chunk.getPos().x && z + dz >> 4 == chunk.getPos().z) {
                chunk.setBlockState(cursor.set(x + dx, y + dy, z + dz), state, false);
            }
        }, height);
    }

    static void pine(Placer placer, int height) {
        BlockState leaves = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
        placer.set(0, -1, 0, Blocks.DIRT.defaultBlockState());
        for (int i = 2; i <= height; i++) {
            int reach = i == height ? 0 : i == height - 1 ? 1 : (height - i) % 2 == 0 ? 1 : height > 7 && i < height / 2 ? 3 : 2;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= reach) {
                        placer.set(dx, i, dz, leaves);
                    }
                }
            }
        }
        for (int i = 0; i < height; i++) {
            placer.set(0, i, 0, Blocks.SPRUCE_LOG.defaultBlockState());
        }
        placer.set(0, height, 0, leaves);
        placer.set(0, height + 1, 0, Blocks.SNOW.defaultBlockState());
    }
}
