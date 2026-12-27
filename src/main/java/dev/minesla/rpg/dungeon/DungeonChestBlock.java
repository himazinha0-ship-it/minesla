package dev.minesla.rpg.dungeon;

import com.mojang.serialization.MapCodec;
import dev.minesla.rpg.Minesla;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** O baú próprio de cada dungeon: guarda 27 pilhas e abre do seu jeito. Os modelos saem de {@code tools/baus.py}. */
public final class DungeonChestBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** O da sala do boss de uma missão: maior e aceso na cor do rank. */
    public static final BooleanProperty BOSS = BooleanProperty.create("boss");
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Minesla.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Minesla.MOD_ID);
    public static final Map<DungeonTheme, DeferredBlock<Block>> ALL = new LinkedHashMap<>();

    static {
        Arrays.stream(DungeonTheme.values()).filter(DungeonTheme::isDungeon)
                .forEach(theme -> ALL.put(theme, BLOCKS.register(theme.getSerializedName() + "_chest", () -> new DungeonChestBlock(theme))));
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Box>> BOX = ENTITIES.register("dungeon_chest",
            () -> BlockEntityType.Builder.of(Box::new, ALL.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
    }

    private final DungeonTheme theme;

    private DungeonChestBlock(DungeonTheme theme) {
        super(BlockBehaviour.Properties.of().strength(2.5F, 6).sound(theme.chestSound()).noOcclusion().lightLevel(state -> state.getValue(BOSS) ? 12 : 7));
        this.theme = theme;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(BOSS, false));
    }

    public DungeonTheme theme() {
        return theme;
    }

    /** O baú de uma dungeon, já virado. As ruínas usam o da dungeon com que se parecem. */
    static BlockState of(DungeonTheme theme, Direction facing, boolean boss) {
        return ALL.get(theme.chestTheme()).get().defaultBlockState().setValue(FACING, facing).setValue(BOSS, boss);
    }

    /** Abre o baú do boss de vez, para quem o venceu ver. O que havia nele aparece na tela depois da fuga. */
    public static void openForVictory(ServerLevel level, BlockPos altar) {
        BlockPos.betweenClosedStream(altar.offset(-15, -2, -15), altar.offset(15, 2, 15))
                .filter(pos -> level.getBlockState(pos).getBlock() instanceof DungeonChestBlock && level.getBlockState(pos).getValue(BOSS))
                .map(BlockPos::immutable).toList().forEach(pos -> {
                    level.blockEvent(pos, level.getBlockState(pos).getBlock(), 1, 1);
                    level.playSound(null, pos, SoundEvents.ENDER_CHEST_OPEN, SoundSource.BLOCKS, 1, 0.8F);
                });
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BOSS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Box(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Box box) {
            player.openMenu(box);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        Containers.dropContentsOnDestroy(state, next, level, pos);
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof Box box) {
            box.viewers.recheckOpeners(level, pos, state);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }

    public static final class Box extends RandomizableContainerBlockEntity implements GeoBlockEntity {
        private static final int SIZE = 27;

        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        /** Os dois só servem ao cliente, para escolher a animação. */
        private boolean open;
        private boolean touched;

        private final ContainerOpenersCounter viewers = new ContainerOpenersCounter() {
            @Override
            protected void onOpen(Level level, BlockPos pos, BlockState state) {
                play(level, pos, theme().chestOpens());
            }

            @Override
            protected void onClose(Level level, BlockPos pos, BlockState state) {
                play(level, pos, SoundEvents.CHEST_CLOSE);
            }

            private void play(Level level, BlockPos pos, SoundEvent sound) {
                level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.6F, level.random.nextFloat() * 0.1F + 0.85F);
            }

            @Override
            protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int before, int now) {
                level.blockEvent(pos, state.getBlock(), 1, now);
            }

            @Override
            protected boolean isOwnContainer(Player player) {
                return player.containerMenu instanceof ChestMenu menu && menu.getContainer() == Box.this;
            }
        };

        public Box(BlockPos pos, BlockState state) {
            super(BOX.get(), pos, state);
        }

        public DungeonTheme theme() {
            return ((DungeonChestBlock) getBlockState().getBlock()).theme;
        }

        public boolean isOpen() {
            return open;
        }

        @Override
        public boolean triggerEvent(int id, int value) {
            if (id != 1) {
                return super.triggerEvent(id, value);
            }
            open = value > 0;
            touched = true;
            return true;
        }

        @Override
        public void startOpen(Player player) {
            if (!remove && !player.isSpectator()) {
                viewers.incrementOpeners(player, level, worldPosition, getBlockState());
            }
        }

        @Override
        public void stopOpen(Player player) {
            if (!remove && !player.isSpectator()) {
                viewers.decrementOpeners(player, level, worldPosition, getBlockState());
            }
        }

        @Override
        public int getContainerSize() {
            return SIZE;
        }

        @Override
        protected Component getDefaultName() {
            return getBlockState().getBlock().getName();
        }

        @Override
        protected NonNullList<ItemStack> getItems() {
            return items;
        }

        @Override
        protected void setItems(NonNullList<ItemStack> items) {
            this.items = items;
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
            return ChestMenu.threeRows(id, inventory, this);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            if (!tryLoadLootTable(tag)) {
                ContainerHelper.loadAllItems(tag, items, registries);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            if (!trySaveLootTable(tag)) {
                ContainerHelper.saveAllItems(tag, items, registries);
            }
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(open
                    ? RawAnimation.begin().thenPlayAndHold("open")
                    : touched ? RawAnimation.begin().thenPlay("close").thenLoop("idle") : RawAnimation.begin().thenLoop("idle"))));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }
    }
}
