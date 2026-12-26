package dev.minesla.rpg.decor;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Cortina: abre e fecha inteira, com todas as vizinhas do mesmo pano. O varão só aparece no alto. */
public final class CurtainBlock extends DecorBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    private static final int LARGEST = 64;

    public CurtainBlock(DecorSpec spec) {
        super(spec, properties(spec).noCollission());
        registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(TOP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN, TOP);
    }

    private boolean isSameCloth(BlockState state, BlockState other) {
        return other.is(this) && other.getValue(FACING) == state.getValue(FACING);
    }

    /** Colada em outra cortina, fica virada como ela. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) {
            return null;
        }
        for (Direction side : Direction.values()) {
            BlockState other = context.getLevel().getBlockState(context.getClickedPos().relative(side));
            if (other.is(this)) {
                state = state.setValue(FACING, other.getValue(FACING)).setValue(OPEN, other.getValue(OPEN));
            }
        }
        return state.setValue(TOP, !isSameCloth(state, context.getLevel().getBlockState(context.getClickedPos().above())));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        return side == Direction.UP ? state.setValue(TOP, !isSameCloth(state, neighbor)) : state;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            boolean open = !state.getValue(OPEN);
            Set<BlockPos> seen = new HashSet<>(Set.of(pos));
            Deque<BlockPos> left = new ArrayDeque<>(seen);
            Direction along = state.getValue(FACING).getClockWise();
            while (!left.isEmpty()) {
                BlockPos at = left.poll();
                level.setBlock(at, level.getBlockState(at).setValue(OPEN, open), UPDATE_CLIENTS);
                for (Direction side : new Direction[] {Direction.UP, Direction.DOWN, along, along.getOpposite()}) {
                    BlockPos next = at.relative(side);
                    if (seen.size() < LARGEST && isSameCloth(state, level.getBlockState(next)) && seen.add(next)) {
                        left.add(next);
                    }
                }
            }
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, open ? 1.3F : 0.9F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
