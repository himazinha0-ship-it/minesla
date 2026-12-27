package dev.minesla.rpg.decor;

import com.mojang.serialization.MapCodec;
import dev.minesla.rpg.kingdom.KingdomEvents;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Um móvel ou enfeite virado para um dos quatro lados, de um bloco ou de vários. Assentos, chamas e luz saem da {@link DecorSpec}. */
public class DecorBlock extends HorizontalDirectionalBlock {
    private static final Map<Integer, IntegerProperty> PARTS = new HashMap<>();
    /** O jogo pergunta pelas propriedades antes de o construtor daqui rodar. */
    private static DecorSpec building;

    protected final DecorSpec spec;
    private final @Nullable IntegerProperty part;
    private final VoxelShape[][] shapes = new VoxelShape[4][];
    private final List<List<List<Vec3>>> flames;

    public DecorBlock(DecorSpec spec) {
        this(spec, properties(spec));
    }

    protected DecorBlock(DecorSpec spec, Properties properties) {
        super(announce(spec, properties));
        this.spec = spec;
        part = partOf(spec);
        for (int side = 0; side < 4; side++) {
            shapes[side] = new VoxelShape[spec.cells()];
            for (int cell = 0; cell < spec.cells(); cell++) {
                shapes[side][cell] = spec.shape(cell, Direction.from2DDataValue(side));
            }
        }
        flames = IntStream.range(0, 4).mapToObj(side -> IntStream.range(0, spec.cells())
                .mapToObj(cell -> spec.flames(cell, Direction.from2DDataValue(side))).toList()).toList();
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    private static Properties announce(DecorSpec spec, Properties properties) {
        building = spec;
        return properties;
    }

    static Properties properties(DecorSpec spec) {
        IntegerProperty part = partOf(spec);
        return Properties.of().mapColor(spec.color()).sound(spec.sound()).strength(spec.strength()).noOcclusion()
                .pushReaction(PushReaction.DESTROY).isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)
                .lightLevel(state -> spec.light(part == null || !state.hasProperty(part) ? 0 : state.getValue(part)));
    }

    private static @Nullable IntegerProperty partOf(DecorSpec spec) {
        return spec.cells() == 1 ? null : PARTS.computeIfAbsent(spec.cells(), cells -> IntegerProperty.create("part", 0, cells - 1));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        IntegerProperty cells = partOf(building);
        if (cells != null) {
            builder.add(cells);
        }
    }

    public DecorSpec spec() {
        return spec;
    }

    public int part(BlockState state) {
        return part == null ? 0 : state.getValue(part);
    }

    /** O estado de uma célula. */
    public BlockState cell(BlockState state, int cell) {
        return part == null ? state : state.setValue(part, cell);
    }

    /** A posição da célula 0, a partir de qualquer outra. */
    public BlockPos main(BlockState state, BlockPos pos) {
        return pos.subtract(spec.offset(part(state), state.getValue(FACING)));
    }

    /** Todas as células de um móvel que começa em {@code main}, para quem o põe sem ser um jogador. */
    public void build(BlockPos main, BlockState state, BiConsumer<BlockPos, BlockState> put) {
        for (int cell = 0; cell < spec.cells(); cell++) {
            put.accept(main.offset(spec.offset(cell, state.getValue(FACING))), cell(state, cell));
        }
    }

    /** A célula que fica onde o jogador clicou: a do meio, embaixo e na frente. */
    protected int anchor() {
        return spec.width() / 2;
    }

    protected Direction facingFor(BlockPlaceContext context) {
        return context.getClickedFace().getAxis().isHorizontal() ? context.getClickedFace() : context.getHorizontalDirection().getOpposite();
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = cell(defaultBlockState().setValue(FACING, facingFor(context)), anchor());
        BlockPos main = main(state, context.getClickedPos());
        Level level = context.getLevel();
        for (int cell = 0; cell < spec.cells(); cell++) {
            BlockPos pos = main.offset(spec.offset(cell, state.getValue(FACING)));
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !pos.equals(context.getClickedPos()) && !level.getBlockState(pos).canBeReplaced()) {
                return null;
            }
        }
        return state;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (part != null && !level.isClientSide) {
            BlockPos main = main(state, pos);
            for (int cell = 0; cell < spec.cells(); cell++) {
                if (cell != part(state)) {
                    level.setBlock(main.offset(spec.offset(cell, state.getValue(FACING))), cell(state, cell), UPDATE_ALL);
                }
            }
        }
    }

    /** Quebrar uma parte leva o móvel todo. Só a parte quebrada solta o item. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (part != null && !next.is(this)) {
            BlockPos main = main(state, pos);
            for (int cell = 0; cell < spec.cells(); cell++) {
                BlockPos other = main.offset(spec.offset(cell, state.getValue(FACING)));
                BlockState there = level.getBlockState(other);
                if (there.is(this) && part(there) == cell && there.getValue(FACING) == state.getValue(FACING)) {
                    level.setBlock(other, there.getFluidState().createLegacyBlock(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
                }
            }
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(FACING).get2DDataValue()][part(state)];
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (spec.seat() == 0 || player.isSecondaryUseActive() || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            // Um trono tem duas células, mas só a de baixo tem assento.
            Seat.sit(level, pos.atY(main(state, pos).getY()), player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (Vec3 flame : flames.get(state.getValue(FACING).get2DDataValue()).get(part(state))) {
            Vec3 at = flame.add(pos.getX(), pos.getY(), pos.getZ());
            if (spec.is("hearth") && flame.y < 0.9) {
                level.addParticle(ParticleTypes.FLAME, at.x + random.nextGaussian() * 0.2, at.y - 0.3, at.z + random.nextGaussian() * 0.1, 0, 0.01, 0);
                if (random.nextInt(10) == 0) {
                    level.playLocalSound(at.x, at.y, at.z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.5F + random.nextFloat() * 0.5F,
                            0.7F + random.nextFloat() * 0.5F, false);
                }
            } else {
                level.addParticle(ParticleTypes.SMALL_FLAME, at.x, at.y, at.z, 0, 0, 0);
            }
        }
        if (spec.is("splash") && part(state) == 0) {
            Vec3 at = Vec3.atBottomCenterOf(pos).add(random.nextGaussian() * 0.3, 0.6, random.nextGaussian() * 0.3);
            level.addParticle(ParticleTypes.SPLASH, at.x, at.y, at.z, 0, 0.05, 0);
            if (random.nextInt(24) == 0) {
                level.playLocalSound(at.x, at.y, at.z, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.3F, 1.2F, false);
            }
        }
    }

    /** Pega uma peça pequena de volta, com a mão vazia. */
    static InteractionResult pickUp(Level level, BlockPos pos, BlockState state, Player player) {
        if (KingdomEvents.isCity(level, pos) || !player.mayBuild() || !player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.removeBlock(pos, false);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(state.getBlock()));
            level.playSound(null, pos, state.getSoundType(level, pos, player).getHitSound(), SoundSource.BLOCKS, 0.6F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
