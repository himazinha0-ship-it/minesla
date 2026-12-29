package dev.minesla.rpg.kingdom.world;

import dev.minesla.rpg.decor.DecorBlock;
import dev.minesla.rpg.decor.JoinBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Desenha em coordenadas do mundo, mas só dentro do chunk que está sendo gerado. */
public final class Brush {
    final ChunkAccess chunk;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    public Brush(ChunkAccess chunk) {
        this.chunk = chunk;
    }

    public static void put(ChunkAccess chunk, BlockPos pos, BlockState state) {
        chunk.setBlockState(pos, state, false);
        // Estantes, pratos, barris e fornalhas das cidades só ganham a entidade deles quando alguém os abre.
        if (state.hasBlockEntity() && !(state.getBlock() instanceof DecorBlock || state.getBlock() instanceof BarrelBlock
                || state.getBlock() instanceof AbstractFurnaceBlock)) {
            // O jogo cria a entidade do bloco quando o chunk fica pronto, como faz com as estruturas dele.
            CompoundTag tag = new CompoundTag();
            tag.putInt("x", pos.getX());
            tag.putInt("y", pos.getY());
            tag.putInt("z", pos.getZ());
            tag.putString("id", "DUMMY");
            chunk.setBlockEntityNbt(tag);
        } else {
            // O que estava aqui antes (um baú que virou enfeite, por exemplo) pode ter deixado o pedido de entidade, que o jogo não limpa.
            chunk.removeBlockEntity(pos);
        }
        // Cercas, vidros e muros só descobrem os vizinhos quando o chunk fica pronto.
        if (isJoined(state)) {
            chunk.markPosForPostprocessing(pos.immutable());
        }
    }

    /** Se a forma do bloco depende dos vizinhos. */
    public static boolean isJoined(BlockState state) {
        return state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof WallBlock || state.getBlock() instanceof JoinBlock;
    }

    boolean holds(int x, int z) {
        return x >> 4 == chunk.getPos().x && z >> 4 == chunk.getPos().z;
    }

    /** Se algum ponto do retângulo cai neste chunk. */
    boolean touches(int x0, int z0, int x1, int z1) {
        return x1 >= chunk.getPos().getMinBlockX() && x0 <= chunk.getPos().getMaxBlockX()
                && z1 >= chunk.getPos().getMinBlockZ() && z0 <= chunk.getPos().getMaxBlockZ();
    }

    BlockState get(int x, int y, int z) {
        return chunk.getBlockState(cursor.set(x, y, z));
    }

    public void set(int x, int y, int z, BlockState state) {
        if (holds(x, z)) {
            put(chunk, cursor.set(x, y, z), state);
        }
    }

    public void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    public void box(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        box(x0, y0, z0, x1, y1, z1, block.defaultBlockState());
    }

    public void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int x = Math.max(x0, chunk.getPos().getMinBlockX()); x <= Math.min(x1, chunk.getPos().getMaxBlockX()); x++) {
            for (int z = Math.max(z0, chunk.getPos().getMinBlockZ()); z <= Math.min(z1, chunk.getPos().getMaxBlockZ()); z++) {
                for (int y = y0; y <= y1; y++) {
                    put(chunk, cursor.set(x, y, z), state);
                }
            }
        }
    }

    /** Um disco, ou um anel quando {@code inner} passa de zero. */
    public void disc(int cx, int y, int cz, double radius, double inner, Block block) {
        int reach = (int) Math.ceil(radius);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double distance = Math.hypot(dx, dz);
                if (distance <= radius && distance >= inner) {
                    set(cx + dx, y, cz + dz, block);
                }
            }
        }
    }
}
