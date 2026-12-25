package dev.minesla.rpg.dungeon;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Portão de uma sala trancada. De fora, usá-lo leva o jogador para dentro. */
public final class GateBlock extends TransparentBlock {
    private static final MapCodec<GateBlock> CODEC = simpleCodec(GateBlock::new);

    public GateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<GateBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            for (SealBlockEntity seal : Arenas.lockedAround(level, pos)) {
                if (seal.letIn(server)) {
                    break;
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
