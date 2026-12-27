package dev.minesla.rpg.kingdom.city;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Árvores desenhadas à mão, para as cidades e para os lugares em que as do jogo não nascem. Cada chunk desenha só a parte dele. */
public final class Trees {
    public interface Placer {
        void set(int dx, int dy, int dz, BlockState state);
    }

    private Trees() {}

    /** Põe a árvore no mundo, cortada na beira do chunk. */
    static void plant(ChunkAccess chunk, int x, int y, int z, Palette.Tree kind, int height) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        grow((dx, dy, dz, state) -> {
            if (x + dx >> 4 == chunk.getPos().x && z + dz >> 4 == chunk.getPos().z) {
                chunk.setBlockState(cursor.set(x + dx, y + dy, z + dz), state, false);
            }
        }, kind, height);
    }

    static void grow(Placer placer, Palette.Tree kind, int height) {
        switch (kind) {
            case PINE -> pine(placer, height);
            case POPLAR -> poplar(placer, height);
            case PALM -> palm(placer, height);
            case WILLOW -> willow(placer, height);
            case EMBER -> ember(placer, height);
            case CRYSTAL -> crystal(placer, height);
        }
    }

    private static BlockState leaves(Block block) {
        return block.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
    }

    private static void trunk(Placer placer, Block log, int height) {
        for (int i = 0; i < height; i++) {
            placer.set(0, i, 0, log.defaultBlockState());
        }
    }

    private static void pine(Placer placer, int height) {
        BlockState leaves = leaves(Blocks.SPRUCE_LEAVES);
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
        trunk(placer, Blocks.SPRUCE_LOG, height);
        placer.set(0, height, 0, leaves);
        placer.set(0, height + 1, 0, Blocks.SNOW.defaultBlockState());
    }

    /** Copa alta e estreita. */
    private static void poplar(Placer placer, int height) {
        BlockState leaves = leaves(Blocks.BIRCH_LEAVES);
        placer.set(0, -1, 0, Blocks.DIRT.defaultBlockState());
        for (int i = 2; i <= height + 1; i++) {
            boolean wide = i > 3 && i < height - 1;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (i <= height && (wide || dx == 0 || dz == 0) || dx == 0 && dz == 0) {
                        placer.set(dx, i, dz, leaves);
                    }
                }
            }
            if (wide && i % 3 == 0) {
                placer.set(2, i, 0, leaves);
                placer.set(-2, i, 0, leaves);
                placer.set(0, i, 2, leaves);
                placer.set(0, i, -2, leaves);
            }
        }
        trunk(placer, Blocks.BIRCH_LOG, height);
    }

    /** Tronco nu e oito folhas compridas que caem para os lados. */
    public static void palm(Placer placer, int height) {
        BlockState leaves = leaves(Blocks.JUNGLE_LEAVES);
        trunk(placer, Blocks.JUNGLE_LOG, height);
        placer.set(0, height, 0, leaves);
        placer.set(0, height + 1, 0, leaves);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int sx = side.getStepX();
            int sz = side.getStepZ();
            placer.set(sx, height, sz, leaves);
            placer.set(sx * 2, height, sz * 2, leaves);
            placer.set(sx * 3, height, sz * 3, leaves);
            placer.set(sx * 4, height - 1, sz * 4, leaves);
            Direction next = side.getClockWise();
            int dx = sx + next.getStepX();
            int dz = sz + next.getStepZ();
            placer.set(dx, height, dz, leaves);
            placer.set(dx * 2, height, dz * 2, leaves);
            placer.set(dx * 3, height - 1, dz * 3, leaves);
        }
        placer.set(1, height - 1, 0, Blocks.COCOA.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
                .setValue(BlockStateProperties.AGE_2, 2));
    }

    /** Cogumelo alto do Nether, com a copa em brasa. */
    private static void ember(Placer placer, int height) {
        placer.set(0, -1, 0, Blocks.NETHERRACK.defaultBlockState());
        int cap = Math.max(4, height - 1);
        for (int i = 0; i < 4; i++) {
            double reach = i == 0 ? 3.2 : i == 1 ? 2.9 : i == 2 ? 2.1 : 1;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double distance = Math.hypot(dx, dz);
                    if (distance <= reach && (i > 0 || distance > 2)) {
                        placer.set(dx, cap - 1 + i, dz, (dx * 5 + dz * 3 + i * 7 & 7) == 0 ? Blocks.SHROOMLIGHT.defaultBlockState()
                                : Blocks.NETHER_WART_BLOCK.defaultBlockState());
                    }
                }
            }
        }
        trunk(placer, Blocks.CRIMSON_STEM, cap + 1);
    }

    /** Tronco claro com uma copa de vidro e flores, e cristais nas pontas. */
    private static void crystal(Placer placer, int height) {
        BlockState leaves = leaves(Blocks.CHERRY_LEAVES);
        placer.set(0, -1, 0, Blocks.END_STONE.defaultBlockState());
        for (int i = 3; i <= height + 2; i++) {
            double reach = 2.7 * Math.sin(Math.PI * (i - 2.0) / (height + 1));
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.hypot(dx, dz) <= reach) {
                        int pick = Math.floorMod(dx * 7 + dz * 5 + i * 3, 5);
                        placer.set(dx, i, dz, pick == 0 ? Blocks.AMETHYST_BLOCK.defaultBlockState() : pick < 3
                                ? Blocks.MAGENTA_STAINED_GLASS.defaultBlockState() : leaves);
                    }
                }
            }
        }
        trunk(placer, Blocks.STRIPPED_BIRCH_LOG, height);
        placer.set(0, height + 3, 0, Blocks.AMETHYST_CLUSTER.defaultBlockState());
    }

    /** Copa larga e baixa, com ramos que descem quase até o chão. */
    public static void willow(Placer placer, int height) {
        BlockState leaves = leaves(Blocks.OAK_LEAVES);
        int crown = Math.max(4, height - 2);
        placer.set(0, -1, 0, Blocks.DIRT.defaultBlockState());
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double distance = Math.hypot(dx, dz);
                if (distance <= 4.3) {
                    placer.set(dx, crown, dz, leaves);
                }
                if (distance <= 3.2) {
                    placer.set(dx, crown + 1, dz, leaves);
                }
                if (distance <= 1.8) {
                    placer.set(dx, crown + 2, dz, leaves);
                }
                if (distance > 3.2 && distance <= 4.3 && (dx * 3 + dz * 5 & 3) != 0) {
                    int hang = 1 + (dx * 7 + dz * 11 & 1) + (crown > 5 ? 1 : 0);
                    for (int i = 1; i <= hang; i++) {
                        placer.set(dx, crown - i, dz, leaves);
                    }
                }
            }
        }
        trunk(placer, Blocks.DARK_OAK_LOG, crown + 1);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int i = 1; i <= 2; i++) {
                placer.set(side.getStepX() * i, crown, side.getStepZ() * i,
                        Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, side.getAxis()));
            }
        }
    }
}
