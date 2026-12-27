package dev.minesla.rpg.kingdom.gateway;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A película dos portais de estrelas do End. Para onde ela leva depende só do lugar; quem decide é {@link Gateways}. */
public final class StarGateBlock extends Block {
    private static final MapCodec<StarGateBlock> CODEC = simpleCodec(StarGateBlock::new);
    private static final VoxelShape ALONG_X = box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape ALONG_Z = box(6, 0, 0, 10, 16, 16);

    public StarGateBlock(Properties properties) {
        super(properties);
        registerDefaultState(facing(Direction.Axis.X));
    }

    /** O estado cuja face é larga ao longo de {@code wide}. */
    public BlockState facing(Direction.Axis wide) {
        return stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_AXIS, wide);
    }

    @Override
    protected MapCodec<StarGateBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_AXIS);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        boolean turned = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        return turned ? state.cycle(BlockStateProperties.HORIZONTAL_AXIS) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level instanceof ServerLevel server && entity instanceof ServerPlayer player) {
            Gateways.cross(server, player, pos);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                    pos.getZ() + random.nextDouble(), (random.nextDouble() - 0.5) * 0.04, 0.01, (random.nextDouble() - 0.5) * 0.04);
        }
    }
}
