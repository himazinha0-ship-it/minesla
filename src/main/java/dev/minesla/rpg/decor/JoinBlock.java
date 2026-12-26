package dev.minesla.rpg.decor;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Mesas, tapetes e tanques, que se juntam com os vizinhos: a beirada só aparece onde não há outro, e o pé, só nos cantos. */
public final class JoinBlock extends Block {
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private final DecorSpec spec;
    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    public JoinBlock(DecorSpec spec) {
        super(DecorBlock.properties(spec));
        this.spec = spec;
        BlockState state = defaultBlockState();
        for (Direction side : SIDES) {
            state = state.setValue(joined(side), false);
        }
        registerDefaultState(state);
        for (BlockState each : stateDefinition.getPossibleStates()) {
            shapes.put(each, build(each));
        }
    }

    private static BooleanProperty joined(Direction side) {
        return PipeBlock.PROPERTY_BY_DIRECTION.get(side);
    }

    private VoxelShape build(BlockState state) {
        VoxelShape shape = spec.shape(0, Direction.NORTH);
        for (Direction side : SIDES) {
            if (!state.getValue(joined(side))) {
                shape = Shapes.or(shape, DecorSpec.shape(spec.data().getAsJsonArray("rim"), side));
                if (!state.getValue(joined(side.getClockWise()))) {
                    shape = Shapes.or(shape, DecorSpec.shape(spec.data().getAsJsonArray("tip"), side));
                }
            }
        }
        return shape.optimize();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST);
    }

    private boolean joins(BlockState other) {
        return other.is(this) || spec.text("joins").equals("basin") && other.getBlock() instanceof DecorBlock block && block.spec().text("joins").equals("basin")
                && block.part(other) == 0;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction side : SIDES) {
            state = state.setValue(joined(side), joins(context.getLevel().getBlockState(context.getClickedPos().relative(side))));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        return side.getAxis().isHorizontal() ? state.setValue(joined(side), joins(neighbor)) : state;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Direction side : SIDES) {
            turned = turned.setValue(joined(rotation.rotate(side)), state.getValue(joined(side)));
        }
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state;
        for (Direction side : SIDES) {
            turned = turned.setValue(joined(mirror.mirror(side)), state.getValue(joined(side)));
        }
        return turned;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.getOrDefault(state, Shapes.block());
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        // Um tapete não atrapalha ninguém.
        return spec.text("joins").equals("runner");
    }
}
