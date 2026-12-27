package dev.minesla.rpg.decor;

import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.KingdomEvents;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Barril com torneira. Cada ingrediente vira uma dose, até oito. Nas cidades ele nunca acaba, mas cada dose é paga. */
public final class KegBlock extends DecorBlock {
    public static final int CAPACITY = 8;
    public static final int PRICE = 2;

    /** O que há dentro, na ordem de {@link Drink}, com um estado a mais para o barril vazio. */
    public enum Content implements StringRepresentable {
        NONE, BEER, MEAD, CIDER, RED_WINE, WHITE_WINE, BERRY_WINE, HOT_TEA;

        public static Content of(@Nullable Drink drink) {
            return drink == null ? NONE : valueOf(drink.name());
        }

        public @Nullable Drink drink() {
            return this == NONE ? null : Drink.valueOf(name());
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Content> CONTENT = EnumProperty.create("drink", Content.class);
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, CAPACITY);

    public KegBlock(DecorSpec spec) {
        super(spec);
        registerDefaultState(defaultBlockState().setValue(CONTENT, Content.NONE).setValue(LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CONTENT, LEVEL);
    }

    public BlockState with(BlockState state, @Nullable Drink drink, int level) {
        return state.setValue(CONTENT, level == 0 ? Content.NONE : Content.of(drink)).setValue(LEVEL, level);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Drink drink = state.getValue(CONTENT).drink();
        if (!level.isClientSide) {
            player.displayClientMessage(drink == null ? Component.translatable("message.minesla.keg.empty")
                    : Component.translatable("message.minesla.keg.level", drink.item().getDescription(), state.getValue(LEVEL)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Drink inside = state.getValue(CONTENT).drink();
        Drink brew = Drink.brewedFrom(stack);
        boolean cup = stack.is(DecorBlocks.item("wooden_mug")) || stack.is(DecorBlocks.item("crystal_goblet"));
        if (brew == null && !cup) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            Component said = cup ? serve(server, pos, state, (ServerPlayer) player, hand, stack, inside) : fill(server, pos, state, player, hand, stack, inside, brew);
            if (said != null) {
                player.displayClientMessage(said, true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private Component fill(ServerLevel level, BlockPos pos, BlockState state, Player player, InteractionHand hand, ItemStack stack, @Nullable Drink inside, Drink brew) {
        int doses = state.getValue(LEVEL);
        if (inside != null && inside != brew) {
            return Component.translatable("message.minesla.keg.other");
        }
        if (doses >= CAPACITY) {
            return Component.translatable("message.minesla.keg.full");
        }
        int used = Math.min(CAPACITY - doses, stack.getCount());
        if (!player.hasInfiniteMaterials()) {
            boolean bottled = stack.is(Items.HONEY_BOTTLE);
            stack.shrink(used);
            if (bottled) {
                player.getInventory().placeItemBackInInventory(new ItemStack(Items.GLASS_BOTTLE, used));
            }
        }
        level.setBlock(pos, with(state, brew, doses + used), UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.8F, 0.9F);
        return Component.translatable("message.minesla.keg.level", brew.item().getDescription(), doses + used);
    }

    private @Nullable Component serve(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, InteractionHand hand, ItemStack stack,
            @Nullable Drink inside) {
        if (inside == null) {
            return Component.translatable("message.minesla.keg.empty");
        }
        if (!stack.is(inside.cup())) {
            return Component.translatable("message.minesla.keg.cup", inside.cup().getDescription());
        }
        boolean tavern = KingdomEvents.isCity(level, pos);
        if (tavern && !pay(player)) {
            return null;
        }
        if (!tavern) {
            level.setBlock(pos, with(state, inside, state.getValue(LEVEL) - 1), UPDATE_ALL);
        }
        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(inside.item())));
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1, 0.8F);
        return null;
    }

    /** Uma dose nas tavernas das cidades. Avisa o jogador e devolve se ele pode beber. */
    static boolean pay(Player player) {
        if (player.hasInfiniteMaterials() || !(player instanceof ServerPlayer customer)) {
            return true;
        }
        boolean pays = Journey.get(customer).coins() >= PRICE;
        if (pays) {
            Journey.change(customer, journey -> journey.withCoins(-PRICE));
        }
        customer.displayClientMessage(Component.translatable(pays ? "message.minesla.keg.paid" : "message.minesla.keg.poor", PRICE), true);
        return pays;
    }
}
