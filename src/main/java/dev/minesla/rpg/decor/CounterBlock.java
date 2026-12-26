package dev.minesla.rpg.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Balcão que faz canto sozinho, com a mesma regra das escadas do jogo. */
public final class CounterBlock extends DecorBlock {
    public static final EnumProperty<StairsShape> SHAPE = BlockStateProperties.STAIRS_SHAPE;

    public CounterBlock(DecorSpec spec) {
        super(spec);
        registerDefaultState(defaultBlockState().setValue(SHAPE, StairsShape.STRAIGHT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SHAPE);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(SHAPE, shape(state, context.getLevel(), context.getClickedPos()));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        return side.getAxis().isHorizontal() ? state.setValue(SHAPE, shape(state, level, pos)) : state;
    }

    private StairsShape shape(BlockState state, BlockGetter level, BlockPos pos) {
        Direction front = state.getValue(FACING);
        BlockState behind = level.getBlockState(pos.relative(front.getOpposite()));
        if (behind.is(this) && behind.getValue(FACING).getAxis() != front.getAxis() && isFree(state, level, pos, behind.getValue(FACING))) {
            return behind.getValue(FACING) == front.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
        }
        BlockState ahead = level.getBlockState(pos.relative(front));
        if (ahead.is(this) && ahead.getValue(FACING).getAxis() != front.getAxis() && isFree(state, level, pos, ahead.getValue(FACING).getOpposite())) {
            return ahead.getValue(FACING) == front.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
        }
        return StairsShape.STRAIGHT;
    }

    /** Falso quando o balcão continua reto para esse lado. */
    private boolean isFree(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        BlockState next = level.getBlockState(pos.relative(side));
        return !next.is(this) || next.getValue(FACING) != state.getValue(FACING);
    }

    /** A portinhola: o tampo levanta e deixa passar. */
    public static final class Gate extends DecorBlock {
        public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

        private final VoxelShape[] open = new VoxelShape[4];

        public Gate(DecorSpec spec) {
            super(spec);
            registerDefaultState(defaultBlockState().setValue(OPEN, false));
            for (int side = 0; side < 4; side++) {
                open[side] = DecorSpec.shape(spec.data().getAsJsonArray("open"), Direction.from2DDataValue(side));
            }
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(OPEN);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(OPEN) ? open[state.getValue(FACING).get2DDataValue()] : super.getShape(state, level, pos, context);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            level.setBlock(pos, state.cycle(OPEN), UPDATE_ALL);
            SoundType sound = state.getSoundType(level, pos, player);
            level.playSound(player, pos, sound.getPlaceSound(), SoundSource.BLOCKS, 0.7F, state.getValue(OPEN) ? 0.9F : 1.2F);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
