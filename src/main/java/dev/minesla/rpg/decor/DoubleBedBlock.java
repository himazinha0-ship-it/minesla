package dev.minesla.rpg.decor;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Cama de casal: duas pessoas dormem, cada uma do seu lado. {@code FACING} aponta para a cabeceira, como nas camas do jogo. No Nether e no End
 * ela só recusa, sem explodir.
 */
public final class DoubleBedBlock extends DecorBlock {
    public DoubleBedBlock(DecorSpec spec) {
        super(spec);
        registerDefaultState(defaultBlockState().setValue(BedBlock.OCCUPIED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BedBlock.OCCUPIED);
    }

    /** Os pés da cama ficam perto de quem a coloca. */
    @Override
    protected int anchor() {
        return spec.width() + spec.width() / 2;
    }

    @Override
    protected Direction facingFor(BlockPlaceContext context) {
        return context.getHorizontalDirection();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.CONSUME;
        }
        BlockPos head = part(state) < spec.width() ? pos : pos.relative(state.getValue(FACING));
        BlockState there = level.getBlockState(head);
        if (!there.is(this)) {
            return InteractionResult.CONSUME;
        }
        if (!BedBlock.canSetSpawn(level)) {
            player.displayClientMessage(Component.translatable("block.minesla.double_bed.wrong_place"), true);
        } else if (there.getValue(BedBlock.OCCUPIED)) {
            player.displayClientMessage(Component.translatable("block.minecraft.bed.occupied"), true);
        } else {
            player.startSleepInBed(head).ifLeft(problem -> {
                if (problem.getMessage() != null) {
                    player.displayClientMessage(problem.getMessage(), true);
                }
            });
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isBed(BlockState state, BlockGetter level, BlockPos pos, LivingEntity sleeper) {
        return true;
    }

    @Override
    public Optional<ServerPlayer.RespawnPosAngle> getRespawnPosition(BlockState state, EntityType<?> type, LevelReader level, BlockPos pos, float turn) {
        return level instanceof Level world && BedBlock.canSetSpawn(world)
                ? BedBlock.findStandUpPosition(type, level, pos, state.getValue(FACING), turn).map(spot -> ServerPlayer.RespawnPosAngle.of(spot, pos))
                : Optional.empty();
    }
}
